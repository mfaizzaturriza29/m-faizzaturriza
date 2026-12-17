package com.example.data.repository

import com.example.data.local.DeletedSyncDao
import com.example.data.local.DeletedSyncEntity
import com.example.data.local.PendudukDao
import com.example.data.local.PendudukEntity
import com.example.data.local.SeedDataLoader
import com.example.data.local.SuratDao
import com.example.data.local.SuratEntity
import com.example.data.local.SyncMetaDao
import com.example.data.local.SyncMetaEntity
import com.example.data.remote.GampongLetterCloudModel
import com.example.data.remote.GampongResidentCloudModel
import com.example.data.remote.OperationType
import com.example.data.remote.PortalConstants
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toGampongCreateCloudMap
import com.example.data.remote.toGampongUpdateCloudMap
import com.example.network.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class CloudSyncState {
    INITIALIZING,
    SYNCING,
    SYNCED,
    OFFLINE_OR_ERROR
}

data class SyncStatus(
    val state: CloudSyncState = CloudSyncState.INITIALIZING,
    val message: String = "Menyiapkan sinkronisasi portal...",
    val lastSyncedAtMillis: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class LonBarohRepository(
    private val db: FirebaseFirestore,
    private val pendudukDao: PendudukDao,
    private val suratDao: SuratDao,
    private val syncMetaDao: SyncMetaDao,
    private val deletedSyncDao: DeletedSyncDao,
    private val seedDataLoader: SeedDataLoader,
    private val networkMonitor: NetworkMonitor,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val _syncStatus = MutableStateFlow(SyncStatus())
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val syncMutex = Mutex()

    @Volatile
    private var isBulkWriting = false

    private val gampongDocRef
        get() = db.collection("gampong_data").document(PortalConstants.GAMPONG_DOC_ID)

    private val residentsCol
        get() = gampongDocRef.collection("residents")

    private val lettersCol
        get() = gampongDocRef.collection("letters")

    private val seedMetaDocRef
        get() = gampongDocRef.collection("meta").document("seed")

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        check(uid == expectedUid) { "Akun Google berubah; akses ditolak." }
        return uid
    }

    fun observeResidents(userId: String): Flow<List<PendudukEntity>> =
        pendudukDao.observeByUser(userId)

    fun observeLetters(userId: String): Flow<List<SuratEntity>> =
        suratDao.observeByUser(userId)

    fun observeSyncMeta(userId: String): Flow<SyncMetaEntity?> =
        syncMetaDao.observeByUser(userId)

    fun observePendingSyncCount(userId: String): Flow<Int> = combine(
        pendudukDao.observePendingCount(userId),
        suratDao.observePendingCount(userId),
        deletedSyncDao.observeCountByUser(userId)
    ) { resPending, letPending, delPending ->
        resPending + letPending + delPending
    }

    suspend fun startRealtimeSync(userId: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) return

        ensureLocalSeedOnly(userId)

        coroutineScope {
            // 1. Observe connectivity transitions & automatically flush offline queue + recover seed
            launch {
                networkMonitor.isOnline.collectLatest { online ->
                    if (online) {
                        flushPendingAndRecoverSeed(userId)
                    } else {
                        _syncStatus.value = SyncStatus(
                            state = CloudSyncState.OFFLINE_OR_ERROR,
                            message = "Offline — perubahan disimpan lokal",
                            lastSyncedAtMillis = _syncStatus.value.lastSyncedAtMillis
                        )
                    }
                }
            }

            // 2. Real-time listener on shared official Gampong Lon Baroh dataset
            launch {
                val residentsPath = "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/residents"
                residentsCol
                    .snapshots()
                    .catch { error ->
                        handleSnapshotError(error, userId, residentsPath)
                    }
                    .collectLatest { snapshot ->
                        if (isBulkWriting) return@collectLatest
                        val entities = snapshot.toObjects(
                            GampongResidentCloudModel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).map { it.toEntity(userId) }

                        applyResidentSnapshot(
                            userId = userId,
                            entities = entities,
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    }
            }

            launch {
                val lettersPath = "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/letters"
                lettersCol
                    .snapshots()
                    .catch { error ->
                        handleSnapshotError(error, userId, lettersPath)
                    }
                    .collectLatest { snapshot ->
                        if (isBulkWriting) return@collectLatest
                        val entities = snapshot.toObjects(
                            GampongLetterCloudModel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).map { it.toEntity(userId) }

                        applyLetterSnapshot(userId, entities, snapshot.metadata.isFromCache)
                    }
            }
        }
    }

    private suspend fun applyResidentSnapshot(
        userId: String,
        entities: List<PendudukEntity>,
        isFromCache: Boolean,
        hasPendingWrites: Boolean
    ) {
        val localMeta = withContext(Dispatchers.IO) { syncMetaDao.getByUser(userId) }
        val skipOverwrite = entities.isEmpty() && (isFromCache || localMeta?.cloudSeeded != true)
        if (!skipOverwrite) {
            val deletedIds = withContext(Dispatchers.IO) {
                deletedSyncDao.getByUser(userId)
                    .filter { it.collectionType == "residents" }
                    .map { it.docId }
                    .toSet()
            }
            val now = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                syncMutex.withLock {
                    if (!isBulkWriting) {
                        pendudukDao.mergeRemotePreservingPending(userId, entities, deletedIds)
                        val currentMeta = syncMetaDao.getByUser(userId)
                        syncMetaDao.upsert(
                            (currentMeta ?: SyncMetaEntity(userId, seededFromPdf = true, lastSyncedAtMillis = now))
                                .copy(
                                    seededFromPdf = true,
                                    cloudSeeded = currentMeta?.cloudSeeded == true || (!isFromCache && entities.isNotEmpty()),
                                    activeVillageId = PortalConstants.GAMPONG_DOC_ID,
                                    lastSyncedAtMillis = if (!isFromCache) now else (currentMeta?.lastSyncedAtMillis ?: now)
                                )
                        )
                    }
                }
            }
        }

        val currentCount = withContext(Dispatchers.IO) { pendudukDao.getCountByUser(userId) }
        val online = networkMonitor.checkCurrentConnectivity()
        val now = System.currentTimeMillis()
        _syncStatus.value = when {
            !online -> SyncStatus(
                state = CloudSyncState.OFFLINE_OR_ERROR,
                message = "Offline ($currentCount warga tersimpan lokal)",
                lastSyncedAtMillis = _syncStatus.value.lastSyncedAtMillis
            )
            hasPendingWrites -> SyncStatus(
                state = CloudSyncState.SYNCING,
                message = "Mengirim perubahan ke cloud...",
                lastSyncedAtMillis = now
            )
            isFromCache -> SyncStatus(
                state = CloudSyncState.SYNCING,
                message = "Menghubungkan ke server cloud...",
                lastSyncedAtMillis = _syncStatus.value.lastSyncedAtMillis ?: now
            )
            else -> SyncStatus(
                state = CloudSyncState.SYNCED,
                message = "Portal Desa Online ($currentCount warga)",
                lastSyncedAtMillis = now
            )
        }
    }

    private suspend fun applyLetterSnapshot(
        userId: String,
        entities: List<SuratEntity>,
        isFromCache: Boolean
    ) {
        if (entities.isEmpty() && isFromCache) return
        val deletedIds = withContext(Dispatchers.IO) {
            deletedSyncDao.getByUser(userId)
                .filter { it.collectionType == "letters" }
                .map { it.docId }
                .toSet()
        }
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                if (!isBulkWriting) {
                    suratDao.mergeRemotePreservingPending(userId, entities, deletedIds)
                }
            }
        }
    }

    private fun handleSnapshotError(error: Throwable, userId: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        _syncStatus.value = SyncStatus(
            state = CloudSyncState.OFFLINE_OR_ERROR,
            message = if (!networkMonitor.checkCurrentConnectivity()) {
                "Offline — mode lokal aktif"
            } else {
                firestoreError?.localizedMessage ?: "Sinkronisasi cloud tertunda"
            },
            lastSyncedAtMillis = _syncStatus.value.lastSyncedAtMillis
        )
    }

    private suspend fun ensureLocalSeedOnly(userId: String) {
        val localCount = withContext(Dispatchers.IO) { pendudukDao.getCountByUser(userId) }
        val localMeta = withContext(Dispatchers.IO) { syncMetaDao.getByUser(userId) }
        if (localCount == 0 && localMeta?.seededFromPdf != true) {
            val initialResidents = withContext(Dispatchers.IO) {
                seedDataLoader.loadInitialResidents(userId)
            }
            withContext(Dispatchers.IO) {
                syncMutex.withLock {
                    if (pendudukDao.getCountByUser(userId) == 0) {
                        pendudukDao.upsertAll(initialResidents)
                    }
                    val current = syncMetaDao.getByUser(userId)
                    syncMetaDao.upsert(
                        (current ?: SyncMetaEntity(
                            userId = userId,
                            seededFromPdf = true,
                            lastSyncedAtMillis = System.currentTimeMillis(),
                            activeVillageId = PortalConstants.GAMPONG_DOC_ID
                        )).copy(
                            seededFromPdf = true,
                            activeVillageId = PortalConstants.GAMPONG_DOC_ID
                        )
                    )
                }
            }
        }
    }

    suspend fun syncNow(userId: String): Result<String> {
        if (!networkMonitor.checkCurrentConnectivity()) {
            return Result.failure(IllegalStateException("Tidak ada koneksi internet."))
        }
        return try {
            flushPendingAndRecoverSeed(userId)
            val count = withContext(Dispatchers.IO) { pendudukDao.getCountByUser(userId) }
            Result.success("Sinkronisasi cloud selesai ($count warga).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun flushPendingAndRecoverSeed(userId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != userId || !networkMonitor.checkCurrentConnectivity()) return

        _syncStatus.value = SyncStatus(
            state = CloudSyncState.SYNCING,
            message = "Menyinkronkan data dengan cloud...",
            lastSyncedAtMillis = _syncStatus.value.lastSyncedAtMillis
        )

        val meta = withContext(Dispatchers.IO) { syncMetaDao.getByUser(uid) }

        // 1. Seed shared Gampong cloud database once if never seeded yet
        if (meta?.cloudSeeded != true) {
            val seedDocPath = "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/meta/seed"
            val cloudSeedExists = try {
                val seedSnap = seedMetaDocRef.get().await()
                if (seedSnap.exists()) {
                    true
                } else {
                    !residentsCol.limit(1).get().await().isEmpty
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, seedDocPath)
                null
            }

            if (cloudSeedExists == false) {
                val localResidents = withContext(Dispatchers.IO) {
                    pendudukDao.getAllByUser(uid).ifEmpty {
                        seedDataLoader.loadInitialResidents(uid).also { pendudukDao.upsertAll(it) }
                    }
                }
                uploadInitialSeedToFirestore(uid, localResidents)
            } else if (cloudSeedExists == true) {
                withContext(Dispatchers.IO) {
                    val cur = syncMetaDao.getByUser(uid)
                    syncMetaDao.upsert(
                        (cur ?: SyncMetaEntity(
                            userId = uid,
                            seededFromPdf = true,
                            lastSyncedAtMillis = System.currentTimeMillis(),
                            activeVillageId = PortalConstants.GAMPONG_DOC_ID
                        )).copy(cloudSeeded = true, activeVillageId = PortalConstants.GAMPONG_DOC_ID)
                    )
                }
            }
        }

        // 2. Flush queued deletions
        val pendingDeletes = withContext(Dispatchers.IO) { deletedSyncDao.getByUser(uid) }
        for (del in pendingDeletes) {
            val ref = gampongDocRef.collection(del.collectionType).document(del.docId)
            try {
                ref.delete().await()
                withContext(Dispatchers.IO) { deletedSyncDao.deleteByKey(del.key) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, ref.path)
            }
        }

        // 3. Flush queued resident creates/updates
        val pendingResidents = withContext(Dispatchers.IO) { pendudukDao.getPendingByUser(uid) }
        for (res in pendingResidents) {
            try {
                pushResidentToCloud(uid, res, isNew = false)
                withContext(Dispatchers.IO) { pendudukDao.clearSyncPending(res.id, uid) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/residents/${res.id}")
            }
        }

        // 4. Flush queued letter creates/updates
        val pendingLetters = withContext(Dispatchers.IO) { suratDao.getPendingByUser(uid) }
        for (letter in pendingLetters) {
            try {
                pushLetterToCloud(uid, letter, isNew = false)
                withContext(Dispatchers.IO) { suratDao.clearSyncPending(letter.id, uid) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/letters/${letter.id}")
            }
        }

        val totalCount = withContext(Dispatchers.IO) { pendudukDao.getCountByUser(uid) }
        val now = System.currentTimeMillis()
        _syncStatus.value = SyncStatus(
            state = CloudSyncState.SYNCED,
            message = "Portal Desa Online ($totalCount warga)",
            lastSyncedAtMillis = now
        )
    }

    private suspend fun uploadInitialSeedToFirestore(
        userId: String,
        residents: List<PendudukEntity>
    ) {
        isBulkWriting = true
        _syncStatus.value = SyncStatus(
            state = CloudSyncState.SYNCING,
            message = "Mengunggah ${residents.size} data awal PDF ke cloud..."
        )
        try {
            val uid = requireUserId(userId)
            residents.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entity ->
                    batch.set(residentsCol.document(entity.id), entity.toGampongCreateCloudMap(uid))
                }
                batch.commit().await()
            }
            seedMetaDocRef.set(
                mapOf(
                    "userId" to uid,
                    "seededComplete" to true,
                    "totalSeeded" to residents.size.toLong(),
                    "sourceFile" to "BIP-WNI_LonBaroh_17-08-2018.pdf",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            withContext(Dispatchers.IO) {
                val cur = syncMetaDao.getByUser(uid)
                syncMetaDao.upsert(
                    (cur ?: SyncMetaEntity(uid, seededFromPdf = true, lastSyncedAtMillis = System.currentTimeMillis()))
                        .copy(
                            seededFromPdf = true,
                            cloudSeeded = true,
                            activeVillageId = PortalConstants.GAMPONG_DOC_ID,
                            lastSyncedAtMillis = System.currentTimeMillis()
                        )
                )
            }
            _syncStatus.value = SyncStatus(
                state = CloudSyncState.SYNCED,
                message = "Portal Desa Online (${residents.size} warga)",
                lastSyncedAtMillis = System.currentTimeMillis()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/residents")
            _syncStatus.value = SyncStatus(
                state = CloudSyncState.OFFLINE_OR_ERROR,
                message = "Data lokal siap; sinkronisasi cloud tertunda"
            )
        } finally {
            isBulkWriting = false
        }
    }

    private suspend fun pushResidentToCloud(
        uid: String,
        resident: PendudukEntity,
        isNew: Boolean
    ) {
        val docRef = residentsCol.document(resident.id)
        if (isNew) {
            docRef.set(resident.toGampongCreateCloudMap(uid)).await()
        } else {
            try {
                docRef.update(resident.toGampongUpdateCloudMap(uid)).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    docRef.set(resident.toGampongCreateCloudMap(uid)).await()
                } else {
                    throw e
                }
            }
        }
    }

    private suspend fun pushLetterToCloud(
        uid: String,
        letter: SuratEntity,
        isNew: Boolean
    ) {
        val docRef = lettersCol.document(letter.id)
        if (isNew) {
            docRef.set(letter.toGampongCreateCloudMap(uid)).await()
        } else {
            try {
                docRef.update(letter.toGampongUpdateCloudMap(uid)).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    docRef.set(letter.toGampongCreateCloudMap(uid)).await()
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun saveResident(
        userId: String,
        resident: PendudukEntity,
        isNew: Boolean
    ): Result<Boolean> {
        return try {
            val uid = requireUserId(userId)
            require(resident.id.isNotBlank() && resident.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "ID warga tidak valid."
            }
            require(resident.namaLengkap.isNotBlank()) { "Nama lengkap wajib diisi." }
            require(resident.nik.isNotBlank()) { "NIK wajib diisi." }
            require(resident.noKk.isNotBlank()) { "Nomor KK wajib diisi." }
            require(resident.jenisKelamin in listOf("Lk", "Pr")) { "Jenis kelamin harus Lk atau Pr." }

            val now = System.currentTimeMillis()
            val sanitized = resident.copy(
                userId = uid,
                namaLengkap = resident.namaLengkap.trim().uppercase().take(120),
                nik = resident.nik.trim().take(32),
                noKk = resident.noKk.trim().take(32),
                tempatLahir = resident.tempatLahir.trim().uppercase().take(80),
                tanggalLahir = resident.tanggalLahir.trim().take(20),
                shdk = resident.shdk.trim().uppercase().take(60),
                agama = resident.agama.trim().uppercase().ifBlank { "ISLAM" }.take(40),
                pendidikan = resident.pendidikan.trim().uppercase().take(80),
                pekerjaan = resident.pekerjaan.trim().uppercase().take(80),
                namaAyah = resident.namaAyah.trim().uppercase().take(120),
                namaIbu = resident.namaIbu.trim().uppercase().take(120),
                alamat = resident.alamat.trim().uppercase().take(200),
                rtRw = resident.rtRw.trim().ifBlank { "000/000" }.take(20),
                dusun = resident.dusun.trim().uppercase().ifBlank { "BELUM TERCATAT" }.take(60),
                updatedAtMillis = now,
                syncPending = true
            )

            withContext(Dispatchers.IO) {
                pendudukDao.upsert(sanitized)
            }

            if (!networkMonitor.checkCurrentConnectivity()) {
                return Result.success(false)
            }

            return try {
                pushResidentToCloud(uid, sanitized, isNew)
                withContext(Dispatchers.IO) {
                    pendudukDao.clearSyncPending(sanitized.id, uid)
                }
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/residents/${sanitized.id}")
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteResident(userId: String, residentId: String): Result<Boolean> {
        return try {
            val uid = requireUserId(userId)
            require(residentId.isNotBlank()) { "ID warga kosong." }
            val key = "residents_${uid}_${PortalConstants.GAMPONG_DOC_ID}_$residentId"

            withContext(Dispatchers.IO) {
                pendudukDao.deleteById(residentId, uid)
                deletedSyncDao.upsert(
                    DeletedSyncEntity(
                        key = key,
                        userId = uid,
                        collectionType = "residents",
                        docId = residentId,
                        villageId = PortalConstants.GAMPONG_DOC_ID,
                        deletedAtMillis = System.currentTimeMillis()
                    )
                )
            }

            if (!networkMonitor.checkCurrentConnectivity()) {
                return Result.success(false)
            }

            val docRef = residentsCol.document(residentId)
            return try {
                docRef.delete().await()
                withContext(Dispatchers.IO) { deletedSyncDao.deleteByKey(key) }
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, docRef.path)
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetToInitialPdfData(userId: String): Result<Boolean> {
        isBulkWriting = true
        _syncStatus.value = SyncStatus(
            state = CloudSyncState.SYNCING,
            message = "Memulihkan 466 data awal PDF..."
        )
        return try {
            val uid = requireUserId(userId)
            val online = networkMonitor.checkCurrentConnectivity()

            val initialResidents = withContext(Dispatchers.IO) {
                seedDataLoader.loadInitialResidents(uid).map { it.copy(syncPending = !online) }
            }
            withContext(Dispatchers.IO) {
                syncMutex.withLock {
                    pendudukDao.replaceAllForUser(uid, initialResidents)
                }
            }

            if (!online) {
                return Result.success(false)
            }

            val existingDocs = residentsCol.get().await().documents
            val seedIds = initialResidents.map { it.id }.toSet()
            val toDelete = existingDocs.filter { it.id !in seedIds }
            toDelete.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            initialResidents.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entity ->
                    batch.set(residentsCol.document(entity.id), entity.toGampongCreateCloudMap(uid))
                }
                batch.commit().await()
            }
            withContext(Dispatchers.IO) {
                initialResidents.forEach { pendudukDao.clearSyncPending(it.id, uid) }
                val cur = syncMetaDao.getByUser(uid)
                syncMetaDao.upsert(
                    (cur ?: SyncMetaEntity(uid, seededFromPdf = true, lastSyncedAtMillis = System.currentTimeMillis()))
                        .copy(
                            seededFromPdf = true,
                            cloudSeeded = true,
                            activeVillageId = PortalConstants.GAMPONG_DOC_ID,
                            lastSyncedAtMillis = System.currentTimeMillis()
                        )
                )
            }
            _syncStatus.value = SyncStatus(
                state = CloudSyncState.SYNCED,
                message = "Data dipulihkan (${initialResidents.size} warga)",
                lastSyncedAtMillis = System.currentTimeMillis()
            )
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "resetToInitialPdfData")
            Result.success(false)
        } finally {
            isBulkWriting = false
        }
    }

    suspend fun saveLetter(userId: String, letter: SuratEntity, isNew: Boolean): Result<Boolean> {
        return try {
            val uid = requireUserId(userId)
            require(letter.id.isNotBlank() && letter.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "ID surat tidak valid."
            }
            require(letter.nomorSurat.isNotBlank()) { "Nomor surat wajib diisi." }
            require(letter.namaPemohon.isNotBlank()) { "Nama pemohon wajib diisi." }
            require(letter.keperluan.isNotBlank()) { "Keperluan surat wajib diisi." }

            val sanitized = letter.copy(
                userId = uid,
                nomorSurat = letter.nomorSurat.trim().take(80),
                jenisSurat = letter.jenisSurat.trim().take(100),
                pendudukId = letter.pendudukId.trim().take(128),
                namaPemohon = letter.namaPemohon.trim().take(120),
                nikPemohon = letter.nikPemohon.trim().take(32),
                noKkPemohon = letter.noKkPemohon.trim().take(32),
                tempatTanggalLahir = letter.tempatTanggalLahir.trim().take(120),
                jenisKelamin = letter.jenisKelamin.trim().take(20),
                agama = letter.agama.trim().take(40),
                pekerjaan = letter.pekerjaan.trim().take(80),
                alamatPemohon = letter.alamatPemohon.trim().take(200),
                dusunPemohon = letter.dusunPemohon.trim().take(60),
                keperluan = letter.keperluan.trim().take(300),
                keteranganTambahan = letter.keteranganTambahan.trim().take(400),
                namaPejabat = letter.namaPejabat.trim().take(120),
                jabatanPejabat = letter.jabatanPejabat.trim().take(120),
                tanggalSurat = letter.tanggalSurat.trim().take(40),
                updatedAtMillis = System.currentTimeMillis(),
                syncPending = true
            )

            withContext(Dispatchers.IO) {
                suratDao.upsert(sanitized)
            }

            if (!networkMonitor.checkCurrentConnectivity()) {
                return Result.success(false)
            }

            return try {
                pushLetterToCloud(uid, sanitized, isNew)
                withContext(Dispatchers.IO) {
                    suratDao.clearSyncPending(sanitized.id, uid)
                }
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, "gampong_data/${PortalConstants.GAMPONG_DOC_ID}/letters/${sanitized.id}")
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLetter(userId: String, letterId: String): Result<Boolean> {
        return try {
            val uid = requireUserId(userId)
            require(letterId.isNotBlank()) { "ID surat kosong." }
            val key = "letters_${uid}_${PortalConstants.GAMPONG_DOC_ID}_$letterId"

            withContext(Dispatchers.IO) {
                suratDao.deleteById(letterId, uid)
                deletedSyncDao.upsert(
                    DeletedSyncEntity(
                        key = key,
                        userId = uid,
                        collectionType = "letters",
                        docId = letterId,
                        villageId = PortalConstants.GAMPONG_DOC_ID,
                        deletedAtMillis = System.currentTimeMillis()
                    )
                )
            }

            if (!networkMonitor.checkCurrentConnectivity()) {
                return Result.success(false)
            }

            val docRef = lettersCol.document(letterId)
            return try {
                docRef.delete().await()
                withContext(Dispatchers.IO) { deletedSyncDao.deleteByKey(key) }
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, docRef.path)
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

package com.example.data.repository

import com.example.data.local.PendudukDao
import com.example.data.local.SuratDao
import com.example.data.local.SyncMetaDao
import com.example.data.local.SyncMetaEntity
import com.example.data.remote.JoinRequestCloudModel
import com.example.data.remote.OperationType
import com.example.data.remote.VillageCodeCloudModel
import com.example.data.remote.VillageWorkspaceCloudModel
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toVillageCreateCloudMap
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom

class VillageTeamManager(
    private val db: FirebaseFirestore,
    private val pendudukDao: PendudukDao,
    private val suratDao: SuratDao,
    private val syncMetaDao: SyncMetaDao
) {
    private fun generateJoinCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString {
            append("LB")
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    suspend fun createSharedVillageWorkspace(uid: String): Result<String> {
        return try {
            // Check if user already belongs to an active shared village
            val existing = db.collection("villages")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()

            if (existing != null) {
                val model = existing.toObject(VillageWorkspaceCloudModel::class.java)
                val code = model?.joinCode ?: ""
                val isOwner = model?.ownerId == uid
                saveLocalVillageMeta(uid, existing.id, code, isOwner, cloudSeeded = model?.seededComplete == true)
                return Result.success(code)
            }

            val joinCode = generateJoinCode()
            val villageId = "desa_lon_baroh_${uid.take(8)}_${joinCode.lowercase()}"
            val localResidents = withContext(Dispatchers.IO) { pendudukDao.getAllByUser(uid) }
            val localLetters = withContext(Dispatchers.IO) { suratDao.getAllByUser(uid) }
            val members = listOf(uid)

            db.collection("villages").document(villageId).set(
                mapOf(
                    "ownerId" to uid,
                    "villageName" to "Gampong Lon Baroh",
                    "joinCode" to joinCode,
                    "memberUids" to members,
                    "seededComplete" to localResidents.isNotEmpty(),
                    "totalSeeded" to localResidents.size.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("village_codes").document(joinCode).set(
                mapOf(
                    "villageId" to villageId,
                    "ownerId" to uid,
                    "villageName" to "Gampong Lon Baroh",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val resCol = db.collection("villages").document(villageId).collection("residents")
            localResidents.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entity ->
                    batch.set(resCol.document(entity.id), entity.toVillageCreateCloudMap(uid, members))
                }
                batch.commit().await()
            }

            val letCol = db.collection("villages").document(villageId).collection("letters")
            localLetters.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entity ->
                    batch.set(letCol.document(entity.id), entity.toVillageCreateCloudMap(uid, members))
                }
                batch.commit().await()
            }

            withContext(Dispatchers.IO) {
                localResidents.forEach { pendudukDao.clearSyncPending(it.id, uid) }
                localLetters.forEach { suratDao.clearSyncPending(it.id, uid) }
            }
            saveLocalVillageMeta(uid, villageId, joinCode, isOwner = true, cloudSeeded = true)
            Result.success(joinCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "villages")
            Result.failure(e)
        }
    }

    suspend fun joinSharedVillageWorkspace(
        uid: String,
        displayName: String,
        email: String,
        rawJoinCode: String
    ): Result<String> {
        val code = rawJoinCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{8}$"))) {
            return Result.failure(IllegalArgumentException("Kode Desa harus 8 karakter huruf/angka."))
        }
        return try {
            val codeSnap = db.collection("village_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Kode Desa '$code' tidak ditemukan."))
            }
            val codeModel = codeSnap.toObject(VillageCodeCloudModel::class.java)
                ?: return Result.failure(IllegalStateException("Data kode desa tidak valid."))

            val villageId = codeModel.villageId
            // Check if already a member
            val existingMember = db.collection("villages")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull { it.id == villageId }

            if (existingMember != null) {
                val model = existingMember.toObject(VillageWorkspaceCloudModel::class.java)
                saveLocalVillageMeta(
                    uid = uid,
                    villageId = existingMember.id,
                    joinCode = model?.joinCode ?: code,
                    isOwner = model?.ownerId == uid,
                    cloudSeeded = model?.seededComplete == true
                )
                return Result.success("Anda sudah tergabung di Tim Desa Online ($code).")
            }

            val cleanName = displayName.trim().ifBlank { email.ifBlank { "Operator Desa" } }.take(120)
            db.collection("villages")
                .document(villageId)
                .collection("joinRequests")
                .document(uid)
                .set(
                    mapOf(
                        "requesterUid" to uid,
                        "displayName" to cleanName,
                        "email" to email.trim().take(120),
                        "joinCode" to code,
                        "villageOwnerId" to codeModel.ownerId,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success("Permintaan gabung terkirim! Minta Admin Tim Desa menyetujui akun Anda.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "village_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun syncApprovedMembership(uid: String): Boolean {
        return try {
            val snap = db.collection("villages")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull() ?: return false
            val model = doc.toObject(VillageWorkspaceCloudModel::class.java) ?: return false
            val currentMeta = withContext(Dispatchers.IO) { syncMetaDao.getByUser(uid) }
            if (currentMeta?.activeVillageId != doc.id) {
                saveLocalVillageMeta(
                    uid = uid,
                    villageId = doc.id,
                    joinCode = model.joinCode,
                    isOwner = model.ownerId == uid,
                    cloudSeeded = model.seededComplete
                )
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "villages")
            false
        }
    }

    suspend fun approveJoinRequest(
        ownerUid: String,
        villageId: String,
        request: JoinRequestCloudModel
    ): Result<Unit> {
        return try {
            val villageRef = db.collection("villages").document(villageId)
            val villageSnap = villageRef.get().await()
            val village = villageSnap.toObject(VillageWorkspaceCloudModel::class.java)
                ?: return Result.failure(IllegalStateException("Workspace desa tidak ditemukan."))

            if (village.ownerId != ownerUid) {
                return Result.failure(IllegalStateException("Hanya pembuat tim yang dapat menyetujui operator."))
            }
            if (village.memberUids.size >= 20 && request.requesterUid !in village.memberUids) {
                return Result.failure(IllegalStateException("Kapasitas maksimal 20 operator tercapai."))
            }

            val updatedMembers = (village.memberUids + request.requesterUid).distinct()
            villageRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val resDocs = villageRef.collection("residents")
                .whereArrayContains("memberUids", ownerUid)
                .get()
                .await()
                .documents
            resDocs.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "updatedByUid" to ownerUid,
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            val letDocs = villageRef.collection("letters")
                .whereArrayContains("memberUids", ownerUid)
                .get()
                .await()
                .documents
            letDocs.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "updatedByUid" to ownerUid,
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            villageRef.collection("joinRequests")
                .document(request.requesterUid)
                .update(
                    mapOf(
                        "status" to "approved",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "villages/$villageId/joinRequests")
            Result.failure(e)
        }
    }

    suspend fun rejectJoinRequest(
        ownerUid: String,
        villageId: String,
        request: JoinRequestCloudModel
    ): Result<Unit> {
        return try {
            db.collection("villages")
                .document(villageId)
                .collection("joinRequests")
                .document(request.requesterUid)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "villages/$villageId/joinRequests")
            Result.failure(e)
        }
    }

    suspend fun leaveSharedVillageWorkspace(uid: String): Result<Unit> {
        return try {
            val meta = withContext(Dispatchers.IO) { syncMetaDao.getByUser(uid) }
            val villageId = meta?.activeVillageId.orEmpty()
            if (villageId.isNotBlank()) {
                val villageRef = db.collection("villages").document(villageId)
                val snap = runCatching { villageRef.get().await() }.getOrNull()
                val model = snap?.toObject(VillageWorkspaceCloudModel::class.java)
                if (model != null && model.ownerId != uid && uid in model.memberUids) {
                    val remaining = model.memberUids.filter { it != uid }
                    runCatching {
                        villageRef.update(
                            mapOf(
                                "memberUids" to remaining,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            saveLocalVillageMeta(uid, villageId = "", joinCode = "", isOwner = false, cloudSeeded = meta?.cloudSeeded == true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "villages")
            Result.failure(e)
        }
    }

    suspend fun getMemberUids(villageId: String, fallbackUid: String): List<String> {
        return try {
            val doc = db.collection("villages").document(villageId).get().await()
            val model = doc.toObject(VillageWorkspaceCloudModel::class.java)
            model?.memberUids?.takeIf { it.isNotEmpty() } ?: listOf(fallbackUid)
        } catch (_: Exception) {
            listOf(fallbackUid)
        }
    }

    private suspend fun saveLocalVillageMeta(
        uid: String,
        villageId: String,
        joinCode: String,
        isOwner: Boolean,
        cloudSeeded: Boolean
    ) {
        withContext(Dispatchers.IO) {
            val current = syncMetaDao.getByUser(uid)
            syncMetaDao.upsert(
                (current ?: SyncMetaEntity(
                    userId = uid,
                    seededFromPdf = true,
                    lastSyncedAtMillis = System.currentTimeMillis()
                )).copy(
                    activeVillageId = villageId,
                    activeJoinCode = joinCode,
                    isVillageOwner = isOwner,
                    cloudSeeded = cloudSeeded,
                    lastSyncedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}

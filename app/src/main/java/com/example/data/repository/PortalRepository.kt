package com.example.data.repository

import com.example.data.remote.AnnouncementKategori
import com.example.data.remote.CitizenLetterRequestModel
import com.example.data.remote.CitizenProfileModel
import com.example.data.remote.CitizenReportKategori
import com.example.data.remote.CitizenReportModel
import com.example.data.remote.CitizenReportStatus
import com.example.data.remote.JabatanPerangkat
import com.example.data.remote.LetterRequestStatus
import com.example.data.remote.OperationType
import com.example.data.remote.PortalConstants
import com.example.data.remote.PortalRole
import com.example.data.remote.UserAccountSessionModel
import com.example.data.remote.VillageAnnouncementModel
import com.example.data.remote.VillageOfficialModel
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed interface PortalSessionState {
    data object Loading : PortalSessionState
    data object NeedsNikLogin : PortalSessionState
    data class Active(
        val uid: String,
        val role: PortalRole,
        val nik: String,
        val namaLengkap: String,
        val jabatan: String,
        val noKta: String
    ) : PortalSessionState
    data class Error(val message: String) : PortalSessionState
}

sealed interface NikLoginOutcome {
    data class Success(val role: PortalRole, val namaLengkap: String) : NikLoginOutcome
    data class NeedsCitizenRegistration(val nik: String) : NikLoginOutcome
    data class Failure(val message: String) : NikLoginOutcome
}

@OptIn(ExperimentalCoroutinesApi::class)
class PortalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val adminsCol get() = db.collection("admins")
    private val officialsCol get() = db.collection("village_officials")
    private val citizensCol get() = db.collection("citizen_profiles")
    private val userAccountsCol get() = db.collection("user_accounts")
    private val announcementsCol get() = db.collection("village_announcements")
    private val letterRequestsCol get() = db.collection("letter_requests")
    private val citizenReportsCol get() = db.collection("citizen_reports")

    fun normalizeNik(raw: String): String = raw.filter { it.isDigit() }.take(16)

    fun isValidNik(nik: String): Boolean = nik.length == 16 && nik.all { it.isDigit() }

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Harus masuk dengan akun Google terlebih dahulu.")

    fun observeSessionState(uid: String): Flow<PortalSessionState> {
        return userAccountsCol.document(uid)
            .snapshots()
            .map<DocumentSnapshot, DocumentSnapshot?> { it }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, "user_accounts/$uid")
                emit(null)
            }
            .flatMapLatest { snap ->
                val session = snap?.toObject(UserAccountSessionModel::class.java)
                val role = session?.toPortalRole()
                if (session == null || role == null) {
                    flowOf(PortalSessionState.NeedsNikLogin)
                } else {
                    when (role) {
                        PortalRole.ADMIN -> {
                            val currentUser = auth.currentUser
                            val isOwner = session.nik == PortalConstants.ADMIN_NIK &&
                                currentUser?.email?.equals(PortalConstants.ADMIN_EMAIL, ignoreCase = true) == true &&
                                currentUser.isEmailVerified
                            if (isOwner) {
                                flowOf(
                                    PortalSessionState.Active(
                                        uid = uid,
                                        role = PortalRole.ADMIN,
                                        nik = session.nik,
                                        namaLengkap = session.namaLengkap,
                                        jabatan = session.jabatan.ifBlank { "Admin / Pengelola Aplikasi" },
                                        noKta = ""
                                    )
                                )
                            } else {
                                flowOf(PortalSessionState.NeedsNikLogin)
                            }
                        }

                        PortalRole.PERANGKAT_DESA -> {
                            officialsCol.document(session.nik)
                                .snapshots()
                                .map<DocumentSnapshot, DocumentSnapshot?> { it }
                                .catch { err ->
                                    if (err is CancellationException) throw err
                                    handleFirestoreError(err, OperationType.GET, "village_officials/${session.nik}")
                                    emit(null)
                                }
                                .map { offSnap ->
                                    val official = offSnap?.toObject(VillageOfficialModel::class.java)
                                    if (official != null &&
                                        official.aktif &&
                                        (official.boundUid == uid || official.boundUid.isBlank())
                                    ) {
                                        PortalSessionState.Active(
                                            uid = uid,
                                            role = PortalRole.PERANGKAT_DESA,
                                            nik = official.nik,
                                            namaLengkap = official.namaLengkap,
                                            jabatan = official.jabatan,
                                            noKta = ""
                                        )
                                    } else {
                                        PortalSessionState.NeedsNikLogin
                                    }
                                }
                        }

                        PortalRole.KEAMANAN -> {
                            val cleanKta = session.noKta.trim()
                            if (cleanKta.length >= 3) {
                                flowOf(
                                    PortalSessionState.Active(
                                        uid = uid,
                                        role = PortalRole.KEAMANAN,
                                        nik = session.nik,
                                        namaLengkap = session.namaLengkap,
                                        jabatan = "Keamanan",
                                        noKta = cleanKta
                                    )
                                )
                            } else {
                                flowOf(PortalSessionState.NeedsNikLogin)
                            }
                        }

                        PortalRole.MASYARAKAT -> {
                            flowOf(
                                PortalSessionState.Active(
                                    uid = uid,
                                    role = PortalRole.MASYARAKAT,
                                    nik = session.nik,
                                    namaLengkap = session.namaLengkap,
                                    jabatan = "Masyarakat",
                                    noKta = ""
                                )
                            )
                        }
                    }
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(PortalSessionState.Error(err.localizedMessage ?: "Gagal memuat status sesi portal."))
            }
    }

    suspend fun loginWithNik(rawNik: String): NikLoginOutcome {
        val currentUser = auth.currentUser
            ?: return NikLoginOutcome.Failure("Sesi Google tidak ditemukan. Silakan masuk ulang.")
        val uid = currentUser.uid
        val nik = normalizeNik(rawNik)
        if (!isValidNik(nik)) {
            return NikLoginOutcome.Failure("NIK harus terdiri dari tepat 16 digit angka.")
        }

        return try {
            // 1. Admin / Pengelola Aplikasi check (NIK 1106142906000001 + owner Google account)
            if (nik == PortalConstants.ADMIN_NIK) {
                val email = currentUser.email.orEmpty().trim()
                if (!email.equals(PortalConstants.ADMIN_EMAIL, ignoreCase = true) || !currentUser.isEmailVerified) {
                    return NikLoginOutcome.Failure(
                        "NIK $nik adalah Pengelola Aplikasi (Admin). Gunakan akun Google resmi pengelola untuk mengakses mode Admin."
                    )
                }
                val adminName = currentUser.displayName
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.uppercase()
                    ?.take(120)
                    ?: PortalConstants.ADMIN_DEFAULT_NAME

                val adminRef = adminsCol.document(uid)
                val adminSnap = adminRef.get().await()
                if (!adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "uid" to uid,
                            "nik" to PortalConstants.ADMIN_NIK,
                            "email" to email.take(120),
                            "nama" to adminName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    adminRef.update(
                        mapOf(
                            "email" to email.take(120),
                            "nama" to adminName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                upsertUserAccountSession(
                    uid = uid,
                    role = PortalRole.ADMIN,
                    nik = nik,
                    namaLengkap = adminName,
                    jabatan = "Admin / Pengelola Aplikasi",
                    noKta = ""
                )
                return NikLoginOutcome.Success(PortalRole.ADMIN, adminName)
            }

            // 2. Check registered Perangkat Desa in /village_officials/{nik}
            val officialRef = officialsCol.document(nik)
            val officialSnap = officialRef.get().await()
            if (officialSnap.exists()) {
                val official = officialSnap.toObject(VillageOfficialModel::class.java)
                    ?: return NikLoginOutcome.Failure("Data perangkat desa tidak valid.")
                if (!official.aktif) {
                    return NikLoginOutcome.Failure(
                        "Akses NIK ini sedang dinonaktifkan oleh Admin Desa. Silakan hubungi pengelola aplikasi."
                    )
                }
                if (official.boundUid.isNotBlank() && official.boundUid != uid) {
                    return NikLoginOutcome.Failure(
                        "NIK perangkat ${official.namaLengkap} sudah terhubung dengan akun Google lain. Hubungi Admin untuk reset perangkat."
                    )
                }
                if (official.boundUid.isBlank()) {
                    officialRef.update(
                        mapOf(
                            "boundUid" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                upsertUserAccountSession(
                    uid = uid,
                    role = PortalRole.PERANGKAT_DESA,
                    nik = nik,
                    namaLengkap = official.namaLengkap,
                    jabatan = official.jabatan,
                    noKta = ""
                )
                return NikLoginOutcome.Success(PortalRole.PERANGKAT_DESA, official.namaLengkap)
            }

            // 3. Not Perangkat Desa -> check if Citizen already registered in /citizen_profiles/{nik}
            val citizenSnap = citizensCol.document(nik).get().await()
            if (citizenSnap.exists()) {
                val citizen = citizenSnap.toObject(CitizenProfileModel::class.java)
                    ?: return NikLoginOutcome.NeedsCitizenRegistration(nik)
                if (citizen.uid.isNotBlank() && citizen.uid != uid) {
                    return NikLoginOutcome.Failure(
                        "NIK $nik sudah terdaftar pada akun warga lain. Gunakan akun Google Anda sebelumnya."
                    )
                }
                val savedKta = citizen.noKta.trim().take(40)
                val assignedRole = if (savedKta.length >= 3) {
                    PortalRole.KEAMANAN
                } else {
                    PortalRole.MASYARAKAT
                }
                val assignedJabatan = if (assignedRole == PortalRole.KEAMANAN) "Keamanan" else "Masyarakat"
                upsertUserAccountSession(
                    uid = uid,
                    role = assignedRole,
                    nik = citizen.nik,
                    namaLengkap = citizen.namaLengkap,
                    jabatan = assignedJabatan,
                    noKta = if (assignedRole == PortalRole.KEAMANAN) savedKta else ""
                )
                return NikLoginOutcome.Success(assignedRole, citizen.namaLengkap)
            }

            // 4. First-time Masyarakat / Keamanan -> ask Nama Lengkap + NIK + optional No. KTA
            NikLoginOutcome.NeedsCitizenRegistration(nik)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "loginWithNik/$nik")
            NikLoginOutcome.Failure(e.localizedMessage ?: "Gagal memverifikasi NIK ke server.")
        }
    }

    suspend fun registerCitizen(
        rawNama: String,
        rawNik: String,
        rawKta: String
    ): NikLoginOutcome {
        val currentUser = auth.currentUser
            ?: return NikLoginOutcome.Failure("Sesi Google tidak ditemukan.")
        val uid = currentUser.uid
        val nama = rawNama.trim().uppercase().take(120)
        val nik = normalizeNik(rawNik)
        val noKta = rawKta.trim().uppercase().take(40)

        if (nama.length < 2) {
            return NikLoginOutcome.Failure("Nama lengkap minimal 2 karakter.")
        }
        if (!isValidNik(nik)) {
            return NikLoginOutcome.Failure("NIK harus terdiri dari 16 digit angka.")
        }
        if (noKta.isNotEmpty() && noKta.length < 3) {
            return NikLoginOutcome.Failure("Jika mengisi Nomor KTA untuk login Keamanan, minimal 3 karakter (atau kosongkan untuk login Masyarakat).")
        }
        if (nik == PortalConstants.ADMIN_NIK) {
            return NikLoginOutcome.Failure("NIK ini terdaftar sebagai Admin Aplikasi.")
        }

        val assignedRole = if (noKta.isNotEmpty()) PortalRole.KEAMANAN else PortalRole.MASYARAKAT
        val assignedJabatan = if (assignedRole == PortalRole.KEAMANAN) "Keamanan" else "Masyarakat"

        return try {
            val officialCheck = officialsCol.document(nik).get().await()
            if (officialCheck.exists()) {
                return NikLoginOutcome.Failure("NIK ini terdaftar sebagai Perangkat Desa. Gunakan menu masuk NIK.")
            }

            val profileRef = citizensCol.document(nik)
            val existing = profileRef.get().await()
            if (existing.exists()) {
                val existingModel = existing.toObject(CitizenProfileModel::class.java)
                if (existingModel != null && existingModel.uid != uid) {
                    return NikLoginOutcome.Failure("NIK ini sudah didaftarkan oleh akun Google lain.")
                }
                profileRef.update(
                    mapOf(
                        "namaLengkap" to nama,
                        "noKta" to noKta,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                profileRef.set(
                    mapOf(
                        "uid" to uid,
                        "nik" to nik,
                        "namaLengkap" to nama,
                        "noKta" to noKta,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            upsertUserAccountSession(
                uid = uid,
                role = assignedRole,
                nik = nik,
                namaLengkap = nama,
                jabatan = assignedJabatan,
                noKta = noKta
            )
            NikLoginOutcome.Success(assignedRole, nama)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "citizen_profiles/$nik")
            NikLoginOutcome.Failure(e.localizedMessage ?: "Gagal mendaftarkan akun.")
        }
    }

    suspend fun switchNikSession(): Result<Unit> {
        return try {
            val uid = requireUid()
            userAccountsCol.document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "user_accounts")
            Result.failure(e)
        }
    }

    private suspend fun upsertUserAccountSession(
        uid: String,
        role: PortalRole,
        nik: String,
        namaLengkap: String,
        jabatan: String,
        noKta: String
    ) {
        val ref = userAccountsCol.document(uid)
        val snap = ref.get().await()
        val cleanName = namaLengkap.trim().take(120)
        val cleanJabatan = jabatan.trim().take(80)
        val cleanKta = noKta.trim().take(40)
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "uid" to uid,
                    "role" to role.wireValue,
                    "nik" to nik,
                    "namaLengkap" to cleanName,
                    "jabatan" to cleanJabatan,
                    "noKta" to cleanKta,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "role" to role.wireValue,
                    "nik" to nik,
                    "namaLengkap" to cleanName,
                    "jabatan" to cleanJabatan,
                    "noKta" to cleanKta,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- Admin: Manage Perangkat Desa ---

    fun observeAllOfficials(): Flow<List<VillageOfficialModel>> {
        return officialsCol
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "village_officials")
            }
            .map { snap ->
                snap.toObjects(
                    VillageOfficialModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.namaLengkap }
            }
    }

    suspend fun saveOfficial(
        rawNik: String,
        rawNama: String,
        jabatan: JabatanPerangkat,
        rawDusunTugas: String,
        aktif: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val nik = normalizeNik(rawNik)
            val nama = rawNama.trim().uppercase().take(120)
            val dusun = rawDusunTugas.trim().take(60)
            require(isValidNik(nik)) { "NIK harus 16 digit angka." }
            require(nik != PortalConstants.ADMIN_NIK) { "NIK Pengelola Aplikasi tidak perlu ditambahkan sebagai perangkat." }
            require(nama.length >= 2) { "Nama lengkap perangkat minimal 2 karakter." }

            val docRef = officialsCol.document(nik)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "nik" to nik,
                        "namaLengkap" to nama,
                        "jabatan" to jabatan.label,
                        "dusunTugas" to dusun,
                        "aktif" to aktif,
                        "boundUid" to "",
                        "addedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "namaLengkap" to nama,
                        "jabatan" to jabatan.label,
                        "dusunTugas" to dusun,
                        "aktif" to aktif,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "village_officials")
            Result.failure(e)
        }
    }

    suspend fun toggleOfficialActive(nik: String, active: Boolean): Result<Unit> {
        return try {
            requireUid()
            officialsCol.document(nik).update(
                mapOf(
                    "aktif" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "village_officials/$nik")
            Result.failure(e)
        }
    }

    suspend fun resetOfficialDeviceBinding(nik: String): Result<Unit> {
        return try {
            requireUid()
            officialsCol.document(nik).update(
                mapOf(
                    "boundUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "village_officials/$nik")
            Result.failure(e)
        }
    }

    suspend fun deleteOfficial(nik: String): Result<Unit> {
        return try {
            requireUid()
            officialsCol.document(nik).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "village_officials/$nik")
            Result.failure(e)
        }
    }

    // --- Announcements / Agenda Desa ---

    fun observeAnnouncements(): Flow<List<VillageAnnouncementModel>> {
        return announcementsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "village_announcements")
            }
            .map { snap ->
                snap.toObjects(
                    VillageAnnouncementModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    suspend fun saveAnnouncement(
        existingId: String?,
        judul: String,
        kategori: AnnouncementKategori,
        isi: String,
        tanggalKegiatan: String,
        lokasi: String,
        penting: Boolean,
        authorName: String,
        authorJabatan: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanJudul = judul.trim().take(140)
            val cleanIsi = isi.trim().take(2000)
            require(cleanJudul.length >= 3) { "Judul informasi minimal 3 karakter." }
            require(cleanIsi.length >= 5) { "Isi informasi minimal 5 karakter." }

            if (existingId.isNullOrBlank()) {
                val newId = "info_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                announcementsCol.document(newId).set(
                    mapOf(
                        "judul" to cleanJudul,
                        "kategori" to kategori.label,
                        "isi" to cleanIsi,
                        "tanggalKegiatan" to tanggalKegiatan.trim().take(60),
                        "lokasi" to lokasi.trim().take(120),
                        "authorUid" to uid,
                        "authorName" to authorName.trim().ifBlank { "Perangkat Desa" }.take(120),
                        "authorJabatan" to authorJabatan.trim().ifBlank { "Perangkat Desa" }.take(80),
                        "penting" to penting,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                announcementsCol.document(existingId).update(
                    mapOf(
                        "judul" to cleanJudul,
                        "kategori" to kategori.label,
                        "isi" to cleanIsi,
                        "tanggalKegiatan" to tanggalKegiatan.trim().take(60),
                        "lokasi" to lokasi.trim().take(120),
                        "penting" to penting,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "village_announcements")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        return try {
            requireUid()
            announcementsCol.document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "village_announcements/$id")
            Result.failure(e)
        }
    }

    // --- Citizen Letter Requests ---

    fun observeMyLetterRequests(uid: String): Flow<List<CitizenLetterRequestModel>> {
        return letterRequestsCol
            .whereEqualTo("applicantUid", uid)
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "letter_requests?applicantUid=$uid")
            }
            .map { snap ->
                snap.toObjects(
                    CitizenLetterRequestModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeAllLetterRequests(): Flow<List<CitizenLetterRequestModel>> {
        return letterRequestsCol
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "letter_requests")
            }
            .map { snap ->
                snap.toObjects(
                    CitizenLetterRequestModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    suspend fun submitLetterRequest(
        applicantNik: String,
        applicantNama: String,
        applicantKta: String,
        jenisSurat: String,
        keperluan: String,
        catatanPemohon: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanJenis = jenisSurat.trim().take(100)
            val cleanKeperluan = keperluan.trim().take(300)
            require(cleanJenis.length >= 3) { "Pilih jenis surat yang diajukan." }
            require(cleanKeperluan.length >= 3) { "Isi keperluan pengajuan surat minimal 3 karakter." }

            val reqId = "req_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            letterRequestsCol.document(reqId).set(
                mapOf(
                    "applicantUid" to uid,
                    "applicantNik" to applicantNik,
                    "applicantNama" to applicantNama.trim().take(120),
                    "applicantKta" to applicantKta.trim().take(40),
                    "jenisSurat" to cleanJenis,
                    "keperluan" to cleanKeperluan,
                    "catatanPemohon" to catatanPemohon.trim().take(400),
                    "status" to LetterRequestStatus.PENDING.wireValue,
                    "nomorSuratTerbit" to "",
                    "tanggapanPerangkat" to "",
                    "handledByUid" to "",
                    "handledByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "letter_requests")
            Result.failure(e)
        }
    }

    suspend fun updateLetterRequestStatus(
        requestId: String,
        status: LetterRequestStatus,
        nomorSuratTerbit: String,
        tanggapanPerangkat: String,
        handledByName: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            letterRequestsCol.document(requestId).update(
                mapOf(
                    "status" to status.wireValue,
                    "nomorSuratTerbit" to nomorSuratTerbit.trim().take(80),
                    "tanggapanPerangkat" to tanggapanPerangkat.trim().take(400),
                    "handledByUid" to uid,
                    "handledByName" to handledByName.trim().ifBlank { "Perangkat Desa" }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "letter_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteLetterRequest(requestId: String): Result<Unit> {
        return try {
            requireUid()
            letterRequestsCol.document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "letter_requests/$requestId")
            Result.failure(e)
        }
    }

    // --- Citizen Reports ---

    fun observeMyReports(uid: String): Flow<List<CitizenReportModel>> {
        return citizenReportsCol
            .whereEqualTo("reporterUid", uid)
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "citizen_reports?reporterUid=$uid")
            }
            .map { snap ->
                snap.toObjects(
                    CitizenReportModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeAllReports(): Flow<List<CitizenReportModel>> {
        return citizenReportsCol
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "citizen_reports")
            }
            .map { snap ->
                snap.toObjects(
                    CitizenReportModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeSecurityReports(): Flow<List<CitizenReportModel>> {
        return citizenReportsCol
            .whereEqualTo("kategori", CitizenReportKategori.KEAMANAN.label)
            .snapshots()
            .catch { error ->
                handleFirestoreError(error, OperationType.LIST, "citizen_reports?kategori=Keamanan")
            }
            .map { snap ->
                snap.toObjects(
                    CitizenReportModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    suspend fun submitCitizenReport(
        reporterNik: String,
        reporterNama: String,
        reporterKta: String,
        kategori: CitizenReportKategori,
        judul: String,
        lokasi: String,
        isiLaporan: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanJudul = judul.trim().take(140)
            val cleanIsi = isiLaporan.trim().take(1500)
            require(cleanJudul.length >= 3) { "Judul laporan minimal 3 karakter." }
            require(cleanIsi.length >= 5) { "Uraian laporan minimal 5 karakter." }

            val repId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            citizenReportsCol.document(repId).set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterNik" to reporterNik,
                    "reporterNama" to reporterNama.trim().take(120),
                    "reporterKta" to reporterKta.trim().take(40),
                    "kategori" to kategori.label,
                    "judul" to cleanJudul,
                    "lokasi" to lokasi.trim().take(120),
                    "isiLaporan" to cleanIsi,
                    "status" to CitizenReportStatus.TERKIRIM.wireValue,
                    "tanggapanPerangkat" to "",
                    "handledByUid" to "",
                    "handledByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "citizen_reports")
            Result.failure(e)
        }
    }

    suspend fun updateCitizenReportStatus(
        reportId: String,
        status: CitizenReportStatus,
        tanggapanPerangkat: String,
        handledByName: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            citizenReportsCol.document(reportId).update(
                mapOf(
                    "status" to status.wireValue,
                    "tanggapanPerangkat" to tanggapanPerangkat.trim().take(500),
                    "handledByUid" to uid,
                    "handledByName" to handledByName.trim().ifBlank { "Perangkat Desa" }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "citizen_reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun deleteCitizenReport(reportId: String): Result<Unit> {
        return try {
            requireUid()
            citizenReportsCol.document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "citizen_reports/$reportId")
            Result.failure(e)
        }
    }
}

package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import com.example.data.local.PendudukEntity
import com.example.data.local.SuratEntity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

object PortalConstants {
    const val ADMIN_NIK = "1106142906000001"
    const val ADMIN_EMAIL = "mfaizzaturriza29@gmail.com"
    const val ADMIN_DEFAULT_NAME = "M. FAIZZATURRIZA"
    const val GAMPONG_DOC_ID = "lon_baroh"
}

enum class PortalRole(val wireValue: String, val label: String) {
    ADMIN("admin", "Admin / Pengelola"),
    PERANGKAT_DESA("perangkat", "Perangkat Desa"),
    KEAMANAN("keamanan", "Keamanan"),
    MASYARAKAT("masyarakat", "Masyarakat");

    val isOfficialOrAdmin: Boolean
        get() = this == ADMIN || this == PERANGKAT_DESA

    val isKeamanan: Boolean
        get() = this == KEAMANAN

    companion object {
        fun fromWire(value: String?): PortalRole? =
            entries.firstOrNull { it.wireValue == value }
    }
}

enum class JabatanPerangkat(val label: String) {
    KADES("Kepala Desa (Kades / Keuchik)"),
    SEKDES("Sekretaris Desa (Sekdes)"),
    KAUR_KEUANGAN("Kaur Keuangan"),
    KASI_PEMERINTAHAN("Kasi Pemerintahan"),
    KASI_PELAYANAN("Kasi Pelayanan"),
    KAUR_PEMBANGUNAN("Kaur Pembangunan"),
    KEPALA_DUSUN("Kepala Dusun"),
    KETUA_PEMUDA("Ketua Pemuda"),
    BABINSA("Babinsa"),
    BHABINKAMTIBMAS("Bhabinkamtibmas");

    companion object {
        fun fromLabel(label: String): JabatanPerangkat =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) } ?: KASI_PELAYANAN
    }
}

enum class AnnouncementKategori(val label: String) {
    AGENDA("Agenda"),
    PENGUMUMAN("Pengumuman"),
    PELAYANAN("Pelayanan"),
    BANTUAN("Bantuan"),
    KEAMANAN("Keamanan");

    companion object {
        fun fromLabel(label: String): AnnouncementKategori =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) } ?: PENGUMUMAN
    }
}

enum class LetterRequestStatus(val wireValue: String, val label: String) {
    PENDING("pending", "Menunggu"),
    DIPROSES("diproses", "Diproses"),
    SELESAI("selesai", "Selesai / Terbit"),
    DITOLAK("ditolak", "Ditolak");

    companion object {
        fun fromWire(value: String?): LetterRequestStatus =
            entries.firstOrNull { it.wireValue == value } ?: PENDING
    }
}

enum class CitizenReportKategori(val label: String) {
    INFRASTRUKTUR("Infrastruktur"),
    KEAMANAN("Keamanan & Ketertiban"),
    KEBERSIHAN("Kebersihan"),
    SOSIAL("Sosial"),
    PELAYANAN("Pelayanan"),
    LAINNYA("Lainnya");

    companion object {
        fun fromLabel(label: String): CitizenReportKategori =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) } ?: LAINNYA
    }
}

enum class CitizenReportStatus(val wireValue: String, val label: String) {
    TERKIRIM("terkirim", "Terkirim"),
    DITINJAU("ditinjau", "Ditinjau"),
    SELESAI("selesai", "Selesai"),
    DITOLAK("ditolak", "Ditolak");

    companion object {
        fun fromWire(value: String?): CitizenReportStatus =
            entries.firstOrNull { it.wireValue == value } ?: TERKIRIM
    }
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class VillageOfficialModel(
    @DocumentId val id: String = "",
    val nik: String = "",
    val namaLengkap: String = "",
    val jabatan: String = JabatanPerangkat.KASI_PELAYANAN.label,
    val dusunTugas: String = "",
    val aktif: Boolean = true,
    val boundUid: String = "",
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CitizenProfileModel(
    @DocumentId val id: String = "",
    val uid: String = "",
    val nik: String = "",
    val namaLengkap: String = "",
    val noKta: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAccountSessionModel(
    @DocumentId val id: String = "",
    val uid: String = "",
    val role: String = PortalRole.MASYARAKAT.wireValue,
    val nik: String = "",
    val namaLengkap: String = "",
    val jabatan: String = "",
    val noKta: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPortalRole(): PortalRole? = PortalRole.fromWire(role)
}

@Keep
@IgnoreExtraProperties
data class VillageAnnouncementModel(
    @DocumentId val id: String = "",
    val judul: String = "",
    val kategori: String = AnnouncementKategori.PENGUMUMAN.label,
    val isi: String = "",
    val tanggalKegiatan: String = "",
    val lokasi: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorJabatan: String = "",
    val penting: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CitizenLetterRequestModel(
    @DocumentId val id: String = "",
    val applicantUid: String = "",
    val applicantNik: String = "",
    val applicantNama: String = "",
    val applicantKta: String = "",
    val jenisSurat: String = "",
    val keperluan: String = "",
    val catatanPemohon: String = "",
    val status: String = LetterRequestStatus.PENDING.wireValue,
    val nomorSuratTerbit: String = "",
    val tanggapanPerangkat: String = "",
    val handledByUid: String = "",
    val handledByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CitizenReportModel(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterNik: String = "",
    val reporterNama: String = "",
    val reporterKta: String = "",
    val kategori: String = CitizenReportKategori.LAINNYA.label,
    val judul: String = "",
    val lokasi: String = "",
    val isiLaporan: String = "",
    val status: String = CitizenReportStatus.TERKIRIM.wireValue,
    val tanggapanPerangkat: String = "",
    val handledByUid: String = "",
    val handledByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SeedMetaCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seededComplete: Boolean = false,
    val totalSeeded: Long = 0L,
    val sourceFile: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GampongResidentCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val noUrut: Long = 0L,
    val namaLengkap: String = "",
    val nik: String = "",
    val noKk: String = "",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val jenisKelamin: String = "Lk",
    val shdk: String = "",
    val agama: String = "ISLAM",
    val pendidikan: String = "",
    val pekerjaan: String = "",
    val namaAyah: String = "",
    val namaIbu: String = "",
    val alamat: String = "",
    val rtRw: String = "000/000",
    val dusun: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(localUserId: String): PendudukEntity {
        return PendudukEntity(
            id = id,
            userId = localUserId,
            noUrut = noUrut.toInt(),
            namaLengkap = namaLengkap,
            nik = nik,
            noKk = noKk,
            tempatLahir = tempatLahir,
            tanggalLahir = tanggalLahir,
            jenisKelamin = if (jenisKelamin == "Pr") "Pr" else "Lk",
            shdk = shdk,
            agama = agama,
            pendidikan = pendidikan,
            pekerjaan = pekerjaan,
            namaAyah = namaAyah,
            namaIbu = namaIbu,
            alamat = alamat,
            rtRw = rtRw,
            dusun = dusun,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ResidentCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val noUrut: Long = 0L,
    val namaLengkap: String = "",
    val nik: String = "",
    val noKk: String = "",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val jenisKelamin: String = "Lk",
    val shdk: String = "",
    val agama: String = "ISLAM",
    val pendidikan: String = "",
    val pekerjaan: String = "",
    val namaAyah: String = "",
    val namaIbu: String = "",
    val alamat: String = "",
    val rtRw: String = "000/000",
    val dusun: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(ownerUid: String): PendudukEntity {
        return PendudukEntity(
            id = id,
            userId = ownerUid,
            noUrut = noUrut.toInt(),
            namaLengkap = namaLengkap,
            nik = nik,
            noKk = noKk,
            tempatLahir = tempatLahir,
            tanggalLahir = tanggalLahir,
            jenisKelamin = if (jenisKelamin == "Pr") "Pr" else "Lk",
            shdk = shdk,
            agama = agama,
            pendidikan = pendidikan,
            pekerjaan = pekerjaan,
            namaAyah = namaAyah,
            namaIbu = namaIbu,
            alamat = alamat,
            rtRw = rtRw,
            dusun = dusun,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VillageResidentCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val noUrut: Long = 0L,
    val namaLengkap: String = "",
    val nik: String = "",
    val noKk: String = "",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val jenisKelamin: String = "Lk",
    val shdk: String = "",
    val agama: String = "ISLAM",
    val pendidikan: String = "",
    val pekerjaan: String = "",
    val namaAyah: String = "",
    val namaIbu: String = "",
    val alamat: String = "",
    val rtRw: String = "000/000",
    val dusun: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(localUserId: String): PendudukEntity {
        return PendudukEntity(
            id = id,
            userId = localUserId,
            noUrut = noUrut.toInt(),
            namaLengkap = namaLengkap,
            nik = nik,
            noKk = noKk,
            tempatLahir = tempatLahir,
            tanggalLahir = tanggalLahir,
            jenisKelamin = if (jenisKelamin == "Pr") "Pr" else "Lk",
            shdk = shdk,
            agama = agama,
            pendidikan = pendidikan,
            pekerjaan = pekerjaan,
            namaAyah = namaAyah,
            namaIbu = namaIbu,
            alamat = alamat,
            rtRw = rtRw,
            dusun = dusun,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

fun PendudukEntity.toCreateCloudMap(uid: String): Map<String, Any> = mapOf(
    "userId" to uid,
    "noUrut" to noUrut.toLong(),
    "namaLengkap" to namaLengkap.take(120),
    "nik" to nik.take(32),
    "noKk" to noKk.take(32),
    "tempatLahir" to tempatLahir.take(80),
    "tanggalLahir" to tanggalLahir.take(20),
    "jenisKelamin" to if (jenisKelamin == "Pr") "Pr" else "Lk",
    "shdk" to shdk.take(60),
    "agama" to agama.take(40),
    "pendidikan" to pendidikan.take(80),
    "pekerjaan" to pekerjaan.take(80),
    "namaAyah" to namaAyah.take(120),
    "namaIbu" to namaIbu.take(120),
    "alamat" to alamat.take(200),
    "rtRw" to rtRw.take(20),
    "dusun" to dusun.take(60),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun PendudukEntity.toUpdateCloudMap(): Map<String, Any> = mapOf(
    "noUrut" to noUrut.toLong(),
    "namaLengkap" to namaLengkap.take(120),
    "nik" to nik.take(32),
    "noKk" to noKk.take(32),
    "tempatLahir" to tempatLahir.take(80),
    "tanggalLahir" to tanggalLahir.take(20),
    "jenisKelamin" to if (jenisKelamin == "Pr") "Pr" else "Lk",
    "shdk" to shdk.take(60),
    "agama" to agama.take(40),
    "pendidikan" to pendidikan.take(80),
    "pekerjaan" to pekerjaan.take(80),
    "namaAyah" to namaAyah.take(120),
    "namaIbu" to namaIbu.take(120),
    "alamat" to alamat.take(200),
    "rtRw" to rtRw.take(20),
    "dusun" to dusun.take(60),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun PendudukEntity.toGampongCreateCloudMap(uid: String): Map<String, Any> =
    toCreateCloudMap(uid) + mapOf("updatedByUid" to uid)

fun PendudukEntity.toGampongUpdateCloudMap(uid: String): Map<String, Any> =
    toUpdateCloudMap() + mapOf("updatedByUid" to uid)

fun PendudukEntity.toVillageCreateCloudMap(uid: String, memberUids: List<String>): Map<String, Any> =
    toCreateCloudMap(uid) + mapOf(
        "updatedByUid" to uid,
        "memberUids" to memberUids
    )

fun PendudukEntity.toVillageUpdateCloudMap(uid: String, memberUids: List<String>): Map<String, Any> =
    toUpdateCloudMap() + mapOf(
        "updatedByUid" to uid,
        "memberUids" to memberUids
    )

@Keep
@IgnoreExtraProperties
data class GampongLetterCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val nomorSurat: String = "",
    val jenisSurat: String = "",
    val pendudukId: String = "",
    val namaPemohon: String = "",
    val nikPemohon: String = "",
    val noKkPemohon: String = "",
    val tempatTanggalLahir: String = "",
    val jenisKelamin: String = "",
    val agama: String = "",
    val pekerjaan: String = "",
    val alamatPemohon: String = "",
    val dusunPemohon: String = "",
    val keperluan: String = "",
    val keteranganTambahan: String = "",
    val namaPejabat: String = "",
    val jabatanPejabat: String = "",
    val tanggalSurat: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(localUserId: String): SuratEntity {
        return SuratEntity(
            id = id,
            userId = localUserId,
            nomorSurat = nomorSurat,
            jenisSurat = jenisSurat,
            pendudukId = pendudukId,
            namaPemohon = namaPemohon,
            nikPemohon = nikPemohon,
            noKkPemohon = noKkPemohon,
            tempatTanggalLahir = tempatTanggalLahir,
            jenisKelamin = jenisKelamin,
            agama = agama,
            pekerjaan = pekerjaan,
            alamatPemohon = alamatPemohon,
            dusunPemohon = dusunPemohon,
            keperluan = keperluan,
            keteranganTambahan = keteranganTambahan,
            namaPejabat = namaPejabat,
            jabatanPejabat = jabatanPejabat,
            tanggalSurat = tanggalSurat,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LetterCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nomorSurat: String = "",
    val jenisSurat: String = "",
    val pendudukId: String = "",
    val namaPemohon: String = "",
    val nikPemohon: String = "",
    val noKkPemohon: String = "",
    val tempatTanggalLahir: String = "",
    val jenisKelamin: String = "",
    val agama: String = "",
    val pekerjaan: String = "",
    val alamatPemohon: String = "",
    val dusunPemohon: String = "",
    val keperluan: String = "",
    val keteranganTambahan: String = "",
    val namaPejabat: String = "",
    val jabatanPejabat: String = "",
    val tanggalSurat: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(ownerUid: String): SuratEntity {
        return SuratEntity(
            id = id,
            userId = ownerUid,
            nomorSurat = nomorSurat,
            jenisSurat = jenisSurat,
            pendudukId = pendudukId,
            namaPemohon = namaPemohon,
            nikPemohon = nikPemohon,
            noKkPemohon = noKkPemohon,
            tempatTanggalLahir = tempatTanggalLahir,
            jenisKelamin = jenisKelamin,
            agama = agama,
            pekerjaan = pekerjaan,
            alamatPemohon = alamatPemohon,
            dusunPemohon = dusunPemohon,
            keperluan = keperluan,
            keteranganTambahan = keteranganTambahan,
            namaPejabat = namaPejabat,
            jabatanPejabat = jabatanPejabat,
            tanggalSurat = tanggalSurat,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VillageLetterCloudModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val nomorSurat: String = "",
    val jenisSurat: String = "",
    val pendudukId: String = "",
    val namaPemohon: String = "",
    val nikPemohon: String = "",
    val noKkPemohon: String = "",
    val tempatTanggalLahir: String = "",
    val jenisKelamin: String = "",
    val agama: String = "",
    val pekerjaan: String = "",
    val alamatPemohon: String = "",
    val dusunPemohon: String = "",
    val keperluan: String = "",
    val keteranganTambahan: String = "",
    val namaPejabat: String = "",
    val jabatanPejabat: String = "",
    val tanggalSurat: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(localUserId: String): SuratEntity {
        return SuratEntity(
            id = id,
            userId = localUserId,
            nomorSurat = nomorSurat,
            jenisSurat = jenisSurat,
            pendudukId = pendudukId,
            namaPemohon = namaPemohon,
            nikPemohon = nikPemohon,
            noKkPemohon = noKkPemohon,
            tempatTanggalLahir = tempatTanggalLahir,
            jenisKelamin = jenisKelamin,
            agama = agama,
            pekerjaan = pekerjaan,
            alamatPemohon = alamatPemohon,
            dusunPemohon = dusunPemohon,
            keperluan = keperluan,
            keteranganTambahan = keteranganTambahan,
            namaPejabat = namaPejabat,
            jabatanPejabat = jabatanPejabat,
            tanggalSurat = tanggalSurat,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            syncPending = false
        )
    }
}

fun SuratEntity.toCreateCloudMap(uid: String): Map<String, Any> = mapOf(
    "userId" to uid,
    "nomorSurat" to nomorSurat.take(80),
    "jenisSurat" to jenisSurat.take(100),
    "pendudukId" to pendudukId.take(128),
    "namaPemohon" to namaPemohon.take(120),
    "nikPemohon" to nikPemohon.take(32),
    "noKkPemohon" to noKkPemohon.take(32),
    "tempatTanggalLahir" to tempatTanggalLahir.take(120),
    "jenisKelamin" to jenisKelamin.take(20),
    "agama" to agama.take(40),
    "pekerjaan" to pekerjaan.take(80),
    "alamatPemohon" to alamatPemohon.take(200),
    "dusunPemohon" to dusunPemohon.take(60),
    "keperluan" to keperluan.take(300),
    "keteranganTambahan" to keteranganTambahan.take(400),
    "namaPejabat" to namaPejabat.take(120),
    "jabatanPejabat" to jabatanPejabat.take(120),
    "tanggalSurat" to tanggalSurat.take(40),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun SuratEntity.toUpdateCloudMap(): Map<String, Any> = mapOf(
    "nomorSurat" to nomorSurat.take(80),
    "jenisSurat" to jenisSurat.take(100),
    "pendudukId" to pendudukId.take(128),
    "namaPemohon" to namaPemohon.take(120),
    "nikPemohon" to nikPemohon.take(32),
    "noKkPemohon" to noKkPemohon.take(32),
    "tempatTanggalLahir" to tempatTanggalLahir.take(120),
    "jenisKelamin" to jenisKelamin.take(20),
    "agama" to agama.take(40),
    "pekerjaan" to pekerjaan.take(80),
    "alamatPemohon" to alamatPemohon.take(200),
    "dusunPemohon" to dusunPemohon.take(60),
    "keperluan" to keperluan.take(300),
    "keteranganTambahan" to keteranganTambahan.take(400),
    "namaPejabat" to namaPejabat.take(120),
    "jabatanPejabat" to jabatanPejabat.take(120),
    "tanggalSurat" to tanggalSurat.take(40),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun SuratEntity.toGampongCreateCloudMap(uid: String): Map<String, Any> =
    toCreateCloudMap(uid) + mapOf("updatedByUid" to uid)

fun SuratEntity.toGampongUpdateCloudMap(uid: String): Map<String, Any> =
    toUpdateCloudMap() + mapOf("updatedByUid" to uid)

fun SuratEntity.toVillageCreateCloudMap(uid: String, memberUids: List<String>): Map<String, Any> =
    toCreateCloudMap(uid) + mapOf(
        "updatedByUid" to uid,
        "memberUids" to memberUids
    )

fun SuratEntity.toVillageUpdateCloudMap(uid: String, memberUids: List<String>): Map<String, Any> =
    toUpdateCloudMap() + mapOf(
        "updatedByUid" to uid,
        "memberUids" to memberUids
    )

@Keep
@IgnoreExtraProperties
data class VillageCodeCloudModel(
    @DocumentId val id: String = "",
    val villageId: String = "",
    val ownerId: String = "",
    val villageName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VillageWorkspaceCloudModel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val villageName: String = "",
    val joinCode: String = "",
    val memberUids: List<String> = emptyList(),
    val seededComplete: Boolean = false,
    val totalSeeded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinRequestCloudModel(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val displayName: String = "",
    val email: String = "",
    val joinCode: String = "",
    val villageOwnerId: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

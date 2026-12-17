package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "penduduk",
    indices = [Index(value = ["userId"]), Index(value = ["noKk"])]
)
data class PendudukEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val noUrut: Int,
    val namaLengkap: String,
    val nik: String,
    val noKk: String,
    val tempatLahir: String,
    val tanggalLahir: String,
    val jenisKelamin: String,
    val shdk: String,
    val agama: String,
    val pendidikan: String,
    val pekerjaan: String,
    val namaAyah: String,
    val namaIbu: String,
    val alamat: String,
    val rtRw: String,
    val dusun: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val syncPending: Boolean = false
)

@Entity(
    tableName = "surat_pengantar",
    indices = [Index(value = ["userId"])]
)
data class SuratEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val nomorSurat: String,
    val jenisSurat: String,
    val pendudukId: String,
    val namaPemohon: String,
    val nikPemohon: String,
    val noKkPemohon: String,
    val tempatTanggalLahir: String,
    val jenisKelamin: String,
    val agama: String,
    val pekerjaan: String,
    val alamatPemohon: String,
    val dusunPemohon: String,
    val keperluan: String,
    val keteranganTambahan: String,
    val namaPejabat: String,
    val jabatanPejabat: String,
    val tanggalSurat: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val syncPending: Boolean = false
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val userId: String,
    val seededFromPdf: Boolean,
    val lastSyncedAtMillis: Long,
    val cloudSeeded: Boolean = false,
    val activeVillageId: String = "",
    val activeJoinCode: String = "",
    val isVillageOwner: Boolean = false
)

@Entity(tableName = "deleted_sync")
data class DeletedSyncEntity(
    @PrimaryKey val key: String,
    val userId: String,
    val collectionType: String,
    val docId: String,
    val villageId: String,
    val deletedAtMillis: Long
)

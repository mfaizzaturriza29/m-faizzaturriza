package com.example.data.local

import android.content.Context
import org.json.JSONArray
import java.util.Locale

class SeedDataLoader(private val context: Context) {

    fun loadInitialResidents(userId: String): List<PendudukEntity> {
        val jsonText = context.assets.open("penduduk_lon_baroh.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val array = JSONArray(jsonText)
        val now = System.currentTimeMillis()
        val list = ArrayList<PendudukEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val noUrut = obj.getInt("no")
            val docId = String.format(Locale.US, "warga_%03d", noUrut)
            list.add(
                PendudukEntity(
                    id = docId,
                    userId = userId,
                    noUrut = noUrut,
                    namaLengkap = obj.optString("namaLengkap", ""),
                    nik = obj.optString("nik", ""),
                    noKk = obj.optString("noKk", ""),
                    tempatLahir = obj.optString("tempatLahir", ""),
                    tanggalLahir = obj.optString("tanggalLahir", ""),
                    jenisKelamin = obj.optString("jenisKelamin", "Lk"),
                    shdk = obj.optString("shdk", ""),
                    agama = obj.optString("agama", "ISLAM"),
                    pendidikan = obj.optString("pendidikan", ""),
                    pekerjaan = obj.optString("pekerjaan", ""),
                    namaAyah = obj.optString("namaAyah", ""),
                    namaIbu = obj.optString("namaIbu", ""),
                    alamat = obj.optString("alamat", ""),
                    rtRw = obj.optString("rtRw", "000/000"),
                    dusun = obj.optString("dusun", "BELUM TERCATAT"),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
        return list
    }
}

package com.example.domain

import com.example.data.local.PendudukEntity
import java.util.Calendar
import kotlin.math.roundToInt

data class CategoryStat(
    val label: String,
    val count: Int,
    val percentage: Float
)

data class AgeGroupStat(
    val label: String,
    val maleCount: Int,
    val femaleCount: Int
) {
    val total: Int get() = maleCount + femaleCount
}

data class DemographicStats(
    val totalPenduduk: Int = 0,
    val totalKk: Int = 0,
    val lakiLaki: Int = 0,
    val perempuan: Int = 0,
    val kepalaKeluargaCount: Int = 0,
    val avgAnggotaPerKk: Float = 0f,
    val dusunStats: List<CategoryStat> = emptyList(),
    val ageGroups: List<AgeGroupStat> = emptyList(),
    val pendidikanStats: List<CategoryStat> = emptyList(),
    val pekerjaanStats: List<CategoryStat> = emptyList(),
    val shdkStats: List<CategoryStat> = emptyList()
)

object DemographicsCalculator {

    fun calculateAge(tanggalLahir: String, referenceYear: Int = Calendar.getInstance().get(Calendar.YEAR)): Int? {
        val parts = tanggalLahir.trim().split("-", "/")
        if (parts.size != 3) return null
        val year = parts[2].toIntOrNull() ?: return null
        return (referenceYear - year).coerceAtLeast(0)
    }

    fun formatReadableDate(tanggalLahir: String): String {
        val parts = tanggalLahir.trim().split("-", "/")
        if (parts.size != 3) return tanggalLahir
        val months = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val day = parts[0].toIntOrNull() ?: return tanggalLahir
        val monthIdx = (parts[1].toIntOrNull() ?: return tanggalLahir) - 1
        val year = parts[2]
        val monthName = months.getOrNull(monthIdx) ?: return tanggalLahir
        return "$day $monthName $year"
    }

    fun compute(residents: List<PendudukEntity>): DemographicStats {
        if (residents.isEmpty()) return DemographicStats()

        val total = residents.size
        val uniqueKk = residents.map { it.noKk }.filter { it.isNotBlank() }.toSet().size
        val lk = residents.count { it.jenisKelamin.equals("Lk", ignoreCase = true) }
        val pr = total - lk
        val kkHeads = residents.count { it.shdk.contains("KEPALA", ignoreCase = true) }
        val avgKk = if (uniqueKk > 0) ((total.toFloat() / uniqueKk) * 10f).roundToInt() / 10f else 0f

        val dusunStats = groupCounts(residents.map { it.dusun.ifBlank { "BELUM TERCATAT" } }, total)
        val pendidikanStats = groupCounts(residents.map { simplifyEducation(it.pendidikan) }, total)
        val pekerjaanStats = groupCounts(residents.map { simplifyOccupation(it.pekerjaan) }, total)
        val shdkStats = groupCounts(residents.map { it.shdk.ifBlank { "LAINNYA" } }, total)

        val buckets = linkedMapOf(
            "0–5 (Balita)" to Pair(0, 0),
            "6–12 (Anak)" to Pair(0, 0),
            "13–17 (Remaja)" to Pair(0, 0),
            "18–30 (Pemuda)" to Pair(0, 0),
            "31–59 (Dewasa)" to Pair(0, 0),
            "60+ (Lansia)" to Pair(0, 0)
        )
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        for (r in residents) {
            val age = calculateAge(r.tanggalLahir, currentYear) ?: 25
            val key = when {
                age <= 5 -> "0–5 (Balita)"
                age <= 12 -> "6–12 (Anak)"
                age <= 17 -> "13–17 (Remaja)"
                age <= 30 -> "18–30 (Pemuda)"
                age <= 59 -> "31–59 (Dewasa)"
                else -> "60+ (Lansia)"
            }
            val pair = buckets[key] ?: Pair(0, 0)
            buckets[key] = if (r.jenisKelamin.equals("Lk", ignoreCase = true)) {
                pair.copy(first = pair.first + 1)
            } else {
                pair.copy(second = pair.second + 1)
            }
        }
        val ageGroups = buckets.map { (label, counts) ->
            AgeGroupStat(label = label, maleCount = counts.first, femaleCount = counts.second)
        }

        return DemographicStats(
            totalPenduduk = total,
            totalKk = uniqueKk,
            lakiLaki = lk,
            perempuan = pr,
            kepalaKeluargaCount = kkHeads,
            avgAnggotaPerKk = avgKk,
            dusunStats = dusunStats,
            ageGroups = ageGroups,
            pendidikanStats = pendidikanStats,
            pekerjaanStats = pekerjaanStats,
            shdkStats = shdkStats
        )
    }

    private fun groupCounts(values: List<String>, total: Int): List<CategoryStat> {
        return values.groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (label, count) ->
                CategoryStat(
                    label = label,
                    count = count,
                    percentage = if (total > 0) (count * 100f / total) else 0f
                )
            }
    }

    private fun simplifyEducation(raw: String): String {
        val clean = raw.trim().uppercase()
        return when {
            clean.isEmpty() -> "TIDAK DIKETAHUI"
            clean.contains("TIDAK/BLM") -> "Tidak/Belum Sekolah"
            clean.contains("BELUM TAMAT SD") -> "Belum Tamat SD"
            clean.contains("TAMAT SD") -> "Tamat SD / Sederajat"
            clean.contains("SLTP") -> "SLTP / Sederajat"
            clean.contains("SLTA") -> "SLTA / Sederajat"
            clean.contains("DIPLOMA I/II") -> "Diploma I / II"
            clean.contains("DIPLOMA III") || clean.contains("SARJANA MUDA") -> "Diploma III"
            clean.contains("STRATA I") || clean.contains("DIPLOMA IV") -> "Diploma IV / S1"
            else -> raw.trim()
        }
    }

    private fun simplifyOccupation(raw: String): String {
        val clean = raw.trim().uppercase()
        return when {
            clean.isEmpty() -> "Lainnya"
            clean.contains("PELAJAR") -> "Pelajar / Mahasiswa"
            clean.contains("BELUM/TIDAK BEKERJA") -> "Belum / Tidak Bekerja"
            clean.contains("MENGURUS RUMAH TANGGA") -> "Mengurus Rumah Tangga"
            clean == "PETANI/PEKEBUN" -> "Petani / Pekebun"
            clean.contains("BURUH TANI") -> "Buruh Tani / Perkebunan"
            clean.contains("BURUH HARIAN") -> "Buruh Harian Lepas"
            clean == "WIRASWASTA" -> "Wiraswasta"
            clean == "SOPIR" -> "Sopir"
            clean == "PEDAGANG" || clean == "PERDAGANGAN" -> "Pedagang"
            clean == "TUKANG KAYU" -> "Tukang Kayu"
            else -> clean.lowercase().replaceFirstChar { it.uppercase() }
        }
    }
}

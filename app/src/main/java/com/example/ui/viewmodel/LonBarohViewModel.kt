package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PendudukEntity
import com.example.data.local.SuratEntity
import com.example.data.repository.LonBarohRepository
import com.example.data.repository.SyncStatus
import com.example.domain.DemographicStats
import com.example.domain.DemographicsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class WargaFilter(val label: String) {
    SEMUA("Semua"),
    LAMSUTRA("Lamsutra"),
    LON_AWEE("Lon Awee"),
    LAKI_LAKI("Laki-laki"),
    PEREMPUAN("Perempuan"),
    KEPALA_KELUARGA("Kepala KK")
}

data class LonBarohUiState(
    val residents: List<PendudukEntity> = emptyList(),
    val filteredResidents: List<PendudukEntity> = emptyList(),
    val letters: List<SuratEntity> = emptyList(),
    val stats: DemographicStats = DemographicStats(),
    val syncStatus: SyncStatus = SyncStatus(),
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val isSyncActionRunning: Boolean = false,
    val searchQuery: String = "",
    val activeFilter: WargaFilter = WargaFilter.SEMUA,
    val groupByKk: Boolean = false,
    val isLoading: Boolean = true,
    val feedbackMessage: String? = null
)

class LonBarohViewModel(
    private val repository: LonBarohRepository,
    private val currentUserId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(WargaFilter.SEMUA)
    private val groupByKk = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val isSyncActionRunning = MutableStateFlow(false)

    private val filterState = combine(
        searchQuery,
        activeFilter,
        groupByKk,
        feedbackMessage,
        isSyncActionRunning
    ) { q, f, g, msg, busy ->
        FilterBundle(q, f, g, msg, busy)
    }

    private val cloudMetaFlow = combine(
        repository.isOnline,
        repository.observePendingSyncCount(currentUserId)
    ) { online, pendingCount ->
        CloudBundle(
            isOnline = online,
            pendingCount = pendingCount
        )
    }

    val uiState: StateFlow<LonBarohUiState> = combine(
        repository.observeResidents(currentUserId),
        repository.observeLetters(currentUserId),
        repository.syncStatus,
        cloudMetaFlow,
        filterState
    ) { residents, letters, sync, cloud, filters ->
        val filtered = filterResidents(residents, filters.query, filters.filter)
        val stats = DemographicsCalculator.compute(residents)
        LonBarohUiState(
            residents = residents,
            filteredResidents = filtered,
            letters = letters,
            stats = stats,
            syncStatus = sync,
            isOnline = cloud.isOnline,
            pendingSyncCount = cloud.pendingCount,
            isSyncActionRunning = filters.isSyncBusy,
            searchQuery = filters.query,
            activeFilter = filters.filter,
            groupByKk = filters.groupByKk,
            isLoading = false,
            feedbackMessage = filters.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LonBarohUiState()
    )

    init {
        viewModelScope.launch {
            repository.startRealtimeSync(currentUserId)
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilter(filter: WargaFilter) {
        activeFilter.value = filter
    }

    fun setGroupByKk(enabled: Boolean) {
        groupByKk.value = enabled
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun showFeedback(message: String) {
        feedbackMessage.value = message
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncActionRunning.value = true
            val result = repository.syncNow(currentUserId)
            isSyncActionRunning.value = false
            feedbackMessage.value = result.getOrElse {
                it.localizedMessage ?: "Sinkronisasi cloud gagal; periksa internet Anda."
            }
        }
    }

    fun saveResident(resident: PendudukEntity, isNew: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (isNew) {
                "warga_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            } else {
                resident.id
            }
            val nextNoUrut = if (isNew && resident.noUrut <= 0) {
                (uiState.value.residents.maxOfOrNull { it.noUrut } ?: 466) + 1
            } else {
                resident.noUrut
            }
            val result = repository.saveResident(
                userId = currentUserId,
                resident = resident.copy(id = id, noUrut = nextNoUrut),
                isNew = isNew
            )
            result.fold(
                onSuccess = { syncedOnline ->
                    feedbackMessage.value = when {
                        syncedOnline && isNew -> "Data warga ${resident.namaLengkap} ditambahkan & tersinkron online."
                        syncedOnline -> "Data warga ${resident.namaLengkap} diperbarui online."
                        else -> "Data disimpan lokal — otomatis disinkronkan saat online."
                    }
                    onDone(true)
                },
                onFailure = { err ->
                    feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan data warga."
                    onDone(false)
                }
            )
        }
    }

    fun deleteResident(resident: PendudukEntity) {
        viewModelScope.launch {
            val result = repository.deleteResident(currentUserId, resident.id)
            feedbackMessage.value = result.fold(
                onSuccess = { syncedOnline ->
                    if (syncedOnline) {
                        "Data ${resident.namaLengkap} dihapus secara lokal & online."
                    } else {
                        "Dihapus lokal — penghapusan cloud menunggu koneksi online."
                    }
                },
                onFailure = { err ->
                    err.localizedMessage ?: "Gagal menghapus data warga."
                }
            )
        }
    }

    fun resetToInitialPdfData() {
        viewModelScope.launch {
            val result = repository.resetToInitialPdfData(currentUserId)
            feedbackMessage.value = result.fold(
                onSuccess = { syncedOnline ->
                    if (syncedOnline) {
                        "466 data awal dari PDF BIP-WNI Lon Baroh dipulihkan online."
                    } else {
                        "466 data awal dipulihkan lokal; sinkronisasi cloud menunggu internet."
                    }
                },
                onFailure = { "Gagal memulihkan data awal PDF." }
            )
        }
    }

    fun saveLetter(
        letter: SuratEntity,
        isNew: Boolean,
        onSaved: (SuratEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = if (isNew) {
                "surat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            } else {
                letter.id
            }
            val savedEntity = letter.copy(
                id = id,
                userId = currentUserId,
                createdAtMillis = if (isNew) System.currentTimeMillis() else letter.createdAtMillis,
                updatedAtMillis = System.currentTimeMillis()
            )
            val result = repository.saveLetter(currentUserId, savedEntity, isNew)
            result.fold(
                onSuccess = { syncedOnline ->
                    feedbackMessage.value = if (syncedOnline) {
                        "Surat ${savedEntity.nomorSurat} tersimpan & tersinkron online."
                    } else {
                        "Surat disimpan lokal — otomatis dikirim ke cloud saat online."
                    }
                    onSaved(savedEntity)
                },
                onFailure = { err ->
                    feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan surat."
                }
            )
        }
    }

    fun deleteLetter(letter: SuratEntity) {
        viewModelScope.launch {
            val result = repository.deleteLetter(currentUserId, letter.id)
            feedbackMessage.value = result.fold(
                onSuccess = { syncedOnline ->
                    if (syncedOnline) {
                        "Arsip surat ${letter.nomorSurat} dihapus."
                    } else {
                        "Arsip dihapus lokal — sinkronisasi cloud tertunda."
                    }
                },
                onFailure = { err ->
                    err.localizedMessage ?: "Gagal menghapus arsip surat."
                }
            )
        }
    }

    fun buildDefaultKeuchikName(): String {
        return uiState.value.residents
            .firstOrNull { it.pekerjaan.contains("KEPALA DESA", ignoreCase = true) }
            ?.namaLengkap
            ?: "SYARBAINI TA"
    }

    fun generateNextLetterNumber(): String {
        val count = uiState.value.letters.size + 1
        val seq = String.format(Locale.US, "%03d", count)
        val now = Date()
        val year = SimpleDateFormat("yyyy", Locale.US).format(now)
        val monthIdx = SimpleDateFormat("M", Locale.US).format(now).toIntOrNull() ?: 12
        val romanMonths = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
        val roman = romanMonths.getOrElse(monthIdx - 1) { "XII" }
        return "470/$seq/LB/$roman/$year"
    }

    private fun filterResidents(
        residents: List<PendudukEntity>,
        query: String,
        filter: WargaFilter
    ): List<PendudukEntity> {
        val q = query.trim().lowercase()
        return residents.filter { r ->
            val matchesFilter = when (filter) {
                WargaFilter.SEMUA -> true
                WargaFilter.LAMSUTRA -> r.dusun.contains("LAMSUTRA", ignoreCase = true)
                WargaFilter.LON_AWEE -> r.dusun.contains("LON AWEE", ignoreCase = true)
                WargaFilter.LAKI_LAKI -> r.jenisKelamin.equals("Lk", ignoreCase = true)
                WargaFilter.PEREMPUAN -> r.jenisKelamin.equals("Pr", ignoreCase = true)
                WargaFilter.KEPALA_KELUARGA -> r.shdk.contains("KEPALA", ignoreCase = true)
            }
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                r.namaLengkap.lowercase().contains(q) ||
                    r.nik.lowercase().contains(q) ||
                    r.noKk.lowercase().contains(q) ||
                    r.dusun.lowercase().contains(q) ||
                    r.pekerjaan.lowercase().contains(q) ||
                    r.alamat.lowercase().contains(q)
            }
            matchesFilter && matchesQuery
        }
    }

    private data class FilterBundle(
        val query: String,
        val filter: WargaFilter,
        val groupByKk: Boolean,
        val feedback: String?,
        val isSyncBusy: Boolean
    )

    private data class CloudBundle(
        val isOnline: Boolean,
        val pendingCount: Int
    )
}

package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AnnouncementKategori
import com.example.data.remote.CitizenLetterRequestModel
import com.example.data.remote.CitizenReportKategori
import com.example.data.remote.CitizenReportModel
import com.example.data.remote.CitizenReportStatus
import com.example.data.remote.JabatanPerangkat
import com.example.data.remote.LetterRequestStatus
import com.example.data.remote.PortalRole
import com.example.data.remote.VillageAnnouncementModel
import com.example.data.remote.VillageOfficialModel
import com.example.data.repository.NikLoginOutcome
import com.example.data.repository.PortalRepository
import com.example.data.repository.PortalSessionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CitizenDataBundle(
    val announcements: List<VillageAnnouncementModel> = emptyList(),
    val myLetterRequests: List<CitizenLetterRequestModel> = emptyList(),
    val myReports: List<CitizenReportModel> = emptyList(),
    val securityReports: List<CitizenReportModel> = emptyList()
)

data class OfficialLayananBundle(
    val announcements: List<VillageAnnouncementModel> = emptyList(),
    val allLetterRequests: List<CitizenLetterRequestModel> = emptyList(),
    val allReports: List<CitizenReportModel> = emptyList(),
    val officials: List<VillageOfficialModel> = emptyList()
) {
    val pendingRequestCount: Int
        get() = allLetterRequests.count {
            it.status == LetterRequestStatus.PENDING.wireValue ||
                it.status == LetterRequestStatus.DIPROSES.wireValue
        }

    val openReportCount: Int
        get() = allReports.count {
            it.status == CitizenReportStatus.TERKIRIM.wireValue ||
                it.status == CitizenReportStatus.DITINJAU.wireValue
        }
}

sealed interface NikFormUiState {
    data object NikEntry : NikFormUiState
    data class CitizenRegistration(
        val prefilledNik: String,
        val prefilledNama: String = "",
        val prefilledKta: String = ""
    ) : NikFormUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PortalSessionViewModel(
    private val portalRepository: PortalRepository,
    private val uid: String
) : ViewModel() {

    val sessionState: StateFlow<PortalSessionState> = portalRepository.observeSessionState(uid)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PortalSessionState.Loading
        )

    private val _nikFormState = MutableStateFlow<NikFormUiState>(NikFormUiState.NikEntry)
    val nikFormState: StateFlow<NikFormUiState> = _nikFormState.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _portalFeedback = MutableStateFlow<String?>(null)
    val portalFeedback: StateFlow<String?> = _portalFeedback.asStateFlow()

    val citizenData: StateFlow<CitizenDataBundle> = sessionState.flatMapLatest { session ->
        if (session is PortalSessionState.Active && !session.role.isOfficialOrAdmin) {
            val secFlow = if (session.role == PortalRole.KEAMANAN) {
                portalRepository.observeSecurityReports()
            } else {
                flowOf(emptyList())
            }
            combine(
                portalRepository.observeAnnouncements(),
                portalRepository.observeMyLetterRequests(session.uid),
                portalRepository.observeMyReports(session.uid),
                secFlow
            ) { infos, requests, reports, secReports ->
                CitizenDataBundle(
                    announcements = infos,
                    myLetterRequests = requests,
                    myReports = reports,
                    securityReports = secReports
                )
            }
        } else {
            flowOf(CitizenDataBundle())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CitizenDataBundle()
    )

    val officialLayanan: StateFlow<OfficialLayananBundle> = sessionState.flatMapLatest { session ->
        if (session is PortalSessionState.Active && session.role.isOfficialOrAdmin) {
            combine(
                portalRepository.observeAnnouncements(),
                portalRepository.observeAllLetterRequests(),
                portalRepository.observeAllReports(),
                portalRepository.observeAllOfficials()
            ) { infos, requests, reports, officials ->
                OfficialLayananBundle(
                    announcements = infos,
                    allLetterRequests = requests,
                    allReports = reports,
                    officials = officials
                )
            }
        } else {
            flowOf(OfficialLayananBundle())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = OfficialLayananBundle()
    )

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearPortalFeedback() {
        _portalFeedback.value = null
    }

    fun showPortalFeedback(message: String) {
        _portalFeedback.value = message
    }

    fun backToNikEntry() {
        _authError.value = null
        _nikFormState.value = NikFormUiState.NikEntry
    }

    fun submitNikLogin(rawNik: String) {
        viewModelScope.launch {
            _authError.value = null
            _isAuthBusy.value = true
            when (val outcome = portalRepository.loginWithNik(rawNik)) {
                is NikLoginOutcome.Success -> {
                    _nikFormState.value = NikFormUiState.NikEntry
                    _portalFeedback.value = "Selamat datang, ${outcome.namaLengkap} (${outcome.role.label})."
                }

                is NikLoginOutcome.NeedsCitizenRegistration -> {
                    _nikFormState.value = NikFormUiState.CitizenRegistration(outcome.nik)
                }

                is NikLoginOutcome.Failure -> {
                    _authError.value = outcome.message
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun submitCitizenRegistration(rawNama: String, rawNik: String, rawKta: String) {
        viewModelScope.launch {
            _authError.value = null
            _isAuthBusy.value = true
            when (val outcome = portalRepository.registerCitizen(rawNama, rawNik, rawKta)) {
                is NikLoginOutcome.Success -> {
                    _nikFormState.value = NikFormUiState.NikEntry
                    _portalFeedback.value = if (outcome.role == PortalRole.KEAMANAN) {
                        "Masuk sebagai Keamanan (KTA) atas nama ${outcome.namaLengkap}."
                    } else {
                        "Masuk sebagai Masyarakat atas nama ${outcome.namaLengkap}."
                    }
                }

                is NikLoginOutcome.NeedsCitizenRegistration -> {
                    _authError.value = "Lengkapi Nama Lengkap dan 16 digit NIK (No. KTA opsional)."
                }

                is NikLoginOutcome.Failure -> {
                    _authError.value = outcome.message
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun openEditCitizenProfile(session: PortalSessionState.Active) {
        viewModelScope.launch {
            _authError.value = null
            _nikFormState.value = NikFormUiState.CitizenRegistration(
                prefilledNik = session.nik,
                prefilledNama = session.namaLengkap,
                prefilledKta = session.noKta
            )
            val res = portalRepository.switchNikSession()
            if (res.isFailure) {
                _portalFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal membuka ubah profil."
            }
        }
    }

    fun switchNikAccount() {
        viewModelScope.launch {
            _authError.value = null
            _nikFormState.value = NikFormUiState.NikEntry
            val res = portalRepository.switchNikSession()
            if (res.isFailure) {
                _portalFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal mengganti NIK."
            }
        }
    }

    // --- Admin Actions ---
    fun saveOfficial(
        nik: String,
        namaLengkap: String,
        jabatan: JabatanPerangkat,
        dusunTugas: String,
        aktif: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.saveOfficial(nik, namaLengkap, jabatan, dusunTugas, aktif)
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Perangkat desa $namaLengkap (${jabatan.label}) disimpan."
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal menyimpan perangkat desa."
                }
            )
        }
    }

    fun toggleOfficialActive(official: VillageOfficialModel) {
        viewModelScope.launch {
            val next = !official.aktif
            val res = portalRepository.toggleOfficialActive(official.nik, next)
            res.fold(
                onSuccess = {
                    _portalFeedback.value = if (next) {
                        "${official.namaLengkap} diaktifkan kembali."
                    } else {
                        "Akses ${official.namaLengkap} dinonaktifkan."
                    }
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal mengubah status perangkat."
                }
            )
        }
    }

    fun resetOfficialBinding(official: VillageOfficialModel) {
        viewModelScope.launch {
            val res = portalRepository.resetOfficialDeviceBinding(official.nik)
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Ikatan akun Google ${official.namaLengkap} direset; bisa masuk di perangkat baru."
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal mereset perangkat."
                }
            )
        }
    }

    fun deleteOfficial(official: VillageOfficialModel) {
        viewModelScope.launch {
            val res = portalRepository.deleteOfficial(official.nik)
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Perangkat desa ${official.namaLengkap} dihapus dari daftar akses."
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal menghapus perangkat desa."
                }
            )
        }
    }

    // --- Announcements ---
    fun saveAnnouncement(
        existingId: String?,
        judul: String,
        kategori: AnnouncementKategori,
        isi: String,
        tanggalKegiatan: String,
        lokasi: String,
        penting: Boolean,
        authorName: String,
        authorJabatan: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.saveAnnouncement(
                existingId = existingId,
                judul = judul,
                kategori = kategori,
                isi = isi,
                tanggalKegiatan = tanggalKegiatan,
                lokasi = lokasi,
                penting = penting,
                authorName = authorName,
                authorJabatan = authorJabatan
            )
            res.fold(
                onSuccess = {
                    _portalFeedback.value = if (existingId.isNullOrBlank()) {
                        "Informasi / Agenda desa dipublikasikan ke Portal Masyarakat."
                    } else {
                        "Informasi desa diperbarui."
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal mempublikasikan informasi."
                }
            )
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            val res = portalRepository.deleteAnnouncement(id)
            res.fold(
                onSuccess = { _portalFeedback.value = "Informasi desa dihapus." },
                onFailure = { err -> _portalFeedback.value = err.localizedMessage ?: "Gagal menghapus informasi." }
            )
        }
    }

    // --- Citizen Letter Requests ---
    fun submitLetterRequest(
        session: PortalSessionState.Active,
        jenisSurat: String,
        keperluan: String,
        catatanPemohon: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.submitLetterRequest(
                applicantNik = session.nik,
                applicantNama = session.namaLengkap,
                applicantKta = session.noKta,
                jenisSurat = jenisSurat,
                keperluan = keperluan,
                catatanPemohon = catatanPemohon
            )
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Pengajuan $jenisSurat berhasil dikirim ke Perangkat Desa."
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal mengirim pengajuan surat."
                }
            )
        }
    }

    fun updateLetterRequestStatus(
        requestId: String,
        status: LetterRequestStatus,
        nomorSuratTerbit: String,
        tanggapan: String,
        handledByName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.updateLetterRequestStatus(
                requestId = requestId,
                status = status,
                nomorSuratTerbit = nomorSuratTerbit,
                tanggapanPerangkat = tanggapan,
                handledByName = handledByName
            )
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Status pengajuan surat diperbarui menjadi ${status.label}."
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal memperbarui status pengajuan."
                }
            )
        }
    }

    fun deleteLetterRequest(requestId: String) {
        viewModelScope.launch {
            val res = portalRepository.deleteLetterRequest(requestId)
            res.fold(
                onSuccess = { _portalFeedback.value = "Pengajuan surat dibatalkan/dihapus." },
                onFailure = { err -> _portalFeedback.value = err.localizedMessage ?: "Gagal menghapus pengajuan." }
            )
        }
    }

    // --- Citizen Reports ---
    fun submitCitizenReport(
        session: PortalSessionState.Active,
        kategori: CitizenReportKategori,
        judul: String,
        lokasi: String,
        isiLaporan: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.submitCitizenReport(
                reporterNik = session.nik,
                reporterNama = session.namaLengkap,
                reporterKta = session.noKta,
                kategori = kategori,
                judul = judul,
                lokasi = lokasi,
                isiLaporan = isiLaporan
            )
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Laporan Anda terkirim ke Perangkat Desa & Keamanan."
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal mengirim laporan."
                }
            )
        }
    }

    fun updateCitizenReportStatus(
        reportId: String,
        status: CitizenReportStatus,
        tanggapan: String,
        handledByName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = portalRepository.updateCitizenReportStatus(
                reportId = reportId,
                status = status,
                tanggapanPerangkat = tanggapan,
                handledByName = handledByName
            )
            res.fold(
                onSuccess = {
                    _portalFeedback.value = "Tanggapan laporan disimpan (${status.label})."
                    onSuccess()
                },
                onFailure = { err ->
                    _portalFeedback.value = err.localizedMessage ?: "Gagal memperbarui laporan."
                }
            )
        }
    }

    fun deleteCitizenReport(reportId: String) {
        viewModelScope.launch {
            val res = portalRepository.deleteCitizenReport(reportId)
            res.fold(
                onSuccess = { _portalFeedback.value = "Laporan dihapus." },
                onFailure = { err -> _portalFeedback.value = err.localizedMessage ?: "Gagal menghapus laporan." }
            )
        }
    }
}

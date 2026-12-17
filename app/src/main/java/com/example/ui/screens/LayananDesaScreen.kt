package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PendudukEntity
import com.example.data.remote.AnnouncementKategori
import com.example.data.remote.CitizenLetterRequestModel
import com.example.data.remote.CitizenReportModel
import com.example.data.remote.CitizenReportStatus
import com.example.data.remote.JabatanPerangkat
import com.example.data.remote.LetterRequestStatus
import com.example.data.remote.PortalRole
import com.example.data.remote.VillageAnnouncementModel
import com.example.data.remote.VillageOfficialModel
import com.example.data.repository.PortalSessionState
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtSectionHeader
import com.example.ui.components.PopArtStickerBadge
import com.example.ui.viewmodel.OfficialLayananBundle
import java.text.SimpleDateFormat
import java.util.Locale

private enum class LayananSubTab(val label: String) {
    AGENDA_INFO("Agenda & Info"),
    AJUAN_SURAT("Ajuan Surat"),
    LAPORAN("Laporan Warga"),
    PERANGKAT("Perangkat Desa")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayananDesaScreen(
    session: PortalSessionState.Active,
    layanan: OfficialLayananBundle,
    residents: List<PendudukEntity>,
    onSaveAnnouncement: (
        existingId: String?,
        judul: String,
        kategori: AnnouncementKategori,
        isi: String,
        tanggalKegiatan: String,
        lokasi: String,
        penting: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onUpdateLetterRequest: (
        requestId: String,
        status: LetterRequestStatus,
        nomorSuratTerbit: String,
        tanggapan: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onProcessLetterRequestToPdf: (CitizenLetterRequestModel) -> Unit,
    onUpdateCitizenReport: (
        reportId: String,
        status: CitizenReportStatus,
        tanggapan: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onSaveOfficial: (
        nik: String,
        namaLengkap: String,
        jabatan: JabatanPerangkat,
        dusunTugas: String,
        aktif: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleOfficialActive: (VillageOfficialModel) -> Unit,
    onResetOfficialBinding: (VillageOfficialModel) -> Unit,
    onDeleteOfficial: (VillageOfficialModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = session.role == PortalRole.ADMIN
    val availableTabs = remember(isAdmin) {
        if (isAdmin) LayananSubTab.entries else LayananSubTab.entries.filter { it != LayananSubTab.PERANGKAT }
    }
    var activeSubTab by remember { mutableStateOf(LayananSubTab.AGENDA_INFO) }

    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<VillageAnnouncementModel?>(null) }
    var deletingAnnouncementId by remember { mutableStateOf<String?>(null) }

    var respondingRequest by remember { mutableStateOf<CitizenLetterRequestModel?>(null) }
    var respondingReport by remember { mutableStateOf<CitizenReportModel?>(null) }

    var showOfficialDialog by remember { mutableStateOf(false) }
    var editingOfficial by remember { mutableStateOf<VillageOfficialModel?>(null) }
    var deletingOfficial by remember { mutableStateOf<VillageOfficialModel?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PopArtCardBox(
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = if (isAdmin) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
                contentColor = if (isAdmin) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSecondary
                },
                shadowOffset = 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PopArtStickerBadge(
                        text = if (isAdmin) "PENGELOLA APLIKASI & PERANGKAT" else "LAYANAN WARGA GAMPONG",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        rotationDeg = -1.2f
                    )
                    Text(
                        text = if (isAdmin) {
                            "Pusat Layanan & Kelola Perangkat"
                        } else {
                            "Pusat Layanan & Pengaduan Desa"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Masuk sebagai: ${session.namaLengkap} (${session.jabatan}) • NIK ${session.nik}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableTabs.forEach { tab ->
                    val badgeCount = when (tab) {
                        LayananSubTab.AJUAN_SURAT -> layanan.pendingRequestCount
                        LayananSubTab.LAPORAN -> layanan.openReportCount
                        else -> 0
                    }
                    val labelText = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label
                    FilterChip(
                        selected = activeSubTab == tab,
                        onClick = { activeSubTab = tab },
                        label = { Text(labelText, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("layanan_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeSubTab) {
            LayananSubTab.AGENDA_INFO -> {
                item {
                    PopArtActionButton(
                        onClick = {
                            editingAnnouncement = null
                            showAnnouncementDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowOffset = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_announcement_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Terbitkan Agenda / Info Desa", style = MaterialTheme.typography.titleMedium)
                    }
                }

                item {
                    PopArtSectionHeader(
                        title = "Informasi Terbit (${layanan.announcements.size})",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (layanan.announcements.isEmpty()) {
                    item {
                        EmptyLayananCard(
                            icon = Icons.Rounded.Campaign,
                            title = "Belum ada pengumuman desa",
                            subtitle = "Terbitkan jadwal posyandu, rapat gampong, penyaluran bantuan, atau info pelayanan agar langsung muncul di Portal Masyarakat."
                        )
                    }
                } else {
                    items(layanan.announcements, key = { it.id }) { info ->
                        AnnouncementPopArtCard(
                            item = info,
                            trailingActions = {
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingAnnouncement = info
                                            showAnnouncementDialog = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Ubah Pengumuman",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { deletingAnnouncementId = info.id }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Hapus Pengumuman",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            LayananSubTab.AJUAN_SURAT -> {
                item {
                    PopArtSectionHeader(
                        title = "Pengajuan Surat Warga (${layanan.allLetterRequests.size})",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (layanan.allLetterRequests.isEmpty()) {
                    item {
                        EmptyLayananCard(
                            icon = Icons.Rounded.Description,
                            title = "Belum ada pengajuan surat dari warga",
                            subtitle = "Permohonan surat dari Portal Masyarakat akan muncul di sini untuk ditinjau & dicetak ke PDF."
                        )
                    }
                } else {
                    items(layanan.allLetterRequests, key = { it.id }) { req ->
                        OfficialLetterRequestCard(
                            req = req,
                            onRespond = { respondingRequest = req },
                            onPrintToPdf = { onProcessLetterRequestToPdf(req) }
                        )
                    }
                }
            }

            LayananSubTab.LAPORAN -> {
                item {
                    PopArtSectionHeader(
                        title = "Laporan & Pengaduan Warga (${layanan.allReports.size})",
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (layanan.allReports.isEmpty()) {
                    item {
                        EmptyLayananCard(
                            icon = Icons.Rounded.ReportProblem,
                            title = "Belum ada laporan masuk",
                            subtitle = "Laporan masyarakat mengenai infrastruktur, kebersihan, dan kamtibmas akan tampil di sini."
                        )
                    }
                } else {
                    items(layanan.allReports, key = { it.id }) { report ->
                        OfficialCitizenReportCard(
                            report = report,
                            onRespond = { respondingReport = report }
                        )
                    }
                }
            }

            LayananSubTab.PERANGKAT -> {
                if (isAdmin) {
                    item {
                        PopArtActionButton(
                            onClick = {
                                editingOfficial = null
                                showOfficialDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowOffset = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_official_button")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Daftarkan NIK Perangkat Desa", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    item {
                        PopArtCardBox(
                            shape = MaterialTheme.shapes.medium,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            shadowOffset = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Hanya Anda (NIK ${session.nik}) yang berwenang menetapkan, menonaktifkan, atau menghapus akses Perangkat Desa (Kades, Sekdes, Kaur, Kasi, Kadus, Ketua Pemuda, Babinsa, Bhabinkamtibmas).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    item {
                        PopArtSectionHeader(
                            title = "Daftar Perangkat Terdaftar (${layanan.officials.size})",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (layanan.officials.isEmpty()) {
                        item {
                            EmptyLayananCard(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "Belum ada Perangkat Desa ditambahkan",
                                subtitle = "Tambahkan NIK perangkat desa agar mereka otomatis diarahkan ke Portal Perangkat saat login."
                            )
                        }
                    } else {
                        items(layanan.officials, key = { it.nik }) { official ->
                            OfficialManagementCard(
                                official = official,
                                onToggleActive = { onToggleOfficialActive(official) },
                                onResetBinding = { onResetOfficialBinding(official) },
                                onEdit = {
                                    editingOfficial = official
                                    showOfficialDialog = true
                                },
                                onDelete = { deletingOfficial = official }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        AnnouncementFormDialog(
            initial = editingAnnouncement,
            onDismiss = {
                showAnnouncementDialog = false
                editingAnnouncement = null
            },
            onSave = { judul, kategori, isi, tanggal, lokasi, penting ->
                onSaveAnnouncement(
                    editingAnnouncement?.id,
                    judul,
                    kategori,
                    isi,
                    tanggal,
                    lokasi,
                    penting
                ) {
                    showAnnouncementDialog = false
                    editingAnnouncement = null
                }
            }
        )
    }

    if (deletingAnnouncementId != null) {
        AlertDialog(
            onDismissRequest = { deletingAnnouncementId = null },
            title = { Text("Hapus Pengumuman?") },
            text = { Text("Informasi ini akan langsung hilang dari Portal Masyarakat.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = deletingAnnouncementId ?: return@TextButton
                        deletingAnnouncementId = null
                        onDeleteAnnouncement(id)
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAnnouncementId = null }) { Text("Batal") }
            }
        )
    }

    respondingRequest?.let { req ->
        RespondLetterRequestDialog(
            request = req,
            onDismiss = { respondingRequest = null },
            onSave = { status, nomor, tanggapan ->
                onUpdateLetterRequest(req.id, status, nomor, tanggapan) {
                    respondingRequest = null
                }
            }
        )
    }

    respondingReport?.let { rep ->
        RespondReportDialog(
            report = rep,
            onDismiss = { respondingReport = null },
            onSave = { status, tanggapan ->
                onUpdateCitizenReport(rep.id, status, tanggapan) {
                    respondingReport = null
                }
            }
        )
    }

    if (showOfficialDialog && isAdmin) {
        OfficialFormDialog(
            initial = editingOfficial,
            residents = residents,
            onDismiss = {
                showOfficialDialog = false
                editingOfficial = null
            },
            onSave = { nik, nama, jabatan, dusun, aktif ->
                onSaveOfficial(nik, nama, jabatan, dusun, aktif) {
                    showOfficialDialog = false
                    editingOfficial = null
                }
            }
        )
    }

    deletingOfficial?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingOfficial = null },
            title = { Text("Hapus Perangkat Desa?") },
            text = {
                Text("Akses portal untuk ${target.namaLengkap} (${target.jabatan} • NIK ${target.nik}) akan dicabut permanen.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingOfficial = null
                        onDeleteOfficial(target)
                    }
                ) {
                    Text("Hapus Akses", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingOfficial = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun EmptyLayananCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OfficialLetterRequestCard(
    req: CitizenLetterRequestModel,
    onRespond: () -> Unit,
    onPrintToPdf: () -> Unit
) {
    val status = LetterRequestStatus.fromWire(req.status)
    val (badgeBg, badgeFg) = when (status) {
        LetterRequestStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        LetterRequestStatus.DIPROSES -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        LetterRequestStatus.SELESAI -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        LetterRequestStatus.DITOLAK -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PopArtStickerBadge(
                    text = status.label.uppercase(Locale.ROOT),
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
                if (req.applicantKta.isNotBlank() && req.applicantKta != "-") {
                    PopArtStickerBadge(
                        text = "KTA: ${req.applicantKta}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = req.jenisSurat,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pemohon: ${req.applicantNama} • NIK ${req.applicantNik}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Keperluan: ${req.keperluan}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (req.catatanPemohon.isNotBlank()) {
                Text(
                    text = "Catatan Pemohon: ${req.catatanPemohon}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (req.nomorSuratTerbit.isNotBlank()) {
                Text(
                    text = "No. Surat Terbit: ${req.nomorSuratTerbit}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (req.tanggapanPerangkat.isNotBlank()) {
                Text(
                    text = "Tanggapan: ${req.tanggapanPerangkat}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRespond,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Perbarui Status")
                }
                PopArtActionButton(
                    onClick = onPrintToPdf,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Proses & PDF")
                }
            }
        }
    }
}

@Composable
private fun OfficialCitizenReportCard(
    report: CitizenReportModel,
    onRespond: () -> Unit
) {
    val status = CitizenReportStatus.fromWire(report.status)
    val (badgeBg, badgeFg) = when (status) {
        CitizenReportStatus.TERKIRIM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        CitizenReportStatus.DITINJAU -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        CitizenReportStatus.SELESAI -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        CitizenReportStatus.DITOLAK -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PopArtStickerBadge(
                    text = report.kategori.uppercase(Locale.ROOT),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                PopArtStickerBadge(
                    text = status.label.uppercase(Locale.ROOT),
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }

            Text(
                text = report.judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val ktaTag = report.reporterKta.trim().takeIf { it.isNotBlank() && it != "-" }
            Text(
                text = if (ktaTag != null) {
                    "Pelapor: ${report.reporterNama} • NIK ${report.reporterNik} (KTA: $ktaTag)"
                } else {
                    "Pelapor: ${report.reporterNama} • NIK ${report.reporterNik}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (report.lokasi.isNotBlank()) {
                Text(
                    text = "Lokasi: ${report.lokasi}",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(
                text = report.isiLaporan,
                style = MaterialTheme.typography.bodyMedium
            )
            if (report.tanggapanPerangkat.isNotBlank()) {
                Text(
                    text = "Tanggapan (${report.handledByName.ifBlank { "Petugas" }}): ${report.tanggapanPerangkat}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val dateStr = report.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(it)
            } ?: "Baru saja"
            Text(
                text = "Masuk: $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PopArtActionButton(
                onClick = onRespond,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tanggapi / Ubah Status Laporan")
            }
        }
    }
}

@Composable
private fun OfficialManagementCard(
    official: VillageOfficialModel,
    onToggleActive: () -> Unit,
    onResetBinding: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = if (official.aktif) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        shadowOffset = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PopArtStickerBadge(
                        text = official.jabatan.uppercase(Locale.ROOT),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    PopArtStickerBadge(
                        text = if (official.aktif) "AKTIF" else "NONAKTIF",
                        containerColor = if (official.aktif) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        contentColor = if (official.aktif) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                }
                Switch(
                    checked = official.aktif,
                    onCheckedChange = { onToggleActive() }
                )
            }

            Text(
                text = official.namaLengkap,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "NIK: ${official.nik}" + if (official.dusunTugas.isNotBlank()) " • Tugas: ${official.dusunTugas}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (official.boundUid.isBlank()) {
                    "Status Perangkat: Belum ditautkan ke akun Google"
                } else {
                    "Status Perangkat: Sudah tertaut ke akun Google"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (official.boundUid.isNotBlank()) {
                    OutlinedButton(
                        onClick = onResetBinding,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Akun", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah Perangkat",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus Perangkat",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnnouncementFormDialog(
    initial: VillageAnnouncementModel?,
    onDismiss: () -> Unit,
    onSave: (
        judul: String,
        kategori: AnnouncementKategori,
        isi: String,
        tanggalKegiatan: String,
        lokasi: String,
        penting: Boolean
    ) -> Unit
) {
    var judul by remember { mutableStateOf(initial?.judul ?: "") }
    var kategori by remember {
        mutableStateOf(AnnouncementKategori.fromLabel(initial?.kategori ?: AnnouncementKategori.PENGUMUMAN.label))
    }
    var isi by remember { mutableStateOf(initial?.isi ?: "") }
    var tanggalKegiatan by remember { mutableStateOf(initial?.tanggalKegiatan ?: "") }
    var lokasi by remember { mutableStateOf(initial?.lokasi ?: "") }
    var penting by remember { mutableStateOf(initial?.penting ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "Terbitkan Agenda / Info Desa" else "Ubah Informasi Desa",
                    style = MaterialTheme.typography.headlineSmall
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnnouncementKategori.entries.forEach { cat ->
                        FilterChip(
                            selected = kategori == cat,
                            onClick = { kategori = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = judul,
                    onValueChange = {
                        errorMsg = null
                        judul = it.take(140)
                    },
                    label = { Text("Judul Agenda / Pengumuman *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = isi,
                    onValueChange = {
                        errorMsg = null
                        isi = it.take(1200)
                    },
                    label = { Text("Isi Pemberitahuan *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tanggalKegiatan,
                    onValueChange = { tanggalKegiatan = it.take(60) },
                    label = { Text("Jadwal / Tanggal Kegiatan (Opsional)") },
                    placeholder = { Text("Misal: Jumat, 20 Des • 08.30 WIB") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = lokasi,
                    onValueChange = { lokasi = it.take(120) },
                    label = { Text("Lokasi (Opsional)") },
                    placeholder = { Text("Misal: Meunasah Gampong Lon Baroh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tandai sebagai Penting / Prioritas", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Ditampilkan paling menonjol di Portal Masyarakat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = penting, onCheckedChange = { penting = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    PopArtActionButton(
                        onClick = {
                            when {
                                judul.trim().length < 3 -> errorMsg = "Judul minimal 3 karakter."
                                isi.trim().length < 5 -> errorMsg = "Isi informasi minimal 5 karakter."
                                else -> onSave(judul.trim(), kategori, isi.trim(), tanggalKegiatan.trim(), lokasi.trim(), penting)
                            }
                        },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Publikasikan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RespondLetterRequestDialog(
    request: CitizenLetterRequestModel,
    onDismiss: () -> Unit,
    onSave: (status: LetterRequestStatus, nomorSurat: String, tanggapan: String) -> Unit
) {
    var status by remember { mutableStateOf(LetterRequestStatus.fromWire(request.status)) }
    var nomorSurat by remember { mutableStateOf(request.nomorSuratTerbit) }
    var tanggapan by remember { mutableStateOf(request.tanggapanPerangkat) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Proses Pengajuan Surat", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${request.jenisSurat} — ${request.applicantNama}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LetterRequestStatus.entries.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = nomorSurat,
                    onValueChange = { nomorSurat = it.take(80) },
                    label = { Text("Nomor Surat Terbit (Jika Selesai)") },
                    placeholder = { Text("Misal: 470/012/LB/XII/2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tanggapan,
                    onValueChange = { tanggapan = it.take(500) },
                    label = { Text("Tanggapan untuk Pemohon") },
                    placeholder = { Text("Misal: Surat selesai dicetak, silakan ambil di kantor desa.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    PopArtActionButton(
                        onClick = { onSave(status, nomorSurat.trim(), tanggapan.trim()) },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Simpan Status")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RespondReportDialog(
    report: CitizenReportModel,
    onDismiss: () -> Unit,
    onSave: (status: CitizenReportStatus, tanggapan: String) -> Unit
) {
    var status by remember { mutableStateOf(CitizenReportStatus.fromWire(report.status)) }
    var tanggapan by remember { mutableStateOf(report.tanggapanPerangkat) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Tanggapi Laporan Warga", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${report.judul} — ${report.reporterNama}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CitizenReportStatus.entries.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = tanggapan,
                    onValueChange = { tanggapan = it.take(500) },
                    label = { Text("Tanggapan Perangkat / Keamanan") },
                    placeholder = { Text("Misal: Babinsa & Kadus sudah meninjau lokasi.") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    PopArtActionButton(
                        onClick = { onSave(status, tanggapan.trim()) },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Simpan Tanggapan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficialFormDialog(
    initial: VillageOfficialModel?,
    residents: List<PendudukEntity>,
    onDismiss: () -> Unit,
    onSave: (
        nik: String,
        namaLengkap: String,
        jabatan: JabatanPerangkat,
        dusunTugas: String,
        aktif: Boolean
    ) -> Unit
) {
    var nik by remember { mutableStateOf(initial?.nik ?: "") }
    var nama by remember { mutableStateOf(initial?.namaLengkap ?: "") }
    var jabatan by remember {
        mutableStateOf(JabatanPerangkat.fromLabel(initial?.jabatan ?: JabatanPerangkat.KASI_PELAYANAN.label))
    }
    var dusunTugas by remember { mutableStateOf(initial?.dusunTugas ?: "") }
    var aktif by remember { mutableStateOf(initial?.aktif ?: true) }
    var showResidentPicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "Tambah Perangkat Desa" else "Ubah Perangkat Desa",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Pilih dari data warga BIP-WNI atau ketik manual 16 digit NIK (termasuk Babinsa / Bhabinkamtibmas dari luar desa).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (initial == null && residents.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showResidentPicker = true },
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih Cepat dari Daftar Warga")
                    }
                }

                OutlinedTextField(
                    value = nik,
                    onValueChange = { raw ->
                        errorMsg = null
                        if (initial == null) {
                            nik = raw.filter { it.isDigit() }.take(16)
                        }
                    },
                    enabled = initial == null,
                    label = { Text("NIK (16 Digit) *") },
                    supportingText = { Text("${nik.length}/16 digit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nama,
                    onValueChange = {
                        errorMsg = null
                        nama = it.take(120)
                    },
                    label = { Text("Nama Lengkap Perangkat *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Jabatan / Peran *",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JabatanPerangkat.entries.forEach { roleOpt ->
                        FilterChip(
                            selected = jabatan == roleOpt,
                            onClick = { jabatan = roleOpt },
                            label = { Text(roleOpt.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = dusunTugas,
                    onValueChange = { dusunTugas = it.take(60) },
                    label = { Text("Wilayah / Dusun Tugas (Opsional)") },
                    placeholder = { Text("Misal: Dusun Lamsutra / Lon Awee / Desa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Status Akses Aktif", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Nonaktifkan untuk mencabut akses portal sementara",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = aktif, onCheckedChange = { aktif = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    PopArtActionButton(
                        onClick = {
                            when {
                                nik.length != 16 -> errorMsg = "NIK harus tepat 16 digit angka."
                                nama.trim().length < 3 -> errorMsg = "Nama lengkap minimal 3 karakter."
                                else -> onSave(nik, nama.trim(), jabatan, dusunTugas.trim(), aktif)
                            }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("admin_save_official_btn")
                    ) {
                        Text("Simpan Perangkat")
                    }
                }
            }
        }
    }

    if (showResidentPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(residents, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) residents.take(40)
            else residents.filter {
                it.namaLengkap.lowercase().contains(q) || it.nik.contains(q)
            }.take(40)
        }

        Dialog(
            onDismissRequest = { showResidentPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Pilih Warga sebagai Perangkat", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Cari Nama atau NIK") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        items(filtered, key = { it.id }) { person ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        nik = person.nik.filter { it.isDigit() }.take(16)
                                        nama = person.namaLengkap
                                        dusunTugas = person.dusun.ifBlank { "Gampong Lon Baroh" }
                                        showResidentPicker = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Text(person.namaLengkap, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "NIK ${person.nik} • ${person.dusun.ifBlank { "Lon Baroh" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                    TextButton(
                        onClick = { showResidentPicker = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

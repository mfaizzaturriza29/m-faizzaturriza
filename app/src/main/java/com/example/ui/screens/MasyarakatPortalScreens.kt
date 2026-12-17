package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.AnnouncementKategori
import com.example.data.remote.CitizenLetterRequestModel
import com.example.data.remote.CitizenReportKategori
import com.example.data.remote.CitizenReportModel
import com.example.data.remote.CitizenReportStatus
import com.example.data.remote.LetterRequestStatus
import com.example.data.remote.PortalRole
import com.example.data.remote.VillageAnnouncementModel
import com.example.data.repository.PortalSessionState
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtIconFrame
import com.example.ui.components.PopArtSectionHeader
import com.example.ui.components.PopArtStickerBadge
import com.example.ui.components.popHalftoneDots
import com.example.ui.viewmodel.CitizenDataBundle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MasyarakatHeaderCard(
    session: PortalSessionState.Active,
    googleEmail: String,
    subtitle: String,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    onEditProfile: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val isKeamanan = session.role.isKeamanan || session.role == PortalRole.KEAMANAN

    PopArtCardBox(
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        shadowOffset = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .popHalftoneDots(
                    dotColor = Color.White.copy(alpha = 0.16f),
                    dotRadius = 2.4.dp,
                    spacing = 12.dp,
                    cornerFadeOnly = true
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PopArtStickerBadge(
                            text = if (isKeamanan) "PORTAL KEAMANAN" else "PORTAL MASYARAKAT",
                            containerColor = if (isKeamanan) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            contentColor = if (isKeamanan) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            rotationDeg = -1.5f
                        )
                        Text(
                            text = session.namaLengkap.ifBlank { "Warga Gampong Lon Baroh" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f)
                        )
                    }

                    Box {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.testTag("citizen_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Menu Akun Warga",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Email: ${googleEmail.ifBlank { "Akun Google" }}") },
                                onClick = { showMenu = false },
                                enabled = false
                            )
                            if (onEditProfile != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    text = { Text("Ubah Nama / No. KTA") },
                                    onClick = {
                                        showMenu = false
                                        onEditProfile()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                text = { Text("Ganti NIK / Kunci Portal") },
                                onClick = {
                                    showMenu = false
                                    onSwitchNik()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                },
                                text = { Text("Keluar Akun Google") },
                                onClick = {
                                    showMenu = false
                                    onSignOut()
                                }
                            )
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "NIK: ${session.nik}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (session.noKta.isNotBlank() && session.noKta != "-" && isKeamanan) {
                            PopArtStickerBadge(
                                text = "KTA: ${session.noKta}",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MasyarakatInfoAgendaTab(
    session: PortalSessionState.Active,
    googleEmail: String,
    citizenData: CitizenDataBundle,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onEditProfile: (() -> Unit)? = null
) {
    var selectedCategory by remember { mutableStateOf<String>("Semua") }
    val categories = remember {
        listOf("Semua") + AnnouncementKategori.entries.map { it.label }
    }
    val filteredInfos = remember(citizenData.announcements, selectedCategory) {
        if (selectedCategory == "Semua") {
            citizenData.announcements
        } else {
            citizenData.announcements.filter { it.kategori.equals(selectedCategory, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MasyarakatHeaderCard(
                session = session,
                googleEmail = googleEmail,
                subtitle = "Agenda kegiatan, jadwal pelayanan & pengumuman resmi Gampong Lon Baroh.",
                onSwitchNik = onSwitchNik,
                onSignOut = onSignOut,
                onEditProfile = onEditProfile
            )
        }

        item {
            PopArtSectionHeader(
                title = "Agenda & Pemberitahuan Desa",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (filteredInfos.isEmpty()) {
            item {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PopArtIconFrame(
                            size = 56.dp,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = CircleShape,
                            shadowOffset = 3.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "Belum ada informasi atau agenda",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pengumuman resmi dan jadwal kegiatan dari perangkat desa akan tampil di sini secara real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredInfos, key = { it.id }) { item ->
                AnnouncementPopArtCard(item = item)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnouncementPopArtCard(
    item: VillageAnnouncementModel,
    trailingActions: (@Composable () -> Unit)? = null
) {
    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = if (item.penting) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PopArtStickerBadge(
                        text = item.kategori.uppercase(Locale.ROOT),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (item.penting) {
                        PopArtStickerBadge(
                            text = "PENTING",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                if (trailingActions != null) {
                    trailingActions()
                }
            }

            Text(
                text = item.judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = item.isi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.tanggalKegiatan.isNotBlank() || item.lokasi.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.tanggalKegiatan.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = "Tanggal Kegiatan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.tanggalKegiatan,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (item.lokasi.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Lokasi Kegiatan",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.lokasi,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            val dateStr = item.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(it)
            } ?: "Baru saja"

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${item.authorName.ifBlank { "Perangkat Desa" }} (${item.authorJabatan.ifBlank { "Perangkat" }}) • $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MasyarakatAjukanSuratTab(
    session: PortalSessionState.Active,
    googleEmail: String,
    citizenData: CitizenDataBundle,
    onSubmitLetterRequest: (jenisSurat: String, keperluan: String, catatan: String, onSuccess: () -> Unit) -> Unit,
    onDeleteLetterRequest: (String) -> Unit,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onEditProfile: (() -> Unit)? = null
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MasyarakatHeaderCard(
                session = session,
                googleEmail = googleEmail,
                subtitle = "Ajukan pembuatan surat pengantar ke Kantor Keuchik & pantau status penerbitannya.",
                onSwitchNik = onSwitchNik,
                onSignOut = onSignOut,
                onEditProfile = onEditProfile
            )
        }

        item {
            PopArtActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowOffset = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_add_letter_req_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ajukan Surat Pengantar Baru", style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            PopArtSectionHeader(
                title = "Riwayat Pengajuan Surat (${citizenData.myLetterRequests.size})",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (citizenData.myLetterRequests.isEmpty()) {
            item {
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
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Belum ada pengajuan surat", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tekan tombol di atas untuk mengajukan surat pengantar Domisili, SKTM, Usaha, KTP/KK, SKCK, atau Nikah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(citizenData.myLetterRequests, key = { it.id }) { req ->
                CitizenLetterRequestCard(
                    req = req,
                    onCancelClick = if (req.status == LetterRequestStatus.PENDING.wireValue) {
                        { deleteConfirmId = req.id }
                    } else null
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateLetterRequestDialog(
            onDismiss = { showCreateDialog = false },
            onSubmit = { jenis, keperluan, catatan ->
                onSubmitLetterRequest(jenis, keperluan, catatan) {
                    showCreateDialog = false
                }
            }
        )
    }

    if (deleteConfirmId != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Batalkan Pengajuan Surat?") },
            text = { Text("Pengajuan surat yang masih menunggu ini akan dihapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = deleteConfirmId ?: return@TextButton
                        deleteConfirmId = null
                        onDeleteLetterRequest(id)
                    }
                ) {
                    Text("Batalkan", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun CitizenLetterRequestCard(
    req: CitizenLetterRequestModel,
    onCancelClick: (() -> Unit)?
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
                if (onCancelClick != null) {
                    IconButton(onClick = onCancelClick) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Batalkan Pengajuan Surat",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = req.jenisSurat,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Keperluan: ${req.keperluan}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (req.catatanPemohon.isNotBlank()) {
                Text(
                    text = "Catatan Anda: ${req.catatanPemohon}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (req.nomorSuratTerbit.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nomor Surat Terbit: ${req.nomorSuratTerbit}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (req.tanggapanPerangkat.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Tanggapan Perangkat (${req.handledByName.ifBlank { "Petugas Desa" }}):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = req.tanggapanPerangkat,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            val dateStr = req.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(it)
            } ?: "Baru saja"
            Text(
                text = "Diajukan: $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateLetterRequestDialog(
    onDismiss: () -> Unit,
    onSubmit: (jenisSurat: String, keperluan: String, catatan: String) -> Unit
) {
    var selectedType by remember { mutableStateOf(LETTER_TYPE_OPTIONS.first()) }
    var keperluan by remember { mutableStateOf("") }
    var catatan by remember { mutableStateOf("") }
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
                    text = "Ajukan Surat Pengantar",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Pilih jenis surat dan jelaskan keperluannya agar dapat segera diproses Perangkat Desa.",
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

                Text(
                    text = "Jenis Surat",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LETTER_TYPE_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = selectedType == option,
                            onClick = { selectedType = option },
                            label = { Text(option) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = keperluan,
                    onValueChange = {
                        errorMsg = null
                        keperluan = it.take(300)
                    },
                    label = { Text("Keperluan Pengajuan *") },
                    placeholder = { Text("Misal: Syarat pendaftaran beasiswa / usaha") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it.take(400) },
                    label = { Text("Catatan Tambahan (Opsional)") },
                    placeholder = { Text("Nomor HP aktif atau detail tambahan") },
                    minLines = 2,
                    maxLines = 3,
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
                        onClick = {
                            if (keperluan.trim().length < 5) {
                                errorMsg = "Isi keperluan surat minimal 5 karakter."
                            } else {
                                onSubmit(selectedType, keperluan.trim(), catatan.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("citizen_submit_letter_btn")
                    ) {
                        Text("Kirim Pengajuan")
                    }
                }
            }
        }
    }
}

@Composable
fun MasyarakatLaporDesaTab(
    session: PortalSessionState.Active,
    googleEmail: String,
    citizenData: CitizenDataBundle,
    onSubmitReport: (
        kategori: CitizenReportKategori,
        judul: String,
        lokasi: String,
        isiLaporan: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteReport: (String) -> Unit,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onEditProfile: (() -> Unit)? = null
) {
    var showCreateReportDialog by remember { mutableStateOf(false) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MasyarakatHeaderCard(
                session = session,
                googleEmail = googleEmail,
                subtitle = "Laporkan kendala infrastruktur, kebersihan, keamanan (Babinsa/Bhabinkamtibmas) atau layanan desa.",
                onSwitchNik = onSwitchNik,
                onSignOut = onSignOut,
                onEditProfile = onEditProfile
            )
        }

        item {
            PopArtActionButton(
                onClick = { showCreateReportDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowOffset = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_add_report_button")
            ) {
                Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kirim Laporan / Aspirasi Baru", style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            PopArtSectionHeader(
                title = "Laporan Saya (${citizenData.myReports.size})",
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (citizenData.myReports.isEmpty()) {
            item {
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
                            imageVector = Icons.Rounded.ReportProblem,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Belum ada laporan terkirim", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Kirim laporan kejadian, jalan rusak, lampu penerangan, atau informasi kamtibmas ke perangkat desa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(citizenData.myReports, key = { it.id }) { report ->
                CitizenReportCard(
                    report = report,
                    onDeleteClick = if (report.status == CitizenReportStatus.TERKIRIM.wireValue) {
                        { deleteConfirmId = report.id }
                    } else null
                )
            }
        }
    }

    if (showCreateReportDialog) {
        CreateCitizenReportDialog(
            onDismiss = { showCreateReportDialog = false },
            onSubmit = { kat, judul, lokasi, isi ->
                onSubmitReport(kat, judul, lokasi, isi) {
                    showCreateReportDialog = false
                }
            }
        )
    }

    if (deleteConfirmId != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Hapus Laporan?") },
            text = { Text("Laporan ini belum ditinjau perangkat desa dan akan dihapus permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = deleteConfirmId ?: return@TextButton
                        deleteConfirmId = null
                        onDeleteReport(id)
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun CitizenReportCard(
    report: CitizenReportModel,
    onDeleteClick: (() -> Unit)?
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                if (onDeleteClick != null) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Hapus Laporan",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = report.judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (report.lokasi.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = report.lokasi,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = report.isiLaporan,
                style = MaterialTheme.typography.bodyMedium
            )

            if (report.tanggapanPerangkat.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Tanggapan (${report.handledByName.ifBlank { "Perangkat Desa" }}):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = report.tanggapanPerangkat,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            val dateStr = report.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(it)
            } ?: "Baru saja"
            Text(
                text = "Dikirim: $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCitizenReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        kategori: CitizenReportKategori,
        judul: String,
        lokasi: String,
        isiLaporan: String
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(CitizenReportKategori.INFRASTRUKTUR) }
    var judul by remember { mutableStateOf("") }
    var lokasi by remember { mutableStateOf("") }
    var isiLaporan by remember { mutableStateOf("") }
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
                    text = "Kirim Laporan ke Perangkat Desa",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Laporan akan diteruskan kepada Perangkat Desa, Kepala Dusun, Babinsa, atau Bhabinkamtibmas.",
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

                Text(
                    text = "Kategori Laporan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CitizenReportKategori.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = judul,
                    onValueChange = {
                        errorMsg = null
                        judul = it.take(120)
                    },
                    label = { Text("Judul Laporan *") },
                    placeholder = { Text("Misal: Lampu jalan padam di Dusun Lamsutra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = lokasi,
                    onValueChange = { lokasi = it.take(120) },
                    label = { Text("Lokasi / Dusun") },
                    placeholder = { Text("Misal: Dusun Lon Awee RT 000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = isiLaporan,
                    onValueChange = {
                        errorMsg = null
                        isiLaporan = it.take(1000)
                    },
                    label = { Text("Detail Laporan *") },
                    placeholder = { Text("Jelaskan kronologi atau kondisi di lapangan") },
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
                        onClick = {
                            when {
                                judul.trim().length < 4 -> errorMsg = "Judul laporan minimal 4 karakter."
                                isiLaporan.trim().length < 10 -> errorMsg = "Detail laporan minimal 10 karakter."
                                else -> onSubmit(selectedCategory, judul.trim(), lokasi.trim(), isiLaporan.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("citizen_submit_report_btn")
                    ) {
                        Text("Kirim Laporan")
                    }
                }
            }
        }
    }
}

@Composable
fun KeamananKamtibmasTab(
    session: PortalSessionState.Active,
    googleEmail: String,
    citizenData: CitizenDataBundle,
    onUpdateReportStatus: (
        reportId: String,
        status: CitizenReportStatus,
        tanggapan: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onEditProfile: (() -> Unit)? = null
) {
    var respondingReport by remember { mutableStateOf<CitizenReportModel?>(null) }
    val openCount = remember(citizenData.securityReports) {
        citizenData.securityReports.count {
            it.status == CitizenReportStatus.TERKIRIM.wireValue ||
                it.status == CitizenReportStatus.DITINJAU.wireValue
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MasyarakatHeaderCard(
                session = session,
                googleEmail = googleEmail,
                subtitle = "Pantau & tindak lanjuti laporan Keamanan & Ketertiban (Kamtibmas) warga Gampong Lon Baroh.",
                onSwitchNik = onSwitchNik,
                onSignOut = onSignOut,
                onEditProfile = onEditProfile
            )
        }

        item {
            PopArtCardBox(
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shadowOffset = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PopArtIconFrame(
                        size = 44.dp,
                        containerColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp),
                        shadowOffset = 3.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "Akses Keamanan Kamtibmas",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Akses Khusus Keamanan (KTA Terlampir)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$openCount laporan aktif menunggu penanganan. Data kependudukan warga tetap terlindungi & hanya untuk Perangkat Desa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            PopArtSectionHeader(
                title = "Laporan Kamtibmas Desa (${citizenData.securityReports.size})",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (citizenData.securityReports.isEmpty()) {
            item {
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
                        PopArtIconFrame(
                            size = 56.dp,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = CircleShape,
                            shadowOffset = 3.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "Belum ada laporan Kamtibmas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Laporan warga berkategori Keamanan & Ketertiban akan muncul di sini secara real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(citizenData.securityReports, key = { it.id }) { report ->
                KeamananReportCard(
                    report = report,
                    onRespond = { respondingReport = report }
                )
            }
        }
    }

    respondingReport?.let { target ->
        KeamananRespondDialog(
            report = target,
            onDismiss = { respondingReport = null },
            onSave = { status, tanggapan ->
                onUpdateReportStatus(target.id, status, tanggapan) {
                    respondingReport = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeamananReportCard(
    report: CitizenReportModel,
    onRespond: () -> Unit
) {
    val status = CitizenReportStatus.fromWire(report.status)
    val isClosed = status == CitizenReportStatus.SELESAI || status == CitizenReportStatus.DITOLAK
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PopArtStickerBadge(
                    text = status.label.uppercase(Locale.ROOT),
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
                PopArtStickerBadge(
                    text = report.kategori.uppercase(Locale.ROOT),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (report.reporterKta.isNotBlank() && report.reporterKta != "-") {
                    PopArtStickerBadge(
                        text = "KTA: ${report.reporterKta}",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Text(
                text = report.judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Pelapor: ${report.reporterNama} (${report.reporterNik})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (report.lokasi.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Lokasi Kejadian",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = report.lokasi,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = report.isiLaporan,
                style = MaterialTheme.typography.bodyMedium
            )

            if (report.tanggapanPerangkat.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Tanggapan (${report.handledByName.ifBlank { "Petugas Keamanan" }}):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = report.tanggapanPerangkat,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            val dateStr = report.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(it)
            } ?: "Baru saja"
            Text(
                text = "Dikirim: $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isClosed) {
                Text(
                    text = "Laporan telah ditutup (${status.label}).",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                PopArtActionButton(
                    onClick = onRespond,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keamanan_respond_report_${report.id}")
                ) {
                    Text("Tanggapi / Perbarui Status")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeamananRespondDialog(
    report: CitizenReportModel,
    onDismiss: () -> Unit,
    onSave: (CitizenReportStatus, String) -> Unit
) {
    val allowedStatuses = remember {
        listOf(
            CitizenReportStatus.DITINJAU,
            CitizenReportStatus.SELESAI,
            CitizenReportStatus.DITOLAK
        )
    }
    var status by remember {
        val current = CitizenReportStatus.fromWire(report.status)
        mutableStateOf(
            if (current in allowedStatuses) current else CitizenReportStatus.DITINJAU
        )
    }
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
                Text("Tindak Lanjut Kamtibmas", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${report.judul} — ${report.reporterNama}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Status Penanganan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allowedStatuses.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = tanggapan,
                    onValueChange = { tanggapan = it.take(500) },
                    label = { Text("Tanggapan Keamanan / Hasil Patroli") },
                    placeholder = { Text("Catat tindakan di lapangan atau arahan untuk pelapor") },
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
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("keamanan_save_report_status_btn")
                    ) {
                        Text("Simpan Tanggapan")
                    }
                }
            }
        }
    }
}


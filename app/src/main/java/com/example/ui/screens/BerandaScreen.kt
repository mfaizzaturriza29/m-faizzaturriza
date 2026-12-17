package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SuratEntity
import com.example.data.remote.PortalRole
import com.example.data.repository.CloudSyncState
import com.example.data.repository.PortalSessionState
import com.example.ui.components.DusunDistributionCard
import com.example.ui.components.GenderDonutChartCard
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtIconFrame
import com.example.ui.components.PopArtSectionHeader
import com.example.ui.components.PopArtStickerBadge
import com.example.ui.components.popHalftoneDots
import com.example.ui.viewmodel.LonBarohUiState
import java.util.Locale

@Composable
fun BerandaScreen(
    uiState: LonBarohUiState,
    session: PortalSessionState.Active,
    userDisplayName: String,
    userEmail: String,
    pendingRequestsCount: Int,
    openReportsCount: Int,
    onNavigateToWarga: () -> Unit,
    onNavigateToSurat: () -> Unit,
    onNavigateToStatistik: () -> Unit,
    onNavigateToLayanan: () -> Unit,
    onOpenAddWarga: () -> Unit,
    onOpenNewLetter: () -> Unit,
    onPrintLetter: (SuratEntity) -> Unit,
    onSyncNow: () -> Unit,
    onResetToPdf: () -> Unit,
    onSwitchNik: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showOnlineSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PopArtIconFrame(
                                    size = 48.dp,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    shadowOffset = 2.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = "Gampong Lon Baroh",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Gampong Lon Baroh",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                    Text(
                                        text = "Kec. Lembah Seulawah • Kab. Aceh Besar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f)
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier.testTag("home_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Menu Pengaturan",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text("${session.namaLengkap} • ${session.jabatan}")
                                        },
                                        onClick = { showMenu = false },
                                        enabled = false
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.CloudSync, contentDescription = null)
                                        },
                                        text = { Text("Status Online Portal") },
                                        onClick = {
                                            showMenu = false
                                            showOnlineSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                                        },
                                        text = {
                                            Text(
                                                if (session.role == PortalRole.ADMIN) {
                                                    "Kelola Layanan & Perangkat"
                                                } else {
                                                    "Layanan & Laporan Warga"
                                                }
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onNavigateToLayanan()
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Sync, contentDescription = null)
                                        },
                                        text = { Text("Sinkronkan Sekarang") },
                                        onClick = {
                                            showMenu = false
                                            onSyncNow()
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Restore, contentDescription = null)
                                        },
                                        text = { Text("Pulihkan 466 Data Awal PDF") },
                                        onClick = {
                                            showMenu = false
                                            showResetConfirm = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                        },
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

                        // Verified Official Role Badge
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PopArtStickerBadge(
                                text = session.jabatan.uppercase(Locale.ROOT),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "NIK ${session.nik}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Interactive Online Sync Status Pill
                        val syncIcon = when {
                            !uiState.isOnline -> Icons.Rounded.CloudOff
                            uiState.syncStatus.state == CloudSyncState.SYNCED -> Icons.Rounded.CloudDone
                            else -> Icons.Rounded.CloudSync
                        }
                        val statusBadgeText = buildString {
                            append(if (uiState.isOnline) "Online" else "Offline")
                            append(" • Portal Perangkat")
                            if (uiState.pendingSyncCount > 0) {
                                append(" • ${uiState.pendingSyncCount} antrean")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                onClick = { showOnlineSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_status_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = syncIcon,
                                        contentDescription = "Status Sinkronisasi Online",
                                        tint = if (uiState.isOnline) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = statusBadgeText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = uiState.syncStatus.message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                onClick = { showOnlineSheet = true },
                                modifier = Modifier.testTag("open_online_collab_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "Kelola Mode Online",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Online",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingRequestsCount > 0 || openReportsCount > 0) {
            item {
                PopArtCardBox(
                    shape = MaterialTheme.shapes.large,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shadowOffset = 4.dp,
                    onClick = onNavigateToLayanan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("layanan_warga_alert_card")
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
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Layanan Masyarakat Menunggu",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$pendingRequestsCount ajuan surat • $openReportsCount laporan warga terbuka",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        PopArtStickerBadge(
                            text = "BUKA",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // KPI Grid 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        icon = Icons.Rounded.Groups,
                        label = "Total Penduduk",
                        value = uiState.stats.totalPenduduk.toString(),
                        subtitle = "Jiwa terdaftar",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        badgeColor = MaterialTheme.colorScheme.primary,
                        badgeTint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_penduduk"),
                        onClick = onNavigateToWarga
                    )
                    KpiCard(
                        icon = Icons.Rounded.FamilyRestroom,
                        label = "Kartu Keluarga",
                        value = uiState.stats.totalKk.toString(),
                        subtitle = String.format(Locale.US, "Rata %.1f jiwa/KK", uiState.stats.avgAnggotaPerKk),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        badgeColor = MaterialTheme.colorScheme.secondary,
                        badgeTint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_kk"),
                        onClick = onNavigateToWarga
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        icon = Icons.Rounded.Male,
                        label = "Laki-laki",
                        value = uiState.stats.lakiLaki.toString(),
                        subtitle = "Penduduk pria",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        badgeColor = MaterialTheme.colorScheme.secondary,
                        badgeTint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToStatistik
                    )
                    KpiCard(
                        icon = Icons.Rounded.Female,
                        label = "Perempuan",
                        value = uiState.stats.perempuan.toString(),
                        subtitle = "Penduduk wanita",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        badgeColor = MaterialTheme.colorScheme.primary,
                        badgeTint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToStatistik
                    )
                }
            }
        }

        // Quick Actions
        item {
            PopArtSectionHeader(
                title = "Layanan Cepat Desa",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.PersonAdd,
                    title = "Tambah Warga",
                    badgeColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAddWarga,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_warga")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Description,
                    title = "Cetak Surat",
                    badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenNewLetter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_new_letter")
                )
                QuickActionTile(
                    icon = Icons.Rounded.BarChart,
                    title = "Grafik Desa",
                    badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onNavigateToStatistik,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_view_stats")
                )
            }
        }

        item {
            GenderDonutChartCard(
                lakiLaki = uiState.stats.lakiLaki,
                perempuan = uiState.stats.perempuan,
                totalPenduduk = uiState.stats.totalPenduduk
            )
        }

        item {
            DusunDistributionCard(dusunStats = uiState.stats.dusunStats)
        }

        // Recent Issued Letters
        item {
            PopArtSectionHeader(
                title = "Surat Pengantar Terbaru",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth(),
                trailing = {
                    TextButton(onClick = onNavigateToSurat) {
                        Text(
                            text = "Lihat Semua (${uiState.letters.size})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }

        if (uiState.letters.isEmpty()) {
            item {
                PopArtCardBox(
                    shape = MaterialTheme.shapes.large,
                    containerColor = MaterialTheme.colorScheme.surface,
                    shadowOffset = 4.dp,
                    onClick = { onOpenNewLetter() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PopArtIconFrame(
                            size = 46.dp,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Belum ada surat pengantar dicetak",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Ketuk di sini untuk membuat surat pengantar otomatis ber-Kop Desa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(uiState.letters.take(3), key = { it.id }) { letter ->
                PopArtCardBox(
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surface,
                    shadowOffset = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PopArtStickerBadge(
                                text = letter.nomorSurat,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = letter.jenisSurat,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = letter.namaPemohon,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(onClick = { onPrintLetter(letter) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Print,
                                    contentDescription = "Cetak PDF ${letter.jenisSurat}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOnlineSheet) {
        OnlineSyncSheet(
            uiState = uiState,
            activeRoleLabel = session.jabatan,
            activeNik = session.nik,
            onDismiss = { showOnlineSheet = false },
            onSyncNow = onSyncNow
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Pulihkan Data Awal PDF?") },
            text = {
                Text(
                    "Tindakan ini akan mengatur ulang seluruh daftar warga ke 466 data awal dari " +
                        "Buku Induk Penduduk (BIP-WNI) Gampong Lon Baroh dan menyinkronkannya ke cloud."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetToPdf()
                    }
                ) {
                    Text("Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    badgeColor: Color,
    badgeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopArtCardBox(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        containerColor = containerColor,
        contentColor = contentColor,
        shadowOffset = 4.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .popHalftoneDots(
                    dotColor = contentColor.copy(alpha = 0.06f),
                    dotRadius = 1.6.dp,
                    spacing = 10.dp,
                    cornerFadeOnly = true
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = badgeTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = contentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    badgeColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopArtCardBox(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 3.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PopArtIconFrame(
                size = 42.dp,
                containerColor = badgeColor,
                shape = CircleShape,
                shadowOffset = 2.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

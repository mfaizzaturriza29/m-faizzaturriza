package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.AgePyramidChartCard
import com.example.ui.components.DusunDistributionCard
import com.example.ui.components.GenderDonutChartCard
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtSectionHeader
import com.example.ui.components.RankedBarChartCard
import com.example.ui.viewmodel.LonBarohUiState
import java.util.Locale

@Composable
fun StatistikScreen(
    uiState: LonBarohUiState,
    onResetToPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Statistik & Demografi Desa",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Grafik terhitung otomatis secara real-time mengikuti setiap perubahan data warga.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Summary KPI Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChipCard(
                    label = "Penduduk",
                    value = uiState.stats.totalPenduduk.toString(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                StatChipCard(
                    label = "Total KK",
                    value = uiState.stats.totalKk.toString(),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f)
                )
                StatChipCard(
                    label = "Rata/KK",
                    value = String.format(Locale.US, "%.1f", uiState.stats.avgAnggotaPerKk),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                StatChipCard(
                    label = "Kepala KK",
                    value = uiState.stats.kepalaKeluargaCount.toString(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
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
            AgePyramidChartCard(ageGroups = uiState.stats.ageGroups)
        }

        item {
            DusunDistributionCard(dusunStats = uiState.stats.dusunStats)
        }

        item {
            RankedBarChartCard(
                title = "Tingkat Pendidikan",
                subtitle = "Klasifikasi pendidikan terakhir penduduk terdaftar",
                items = uiState.stats.pendidikanStats,
                maxItems = 8
            )
        }

        item {
            RankedBarChartCard(
                title = "Mata Pencaharian / Pekerjaan",
                subtitle = "10 kategori pekerjaan utama warga Gampong Lon Baroh",
                items = uiState.stats.pekerjaanStats,
                maxItems = 10
            )
        }

        item {
            RankedBarChartCard(
                title = "Status Hubungan Dalam Keluarga (SHDK)",
                subtitle = "Komposisi peran anggota keluarga dalam Kartu Keluarga",
                items = uiState.stats.shdkStats,
                maxItems = 6
            )
        }

        item {
            PopArtCardBox(
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shadowOffset = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Referensi Data Awal PDF BIP-WNI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Buku Induk Penduduk Gampong Lon Baroh, Kec. Lembah Seulawah, Kab. Aceh Besar (Periode 17-08-2018 • 466 warga awal).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    PopArtActionButton(
                        onClick = { showResetConfirm = true },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("statistik_restore_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pulihkan 466 Data Awal PDF")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Pulihkan Data Awal PDF?") },
            text = {
                Text(
                    "Seluruh daftar warga akan dikembalikan ke 466 data awal dari PDF BIP-WNI Gampong Lon Baroh " +
                        "dan disinkronkan ulang ke cloud Firestore."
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
private fun StatChipCard(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    PopArtCardBox(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = containerColor,
        contentColor = contentColor,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

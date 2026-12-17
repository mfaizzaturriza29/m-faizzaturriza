package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PendudukEntity
import com.example.domain.DemographicsCalculator
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtStickerBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResidentDetailBottomSheet(
    resident: PendudukEntity,
    familyMembers: List<PendudukEntity>,
    onDismiss: () -> Unit,
    onEdit: (PendudukEntity) -> Unit,
    onDelete: (PendudukEntity) -> Unit,
    onCreateLetter: (PendudukEntity) -> Unit,
    onSelectFamilyMember: (PendudukEntity) -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PopArtStickerBadge(
                        text = "DUSUN ${resident.dusun} • ${resident.shdk}",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resident.namaLengkap,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "NIK: ${resident.nik}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PopArtCardBox(
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.surface,
                shadowOffset = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailField("No. Kartu Keluarga", resident.noKk)
                    DetailField("Tempat / Tanggal Lahir", "${resident.tempatLahir}, ${resident.tanggalLahir}")
                    val age = DemographicsCalculator.calculateAge(resident.tanggalLahir)
                    DetailField(
                        "Jenis Kelamin & Usia",
                        "${if (resident.jenisKelamin == "Lk") "Laki-laki" else "Perempuan"} (${age ?: "-"} tahun)"
                    )
                    DetailField("Agama", resident.agama)
                    DetailField("Pendidikan Terakhir", resident.pendidikan)
                    DetailField("Pekerjaan", resident.pekerjaan)
                    DetailField("Alamat / RT-RW", "${resident.alamat} (RT/RW ${resident.rtRw})")
                    DetailField("Nama Ayah", resident.namaAyah.ifBlank { "-" })
                    DetailField("Nama Ibu", resident.namaIbu.ifBlank { "-" })
                }
            }

            if (familyMembers.size > 1) {
                HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FamilyRestroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Anggota Satu KK (${familyMembers.size} jiwa)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                familyMembers.forEach { member ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (member.id == resident.id) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        onClick = {
                            if (member.id != resident.id) onSelectFamilyMember(member)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.namaLengkap,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${member.shdk} • ${member.pekerjaan}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = member.jenisKelamin,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            PopArtActionButton(
                onClick = { onCreateLetter(resident) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_create_letter_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Buat & Cetak Surat Pengantar")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onEdit(resident) },
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_resident_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Ubah Data")
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_delete_resident_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Hapus")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Data Warga?") },
            text = {
                Text(
                    "Data ${resident.namaLengkap} (NIK ${resident.nik}) akan dihapus secara permanen " +
                        "dari database lokal dan cloud Firestore."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(resident)
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResidentFormDialog(
    initialResident: PendudukEntity?,
    userId: String,
    onDismiss: () -> Unit,
    onSave: (PendudukEntity, Boolean) -> Unit
) {
    val isNew = initialResident == null
    var nama by remember { mutableStateOf(initialResident?.namaLengkap ?: "") }
    var nik by remember { mutableStateOf(initialResident?.nik ?: "") }
    var noKk by remember { mutableStateOf(initialResident?.noKk ?: "") }
    var tempatLahir by remember { mutableStateOf(initialResident?.tempatLahir ?: "ACEH BESAR") }
    var tanggalLahir by remember { mutableStateOf(initialResident?.tanggalLahir ?: "01-01-1990") }
    var jenisKelamin by remember { mutableStateOf(initialResident?.jenisKelamin ?: "Lk") }
    var shdk by remember { mutableStateOf(initialResident?.shdk ?: "KEPALA KELUARGA") }
    var agama by remember { mutableStateOf(initialResident?.agama ?: "ISLAM") }
    var pendidikan by remember { mutableStateOf(initialResident?.pendidikan ?: "SLTA/SEDERAJAT") }
    var pekerjaan by remember { mutableStateOf(initialResident?.pekerjaan ?: "PETANI/PEKEBUN") }
    var dusun by remember { mutableStateOf(initialResident?.dusun ?: "LAMSUTRA") }
    var alamat by remember { mutableStateOf(initialResident?.alamat ?: "JLN. B.ACEH-MEDAN, KM.53") }
    var rtRw by remember { mutableStateOf(initialResident?.rtRw ?: "000/000") }
    var namaAyah by remember { mutableStateOf(initialResident?.namaAyah ?: "") }
    var namaIbu by remember { mutableStateOf(initialResident?.namaIbu ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNew) "Tambah Data Warga" else "Ubah Data Warga",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap*") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_nama_input")
                )
                OutlinedTextField(
                    value = nik,
                    onValueChange = { nik = it.filter { ch -> ch.isDigit() }.take(16) },
                    label = { Text("NIK (16 Digit)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_nik_input")
                )
                OutlinedTextField(
                    value = noKk,
                    onValueChange = { noKk = it.filter { ch -> ch.isDigit() }.take(16) },
                    label = { Text("Nomor KK (16 Digit)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_kk_input")
                )

                Text("Jenis Kelamin*", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = jenisKelamin == "Lk",
                        onClick = { jenisKelamin = "Lk" },
                        label = { Text("Laki-laki (Lk)") }
                    )
                    FilterChip(
                        selected = jenisKelamin == "Pr",
                        onClick = { jenisKelamin = "Pr" },
                        label = { Text("Perempuan (Pr)") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tempatLahir,
                        onValueChange = { tempatLahir = it },
                        label = { Text("Tempat Lahir") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tanggalLahir,
                        onValueChange = { tanggalLahir = it },
                        label = { Text("Tgl Lahir (dd-MM-yyyy)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Wilayah Dusun", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LAMSUTRA", "LON AWEE", "BELUM TERCATAT").forEach { option ->
                        FilterChip(
                            selected = dusun == option,
                            onClick = { dusun = option },
                            label = { Text(option) }
                        )
                    }
                }

                Text("Status Dalam Keluarga (SHDK)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("KEPALA KELUARGA", "ISTRI", "ANAK", "FAMILI LAIN", "CUCU").forEach { option ->
                        FilterChip(
                            selected = shdk == option,
                            onClick = { shdk = option },
                            label = { Text(option) }
                        )
                    }
                }

                OutlinedTextField(
                    value = pendidikan,
                    onValueChange = { pendidikan = it },
                    label = { Text("Pendidikan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pekerjaan,
                    onValueChange = { pekerjaan = it },
                    label = { Text("Pekerjaan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    label = { Text("Alamat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = namaAyah,
                        onValueChange = { namaAyah = it },
                        label = { Text("Nama Ayah") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = namaIbu,
                        onValueChange = { namaIbu = it },
                        label = { Text("Nama Ibu") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        nama.isBlank() -> errorMsg = "Nama lengkap tidak boleh kosong."
                        nik.length < 8 -> errorMsg = "NIK minimal 8 digit (standar 16 digit)."
                        noKk.length < 8 -> errorMsg = "Nomor KK minimal 8 digit (standar 16 digit)."
                        else -> {
                            val now = System.currentTimeMillis()
                            val entity = PendudukEntity(
                                id = initialResident?.id ?: "",
                                userId = userId,
                                noUrut = initialResident?.noUrut ?: 0,
                                namaLengkap = nama,
                                nik = nik,
                                noKk = noKk,
                                tempatLahir = tempatLahir,
                                tanggalLahir = tanggalLahir,
                                jenisKelamin = jenisKelamin,
                                shdk = shdk,
                                agama = agama,
                                pendidikan = pendidikan,
                                pekerjaan = pekerjaan,
                                namaAyah = namaAyah,
                                namaIbu = namaIbu,
                                alamat = alamat,
                                rtRw = rtRw,
                                dusun = dusun,
                                createdAtMillis = initialResident?.createdAtMillis ?: now,
                                updatedAtMillis = now
                            )
                            onSave(entity, isNew)
                        }
                    }
                },
                modifier = Modifier.testTag("form_save_resident_button")
            ) {
                Text(if (isNew) "Simpan Warga" else "Perbarui")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

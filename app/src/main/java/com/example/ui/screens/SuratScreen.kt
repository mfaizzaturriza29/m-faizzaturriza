package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.PendudukEntity
import com.example.data.local.SuratEntity
import com.example.domain.DemographicsCalculator
import com.example.print.SuratPrintHelper
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtIconFrame
import com.example.ui.components.PopArtSectionHeader
import com.example.ui.components.PopArtStickerBadge
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.viewmodel.LonBarohUiState
import java.util.Calendar

private data class LetterPreset(
    val title: String,
    val defaultPurpose: String,
    val defaultNote: String
)

private val letterPresets = listOf(
    LetterPreset(
        title = "Surat Keterangan Domisili",
        defaultPurpose = "Melengkapi persyaratan administrasi kependudukan dan keterangan domisili tempat tinggal.",
        defaultNote = "Yang bersangkutan berdomisili tetap di Gampong Lon Baroh Kecamatan Lembah Seulawah."
    ),
    LetterPreset(
        title = "Surat Pengantar KTP / KK",
        defaultPurpose = "Pengurusan penerbitan/pembaruan KTP-el dan Kartu Keluarga di Disdukcapil Aceh Besar.",
        defaultNote = "Data telah disesuaikan dengan Buku Induk Penduduk Gampong Lon Baroh."
    ),
    LetterPreset(
        title = "Surat Keterangan Usaha",
        defaultPurpose = "Pengajuan modal usaha mikro / administrasi perbankan dan perizinan usaha.",
        defaultNote = "Yang bersangkutan memiliki usaha produktif di wilayah Gampong Lon Baroh."
    ),
    LetterPreset(
        title = "Surat Keterangan Tidak Mampu (SKTM)",
        defaultPurpose = "Pengurusan beasiswa pendidikan / jaminan kesehatan / bantuan sosial.",
        defaultNote = "Keluarga yang bersangkutan tergolong warga kurang mampu di Gampong Lon Baroh."
    ),
    LetterPreset(
        title = "Surat Pengantar SKCK",
        defaultPurpose = "Pengurusan Surat Keterangan Catatan Kepolisian (SKCK) untuk melamar pekerjaan.",
        defaultNote = "Selama berdomisili di Gampong Lon Baroh berkelakuan baik dan tidak pernah tersangkut masalah hukum."
    ),
    LetterPreset(
        title = "Surat Pengantar Nikah",
        defaultPurpose = "Melengkapi berkas administrasi pencatatan pernikahan di KUA Kecamatan Lembah Seulawah.",
        defaultNote = "Diberikan sebagai pengantar resmi dari Pemerintahan Gampong Lon Baroh."
    ),
    LetterPreset(
        title = "Surat Keterangan Pindah",
        defaultPurpose = "Pengurusan administrasi pindah datang/keluar penduduk antar wilayah.",
        defaultNote = "Mohon kiranya dapat dibantu proses administrasi kependudukan lebih lanjut."
    )
)

val LETTER_TYPE_OPTIONS: List<String> = letterPresets.map { it.title }

private fun formatTodayIndonesian(): String {
    val cal = Calendar.getInstance()
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val months = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    val month = months.getOrElse(cal.get(Calendar.MONTH)) { "Desember" }
    val year = cal.get(Calendar.YEAR)
    return "$day $month $year"
}

@Composable
fun SuratScreen(
    uiState: LonBarohUiState,
    onCreateNewLetter: () -> Unit,
    onEditLetter: (SuratEntity) -> Unit,
    onDeleteLetter: (SuratEntity) -> Unit,
    onShareError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var letterToDelete by remember { mutableStateOf<SuratEntity?>(null) }

    val filteredLetters = remember(uiState.letters, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            uiState.letters
        } else {
            uiState.letters.filter { letter ->
                letter.namaPemohon.lowercase().contains(q) ||
                    letter.jenisSurat.lowercase().contains(q) ||
                    letter.nomorSurat.lowercase().contains(q) ||
                    letter.keperluan.lowercase().contains(q)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Layanan & Arsip Surat",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${uiState.letters.size} dokumen surat tersimpan & tersinkron cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PopArtActionButton(
                            onClick = onCreateNewLetter,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowOffset = 3.dp,
                            modifier = Modifier.testTag("surat_create_new_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buat Surat")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nomor surat, jenis surat, atau nama pemohon...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("surat_search_input")
                    )
                }
                HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
            }
        }

        if (filteredLetters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PopArtIconFrame(
                        size = 74.dp,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = CircleShape,
                        shadowOffset = 4.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = if (uiState.letters.isEmpty()) {
                            "Belum Ada Arsip Surat Pengantar"
                        } else {
                            "Surat Tidak Ditemukan"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Pilih warga dari Buku Induk Penduduk untuk mengisi biodata surat secara otomatis dan mencetak PDF ber-Kop Gampong.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (uiState.letters.isEmpty()) {
                        PopArtActionButton(
                            onClick = onCreateNewLetter,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("surat_empty_create_button")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buat Surat Otomatis")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredLetters, key = { it.id }) { letter ->
                    SuratArchiveCard(
                        letter = letter,
                        onPrint = { SuratPrintHelper.printLetterPdf(context, letter) },
                        onShare = {
                            val res = SuratPrintHelper.shareLetterPdf(context, letter)
                            if (res.isFailure) {
                                onShareError(res.exceptionOrNull()?.localizedMessage ?: "Gagal membagikan PDF.")
                            }
                        },
                        onEdit = { onEditLetter(letter) },
                        onDelete = { letterToDelete = letter }
                    )
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    letterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { letterToDelete = null },
            title = { Text("Hapus Arsip Surat?") },
            text = {
                Text(
                    "Arsip ${target.jenisSurat} (${target.nomorSurat}) atas nama ${target.namaPemohon} " +
                        "akan dihapus dari database lokal & cloud."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteLetter(target)
                        letterToDelete = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { letterToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SuratArchiveCard(
    letter: SuratEntity,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    PopArtCardBox(
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surat_card_${letter.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PopArtStickerBadge(
                        text = letter.nomorSurat,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = letter.jenisSurat,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${letter.namaPemohon} • NIK ${letter.nikPemohon}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = letter.tanggalSurat,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Keperluan: ${letter.keperluan}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PopArtActionButton(
                    onClick = onPrint,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("surat_print_${letter.id}")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak PDF")
                }
                OutlinedButton(
                    onClick = onShare,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("surat_share_${letter.id}")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Ubah Surat")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus Surat",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuratBuilderSheet(
    userId: String,
    residents: List<PendudukEntity>,
    initialResident: PendudukEntity?,
    initialLetter: SuratEntity?,
    defaultNomorSurat: String,
    defaultKeuchikName: String,
    onDismiss: () -> Unit,
    onSaveLetter: (SuratEntity, Boolean, (SuratEntity) -> Unit) -> Unit,
    initialJenisSurat: String? = null,
    initialKeperluan: String? = null,
    initialFallbackNama: String? = null,
    initialFallbackNik: String? = null
) {
    val context = LocalContext.current
    val isNew = initialLetter == null
    val hasExplicitFallbackApplicant = !initialFallbackNama.isNullOrBlank() || !initialFallbackNik.isNullOrBlank()
    val initialSelectedResident = remember(initialResident, initialLetter, residents, initialFallbackNik) {
        initialResident
            ?: initialLetter?.let { letter -> residents.firstOrNull { it.id == letter.pendudukId } }
            ?: initialFallbackNik?.takeIf { it.isNotBlank() }?.let { targetNik ->
                residents.firstOrNull { it.nik == targetNik }
            }
            ?: if (hasExplicitFallbackApplicant) null else residents.firstOrNull()
    }

    var selectedResidentId by remember {
        mutableStateOf(initialLetter?.pendudukId ?: initialSelectedResident?.id ?: "")
    }
    var namaPemohon by remember {
        mutableStateOf(
            initialLetter?.namaPemohon
                ?: initialSelectedResident?.namaLengkap
                ?: initialFallbackNama
                ?: ""
        )
    }
    var nikPemohon by remember {
        mutableStateOf(
            initialLetter?.nikPemohon
                ?: initialSelectedResident?.nik
                ?: initialFallbackNik
                ?: ""
        )
    }
    var noKkPemohon by remember {
        mutableStateOf(initialLetter?.noKkPemohon ?: initialSelectedResident?.noKk ?: "")
    }
    var ttlPemohon by remember {
        mutableStateOf(
            initialLetter?.tempatTanggalLahir ?: initialSelectedResident?.let {
                "${it.tempatLahir}, ${DemographicsCalculator.formatReadableDate(it.tanggalLahir)}"
            } ?: ""
        )
    }
    var jkPemohon by remember {
        mutableStateOf(
            initialLetter?.jenisKelamin ?: initialSelectedResident?.let {
                if (it.jenisKelamin.equals("Lk", ignoreCase = true)) "Laki-laki" else "Perempuan"
            } ?: "Laki-laki"
        )
    }
    var agamaPemohon by remember {
        mutableStateOf(initialLetter?.agama ?: initialSelectedResident?.agama ?: "ISLAM")
    }
    var pekerjaanPemohon by remember {
        mutableStateOf(initialLetter?.pekerjaan ?: initialSelectedResident?.pekerjaan ?: "")
    }
    var alamatPemohon by remember {
        mutableStateOf(initialLetter?.alamatPemohon ?: initialSelectedResident?.alamat ?: "JLN. B.ACEH-MEDAN, KM.53")
    }
    var dusunPemohon by remember {
        mutableStateOf(initialLetter?.dusunPemohon ?: initialSelectedResident?.dusun ?: "LAMSUTRA")
    }

    val matchedPreset = remember(initialJenisSurat) {
        initialJenisSurat?.let { target ->
            letterPresets.firstOrNull { it.title.equals(target, ignoreCase = true) }
        }
    }

    var jenisSurat by remember {
        mutableStateOf(
            initialLetter?.jenisSurat
                ?: initialJenisSurat?.takeIf { it.isNotBlank() }
                ?: letterPresets.first().title
        )
    }
    var nomorSurat by remember {
        mutableStateOf(initialLetter?.nomorSurat ?: defaultNomorSurat)
    }
    var tanggalSurat by remember {
        mutableStateOf(initialLetter?.tanggalSurat ?: formatTodayIndonesian())
    }
    var keperluan by remember {
        mutableStateOf(
            initialLetter?.keperluan
                ?: initialKeperluan?.takeIf { it.isNotBlank() }
                ?: matchedPreset?.defaultPurpose
                ?: letterPresets.first().defaultPurpose
        )
    }
    var keteranganTambahan by remember {
        mutableStateOf(
            initialLetter?.keteranganTambahan
                ?: matchedPreset?.defaultNote
                ?: letterPresets.first().defaultNote
        )
    }
    var namaPejabat by remember {
        mutableStateOf(initialLetter?.namaPejabat ?: defaultKeuchikName)
    }
    var jabatanPejabat by remember {
        mutableStateOf(initialLetter?.jabatanPejabat ?: "Keuchik Gampong Lon Baroh")
    }

    var showResidentPicker by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun applyResident(r: PendudukEntity) {
        selectedResidentId = r.id
        namaPemohon = r.namaLengkap
        nikPemohon = r.nik
        noKkPemohon = r.noKk
        ttlPemohon = "${r.tempatLahir}, ${DemographicsCalculator.formatReadableDate(r.tanggalLahir)}"
        jkPemohon = if (r.jenisKelamin.equals("Lk", ignoreCase = true)) "Laki-laki" else "Perempuan"
        agamaPemohon = r.agama.ifBlank { "ISLAM" }
        pekerjaanPemohon = r.pekerjaan
        alamatPemohon = r.alamat.ifBlank { "Gampong Lon Baroh" }
        dusunPemohon = r.dusun.ifBlank { "LON BAROH" }
    }

    fun buildLetterOrNull(): SuratEntity? {
        if (namaPemohon.isBlank() || nikPemohon.isBlank()) {
            formError = "Pilih warga pemohon atau isi nama dan NIK pemohon terlebih dahulu."
            return null
        }
        if (nomorSurat.isBlank()) {
            formError = "Nomor surat tidak boleh kosong."
            return null
        }
        if (keperluan.isBlank()) {
            formError = "Keperluan surat wajib diisi."
            return null
        }
        formError = null
        val now = System.currentTimeMillis()
        val resolvedPendudukId = selectedResidentId.trim().ifBlank {
            "manual_${nikPemohon.filter { it.isLetterOrDigit() }.ifBlank { "warga" }}"
        }.take(128)
        return SuratEntity(
            id = initialLetter?.id ?: "",
            userId = userId,
            nomorSurat = nomorSurat,
            jenisSurat = jenisSurat,
            pendudukId = resolvedPendudukId,
            namaPemohon = namaPemohon,
            nikPemohon = nikPemohon,
            noKkPemohon = noKkPemohon,
            tempatTanggalLahir = ttlPemohon,
            jenisKelamin = jkPemohon,
            agama = agamaPemohon,
            pekerjaan = pekerjaanPemohon,
            alamatPemohon = alamatPemohon,
            dusunPemohon = dusunPemohon,
            keperluan = keperluan,
            keteranganTambahan = keteranganTambahan,
            namaPejabat = namaPejabat,
            jabatanPejabat = jabatanPejabat,
            tanggalSurat = tanggalSurat,
            createdAtMillis = initialLetter?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
    }

    BackHandler { onDismiss() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (isNew) "Buat Surat Pengantar" else "Ubah Surat Pengantar",
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                }
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val entity = buildLetterOrNull() ?: return@OutlinedButton
                                    onSaveLetter(entity, isNew) { onDismiss() }
                                },
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("surat_save_archive_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = "Simpan Arsip", modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    val entity = buildLetterOrNull() ?: return@OutlinedButton
                                    onSaveLetter(entity, isNew) { saved ->
                                        SuratPrintHelper.shareLetterPdf(context, saved)
                                        onDismiss()
                                    }
                                },
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("surat_share_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(18.dp))
                            }
                            PopArtActionButton(
                                onClick = {
                                    val entity = buildLetterOrNull() ?: return@PopArtActionButton
                                    onSaveLetter(entity, isNew) { saved ->
                                        SuratPrintHelper.printLetterPdf(context, saved)
                                        onDismiss()
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shadowOffset = 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("surat_save_print_button")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simpan & Cetak PDF")
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (formError != null) {
                    PopArtCardBox(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        shadowOffset = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formError ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Resident Picker Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("1. Data Pemohon (Otomatis dari BIP)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (namaPemohon.isNotBlank()) "$namaPemohon ($nikPemohon)" else "Belum dipilih",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { showResidentPicker = true },
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("surat_pick_resident_button")
                            ) {
                                Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pilih Warga")
                            }
                        }

                        OutlinedTextField(
                            value = namaPemohon,
                            onValueChange = { namaPemohon = it },
                            label = { Text("Nama Pemohon*") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nikPemohon,
                                onValueChange = { nikPemohon = it },
                                label = { Text("NIK*") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = noKkPemohon,
                                onValueChange = { noKkPemohon = it },
                                label = { Text("No. KK") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = ttlPemohon,
                            onValueChange = { ttlPemohon = it },
                            label = { Text("Tempat / Tanggal Lahir") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pekerjaanPemohon,
                                onValueChange = { pekerjaanPemohon = it },
                                label = { Text("Pekerjaan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dusunPemohon,
                                onValueChange = { dusunPemohon = it },
                                label = { Text("Dusun") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Letter Preset & Fields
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
                        Text("2. Jenis & Keperluan Surat", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            letterPresets.forEach { preset ->
                                FilterChip(
                                    selected = jenisSurat == preset.title,
                                    onClick = {
                                        jenisSurat = preset.title
                                        keperluan = preset.defaultPurpose
                                        keteranganTambahan = preset.defaultNote
                                    },
                                    label = { Text(preset.title) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nomorSurat,
                                onValueChange = { nomorSurat = it },
                                label = { Text("Nomor Surat*") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tanggalSurat,
                                onValueChange = { tanggalSurat = it },
                                label = { Text("Tanggal Surat") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = keperluan,
                            onValueChange = { keperluan = it },
                            label = { Text("Keperluan*") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("surat_keperluan_input")
                        )

                        OutlinedTextField(
                            value = keteranganTambahan,
                            onValueChange = { keteranganTambahan = it },
                            label = { Text("Keterangan Tambahan") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = namaPejabat,
                                onValueChange = { namaPejabat = it },
                                label = { Text("Pejabat Penandatangan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = jabatanPejabat,
                                onValueChange = { jabatanPejabat = it },
                                label = { Text("Jabatan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Live Official Kop Surat Preview Card
                PopArtSectionHeader(
                    title = "3. Pratinjau Surat Resmi (Siap Cetak A4)",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFEFA)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surat_live_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_aceh_besar),
                                contentDescription = "Logo Kabupaten Aceh Besar",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 44.dp, height = 54.dp)
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "PEMERINTAH KABUPATEN ACEH BESAR",
                                    fontFamily = LoraSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF111815),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "KECAMATAN LEMBAH SEULAWAH",
                                    fontFamily = LoraSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF111815),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "GAMPONG LON BAROH",
                                    fontFamily = LoraSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color(0xFF0B503B),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Jln. Banda Aceh - Medan Km. 53, Lembah Seulawah 23952",
                                    fontFamily = LoraSerifFamily,
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF4F5E58),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        HorizontalDivider(thickness = 2.dp, color = Color(0xFF111815))
                        HorizontalDivider(thickness = 0.7.dp, color = Color(0xFF111815))

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = jenisSurat.uppercase(),
                            fontFamily = LoraSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textDecoration = TextDecoration.Underline,
                            color = Color(0xFF111815),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Nomor : $nomorSurat",
                            fontFamily = LoraSerifFamily,
                            fontSize = 11.sp,
                            color = Color(0xFF111815),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Keuchik Gampong Lon Baroh Kecamatan Lembah Seulawah Kabupaten Aceh Besar menerangkan bahwa:",
                            fontFamily = LoraSerifFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = Color(0xFF111815)
                        )

                        PreviewRow("Nama", namaPemohon)
                        PreviewRow("NIK", nikPemohon)
                        PreviewRow("No. KK", noKkPemohon.ifBlank { "-" })
                        PreviewRow("TTL", ttlPemohon)
                        PreviewRow("Jenis Kelamin", jkPemohon)
                        PreviewRow("Pekerjaan", pekerjaanPemohon)
                        PreviewRow("Dusun", dusunPemohon)

                        Text(
                            text = "Keperluan: \"$keperluan\"",
                            fontFamily = LoraSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = Color(0xFF111815)
                        )

                        if (keteranganTambahan.isNotBlank()) {
                            Text(
                                text = keteranganTambahan,
                                fontFamily = LoraSerifFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFF333D39)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = "Lon Baroh, $tanggalSurat",
                                fontFamily = LoraSerifFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF111815)
                            )
                            Text(
                                text = jabatanPejabat,
                                fontFamily = LoraSerifFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF111815)
                            )
                            Spacer(modifier = Modifier.height(28.dp))
                            Text(
                                text = namaPejabat,
                                fontFamily = LoraSerifFamily,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                fontSize = 11.sp,
                                color = Color(0xFF111815)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showResidentPicker) {
        ResidentPickerDialog(
            residents = residents,
            onDismiss = { showResidentPicker = false },
            onSelect = { chosen ->
                applyResident(chosen)
                showResidentPicker = false
            }
        )
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontFamily = LoraSerifFamily,
            fontSize = 11.sp,
            color = Color(0xFF4F5E58),
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = ":",
            fontFamily = LoraSerifFamily,
            fontSize = 11.sp,
            color = Color(0xFF111815)
        )
        Text(
            text = value,
            fontFamily = LoraSerifFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = Color(0xFF111815),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ResidentPickerDialog(
    residents: List<PendudukEntity>,
    onDismiss: () -> Unit,
    onSelect: (PendudukEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(residents, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) residents.take(60)
        else residents.filter {
            it.namaLengkap.lowercase().contains(q) ||
                it.nik.lowercase().contains(q) ||
                it.noKk.lowercase().contains(q) ||
                it.dusun.lowercase().contains(q)
        }.take(60)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PopArtCardBox(
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.background,
            shadowOffset = 5.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(540.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pilih Warga Pemohon", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama, NIK, atau dusun...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("picker_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { resident ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(resident) }
                                .testTag("picker_item_${resident.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = resident.namaLengkap,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "NIK ${resident.nik} • Dusun ${resident.dusun} • ${resident.pekerjaan}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

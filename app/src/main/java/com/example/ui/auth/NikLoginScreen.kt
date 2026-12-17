package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.PopArtIconFrame
import com.example.ui.components.PopArtStickerBadge
import com.example.ui.components.popHalftoneDots
import com.example.ui.viewmodel.NikFormUiState

@Composable
fun NikLoginScreen(
    googleEmail: String,
    googleName: String,
    formState: NikFormUiState,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmitNik: (String) -> Unit,
    onSubmitCitizenRegistration: (nama: String, nik: String, noKta: String) -> Unit,
    onBackToNikEntry: () -> Unit,
    onClearError: () -> Unit,
    onSwitchGoogleAccount: () -> Unit
) {
    var nikInput by rememberSaveable { mutableStateOf("") }
    var regNama by rememberSaveable { mutableStateOf(googleName) }
    var regNik by rememberSaveable { mutableStateOf("") }
    var regKta by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(formState) {
        if (formState is NikFormUiState.CitizenRegistration) {
            regNik = formState.prefilledNik
            if (formState.prefilledNama.isNotBlank()) {
                regNama = formState.prefilledNama
            } else if (regNama.isBlank() && googleName.isNotBlank()) {
                regNama = googleName
            }
            regKta = formState.prefilledKta
        }
    }

    if (formState is NikFormUiState.CitizenRegistration) {
        BackHandler {
            onBackToNikEntry()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .popHalftoneDots(
                dotColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                dotRadius = 2.dp,
                spacing = 14.dp,
                cornerFadeOnly = true
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PopArtIconFrame(
                    size = 76.dp,
                    containerColor = if (formState is NikFormUiState.CitizenRegistration) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    shape = CircleShape,
                    shadowOffset = 5.dp
                ) {
                    Icon(
                        imageVector = if (formState is NikFormUiState.CitizenRegistration) {
                            Icons.Rounded.HowToReg
                        } else {
                            Icons.Rounded.Badge
                        },
                        contentDescription = "Verifikasi Identitas NIK",
                        tint = if (formState is NikFormUiState.CitizenRegistration) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondary
                        },
                        modifier = Modifier.size(36.dp)
                    )
                }

                PopArtStickerBadge(
                    text = if (formState is NikFormUiState.CitizenRegistration) {
                        if (regKta.trim().length >= 3) "REGISTRASI KEAMANAN" else "REGISTRASI MASYARAKAT"
                    } else {
                        "VERIFIKASI NIK PORTAL DESA"
                    },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    rotationDeg = -1.5f
                )

                Text(
                    text = if (formState is NikFormUiState.CitizenRegistration) {
                        "Daftar Akun Warga / Keamanan"
                    } else {
                        "Masuk Sesuai Peran Anda"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (formState is NikFormUiState.CitizenRegistration) {
                        "Lengkapi Nama Lengkap & NIK. Isi Nomor KTA jika login sebagai Keamanan, atau kosongkan untuk login sebagai Masyarakat."
                    } else {
                        "Masukkan 16 digit NIK Anda. Pengelola/Perangkat terdaftar masuk ke Portal Pemerintahan; warga umum (Masyarakat) atau Keamanan (KTA opsional) masuk sesuai profilnya."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Connected Google Account Strip
                PopArtCardBox(
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surface,
                    shadowOffset = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Akun Google Terhubung",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = googleEmail.ifBlank { googleName.ifBlank { "Akun Terautentikasi" } },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onSwitchGoogleAccount,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("switch_google_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ganti Akun")
                        }
                    }
                }

                // Error Banner
                if (!errorMessage.isNullOrBlank()) {
                    PopArtCardBox(
                        shape = MaterialTheme.shapes.medium,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        shadowOffset = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                when (formState) {
                    NikFormUiState.NikEntry -> {
                        PopArtCardBox(
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.surface,
                            shadowOffset = 5.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                OutlinedTextField(
                                    value = nikInput,
                                    onValueChange = { raw ->
                                        onClearError()
                                        nikInput = raw.filter { it.isDigit() }.take(16)
                                    },
                                    label = { Text("Nomor Induk Kependudukan (NIK)") },
                                    placeholder = { Text("16 digit angka NIK") },
                                    supportingText = {
                                        Text("${nikInput.length}/16 digit • Khusus angka tanpa spasi")
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Badge, contentDescription = null)
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (!isBusy && nikInput.length == 16) {
                                                onSubmitNik(nikInput)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nik_login_input")
                                )

                                PopArtActionButton(
                                    onClick = { onSubmitNik(nikInput) },
                                    enabled = !isBusy && nikInput.length == 16,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shadowOffset = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nik_login_submit_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.5.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Memverifikasi NIK...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Verifikasi NIK & Masuk",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }

                        // Access Rules Info Card
                        PopArtCardBox(
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            shadowOffset = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Pembagian Akses Portal",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "• Portal Perangkat Desa (Data Warga, Surat, Statistik): hanya untuk NIK yang telah didaftarkan Admin/Pengelola (Kades, Sekdes, Kaur, Kasi, Kadus, Ketua Pemuda, Babinsa, Bhabinkamtibmas).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "• Portal Masyarakat / Keamanan: NIK yang tidak terdaftar sebagai perangkat cukup mengisi Nama & NIK. Jika Nomor KTA diisi, login sebagai Keamanan; jika dikosongkan, login sebagai Masyarakat biasa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Penetapan perangkat desa dikelola langsung oleh Admin Desa.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    is NikFormUiState.CitizenRegistration -> {
                        PopArtCardBox(
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.surface,
                            shadowOffset = 5.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = regNama,
                                    onValueChange = {
                                        onClearError()
                                        regNama = it
                                    },
                                    label = { Text("Nama Lengkap Sesuai KTP") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Person, contentDescription = null)
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("citizen_nama_input")
                                )

                                OutlinedTextField(
                                    value = regNik,
                                    onValueChange = { raw ->
                                        onClearError()
                                        regNik = raw.filter { it.isDigit() }.take(16)
                                    },
                                    label = { Text("NIK (16 Digit)") },
                                    supportingText = { Text("${regNik.length}/16 digit") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Badge, contentDescription = null)
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("citizen_nik_input")
                                )

                                val trimmedKta = regKta.trim()
                                val isKeamananLogin = trimmedKta.length >= 3
                                val isInvalidShortKta = trimmedKta.isNotEmpty() && trimmedKta.length < 3

                                OutlinedTextField(
                                    value = regKta,
                                    onValueChange = {
                                        onClearError()
                                        regKta = it.take(40)
                                    },
                                    label = { Text("Nomor KTA (Opsional — Khusus Keamanan)") },
                                    placeholder = { Text("Kosongkan jika bukan petugas Keamanan") },
                                    supportingText = {
                                        Text(
                                            when {
                                                isInvalidShortKta ->
                                                    "Minimal 3 karakter untuk login Keamanan, atau kosongkan untuk login Masyarakat."
                                                isKeamananLogin ->
                                                    "Terisi: akun akan masuk dengan peran KEAMANAN."
                                                else ->
                                                    "Opsional: kosongkan untuk login sebagai Masyarakat biasa."
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("citizen_kta_input")
                                )

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isKeamananLogin) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when {
                                            isInvalidShortKta ->
                                                "Lengkapi No. KTA minimal 3 karakter untuk Keamanan, atau hapus seluruhnya untuk login sebagai Masyarakat."
                                            isKeamananLogin ->
                                                "Mode Login Otomatis: KEAMANAN (memiliki No. KTA & akses pantau laporan Kamtibmas)."
                                            else ->
                                                "Mode Login Otomatis: MASYARAKAT (warga umum — tanpa No. KTA)."
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isKeamananLogin) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                PopArtActionButton(
                                    onClick = {
                                        onSubmitCitizenRegistration(regNama, regNik, regKta)
                                    },
                                    enabled = !isBusy &&
                                        regNama.trim().length >= 2 &&
                                        regNik.length == 16 &&
                                        !isInvalidShortKta,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shadowOffset = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("citizen_register_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.5.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Menyimpan & Masuk...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.HowToReg,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isKeamananLogin) {
                                                "Daftar & Masuk sebagai Keamanan"
                                            } else {
                                                "Daftar & Masuk sebagai Masyarakat"
                                            },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onBackToNikEntry,
                                    enabled = !isBusy,
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kembali & Ganti NIK")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

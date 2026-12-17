package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.local.PendudukEntity
import com.example.data.local.SeedDataLoader
import com.example.data.local.SuratEntity
import com.example.data.remote.CitizenLetterRequestModel
import com.example.data.remote.LetterRequestStatus
import com.example.data.remote.PortalRole
import com.example.data.repository.LonBarohRepository
import com.example.data.repository.PortalRepository
import com.example.data.repository.PortalSessionState
import com.example.network.NetworkMonitor
import com.example.print.SuratPrintHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.NikLoginScreen
import com.example.ui.auth.performSignOut
import com.example.ui.components.PopArtActionButton
import com.example.ui.components.PopArtCardBox
import com.example.ui.components.popHalftoneDots
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.KeamananKamtibmasTab
import com.example.ui.screens.LayananDesaScreen
import com.example.ui.screens.MasyarakatAjukanSuratTab
import com.example.ui.screens.MasyarakatInfoAgendaTab
import com.example.ui.screens.MasyarakatLaporDesaTab
import com.example.ui.screens.ResidentDetailBottomSheet
import com.example.ui.screens.ResidentFormDialog
import com.example.ui.screens.StatistikScreen
import com.example.ui.screens.SuratBuilderSheet
import com.example.ui.screens.SuratScreen
import com.example.ui.screens.WargaScreen
import com.example.ui.theme.LonBarohTheme
import com.example.ui.viewmodel.LonBarohViewModel
import com.example.ui.viewmodel.PortalSessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class OfficialTab(
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
) {
    BERANDA(R.string.nav_beranda, Icons.Rounded.Home, "nav_beranda"),
    WARGA(R.string.nav_warga, Icons.Rounded.Groups, "nav_warga"),
    SURAT(R.string.nav_surat, Icons.Rounded.Description, "nav_surat"),
    STATISTIK(R.string.nav_statistik, Icons.Rounded.BarChart, "nav_statistik"),
    LAYANAN(R.string.nav_layanan, Icons.Rounded.SupportAgent, "nav_layanan")
}

private enum class CitizenTab(
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
) {
    INFO(R.string.nav_info_desa, Icons.Rounded.Campaign, "nav_citizen_info"),
    KEAMANAN(R.string.nav_kamtibmas, Icons.Rounded.Security, "nav_citizen_keamanan"),
    AJUKAN_SURAT(R.string.nav_ajukan_surat, Icons.Rounded.MailOutline, "nav_citizen_surat"),
    LAPOR(R.string.nav_lapor_desa, Icons.Rounded.ReportProblem, "nav_citizen_lapor")
}

private data class LetterBuilderPayload(
    val resident: PendudukEntity? = null,
    val existingLetter: SuratEntity? = null,
    val fromCitizenRequest: CitizenLetterRequestModel? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LonBarohTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(onAuthSuccess = {
            currentUser = Firebase.auth.currentUser
        })
    } else {
        key(signedInUser.uid) {
            AuthenticatedPortalRouter(
                uid = signedInUser.uid,
                displayName = signedInUser.displayName ?: "",
                email = signedInUser.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedPortalRouter(
    uid: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val portalViewModel: PortalSessionViewModel = viewModel(
        key = "portal_$uid",
        factory = viewModelFactory {
            initializer {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val portalRepo = PortalRepository(db = firestore)
                PortalSessionViewModel(portalRepository = portalRepo, uid = uid)
            }
        }
    )

    val sessionState by portalViewModel.sessionState.collectAsStateWithLifecycle()
    val nikFormState by portalViewModel.nikFormState.collectAsStateWithLifecycle()
    val isAuthBusy by portalViewModel.isAuthBusy.collectAsStateWithLifecycle()
    val authError by portalViewModel.authError.collectAsStateWithLifecycle()

    val onGoogleSignOut: () -> Unit = {
        performSignOut(credentialManager, scope)
    }

    when (val session = sessionState) {
        PortalSessionState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .popHalftoneDots(
                        dotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f),
                        dotRadius = 1.6.dp,
                        spacing = 14.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                PopArtCardBox(
                    shape = MaterialTheme.shapes.large,
                    containerColor = MaterialTheme.colorScheme.surface,
                    shadowOffset = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Memeriksa akses portal desa...",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        PortalSessionState.NeedsNikLogin -> {
            NikLoginScreen(
                googleEmail = email,
                googleName = displayName,
                formState = nikFormState,
                isBusy = isAuthBusy,
                errorMessage = authError,
                onSubmitNik = portalViewModel::submitNikLogin,
                onSubmitCitizenRegistration = portalViewModel::submitCitizenRegistration,
                onBackToNikEntry = portalViewModel::backToNikEntry,
                onClearError = portalViewModel::clearAuthError,
                onSwitchGoogleAccount = onGoogleSignOut
            )
        }

        is PortalSessionState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                PopArtCardBox(
                    shape = MaterialTheme.shapes.large,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    shadowOffset = 5.dp,
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Gagal Memuat Sesi Portal",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = session.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        PopArtActionButton(
                            onClick = portalViewModel::switchNikAccount,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Masuk Ulang dengan NIK")
                        }
                        OutlinedButton(
                            onClick = onGoogleSignOut,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Ganti Akun Google")
                        }
                    }
                }
            }
        }

        is PortalSessionState.Active -> {
            if (session.role == PortalRole.MASYARAKAT || session.role == PortalRole.KEAMANAN) {
                // Strictly isolated Citizen / Keamanan Portal: NEVER instantiates LonBarohViewModel or loads population data
                MasyarakatShell(
                    session = session,
                    portalViewModel = portalViewModel,
                    googleEmail = email,
                    onSignOut = onGoogleSignOut
                )
            } else {
                // Official / Admin Portal: full access to Population Registry, Letters, Statistics, and Layanan
                PerangkatDesaShell(
                    session = session,
                    portalViewModel = portalViewModel,
                    displayName = displayName,
                    email = email,
                    onSignOut = onGoogleSignOut
                )
            }
        }
    }
}

@Composable
private fun MasyarakatShell(
    session: PortalSessionState.Active,
    portalViewModel: PortalSessionViewModel,
    googleEmail: String,
    onSignOut: () -> Unit
) {
    val citizenData by portalViewModel.citizenData.collectAsStateWithLifecycle()
    val feedback by portalViewModel.portalFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val availableTabs = remember(session.role) {
        if (session.role.isKeamanan) {
            CitizenTab.entries
        } else {
            CitizenTab.entries.filter { it != CitizenTab.KEAMANAN }
        }
    }
    var activeTab by remember { mutableStateOf(CitizenTab.INFO) }

    LaunchedEffect(availableTabs) {
        if (activeTab !in availableTabs) {
            activeTab = CitizenTab.INFO
        }
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            portalViewModel.clearPortalFeedback()
        }
    }

    if (activeTab != CitizenTab.INFO) {
        BackHandler {
            activeTab = CitizenTab.INFO
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    availableTabs.forEach { tab ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
                VerticalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 2.dp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                availableTabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = activeTab == tab,
                                        onClick = { activeTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .popHalftoneDots(
                            dotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.045f),
                            dotRadius = 1.6.dp,
                            spacing = 14.dp
                        )
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)

                    when (activeTab) {
                        CitizenTab.INFO -> MasyarakatInfoAgendaTab(
                            session = session,
                            googleEmail = googleEmail,
                            citizenData = citizenData,
                            onSwitchNik = portalViewModel::switchNikAccount,
                            onSignOut = onSignOut,
                            modifier = contentModifier,
                            onEditProfile = { portalViewModel.openEditCitizenProfile(session) }
                        )

                        CitizenTab.KEAMANAN -> KeamananKamtibmasTab(
                            session = session,
                            googleEmail = googleEmail,
                            citizenData = citizenData,
                            onUpdateReportStatus = { repId, status, tanggapan, onDone ->
                                portalViewModel.updateCitizenReportStatus(
                                    reportId = repId,
                                    status = status,
                                    tanggapan = tanggapan,
                                    handledByName = session.namaLengkap,
                                    onSuccess = onDone
                                )
                            },
                            onSwitchNik = portalViewModel::switchNikAccount,
                            onSignOut = onSignOut,
                            modifier = contentModifier,
                            onEditProfile = { portalViewModel.openEditCitizenProfile(session) }
                        )

                        CitizenTab.AJUKAN_SURAT -> MasyarakatAjukanSuratTab(
                            session = session,
                            googleEmail = googleEmail,
                            citizenData = citizenData,
                            onSubmitLetterRequest = { jenis, keperluan, catatan, onSuccess ->
                                portalViewModel.submitLetterRequest(
                                    session = session,
                                    jenisSurat = jenis,
                                    keperluan = keperluan,
                                    catatanPemohon = catatan,
                                    onSuccess = onSuccess
                                )
                            },
                            onDeleteLetterRequest = portalViewModel::deleteLetterRequest,
                            onSwitchNik = portalViewModel::switchNikAccount,
                            onSignOut = onSignOut,
                            modifier = contentModifier,
                            onEditProfile = { portalViewModel.openEditCitizenProfile(session) }
                        )

                        CitizenTab.LAPOR -> MasyarakatLaporDesaTab(
                            session = session,
                            googleEmail = googleEmail,
                            citizenData = citizenData,
                            onSubmitReport = { kat, judul, lokasi, isi, onSuccess ->
                                portalViewModel.submitCitizenReport(
                                    session = session,
                                    kategori = kat,
                                    judul = judul,
                                    lokasi = lokasi,
                                    isiLaporan = isi,
                                    onSuccess = onSuccess
                                )
                            },
                            onDeleteReport = portalViewModel::deleteCitizenReport,
                            onSwitchNik = portalViewModel::switchNikAccount,
                            onSignOut = onSignOut,
                            modifier = contentModifier,
                            onEditProfile = { portalViewModel.openEditCitizenProfile(session) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerangkatDesaShell(
    session: PortalSessionState.Active,
    portalViewModel: PortalSessionViewModel,
    displayName: String,
    email: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val networkMonitor = remember(appContext) { NetworkMonitor(appContext) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }

    val viewModel: LonBarohViewModel = viewModel(
        key = "official_${session.uid}_${session.nik}",
        factory = viewModelFactory {
            initializer {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val localDb = AppDatabase.getInstance(appContext)
                val seedLoader = SeedDataLoader(appContext)
                val repo = LonBarohRepository(
                    db = firestore,
                    pendudukDao = localDb.pendudukDao(),
                    suratDao = localDb.suratDao(),
                    syncMetaDao = localDb.syncMetaDao(),
                    deletedSyncDao = localDb.deletedSyncDao(),
                    seedDataLoader = seedLoader,
                    networkMonitor = networkMonitor
                )
                LonBarohViewModel(repository = repo, currentUserId = session.uid)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val layanan by portalViewModel.officialLayanan.collectAsStateWithLifecycle()
    val portalFeedback by portalViewModel.portalFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(OfficialTab.BERANDA) }
    var detailResidentId by remember { mutableStateOf<String?>(null) }
    var showAddResidentDialog by remember { mutableStateOf(false) }
    var editingResident by remember { mutableStateOf<PendudukEntity?>(null) }
    var letterBuilderPayload by remember { mutableStateOf<LetterBuilderPayload?>(null) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(portalFeedback) {
        val msg = portalFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            portalViewModel.clearPortalFeedback()
        }
    }

    if (activeTab != OfficialTab.BERANDA &&
        detailResidentId == null &&
        !showAddResidentDialog &&
        editingResident == null &&
        letterBuilderPayload == null
    ) {
        BackHandler {
            activeTab = OfficialTab.BERANDA
        }
    }

    val selectedResident = remember(detailResidentId, uiState.residents) {
        detailResidentId?.let { targetId -> uiState.residents.firstOrNull { it.id == targetId } }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    OfficialTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
                VerticalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 2.dp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                OfficialTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = activeTab == tab,
                                        onClick = { activeTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (activeTab) {
                        OfficialTab.WARGA -> PopArtFab(
                            onClick = { showAddResidentDialog = true },
                            icon = Icons.Rounded.PersonAdd,
                            contentDescription = "Tambah Warga",
                            testTag = "fab_add_warga"
                        )

                        OfficialTab.SURAT -> PopArtFab(
                            onClick = { letterBuilderPayload = LetterBuilderPayload() },
                            icon = Icons.Rounded.Add,
                            contentDescription = "Buat Surat Baru",
                            testTag = "fab_add_surat"
                        )

                        else -> Unit
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .popHalftoneDots(
                            dotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.045f),
                            dotRadius = 1.6.dp,
                            spacing = 14.dp
                        )
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                    when (activeTab) {
                        OfficialTab.BERANDA -> BerandaScreen(
                            uiState = uiState,
                            session = session,
                            userDisplayName = displayName,
                            userEmail = email,
                            pendingRequestsCount = layanan.pendingRequestCount,
                            openReportsCount = layanan.openReportCount,
                            onNavigateToWarga = { activeTab = OfficialTab.WARGA },
                            onNavigateToSurat = { activeTab = OfficialTab.SURAT },
                            onNavigateToStatistik = { activeTab = OfficialTab.STATISTIK },
                            onNavigateToLayanan = { activeTab = OfficialTab.LAYANAN },
                            onOpenAddWarga = {
                                activeTab = OfficialTab.WARGA
                                showAddResidentDialog = true
                            },
                            onOpenNewLetter = {
                                letterBuilderPayload = LetterBuilderPayload()
                            },
                            onPrintLetter = { letter ->
                                SuratPrintHelper.printLetterPdf(context, letter)
                            },
                            onSyncNow = { viewModel.syncNow() },
                            onResetToPdf = { viewModel.resetToInitialPdfData() },
                            onSwitchNik = portalViewModel::switchNikAccount,
                            onSignOut = onSignOut,
                            modifier = contentModifier
                        )

                        OfficialTab.WARGA -> WargaScreen(
                            uiState = uiState,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setFilter,
                            onGroupByKkChange = viewModel::setGroupByKk,
                            onResidentClick = { resident -> detailResidentId = resident.id },
                            modifier = contentModifier
                        )

                        OfficialTab.SURAT -> SuratScreen(
                            uiState = uiState,
                            onCreateNewLetter = { letterBuilderPayload = LetterBuilderPayload() },
                            onEditLetter = { letter ->
                                letterBuilderPayload = LetterBuilderPayload(existingLetter = letter)
                            },
                            onDeleteLetter = viewModel::deleteLetter,
                            onShareError = viewModel::showFeedback,
                            modifier = contentModifier
                        )

                        OfficialTab.STATISTIK -> StatistikScreen(
                            uiState = uiState,
                            onResetToPdf = { viewModel.resetToInitialPdfData() },
                            modifier = contentModifier
                        )

                        OfficialTab.LAYANAN -> LayananDesaScreen(
                            session = session,
                            layanan = layanan,
                            residents = uiState.residents,
                            onSaveAnnouncement = { id, judul, kat, isi, tgl, lok, penting, onDone ->
                                portalViewModel.saveAnnouncement(
                                    existingId = id,
                                    judul = judul,
                                    kategori = kat,
                                    isi = isi,
                                    tanggalKegiatan = tgl,
                                    lokasi = lok,
                                    penting = penting,
                                    authorName = session.namaLengkap,
                                    authorJabatan = session.jabatan,
                                    onSuccess = onDone
                                )
                            },
                            onDeleteAnnouncement = portalViewModel::deleteAnnouncement,
                            onUpdateLetterRequest = { reqId, status, nomor, tanggapan, onDone ->
                                portalViewModel.updateLetterRequestStatus(
                                    requestId = reqId,
                                    status = status,
                                    nomorSuratTerbit = nomor,
                                    tanggapan = tanggapan,
                                    handledByName = session.namaLengkap,
                                    onSuccess = onDone
                                )
                            },
                            onProcessLetterRequestToPdf = { req ->
                                val matchedResident = uiState.residents.firstOrNull {
                                    it.nik == req.applicantNik
                                }
                                letterBuilderPayload = LetterBuilderPayload(
                                    resident = matchedResident,
                                    fromCitizenRequest = req
                                )
                            },
                            onUpdateCitizenReport = { repId, status, tanggapan, onDone ->
                                portalViewModel.updateCitizenReportStatus(
                                    reportId = repId,
                                    status = status,
                                    tanggapan = tanggapan,
                                    handledByName = session.namaLengkap,
                                    onSuccess = onDone
                                )
                            },
                            onSaveOfficial = portalViewModel::saveOfficial,
                            onToggleOfficialActive = portalViewModel::toggleOfficialActive,
                            onResetOfficialBinding = portalViewModel::resetOfficialBinding,
                            onDeleteOfficial = portalViewModel::deleteOfficial,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (selectedResident != null) {
        val familyMembers = remember(selectedResident, uiState.residents) {
            uiState.residents.filter { it.noKk == selectedResident.noKk }
        }
        ResidentDetailBottomSheet(
            resident = selectedResident,
            familyMembers = familyMembers,
            onDismiss = { detailResidentId = null },
            onEdit = { target ->
                detailResidentId = null
                editingResident = target
            },
            onDelete = { target ->
                detailResidentId = null
                viewModel.deleteResident(target)
            },
            onCreateLetter = { target ->
                detailResidentId = null
                letterBuilderPayload = LetterBuilderPayload(resident = target)
            },
            onSelectFamilyMember = { member ->
                detailResidentId = member.id
            }
        )
    }

    if (showAddResidentDialog || editingResident != null) {
        ResidentFormDialog(
            initialResident = editingResident,
            userId = session.uid,
            onDismiss = {
                showAddResidentDialog = false
                editingResident = null
            },
            onSave = { entity, isNew ->
                viewModel.saveResident(entity, isNew) { success ->
                    if (success) {
                        showAddResidentDialog = false
                        editingResident = null
                    }
                }
            }
        )
    }

    letterBuilderPayload?.let { payload ->
        val req = payload.fromCitizenRequest
        SuratBuilderSheet(
            userId = session.uid,
            residents = uiState.residents,
            initialResident = payload.resident,
            initialLetter = payload.existingLetter,
            defaultNomorSurat = viewModel.generateNextLetterNumber(),
            defaultKeuchikName = viewModel.buildDefaultKeuchikName(),
            onDismiss = { letterBuilderPayload = null },
            onSaveLetter = { entity, isNew, onSaved ->
                viewModel.saveLetter(entity, isNew) { savedLetter ->
                    if (req != null) {
                        portalViewModel.updateLetterRequestStatus(
                            requestId = req.id,
                            status = LetterRequestStatus.SELESAI,
                            nomorSuratTerbit = savedLetter.nomorSurat,
                            tanggapan = "Surat selesai diterbitkan dengan nomor ${savedLetter.nomorSurat}.",
                            handledByName = session.namaLengkap
                        )
                    }
                    onSaved(savedLetter)
                }
            },
            initialJenisSurat = req?.jenisSurat,
            initialKeperluan = req?.keperluan,
            initialFallbackNama = req?.applicantNama,
            initialFallbackNik = req?.applicantNik
        )
    }
}

@Composable
private fun PopArtFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    testTag: String
) {
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .offset(x = 4.dp, y = 4.dp)
                .background(MaterialTheme.colorScheme.outline, shape)
        )
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .size(56.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.security.BiometricHelper
import com.example.ui.BmsScreen
import com.example.ui.LockState
import com.example.ui.PremamViewModel
import com.example.ui.UpdateUiState
import com.example.ui.components.PremamSidebarContent
import com.example.ui.screens.*
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnTealContainer
import com.example.ui.theme.PremamTheme
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealContainer
import com.example.update.UpdateInfo
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PremamViewModel = viewModel()
            val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
            val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
            val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
            val lockState by viewModel.lockState.collectAsStateWithLifecycle()
            val pinError by viewModel.pinError.collectAsStateWithLifecycle()
            val lockoutSeconds by viewModel.lockoutSeconds.collectAsStateWithLifecycle()
            val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
            val inactivityTimeoutSeconds by viewModel.inactivityTimeoutSeconds.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.checkInactivityNow()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            PremamTheme(darkTheme = snapshot.settings.darkMode) {
                if (!isLoaded) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = TealAccent)
                    }
                } else {
                    val biometricReady = remember { BiometricHelper.isBiometricAvailable(this@MainActivity) }
                    when (lockState) {
                        LockState.SETUP_PIN -> {
                            SetupPinScreen(
                                companyName = snapshot.settings.companyName,
                                pinError = pinError,
                                onSetupPin = viewModel::setupPin
                            )
                        }
                        LockState.LOCKED -> {
                            PinUnlockScreen(
                                companyName = snapshot.settings.companyName,
                                pinError = pinError,
                                lockoutSeconds = lockoutSeconds,
                                biometricAvailable = biometricReady,
                                biometricEnabled = biometricEnabled,
                                onSubmitPin = viewModel::unlockWithPin,
                                onRequestBiometric = {
                                    BiometricHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = { viewModel.unlockWithBiometricSuccess() },
                                        onError = { msg -> viewModel.postStatusMessage(msg) }
                                    )
                                }
                            )
                        }
                        LockState.UNLOCKED -> {
                            PremamRootApp(
                                snapshot = snapshot,
                                currentScreen = currentScreen,
                                statusMessage = statusMessage,
                                biometricEnabled = biometricEnabled,
                                inactivityTimeoutSeconds = inactivityTimeoutSeconds,
                                updateState = updateState,
                                onClearStatus = viewModel::clearStatusMessage,
                                onNavigate = viewModel::navigateTo,
                                onUserActivity = viewModel::recordUserInteraction,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremamRootApp(
    snapshot: com.example.data.AppDatabaseSnapshot,
    currentScreen: BmsScreen,
    statusMessage: String?,
    biometricEnabled: Boolean,
    inactivityTimeoutSeconds: Int,
    updateState: UpdateUiState,
    onClearStatus: () -> Unit,
    onNavigate: (BmsScreen) -> Unit,
    onUserActivity: () -> Unit,
    viewModel: PremamViewModel
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var reviewingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(snapshot.settings.autoCheckUpdates, snapshot.settings.githubRepo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            snapshot.settings.autoCheckUpdates &&
            snapshot.settings.githubRepo.isNotBlank()
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatus()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        onUserActivity()
                    }
                }
            }
    ) {
        val isWide = maxWidth >= 840.dp

        BackHandler(enabled = drawerState.isOpen || currentScreen != BmsScreen.DASHBOARD) {
            onUserActivity()
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else {
                onNavigate(BmsScreen.DASHBOARD)
            }
        }

        val screenBody: @Composable (PaddingValues) -> Unit = { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentScreen) {
                    BmsScreen.DASHBOARD -> DashboardScreen(
                        snapshot = snapshot,
                        isWide = isWide,
                        updateState = updateState,
                        onReviewUpdate = { reviewingUpdate = it },
                        onNavigate = onNavigate
                    )
                    BmsScreen.CLIENT_MASTER -> ClientMasterScreen(
                        snapshot = snapshot,
                        onSaveClient = viewModel::upsertClient,
                        onDeleteClient = viewModel::deleteClient
                    )
                    BmsScreen.CLIENT_DOCUMENTS -> DocumentRegisterScreen(
                        snapshot = snapshot,
                        onSaveDocument = viewModel::upsertDocument,
                        onCycleStatus = viewModel::cycleDocumentStatus,
                        onDeleteDocument = viewModel::deleteDocument
                    )
                    BmsScreen.MONTHLY_WORK_TRACKER -> WorkTrackerScreen(
                        snapshot = snapshot,
                        onSaveTask = viewModel::upsertWorkTask,
                        onUpdateStatus = viewModel::updateWorkTaskStatus,
                        onDeleteTask = viewModel::deleteWorkTask
                    )
                    BmsScreen.ACCOUNTING -> AccountingScreen(
                        snapshot = snapshot,
                        onSaveEntry = viewModel::upsertAccountingEntry,
                        onDeleteEntry = viewModel::deleteAccountingEntry
                    )
                    BmsScreen.INVOICES -> InvoiceManagementScreen(
                        snapshot = snapshot,
                        onSaveInvoice = viewModel::upsertInvoice,
                        onDeleteInvoice = viewModel::deleteInvoice
                    )
                    BmsScreen.PAYMENTS -> PaymentCollectionScreen(
                        snapshot = snapshot,
                        onRecordPayment = viewModel::recordPayment,
                        onDeletePayment = viewModel::deletePayment
                    )
                    BmsScreen.MONTHLY_BUDGET -> MonthlyBudgetScreen(
                        snapshot = snapshot,
                        onSaveBudget = viewModel::upsertMonthlyBudget,
                        onDeleteBudget = viewModel::deleteMonthlyBudget,
                        onSyncFromAccounting = viewModel::syncMonthlyActualsFromAccounting
                    )
                    BmsScreen.ANNUAL_BUDGET -> AnnualBudgetScreen(
                        snapshot = snapshot,
                        onSaveAnnualBudget = viewModel::upsertAnnualBudget,
                        onDeleteAnnualBudget = viewModel::deleteAnnualBudget
                    )
                    BmsScreen.INVESTMENTS -> InvestmentScreen(
                        snapshot = snapshot,
                        onSaveInvestment = viewModel::upsertInvestment,
                        onDeleteInvestment = viewModel::deleteInvestment
                    )
                    BmsScreen.MIS_REPORTS -> MisReportsScreen(snapshot = snapshot)
                    BmsScreen.SETTINGS -> SettingsScreen(
                        snapshot = snapshot,
                        biometricEnabled = biometricEnabled,
                        inactivityTimeoutSeconds = inactivityTimeoutSeconds,
                        updateState = updateState,
                        onSaveSettings = viewModel::updateSettings,
                        onClearAllRecords = viewModel::clearAllRecords,
                        onExportJson = viewModel::exportSnapshotJson,
                        onChangePin = viewModel::changePin,
                        onToggleBiometric = viewModel::setBiometricEnabled,
                        onChangeTimeoutSeconds = viewModel::setInactivityTimeoutSeconds,
                        onLockNow = viewModel::lockNow,
                        onPrepareBackupBytes = viewModel::prepareEncryptedBackup,
                        onDecryptBackupBytes = viewModel::parseEncryptedBackupForConfirmation,
                        onConfirmRestoreSnapshot = viewModel::confirmRestoreSnapshot,
                        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                        onReviewUpdate = { reviewingUpdate = it },
                        onPostStatus = viewModel::postStatusMessage
                    )
                }
            }
        }

        val topBar: @Composable () -> Unit = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = currentScreen.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snapshot.settings.companyName} • BMS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    if (!isWide) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open navigation sidebar"
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        color = TealContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(
                            text = "VAULT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnTealContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = viewModel::lockNow,
                        modifier = Modifier.testTag("topbar_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock app",
                            tint = NavyPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                PremamSidebarContent(
                    companyName = snapshot.settings.companyName,
                    currentScreen = currentScreen,
                    onSelectScreen = onNavigate
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    topBar = topBar,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    content = screenBody
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = NavyPrimary,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        PremamSidebarContent(
                            companyName = snapshot.settings.companyName,
                            currentScreen = currentScreen,
                            onSelectScreen = { screen ->
                                onNavigate(screen)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = topBar,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    content = screenBody
                )
            }
        }
    }

    reviewingUpdate?.let { info ->
        UpdateApprovalDialog(
            info = info,
            onDismiss = { reviewingUpdate = null },
            onApproveDownload = { approved ->
                val opened = openVerifiedGitHubRelease(context, approved.downloadUrl)
                if (!opened) {
                    viewModel.postStatusMessage("Unable to open official GitHub release link.")
                }
                reviewingUpdate = null
            }
        )
    }
}

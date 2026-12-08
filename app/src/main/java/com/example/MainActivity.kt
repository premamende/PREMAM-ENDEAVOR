package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BmsScreen
import com.example.ui.PremamViewModel
import com.example.ui.components.PremamSidebarContent
import com.example.ui.screens.*
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PremamTheme
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealContainer
import com.example.ui.theme.OnTealContainer
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PremamViewModel = viewModel()
            val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
            val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
            val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

            PremamTheme(darkTheme = snapshot.settings.darkMode) {
                if (!isLoaded) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = TealAccent)
                    }
                } else {
                    PremamRootApp(
                        snapshot = snapshot,
                        currentScreen = currentScreen,
                        statusMessage = statusMessage,
                        onClearStatus = viewModel::clearStatusMessage,
                        onNavigate = viewModel::navigateTo,
                        viewModel = viewModel
                    )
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
    onClearStatus: () -> Unit,
    onNavigate: (BmsScreen) -> Unit,
    viewModel: PremamViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatus()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        BackHandler(enabled = drawerState.isOpen || currentScreen != BmsScreen.DASHBOARD) {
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
                        onSaveSettings = viewModel::updateSettings,
                        onResetDemoData = viewModel::resetToDemoData,
                        onClearAllRecords = viewModel::clearAllRecords,
                        onExportJson = viewModel::exportSnapshotJson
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
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (snapshot.isDemoData) "DEMO DATA" else "LOCAL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnTealContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                    isDemoData = snapshot.isDemoData,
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
                            isDemoData = snapshot.isDemoData,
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
}

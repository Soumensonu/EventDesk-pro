package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.db.SeedData
import com.example.core.types.AppScreen
import com.example.core.types.BottomNavDestination
import com.example.core.types.ModuleId
import com.example.core.types.UrgentActionItem
import com.example.core.update.AppReleaseInfo
import com.example.core.update.AppUpdateChecker
import com.example.core.update.AppUpdateDialog
import com.example.core.update.InstallLaunchResult
import androidx.compose.ui.graphics.Color
import com.example.core.ai.AiConfigStore
import com.example.core.network.rememberIsOnline
import com.example.core.update.UpdateCheckResult
import com.example.feature.ai.AiSettingsScreen
import com.example.feature.ai.EventDeskAiAssistantScreen
import com.example.feature.catering.recipe.RecipeStudioScreen
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.catering.ui.CateringViewModel
import com.example.feature.finance.domain.LedgerCategory
import com.example.feature.finance.ui.FinanceDataState
import com.example.feature.finance.ui.FinanceViewModel
import com.example.feature.finance.ui.LedgerHubScreen
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.logistics.ui.LogisticsViewModel
import com.example.feature.clients.ClientDirectoryScreen
import com.example.feature.maintenance.MaintenanceScreen
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.OpsViewModel
import com.example.feature.reports.ReportsCenterScreen
import com.example.feature.stock.ui.GodownAndVendorScreen
import com.example.feature.stock.ui.StockDataState
import com.example.feature.stock.ui.StockViewModel
import com.example.feature.leads.LeadsDataState
import com.example.feature.leads.LeadsScreen
import com.example.feature.leads.LeadsViewModel
import com.example.feature.proof.ProofDataState
import com.example.feature.proof.ProofViewModel
import com.example.feature.team.TeamPlanningDataState
import com.example.feature.team.TeamPlanningScreen
import com.example.feature.team.TeamPlanningViewModel
import com.example.feature.sync.EvtsyncImportPreviewDialog
import com.example.feature.sync.SyncHubSheet
import com.example.feature.sync.SyncHubUiState
import com.example.feature.sync.SyncHubViewModel
import com.example.features.dashboard.OwnerDashboardScreen
import com.example.features.events.CreateEditEventSheet
import com.example.features.events.EventWorkspaceScreen
import com.example.features.events.EventsListScreen
import com.example.features.settings.SettingsScreen
import com.example.features.splash.SplashScreen
import com.example.features.toggles.BusinessModuleStudioScreen
import com.example.features.workspace.DrawerDestination
import com.example.features.workspace.EventDeskDrawerSheet
import com.example.features.workspace.EventDeskViewModel
import com.example.features.workspace.FloatingGlassBottomNav
import com.example.features.workspace.FloatingGlassTopBar
import com.example.features.workspace.QuickCalculatorModal
import com.example.features.workspace.SupervisorDashboardScreen
import com.example.features.workspace.WorkspaceSwitcherSheet
import com.example.ui.theme.EventDeskTheme
import com.example.ui.theme.EventDeskTokens

class MainActivity : ComponentActivity() {
    private val pendingImportUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        captureImportIntent(intent)
        setContent {
            val viewModel: EventDeskViewModel = viewModel()
            val cateringViewModel: CateringViewModel = viewModel()
            val stockViewModel: StockViewModel = viewModel()
            val logisticsViewModel: LogisticsViewModel = viewModel()
            val financeViewModel: FinanceViewModel = viewModel()
            val syncViewModel: SyncHubViewModel = viewModel()
            val opsViewModel: OpsViewModel = viewModel()
            val teamViewModel: TeamPlanningViewModel = viewModel()
            val leadsViewModel: LeadsViewModel = viewModel()
            val proofViewModel: ProofViewModel = viewModel()
            val scheduleViewModel: com.example.feature.timeline.ScheduleViewModel = viewModel()
            val batch5ViewModel: com.example.feature.passes.Batch5ViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val cateringState by cateringViewModel.state.collectAsStateWithLifecycle()
            val stockState by stockViewModel.state.collectAsStateWithLifecycle()
            val logisticsState by logisticsViewModel.state.collectAsStateWithLifecycle()
            val financeState by financeViewModel.state.collectAsStateWithLifecycle()
            val syncState by syncViewModel.state.collectAsStateWithLifecycle()
            val opsState by opsViewModel.state.collectAsStateWithLifecycle()
            val teamState by teamViewModel.state.collectAsStateWithLifecycle()
            val leadsState by leadsViewModel.state.collectAsStateWithLifecycle()
            val proofState by proofViewModel.state.collectAsStateWithLifecycle()
            val scheduleState by scheduleViewModel.state.collectAsStateWithLifecycle()
            val batch5State by batch5ViewModel.state.collectAsStateWithLifecycle()
            val incomingUri by pendingImportUri

            EventDeskTheme(darkTheme = state.prefs.isDarkTheme) {
                EventDeskRoot(
                    viewModel = viewModel,
                    cateringViewModel = cateringViewModel,
                    stockViewModel = stockViewModel,
                    logisticsViewModel = logisticsViewModel,
                    financeViewModel = financeViewModel,
                    syncViewModel = syncViewModel,
                    opsViewModel = opsViewModel,
                    teamViewModel = teamViewModel,
                    leadsViewModel = leadsViewModel,
                    proofViewModel = proofViewModel,
                    scheduleViewModel = scheduleViewModel,
                    batch5ViewModel = batch5ViewModel,
                    state = state,
                    cateringState = cateringState,
                    stockState = stockState,
                    logisticsState = logisticsState,
                    financeState = financeState,
                    syncState = syncState,
                    opsState = opsState,
                    teamState = teamState,
                    leadsState = leadsState,
                    proofState = proofState,
                    scheduleState = scheduleState,
                    batch5State = batch5State,
                    incomingImportUri = incomingUri,
                    onConsumeImportUri = { pendingImportUri.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureImportIntent(intent)
    }

    private fun captureImportIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
            pendingImportUri.value = intent.data
            intent.data = null
        }
    }
}

@Composable
private fun EventDeskRoot(
    viewModel: EventDeskViewModel,
    cateringViewModel: CateringViewModel,
    stockViewModel: StockViewModel,
    logisticsViewModel: LogisticsViewModel,
    financeViewModel: FinanceViewModel,
    syncViewModel: SyncHubViewModel,
    opsViewModel: OpsViewModel,
    teamViewModel: TeamPlanningViewModel,
    leadsViewModel: LeadsViewModel,
    proofViewModel: ProofViewModel,
    scheduleViewModel: com.example.feature.timeline.ScheduleViewModel,
    batch5ViewModel: com.example.feature.passes.Batch5ViewModel,
    state: com.example.features.workspace.EventDeskUiState,
    cateringState: CateringDataState,
    stockState: StockDataState,
    logisticsState: LogisticsDataState,
    financeState: FinanceDataState,
    syncState: SyncHubUiState,
    opsState: OpsDataState,
    teamState: TeamPlanningDataState,
    leadsState: LeadsDataState,
    proofState: ProofDataState,
    scheduleState: com.example.feature.timeline.ScheduleDataState,
    batch5State: com.example.feature.passes.Batch5DataState,
    incomingImportUri: Uri?,
    onConsumeImportUri: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSyncHubSheet by remember { mutableStateOf(false) }
    var selectedVendorProfileId by remember { mutableStateOf<String?>(null) }
    var showMaintenanceOverlay by remember { mutableStateOf(false) }
    var maintenanceStartOnExpiry by remember { mutableStateOf(false) }
    var showClientsOverlay by remember { mutableStateOf(false) }
    var showReportsOverlay by remember { mutableStateOf(false) }
    var showTeamPlanningOverlay by remember { mutableStateOf(false) }
    var showLeadsOverlay by remember { mutableStateOf(false) }
    var leadsInitialFilter by remember { mutableStateOf("All") }
    var showAiAssistantOverlay by remember { mutableStateOf(false) }
    var showAiSettingsOverlay by remember { mutableStateOf(false) }
    var aiConfigRevision by remember { mutableIntStateOf(0) }
    var vendorTabRequestToken by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val appContext = LocalContext.current
    var guideDismissed by remember(appContext) {
        mutableStateOf(com.example.ui.components.OnboardingGuidePrefs.isDismissed(appContext))
    }
    val aiConfigStore = remember(appContext) { AiConfigStore(appContext) }
    val aiSnapshot = remember(aiConfigRevision) { aiConfigStore.loadSnapshot() }
    val aiReady = aiSnapshot.isEnabled && aiSnapshot.hasApiKey && aiSnapshot.selectedModelId.isNotBlank()
    val isOnline by rememberIsOnline()
    val updateScope = rememberCoroutineScope()
    var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalDownloadBytes by remember { mutableLongStateOf(0L) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var awaitingInstallPermission by remember { mutableStateOf(false) }
    var updateErrorMessage by remember { mutableStateOf<String?>(null) }
    val ownGodownEnabled = state.enabledGlobalModules.contains(ModuleId.GODOWN_STOCK)
    val seasonFinance = remember(state.events, financeState, cateringState, stockState, logisticsState) {
        financeState.seasonSummary(state.events, cateringState, stockState, logisticsState)
    }
    val totalPendingPettyCash = state.pendingApprovalsCount + seasonFinance.pendingPettyCashApprovals
    val supervisorWallet = remember(state.activeRole, financeState) {
        val supName = state.teamMembers.firstOrNull { it.role == state.activeRole }?.name ?: state.activeRole.title
        financeState.supervisorWallet(state.activeRole.name, supName)
    }
    val liveUrgentActions = remember(
        stockState.inventory,
        stockState.allocations,
        opsState.vehicleCompliance,
        totalPendingPettyCash,
        ownGodownEnabled
    ) {
        buildList {
            val vehicleExpiry = opsState.complianceAlertCount()
            if (vehicleExpiry > 0) {
                add(UrgentActionItem("vehicle_expiry", "Vehicle Expiry", vehicleExpiry, "CRIMSON"))
            }
            val deadlines = stockState.deadlinesAlertCount()
            if (deadlines > 0) {
                add(UrgentActionItem("return_due", "Return Deadline", deadlines, "AMBER"))
            }
            if (totalPendingPettyCash > 0) {
                add(UrgentActionItem("petty_approvals", "Petty Cash Approvals", totalPendingPettyCash, "GOLD"))
            }
            if (ownGodownEnabled) {
                val clashes = stockState.activeClashesCount(cleaningBufferEnabled = true)
                if (clashes > 0) {
                    add(UrgentActionItem("stock_clash", "Stock Clash", clashes, "CRIMSON"))
                }
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(incomingImportUri) {
        val uri = incomingImportUri ?: return@LaunchedEffect
        syncViewModel.handleIncomingUri(uri, SeedData.OWNER_BUSINESS_ID)
        onConsumeImportUri()
    }

    // Silent one-time OTA update check on app launch
    LaunchedEffect(Unit) {
        val result = AppUpdateChecker.checkForUpdates()
        if (result is UpdateCheckResult.UpdateAvailable) {
            availableUpdate = result.release
            downloadedApkFile = null
            downloadedBytes = 0L
            totalDownloadBytes = result.release.apkSizeBytes
            awaitingInstallPermission = false
            updateErrorMessage = null
        }
    }

    val activeDrawerDestination = when {
        showAiAssistantOverlay -> DrawerDestination.AI_ASSISTANT
        showLeadsOverlay -> DrawerDestination.LEADS_QUOTES
        showTeamPlanningOverlay -> DrawerDestination.TEAM_PLANNING
        showReportsOverlay -> DrawerDestination.REPORTS_CENTER
        showClientsOverlay -> DrawerDestination.CLIENT_DIRECTORY
        showMaintenanceOverlay -> DrawerDestination.MAINTENANCE_SERVICE
        selectedVendorProfileId != null -> DrawerDestination.VENDOR_DIRECTORY
        showSyncHubSheet -> DrawerDestination.TEAM_SYNC_BACKUP
        state.currentScreen == AppScreen.SETTINGS -> DrawerDestination.SETTINGS
        state.currentScreen == AppScreen.MODULE_STUDIO -> DrawerDestination.ACTIVE_SERVICES
        state.currentScreen == AppScreen.RECIPE_STUDIO -> DrawerDestination.RECIPE_STUDIO
        state.activeBottomTab == BottomNavDestination.EVENTS -> DrawerDestination.EVENTS
        state.activeBottomTab == BottomNavDestination.STOCK -> DrawerDestination.GODOWN_STOCK
        state.activeBottomTab == BottomNavDestination.LEDGER -> DrawerDestination.LEDGER_APPROVALS
        else -> DrawerDestination.CONTROL_ROOM
    }

    val drawerGesturesEnabled = state.currentScreen != AppScreen.SPLASH &&
        !showSyncHubSheet &&
        !showMaintenanceOverlay &&
        !showClientsOverlay &&
        !showReportsOverlay &&
        !showTeamPlanningOverlay &&
        !showLeadsOverlay &&
        !showAiAssistantOverlay &&
        !showAiSettingsOverlay &&
        selectedVendorProfileId == null

    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(
        enabled = !drawerState.isOpen &&
            state.currentScreen == AppScreen.MAIN_SHELL &&
            state.activeBottomTab == BottomNavDestination.LEDGER
    ) {
        viewModel.selectBottomTab(BottomNavDestination.HOME)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerGesturesEnabled,
        drawerContent = {
            EventDeskDrawerSheet(
                activeDestination = activeDrawerDestination,
                workspaceCode = state.activeWorkspaceCode,
                activeEventsCount = state.events.size,
                clientDues = seasonFinance.totalClientDues,
                pendingApprovalsCount = totalPendingPettyCash,
                vehicleExpiryAlertsCount = opsState.complianceAlertCount(),
                pendingSyncCount = state.pendingOutboxCount,
                overdueFollowUpsCount = leadsState.overdueFollowUps.size,
                isOwner = state.isOwner,
                privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                isDarkTheme = state.prefs.isDarkTheme,
                isOnline = isOnline,
                aiReady = aiReady,
                onSelectDestination = { dest ->
                    drawerScope.launch { drawerState.close() }
                    showMaintenanceOverlay = false
                    showClientsOverlay = false
                    showReportsOverlay = false
                    showTeamPlanningOverlay = false
                    showLeadsOverlay = false
                    selectedVendorProfileId = null
                    showSyncHubSheet = false
                    showAiAssistantOverlay = false
                    showAiSettingsOverlay = false
                    when (dest) {
                        DrawerDestination.CONTROL_ROOM -> viewModel.selectBottomTab(BottomNavDestination.HOME)
                        DrawerDestination.EVENTS -> viewModel.selectBottomTab(BottomNavDestination.EVENTS)
                        DrawerDestination.LEADS_QUOTES -> {
                            leadsInitialFilter = "All"
                            showLeadsOverlay = true
                        }
                        DrawerDestination.TEAM_PLANNING -> showTeamPlanningOverlay = true
                        DrawerDestination.RECIPE_STUDIO -> viewModel.openRecipeStudio(state.currentScreen)
                        DrawerDestination.GODOWN_STOCK -> viewModel.selectBottomTab(BottomNavDestination.STOCK)
                        DrawerDestination.MAINTENANCE_SERVICE -> {
                            maintenanceStartOnExpiry = false
                            showMaintenanceOverlay = true
                        }
                        DrawerDestination.CLIENT_DIRECTORY -> showClientsOverlay = true
                        DrawerDestination.VENDOR_DIRECTORY -> {
                            viewModel.selectBottomTab(BottomNavDestination.STOCK)
                            vendorTabRequestToken++
                        }
                        DrawerDestination.LEDGER_APPROVALS -> if (state.isOwner) viewModel.selectBottomTab(BottomNavDestination.LEDGER)
                        DrawerDestination.REPORTS_CENTER -> if (state.isOwner) showReportsOverlay = true
                        DrawerDestination.AI_ASSISTANT -> showAiAssistantOverlay = true
                        DrawerDestination.TEAM_SYNC_BACKUP -> showSyncHubSheet = true
                        DrawerDestination.ACTIVE_SERVICES -> viewModel.openModuleStudio()
                        DrawerDestination.SETTINGS -> viewModel.openSettings()
                    }
                },
                onCreateNewEvent = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.openCreateEventSheet(null)
                },
                onToggleTheme = viewModel::toggleTheme,
                onCloseDrawer = { drawerScope.launch { drawerState.close() } }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundBrush),
            contentAlignment = Alignment.TopCenter
        ) {
            // Mobile-first centered app shell on large screens, edge-to-edge on phones
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
            ) {
            AnimatedContent(
                targetState = state.currentScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screenTransition"
            ) { screen ->
                when (screen) {
                    AppScreen.SPLASH -> {
                        SplashScreen(onFinished = viewModel::finishSplash)
                    }

                    AppScreen.MAIN_SHELL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                FloatingGlassTopBar(
                                    workspaceCode = state.activeWorkspaceCode,
                                    activeRole = state.activeRole,
                                    strings = state.strings,
                                    privacyMasked = state.prefs.privacyMasked,
                                    isDarkTheme = state.prefs.isDarkTheme,
                                    pendingOutboxCount = state.pendingOutboxCount,
                                    isOnline = isOnline,
                                    onWorkspaceClick = { viewModel.setWorkspaceSheetVisible(true) },
                                    onTogglePrivacy = viewModel::togglePrivacyEye,
                                    onOpenCalculator = { viewModel.setCalculatorVisible(true) },
                                    onToggleTheme = viewModel::toggleTheme,
                                    onOpenSettings = viewModel::openSettings,
                                    onOpenDrawer = { drawerScope.launch { drawerState.open() } }
                                )

                                Box(modifier = Modifier.weight(1f)) {
                                    if (!state.isOwner) {
                                        when (state.activeBottomTab) {
                                            BottomNavDestination.STOCK -> GodownAndVendorScreen(
                                                stockState = stockState,
                                                viewModel = stockViewModel,
                                                allEvents = state.events,
                                                ownGodownGloballyEnabled = ownGodownEnabled,
                                                isOwner = false,
                                                activeActorCode = state.activeWorkspaceCode,
                                                privacyMasked = true,
                                                onOpenModuleStudio = viewModel::openModuleStudio,
                                                onOpenVendorProfile = { selectedVendorProfileId = it },
                                                onOpenMaintenance = {
                                                    maintenanceStartOnExpiry = false
                                                    showMaintenanceOverlay = true
                                                },
                                                onToast = viewModel::showToast,
                                                vendorTabRequestToken = vendorTabRequestToken,
                                                businessName = "EventDesk Pro"
                                            )
                                            BottomNavDestination.EVENTS -> {
                                                val assigned = listOfNotNull(state.supervisorAssignedEvent)
                                                EventsListScreen(
                                                    state = state.copy(events = assigned),
                                                    onOpenEvent = viewModel::openEventWorkspace
                                                )
                                            }
                                            else -> SupervisorDashboardScreen(
                                                state = state,
                                                onOpenEvent = viewModel::openEventWorkspace,
                                                onUploadBill = { title, amount ->
                                                    val evId = state.supervisorAssignedEvent?.id ?: state.events.firstOrNull()?.id.orEmpty()
                                                    val supName = state.teamMembers.firstOrNull { it.role == state.activeRole }?.name ?: state.activeRole.title
                                                    if (evId.isNotBlank()) {
                                                        financeViewModel.appendLedgerEntry(
                                                            eventId = evId,
                                                            partyType = "PETTY_CASH",
                                                            partyId = state.activeRole.name,
                                                            partyName = supName,
                                                            direction = "EXPENSE",
                                                            category = LedgerCategory.PETTY_CASH_SPEND.name,
                                                            amount = amount,
                                                            paymentMode = "CASH",
                                                            referenceNote = title,
                                                            billPhotoUri = null,
                                                            isOwner = false,
                                                            loggedByRole = state.activeRole.name,
                                                            loggedByName = supName,
                                                            actor = state.activeWorkspaceCode,
                                                            onDone = viewModel::showToast
                                                        )
                                                    } else {
                                                        viewModel.uploadPettyCashBill(title, amount, null)
                                                    }
                                                },
                                                onQuickActionFeedback = viewModel::showToast,
                                                walletSummary = supervisorWallet
                                            )
                                        }
                                    } else {
                                        when (state.activeBottomTab) {
                                            BottomNavDestination.HOME -> OwnerDashboardScreen(
                                                state = state,
                                                onSelectFilter = viewModel::selectEventFilter,
                                                onOpenEvent = viewModel::openEventWorkspace,
                                                onOpenModuleStudio = viewModel::openModuleStudio,
                                                onToggleOwnerFieldMode = viewModel::toggleOwnerFieldMode,
                                                onUrgentActionClick = { actionId ->
                                                    when (actionId) {
                                                        "vehicle_expiry" -> {
                                                            maintenanceStartOnExpiry = true
                                                            showMaintenanceOverlay = true
                                                        }
                                                        "petty_approvals" -> viewModel.selectBottomTab(BottomNavDestination.LEDGER)
                                                        "stock_clash", "return_due" -> viewModel.selectBottomTab(BottomNavDestination.STOCK)
                                                        else -> viewModel.selectBottomTab(BottomNavDestination.STOCK)
                                                    }
                                                },
                                                urgentActionsOverride = liveUrgentActions,
                                                liveTotalBudget = seasonFinance.totalReceivable.takeIf { state.events.isNotEmpty() },
                                                liveTotalCollected = seasonFinance.totalCollected.takeIf { state.events.isNotEmpty() },
                                                liveClientDues = seasonFinance.totalClientDues.takeIf { state.events.isNotEmpty() },
                                                liveVendorPayables = seasonFinance.totalVendorPayables.takeIf { state.events.isNotEmpty() },
                                                liveCollectionRatio = seasonFinance.collectionRatio.takeIf { state.events.isNotEmpty() },
                                                liveNetProfitLoss = seasonFinance.netProfitLoss.takeIf { state.events.isNotEmpty() },
                                                overdueFollowUpsCount = leadsState.overdueFollowUps.size,
                                                onOpenOverdueLeads = {
                                                    leadsInitialFilter = "Follow-Up"
                                                    showLeadsOverlay = true
                                                },
                                                showOnboardingGuide = !guideDismissed,
                                                onDismissOnboardingGuide = {
                                                    guideDismissed = true
                                                    com.example.ui.components.OnboardingGuidePrefs.setDismissed(appContext, true)
                                                },
                                                onGuideStock = { viewModel.selectBottomTab(BottomNavDestination.STOCK) },
                                                onGuideEvents = { viewModel.selectBottomTab(BottomNavDestination.EVENTS) },
                                                onGuideTeamAi = { showAiAssistantOverlay = true },
                                                chartBuckets = if (state.isOwner) {
                                                    remember(financeState.ledgerEntries, seasonFinance.totalReceivable, seasonFinance.totalOperatingCost, seasonFinance.totalCollected) {
                                                        com.example.ui.components.buildLast6MonthsBuckets(
                                                            ledgerEntries = financeState.ledgerEntries,
                                                            fallbackTotalRevenue = seasonFinance.totalReceivable,
                                                            fallbackTotalExpense = seasonFinance.totalOperatingCost,
                                                            fallbackTotalCollected = seasonFinance.totalCollected
                                                        )
                                                    }
                                                } else emptyList(),
                                                chartTotalCollected = seasonFinance.totalCollected.takeIf { state.events.isNotEmpty() },
                                                chartTotalPendingDues = seasonFinance.totalClientDues.takeIf { state.events.isNotEmpty() },
                                                chartNetProfit = seasonFinance.netProfitLoss.takeIf { state.events.isNotEmpty() },
                                                chartTotalBooked = seasonFinance.totalReceivable.takeIf { state.events.isNotEmpty() },
                                                chartTotalExpense = seasonFinance.totalOperatingCost.takeIf { state.events.isNotEmpty() }
                                            )
                                            BottomNavDestination.EVENTS -> EventsListScreen(
                                                state = state,
                                                onOpenEvent = viewModel::openEventWorkspace
                                            )
                                            BottomNavDestination.STOCK -> GodownAndVendorScreen(
                                                stockState = stockState,
                                                viewModel = stockViewModel,
                                                allEvents = state.events,
                                                ownGodownGloballyEnabled = ownGodownEnabled,
                                                isOwner = true,
                                                activeActorCode = state.activeWorkspaceCode,
                                                privacyMasked = state.prefs.privacyMasked,
                                                onOpenModuleStudio = viewModel::openModuleStudio,
                                                onOpenVendorProfile = { selectedVendorProfileId = it },
                                                onOpenMaintenance = {
                                                    maintenanceStartOnExpiry = false
                                                    showMaintenanceOverlay = true
                                                },
                                                onToast = viewModel::showToast,
                                                vendorTabRequestToken = vendorTabRequestToken,
                                                businessName = "EventDesk Pro"
                                            )
                                            BottomNavDestination.LEDGER -> LedgerHubScreen(
                                                state = state,
                                                financeState = financeState,
                                                financeViewModel = financeViewModel,
                                                cateringState = cateringState,
                                                stockState = stockState,
                                                logisticsState = logisticsState,
                                                onApproveLegacyPettyCash = viewModel::approvePettyCash,
                                                onRejectLegacyPettyCash = viewModel::rejectPettyCash,
                                                onSyncLogisticsEvent = { evId ->
                                                    logisticsViewModel.syncToEventFinance(evId, state.activeWorkspaceCode) { msg ->
                                                        viewModel.showToast(msg)
                                                    }
                                                },
                                                onOpenEvent = viewModel::openEventWorkspace,
                                                onOpenReportsCenter = { showReportsOverlay = true },
                                                onOpenClients = { showClientsOverlay = true },
                                                onToast = viewModel::showToast
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact Floating Sparkle button anchored cleanly above the Bottom Bar
                            SmallFloatingActionButton(
                                onClick = { showAiAssistantOverlay = true },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = tokens.goldAccent,
                                contentColor = Color(0xFF0B0F1A),
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 4.dp,
                                    pressedElevation = 6.dp
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 14.dp, bottom = 90.dp)
                                    .size(48.dp)
                                    .testTag("floating_ai_sparkle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Open AI Assistant",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                FloatingGlassBottomNav(
                                    activeTab = state.activeBottomTab,
                                    strings = state.strings,
                                    isOwner = state.isOwner,
                                    onSelectTab = viewModel::selectBottomTab,
                                    onFabClick = { viewModel.openCreateEventSheet(null) },
                                    onMoreClick = { drawerScope.launch { drawerState.open() } }
                                )
                            }
                        }
                    }

                    AppScreen.EVENT_WORKSPACE -> {
                        val event = state.selectedEvent ?: state.events.firstOrNull()
                        if (event != null) {
                            EventWorkspaceScreen(
                                event = event,
                                allEvents = state.events,
                                cateringState = cateringState,
                                cateringViewModel = cateringViewModel,
                                stockState = stockState,
                                stockViewModel = stockViewModel,
                                logisticsState = logisticsState,
                                logisticsViewModel = logisticsViewModel,
                                financeState = financeState,
                                financeViewModel = financeViewModel,
                                teamState = teamState,
                                teamViewModel = teamViewModel,
                                proofState = proofState,
                                proofViewModel = proofViewModel,
                                scheduleState = scheduleState,
                                scheduleViewModel = scheduleViewModel,
                                batch5State = batch5State,
                                batch5ViewModel = batch5ViewModel,
                                masterLibrary = state.masterLibrary,
                                ownGodownGloballyEnabled = ownGodownEnabled,
                                businessName = "EventDesk Pro",
                                businessId = SeedData.OWNER_BUSINESS_ID,
                                activeActorCode = state.activeWorkspaceCode,
                                activeRoleName = state.activeRole.name,
                                isOwner = state.isOwner,
                                ownerFieldMode = state.prefs.ownerFieldMode,
                                privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                                shareLanguage = state.prefs.shareLanguage,
                                enabledGlobalModules = state.enabledGlobalModules,
                                teamMembers = state.teamMembers,
                                onBack = viewModel::navigateBackToMain,
                                onEditEventScope = { viewModel.openCreateEventSheet(event.id) },
                                onToggleOwnerFieldMode = viewModel::toggleOwnerFieldMode,
                                onToggleChecklist = { itemId -> viewModel.toggleChecklistItem(event.id, itemId) },
                                onAddChecklist = { text, mod -> viewModel.addChecklistItem(event.id, text, mod) },
                                onToggleSubFeature = { key, on -> viewModel.toggleSubFeature(event.id, key, on) },
                                onOpenRecipeStudio = { viewModel.openRecipeStudio(AppScreen.EVENT_WORKSPACE) },
                                onLogPettyCash = { title, amount ->
                                    val actorName = state.teamMembers.firstOrNull { it.role == state.activeRole }?.name ?: state.activeRole.title
                                    financeViewModel.appendLedgerEntry(
                                        eventId = event.id,
                                        partyType = "PETTY_CASH",
                                        partyId = state.activeRole.name,
                                        partyName = actorName,
                                        direction = "EXPENSE",
                                        category = LedgerCategory.PETTY_CASH_SPEND.name,
                                        amount = amount,
                                        paymentMode = "CASH",
                                        referenceNote = title,
                                        billPhotoUri = null,
                                        isOwner = state.isOwner,
                                        loggedByRole = state.activeRole.name,
                                        loggedByName = actorName,
                                        actor = state.activeWorkspaceCode,
                                        onDone = viewModel::showToast
                                    )
                                },
                                onShareFeedback = viewModel::showToast
                            )
                        } else {
                            viewModel.navigateBackToMain()
                        }
                    }

                    AppScreen.MODULE_STUDIO -> {
                        BusinessModuleStudioScreen(
                            modules = state.businessModules,
                            bannerText = state.strings.nonDestructiveBanner,
                            onToggleModule = viewModel::toggleBusinessModule,
                            onBack = viewModel::navigateBackToMain
                        )
                    }

                    AppScreen.SETTINGS -> {
                        SettingsScreen(
                            state = state,
                            onBack = viewModel::navigateBackToMain,
                            onToggleTheme = viewModel::toggleTheme,
                            onTogglePrivacy = viewModel::togglePrivacyEye,
                            onOpenWorkspaceSwitcher = { viewModel.setWorkspaceSheetVisible(true) },
                            onOpenModuleStudio = viewModel::openModuleStudio,
                            onOpenRecipeStudio = { viewModel.openRecipeStudio(AppScreen.SETTINGS) },
                            onSelectUiLanguage = viewModel::setUiLanguage,
                            onSelectShareLanguage = viewModel::setShareLanguage,
                            onTriggerSync = viewModel::triggerSync,
                            onAddLibraryItem = viewModel::addMasterLibraryItem,
                            onResetLibrary = viewModel::resetMasterLibrary,
                            onResetDefaultRecipes = {
                                cateringViewModel.resetDefaultRecipes(state.activeWorkspaceCode) {
                                    viewModel.showToast("Restored default Pan-India recipes")
                                }
                            },
                            onAddTeamMember = viewModel::addTeamMember,
                            onOpenSyncHub = { showSyncHubSheet = true },
                            onOpenMaintenance = {
                                maintenanceStartOnExpiry = false
                                showMaintenanceOverlay = true
                            },
                            onOpenVendors = {
                                viewModel.selectBottomTab(BottomNavDestination.STOCK)
                                vendorTabRequestToken++
                            },
                            onOpenClients = { showClientsOverlay = true },
                            onOpenReportsCenter = { showReportsOverlay = true },
                            onOpenAiSettings = { showAiSettingsOverlay = true },
                            onReopenGuide = {
                                guideDismissed = false
                                com.example.ui.components.OnboardingGuidePrefs.setDismissed(appContext, false)
                                viewModel.navigateBackToMain()
                                viewModel.selectBottomTab(BottomNavDestination.HOME)
                                viewModel.showToast("Quick Start Guide restored on dashboard")
                            },
                            aiReady = aiReady,
                            isCheckingUpdates = isCheckingUpdates,
                            activeEventsCount = state.events.size,
                            stockItemsCount = stockState.inventory.size,
                            vendorsCount = stockState.vendors.size,
                            clientsCount = opsState.clientProfiles.size,
                            recipesCount = cateringState.recipes.size,
                            onCheckForUpdates = {
                                if (!isCheckingUpdates) {
                                    isCheckingUpdates = true
                                    updateScope.launch {
                                        val result = AppUpdateChecker.checkForUpdates()
                                        isCheckingUpdates = false
                                        when (result) {
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                availableUpdate = result.release
                                                downloadedApkFile = null
                                                downloadedBytes = 0L
                                                totalDownloadBytes = result.release.apkSizeBytes
                                                awaitingInstallPermission = false
                                                updateErrorMessage = null
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                viewModel.showToast("EventDesk Pro is up to date (${result.currentVersion})")
                                            }
                                            is UpdateCheckResult.Error -> {
                                                viewModel.showToast(result.message)
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }

                    AppScreen.RECIPE_STUDIO -> {
                        RecipeStudioScreen(
                            cateringState = cateringState,
                            onSaveRecipe = { recipe, ings ->
                                cateringViewModel.saveRecipe(recipe, ings, state.activeWorkspaceCode)
                                viewModel.showToast("Saved recipe: ${recipe.name}")
                            },
                            onDuplicateRecipe = { id ->
                                cateringViewModel.duplicateRecipe(id, state.activeWorkspaceCode)
                                viewModel.showToast("Duplicated recipe")
                            },
                            onDeleteCustomRecipe = { id ->
                                cateringViewModel.deleteCustomRecipe(id, state.activeWorkspaceCode)
                                viewModel.showToast("Deleted custom recipe")
                            },
                            onResetDefaults = {
                                cateringViewModel.resetDefaultRecipes(state.activeWorkspaceCode) {
                                    viewModel.showToast("Reset default Pan-India recipes")
                                }
                            },
                            onSaveRegion = { regionName, editingId ->
                                cateringViewModel.saveRegion(regionName, editingId, state.activeWorkspaceCode) {
                                    viewModel.showToast("Saved region: $regionName")
                                }
                            },
                            onDeleteRegion = { regionId ->
                                cateringViewModel.deleteRegion(regionId, state.activeWorkspaceCode) {
                                    viewModel.showToast("Deleted custom region")
                                }
                            },
                            onBack = viewModel::closeRecipeStudio
                        )
                    }
                }
            }

            // Overlays & Sheets
            if (state.showWorkspaceSheet) {
                WorkspaceSwitcherSheet(
                    activeRole = state.activeRole,
                    teamMembers = state.teamMembers,
                    onSelectRole = viewModel::switchRole,
                    onDismiss = { viewModel.setWorkspaceSheetVisible(false) }
                )
            }

            if (state.showCalculatorModal) {
                QuickCalculatorModal(
                    onDismiss = { viewModel.setCalculatorVisible(false) }
                )
            }

            if (state.showCreateEventSheet) {
                val editing = state.events.firstOrNull { it.id == state.editingEventId }
                CreateEditEventSheet(
                    editingEvent = editing,
                    categories = state.masterLibrary.filter { it.type == "CATEGORY" },
                    enabledGlobalModules = state.enabledGlobalModules,
                    onSave = { editingId, title, catId, catLabel, cName, cPhone, venue, sDate, eDate, gCount, budget, mods, subs ->
                        val prevGuests = editing?.guestCount
                        viewModel.saveOrCreateEvent(
                            editingId, title, catId, catLabel, cName, cPhone, venue, sDate, eDate, gCount, budget, mods, subs
                        )
                        if (editingId != null && prevGuests != null && prevGuests != gCount) {
                            stockViewModel.recalculateLinkedItemsForEvent(
                                eventId = editingId,
                                newGuestCount = gCount,
                                actor = state.activeWorkspaceCode
                            ) { count ->
                                if (count > 0) {
                                    viewModel.showToast("Guest count updated — $count linked stock item${if (count == 1) "" else "s"} recalculated")
                                }
                            }
                        }
                    },
                    onDismiss = viewModel::closeCreateEventSheet
                )
            }

            if (showSyncHubSheet) {
                SyncHubSheet(
                    syncState = syncState,
                    syncViewModel = syncViewModel,
                    isOwner = state.isOwner,
                    activeRoleName = state.activeRole.name,
                    activeSubId = state.activeWorkspaceCode,
                    validSubIds = state.teamMembers.map { it.accessCode }.toSet(),
                    selectedEventId = state.selectedEventId ?: state.events.firstOrNull()?.id,
                    teamSyncGloballyEnabled = ModuleId.TEAM_SYNC in state.enabledGlobalModules,
                    onToast = viewModel::showToast,
                    onDismiss = { showSyncHubSheet = false }
                )
            }

            if (syncState.importPreview != null || syncState.importError != null) {
                EvtsyncImportPreviewDialog(
                    syncState = syncState,
                    receiverIsOwner = state.isOwner,
                    actor = state.activeWorkspaceCode,
                    onRetryDecrypt = { passcode ->
                        val bytes = syncState.incomingEncryptedBytes
                        if (bytes != null) {
                            syncViewModel.inspectEncryptedBytes(bytes, passcode)
                        }
                    },
                    onConfirmMerge = {
                        syncViewModel.commitImportMerge(
                            receiverIsOwner = state.isOwner,
                            actor = state.activeWorkspaceCode,
                            onDone = viewModel::showToast
                        )
                    },
                    onDismiss = syncViewModel::dismissImportPreview
                )
            }

            selectedVendorProfileId?.let { vendorId ->
                com.example.feature.vendor.VendorProfileScreen(
                    vendorId = vendorId,
                    stockState = stockState,
                    stockViewModel = stockViewModel,
                    allEvents = state.events,
                    ledgerEntries = financeState.ledgerEntries,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    activeActorCode = state.activeWorkspaceCode,
                    onToast = viewModel::showToast,
                    onBack = { selectedVendorProfileId = null }
                )
            }

            if (showMaintenanceOverlay) {
                MaintenanceScreen(
                    opsState = opsState,
                    opsViewModel = opsViewModel,
                    inventoryItems = stockState.inventory,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    activeActorCode = state.activeWorkspaceCode,
                    initialTabIsExpiry = maintenanceStartOnExpiry,
                    onToast = viewModel::showToast,
                    onBack = { showMaintenanceOverlay = false },
                    proofState = proofState,
                    proofViewModel = proofViewModel,
                    batch5State = batch5State,
                    batch5ViewModel = batch5ViewModel,
                    allEvents = state.events
                )
            }

            if (showClientsOverlay) {
                ClientDirectoryScreen(
                    opsState = opsState,
                    opsViewModel = opsViewModel,
                    allEvents = state.events,
                    seasonFinance = seasonFinance,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    activeActorCode = state.activeWorkspaceCode,
                    onOpenEvent = { evId ->
                        showClientsOverlay = false
                        viewModel.openEventWorkspace(evId)
                    },
                    onToast = viewModel::showToast,
                    onBack = { showClientsOverlay = false }
                )
            }

            if (showReportsOverlay) {
                ReportsCenterScreen(
                    allEvents = state.events,
                    seasonFinance = seasonFinance,
                    financeState = financeState,
                    stockState = stockState,
                    opsState = opsState,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    shareLanguage = state.prefs.shareLanguage,
                    onToast = viewModel::showToast,
                    onBack = { showReportsOverlay = false }
                )
            }

            if (showTeamPlanningOverlay) {
                TeamPlanningScreen(
                    teamState = teamState,
                    teamViewModel = teamViewModel,
                    allEvents = state.events,
                    businessName = "EventDesk Pro",
                    businessId = SeedData.OWNER_BUSINESS_ID,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    shareLanguage = state.prefs.shareLanguage,
                    activeActorCode = state.activeWorkspaceCode,
                    onOpenEvent = { evId ->
                        showTeamPlanningOverlay = false
                        viewModel.openEventWorkspace(evId)
                    },
                    onToast = viewModel::showToast,
                    onBack = { showTeamPlanningOverlay = false }
                )
            }

            if (showLeadsOverlay) {
                LeadsScreen(
                    leadsState = leadsState,
                    leadsViewModel = leadsViewModel,
                    enabledGlobalModules = state.enabledGlobalModules,
                    businessName = "EventDesk Pro",
                    businessId = SeedData.OWNER_BUSINESS_ID,
                    isOwner = state.isOwner,
                    privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                    shareLanguage = state.prefs.shareLanguage,
                    activeActorCode = state.activeWorkspaceCode,
                    initialStageFilter = leadsInitialFilter,
                    onOpenEvent = { evId ->
                        showLeadsOverlay = false
                        viewModel.openEventWorkspace(evId)
                    },
                    onToast = viewModel::showToast,
                    onBack = { showLeadsOverlay = false },
                    proofState = proofState,
                    proofViewModel = proofViewModel
                )
            }

            if (showAiAssistantOverlay) {
                EventDeskAiAssistantScreen(
                    state = state,
                    stockState = stockState,
                    cateringState = cateringState,
                    opsState = opsState,
                    financeState = financeState,
                    seasonFinance = seasonFinance,
                    eventViewModel = viewModel,
                    stockViewModel = stockViewModel,
                    cateringViewModel = cateringViewModel,
                    opsViewModel = opsViewModel,
                    financeViewModel = financeViewModel,
                    teamState = teamState,
                    leadsState = leadsState,
                    leadsViewModel = leadsViewModel,
                    scheduleState = scheduleState,
                    batch5State = batch5State,
                    onOpenAiSettings = { showAiSettingsOverlay = true },
                    onBack = { showAiAssistantOverlay = false },
                    onToast = viewModel::showToast
                )
            }

            if (showAiSettingsOverlay) {
                AiSettingsScreen(
                    onBack = { showAiSettingsOverlay = false },
                    onSettingsChanged = { aiConfigRevision++ },
                    onToast = viewModel::showToast
                )
            }

            availableUpdate?.let { release ->
                AppUpdateDialog(
                    release = release,
                    isDownloading = isDownloadingUpdate,
                    downloadedBytes = downloadedBytes,
                    totalBytes = totalDownloadBytes,
                    awaitingInstallPermission = awaitingInstallPermission,
                    hasDownloadedApk = downloadedApkFile?.exists() == true,
                    errorMessage = updateErrorMessage,
                    onUpdateOrInstall = {
                        val readyApk = downloadedApkFile
                        if (readyApk != null && readyApk.exists()) {
                            when (val launchResult = AppUpdateChecker.launchInstallerOrPermission(appContext, readyApk)) {
                                InstallLaunchResult.LaunchedInstaller -> {
                                    awaitingInstallPermission = false
                                    updateErrorMessage = null
                                }
                                InstallLaunchResult.OpenedUnknownSourcesSettings -> {
                                    awaitingInstallPermission = true
                                    updateErrorMessage = null
                                }
                                is InstallLaunchResult.Failed -> {
                                    updateErrorMessage = launchResult.message
                                }
                            }
                        } else if (!isDownloadingUpdate) {
                            isDownloadingUpdate = true
                            downloadedBytes = 0L
                            totalDownloadBytes = release.apkSizeBytes
                            updateErrorMessage = null
                            awaitingInstallPermission = false
                            updateScope.launch {
                                val downloadResult = AppUpdateChecker.downloadApk(
                                    context = appContext,
                                    release = release
                                ) { done, total ->
                                    downloadedBytes = done
                                    if (total > 0L) totalDownloadBytes = total
                                }
                                isDownloadingUpdate = false
                                downloadResult.onSuccess { file ->
                                    downloadedApkFile = file
                                    when (val launchResult = AppUpdateChecker.launchInstallerOrPermission(appContext, file)) {
                                        InstallLaunchResult.LaunchedInstaller -> {
                                            awaitingInstallPermission = false
                                            updateErrorMessage = null
                                        }
                                        InstallLaunchResult.OpenedUnknownSourcesSettings -> {
                                            awaitingInstallPermission = true
                                            updateErrorMessage = null
                                        }
                                        is InstallLaunchResult.Failed -> {
                                            updateErrorMessage = launchResult.message
                                        }
                                    }
                                }.onFailure { err ->
                                    updateErrorMessage = err.message ?: "Failed to download update. Please try again."
                                }
                            }
                        }
                    },
                    onLater = {
                        if (!isDownloadingUpdate) {
                            availableUpdate = null
                            updateErrorMessage = null
                        }
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (state.currentScreen == AppScreen.MAIN_SHELL) 86.dp else 18.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = tokens.glassFillStrong,
                    contentColor = tokens.goldText
                )
            }
        }
    }
    }
}

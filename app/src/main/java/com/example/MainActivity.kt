package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.types.AppScreen
import com.example.core.types.BottomNavDestination
import com.example.feature.catering.recipe.RecipeStudioScreen
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.catering.ui.CateringViewModel
import com.example.features.dashboard.OwnerDashboardScreen
import com.example.features.events.CreateEditEventSheet
import com.example.features.events.EventWorkspaceScreen
import com.example.features.events.EventsListScreen
import com.example.features.events.LedgerShellScreen
import com.example.features.events.StockShellScreen
import com.example.features.settings.SettingsScreen
import com.example.features.splash.SplashScreen
import com.example.features.toggles.BusinessModuleStudioScreen
import com.example.features.workspace.EventDeskViewModel
import com.example.features.workspace.FloatingGlassBottomNav
import com.example.features.workspace.FloatingGlassTopBar
import com.example.features.workspace.QuickCalculatorModal
import com.example.features.workspace.SupervisorDashboardScreen
import com.example.features.workspace.WorkspaceSwitcherSheet
import com.example.ui.theme.EventDeskTheme
import com.example.ui.theme.EventDeskTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EventDeskViewModel = viewModel()
            val cateringViewModel: CateringViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val cateringState by cateringViewModel.state.collectAsStateWithLifecycle()

            EventDeskTheme(darkTheme = state.prefs.isDarkTheme) {
                EventDeskRoot(
                    viewModel = viewModel,
                    cateringViewModel = cateringViewModel,
                    state = state,
                    cateringState = cateringState
                )
            }
        }
    }
}

@Composable
private fun EventDeskRoot(
    viewModel: EventDeskViewModel,
    cateringViewModel: CateringViewModel,
    state: com.example.features.workspace.EventDeskUiState,
    cateringState: CateringDataState
) {
    val tokens = EventDeskTokens.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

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
                                    onWorkspaceClick = { viewModel.setWorkspaceSheetVisible(true) },
                                    onTogglePrivacy = viewModel::togglePrivacyEye,
                                    onOpenCalculator = { viewModel.setCalculatorVisible(true) },
                                    onToggleTheme = viewModel::toggleTheme,
                                    onOpenSettings = viewModel::openSettings
                                )

                                Box(modifier = Modifier.weight(1f)) {
                                    if (!state.isOwner) {
                                        when (state.activeBottomTab) {
                                            BottomNavDestination.STOCK -> StockShellScreen(
                                                state = state,
                                                onOpenModuleStudio = viewModel::openModuleStudio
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
                                                    viewModel.uploadPettyCashBill(title, amount, state.supervisorAssignedEvent?.id)
                                                },
                                                onQuickActionFeedback = viewModel::showToast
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
                                                        "petty_approvals" -> viewModel.selectBottomTab(BottomNavDestination.LEDGER)
                                                        "stock_clash" -> viewModel.selectBottomTab(BottomNavDestination.STOCK)
                                                        else -> viewModel.showToast("Return deadline reminders previewed in Group 4")
                                                    }
                                                }
                                            )
                                            BottomNavDestination.EVENTS -> EventsListScreen(
                                                state = state,
                                                onOpenEvent = viewModel::openEventWorkspace
                                            )
                                            BottomNavDestination.STOCK -> StockShellScreen(
                                                state = state,
                                                onOpenModuleStudio = viewModel::openModuleStudio
                                            )
                                            BottomNavDestination.LEDGER -> LedgerShellScreen(
                                                state = state,
                                                onApprovePettyCash = viewModel::approvePettyCash
                                            )
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                FloatingGlassBottomNav(
                                    activeTab = state.activeBottomTab,
                                    strings = state.strings,
                                    isOwner = state.isOwner,
                                    onSelectTab = viewModel::selectBottomTab,
                                    onFabClick = { viewModel.openCreateEventSheet(null) }
                                )
                            }
                        }
                    }

                    AppScreen.EVENT_WORKSPACE -> {
                        val event = state.selectedEvent ?: state.events.firstOrNull()
                        if (event != null) {
                            EventWorkspaceScreen(
                                event = event,
                                cateringState = cateringState,
                                cateringViewModel = cateringViewModel,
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
                            onOpenModuleStudio = viewModel::openModuleStudio,
                            onOpenRecipeStudio = { viewModel.openRecipeStudio(AppScreen.SETTINGS) },
                            onSelectUiLanguage = viewModel::setUiLanguage,
                            onSelectShareLanguage = viewModel::setShareLanguage,
                            onTriggerSync = viewModel::triggerSync,
                            onAddLibraryItem = viewModel::addMasterLibraryItem,
                            onResetLibrary = viewModel::resetMasterLibrary,
                            onAddTeamMember = viewModel::addTeamMember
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
                    onSave = viewModel::saveOrCreateEvent,
                    onDismiss = viewModel::closeCreateEventSheet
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

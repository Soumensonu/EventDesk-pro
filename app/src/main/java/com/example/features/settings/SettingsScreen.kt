package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.sync.SyncTransportType
import com.example.core.types.AppRole
import com.example.core.update.AppUpdateChecker
import com.example.features.workspace.EventDeskUiState
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.StatusSapphire

private enum class SettingsSubPanel {
    WORKSPACE_ROLES,
    LANGUAGES_APPEARANCE,
    DIRECTORIES_RECIPES,
    SYNC_BACKUP,
    REPORTS_DATA,
    UPDATES_ABOUT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: EventDeskUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit = {},
    onOpenWorkspaceSwitcher: () -> Unit = {},
    onOpenModuleStudio: () -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onSelectUiLanguage: (AppLanguage) -> Unit,
    onSelectShareLanguage: (AppLanguage) -> Unit,
    onTriggerSync: (SyncTransportType) -> Unit,
    onAddLibraryItem: (String, String, String, String) -> Unit,
    onResetLibrary: () -> Unit,
    onResetDefaultRecipes: () -> Unit = {},
    onAddTeamMember: (String, AppRole, String, Boolean, String?) -> Unit,
    onOpenSyncHub: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
    onOpenVendors: () -> Unit = {},
    onOpenClients: () -> Unit = {},
    onOpenReportsCenter: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
    onReopenGuide: () -> Unit = {},
    aiReady: Boolean = false,
    isCheckingUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    activeEventsCount: Int = state.events.size,
    stockItemsCount: Int = 0,
    vendorsCount: Int = 0,
    clientsCount: Int = 0,
    recipesCount: Int = 0
) {
    val tokens = EventDeskTokens.current
    var activeSubPanel by remember { mutableStateOf<SettingsSubPanel?>(null) }
    var showLibraryDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }

    when (activeSubPanel) {
        SettingsSubPanel.WORKSPACE_ROLES -> {
            WorkspaceRolesPanel(
                state = state,
                onBack = { activeSubPanel = null },
                onOpenWorkspaceSwitcher = onOpenWorkspaceSwitcher,
                onTogglePrivacyDefault = onTogglePrivacy,
                onOpenTeamManager = { showTeamDialog = true }
            )
        }

        SettingsSubPanel.LANGUAGES_APPEARANCE -> {
            LanguagesAppearancePanel(
                state = state,
                onBack = { activeSubPanel = null },
                onToggleTheme = onToggleTheme,
                onSelectUiLanguage = onSelectUiLanguage,
                onSelectShareLanguage = onSelectShareLanguage
            )
        }

        SettingsSubPanel.DIRECTORIES_RECIPES -> {
            DirectoriesRecipesPanel(
                state = state,
                recipesCount = recipesCount,
                vendorsCount = vendorsCount,
                clientsCount = clientsCount,
                onBack = { activeSubPanel = null },
                onOpenClients = onOpenClients,
                onOpenVendors = onOpenVendors,
                onOpenMaintenance = onOpenMaintenance,
                onOpenRecipeStudio = onOpenRecipeStudio,
                onOpenMasterLibrary = { showLibraryDialog = true }
            )
        }

        SettingsSubPanel.SYNC_BACKUP -> {
            SyncBackupPanel(
                state = state,
                onBack = { activeSubPanel = null },
                onTriggerSync = onTriggerSync,
                onOpenSyncHub = onOpenSyncHub
            )
        }

        SettingsSubPanel.REPORTS_DATA -> {
            ReportsDataPanel(
                onBack = { activeSubPanel = null },
                onOpenReportsCenter = onOpenReportsCenter,
                onResetMasterLibrary = onResetLibrary,
                onResetDefaultRecipes = onResetDefaultRecipes
            )
        }

        SettingsSubPanel.UPDATES_ABOUT -> {
            UpdatesAboutPanel(
                isCheckingUpdates = isCheckingUpdates,
                onBack = { activeSubPanel = null },
                onCheckForUpdates = onCheckForUpdates
            )
        }

        null -> {
            BackHandler { onBack() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.backgroundBrush)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("settings_screen")
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.strings.settings, style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                        Text("Control Panel • Hybrid Local + Online", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Profile Card
                    item {
                        GlassCard(
                            cornerRadius = 22.dp,
                            strong = true,
                            goldBorder = true,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.testTag("settings_profile_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_app_icon_ed_1798098749671),
                                    contentDescription = "EventDesk Pro",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "EventDesk Pro",
                                        style = EventDeskTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "Business ID: ${state.activeWorkspaceCode}",
                                        style = EventDeskTypography.labelMedium,
                                        color = tokens.goldText
                                    )
                                }
                                StatusPill(
                                    label = if (state.isOwner) "Owner" else state.activeRole.title,
                                    color = if (state.isOwner) tokens.goldAccent else StatusSapphire,
                                    dotVisible = true
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(label = "$activeEventsCount Events", color = StatusEmerald, dotVisible = false)
                                StatusPill(label = "$stockItemsCount Stock Items", color = StatusSapphire, dotVisible = false)
                                StatusPill(label = "$vendorsCount Vendors", color = StatusAmber, dotVisible = false)
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenWorkspaceSwitcher,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_switch_role_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Switch Role", color = tokens.goldText, style = EventDeskTypography.labelLarge, maxLines = 1)
                                }
                                GoldPrimaryButton(
                                    text = "Team Sub-IDs",
                                    onClick = { showTeamDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_team_manager_button"),
                                    leadingContent = {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                                    }
                                )
                            }
                        }
                    }

                    // 1. Workspace & Roles
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.AdminPanelSettings,
                            iconTint = StatusSapphire,
                            title = "Workspace & Roles",
                            subtitle = "Master ID, Supervisor Sub-IDs, Privacy Eye defaults & role previews",
                            badgeLabel = if (state.isOwner) "${state.teamMembers.size} Sub-IDs" else "Supervisor",
                            badgeColor = StatusSapphire,
                            testTag = "settings_hub_workspace_roles",
                            onClick = { activeSubPanel = SettingsSubPanel.WORKSPACE_ROLES }
                        )
                    }

                    // 2. Languages & Appearance
                    item {
                        val langBadge = "${state.prefs.uiLanguage.code.uppercase()} • ${if (state.prefs.isDarkTheme) "Dark" else "Light"}"
                        SettingsHubRowCard(
                            icon = Icons.Rounded.Language,
                            iconTint = tokens.goldText,
                            title = "Languages & Appearance",
                            subtitle = "Banquet Dark / Daylight Glass theme, UI & WhatsApp share languages",
                            badgeLabel = langBadge,
                            badgeColor = tokens.goldAccent,
                            testTag = "settings_hub_languages",
                            onClick = { activeSubPanel = SettingsSubPanel.LANGUAGES_APPEARANCE }
                        )
                    }

                    // 3. Active Services & Modules
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.Tune,
                            iconTint = StatusEmerald,
                            title = "Active Services & Modules",
                            subtitle = "Turn optional business services ON or OFF cleanly",
                            badgeLabel = "${state.enabledGlobalModules.size}/10 ON",
                            badgeColor = StatusEmerald,
                            testTag = "settings_module_studio_card",
                            onClick = onOpenModuleStudio
                        )
                    }

                    // 4. Directories, Recipes & Library
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.MenuBook,
                            iconTint = StatusAmber,
                            title = "Directories, Recipes & Library",
                            subtitle = "Clients, vendors, maintenance, Recipe Studio & templates library",
                            badgeLabel = "$recipesCount Recipes",
                            badgeColor = StatusAmber,
                            testTag = "settings_hub_directories",
                            onClick = { activeSubPanel = SettingsSubPanel.DIRECTORIES_RECIPES }
                        )
                    }

                    // 5. Team Sync & Cloud Backup
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.Sync,
                            iconTint = StatusEmerald,
                            title = "Team Sync & Cloud Backup",
                            subtitle = "WhatsApp packs, Local Wi-Fi QR, Google Drive & encrypted backup",
                            badgeLabel = if (state.pendingOutboxCount > 0) "${state.pendingOutboxCount} Pending" else "Server-Free",
                            badgeColor = if (state.pendingOutboxCount > 0) StatusAmber else StatusEmerald,
                            testTag = "sync_hub_card",
                            onClick = { activeSubPanel = SettingsSubPanel.SYNC_BACKUP }
                        )
                    }

                    // 6. Reports & Data Management (Owner Only)
                    if (state.isOwner) {
                        item {
                            SettingsHubRowCard(
                                icon = Icons.Rounded.Assessment,
                                iconTint = tokens.goldText,
                                title = "Reports & Data Management",
                                subtitle = "Reports Center, PDF exports & safe template reset controls",
                                badgeLabel = "Owner Only",
                                badgeColor = tokens.goldAccent,
                                testTag = "settings_hub_reports_data",
                                onClick = { activeSubPanel = SettingsSubPanel.REPORTS_DATA }
                            )
                        }
                    }

                    // AI Assistant
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = tokens.goldText,
                            title = "AI Assistant",
                            subtitle = "Encrypted API key, dynamic model loader & response language",
                            badgeLabel = if (aiReady) "READY" else "SETUP",
                            badgeColor = if (aiReady) StatusEmerald else StatusAmber,
                            testTag = "settings_hub_ai_assistant",
                            onClick = onOpenAiSettings
                        )
                    }

                    // 7. Help & Guide
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = StatusEmerald,
                            title = "Help & Guide",
                            subtitle = "Show the 3-step Quick Start Guide on your home dashboard",
                            badgeLabel = "GUIDE",
                            badgeColor = StatusEmerald,
                            testTag = "settings_hub_help_guide",
                            onClick = onReopenGuide
                        )
                    }

                    // 8. App Updates & About
                    item {
                        SettingsHubRowCard(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = StatusSapphire,
                            title = "App Updates & About",
                            subtitle = "Installed version, updates & Hybrid Local + Online overview",
                            badgeLabel = AppUpdateChecker.currentVersionDisplay,
                            badgeColor = StatusSapphire,
                            testTag = "settings_hub_updates_about",
                            onClick = { activeSubPanel = SettingsSubPanel.UPDATES_ABOUT }
                        )
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showLibraryDialog) {
        MasterLibraryDialog(
            state = state,
            onAdd = onAddLibraryItem,
            onReset = onResetLibrary,
            onDismiss = { showLibraryDialog = false }
        )
    }

    if (showTeamDialog) {
        TeamSubIdManagerDialog(
            state = state,
            onAddMember = onAddTeamMember,
            onDismiss = { showTeamDialog = false }
        )
    }
}

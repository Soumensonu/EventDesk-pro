package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.i18n.AppLanguage
import com.example.core.sync.CloudConfig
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
import androidx.compose.material3.OutlinedButton
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.StatusSapphire

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: EventDeskUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenModuleStudio: () -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onSelectUiLanguage: (AppLanguage) -> Unit,
    onSelectShareLanguage: (AppLanguage) -> Unit,
    onTriggerSync: (SyncTransportType) -> Unit,
    onAddLibraryItem: (String, String, String, String) -> Unit,
    onResetLibrary: () -> Unit,
    onAddTeamMember: (String, AppRole, String, Boolean, String?) -> Unit,
    onOpenSyncHub: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
    onOpenClients: () -> Unit = {},
    onOpenReportsCenter: () -> Unit = {},
    isCheckingUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {}
) {
    val tokens = EventDeskTokens.current
    var showLibraryDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }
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
                Text("Business ID: ${state.activeWorkspaceCode} • Offline-First OS", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Tier 1 Business Module Studio entry
            item {
                GlassCard(
                    cornerRadius = 18.dp,
                    strong = true,
                    onClick = onOpenModuleStudio,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("settings_module_studio_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.goldAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.goldText)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Business Module Studio", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                            Text("${state.enabledGlobalModules.size}/10 modules enabled globally", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = tokens.goldAccent)
                    }
                }
            }

            // 2. Dual Theme Mode
            item {
                GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.prefs.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = tokens.goldText
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.prefs.isDarkTheme) "Banquet Dark Glass" else "Outdoor Daylight Glass",
                                style = EventDeskTypography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Text("Switch for bright outdoor sunlight legibility", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Switch(
                            checked = state.prefs.isDarkTheme,
                            onCheckedChange = { onToggleTheme() },
                            colors = SwitchDefaults.colors(checkedThumbColor = tokens.bgTop, checkedTrackColor = tokens.goldAccent)
                        )
                    }
                }
            }

            // 3. 8-Language Pan-India Engine (UI + Document/WhatsApp Share)
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = tokens.goldText)
                        Spacer(Modifier.width(8.dp))
                        Text("Pan-India 8-Language Engine", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    EventDeskDropdownField(
                        label = "App UI Language",
                        selectedText = "${state.prefs.uiLanguage.nativeName} (${state.prefs.uiLanguage.englishName})",
                        options = AppLanguage.entries,
                        optionLabel = { "${it.nativeName} (${it.englishName})" },
                        onSelect = onSelectUiLanguage,
                        testTag = "ui_language_dropdown"
                    )
                    Spacer(Modifier.height(12.dp))
                    EventDeskDropdownField(
                        label = "Document & WhatsApp Share Language",
                        selectedText = "${state.prefs.shareLanguage.nativeName} (${state.prefs.shareLanguage.englishName})",
                        options = AppLanguage.entries,
                        optionLabel = { "${it.nativeName} (${it.englishName})" },
                        onSelect = onSelectShareLanguage,
                        testTag = "share_language_dropdown"
                    )
                }
            }

            // 4. Master Library & Team Sub-ID Manager
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_master_library_button"),
                        cornerRadius = 18.dp,
                        onClick = { showLibraryDialog = true },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = tokens.goldText)
                        Spacer(Modifier.height(8.dp))
                        Text("Master Library", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text("${state.masterLibrary.size} editable templates", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_team_manager_button"),
                        cornerRadius = 18.dp,
                        onClick = { showTeamDialog = true },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = StatusSapphire)
                        Spacer(Modifier.height(8.dp))
                        Text("Team Sub-IDs", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text("${state.teamMembers.size} issued codes", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_recipe_studio_card"),
                    cornerRadius = 18.dp,
                    goldBorder = true,
                    onClick = onOpenRecipeStudio,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = tokens.goldText)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Editable Recipe Studio", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("Pan-India dishes, base guest counts & ingredients", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = tokens.goldAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_maintenance_card"),
                    cornerRadius = 18.dp,
                    onClick = onOpenMaintenance,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = StatusAmber)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance & Vehicle Expiry", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("Servicing, repairs, auto stock locks & Insurance/PUC reminders", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = tokens.goldAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(
                        modifier = Modifier.weight(1f).testTag("settings_clients_card"),
                        cornerRadius = 18.dp,
                        onClick = onOpenClients,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(Icons.Rounded.People, contentDescription = null, tint = StatusEmerald)
                        Spacer(Modifier.height(8.dp))
                        Text("Clients CRM", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text("Directory & notes", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                    if (state.isOwner) {
                        GlassCard(
                            modifier = Modifier.weight(1f).testTag("settings_reports_card"),
                            cornerRadius = 18.dp,
                            onClick = onOpenReportsCenter,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = tokens.goldText)
                            Spacer(Modifier.height(8.dp))
                            Text("Reports Center", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("PDF & WhatsApp", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                    }
                }
            }

            // 5. Live Triple-Mode Sync Hub (3 server-free + dormant cloud stub)
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    strong = true,
                    onClick = onOpenSyncHub,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("sync_hub_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.goldText)
                            Spacer(Modifier.width(8.dp))
                            Text("Team Sync & Backup", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                        }
                        StatusPill(
                            label = "${state.pendingOutboxCount} PENDING",
                            color = if (state.pendingOutboxCount > 0) StatusAmber else StatusEmerald,
                            dotVisible = false
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Encrypted backup • Optional Cloud Sync (${if (CloudConfig.ENABLE_CLOUD_BACKEND) "On" else "Off"})",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                    Spacer(Modifier.height(12.dp))

                    SyncTransportType.entries.forEach { transport ->
                        val isCloudDormant = transport == SyncTransportType.CLOUD_DATABASE && !CloudConfig.ENABLE_CLOUD_BACKEND
                        Surface(
                            onClick = {
                                if (isCloudDormant) onTriggerSync(transport) else onOpenSyncHub()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(
                                1.dp,
                                if (isCloudDormant) tokens.subtleBorder else tokens.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (transport) {
                                        SyncTransportType.LOCAL_WIFI -> Icons.Rounded.Wifi
                                        SyncTransportType.CLOUD_DATABASE -> Icons.Rounded.CloudOff
                                        else -> Icons.Rounded.Sync
                                    },
                                    contentDescription = null,
                                    tint = if (isCloudDormant) tokens.textMuted else StatusEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(transport.title, style = EventDeskTypography.titleMedium.copy(fontSize = 13.sp), color = tokens.textPrimary)
                                    Text(transport.subtitle, style = EventDeskTypography.labelMedium.copy(fontSize = 10.sp), color = tokens.textMuted)
                                }
                                StatusPill(
                                    label = transport.badge,
                                    color = if (isCloudDormant) tokens.textMuted else StatusEmerald,
                                    dotVisible = false
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenSyncHub,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("Export / Share .evtsync", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.goldText, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSyncHub,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("Import .evtsync File", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.goldText, maxLines = 1)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenSyncHub,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("Start Local Wi-Fi QR Server", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSyncHub,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("Full Encrypted Backup", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenSyncHub,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Text("Personal Google Drive Settings", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = "Open Team Sync & Backup Hub",
                        onClick = onOpenSyncHub,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_live_sync_hub_button"),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = Color(0xFF0B0F1A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            // App Updates (GitHub Releases OTA)
            item {
                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = false,
                    onClick = { if (!isCheckingUpdates) onCheckForUpdates() },
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("settings_check_updates_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.goldAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCheckingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = tokens.goldText
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "Check for updates",
                                    tint = tokens.goldText
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Check for Updates",
                                style = EventDeskTypography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = if (isCheckingUpdates) {
                                    "Checking latest release…"
                                } else {
                                    "Current version: ${AppUpdateChecker.currentVersionDisplay}"
                                },
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted
                            )
                        }
                        StatusPill(
                            label = AppUpdateChecker.currentVersionDisplay,
                            color = tokens.goldAccent,
                            dotVisible = false
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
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

@Composable
private fun MasterLibraryDialog(
    state: EventDeskUiState,
    onAdd: (String, String, String, String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("CHECKLIST") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Editable Master Library", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                TextButton(onClick = onReset) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = StatusAmber)
                }
            }
            Text("Customizable templates for categories, presets & checklists.", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(state.masterLibrary, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(item.subtitle, style = EventDeskTypography.labelMedium, color = tokens.textMuted, maxLines = 1)
                        }
                        StatusPill(label = item.type, color = tokens.goldAccent, dotVisible = false)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("CHECKLIST", "CATEGORY").forEach { t ->
                    val chosen = selectedType == t
                    Surface(
                        onClick = { selectedType = t },
                        shape = RoundedCornerShape(50),
                        color = if (chosen) tokens.goldAccent else tokens.chipFill,
                        border = BorderStroke(1.dp, if (chosen) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (t == "CHECKLIST") "Checklist Template" else "Event Category",
                            style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (chosen) Color(0xFF0B0F1A) else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (selectedType == "CHECKLIST") "Checklist Task Title" else "New Category Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text(if (selectedType == "CHECKLIST") "Timing / Dependency note" else "Short description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Add to Master Library",
                enabled = name.isNotBlank(),
                onClick = {
                    val modules = if (selectedType == "CHECKLIST") "RITUALS_CHECKLISTS" else "CATERING,DECOR_FLORALS,LIGHTING_SOUND"
                    onAdd(selectedType, name, subtitle, modules)
                    name = ""
                    subtitle = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TeamSubIdManagerDialog(
    state: EventDeskUiState,
    onAddMember: (String, AppRole, String, Boolean, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var isTemp by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Text("Team Sub-ID Manager", style = EventDeskTypography.titleLarge, color = tokens.goldText)
            Spacer(Modifier.height(8.dp))
            state.teamMembers.forEach { member ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text("${member.accessCode} • ${member.role.title}", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                    StatusPill(
                        label = member.expiresInLabel,
                        color = if (member.isTemporary) StatusAmber else StatusEmerald,
                        dotVisible = false
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Supervisor Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("48h Temporary Event Code", style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)
                Switch(checked = isTemp, onCheckedChange = { isTemp = it })
            }
            Spacer(Modifier.height(8.dp))
            GoldPrimaryButton(
                text = if (isTemp) "Issue 48h Temp Code" else "Issue Permanent Sub-ID",
                enabled = name.isNotBlank(),
                onClick = {
                    onAddMember(
                        name,
                        if (isTemp) AppRole.LOGISTICS_SUPERVISOR else AppRole.KITCHEN_SUPERVISOR,
                        phone,
                        isTemp,
                        state.events.firstOrNull()?.id
                    )
                    name = ""
                    phone = ""
                },
                modifier = Modifier.fillMaxWidth(),
                leadingContent = {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                }
            )
        }
    }
}

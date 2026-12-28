package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.sync.CloudConfig
import com.example.core.sync.SyncTransportType
import com.example.core.types.AppRole
import com.example.core.update.AppUpdateChecker
import com.example.features.workspace.EventDeskUiState
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.StatusSapphire

@Composable
internal fun SettingsHubRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeLabel: String,
    badgeColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    GlassCard(
        cornerRadius = 18.dp,
        goldBorder = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusPill(
                        label = badgeLabel,
                        color = badgeColor,
                        dotVisible = false
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.goldAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSubPanelScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = EventDeskTokens.current
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("${testTag}_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = tokens.textPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = EventDeskTypography.headlineMedium, color = tokens.goldText)
                Text(subtitle, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun WorkspaceRolesPanel(
    state: EventDeskUiState,
    onBack: () -> Unit,
    onOpenWorkspaceSwitcher: () -> Unit,
    onTogglePrivacyDefault: () -> Unit,
    onOpenTeamManager: () -> Unit
) {
    val tokens = EventDeskTokens.current
    SettingsSubPanelScaffold(
        title = "Workspace & Roles",
        subtitle = "Master ID, staff access codes & privacy",
        onBack = onBack,
        testTag = "panel_workspace_roles"
    ) {
        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Master Business ID", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    Spacer(Modifier.height(2.dp))
                    Text(state.activeWorkspaceCode, style = EventDeskTypography.headlineMedium, color = tokens.goldText)
                    Text("Active Role: ${state.activeRole.title}", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                }
                StatusPill(
                    label = if (state.isOwner) "Owner" else "Supervisor",
                    color = if (state.isOwner) tokens.goldAccent else StatusSapphire,
                    dotVisible = true
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenWorkspaceSwitcher,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Switch Active Role / Preview View", color = tokens.goldText, style = EventDeskTypography.labelLarge)
            }
        }

        if (state.isOwner) {
            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.prefs.privacyMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = StatusAmber
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy Eye Masking", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text(
                            text = if (state.prefs.privacyMasked) "Currency amounts are currently hidden" else "Currency amounts are currently visible",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                    Switch(
                        checked = state.prefs.privacyMasked,
                        onCheckedChange = { onTogglePrivacyDefault() },
                        colors = SwitchDefaults.colors(checkedThumbColor = tokens.bgTop, checkedTrackColor = StatusAmber)
                    )
                }
            }
        }

        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = StatusSapphire)
                    Spacer(Modifier.width(8.dp))
                    Text("Team Access Sub-IDs", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }
                StatusPill(label = "${state.teamMembers.size} Issued", color = StatusSapphire, dotVisible = false)
            }
            Spacer(Modifier.height(10.dp))
            state.teamMembers.forEach { member ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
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
            if (state.isOwner) {
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "Manage / Issue Sub-IDs",
                    onClick = onOpenTeamManager,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun LanguagesAppearancePanel(
    state: EventDeskUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectUiLanguage: (AppLanguage) -> Unit,
    onSelectShareLanguage: (AppLanguage) -> Unit
) {
    val tokens = EventDeskTokens.current
    SettingsSubPanelScaffold(
        title = "Languages & Appearance",
        subtitle = "Banquet Dark / Outdoor Daylight & 8 languages",
        onBack = onBack,
        testTag = "panel_languages_appearance"
    ) {
        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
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

        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = tokens.goldText)
                Spacer(Modifier.width(8.dp))
                Text("Pan-India 8-Language Engine", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
            EventDeskDropdownField(
                label = "Device App UI Language",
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
}

@Composable
internal fun DirectoriesRecipesPanel(
    state: EventDeskUiState,
    recipesCount: Int,
    vendorsCount: Int,
    clientsCount: Int,
    onBack: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenVendors: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onOpenMasterLibrary: () -> Unit
) {
    val tokens = EventDeskTokens.current
    SettingsSubPanelScaffold(
        title = "Directories, Recipes & Library",
        subtitle = "Clients, vendors, servicing & templates",
        onBack = onBack,
        testTag = "panel_directories_recipes"
    ) {
        SettingsHubRowCard(
            icon = Icons.Rounded.People,
            iconTint = StatusEmerald,
            title = "Client Directory",
            subtitle = "Client profiles, event history & preferences",
            badgeLabel = "$clientsCount Saved",
            badgeColor = StatusEmerald,
            testTag = "shortcut_clients",
            onClick = onOpenClients
        )
        SettingsHubRowCard(
            icon = Icons.Rounded.Storefront,
            iconTint = StatusSapphire,
            title = "Vendor Directory",
            subtitle = "Partner profiles, rate history & fault logs",
            badgeLabel = "$vendorsCount Partners",
            badgeColor = StatusSapphire,
            testTag = "shortcut_vendors",
            onClick = onOpenVendors
        )
        SettingsHubRowCard(
            icon = Icons.Rounded.Build,
            iconTint = StatusAmber,
            title = "Maintenance & Service",
            subtitle = "Repairs, welding, servicing & vehicle expiry",
            badgeLabel = "Service Log",
            badgeColor = StatusAmber,
            testTag = "shortcut_maintenance",
            onClick = onOpenMaintenance
        )
        SettingsHubRowCard(
            icon = Icons.Rounded.MenuBook,
            iconTint = tokens.goldText,
            title = "Recipe Studio",
            subtitle = "Pan-India dishes, base quantities & custom regions",
            badgeLabel = "$recipesCount Recipes",
            badgeColor = tokens.goldAccent,
            testTag = "shortcut_recipes",
            onClick = onOpenRecipeStudio
        )
        SettingsHubRowCard(
            icon = Icons.Rounded.LibraryBooks,
            iconTint = tokens.goldText,
            title = "Master Templates Library",
            subtitle = "Editable event categories & checklist templates",
            badgeLabel = "${state.masterLibrary.size} Items",
            badgeColor = tokens.goldAccent,
            testTag = "shortcut_master_library",
            onClick = onOpenMasterLibrary
        )
    }
}

@Composable
internal fun SyncBackupPanel(
    state: EventDeskUiState,
    onBack: () -> Unit,
    onTriggerSync: (SyncTransportType) -> Unit,
    onOpenSyncHub: () -> Unit
) {
    val tokens = EventDeskTokens.current
    SettingsSubPanelScaffold(
        title = "Team Sync & Cloud Backup",
        subtitle = "Encrypted packs, local QR & personal Drive backup",
        onBack = onBack,
        testTag = "panel_sync_backup"
    ) {
        GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.goldText)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Status", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }
                StatusPill(
                    label = if (state.pendingOutboxCount > 0) "${state.pendingOutboxCount} Pending" else "Server-Free",
                    color = if (state.pendingOutboxCount > 0) StatusAmber else StatusEmerald,
                    dotVisible = false
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "End-to-end encrypted backup • Optional Cloud Sync (${if (CloudConfig.ENABLE_CLOUD_BACKEND) "On" else "Off"})",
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
                            Text(transport.subtitle, style = EventDeskTypography.labelMedium.copy(fontSize = 10.5.sp), color = tokens.textMuted)
                        }
                        StatusPill(
                            label = transport.badge,
                            color = if (isCloudDormant) tokens.textMuted else StatusEmerald,
                            dotVisible = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Open Team Sync & Backup Hub",
                onClick = onOpenSyncHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_live_sync_hub_button"),
                leadingContent = {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                }
            )
        }

        GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Backup Actions", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenSyncHub,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text("WhatsApp .evtsync", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.goldText, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenSyncHub,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text("Local Wi-Fi QR", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onOpenSyncHub,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Text("Personal Google Drive & Full Backup", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                }
            }
        }
    }
}

@Composable
internal fun ReportsDataPanel(
    onBack: () -> Unit,
    onOpenReportsCenter: () -> Unit,
    onResetMasterLibrary: () -> Unit,
    onResetDefaultRecipes: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var pendingResetTarget by remember { mutableStateOf<String?>(null) }
    var showSecondConfirm by remember { mutableStateOf(false) }

    SettingsSubPanelScaffold(
        title = "Reports & Data Management",
        subtitle = "Owner-only exports & safe template resets",
        onBack = onBack,
        testTag = "panel_reports_data"
    ) {
        SettingsHubRowCard(
            icon = Icons.Rounded.Assessment,
            iconTint = tokens.goldText,
            title = "Reports Center",
            subtitle = "Profit & Loss, Udhaari, Stock ROI, Maintenance & PDF/WhatsApp export",
            badgeLabel = "Owner Only",
            badgeColor = tokens.goldAccent,
            testTag = "reports_panel_open_center",
            onClick = onOpenReportsCenter
        )

        GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = StatusAmber)
                Spacer(Modifier.width(8.dp))
                Text("Safe Template Reset Controls", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Your events, client records, invoices, stock counts, and ledgers are never deleted by these resets.",
                style = EventDeskTypography.labelMedium,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    pendingResetTarget = "LIBRARY"
                    showSecondConfirm = false
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset Master Templates Library", color = StatusAmber, style = EventDeskTypography.labelLarge)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    pendingResetTarget = "RECIPES"
                    showSecondConfirm = false
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restore Default Pan-India Recipes", color = StatusAmber, style = EventDeskTypography.labelLarge)
            }
        }
    }

    if (pendingResetTarget != null && !showSecondConfirm) {
        val label = if (pendingResetTarget == "LIBRARY") "Master Templates Library" else "Default Pan-India Recipes"
        AlertDialog(
            onDismissRequest = { pendingResetTarget = null },
            title = { Text("Reset $label?") },
            text = { Text("This restores the starter $label. Your events, ledgers, and client records will stay safe. Continue to final confirmation?") },
            confirmButton = {
                TextButton(onClick = { showSecondConfirm = true }) {
                    Text("Continue", color = StatusAmber, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (pendingResetTarget != null && showSecondConfirm) {
        val label = if (pendingResetTarget == "LIBRARY") "Master Templates Library" else "Default Pan-India Recipes"
        AlertDialog(
            onDismissRequest = {
                pendingResetTarget = null
                showSecondConfirm = false
            },
            title = { Text("Final Confirmation") },
            text = { Text("Please confirm you want to restore $label back to defaults now.") },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingResetTarget == "LIBRARY") {
                        onResetMasterLibrary()
                    } else {
                        onResetDefaultRecipes()
                    }
                    pendingResetTarget = null
                    showSecondConfirm = false
                }) {
                    Text("Confirm Reset", color = StatusCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingResetTarget = null
                    showSecondConfirm = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
internal fun UpdatesAboutPanel(
    isCheckingUpdates: Boolean,
    onBack: () -> Unit,
    onCheckForUpdates: () -> Unit
) {
    val tokens = EventDeskTokens.current
    SettingsSubPanelScaffold(
        title = "App Updates & About",
        subtitle = "Version info, updates & hybrid privacy",
        onBack = onBack,
        testTag = "panel_updates_about"
    ) {
        GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Text("EventDesk Pro", style = EventDeskTypography.headlineMedium, color = tokens.textPrimary)
                    Text("EVENT MANAGEMENT OS", style = EventDeskTypography.labelSmall.copy(letterSpacing = 1.2.sp), color = tokens.goldText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Installed: ${AppUpdateChecker.currentVersionDisplay} (Build ${BuildConfig.VERSION_CODE})",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            GoldPrimaryButton(
                text = if (isCheckingUpdates) "Checking for Updates…" else "Check for Updates",
                enabled = !isCheckingUpdates,
                onClick = onCheckForUpdates,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_check_updates_card"),
                leadingContent = {
                    if (isCheckingUpdates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF0B0F1A)
                        )
                    } else {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                    }
                }
            )
        }

        GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusEmerald)
                Spacer(Modifier.width(8.dp))
                Text("Hybrid Local + Online", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your events, ledgers, recipes, stock counts, and client records are saved locally on your device so everything works even without internet. When online, AI Assistant, Cloud Sync, and App Updates connect seamlessly.",
                style = EventDeskTypography.bodyMedium,
                color = tokens.textPrimary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(label = "Local Ready", color = StatusEmerald, dotVisible = false)
                StatusPill(label = "Online AI & Sync", color = StatusSapphire, dotVisible = false)
                StatusPill(label = "Privacy Eye", color = tokens.goldAccent, dotVisible = false)
            }
        }
    }
}

@Composable
internal fun MasterLibraryDialog(
    state: EventDeskUiState,
    onAdd: (String, String, String, String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("CHECKLIST") }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val requestClose = {
        if (name.isNotBlank() || subtitle.isNotBlank()) showDiscardDialog = true else onDismiss()
    }

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Master Templates", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onReset) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = StatusAmber)
                    }
                    IconButton(onClick = requestClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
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

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard unsaved entry?") },
            text = { Text("You have unsaved text in the new template form.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDismiss()
                }) { Text("Discard", color = StatusCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            }
        )
    }
}

@Composable
internal fun TeamSubIdManagerDialog(
    state: EventDeskUiState,
    onAddMember: (String, AppRole, String, Boolean, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var isTemp by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val requestClose = {
        if (name.isNotBlank() || phone.isNotBlank()) showDiscardDialog = true else onDismiss()
    }

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Team Sub-ID Manager", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                IconButton(onClick = requestClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }
            Spacer(Modifier.height(6.dp))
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

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard unsaved Sub-ID?") },
            text = { Text("You have unsaved details for a new team access code.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDismiss()
                }) { Text("Discard", color = StatusCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            }
        )
    }
}

package com.example.features.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald

enum class DrawerDestination {
    CONTROL_ROOM,
    EVENTS,
    LEADS_QUOTES,
    TEAM_PLANNING,
    RECIPE_STUDIO,
    GODOWN_STOCK,
    MAINTENANCE_SERVICE,
    CLIENT_DIRECTORY,
    VENDOR_DIRECTORY,
    LEDGER_APPROVALS,
    REPORTS_CENTER,
    AI_ASSISTANT,
    TEAM_SYNC_BACKUP,
    ACTIVE_SERVICES,
    SETTINGS
}

private data class DrawerNavItemData(
    val destination: DrawerDestination,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val ownerOnly: Boolean = false,
    val badgeCount: Int = 0,
    val pillLabel: String? = null,
    val pillColor: Color? = null,
    val testTag: String
)

@Composable
fun EventDeskDrawerSheet(
    activeDestination: DrawerDestination,
    workspaceCode: String,
    activeEventsCount: Int,
    clientDues: Long,
    pendingApprovalsCount: Int,
    vehicleExpiryAlertsCount: Int,
    pendingSyncCount: Int,
    overdueFollowUpsCount: Int = 0,
    isOwner: Boolean,
    privacyMasked: Boolean,
    isDarkTheme: Boolean,
    isOnline: Boolean = false,
    aiReady: Boolean = false,
    onSelectDestination: (DrawerDestination) -> Unit,
    onCreateNewEvent: () -> Unit,
    onToggleTheme: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val tokens = EventDeskTokens.current

    // 1. EVENTS & PLANNING
    val eventsPlanningItems = listOf(
        DrawerNavItemData(
            destination = DrawerDestination.CONTROL_ROOM,
            label = "Control Room",
            subtitle = "Everything at a glance",
            icon = Icons.Rounded.Home,
            testTag = "drawer_control_room"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.EVENTS,
            label = "Events",
            subtitle = "Ongoing, upcoming & completed",
            icon = Icons.Rounded.CalendarMonth,
            badgeCount = activeEventsCount,
            testTag = "drawer_events"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.LEADS_QUOTES,
            label = "Leads & Quotes",
            subtitle = "Inquiries, 3-tier quotes & follow-ups",
            icon = Icons.Rounded.RequestQuote,
            badgeCount = overdueFollowUpsCount,
            testTag = "drawer_leads_quotes"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.TEAM_PLANNING,
            label = "Team Planning",
            subtitle = "Crew roster, shifts & duty sheets",
            icon = Icons.Rounded.Groups,
            testTag = "drawer_team_planning"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.RECIPE_STUDIO,
            label = "Recipe Studio",
            subtitle = "Pan-India dishes & custom regions",
            icon = Icons.Rounded.MenuBook,
            testTag = "drawer_recipes"
        )
    )

    // 2. GODOWN & ASSETS
    val godownAssetItems = listOf(
        DrawerNavItemData(
            destination = DrawerDestination.GODOWN_STOCK,
            label = "Godown & Stock",
            subtitle = "Reusable Items, Disposable / Fuel & Rates",
            icon = Icons.Rounded.Inventory2,
            testTag = "drawer_stock"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.MAINTENANCE_SERVICE,
            label = "Maintenance & Repairs",
            subtitle = "Repairs, servicing & vehicle expiry",
            icon = Icons.Rounded.Build,
            badgeCount = vehicleExpiryAlertsCount,
            testTag = "drawer_maintenance"
        )
    )

    // 3. PEOPLE & ACCOUNTS (Owner Only for Money)
    val peopleAccountItems = buildList {
        add(
            DrawerNavItemData(
                destination = DrawerDestination.CLIENT_DIRECTORY,
                label = "Client Directory",
                subtitle = "Profiles, past events & notes",
                icon = Icons.Rounded.People,
                testTag = "drawer_clients"
            )
        )
        add(
            DrawerNavItemData(
                destination = DrawerDestination.VENDOR_DIRECTORY,
                label = "Vendor Directory",
                subtitle = "Profiles, rate history & fault logs",
                icon = Icons.Rounded.Storefront,
                testTag = "drawer_vendors"
            )
        )
        if (isOwner) {
            add(
                DrawerNavItemData(
                    destination = DrawerDestination.LEDGER_APPROVALS,
                    label = "Ledger & Approvals",
                    subtitle = "Petty cash, Udhaari & payments",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    ownerOnly = true,
                    badgeCount = pendingApprovalsCount,
                    testTag = "drawer_ledger"
                )
            )
            add(
                DrawerNavItemData(
                    destination = DrawerDestination.REPORTS_CENTER,
                    label = "Reports Center",
                    subtitle = "P&L, Udhaari, usage & PDF exports",
                    icon = Icons.Rounded.Assessment,
                    ownerOnly = true,
                    testTag = "drawer_reports"
                )
            )
        }
    }

    // 4. SYSTEM & HYBRID ONLINE
    val systemHybridItems = listOf(
        DrawerNavItemData(
            destination = DrawerDestination.AI_ASSISTANT,
            label = "AI Assistant",
            subtitle = "Ask & act across all modules",
            icon = Icons.Rounded.AutoAwesome,
            pillLabel = if (aiReady && isOnline) "ONLINE" else if (aiReady) "LOCAL" else null,
            pillColor = if (aiReady && isOnline) StatusEmerald else StatusAmber,
            testTag = "drawer_ai_assistant"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.TEAM_SYNC_BACKUP,
            label = "Team Sync & Backup",
            subtitle = "WhatsApp packs, QR & Drive backup",
            icon = Icons.Rounded.Sync,
            badgeCount = pendingSyncCount,
            testTag = "drawer_sync"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.ACTIVE_SERVICES,
            label = "Active Services",
            subtitle = "Turn business modules ON or OFF",
            icon = Icons.Rounded.Tune,
            testTag = "drawer_services"
        ),
        DrawerNavItemData(
            destination = DrawerDestination.SETTINGS,
            label = "Settings",
            subtitle = "Hybrid controls & preferences",
            icon = Icons.Rounded.Settings,
            testTag = "drawer_settings"
        )
    )

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerTonalElevation = 0.dp,
        modifier = Modifier
            .widthIn(min = 278.dp, max = 320.dp)
            .fillMaxHeight()
            .testTag("navigation_drawer_sheet")
    ) {
        Surface(
            modifier = Modifier.fillMaxHeight(),
            shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, tokens.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(tokens.backgroundBrush)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon_ed_1798098749671),
                        contentDescription = "EventDesk Pro Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EventDesk Pro",
                            style = EventDeskTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOnline) "HYBRID • ONLINE READY" else "HYBRID • LOCAL READY",
                            style = EventDeskTypography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isOnline) StatusEmerald else tokens.goldText,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier.testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close menu",
                            tint = tokens.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Primary Gold CTA Button (Owner only)
                if (isOwner) {
                    GoldPrimaryButton(
                        text = "Create New Event",
                        onClick = onCreateNewEvent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_create_event_button"),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color(0xFF0B0F1A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                }

                HorizontalDivider(color = tokens.subtleBorder)

                // Scrollable Grouped Menu
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DrawerSectionLabel("EVENTS & PLANNING")
                    eventsPlanningItems.forEach { item ->
                        DrawerNavRow(
                            item = item,
                            selected = activeDestination == item.destination,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    DrawerSectionLabel("GODOWN & ASSETS")
                    godownAssetItems.forEach { item ->
                        DrawerNavRow(
                            item = item,
                            selected = activeDestination == item.destination,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    DrawerSectionLabel(if (isOwner) "PEOPLE & ACCOUNTS" else "PEOPLE & VENDORS")
                    peopleAccountItems.forEach { item ->
                        DrawerNavRow(
                            item = item,
                            selected = activeDestination == item.destination,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    DrawerSectionLabel("SYSTEM & HYBRID ONLINE")
                    systemHybridItems.forEach { item ->
                        DrawerNavRow(
                            item = item,
                            selected = activeDestination == item.destination,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Sticky Bottom Footer Card
                GlassCard(
                    cornerRadius = 18.dp,
                    strong = true,
                    goldBorder = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (pendingSyncCount > 0) StatusAmber else StatusEmerald)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = workspaceCode,
                                    style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.goldText,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$activeEventsCount Active Event${if (activeEventsCount == 1) "" else "s"}",
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textMuted
                            )
                            if (isOwner) {
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Dues: ",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                    CurrencyText(
                                        amount = clientDues,
                                        privacyMasked = privacyMasked,
                                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (clientDues > 0L) StatusAmber else StatusEmerald
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onToggleTheme,
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.goldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_theme_toggle_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkTheme) "Switch to Outdoor Daylight Glass" else "Switch to Banquet Dark Glass",
                                    tint = tokens.goldText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(title: String) {
    val tokens = EventDeskTokens.current
    Text(
        text = title,
        style = EventDeskTypography.labelSmall.copy(
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        ),
        color = tokens.textMuted.copy(alpha = 0.85f),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerNavRow(
    item: DrawerNavItemData,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val bgColor = if (selected) tokens.goldAccent.copy(alpha = 0.18f) else Color.Transparent
    val border = if (selected) BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.45f)) else null
    val iconTint = if (selected) tokens.goldText else tokens.textMuted
    val textColor = if (selected) tokens.goldText else tokens.textPrimary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) tokens.goldAccent.copy(alpha = 0.22f)
                        else tokens.chipFill
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = EventDeskTypography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = EventDeskTypography.labelSmall.copy(fontSize = 10.sp),
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.pillLabel != null) {
                val pColor = item.pillColor ?: tokens.goldAccent
                Surface(
                    shape = RoundedCornerShape(50),
                    color = pColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, pColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = item.pillLabel,
                        style = EventDeskTypography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = pColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else if (item.badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) tokens.goldAccent else tokens.goldAccent.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = item.badgeCount.toString(),
                        style = EventDeskTypography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (selected) Color(0xFF0B0F1A) else tokens.goldText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

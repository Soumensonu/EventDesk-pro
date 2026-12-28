package com.example.features.workspace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.i18n.LocalizedStrings
import com.example.core.types.AppRole
import com.example.core.types.BottomNavDestination
import com.example.core.types.TeamMember
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSapphire

@Composable
fun FloatingGlassTopBar(
    workspaceCode: String,
    activeRole: AppRole,
    strings: LocalizedStrings,
    privacyMasked: Boolean,
    isDarkTheme: Boolean,
    pendingOutboxCount: Int,
    isOnline: Boolean = false,
    onWorkspaceClick: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenCalculator: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    val tokens = EventDeskTokens.current
    val topBarShape = RoundedCornerShape(22.dp)
    val bevelBrush = remember(tokens.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                if (tokens.isDark) Color.White.copy(alpha = 0.14f) else Color.White,
                tokens.glassBorder.copy(alpha = 0.65f),
                if (tokens.isDark) Color.White.copy(alpha = 0.04f) else tokens.subtleBorder
            )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(10.dp, topBarShape, ambientColor = tokens.shadowAmbient, spotColor = tokens.shadowSpot)
            .clip(topBarShape)
            .background(Brush.verticalGradient(listOf(tokens.cardStrongTop, tokens.cardStrongBottom)))
            .border(BorderStroke(1.dp, bevelBrush), topBarShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("open_drawer_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open navigation menu",
                    tint = tokens.goldText,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Workspace Switcher Pill
            Surface(
                onClick = onWorkspaceClick,
                shape = RoundedCornerShape(16.dp),
                color = tokens.goldAccent.copy(alpha = if (activeRole.isOwner) 0.16f else 0.22f),
                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("workspace_switcher_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activeRole.isOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Badge,
                        contentDescription = "Active workspace",
                        tint = tokens.goldText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeRole.isOwner) workspaceCode else activeRole.title,
                            color = tokens.textPrimary,
                            style = EventDeskTypography.labelLarge.copy(fontSize = 12.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when {
                                isOnline && pendingOutboxCount == 0 -> StatusEmerald
                                pendingOutboxCount > 0 -> StatusAmber
                                else -> StatusSapphire
                            }
                            val hybridLabel = when {
                                isOnline -> strings.onlineReady
                                else -> strings.offlineReady
                            }
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = hybridLabel,
                                color = if (isOnline) StatusEmerald else tokens.textMuted,
                                style = EventDeskTypography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch workspace",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (activeRole.isOwner) {
                IconButton(
                    onClick = onTogglePrivacy,
                    modifier = Modifier.testTag("privacy_eye_button")
                ) {
                    Icon(
                        imageVector = if (privacyMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (privacyMasked) "Show currency values" else "Mask currency values",
                        tint = if (privacyMasked) StatusAmber else tokens.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenCalculator,
                modifier = Modifier.testTag("quick_calc_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = "Open quick calculator",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDarkTheme) "Switch to Daylight Glass" else "Switch to Banquet Dark Glass",
                    tint = tokens.goldAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (activeRole.isOwner) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingGlassBottomNav(
    activeTab: BottomNavDestination,
    strings: LocalizedStrings,
    isOwner: Boolean,
    onSelectTab: (BottomNavDestination) -> Unit,
    onFabClick: () -> Unit,
    onMoreClick: () -> Unit = {}
) {
    val tokens = EventDeskTokens.current
    val navShape = RoundedCornerShape(26.dp)
    val bevelBrush = remember(tokens.isDark) {
        if (tokens.isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    tokens.goldAccent.copy(alpha = 0.10f),
                    Color.Transparent
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFF0F172A).copy(alpha = 0.07f),
                    Color(0xFF0F172A).copy(alpha = 0.05f)
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(12.dp, navShape, ambientColor = tokens.shadowAmbient, spotColor = tokens.shadowSpot)
                .clip(navShape)
                .background(Brush.verticalGradient(listOf(tokens.cardStrongTop, tokens.cardStrongBottom)))
                .border(BorderStroke(1.dp, bevelBrush), navShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BottomNavItem(
                    label = strings.navHome,
                    icon = Icons.Rounded.Home,
                    selected = activeTab == BottomNavDestination.HOME,
                    tag = "nav_home",
                    onClick = { onSelectTab(BottomNavDestination.HOME) }
                )
                BottomNavItem(
                    label = strings.navEvents,
                    icon = Icons.Rounded.CalendarMonth,
                    selected = activeTab == BottomNavDestination.EVENTS,
                    tag = "nav_events",
                    onClick = { onSelectTab(BottomNavDestination.EVENTS) }
                )

                // Spacer slot for center FAB (Quick Add)
                if (isOwner) {
                    Spacer(Modifier.width(56.dp))
                }

                BottomNavItem(
                    label = strings.navStock,
                    icon = Icons.Rounded.Inventory2,
                    selected = activeTab == BottomNavDestination.STOCK,
                    tag = "nav_stock",
                    onClick = { onSelectTab(BottomNavDestination.STOCK) }
                )
                BottomNavItem(
                    label = strings.navMore,
                    icon = Icons.Rounded.MoreHoriz,
                    selected = activeTab == BottomNavDestination.LEDGER,
                    tag = "nav_more",
                    onClick = onMoreClick
                )
            }
        }

        if (isOwner) {
            Box(
                modifier = Modifier
                    .padding(bottom = 18.dp)
                    .size(58.dp)
                    .shadow(12.dp, CircleShape, ambientColor = tokens.goldAccent, spotColor = tokens.goldAccent)
                    .clip(CircleShape)
                    .background(tokens.goldBrush)
                    .border(2.dp, tokens.bgTop, CircleShape)
                    .clickable(onClick = onFabClick)
                    .testTag("fab_create_event"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create new event",
                    tint = ObsidianBgTop,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) tokens.goldAccent else tokens.textMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) tokens.goldText else tokens.textMuted,
            style = EventDeskTypography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.2.sp
            ),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSwitcherSheet(
    activeRole: AppRole,
    teamMembers: List<TeamMember>,
    onSelectRole: (AppRole) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = com.example.ui.components.rememberNonSwipeDismissSheetState()
    BackHandler { onDismiss() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = tokens.bgBottom,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            com.example.ui.components.ModalSheetHeader(
                title = "Switch Role / Workspace",
                subtitle = "Owner full control or staff field access — no logout needed.",
                onClose = onDismiss,
                closeTestTag = "workspace_switcher_close"
            )
            Spacer(Modifier.height(10.dp))

            // Owner Workspace
            WorkspaceRoleOptionCard(
                title = "Owner Control Room",
                subtitle = "Master Business ID: EDP-4829 • Full access",
                badge = "OWNER",
                badgeColor = tokens.goldAccent,
                selected = activeRole == AppRole.OWNER,
                icon = Icons.Rounded.AdminPanelSettings,
                onClick = { onSelectRole(AppRole.OWNER) },
                tag = "role_owner"
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "STAFF FIELD ACCESS (PRIVACY LOCKED)",
                style = EventDeskTypography.labelSmall,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(8.dp))

            val supervisorRoles = listOf(
                AppRole.KITCHEN_SUPERVISOR,
                AppRole.DECOR_STOCK_SUPERVISOR,
                AppRole.LOGISTICS_SUPERVISOR
            )
            supervisorRoles.forEach { role ->
                val member = teamMembers.firstOrNull { it.role == role }
                WorkspaceRoleOptionCard(
                    title = role.title,
                    subtitle = "${member?.name ?: "Staff"} • ${member?.accessCode ?: role.badge} • ${member?.expiresInLabel ?: ""}",
                    badge = if (role.isTemporary) "48H TEMP" else "STAFF",
                    badgeColor = if (role.isTemporary) StatusAmber else StatusSapphire,
                    selected = activeRole == role,
                    icon = if (role.isTemporary) Icons.Rounded.Lock else Icons.Rounded.Badge,
                    onClick = { onSelectRole(role) },
                    tag = "role_${role.name.lowercase()}"
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(6.dp))
            com.example.ui.components.ModalSheetCancelBanner(
                label = "Done",
                onClick = onDismiss
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WorkspaceRoleOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    val tokens = EventDeskTokens.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        cornerRadius = 16.dp,
        goldBorder = selected,
        strong = selected,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                Text(
                    subtitle,
                    style = EventDeskTypography.bodyMedium.copy(fontSize = 11.sp),
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = StatusEmerald,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    badge,
                    style = EventDeskTypography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }
}

@Composable
fun QuickCalculatorModal(onDismiss: () -> Unit) {
    val tokens = EventDeskTokens.current
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    BackHandler { onDismiss() }

    fun evaluate(expr: String): String {
        if (expr.isBlank()) return "0"
        return try {
            val cleaned = expr.replace("×", "*").replace("÷", "/")
            val res = evalSimpleArithmetic(cleaned)
            if (res % 1.0 == 0.0) res.toLong().toString()
            else String.format(java.util.Locale.US, "%.2f", res)
        } catch (_: Exception) {
            "Err"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_calculator_modal"),
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Field Calculator", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    Text("Quick plates, rates & split math", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close calculator", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.chipFill)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(
                        text = expression.ifBlank { "0" },
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted,
                        maxLines = 1
                    )
                    Text(
                        text = result,
                        style = EventDeskTypography.displayMedium.copy(fontSize = 30.sp),
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = tokens.subtleBorder)
            Spacer(Modifier.height(10.dp))

            val rows = listOf(
                listOf("C", "⌫", "÷", "×"),
                listOf("7", "8", "9", "-"),
                listOf("4", "5", "6", "+"),
                listOf("1", "2", "3", "="),
                listOf("0", "00", ".", "+18%")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val isAction = key in listOf("C", "⌫", "÷", "×", "-", "+", "=", "+18%")
                        Surface(
                            onClick = {
                                when (key) {
                                    "C" -> {
                                        expression = ""
                                        result = "0"
                                    }
                                    "⌫" -> {
                                        if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                        result = evaluate(expression)
                                    }
                                    "=" -> {
                                        result = evaluate(expression)
                                        expression = if (result == "Err") "" else result
                                    }
                                    "+18%" -> {
                                        val base = evaluate(expression).toDoubleOrNull() ?: 0.0
                                        val withGst = base * 1.18
                                        result = String.format(java.util.Locale.US, "%.2f", withGst)
                                        expression = result
                                    }
                                    else -> {
                                        expression += key
                                        result = evaluate(expression)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = when (key) {
                                "=" -> tokens.goldAccent
                                "+18%" -> StatusEmerald.copy(alpha = 0.22f)
                                else -> if (isAction) tokens.goldAccent.copy(alpha = 0.16f) else tokens.chipFill
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    color = when (key) {
                                        "=" -> ObsidianBgTop
                                        "+18%" -> StatusEmerald
                                        else -> if (isAction) tokens.goldText else tokens.textPrimary
                                    },
                                    style = EventDeskTypography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (key == "+18%") 11.sp else 15.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun evalSimpleArithmetic(expr: String): Double {
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < expr.length) {
        val c = expr[i]
        if (c.isDigit() || c == '.') {
            val start = i
            while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
            tokens.add(expr.substring(start, i))
        } else if (c in listOf('+', '-', '*', '/')) {
            tokens.add(c.toString())
            i++
        } else {
            i++
        }
    }
    if (tokens.isEmpty()) return 0.0
    var acc = tokens[0].toDoubleOrNull() ?: return 0.0
    var idx = 1
    while (idx + 1 < tokens.size) {
        val op = tokens[idx]
        val next = tokens[idx + 1].toDoubleOrNull() ?: break
        acc = when (op) {
            "+" -> acc + next
            "-" -> acc - next
            "*" -> acc * next
            "/" -> if (next == 0.0) 0.0 else acc / next
            else -> acc
        }
        idx += 2
    }
    return acc
}

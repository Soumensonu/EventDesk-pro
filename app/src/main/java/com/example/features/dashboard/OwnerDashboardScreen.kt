package com.example.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.types.EventRecord
import com.example.core.types.EventStatus
import com.example.core.types.ModuleId
import com.example.core.types.UrgentActionItem
import com.example.features.workspace.EventDeskUiState
import com.example.ui.theme.CircularProgressGoldRing
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInrCompact

@Composable
fun OwnerDashboardScreen(
    state: EventDeskUiState,
    onSelectFilter: (EventStatus) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenModuleStudio: () -> Unit,
    onToggleOwnerFieldMode: () -> Unit,
    onUrgentActionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    urgentActionsOverride: List<UrgentActionItem>? = null,
    liveTotalBudget: Long? = null,
    liveTotalCollected: Long? = null,
    liveClientDues: Long? = null,
    liveVendorPayables: Long? = null,
    liveCollectionRatio: Float? = null,
    liveNetProfitLoss: Long? = null,
    overdueFollowUpsCount: Int = 0,
    onOpenOverdueLeads: () -> Unit = {},
    showOnboardingGuide: Boolean = false,
    onDismissOnboardingGuide: () -> Unit = {},
    onGuideStock: () -> Unit = {},
    onGuideEvents: () -> Unit = {},
    onGuideTeamAi: () -> Unit = {},
    chartBuckets: List<com.example.ui.components.MonthlyChartBucket> = emptyList(),
    chartTotalCollected: Long? = null,
    chartTotalPendingDues: Long? = null,
    chartNetProfit: Long? = null,
    chartTotalBooked: Long? = null,
    chartTotalExpense: Long? = null
) {
    val tokens = EventDeskTokens.current
    val filteredEvents = state.events.filter { it.status == state.selectedEventFilter }
    val urgentActions = urgentActionsOverride ?: state.urgentActions
    val displayBudget = liveTotalBudget ?: state.totalBudget
    val displayCollected = liveTotalCollected ?: state.totalCollected
    val displayClientDues = liveClientDues ?: state.totalClientDues
    val displayVendorPayables = liveVendorPayables ?: state.totalVendorPayables
    val displayRatio = liveCollectionRatio ?: state.collectionRatio
    var showAnalytics by remember { mutableStateOf(false) }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("owner_dashboard_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = navBottomPadding + 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Control Room header + 1-Tap Manager ⇄ Field Mode + Module Studio Shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.strings.controlRoom,
                        style = EventDeskTypography.displayMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Master ID ${state.activeWorkspaceCode} • ${state.enabledGlobalModules.size} Modules ON",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onToggleOwnerFieldMode,
                        shape = RoundedCornerShape(14.dp),
                        color = if (state.prefs.ownerFieldMode) StatusAmber.copy(alpha = 0.2f) else tokens.chipFill,
                        border = BorderStroke(
                            1.dp,
                            if (state.prefs.ownerFieldMode) StatusAmber else tokens.subtleBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("owner_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = if (state.prefs.ownerFieldMode) StatusAmber else tokens.goldText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (state.prefs.ownerFieldMode) "Field" else "Manager",
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (state.prefs.ownerFieldMode) StatusAmber else tokens.goldText
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenModuleStudio,
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.goldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_module_studio_chip")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Open Business Module Studio",
                                tint = tokens.goldText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showOnboardingGuide) {
            item {
                com.example.ui.components.OnboardingGuideCard(
                    onStepStock = onGuideStock,
                    onStepEventsOrLeads = onGuideEvents,
                    onStepTeamOrAi = onGuideTeamAi,
                    onDismiss = onDismissOnboardingGuide
                )
            }
        }

        // Compact Season Revenue Summary Card
        item {
            GlassCard(
                cornerRadius = 20.dp,
                strong = true,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.testTag("hero_kpi_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressGoldRing(
                        progress = displayRatio,
                        size = 80.dp,
                        strokeWidth = 8.dp,
                        centerTitle = "${(displayRatio * 100).toInt()}%",
                        centerSubtitle = state.strings.collectionProgress
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Season Revenue Booked",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                        CurrencyText(
                            amount = displayBudget,
                            privacyMasked = state.prefs.privacyMasked,
                            style = EventDeskTypography.displayMedium.copy(fontSize = 22.sp),
                            color = tokens.goldText
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Collected: ",
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textMuted
                            )
                            Text(
                                text = formatInrCompact(displayCollected, state.prefs.privacyMasked),
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = StatusEmerald
                            )
                        }
                        if (liveNetProfitLoss != null) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(
                                label = "Net P&L ${formatInrCompact(liveNetProfitLoss, state.prefs.privacyMasked)}",
                                color = if (liveNetProfitLoss >= 0L) StatusEmerald else StatusCrimson,
                                dotVisible = false
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiMiniPill(
                        label = state.strings.activeEvents,
                        value = "${state.events.count { it.status != EventStatus.COMPLETED }}",
                        accent = tokens.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniPill(
                        label = state.strings.clientDues,
                        value = formatInrCompact(displayClientDues, state.prefs.privacyMasked),
                        accent = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniPill(
                        label = state.strings.vendorPayables,
                        value = formatInrCompact(displayVendorPayables, state.prefs.privacyMasked),
                        accent = StatusCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Overdue Follow-ups quick card (auto-hides when 0)
        if (overdueFollowUpsCount > 0) {
            item {
                Surface(
                    onClick = onOpenOverdueLeads,
                    shape = RoundedCornerShape(18.dp),
                    color = StatusAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_overdue_followups_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.RequestQuote,
                                contentDescription = null,
                                tint = StatusAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "$overdueFollowUpsCount Overdue Follow-Up${if (overdueFollowUpsCount == 1) "" else "s"}",
                                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "Tap to view Leads & send WhatsApp follow-up",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                        }
                        StatusPill(label = "FOLLOW-UP", color = StatusAmber, dotVisible = false)
                    }
                }
            }
        }

        // Urgent Action Strip (auto-hides when empty)
        if (urgentActions.isNotEmpty()) {
            item {
                Text(
                    text = state.strings.urgentActions,
                    style = EventDeskTypography.titleMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("urgent_action_strip")
                ) {
                    items(urgentActions, key = { it.id }) { action ->
                        val color = when (action.severity) {
                            "CRIMSON" -> StatusCrimson
                            "AMBER" -> StatusAmber
                            else -> tokens.goldAccent
                        }
                        Surface(
                            onClick = { onUrgentActionClick(action.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = color.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${action.title} (${action.count})",
                                    style = EventDeskTypography.labelLarge.copy(fontSize = 12.sp),
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filterable Event Cards Feed Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    EventStatus.ONGOING to state.strings.ongoing,
                    EventStatus.UPCOMING to state.strings.upcoming,
                    EventStatus.COMPLETED to state.strings.completed
                ).forEach { (status, label) ->
                    val selected = state.selectedEventFilter == status
                    val count = state.events.count { it.status == status }
                    Surface(
                        onClick = { onSelectFilter(status) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) tokens.goldAccent else tokens.glassFill,
                        border = BorderStroke(
                            1.dp,
                            if (selected) tokens.goldAccent else tokens.subtleBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("filter_${status.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$label ($count)",
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = false,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(
                        text = "No ${state.selectedEventFilter.label.lowercase()} events yet.",
                        style = EventDeskTypography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap the gold + button below to launch a new event workspace.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(filteredEvents, key = { it.id }) { event ->
                EventFeedCard(
                    event = event,
                    privacyMasked = state.prefs.privacyMasked,
                    enabledGlobalModules = state.enabledGlobalModules,
                    onClick = { onOpenEvent(event.id) }
                )
            }
        }

        // Collapsible Analytics & Charts section at bottom (collapsed by default on Home; strictly Owner-only)
        if (state.isOwner && chartBuckets.isNotEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = false,
                    onClick = { showAnalytics = !showAnalytics },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_analytics_toggle")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = tokens.goldText,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Analytics & Charts",
                                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (showAnalytics) "Tap to collapse financial charts" else "Tap to view Collection Mix & Monthly Trends",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showAnalytics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAnalytics) "Collapse charts" else "Expand charts",
                            tint = tokens.textMuted
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(visible = showAnalytics) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        com.example.ui.components.MonthlyRevenueExpenseChartCard(
                            isOwner = state.isOwner,
                            privacyMasked = state.prefs.privacyMasked,
                            buckets = chartBuckets,
                            totalBooked = chartTotalBooked ?: displayBudget
                        )
                        com.example.ui.components.ProfitMarginRingCard(
                            isOwner = state.isOwner,
                            privacyMasked = state.prefs.privacyMasked,
                            collected = chartTotalCollected ?: displayCollected,
                            pendingDues = chartTotalPendingDues ?: displayClientDues,
                            netProfit = chartNetProfit ?: (liveNetProfitLoss ?: (displayCollected - displayVendorPayables)),
                            totalBooked = chartTotalBooked ?: displayBudget,
                            totalExpense = chartTotalExpense ?: displayVendorPayables
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.chipFill)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = EventDeskTypography.labelSmall.copy(fontSize = 9.sp),
            color = tokens.textMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EventFeedCard(
    event: EventRecord,
    privacyMasked: Boolean,
    enabledGlobalModules: Set<ModuleId>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    val bannerRes = bannerDrawableFor(event.bannerKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(bannerRes) else null
    val visibleModules = event.enabledModules.filter { it in enabledGlobalModules }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}"),
        cornerRadius = 20.dp,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ) {
        // Editorial event photo header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7.2f)
        ) {
            AsyncImage(
                model = bannerRes,
                contentDescription = event.title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x220B0F1A), Color(0xCC0B0F1A))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = event.categoryLabel, color = Color(0xFFF5DF98), dotVisible = false)
                StatusPill(
                    label = event.status.label.uppercase(),
                    color = when (event.status) {
                        EventStatus.ONGOING -> StatusEmerald
                        EventStatus.UPCOMING -> StatusAmber
                        EventStatus.COMPLETED -> Color(0xFF94A3B8)
                    }
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = event.title,
                    style = EventDeskTypography.headlineLarge.copy(fontSize = 19.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.clientName,
                    style = EventDeskTypography.labelMedium,
                    color = Color(0xFFE5E7EB).copy(alpha = 0.85f)
                )
            }
        }

        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(event.startDate, style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${event.guestCount} Guests", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = event.venue,
                    style = EventDeskTypography.bodyMedium.copy(fontSize = 12.sp),
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            // Active Module Icon Badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleModules.take(6).forEach { mod ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.goldAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mod.icon,
                            contentDescription = mod.displayName,
                            tint = tokens.goldText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (visibleModules.size > 6) {
                    Text(
                        text = "+${visibleModules.size - 6}",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatInrCompact(event.totalBudget, privacyMasked),
                    style = EventDeskTypography.labelLarge,
                    color = tokens.goldText
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Readiness", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Text("${(event.progressPercent * 100).toInt()}%", style = EventDeskTypography.labelSmall, color = StatusEmerald)
            }
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { event.progressPercent.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (event.progressPercent >= 0.99f) StatusEmerald else tokens.goldAccent,
                trackColor = tokens.chipFill,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

fun bannerDrawableFor(key: String): Int = when (key) {
    "corporate" -> R.drawable.img_event_corporate_1798098751550
    "birthday" -> R.drawable.img_event_birthday_1798098749828
    else -> R.drawable.img_event_wedding_1798098751852
}

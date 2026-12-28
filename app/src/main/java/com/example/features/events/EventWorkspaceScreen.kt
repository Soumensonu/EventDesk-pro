package com.example.features.events

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizationEngine
import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.EventRecord
import com.example.core.types.MasterLibraryItem
import com.example.core.types.ModuleId
import com.example.core.types.TeamMember
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.catering.ui.CateringTabScreen
import com.example.feature.catering.ui.CateringViewModel
import com.example.feature.checklists.RitualsChecklistsTabScreen
import com.example.feature.finance.ui.EventFinanceTabScreen
import com.example.feature.finance.ui.FinanceDataState
import com.example.feature.finance.ui.FinanceViewModel
import com.example.feature.logistics.ui.LodgingAndRoomsTabScreen
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.logistics.ui.LogisticsViewModel
import com.example.feature.logistics.ui.TravelsAndFleetTabScreen
import com.example.feature.printing.PrintingBrandingTabScreen
import com.example.feature.stock.ui.EventStockChallanTabScreen
import com.example.feature.stock.ui.StockDataState
import com.example.feature.stock.ui.StockViewModel
import com.example.core.database.proof.SignatureRefType
import com.example.feature.proof.ProofDataState
import com.example.feature.proof.ProofViewModel
import com.example.core.pdf.BeoPdfGenerator
import com.example.core.pdf.InvoicePdfGenerator
import com.example.feature.team.EventTeamTabScreen
import com.example.feature.team.TeamPlanningDataState
import com.example.feature.team.TeamPlanningViewModel
import com.example.feature.timeline.EventFunctionsTab
import com.example.feature.timeline.EventTimelineTab
import com.example.feature.timeline.ScheduleDataState
import com.example.feature.timeline.ScheduleViewModel
import com.example.features.toggles.SubFeatureDrawerSheet
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventWorkspaceScreen(
    event: EventRecord,
    allEvents: List<EventRecord>,
    cateringState: CateringDataState,
    cateringViewModel: CateringViewModel,
    stockState: StockDataState,
    stockViewModel: StockViewModel,
    logisticsState: LogisticsDataState,
    logisticsViewModel: LogisticsViewModel,
    financeState: FinanceDataState? = null,
    financeViewModel: FinanceViewModel? = null,
    teamState: TeamPlanningDataState? = null,
    teamViewModel: TeamPlanningViewModel? = null,
    proofState: ProofDataState? = null,
    proofViewModel: ProofViewModel? = null,
    scheduleState: ScheduleDataState? = null,
    scheduleViewModel: ScheduleViewModel? = null,
    batch5State: com.example.feature.passes.Batch5DataState? = null,
    batch5ViewModel: com.example.feature.passes.Batch5ViewModel? = null,
    masterLibrary: List<MasterLibraryItem>,
    ownGodownGloballyEnabled: Boolean,
    businessName: String,
    businessId: String,
    activeActorCode: String,
    activeRoleName: String,
    isOwner: Boolean,
    ownerFieldMode: Boolean,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    enabledGlobalModules: Set<ModuleId>,
    teamMembers: List<TeamMember>,
    onBack: () -> Unit,
    onEditEventScope: () -> Unit,
    onToggleOwnerFieldMode: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onAddChecklist: (String, ModuleId) -> Unit,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onLogPettyCash: (title: String, amount: Long) -> Unit = { _, _ -> },
    onShareFeedback: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    BackHandler { onBack() }

    val activeModules = event.enabledModules.filter { it in enabledGlobalModules }
    // Keep Stock & Challan reachable even when Own Godown is toggled OFF globally (100% Vendor-Rented mode)
    val tabModules = remember(activeModules) {
        if (activeModules.contains(ModuleId.GODOWN_STOCK)) activeModules
        else activeModules + ModuleId.GODOWN_STOCK
    }
    val context = LocalContext.current
    var selectedTab by remember(event.id) { mutableStateOf<ModuleId?>(null) } // null = Overview
    var showFinanceTab by remember(event.id) { mutableStateOf(false) }
    var showTeamTab by remember(event.id) { mutableStateOf(false) }
    var showFunctionsTab by remember(event.id) { mutableStateOf(false) }
    var showTimelineTab by remember(event.id) { mutableStateOf(false) }
    var showPassesTab by remember(event.id) { mutableStateOf(false) }
    var showFuelTab by remember(event.id) { mutableStateOf(false) }
    val eventSubEvents = remember(scheduleState, event.id) {
        scheduleState?.subEventsForEvent(event.id).orEmpty()
    }
    val eventCues = remember(scheduleState, event.id) {
        scheduleState?.cuesForEvent(event.id).orEmpty()
    }
    val triggerBeoPdf: () -> Unit = {
        val file = BeoPdfGenerator.generateBeoPdf(
            context = context,
            businessName = businessName,
            businessId = businessId,
            event = event,
            subEvents = eventSubEvents,
            cues = eventCues,
            crewAssignments = teamState?.assignments.orEmpty(),
            crewById = { cid -> teamState?.crewById(cid) },
            cateringState = cateringState,
            stockState = stockState,
            language = shareLanguage
        )
        BeoPdfGenerator.sharePdf(context, file, "BEO Staff Sheet (${event.title})")
        onShareFeedback("Generated BEO Staff Sheet (no prices)")
    }
    var selectedSubEventLabel by remember(event.id) { mutableStateOf("All Sessions") }
    var showSubEventMenu by remember { mutableStateOf(false) }
    var showTier3DrawerFor by remember { mutableStateOf<ModuleId?>(null) }
    var showPdfShareDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }
    var newChecklistText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("event_workspace_screen")
    ) {
        // Fixed Glass Header
        Surface(
            color = tokens.glassFillStrong,
            border = BorderStroke(1.dp, tokens.glassBorder),
            shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            style = EventDeskTypography.titleLarge,
                            color = tokens.goldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${event.venue} • ${event.startDate}",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isOwner) {
                        IconButton(onClick = onEditEventScope, modifier = Modifier.testTag("workspace_scope_button")) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Edit event modules", tint = tokens.goldAccent, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = { showPdfShareDialog = true }, modifier = Modifier.testTag("workspace_pdf_button")) {
                        Icon(Icons.Rounded.Description, contentDescription = "PDF Share brief", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showTeamDialog = true }, modifier = Modifier.testTag("workspace_team_button")) {
                        Icon(Icons.Rounded.Groups, contentDescription = "Event team", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }

                // Sub-Event Dropdown + Manager ⇄ Field Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        Surface(
                            onClick = { showSubEventMenu = true },
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(1.dp, tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedSubEventLabel,
                                    style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.textPrimary
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = showSubEventMenu,
                            onDismissRequest = { showSubEventMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Sessions (${event.subEvents.size})") },
                                onClick = {
                                    selectedSubEventLabel = "All Sessions"
                                    showSubEventMenu = false
                                }
                            )
                            event.subEvents.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text("${sub.name} • ${sub.dateLabel} (${sub.guestCount})") },
                                    onClick = {
                                        selectedSubEventLabel = sub.name
                                        showSubEventMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (isOwner) {
                        Surface(
                            onClick = onToggleOwnerFieldMode,
                            shape = RoundedCornerShape(12.dp),
                            color = if (ownerFieldMode) StatusAmber.copy(alpha = 0.2f) else tokens.goldAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, if (ownerFieldMode) StatusAmber else tokens.glassBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = if (ownerFieldMode) StatusAmber else tokens.goldText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (ownerFieldMode) "Field Mode" else "Manager Mode",
                                    style = EventDeskTypography.labelSmall,
                                    color = if (ownerFieldMode) StatusAmber else tokens.goldText
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Dynamic Horizontal Pill Tab Bar (ONLY enabled modules + Overview + Add pill)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("workspace_module_tabs")
                ) {
                    item {
                        WorkspaceTabPill(
                            label = "Overview",
                            selected = selectedTab == null && !showFinanceTab && !showTeamTab && !showFunctionsTab && !showTimelineTab && !showPassesTab && !showFuelTab,
                            onClick = { showFinanceTab = false; showTeamTab = false; showFunctionsTab = false; showTimelineTab = false; showPassesTab = false; showFuelTab = false; selectedTab = null }
                        )
                    }
                    if (scheduleState != null && scheduleViewModel != null) {
                        item {
                            WorkspaceTabPill(
                                label = "Functions",
                                selected = showFunctionsTab,
                                onClick = { showFunctionsTab = true; showTimelineTab = false; showPassesTab = false; showFuelTab = false; showFinanceTab = false; showTeamTab = false; selectedTab = null }
                            )
                        }
                        item {
                            WorkspaceTabPill(
                                label = "Timeline",
                                selected = showTimelineTab,
                                onClick = { showTimelineTab = true; showFunctionsTab = false; showPassesTab = false; showFuelTab = false; showFinanceTab = false; showTeamTab = false; selectedTab = null }
                            )
                        }
                    }
                    if (batch5State != null && batch5ViewModel != null) {
                        item {
                            WorkspaceTabPill(
                                label = "Passes",
                                selected = showPassesTab,
                                onClick = { showPassesTab = true; showFuelTab = false; showFunctionsTab = false; showTimelineTab = false; showFinanceTab = false; showTeamTab = false; selectedTab = null }
                            )
                        }
                        item {
                            WorkspaceTabPill(
                                label = "Fuel",
                                selected = showFuelTab,
                                onClick = { showFuelTab = true; showPassesTab = false; showFunctionsTab = false; showTimelineTab = false; showFinanceTab = false; showTeamTab = false; selectedTab = null }
                            )
                        }
                    }
                    if (isOwner && financeState != null && financeViewModel != null) {
                        item {
                            WorkspaceTabPill(
                                label = "Finance",
                                selected = showFinanceTab,
                                onClick = { showFinanceTab = true; showTeamTab = false; showFunctionsTab = false; showTimelineTab = false; showPassesTab = false; showFuelTab = false; selectedTab = null }
                            )
                        }
                    }
                    if (teamState != null && teamViewModel != null) {
                        item {
                            WorkspaceTabPill(
                                label = "Team",
                                selected = showTeamTab,
                                onClick = { showTeamTab = true; showFinanceTab = false; showFunctionsTab = false; showTimelineTab = false; showPassesTab = false; showFuelTab = false; selectedTab = null }
                            )
                        }
                    }
                    items(tabModules, key = { it.name }) { mod ->
                        WorkspaceTabPill(
                            label = if (mod == ModuleId.GODOWN_STOCK && !ownGodownGloballyEnabled) "Rented Stock" else mod.shortLabel,
                            selected = selectedTab == mod && !showFinanceTab && !showTeamTab && !showFunctionsTab && !showTimelineTab && !showPassesTab && !showFuelTab,
                            onClick = { showFinanceTab = false; showTeamTab = false; showFunctionsTab = false; showTimelineTab = false; showPassesTab = false; showFuelTab = false; selectedTab = mod }
                        )
                    }
                    if (isOwner) {
                        item {
                            Surface(
                                onClick = onEditEventScope,
                                shape = RoundedCornerShape(50),
                                color = tokens.goldAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, tokens.glassBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Add", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Body Content
        if (showPassesTab && batch5State != null && batch5ViewModel != null) {
            com.example.feature.passes.EventPassesTab(
                event = event,
                passes = batch5State.passesForEvent(event.id),
                businessName = businessName,
                activeActorCode = activeActorCode,
                batch5ViewModel = batch5ViewModel,
                onToast = onShareFeedback
            )
        } else if (showFuelTab && batch5State != null && batch5ViewModel != null) {
            com.example.feature.maintenance.FuelAndTripsSection(
                logs = batch5State.fuelLogs,
                allEvents = allEvents,
                lockedEventId = event.id,
                isOwner = isOwner,
                privacyMasked = privacyMasked,
                activeActorCode = activeActorCode,
                batch5ViewModel = batch5ViewModel,
                onToast = onShareFeedback
            )
        } else if (showFunctionsTab && scheduleState != null && scheduleViewModel != null) {
            EventFunctionsTab(
                event = event,
                subEvents = eventSubEvents,
                isOwner = isOwner,
                privacyMasked = privacyMasked,
                activeActorCode = activeActorCode,
                scheduleViewModel = scheduleViewModel,
                onGenerateConsolidatedInvoice = if (isOwner && financeState != null) {
                    {
                        val snap = financeState.snapshotForEvent(event, cateringState, stockState, logisticsState)
                        val qt = financeState.quotationForEvent(event.id)
                        val invSigs = proofState?.signaturesFor(SignatureRefType.INVOICE, event.id).orEmpty()
                        val file = InvoicePdfGenerator.generateConsolidatedInvoicePdf(
                            context = context,
                            businessName = businessName,
                            businessId = businessId,
                            eventTitle = event.title,
                            venue = event.venue,
                            dateRange = "${event.startDate} – ${event.endDate}",
                            snapshot = snap,
                            quotation = qt,
                            subEvents = eventSubEvents,
                            language = shareLanguage,
                            signatures = invSigs
                        )
                        InvoicePdfGenerator.sharePdf(context, file, "Consolidated Invoice (${shareLanguage.englishName})")
                        onShareFeedback("Generated Consolidated Invoice PDF (${eventSubEvents.size} functions)")
                    }
                } else null,
                onGenerateBeo = triggerBeoPdf,
                onToast = onShareFeedback
            )
        } else if (showTimelineTab && scheduleState != null && scheduleViewModel != null) {
            EventTimelineTab(
                event = event,
                subEvents = eventSubEvents,
                cues = eventCues,
                businessName = businessName,
                businessId = businessId,
                shareLanguage = shareLanguage,
                activeActorCode = activeActorCode,
                scheduleViewModel = scheduleViewModel,
                onGenerateBeo = triggerBeoPdf,
                onToast = onShareFeedback
            )
        } else if (showFinanceTab && isOwner && financeState != null && financeViewModel != null) {
            EventFinanceTabScreen(
                event = event,
                businessName = businessName,
                businessId = businessId,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                financeState = financeState,
                financeViewModel = financeViewModel,
                cateringState = cateringState,
                stockState = stockState,
                logisticsState = logisticsState,
                onToast = onShareFeedback,
                invoiceSignatures = proofState?.signaturesFor(SignatureRefType.INVOICE, event.id).orEmpty(),
                subEvents = eventSubEvents
            )
        } else if (showTeamTab && teamState != null && teamViewModel != null) {
            EventTeamTabScreen(
                event = event,
                allEvents = allEvents,
                teamState = teamState,
                teamViewModel = teamViewModel,
                businessName = businessName,
                businessId = businessId,
                isOwner = isOwner,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                activeActorCode = activeActorCode,
                onToast = onShareFeedback
            )
        } else if (selectedTab == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Financial Snapshot ONLY visible for Owner
                if (isOwner) {
                    item {
                        GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Event Budget", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(event.totalBudget, privacyMasked, EventDeskTypography.headlineLarge, tokens.goldText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Collected", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(event.amountCollected, privacyMasked, EventDeskTypography.headlineLarge, StatusEmerald)
                                }
                            }
                            if (event.notes.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(event.notes, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                    }
                }

                // Active Modules Quick Summary Cards
                item {
                    Text(
                        text = "Enabled Event Modules (${activeModules.size})",
                        style = EventDeskTypography.titleLarge,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeModules.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { mod ->
                                    GlassCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 16.dp,
                                        onClick = { selectedTab = mod },
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(mod.icon, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = mod.shortLabel,
                                                style = EventDeskTypography.titleMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        val liveSummary = when (mod) {
                                            ModuleId.CATERING -> "${cateringState.sessionsForEvent(event.id).size} sessions"
                                            ModuleId.GODOWN_STOCK -> "${stockState.allocationsForEvent(event.id).size} items • ${stockState.challansForEvent(event.id).size} challans"
                                            ModuleId.LODGING_ROOMS -> "${logisticsState.guestsForEvent(event.id).size} guests • ${logisticsState.roomsForEvent(event.id).size} rooms"
                                            ModuleId.TRAVELS_FLEET -> "${logisticsState.vehiclesForEvent(event.id).size} vehicles • ${logisticsState.tripsForEvent(event.id).size} trips"
                                            ModuleId.PRINTING_BRANDING -> "${logisticsState.printingForEvent(event.id).size} orders"
                                            ModuleId.RITUALS_CHECKLISTS -> "${logisticsState.checklistsForEvent(event.id).size} tasks"
                                            else -> {
                                                val done = event.checklist.count { it.moduleId == mod && it.done }
                                                val total = event.checklist.count { it.moduleId == mod }
                                                if (total > 0) "$done/$total tasks done" else "Active"
                                            }
                                        }
                                        Text(
                                            text = liveSummary,
                                            style = EventDeskTypography.labelSmall,
                                            color = StatusEmerald
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Quick Editable Checklist
                item {
                    Text(
                        text = "Live Action Checklist (${event.checklist.count { it.done }}/${event.checklist.size})",
                        style = EventDeskTypography.titleLarge,
                        color = tokens.textPrimary
                    )
                }
                items(event.checklist, key = { it.id }) { item ->
                    GlassCard(
                        cornerRadius = 14.dp,
                        goldBorder = false,
                        onClick = { onToggleChecklist(item.id) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (item.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (item.done) StatusEmerald else tokens.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = EventDeskTypography.bodyLarge.copy(
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.done) tokens.textMuted else tokens.textPrimary
                                )
                                Text(item.moduleId.shortLabel, style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            placeholder = { Text("Add checklist task...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                if (newChecklistText.isNotBlank()) {
                                    onAddChecklist(newChecklistText, activeModules.firstOrNull() ?: ModuleId.RITUALS_CHECKLISTS)
                                    newChecklistText = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.goldAccent,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add checklist item", tint = Color(0xFF0B0F1A), modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
        } else if (selectedTab == ModuleId.CATERING) {
            CateringTabScreen(
                event = event,
                cateringState = cateringState,
                viewModel = cateringViewModel,
                isOwner = isOwner,
                ownerFieldMode = ownerFieldMode,
                activeActorCode = activeActorCode,
                activeRoleName = activeRoleName,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                onToggleSubFeature = onToggleSubFeature,
                onOpenRecipeStudio = onOpenRecipeStudio,
                onToast = onShareFeedback
            )
        } else if (selectedTab == ModuleId.GODOWN_STOCK) {
            EventStockChallanTabScreen(
                event = event,
                allEvents = allEvents,
                stockState = stockState,
                viewModel = stockViewModel,
                ownGodownGloballyEnabled = ownGodownGloballyEnabled,
                businessName = businessName,
                businessId = businessId,
                isOwner = isOwner,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                onToggleSubFeature = onToggleSubFeature,
                onToast = onShareFeedback,
                proofState = proofState,
                proofViewModel = proofViewModel
            )
        } else if (selectedTab == ModuleId.LODGING_ROOMS) {
            LodgingAndRoomsTabScreen(
                event = event,
                logisticsState = logisticsState,
                viewModel = logisticsViewModel,
                isOwner = isOwner,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                onToggleSubFeature = onToggleSubFeature,
                onToast = onShareFeedback
            )
        } else if (selectedTab == ModuleId.TRAVELS_FLEET) {
            TravelsAndFleetTabScreen(
                event = event,
                logisticsState = logisticsState,
                viewModel = logisticsViewModel,
                isOwner = isOwner,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                onToggleSubFeature = onToggleSubFeature,
                onLogPettyCash = onLogPettyCash,
                onToast = onShareFeedback
            )
        } else if (selectedTab == ModuleId.PRINTING_BRANDING) {
            PrintingBrandingTabScreen(
                event = event,
                logisticsState = logisticsState,
                viewModel = logisticsViewModel,
                isOwner = isOwner,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                shareLanguage = shareLanguage,
                onToggleSubFeature = onToggleSubFeature,
                onToast = onShareFeedback
            )
        } else if (selectedTab == ModuleId.RITUALS_CHECKLISTS) {
            RitualsChecklistsTabScreen(
                event = event,
                logisticsState = logisticsState,
                viewModel = logisticsViewModel,
                masterLibrary = masterLibrary,
                isOwner = isOwner,
                activeActorCode = activeActorCode,
                privacyMasked = privacyMasked,
                onToggleSubFeature = onToggleSubFeature,
                onToast = onShareFeedback
            )
        } else {
            val module = selectedTab!!
            val subFeatures = MasterLibraryDefaults.subFeaturesFor(module)
            val isInfraModule = module == ModuleId.TENT || module == ModuleId.LIGHTING_SOUND || module == ModuleId.DECOR_FLORALS
            val context = LocalContext.current
            val notesPrefs = remember(context) { context.getSharedPreferences("eventdesk_module_notes", Context.MODE_PRIVATE) }
            val noteKey = "notes_${event.id}_${module.name}"
            var moduleNotes by remember(noteKey) { mutableStateOf(notesPrefs.getString(noteKey, "") ?: "") }
            var moduleTaskText by remember(module) { mutableStateOf("") }
            val moduleTasks = remember(event.checklist, module) { event.checklist.filter { it.moduleId == module } }
            val allocCount = remember(stockState, event.id) { stockState.allocationsForEvent(event.id).size }
            val challanCount = remember(stockState, event.id) { stockState.challansForEvent(event.id).size }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.goldAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(module.icon, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(module.displayName, style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                                Text(module.description, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                            IconButton(
                                onClick = { showTier3DrawerFor = module },
                                modifier = Modifier.testTag("tier3_gear_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Module sub-features", tint = tokens.goldAccent)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(label = "${module.shortLabel.uppercase()} ACTIVE", color = StatusEmerald, dotVisible = false)
                            StatusPill(label = selectedSubEventLabel, color = tokens.goldAccent, dotVisible = false)
                        }
                        if (isInfraModule) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.chipFill,
                                border = BorderStroke(1.dp, tokens.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Linked Stock & Challans", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        Text("$allocCount items allocated • $challanCount challans", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            GoldPrimaryButton(
                                text = "Open Stock & Challan",
                                onClick = { selectedTab = ModuleId.GODOWN_STOCK },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (isInfraModule) {
                    item {
                        Text(
                            text = "${module.shortLabel} Tasks (${moduleTasks.count { it.done }}/${moduleTasks.size})",
                            style = EventDeskTypography.titleLarge,
                            color = tokens.textPrimary
                        )
                    }
                    items(moduleTasks, key = { "mod_task_${it.id}" }) { item ->
                        GlassCard(
                            cornerRadius = 14.dp,
                            goldBorder = false,
                            onClick = { onToggleChecklist(item.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (item.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (item.done) StatusEmerald else tokens.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.title,
                                    style = EventDeskTypography.bodyLarge.copy(
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.done) tokens.textMuted else tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = moduleTaskText,
                                onValueChange = { moduleTaskText = it },
                                placeholder = { Text("Add ${module.shortLabel.lowercase()} task...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    if (moduleTaskText.isNotBlank()) {
                                        onAddChecklist(moduleTaskText, module)
                                        moduleTaskText = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.goldAccent,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add module task", tint = Color(0xFF0B0F1A), modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    item {
                        GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                            Text("Notes & Specs", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = moduleNotes,
                                onValueChange = { updated ->
                                    moduleNotes = updated
                                    notesPrefs.edit().putString(noteKey, updated).apply()
                                },
                                placeholder = { Text("Stage size, lighting truss specs, flower theme, setup timings...") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Saved automatically on this device", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                    }
                }

                item {
                    Text(
                        text = "Active Sub-Features (Tap ⚙️ to customize)",
                        style = EventDeskTypography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                items(subFeatures, key = { it.key }) { def ->
                    val key = MasterLibraryDefaults.subFeatureKey(module, def.key)
                    val enabled = event.subFeatureOverrides[key] ?: def.defaultEnabled
                    if (enabled) {
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(def.label, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text(def.description, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTier3DrawerFor != null) {
        SubFeatureDrawerSheet(
            moduleId = showTier3DrawerFor!!,
            overrides = event.subFeatureOverrides,
            onToggleSubFeature = onToggleSubFeature,
            onDismiss = { showTier3DrawerFor = null }
        )
    }

    if (showPdfShareDialog) {
        val sharePreview = LocalizationEngine.formatShareGreeting(shareLanguage, event.title, event.venue)
        Dialog(onDismissRequest = { showPdfShareDialog = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("PDF & WhatsApp Brief", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(6.dp))
                Text("Share Language: ${shareLanguage.nativeName} (${shareLanguage.englishName})", style = EventDeskTypography.labelMedium, color = StatusEmerald)
                Spacer(Modifier.height(10.dp))
                Surface(color = tokens.chipFill, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = "$sharePreview\n• Date: ${event.startDate} – ${event.endDate}\n• Guests: ${event.guestCount}\n• Modules: ${activeModules.joinToString { it.shortLabel }}",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Generate BEO (Staff Sheet)",
                    onClick = {
                        triggerBeoPdf()
                        showPdfShareDialog = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_generate_beo_button")
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = {
                        onShareFeedback("Brief prepared in ${shareLanguage.englishName} for WhatsApp share")
                        showPdfShareDialog = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Share Event Brief", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                    }
                }
            }
        }
    }

    if (showTeamDialog) {
        Dialog(onDismissRequest = { showTeamDialog = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Assigned Event Team", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                teamMembers.forEach { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("${member.role.title} • ${member.accessCode}", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        StatusPill(
                            label = if (member.isTemporary) "48H" else "STAFF",
                            color = if (member.isTemporary) StatusAmber else StatusEmerald,
                            dotVisible = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.goldAccent else tokens.chipFill,
        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                maxLines = 1
            )
        }
    }
}

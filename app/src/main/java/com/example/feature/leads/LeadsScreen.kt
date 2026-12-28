package com.example.feature.leads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.crm.LeadEntity
import com.example.core.database.proof.SignatureRefType
import com.example.core.i18n.AppLanguage
import com.example.core.types.ModuleId
import com.example.feature.proof.ProofDataState
import com.example.feature.proof.ProofViewModel
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.StatusSapphire
import kotlin.math.roundToLong

@Composable
fun LeadsScreen(
    leadsState: LeadsDataState,
    leadsViewModel: LeadsViewModel,
    enabledGlobalModules: Set<ModuleId>,
    businessName: String,
    businessId: String,
    isOwner: Boolean,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    activeActorCode: String,
    initialStageFilter: String = "All",
    onOpenEvent: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    proofState: ProofDataState? = null,
    proofViewModel: ProofViewModel? = null
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    BackHandler { onBack() }

    var selectedFilter by remember { mutableStateOf(initialStageFilter) }
    LaunchedEffect(initialStageFilter) {
        selectedFilter = initialStageFilter
    }

    var showLeadDialog by remember { mutableStateOf(false) }
    var editingLead by remember { mutableStateOf<LeadEntity?>(null) }
    var quoteTargetLead by remember { mutableStateOf<LeadEntity?>(null) }
    var pendingDeleteLead by remember { mutableStateOf<LeadEntity?>(null) }

    val filteredLeads = remember(leadsState.leads, selectedFilter) {
        if (selectedFilter == "All") leadsState.leads
        else leadsState.leads.filter { it.stage == selectedFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("leads_screen")
    ) {
        // Header
        Surface(
            color = tokens.glassFillStrong,
            border = BorderStroke(1.dp, tokens.glassBorder),
            shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("leads_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Leads & Quotes", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                        Text(
                            text = "${leadsState.leads.size} inquiries • ${leadsState.overdueFollowUps.size} follow-ups due",
                            style = EventDeskTypography.labelSmall,
                            color = if (leadsState.overdueFollowUps.isNotEmpty()) StatusAmber else tokens.textMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            editingLead = null
                            showLeadDialog = true
                        },
                        modifier = Modifier.testTag("leads_header_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add lead", tint = tokens.goldAccent)
                    }
                }

                // Horizontal Stage Filter Chips with Live Counts
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LEAD_STAGE_FILTERS) { stage ->
                        val active = selectedFilter == stage
                        val count = leadsState.countForFilter(stage)
                        Surface(
                            onClick = { selectedFilter = stage },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (active) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lead_filter_${stage.lowercase().replace(' ', '_')}")
                        ) {
                            Text(
                                text = "$stage ($count)",
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color(0xFF0B0F1A) else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GoldPrimaryButton(
                    text = "+ Add New Inquiry Lead",
                    onClick = {
                        editingLead = null
                        showLeadDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_lead_button"),
                    leadingContent = {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                    }
                )
            }

            if (filteredLeads.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.RequestQuote, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No leads in \"$selectedFilter\"", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Tap + Add New Inquiry Lead to track bookings & send 3-tier quotes.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                }
            } else {
                items(filteredLeads, key = { it.id }) { lead ->
                    val selectedPkg = leadsState.selectedPackageForLead(lead.id)
                    val overdue = LeadDateUtils.isOverdueOrDueToday(lead)
                    val displayBudget = (selectedPkg?.totalPackageAmount?.takeIf { it > 0.0 }
                        ?: lead.estimatedBudget?.takeIf { it > 0.0 })
                    val stageColor = when (lead.stage) {
                        "Confirmed" -> StatusEmerald
                        "Quote Sent" -> StatusSapphire
                        "Follow-Up" -> StatusAmber
                        "Lost" -> StatusCrimson
                        else -> tokens.goldAccent
                    }

                    GlassCard(
                        cornerRadius = 20.dp,
                        strong = overdue,
                        goldBorder = lead.stage == "Confirmed",
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        // Level 1: Title + Stage badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lead.clientName,
                                    style = EventDeskTypography.titleLarge,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lead.eventType} • ${lead.source}",
                                    style = EventDeskTypography.labelMedium,
                                    color = tokens.goldText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(label = lead.stage.uppercase(), color = stageColor, dotVisible = false)
                                if (proofState?.latestClientSignatureForQuote(lead.id) != null) {
                                    StatusPill(label = "SIGNED ✓", color = StatusEmerald, dotVisible = false)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Level 2: Date, Guests, Follow-Up highlight
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Date: ${LeadDateUtils.formatDisplay(lead.preferredDate)}",
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted
                            )
                            Text("•", color = tokens.textMuted)
                            Text(
                                text = lead.guestCount?.let { "$it Guests" } ?: "Guests TBD",
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted
                            )
                        }

                        if (!lead.followUpDate.isNullOrBlank() && lead.stage != "Confirmed" && lead.stage != "Lost") {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = if (overdue) StatusCrimson.copy(alpha = 0.16f) else tokens.chipFill,
                                border = BorderStroke(1.dp, if (overdue) StatusCrimson.copy(alpha = 0.6f) else tokens.subtleBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (overdue) StatusCrimson else StatusAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${if (overdue) "Follow-Up Due: " else "Follow-Up: "}${LeadDateUtils.formatDisplay(lead.followUpDate)}",
                                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (overdue) StatusCrimson else StatusAmber
                                    )
                                }
                            }
                        }

                        // Level 3: Budget / Package Total (Owner Only + Privacy Eye masked)
                        if (isOwner && displayBudget != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (selectedPkg != null) "${selectedPkg.tierName} Package: " else "Est. Budget: ",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                                CurrencyText(
                                    amount = displayBudget.roundToLong(),
                                    privacyMasked = privacyMasked,
                                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusEmerald
                                )
                            }
                        }

                        if (lead.venue.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(lead.venue, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }

                        Spacer(Modifier.height(10.dp))

                        // Quick Actions: Call, WhatsApp, Quote, Edit, Delete
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { LeadShareFormatter.launchDial(context, lead.phone, onToast) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call ${lead.clientName}", tint = tokens.goldAccent, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val msg = LeadShareFormatter.buildFollowUpMessage(
                                            language = shareLanguage,
                                            lead = lead,
                                            selectedPkg = selectedPkg,
                                            includePrice = isOwner && !privacyMasked
                                        )
                                        LeadShareFormatter.launchWhatsApp(context, lead.phone, msg, onToast)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp ${lead.clientName}", tint = StatusEmerald, modifier = Modifier.size(20.dp))
                                }
                                Surface(
                                    onClick = { quoteTargetLead = lead },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.goldAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("lead_quote_button_${lead.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.RequestQuote, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Quote", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                                    }
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingLead = lead
                                        showLeadDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${lead.clientName}", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { pendingDeleteLead = lead }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${lead.clientName}", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // 1-Tap Convert to Event (Owner only for unconverted) / View Event if converted
                        if (!lead.convertedEventId.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = { onOpenEvent(lead.convertedEventId) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Confirmed Event", color = StatusEmerald, fontWeight = FontWeight.Bold)
                            }
                        } else if (isOwner && lead.stage != "Lost") {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                onClick = {
                                    leadsViewModel.convertLeadToEvent(
                                        leadId = lead.id,
                                        selectedTierPackage = selectedPkg,
                                        enabledGlobalModules = enabledGlobalModules,
                                        actor = activeActorCode
                                    ) { eventId ->
                                        if (eventId != null) {
                                            onToast("Converted ${lead.clientName} → Event!")
                                            onOpenEvent(eventId)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = StatusEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("lead_convert_button_${lead.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Convert to Event", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = StatusEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLeadDialog) {
        AddEditLeadDialog(
            editingLead = editingLead,
            isOwner = isOwner,
            activeActorCode = activeActorCode,
            onSave = { lead ->
                leadsViewModel.saveLead(lead, activeActorCode) {
                    onToast("Saved lead: ${lead.clientName}")
                    showLeadDialog = false
                    editingLead = null
                }
            },
            onDismiss = {
                showLeadDialog = false
                editingLead = null
            }
        )
    }

    quoteTargetLead?.let { lead ->
        QuotePackagesDialog(
            lead = lead,
            existingPackages = leadsState.packagesForLead(lead.id),
            businessName = businessName,
            businessId = businessId,
            isOwner = isOwner,
            shareLanguage = shareLanguage,
            activeActorCode = activeActorCode,
            onSavePackages = { pkgs, markSent ->
                leadsViewModel.saveQuotePackages(lead.id, pkgs, markSent, activeActorCode) {
                    onToast("Saved 3-tier quotation for ${lead.clientName}")
                    quoteTargetLead = null
                }
            },
            onConvertWithChoice = { pkgs, chosenPkg ->
                leadsViewModel.saveQuotePackages(lead.id, pkgs, false, activeActorCode) {
                    leadsViewModel.convertLeadToEvent(
                        leadId = lead.id,
                        selectedTierPackage = chosenPkg,
                        enabledGlobalModules = enabledGlobalModules,
                        actor = activeActorCode
                    ) { evId ->
                        quoteTargetLead = null
                        if (evId != null) {
                            onToast("Confirmed ${chosenPkg.tierName} & created event!")
                            onOpenEvent(evId)
                        }
                    }
                }
            },
            onToast = onToast,
            onDismiss = { quoteTargetLead = null },
            clientSignature = proofState?.latestClientSignatureForQuote(lead.id),
            onSaveClientSignature = proofViewModel?.let { vm ->
                { name, bmp ->
                    val existingId = proofState?.latestClientSignatureForQuote(lead.id)?.id
                    vm.saveSignature(
                        refType = SignatureRefType.QUOTE,
                        refId = lead.id,
                        signerRole = "Client",
                        signerName = name,
                        bitmap = bmp,
                        replaceExistingId = existingId,
                        actor = activeActorCode
                    ) {
                        onToast("Client signature saved for ${lead.clientName}")
                    }
                }
            },
            onDeleteClientSignature = proofViewModel?.let { vm ->
                { sigId ->
                    vm.deleteSignature(sigId, activeActorCode) {
                        onToast("Client signature removed")
                    }
                }
            }
        )
    }

    pendingDeleteLead?.let { lead ->
        ConfirmLeadDeleteDialog(
            leadName = lead.clientName,
            onConfirm = {
                leadsViewModel.deleteLead(lead.id, activeActorCode) {
                    onToast("Deleted lead: ${lead.clientName}")
                    pendingDeleteLead = null
                }
            },
            onDismiss = { pendingDeleteLead = null }
        )
    }
}

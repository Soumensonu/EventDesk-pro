package com.example.feature.timeline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.events.ScheduleConstants
import com.example.core.database.events.SubEventEntity
import com.example.core.types.EventRecord
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventFunctionsTab(
    event: EventRecord,
    subEvents: List<SubEventEntity>,
    isOwner: Boolean,
    privacyMasked: Boolean,
    activeActorCode: String,
    scheduleViewModel: ScheduleViewModel,
    onGenerateConsolidatedInvoice: (() -> Unit)? = null,
    onGenerateBeo: (() -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingSubEvent by remember { mutableStateOf<SubEventEntity?>(null) }

    val subEventsTotal = remember(subEvents) {
        subEvents.sumOf { (it.packageAmount ?: 0.0).toLong() }
    }
    val combinedTotal = event.totalBudget + subEventsTotal

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("event_functions_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Owner-only Consolidated Final Bill Card (Privacy Eye masked)
        if (isOwner) {
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    strong = true,
                    goldBorder = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "CONSOLIDATED MULTI-DAY BILL",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.goldAccent
                    )
                    Spacer(Modifier.height(4.dp))
                    CurrencyText(
                        amount = combinedTotal,
                        privacyMasked = privacyMasked,
                        style = EventDeskTypography.displayMedium,
                        color = tokens.goldText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Main Event", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(event.totalBudget, privacyMasked, EventDeskTypography.titleMedium, tokens.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Functions (${subEvents.size})", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(subEventsTotal, privacyMasked, EventDeskTypography.titleMedium, StatusEmerald)
                        }
                    }
                    if (onGenerateConsolidatedInvoice != null) {
                        Spacer(Modifier.height(12.dp))
                        GoldPrimaryButton(
                            text = "Consolidated Invoice PDF",
                            onClick = onGenerateConsolidatedInvoice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_consolidated_invoice_button"),
                            leadingContent = {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = Color(0xFF0B0F1A),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Action Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Functions / Sub-Events (${subEvents.size})",
                        style = EventDeskTypography.titleLarge,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Split multi-day weddings & conferences cleanly",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                Surface(
                    onClick = {
                        editingSubEvent = null
                        showAddEditDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.goldAccent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_function_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Add Function",
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF0B0F1A)
                        )
                    }
                }
            }
        }

        if (onGenerateBeo != null) {
            item {
                Surface(
                    onClick = onGenerateBeo,
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("functions_generate_beo_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Generate BEO (Staff Sheet — No Prices)",
                            style = EventDeskTypography.labelLarge,
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        }

        if (subEvents.isEmpty()) {
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                    Text("No functions added yet", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap + Add Function to schedule Haldi, Mehendi, Sangeet, Wedding, Reception, or conference days.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(subEvents, key = { it.id }) { sub ->
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = sub.title,
                                    style = EventDeskTypography.titleLarge,
                                    color = tokens.textPrimary
                                )
                                sub.guestCount?.takeIf { it > 0 }?.let { g ->
                                    StatusPill(label = "$g Guests", color = StatusEmerald, dotVisible = false)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(sub.eventDate, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                                Spacer(Modifier.width(12.dp))
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${sub.startTime} – ${sub.endTime}", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                            }
                            if (sub.venueHall.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(sub.venueHall, style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                                }
                            }
                            if (isOwner && sub.packageAmount != null && sub.packageAmount > 0.0) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Amount: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(
                                        amount = sub.packageAmount.toLong(),
                                        privacyMasked = privacyMasked,
                                        style = EventDeskTypography.labelLarge,
                                        color = tokens.goldText
                                    )
                                }
                            }
                            if (sub.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(sub.notes, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                        Row {
                            IconButton(onClick = {
                                editingSubEvent = sub
                                showAddEditDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit function", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                scheduleViewModel.deleteSubEvent(sub.id, activeActorCode) {
                                    onToast("Removed ${sub.title}")
                                }
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete function", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditFunctionDialog(
            event = event,
            existing = editingSubEvent,
            isOwner = isOwner,
            nextSortOrder = subEvents.size + 1,
            onDismiss = { showAddEditDialog = false },
            onSave = { entity ->
                scheduleViewModel.saveSubEvent(entity, activeActorCode) { saved ->
                    showAddEditDialog = false
                    onToast("Saved function: ${saved.title}")
                }
            }
        )
    }
}

@Composable
private fun AddEditFunctionDialog(
    event: EventRecord,
    existing: SubEventEntity?,
    isOwner: Boolean,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (SubEventEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var date by remember(existing) { mutableStateOf(existing?.eventDate.orEmpty().ifBlank { "2026-12-12" }) }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime.orEmpty().ifBlank { "10:00" }) }
    var endTime by remember(existing) { mutableStateOf(existing?.endTime.orEmpty().ifBlank { "13:00" }) }
    var guestCountText by remember(existing) { mutableStateOf(existing?.guestCount?.toString().orEmpty()) }
    var venueHall by remember(existing) { mutableStateOf(existing?.venueHall.orEmpty()) }
    var amountText by remember(existing) {
        mutableStateOf(
            existing?.packageAmount?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()
        )
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var showMore by remember(existing) {
        mutableStateOf(
            existing != null && (existing.venueHall.isNotBlank() || existing.packageAmount != null || existing.notes.isNotBlank())
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (existing == null) "Add Function" else "Edit Function",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )

                // Quick Preset Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ScheduleConstants.FUNCTION_PRESETS) { preset ->
                        val selected = title.equals(preset, ignoreCase = true)
                        Surface(
                            onClick = { title = preset },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = preset,
                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Function Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("function_title_input")
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = guestCountText,
                    onValueChange = { guestCountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Guest Count") },
                    placeholder = { Text("e.g. 150") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                MoreDetailsSection(
                    expanded = showMore,
                    onToggle = { showMore = !showMore }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedTextField(
                            value = venueHall,
                            onValueChange = { venueHall = it },
                            label = { Text("Venue / Hall") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isOwner) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Function Amount ₹ (Owner Only)") },
                                placeholder = { Text("Leave blank if included in main package") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes / Decor / Menu Brief") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                EventDeskSheetActions(
                    primaryLabel = if (existing == null) "Save Function" else "Update",
                    primaryEnabled = title.isNotBlank() && date.isNotBlank(),
                    onCancel = onDismiss,
                    onPrimary = {
                        val safeAmount = if (isOwner) amountText.toDoubleOrNull() else existing?.packageAmount
                        onSave(
                            (existing ?: SubEventEntity(
                                id = "",
                                parentEventId = event.id,
                                title = title.trim(),
                                eventDate = date.trim(),
                                startTime = startTime.trim().ifBlank { "10:00" },
                                endTime = endTime.trim().ifBlank { "13:00" },
                                sortOrder = nextSortOrder
                            )).copy(
                                title = title.trim(),
                                eventDate = date.trim(),
                                startTime = startTime.trim().ifBlank { "10:00" },
                                endTime = endTime.trim().ifBlank { "13:00" },
                                guestCount = guestCountText.toIntOrNull(),
                                venueHall = venueHall.trim(),
                                packageAmount = safeAmount,
                                notes = notes.trim()
                            )
                        )
                    }
                )
            }
        }
    }
}

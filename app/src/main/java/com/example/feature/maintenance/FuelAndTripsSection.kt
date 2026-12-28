package com.example.feature.maintenance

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.ops.Batch5Formatters
import com.example.core.database.ops.FuelLogType
import com.example.core.database.ops.FuelTripLogEntity
import com.example.core.types.EventRecord
import com.example.feature.passes.Batch5ViewModel
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FuelAndTripsSection(
    logs: List<FuelTripLogEntity>,
    allEvents: List<EventRecord>,
    lockedEventId: String? = null,
    isOwner: Boolean,
    privacyMasked: Boolean,
    activeActorCode: String,
    batch5ViewModel: Batch5ViewModel,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<FuelTripLogEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<FuelTripLogEntity?>(null) }

    val filteredLogs = remember(logs, lockedEventId) {
        if (lockedEventId == null) logs else logs.filter { it.eventId == lockedEventId }
    }
    val totalLiters = remember(filteredLogs) { filteredLogs.sumOf { it.netFuelLiters } }
    val totalCost = remember(filteredLogs) { filteredLogs.sumOf { it.estimatedCost ?: 0.0 } }
    val eventById = remember(allEvents) { allEvents.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fuel_and_trips_section"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Text("Net Consumed", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    Text(
                        text = "${Batch5Formatters.formatDecimal(totalLiters)} ltr",
                        style = EventDeskTypography.headlineLarge,
                        color = tokens.goldText
                    )
                }
                if (isOwner) {
                    GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                        Text("Est. Fuel Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        CurrencyText(totalCost.toLong(), privacyMasked, EventDeskTypography.headlineLarge, StatusEmerald)
                    }
                } else {
                    GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                        Text("Total Logs", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${filteredLogs.size}", style = EventDeskTypography.headlineLarge, color = StatusEmerald)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fuel & Trip Logs (${filteredLogs.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                Surface(
                    onClick = {
                        editingLog = null
                        showAddEditDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.goldAccent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_fuel_log_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Log", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0B0F1A))
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                    Text("No fuel or trip logs yet", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap + Add Log to track generator diesel hours and vehicle fuel trips in ltr or ml.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                FuelLogCard(
                    log = log,
                    eventTitle = log.eventId?.let { eventById[it]?.title },
                    isOwner = isOwner,
                    privacyMasked = privacyMasked,
                    onEdit = {
                        editingLog = log
                        showAddEditDialog = true
                    },
                    onDelete = { deleteCandidate = log }
                )
            }
        }
    }

    if (showAddEditDialog) {
        AddEditFuelLogDialog(
            allEvents = allEvents,
            lockedEventId = lockedEventId,
            existing = editingLog,
            isOwner = isOwner,
            onDismiss = { showAddEditDialog = false },
            onSave = { entity ->
                batch5ViewModel.saveFuelLog(entity, activeActorCode) { saved ->
                    showAddEditDialog = false
                    onToast("Saved fuel log for ${saved.assetName}")
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Fuel Log?") },
            text = { Text("Remove the log for \"${target.assetName}\" dated ${target.logDate}? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        batch5ViewModel.deleteFuelLog(target.id, activeActorCode) {
                            deleteCandidate = null
                            onToast("Deleted fuel log")
                        }
                    }
                ) { Text("Delete", color = StatusCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun FuelLogCard(
    log: FuelTripLogEntity,
    eventTitle: String?,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val isGen = log.logType == FuelLogType.GENERATOR
    val usageUnit = if (isGen) "hrs" else "km"

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (isGen) Icons.Rounded.LocalGasStation else Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = if (isGen) StatusAmber else tokens.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(log.assetName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(label = if (isGen) "GENERATOR" else "VEHICLE", color = if (isGen) StatusAmber else StatusEmerald, dotVisible = false)
                    Text(log.logDate, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
                if (!eventTitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Event: $eventTitle", style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit fuel log", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete fuel log", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Consumed", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Text(
                    "${Batch5Formatters.formatDecimal(log.netFuelConsumed)} ${log.fuelUnit}",
                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.goldText
                )
                Text(
                    "(${Batch5Formatters.formatDecimal(log.fuelIssued)} out • ${Batch5Formatters.formatDecimal(log.fuelReturned)} ret)",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
            log.usageDelta?.let { delta ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Usage", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    Text(
                        "${Batch5Formatters.formatDecimal(delta)} $usageUnit",
                        style = EventDeskTypography.titleMedium,
                        color = StatusEmerald
                    )
                }
            }
            if (isOwner && log.estimatedCost != null && log.estimatedCost!! > 0.0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("Est. Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    CurrencyText(log.estimatedCost!!.toLong(), privacyMasked, EventDeskTypography.titleMedium, StatusEmerald)
                }
            }
        }
        if (!log.operatorName.isNullOrBlank() || log.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                listOfNotNull(log.operatorName?.let { "Operator: $it" }, log.notes.takeIf { it.isNotBlank() }).joinToString(" • "),
                style = EventDeskTypography.bodyMedium,
                color = tokens.textMuted
            )
        }
    }
}

@Composable
private fun AddEditFuelLogDialog(
    allEvents: List<EventRecord>,
    lockedEventId: String?,
    existing: FuelTripLogEntity?,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onSave: (FuelTripLogEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var logType by remember(existing) { mutableStateOf(existing?.logType ?: FuelLogType.GENERATOR) }
    var assetName by remember(existing) { mutableStateOf(existing?.assetName.orEmpty()) }
    var logDate by remember(existing) { mutableStateOf(existing?.logDate ?: todayIso) }
    var fuelUnit by remember(existing) { mutableStateOf(existing?.fuelUnit ?: "ltr") }
    var issuedText by remember(existing) {
        mutableStateOf(existing?.fuelIssued?.takeIf { it > 0.0 }?.let { Batch5Formatters.formatDecimal(it) }.orEmpty())
    }
    var returnedText by remember(existing) {
        mutableStateOf(existing?.fuelReturned?.takeIf { it > 0.0 }?.let { Batch5Formatters.formatDecimal(it) }.orEmpty())
    }
    var selectedEventId by remember(existing, lockedEventId) { mutableStateOf(existing?.eventId ?: lockedEventId) }
    var meterStartText by remember(existing) { mutableStateOf(existing?.meterStart?.let { Batch5Formatters.formatDecimal(it) }.orEmpty()) }
    var meterEndText by remember(existing) { mutableStateOf(existing?.meterEnd?.let { Batch5Formatters.formatDecimal(it) }.orEmpty()) }
    var rateText by remember(existing) { mutableStateOf(existing?.fuelRatePerUnit?.let { Batch5Formatters.formatDecimal(it) }.orEmpty()) }
    var operatorName by remember(existing) { mutableStateOf(existing?.operatorName.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var showMore by remember(existing) {
        mutableStateOf(
            existing != null && (existing.meterStart != null || existing.fuelRatePerUnit != null || !existing.operatorName.isNullOrBlank() || existing.notes.isNotBlank())
        )
    }

    val eventOptions = remember(allEvents) { listOf<String?>(null) + allEvents.map { it.id } }
    val issuedVal = issuedText.toDoubleOrNull()

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (existing == null) "Add Fuel / Trip Log" else "Edit Fuel Log", style = EventDeskTypography.headlineLarge, color = tokens.goldText)

                // Log Type chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuelLogType.ALL.forEach { t ->
                        val selected = logType == t
                        Surface(
                            onClick = { logType = t },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                if (t == FuelLogType.GENERATOR) "Generator" else "Vehicle",
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = assetName,
                    onValueChange = { assetName = it },
                    label = { Text("Asset Name") },
                    placeholder = { Text(if (logType == FuelLogType.GENERATOR) "e.g. Generator 62kVA" else "e.g. Pickup Van") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fuel_asset_input")
                )

                OutlinedTextField(
                    value = logDate,
                    onValueChange = { logDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Fuel Unit Chips (ltr / ml)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unit:", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    listOf("ltr", "ml").forEach { unit ->
                        val selected = fuelUnit == unit
                        Surface(
                            onClick = { fuelUnit = unit },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                unit,
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = issuedText,
                        onValueChange = { issuedText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Issued ($fuelUnit)") },
                        placeholder = { Text("e.g. 25.5") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = returnedText,
                        onValueChange = { returnedText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Returned ($fuelUnit)") },
                        placeholder = { Text("Optional") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                MoreDetailsSection(expanded = showMore, onToggle = { showMore = !showMore }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                        if (lockedEventId == null && allEvents.isNotEmpty()) {
                            EventDeskDropdownField(
                                label = "Linked Event (Optional)",
                                selectedText = allEvents.firstOrNull { it.id == selectedEventId }?.title ?: "General Fleet",
                                options = eventOptions,
                                optionLabel = { id -> if (id == null) "General Fleet" else allEvents.firstOrNull { it.id == id }?.title ?: id },
                                onSelect = { selectedEventId = it }
                            )
                        }
                        val mUnit = if (logType == FuelLogType.GENERATOR) "hrs" else "km"
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = meterStartText,
                                onValueChange = { meterStartText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Start ($mUnit)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = meterEndText,
                                onValueChange = { meterEndText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("End ($mUnit)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isOwner) {
                            OutlinedTextField(
                                value = rateText,
                                onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Rate per $fuelUnit ₹ (Owner Only)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = operatorName,
                            onValueChange = { operatorName = it },
                            label = { Text("Operator / Driver Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                EventDeskSheetActions(
                    primaryLabel = if (existing == null) "Save Log" else "Update",
                    primaryEnabled = assetName.isNotBlank() && issuedVal != null && issuedVal > 0.0,
                    onCancel = onDismiss,
                    onPrimary = {
                        val safeRate = if (isOwner) rateText.toDoubleOrNull() else existing?.fuelRatePerUnit
                        onSave(
                            (existing ?: FuelTripLogEntity(
                                id = "",
                                assetName = assetName.trim(),
                                logDate = logDate.trim()
                            )).copy(
                                eventId = selectedEventId,
                                assetName = assetName.trim(),
                                logType = logType,
                                logDate = logDate.trim(),
                                fuelUnit = fuelUnit,
                                fuelIssued = issuedVal ?: 0.0,
                                fuelReturned = returnedText.toDoubleOrNull() ?: 0.0,
                                meterStart = meterStartText.toDoubleOrNull(),
                                meterEnd = meterEndText.toDoubleOrNull(),
                                fuelRatePerUnit = safeRate,
                                operatorName = operatorName.trim().ifBlank { null },
                                notes = notes.trim()
                            )
                        )
                    }
                )
            }
        }
    }
}

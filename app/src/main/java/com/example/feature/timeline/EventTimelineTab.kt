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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.events.CueStatus
import com.example.core.database.events.ScheduleConstants
import com.example.core.database.events.SubEventEntity
import com.example.core.database.events.TimelineCueEntity
import com.example.core.database.events.TimelineTimeUtils
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.TimelinePdfGenerator
import com.example.core.types.EventRecord
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventTimelineTab(
    event: EventRecord,
    subEvents: List<SubEventEntity>,
    cues: List<TimelineCueEntity>,
    businessName: String,
    businessId: String,
    shareLanguage: AppLanguage,
    activeActorCode: String,
    scheduleViewModel: ScheduleViewModel,
    onGenerateBeo: (() -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var selectedSubEventId by remember(event.id) { mutableStateOf<String?>(null) } // null = All Functions
    var selectedVendorFilter by remember(event.id) { mutableStateOf("All") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCue by remember { mutableStateOf<TimelineCueEntity?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var customShiftTarget by remember { mutableStateOf<TimelineCueEntity?>(null) }

    val subById = remember(subEvents) { subEvents.associateBy { it.id } }

    val filteredCues = remember(cues, selectedSubEventId, selectedVendorFilter) {
        cues
            .filter { selectedSubEventId == null || it.subEventId == selectedSubEventId }
            .filter { selectedVendorFilter == "All" || it.assignedVendorOrRole.equals(selectedVendorFilter, true) }
            .sortedWith(compareBy({ it.startTimeMinutes }, { it.sortOrder }))
    }

    val delayedCount = remember(cues) { cues.count { it.status == CueStatus.DELAYED } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("event_timeline_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Quick PDF Actions
        item {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Run-of-Show Timeline",
                            style = EventDeskTypography.titleLarge,
                            color = tokens.goldText
                        )
                        Text(
                            text = if (delayedCount > 0) "${cues.size} cues • $delayedCount delayed" else "${cues.size} cues on schedule",
                            style = EventDeskTypography.labelSmall,
                            color = if (delayedCount > 0) StatusCrimson else StatusEmerald
                        )
                    }
                    Surface(
                        onClick = {
                            editingCue = null
                            showAddEditDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.goldAccent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_cue_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Add Cue",
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0B0F1A)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showExportDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_timeline_pdf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Timeline PDF", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                    if (onGenerateBeo != null) {
                        Surface(
                            onClick = onGenerateBeo,
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("timeline_generate_beo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("BEO Sheet", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Sub-Event Filter Chips
        if (subEvents.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChipPill("All Functions", selectedSubEventId == null) {
                            selectedSubEventId = null
                        }
                    }
                    items(subEvents, key = { it.id }) { sub ->
                        FilterChipPill(sub.title, selectedSubEventId == sub.id) {
                            selectedSubEventId = sub.id
                        }
                    }
                }
            }
        }

        // Vendor / Team Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill("All", selectedVendorFilter == "All") { selectedVendorFilter = "All" }
                }
                items(ScheduleConstants.VENDOR_TEAMS) { team ->
                    FilterChipPill(team, selectedVendorFilter == team) { selectedVendorFilter = team }
                }
            }
        }

        if (filteredCues.isEmpty()) {
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                    Text("No timeline cues found", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap + Add Cue to build a live auto-shifting run-of-show schedule for your crew and vendors.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(filteredCues, key = { it.id }) { cue ->
                val statusColor = when (cue.status) {
                    CueStatus.DONE -> StatusEmerald
                    CueStatus.IN_PROGRESS -> StatusAmber
                    CueStatus.DELAYED -> StatusCrimson
                    else -> tokens.goldAccent
                }
                val funcLabel = subById[cue.subEventId]?.title

                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = cue.status == CueStatus.DELAYED,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = TimelineTimeUtils.formatRange(cue.startTimeMinutes, cue.durationMinutes),
                                    style = EventDeskTypography.labelLarge,
                                    color = tokens.goldText
                                )
                                StatusPill(
                                    label = TimelineTimeUtils.formatDuration(cue.durationMinutes),
                                    color = tokens.goldAccent,
                                    dotVisible = false
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(cue.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = cue.assignedVendorOrRole,
                                    style = EventDeskTypography.labelMedium,
                                    color = tokens.textMuted
                                )
                                if (!funcLabel.isNullOrBlank()) {
                                    Text("• $funcLabel", style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                                }
                                if (cue.autoShiftEnabled) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Sync, contentDescription = "Auto-shift enabled", tint = StatusEmerald, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("Auto", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                    }
                                }
                            }
                            if (!cue.locationNote.isNullOrBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(cue.locationNote, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                onClick = {
                                    val next = CueStatus.nextStatus(cue.status)
                                    scheduleViewModel.updateCueStatus(cue.id, next, activeActorCode)
                                },
                                shape = RoundedCornerShape(50),
                                color = statusColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = cue.status,
                                    style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingCue = cue
                                    showAddEditDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit cue", tint = tokens.goldAccent, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = {
                                    scheduleViewModel.deleteCue(cue.id, activeActorCode) {
                                        onToast("Deleted cue")
                                    }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete cue", tint = tokens.textMuted, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 1-Tap Auto-Shift Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShiftChip("-15m", Modifier.weight(1f)) {
                            scheduleViewModel.shiftCue(event.id, cue.id, -15, activeActorCode) { following ->
                                onToast("Shifted this cue and $following following cues by -15 min")
                            }
                        }
                        ShiftChip("+15m", Modifier.weight(1f), highlight = true) {
                            scheduleViewModel.shiftCue(event.id, cue.id, 15, activeActorCode) { following ->
                                onToast("Shifted this cue and $following following cues by +15 min")
                            }
                        }
                        ShiftChip("+30m", Modifier.weight(1f), highlight = true) {
                            scheduleViewModel.shiftCue(event.id, cue.id, 30, activeActorCode) { following ->
                                onToast("Shifted this cue and $following following cues by +30 min")
                            }
                        }
                        ShiftChip("Custom", Modifier.weight(1f)) {
                            customShiftTarget = cue
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditCueDialog(
            event = event,
            subEvents = subEvents,
            existing = editingCue,
            defaultSubEventId = selectedSubEventId,
            nextSortOrder = cues.size + 1,
            onDismiss = { showAddEditDialog = false },
            onSave = { cueEntity ->
                scheduleViewModel.saveCue(cueEntity, activeActorCode) {
                    showAddEditDialog = false
                    onToast("Saved cue: ${cueEntity.title}")
                }
            }
        )
    }

    customShiftTarget?.let { target ->
        CustomShiftDialog(
            cue = target,
            onDismiss = { customShiftTarget = null },
            onApply = { delta ->
                scheduleViewModel.shiftCue(event.id, target.id, delta, activeActorCode) { following ->
                    customShiftTarget = null
                    onToast("Shifted this cue and $following following cues by ${TimelineTimeUtils.formatDelta(delta)}")
                }
            }
        )
    }

    if (showExportDialog) {
        ExportTimelinePdfDialog(
            currentVendor = selectedVendorFilter,
            onDismiss = { showExportDialog = false },
            onExport = { vendorOrAll ->
                val file = TimelinePdfGenerator.generateTimelinePdf(
                    context = context,
                    businessName = businessName,
                    businessId = businessId,
                    event = event,
                    subEvents = subEvents,
                    cues = cues,
                    vendorFilter = vendorOrAll,
                    language = shareLanguage
                )
                TimelinePdfGenerator.sharePdf(
                    context,
                    file,
                    if (vendorOrAll == "All") "Master Run-of-Show Timeline" else "$vendorOrAll Timeline"
                )
                showExportDialog = false
                onToast("Exported $vendorOrAll Timeline PDF (no prices)")
            }
        )
    }
}

@Composable
private fun FilterChipPill(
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
        Text(
            text = label,
            style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ShiftChip(
    label: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) tokens.goldAccent.copy(alpha = 0.16f) else tokens.chipFill,
        border = BorderStroke(1.dp, if (highlight) tokens.goldAccent.copy(alpha = 0.55f) else tokens.subtleBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) tokens.goldText else tokens.textPrimary
            )
        }
    }
}

@Composable
private fun AddEditCueDialog(
    event: EventRecord,
    subEvents: List<SubEventEntity>,
    existing: TimelineCueEntity?,
    defaultSubEventId: String?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (TimelineCueEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var startTimeText by remember(existing) {
        mutableStateOf(
            existing?.let { TimelineTimeUtils.formatMinutes24h(it.startTimeMinutes) } ?: "10:00"
        )
    }
    var durationText by remember(existing) {
        mutableStateOf(existing?.durationMinutes?.toString() ?: "30")
    }
    var assignedTeam by remember(existing) {
        mutableStateOf(existing?.assignedVendorOrRole ?: "Catering")
    }
    var selectedSubId by remember(existing) {
        mutableStateOf(existing?.subEventId ?: defaultSubEventId)
    }
    var locationNote by remember(existing) { mutableStateOf(existing?.locationNote.orEmpty()) }
    var autoShift by remember(existing) { mutableStateOf(existing?.autoShiftEnabled ?: true) }
    var showMore by remember(existing) {
        mutableStateOf(existing != null && (!existing.locationNote.isNullOrBlank() || existing.subEventId != null))
    }

    val subOptions = remember(subEvents) {
        listOf<String?>(null) + subEvents.map { it.id }
    }
    val parsedMinutes = TimelineTimeUtils.parseToMinutes(startTimeText)

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (existing == null) "Add Timeline Cue" else "Edit Cue",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Cue Title") },
                    placeholder = { Text("e.g. Baraat Welcome & Band") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cue_title_input")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTimeText,
                        onValueChange = { startTimeText = it },
                        label = { Text("Start (HH:mm)") },
                        placeholder = { Text("18:30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (min)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                EventDeskDropdownField(
                    label = "Assigned Team / Vendor",
                    selectedText = assignedTeam,
                    options = ScheduleConstants.VENDOR_TEAMS,
                    optionLabel = { it },
                    onSelect = { assignedTeam = it }
                )

                MoreDetailsSection(
                    expanded = showMore,
                    onToggle = { showMore = !showMore }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                        if (subEvents.isNotEmpty()) {
                            EventDeskDropdownField(
                                label = "Sub-Event / Function",
                                selectedText = subEvents.firstOrNull { it.id == selectedSubId }?.title ?: "Main Event (All)",
                                options = subOptions,
                                optionLabel = { id ->
                                    if (id == null) "Main Event (All)"
                                    else subEvents.firstOrNull { it.id == id }?.title ?: id
                                },
                                onSelect = { selectedSubId = it }
                            )
                        }
                        OutlinedTextField(
                            value = locationNote,
                            onValueChange = { locationNote = it },
                            label = { Text("Location / Stage Note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Shift Following Cues", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("When delayed, push later cues automatically", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            Switch(checked = autoShift, onCheckedChange = { autoShift = it })
                        }
                    }
                }

                EventDeskSheetActions(
                    primaryLabel = if (existing == null) "Save Cue" else "Update Cue",
                    primaryEnabled = title.isNotBlank() && parsedMinutes != null,
                    onCancel = onDismiss,
                    onPrimary = {
                        val minutes = parsedMinutes ?: 600
                        val dur = durationText.toIntOrNull()?.coerceAtLeast(5) ?: 30
                        onSave(
                            (existing ?: TimelineCueEntity(
                                id = "",
                                eventId = event.id,
                                title = title.trim(),
                                startTimeMinutes = minutes,
                                sortOrder = nextSortOrder
                            )).copy(
                                subEventId = selectedSubId,
                                title = title.trim(),
                                startTimeMinutes = minutes,
                                durationMinutes = dur,
                                assignedVendorOrRole = assignedTeam,
                                locationNote = locationNote.trim().ifBlank { null },
                                autoShiftEnabled = autoShift
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomShiftDialog(
    cue: TimelineCueEntity,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    val tokens = EventDeskTokens.current
    var minutesText by remember { mutableStateOf("") }
    var isDelay by remember { mutableStateOf(true) }
    val parsed = minutesText.toIntOrNull()?.coerceIn(1, 360)

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Custom Schedule Shift", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text(
                    text = cue.title,
                    style = EventDeskTypography.bodyMedium,
                    color = tokens.textMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChipPill("Delay (+)", isDelay) { isDelay = true }
                    FilterChipPill("Earlier (-)", !isDelay) { isDelay = false }
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Minutes") },
                    placeholder = { Text("e.g. 20 or 45") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                EventDeskSheetActions(
                    primaryLabel = "Shift Cue",
                    primaryEnabled = parsed != null,
                    onCancel = onDismiss,
                    onPrimary = {
                        val mag = parsed ?: return@EventDeskSheetActions
                        onApply(if (isDelay) mag else -mag)
                    }
                )
            }
        }
    }
}

@Composable
private fun ExportTimelinePdfDialog(
    currentVendor: String,
    onDismiss: () -> Unit,
    onExport: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val options = remember { listOf("All") + ScheduleConstants.VENDOR_TEAMS }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Export Timeline PDF", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text(
                    text = "Operational schedule only — zero pricing or billing.",
                    style = EventDeskTypography.labelSmall,
                    color = StatusEmerald
                )
                Spacer(Modifier.height(4.dp))
                options.forEach { opt ->
                    val label = if (opt == "All") "Master Run-of-Show (All Teams)" else "$opt Team Sheet"
                    if (opt == currentVendor) {
                        GoldPrimaryButton(
                            text = label,
                            onClick = { onExport(opt) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Surface(
                            onClick = { onExport(opt) },
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(1.dp, tokens.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = label,
                                style = EventDeskTypography.labelLarge,
                                color = tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.feature.team

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.db.SeedData
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.Locale

private fun filterMoneyInput(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val dotIdx = cleaned.indexOf('.')
    return if (dotIdx == -1) cleaned
    else cleaned.substring(0, dotIdx + 1) + cleaned.substring(dotIdx + 1).replace(".", "").take(2)
}

private fun Double?.toBlankOrPlainString(): String {
    if (this == null || this <= 0.0) return ""
    return if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()
}

@Composable
private fun teamFieldColors() = EventDeskTokens.current.let { tokens ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.goldAccent,
        unfocusedBorderColor = tokens.glassBorder,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedLabelColor = tokens.goldText,
        unfocusedLabelColor = tokens.textMuted,
        focusedContainerColor = tokens.glassFill,
        unfocusedContainerColor = tokens.glassFill
    )
}

@Composable
fun AddEditCrewDialog(
    editingCrew: CrewMemberEntity?,
    isOwner: Boolean,
    activeActorCode: String,
    onSave: (CrewMemberEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember(editingCrew?.id) { mutableStateOf(editingCrew?.name.orEmpty()) }
    var phone by remember(editingCrew?.id) { mutableStateOf(editingCrew?.phone.orEmpty()) }
    var role by remember(editingCrew?.id) { mutableStateOf(editingCrew?.role ?: "Helper") }
    var payType by remember(editingCrew?.id) { mutableStateOf(editingCrew?.payType ?: "Full-Day") }
    var defaultRateText by remember(editingCrew?.id) { mutableStateOf(editingCrew?.defaultRate.toBlankOrPlainString()) }
    var notes by remember(editingCrew?.id) { mutableStateOf(editingCrew?.notes.orEmpty()) }
    var showMore by remember(editingCrew?.id) {
        mutableStateOf(
            editingCrew != null && (
                (isOwner && editingCrew.defaultRate != null && editingCrew.defaultRate > 0.0) ||
                    editingCrew.notes.isNotBlank()
                )
        )
    }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(name, phone, role, payType, defaultRateText, notes, editingCrew) {
        if (editingCrew == null) {
            name.isNotBlank() || phone.isNotBlank() || defaultRateText.isNotBlank() || notes.isNotBlank()
        } else {
            name != editingCrew.name || phone != editingCrew.phone || role != editingCrew.role ||
                payType != editingCrew.payType || defaultRateText != editingCrew.defaultRate.toBlankOrPlainString() ||
                notes != editingCrew.notes
        }
    }

    fun requestClose() {
        if (hasUnsavedChanges) showDiscardConfirm = true else onDismiss()
    }

    Dialog(
        onDismissRequest = ::requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
        ) {
            ModalSheetHeader(
                title = if (editingCrew == null) "Add Crew Member" else "Edit Crew Member",
                subtitle = "Basic details first — rates stay optional & Owner-only",
                onClose = ::requestClose,
                closeTestTag = "crew_dialog_close"
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g., Ramesh Halwai") },
                    singleLine = true,
                    colors = teamFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crew_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    placeholder = { Text("+91 98XXX XXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = teamFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crew_phone_input")
                )

                EventDeskDropdownField(
                    label = "Primary Role",
                    selectedText = role,
                    options = CREW_ROLES,
                    optionLabel = { it },
                    onSelect = { role = it },
                    testTag = "crew_role_dropdown"
                )

                MoreDetailsSection(
                    expanded = showMore,
                    onToggle = { showMore = !showMore },
                    collapsedLabel = "More Details (Optional)",
                    testTag = "crew_more_details_toggle"
                ) {
                    if (isOwner) {
                        EventDeskDropdownField(
                            label = "Pay Type (Owner Only)",
                            selectedText = payType,
                            options = CREW_PAY_TYPES,
                            optionLabel = { it },
                            onSelect = { payType = it },
                            testTag = "crew_pay_type_dropdown"
                        )
                        OutlinedTextField(
                            value = defaultRateText,
                            onValueChange = { defaultRateText = filterMoneyInput(it) },
                            label = { Text("Default Rate ₹ (Owner Only)") },
                            placeholder = { Text("Leave blank if flexible") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = teamFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("crew_rate_input")
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Skills / Notes") },
                        placeholder = { Text("Uniform size, specialty, license...") },
                        minLines = 2,
                        colors = teamFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = if (editingCrew == null) "Save Crew" else "Update Crew",
                primaryEnabled = name.trim().isNotEmpty(),
                onCancel = ::requestClose,
                onPrimary = {
                    val parsedRate = if (isOwner) {
                        defaultRateText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                    } else editingCrew?.defaultRate

                    val entity = CrewMemberEntity(
                        id = editingCrew?.id.orEmpty(),
                        workspaceId = editingCrew?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = editingCrew?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = activeActorCode,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        name = name.trim(),
                        phone = phone.trim(),
                        role = role,
                        payType = if (isOwner) payType else (editingCrew?.payType ?: "Full-Day"),
                        defaultRate = parsedRate,
                        isActive = editingCrew?.isActive ?: true,
                        notes = notes.trim()
                    )
                    onSave(entity)
                },
                primaryTestTag = "crew_save_button",
                cancelTestTag = "crew_cancel_button"
            )
        }
    }

    if (showDiscardConfirm) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscardConfirm = false
                onDismiss()
            },
            onKeepEditing = { showDiscardConfirm = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignEditShiftDialog(
    editingAssignment: CrewAssignmentEntity?,
    initialEventId: String?,
    initialDateIso: String,
    initialCrewMemberId: String? = null,
    events: List<EventRecord>,
    teamState: TeamPlanningDataState,
    isOwner: Boolean,
    activeActorCode: String,
    onSave: (CrewAssignmentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    val eventsById = remember(events) { events.associateBy { it.id } }

    var selectedEventId by remember(editingAssignment?.id, initialEventId, events) {
        mutableStateOf(editingAssignment?.eventId ?: initialEventId ?: events.firstOrNull()?.id.orEmpty())
    }
    var shiftDateIso by remember(editingAssignment?.id, initialDateIso) {
        mutableStateOf(editingAssignment?.shiftDate ?: initialDateIso)
    }
    var selectedCrewId by remember(editingAssignment?.id, initialCrewMemberId, teamState.crewMembers) {
        mutableStateOf(
            editingAssignment?.crewMemberId
                ?: initialCrewMemberId
                ?: teamState.crewMembers.firstOrNull()?.id.orEmpty()
        )
    }
    var startTime by remember(editingAssignment?.id) { mutableStateOf(editingAssignment?.startTime ?: "09:00") }
    var endTime by remember(editingAssignment?.id) { mutableStateOf(editingAssignment?.endTime ?: "18:00") }
    var dutyRole by remember(editingAssignment?.id, selectedCrewId) {
        mutableStateOf(
            editingAssignment?.dutyRole
                ?: teamState.crewById(selectedCrewId)?.role
                ?: "Helper"
        )
    }
    var reportingLocation by remember(editingAssignment?.id, selectedEventId) {
        mutableStateOf(
            editingAssignment?.reportingLocation
                ?: eventsById[selectedEventId]?.venue.orEmpty()
        )
    }
    var isTeamLeader by remember(editingAssignment?.id) { mutableStateOf(editingAssignment?.isTeamLeader ?: false) }
    var status by remember(editingAssignment?.id) { mutableStateOf(editingAssignment?.status ?: "Assigned") }
    var agreedPayText by remember(editingAssignment?.id) {
        mutableStateOf(editingAssignment?.agreedPay.toBlankOrPlainString())
    }
    var advancePaidText by remember(editingAssignment?.id) {
        mutableStateOf(editingAssignment?.advancePaid.takeIf { it != null && it > 0.0 }.toBlankOrPlainString())
    }
    var notes by remember(editingAssignment?.id) { mutableStateOf(editingAssignment?.notes.orEmpty()) }
    var showMore by remember(editingAssignment?.id) {
        mutableStateOf(
            editingAssignment != null && (
                (isOwner && ((editingAssignment.agreedPay ?: 0.0) > 0.0 || editingAssignment.advancePaid > 0.0)) ||
                    editingAssignment.notes.isNotBlank()
                )
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val selectedEvent = eventsById[selectedEventId]
    val selectedCrew = teamState.crewById(selectedCrewId)

    val liveConflicts = remember(
        teamState.assignments,
        selectedCrewId,
        shiftDateIso,
        startTime,
        endTime,
        selectedEventId,
        editingAssignment?.id
    ) {
        if (selectedCrewId.isBlank() || selectedEventId.isBlank()) emptyList()
        else teamState.checkCandidateConflicts(
            crewMemberId = selectedCrewId,
            shiftDate = shiftDateIso,
            startTime = startTime,
            endTime = endTime,
            eventId = selectedEventId,
            excludeAssignmentId = editingAssignment?.id
        )
    }

    val crewDropdownLabel: (CrewMemberEntity) -> String = { member ->
        val conflicts = teamState.checkCandidateConflicts(
            crewMemberId = member.id,
            shiftDate = shiftDateIso,
            startTime = startTime,
            endTime = endTime,
            eventId = selectedEventId,
            excludeAssignmentId = editingAssignment?.id
        )
        val avail = when {
            conflicts.isNotEmpty() -> "⚠ Conflict"
            teamState.assignments.any { it.crewMemberId == member.id && it.shiftDate == shiftDateIso && it.status != "Absent" } -> "Booked"
            else -> "✓ Free"
        }
        "${member.name} (${member.role}) • $avail"
    }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(context, { _, hour, minute ->
            onPicked(String.format(Locale.US, "%02d:%02d", hour, minute))
        }, h, m, true).show()
    }

    val hasUnsavedChanges = remember(
        editingAssignment, selectedEventId, shiftDateIso, selectedCrewId,
        startTime, endTime, dutyRole, reportingLocation, isTeamLeader,
        status, agreedPayText, advancePaidText, notes
    ) {
        if (editingAssignment == null) {
            notes.isNotBlank() || agreedPayText.isNotBlank() || advancePaidText.isNotBlank() || isTeamLeader
        } else {
            selectedEventId != editingAssignment.eventId || shiftDateIso != editingAssignment.shiftDate ||
                selectedCrewId != editingAssignment.crewMemberId || startTime != editingAssignment.startTime ||
                endTime != editingAssignment.endTime || dutyRole != editingAssignment.dutyRole ||
                reportingLocation != editingAssignment.reportingLocation || isTeamLeader != editingAssignment.isTeamLeader ||
                status != editingAssignment.status || notes != editingAssignment.notes ||
                agreedPayText != editingAssignment.agreedPay.toBlankOrPlainString() ||
                advancePaidText != editingAssignment.advancePaid.takeIf { it > 0.0 }.toBlankOrPlainString()
        }
    }

    fun requestClose() {
        if (hasUnsavedChanges) showDiscardConfirm = true else onDismiss()
    }

    Dialog(
        onDismissRequest = ::requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .heightIn(max = 720.dp)
        ) {
            ModalSheetHeader(
                title = if (editingAssignment == null) "Assign Crew Shift" else "Edit Crew Shift",
                subtitle = "Live overlap check runs automatically before saving",
                onClose = ::requestClose,
                closeTestTag = "shift_dialog_close"
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (events.isEmpty() || teamState.crewMembers.isEmpty()) {
                    Surface(
                        color = StatusAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (teamState.crewMembers.isEmpty())
                                "Add at least one crew member in the Crew Roster tab first."
                            else "Create an event before assigning shifts.",
                            style = EventDeskTypography.bodyMedium,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    EventDeskDropdownField(
                        label = "Event",
                        selectedText = selectedEvent?.title ?: "Select event",
                        options = events,
                        optionLabel = { "${it.title} (${it.startDate})" },
                        onSelect = { ev ->
                            selectedEventId = ev.id
                            if (reportingLocation.isBlank()) reportingLocation = ev.venue
                        },
                        testTag = "shift_event_dropdown"
                    )

                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("shift_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Shift Date", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text(TeamDateUtils.formatDisplay(shiftDateIso), style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            }
                            Text("Change", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                        }
                    }

                    EventDeskDropdownField(
                        label = "Crew Member",
                        selectedText = selectedCrew?.let(crewDropdownLabel) ?: "Select crew member",
                        options = teamState.crewMembers,
                        optionLabel = crewDropdownLabel,
                        onSelect = { member ->
                            selectedCrewId = member.id
                            if (editingAssignment == null) {
                                dutyRole = member.role
                            }
                        },
                        testTag = "shift_crew_dropdown"
                    )

                    // Live availability / double-booking indicator
                    if (liveConflicts.isNotEmpty()) {
                        val conflictNames = liveConflicts
                            .map { eventsById[it.eventId]?.title ?: "another event" }
                            .distinct()
                            .joinToString(", ")
                        Surface(
                            color = StatusCrimson.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Double-booking warning: ${selectedCrew?.name ?: "Crew"} overlaps $conflictNames (${liveConflicts.first().startTime}–${liveConflicts.first().endTime}).",
                                    style = EventDeskTypography.labelMedium,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    } else if (selectedCrew != null) {
                        Surface(
                            color = StatusEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = "FREE", color = StatusEmerald, dotVisible = true)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${selectedCrew.name} has no overlapping shift on this date.",
                                    style = EventDeskTypography.labelMedium,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { pickTime(startTime) { startTime = it } },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.glassFill,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("shift_start_time_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Start", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text(startTime, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                }
                            }
                        }
                        Surface(
                            onClick = { pickTime(endTime) { endTime = it } },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.glassFill,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("shift_end_time_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("End", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text(endTime, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                }
                            }
                        }
                    }

                    EventDeskDropdownField(
                        label = "Duty Role",
                        selectedText = dutyRole,
                        options = CREW_ROLES,
                        optionLabel = { it },
                        onSelect = { dutyRole = it },
                        testTag = "shift_role_dropdown"
                    )

                    OutlinedTextField(
                        value = reportingLocation,
                        onValueChange = { reportingLocation = it },
                        label = { Text("Reporting Location") },
                        placeholder = { Text("e.g., Main Gate / Service Kitchen") },
                        singleLine = true,
                        colors = teamFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, if (isTeamLeader) tokens.goldAccent else tokens.glassBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (isTeamLeader) tokens.goldAccent else tokens.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Mark as Team Leader", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("Phone shown on shared Duty Sheets", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                            Switch(
                                checked = isTeamLeader,
                                onCheckedChange = { isTeamLeader = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF0B0F1A),
                                    checkedTrackColor = tokens.goldAccent
                                ),
                                modifier = Modifier.testTag("shift_team_leader_switch")
                            )
                        }
                    }

                    EventDeskDropdownField(
                        label = "Status",
                        selectedText = status,
                        options = SHIFT_STATUSES,
                        optionLabel = { it },
                        onSelect = { status = it },
                        testTag = "shift_status_dropdown"
                    )

                    MoreDetailsSection(
                        expanded = showMore,
                        onToggle = { showMore = !showMore },
                        collapsedLabel = "More Details (Optional)",
                        testTag = "shift_more_details_toggle"
                    ) {
                        if (isOwner) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = agreedPayText,
                                    onValueChange = { agreedPayText = filterMoneyInput(it) },
                                    label = { Text("Agreed Pay ₹") },
                                    placeholder = { Text(selectedCrew?.defaultRate.toBlankOrPlainString().ifBlank { "Optional" }) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = teamFieldColors(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("shift_agreed_pay_input")
                                )
                                OutlinedTextField(
                                    value = advancePaidText,
                                    onValueChange = { advancePaidText = filterMoneyInput(it) },
                                    label = { Text("Advance Paid ₹") },
                                    placeholder = { Text("0") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = teamFieldColors(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("shift_advance_input")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Special Instructions") },
                            placeholder = { Text("Dress code, gate pass, prep note...") },
                            minLines = 2,
                            colors = teamFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            EventDeskSheetActions(
                primaryLabel = if (liveConflicts.isNotEmpty()) "Save Anyway" else if (editingAssignment == null) "Assign Shift" else "Update Shift",
                primaryEnabled = selectedEventId.isNotBlank() && selectedCrewId.isNotBlank(),
                onCancel = ::requestClose,
                onPrimary = {
                    val agreedPayVal = if (isOwner) {
                        agreedPayText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                    } else editingAssignment?.agreedPay
                    val advanceVal = if (isOwner) {
                        advancePaidText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    } else (editingAssignment?.advancePaid ?: 0.0)

                    val entity = CrewAssignmentEntity(
                        id = editingAssignment?.id.orEmpty(),
                        workspaceId = editingAssignment?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = editingAssignment?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = activeActorCode,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        eventId = selectedEventId,
                        crewMemberId = selectedCrewId,
                        shiftDate = shiftDateIso,
                        startTime = startTime,
                        endTime = endTime,
                        reportingLocation = reportingLocation.trim(),
                        dutyRole = dutyRole,
                        isTeamLeader = isTeamLeader,
                        status = status,
                        agreedPay = agreedPayVal,
                        advancePaid = advanceVal,
                        notes = notes.trim()
                    )
                    onSave(entity)
                },
                primaryTestTag = "shift_save_button",
                cancelTestTag = "shift_cancel_button"
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = TeamDateUtils.isoToEpoch(shiftDateIso) ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { shiftDateIso = TeamDateUtils.epochToIso(it) }
                    showDatePicker = false
                }) {
                    Text("Select", color = tokens.goldText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = tokens.textMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDiscardConfirm) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscardConfirm = false
                onDismiss()
            },
            onKeepEditing = { showDiscardConfirm = false }
        )
    }
}

@Composable
fun ConfirmTeamDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.bgBottom,
        title = { Text(title, style = EventDeskTypography.titleLarge, color = tokens.textPrimary) },
        text = { Text(message, style = EventDeskTypography.bodyMedium, color = tokens.textMuted) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White),
                modifier = Modifier.testTag("team_delete_confirm_button")
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.goldText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun ShareDutyPlanDialog(
    title: String,
    subtitle: String,
    shareLanguage: AppLanguage,
    onShareWhatsApp: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            ModalSheetHeader(
                title = title,
                subtitle = subtitle,
                onClose = onDismiss
            )
            Surface(
                color = StatusEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Safe to share • Language: ${shareLanguage.englishName} • No prices, billing, or crew pay included.",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        onShareWhatsApp()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = StatusEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("share_duty_whatsapp_button")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("WhatsApp", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = {
                        onSharePdf()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.goldAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("share_duty_pdf_button")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("A4 PDF", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

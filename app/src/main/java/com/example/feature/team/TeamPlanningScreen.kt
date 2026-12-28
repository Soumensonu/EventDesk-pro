package com.example.feature.team

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.DutySheetPdfGenerator
import com.example.core.types.EventRecord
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamPlanningScreen(
    teamState: TeamPlanningDataState,
    teamViewModel: TeamPlanningViewModel,
    allEvents: List<EventRecord>,
    businessName: String,
    businessId: String,
    isOwner: Boolean,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    activeActorCode: String,
    onOpenEvent: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Schedule, 1 = Crew Roster, 2 = Shift Assignments
    var selectedDateIso by remember { mutableStateOf(TeamDateUtils.todayIso()) }
    var selectedRoleFilter by remember { mutableStateOf("All") }
    var showDatePicker by remember { mutableStateOf(false) }

    var showCrewDialog by remember { mutableStateOf(false) }
    var editingCrew by remember { mutableStateOf<CrewMemberEntity?>(null) }
    var pendingDeleteCrew by remember { mutableStateOf<CrewMemberEntity?>(null) }

    var showShiftDialog by remember { mutableStateOf(false) }
    var editingShift by remember { mutableStateOf<CrewAssignmentEntity?>(null) }
    var prefillShiftEventId by remember { mutableStateOf<String?>(null) }
    var prefillShiftCrewId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteShift by remember { mutableStateOf<CrewAssignmentEntity?>(null) }

    var showShareDayDialog by remember { mutableStateOf(false) }

    val eventsById = remember(allEvents) { allEvents.associateBy { it.id } }
    val dayAssignments = remember(teamState.assignments, selectedDateIso) {
        teamState.assignmentsForDate(selectedDateIso)
    }
    val dayConflicts = remember(teamState.assignments, teamState.crewMembers, selectedDateIso, eventsById) {
        teamState.conflictsForDate(selectedDateIso, eventsById)
    }

    val quickDateOptions = remember {
        listOf(
            0 to "Today",
            1 to "+1d",
            2 to "+2d",
            3 to "+3d"
        ).map { (offset, label) -> TeamDateUtils.offsetIso(offset) to label }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("team_planning_screen")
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("team_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Team Planning", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                        Text(
                            text = "${teamState.crewMembers.size} crew • ${dayAssignments.size} shifts on ${TeamDateUtils.formatShort(selectedDateIso)}",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    if (selectedTab == 1) {
                        IconButton(
                            onClick = {
                                editingCrew = null
                                showCrewDialog = true
                            },
                            modifier = Modifier.testTag("team_header_add_crew")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add crew", tint = tokens.goldAccent)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                editingShift = null
                                prefillShiftEventId = allEvents.firstOrNull()?.id
                                prefillShiftCrewId = null
                                showShiftDialog = true
                            },
                            modifier = Modifier.testTag("team_header_assign_shift")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Assign shift", tint = tokens.goldAccent)
                        }
                    }
                }

                // 3 Sub-Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Schedule", "Crew Roster", "Assignments").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (active) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("team_tab_$idx")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color(0xFF0B0F1A) else tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            // SUB-TAB 1: SCHEDULE (Date View)
            0 -> {
                val activeEventsForDate = remember(allEvents, dayAssignments, selectedDateIso) {
                    val assignedIds = dayAssignments.map { it.eventId }.toSet()
                    allEvents.filter { ev ->
                        ev.id in assignedIds || TeamDateUtils.eventCoversIsoDate(ev, selectedDateIso)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        DateSelectorStrip(
                            selectedDateIso = selectedDateIso,
                            quickOptions = quickDateOptions,
                            onSelectDate = { selectedDateIso = it },
                            onOpenCalendar = { showDatePicker = true }
                        )
                    }

                    // Live Double-Booking Conflict Alert Banner
                    if (dayConflicts.isNotEmpty()) {
                        item {
                            ConflictAlertBanner(conflicts = dayConflicts)
                        }
                    }

                    // Share Day Duty Plan Button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GoldPrimaryButton(
                                text = "Share Day Duty Plan",
                                onClick = { showShareDayDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_day_duty_plan_button"),
                                leadingContent = {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                                }
                            )
                            Surface(
                                onClick = {
                                    editingShift = null
                                    prefillShiftEventId = activeEventsForDate.firstOrNull()?.id ?: allEvents.firstOrNull()?.id
                                    prefillShiftCrewId = null
                                    showShiftDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.chipFill,
                                border = BorderStroke(1.dp, tokens.glassBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("quick_assign_shift_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Assign", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                                }
                            }
                        }
                    }

                    if (activeEventsForDate.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(20.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "No events scheduled on ${TeamDateUtils.formatDisplay(selectedDateIso)}",
                                        style = EventDeskTypography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pick another date or tap Assign to schedule crew shifts.",
                                        style = EventDeskTypography.bodyMedium,
                                        color = tokens.textMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(activeEventsForDate, key = { it.id }) { event ->
                            val eventShifts = dayAssignments.filter { it.eventId == event.id }
                            val leader = eventShifts.firstOrNull { it.isTeamLeader }?.let { teamState.crewById(it.crewMemberId) }
                            val firstStart = eventShifts.minOfOrNull { it.startTime }
                            val lastEnd = eventShifts.maxOfOrNull { it.endTime }

                            GlassCard(
                                cornerRadius = 20.dp,
                                strong = true,
                                onClick = { onOpenEvent(event.id) },
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = event.title,
                                            style = EventDeskTypography.titleLarge,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = event.venue,
                                            style = EventDeskTypography.labelMedium,
                                            color = tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusPill(
                                        label = "${eventShifts.size} CREW",
                                        color = if (eventShifts.isEmpty()) StatusAmber else StatusEmerald,
                                        dotVisible = false
                                    )
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (leader != null) {
                                        StatusPill(
                                            label = "TL: ${leader.name}",
                                            color = tokens.goldAccent,
                                            dotVisible = false
                                        )
                                    }
                                    if (firstStart != null && lastEnd != null) {
                                        StatusPill(
                                            label = "$firstStart–$lastEnd",
                                            color = StatusSapphire,
                                            dotVisible = false
                                        )
                                    }
                                }

                                if (eventShifts.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    eventShifts.forEach { asg ->
                                        val member = teamState.crewById(asg.crewMemberId)
                                        val hasConflict = dayConflicts.any { it.crewMemberId == asg.crewMemberId }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = member?.name ?: "Crew",
                                                        style = EventDeskTypography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = tokens.textPrimary
                                                    )
                                                    if (asg.isTeamLeader) {
                                                        Spacer(Modifier.width(4.dp))
                                                        Icon(Icons.Rounded.Star, contentDescription = "Team Leader", tint = tokens.goldAccent, modifier = Modifier.size(14.dp))
                                                    }
                                                    if (hasConflict) {
                                                        Spacer(Modifier.width(6.dp))
                                                        StatusPill(label = "CONFLICT", color = StatusCrimson, dotVisible = false)
                                                    }
                                                }
                                                Text(
                                                    text = "${asg.dutyRole} • ${asg.startTime}–${asg.endTime} • ${asg.status}",
                                                    style = EventDeskTypography.labelSmall,
                                                    color = tokens.textMuted
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val nextStatus = if (asg.status == "Present") "Absent" else "Present"
                                                    teamViewModel.updateAssignmentStatus(asg.id, nextStatus, activeActorCode) {
                                                        onToast("${member?.name ?: "Crew"} marked $nextStatus")
                                                    }
                                                }
                                            ) {
                                                StatusPill(
                                                    label = if (asg.status == "Present") "P" else "MARK",
                                                    color = if (asg.status == "Present") StatusEmerald else tokens.goldAccent,
                                                    dotVisible = false
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            editingShift = null
                                            prefillShiftEventId = event.id
                                            prefillShiftCrewId = null
                                            showShiftDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Assign Crew", color = tokens.goldText, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                val file = DutySheetPdfGenerator.generateEventDutySheet(
                                                    context = context,
                                                    businessName = businessName,
                                                    businessId = businessId,
                                                    event = event,
                                                    assignments = eventShifts,
                                                    crewById = teamState::crewById,
                                                    language = shareLanguage
                                                )
                                                DutySheetPdfGenerator.sharePdf(context, file, "${event.title} Duty Sheet")
                                            }.onFailure {
                                                onToast("Unable to export Duty Sheet PDF")
                                            }
                                        }
                                    ) {
                                        Text("Duty PDF", color = StatusEmerald, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SUB-TAB 2: CREW ROSTER (Directory)
            1 -> {
                val filteredCrew = remember(teamState.crewMembers, selectedRoleFilter) {
                    if (selectedRoleFilter == "All") teamState.crewMembers
                    else teamState.crewMembers.filter { it.role.equals(selectedRoleFilter, ignoreCase = true) }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        DateSelectorStrip(
                            selectedDateIso = selectedDateIso,
                            quickOptions = quickDateOptions,
                            onSelectDate = { selectedDateIso = it },
                            onOpenCalendar = { showDatePicker = true }
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CREW_FILTER_ROLES) { role ->
                                val selected = role == selectedRoleFilter
                                Surface(
                                    onClick = { selectedRoleFilter = role },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) tokens.goldAccent else tokens.chipFill,
                                    border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = role,
                                        style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        GoldPrimaryButton(
                            text = "+ Add Crew Member",
                            onClick = {
                                editingCrew = null
                                showCrewDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_crew_member_button")
                        )
                    }

                    if (filteredCrew.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(20.dp)) {
                                Text(
                                    text = "No crew members match \"$selectedRoleFilter\".",
                                    style = EventDeskTypography.bodyMedium,
                                    color = tokens.textMuted
                                )
                            }
                        }
                    } else {
                        items(filteredCrew, key = { it.id }) { member ->
                            val avail = teamState.availabilityForCrewOnDate(member.id, selectedDateIso, eventsById)
                            CrewRosterCard(
                                member = member,
                                availability = avail,
                                isOwner = isOwner,
                                privacyMasked = privacyMasked,
                                onCall = { TeamShareFormatter.launchDial(context, member.phone, onToast) },
                                onWhatsApp = {
                                    val msg = "Hello ${member.name}, checking your availability for ${TeamDateUtils.formatDisplay(selectedDateIso)}."
                                    TeamShareFormatter.launchWhatsApp(context, member.phone, msg, onToast)
                                },
                                onAssign = {
                                    editingShift = null
                                    prefillShiftEventId = allEvents.firstOrNull()?.id
                                    prefillShiftCrewId = member.id
                                    showShiftDialog = true
                                },
                                onEdit = {
                                    editingCrew = member
                                    showCrewDialog = true
                                },
                                onDelete = { pendingDeleteCrew = member }
                            )
                        }
                    }
                }
            }

            // SUB-TAB 3: SHIFT ASSIGNMENTS
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GoldPrimaryButton(
                            text = "+ Assign New Shift",
                            onClick = {
                                editingShift = null
                                prefillShiftEventId = allEvents.firstOrNull()?.id
                                prefillShiftCrewId = null
                                showShiftDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assign_new_shift_button")
                        )
                    }

                    if (teamState.assignments.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(20.dp)) {
                                Text(
                                    text = "No shift assignments yet. Tap Assign New Shift above to schedule your team.",
                                    style = EventDeskTypography.bodyMedium,
                                    color = tokens.textMuted
                                )
                            }
                        }
                    } else {
                        items(teamState.assignments, key = { it.id }) { asg ->
                            val member = teamState.crewById(asg.crewMemberId)
                            val ev = eventsById[asg.eventId]
                            val hasConflict = teamState.checkCandidateConflicts(
                                crewMemberId = asg.crewMemberId,
                                shiftDate = asg.shiftDate,
                                startTime = asg.startTime,
                                endTime = asg.endTime,
                                eventId = asg.eventId,
                                excludeAssignmentId = asg.id
                            ).isNotEmpty()
                            val leaderShift = teamState.assignmentsForEvent(asg.eventId)
                                .firstOrNull { it.isTeamLeader && it.shiftDate == asg.shiftDate }
                            val leaderMember = leaderShift?.let { teamState.crewById(it.crewMemberId) }

                            ShiftAssignmentCard(
                                assignment = asg,
                                crewMember = member,
                                eventTitle = ev?.title ?: "Event",
                                eventVenue = ev?.venue.orEmpty(),
                                hasConflict = hasConflict,
                                isOwner = isOwner,
                                privacyMasked = privacyMasked,
                                onToggleAttendance = { nextStatus ->
                                    teamViewModel.updateAssignmentStatus(asg.id, nextStatus, activeActorCode) {
                                        onToast("Marked ${member?.name ?: "Crew"} as $nextStatus")
                                    }
                                },
                                onWhatsApp = {
                                    val msg = TeamShareFormatter.buildIndividualDutyMessage(
                                        language = shareLanguage,
                                        crewName = member?.name ?: "Team Member",
                                        eventTitle = ev?.title ?: "Event",
                                        venue = ev?.venue.orEmpty(),
                                        shiftDateIso = asg.shiftDate,
                                        startTime = asg.startTime,
                                        endTime = asg.endTime,
                                        dutyRole = asg.dutyRole,
                                        reportingLocation = asg.reportingLocation,
                                        isTeamLeader = asg.isTeamLeader,
                                        teamLeaderName = leaderMember?.name,
                                        teamLeaderPhone = leaderMember?.phone,
                                        notes = asg.notes
                                    )
                                    TeamShareFormatter.launchWhatsApp(context, member?.phone.orEmpty(), msg, onToast)
                                },
                                onEdit = {
                                    editingShift = asg
                                    showShiftDialog = true
                                },
                                onDelete = { pendingDeleteShift = asg }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = TeamDateUtils.isoToEpoch(selectedDateIso) ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { selectedDateIso = TeamDateUtils.epochToIso(it) }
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

    if (showCrewDialog) {
        AddEditCrewDialog(
            editingCrew = editingCrew,
            isOwner = isOwner,
            activeActorCode = activeActorCode,
            onSave = { member ->
                teamViewModel.saveCrewMember(member, activeActorCode) {
                    onToast("Saved crew member: ${member.name}")
                    showCrewDialog = false
                    editingCrew = null
                }
            },
            onDismiss = {
                showCrewDialog = false
                editingCrew = null
            }
        )
    }

    if (showShiftDialog) {
        AssignEditShiftDialog(
            editingAssignment = editingShift,
            initialEventId = prefillShiftEventId,
            initialDateIso = selectedDateIso,
            initialCrewMemberId = prefillShiftCrewId,
            events = allEvents,
            teamState = teamState,
            isOwner = isOwner,
            activeActorCode = activeActorCode,
            onSave = { asg ->
                teamViewModel.saveAssignment(asg, activeActorCode) {
                    onToast("Saved shift assignment")
                    showShiftDialog = false
                    editingShift = null
                }
            },
            onDismiss = {
                showShiftDialog = false
                editingShift = null
            }
        )
    }

    pendingDeleteCrew?.let { member ->
        ConfirmTeamDeleteDialog(
            title = "Remove crew member?",
            message = "This removes ${member.name} from the directory and deletes their linked shift assignments.",
            onConfirm = {
                teamViewModel.deleteCrewMember(member.id, activeActorCode) {
                    onToast("Removed ${member.name}")
                    pendingDeleteCrew = null
                }
            },
            onDismiss = { pendingDeleteCrew = null }
        )
    }

    pendingDeleteShift?.let { asg ->
        val name = teamState.crewById(asg.crewMemberId)?.name ?: "crew member"
        ConfirmTeamDeleteDialog(
            title = "Delete shift assignment?",
            message = "Remove $name's ${asg.dutyRole} shift on ${TeamDateUtils.formatDisplay(asg.shiftDate)}?",
            onConfirm = {
                teamViewModel.deleteAssignment(asg.id, activeActorCode) {
                    onToast("Removed shift assignment")
                    pendingDeleteShift = null
                }
            },
            onDismiss = { pendingDeleteShift = null }
        )
    }

    if (showShareDayDialog) {
        ShareDutyPlanDialog(
            title = "Share Day Duty Plan",
            subtitle = "${TeamDateUtils.formatDisplay(selectedDateIso)} • ${dayAssignments.size} shifts",
            shareLanguage = shareLanguage,
            onShareWhatsApp = {
                val msg = TeamShareFormatter.buildDayDutyPlanMessage(
                    language = shareLanguage,
                    isoDate = selectedDateIso,
                    eventsById = eventsById,
                    assignments = dayAssignments,
                    crewById = teamState::crewById
                )
                TeamShareFormatter.launchTextShare(context, msg, "Share Day Duty Plan", onToast)
            },
            onSharePdf = {
                runCatching {
                    val file = DutySheetPdfGenerator.generateDayDutyPlan(
                        context = context,
                        businessName = businessName,
                        businessId = businessId,
                        isoDate = selectedDateIso,
                        eventsById = eventsById,
                        assignments = dayAssignments,
                        crewById = teamState::crewById,
                        language = shareLanguage
                    )
                    DutySheetPdfGenerator.sharePdf(context, file, "Day Duty Plan ${TeamDateUtils.formatDisplay(selectedDateIso)}")
                }.onFailure {
                    onToast("Unable to generate Day Duty Plan PDF")
                }
            },
            onDismiss = { showShareDayDialog = false }
        )
    }
}

@Composable
private fun DateSelectorStrip(
    selectedDateIso: String,
    quickOptions: List<Pair<String, String>>,
    onSelectDate: (String) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val tokens = EventDeskTokens.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(quickOptions, key = { it.first }) { (iso, label) ->
            val selected = iso == selectedDateIso
            Surface(
                onClick = { onSelectDate(iso) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) tokens.goldAccent else tokens.chipFill,
                border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary
                    )
                    Text(
                        text = TeamDateUtils.formatShort(iso).substringAfter(", "),
                        style = EventDeskTypography.labelSmall,
                        color = if (selected) Color(0xFF0B0F1A).copy(alpha = 0.8f) else tokens.textMuted
                    )
                }
            }
        }
        item {
            Surface(
                onClick = onOpenCalendar,
                shape = RoundedCornerShape(14.dp),
                color = tokens.glassFill,
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("team_calendar_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = TeamDateUtils.formatShort(selectedDateIso),
                        style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ConflictAlertBanner(conflicts: List<CrewConflictInfo>) {
    val tokens = EventDeskTokens.current
    Surface(
        color = StatusCrimson.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_conflict_banner")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${conflicts.size} Double-Booking Alert${if (conflicts.size == 1) "" else "s"}",
                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = StatusCrimson
                )
            }
            conflicts.forEach { c ->
                Text(
                    text = "• ${c.crewName}: overlaps ${c.eventNames.joinToString(" & ")}",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textPrimary
                )
            }
        }
    }
}

@Composable
private fun CrewRosterCard(
    member: CrewMemberEntity,
    availability: CrewAvailability,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onAssign: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val (availLabel, availColor) = when (availability) {
        is CrewAvailability.Free -> "FREE" to StatusEmerald
        is CrewAvailability.Booked -> "BOOKED: ${availability.eventTitle.take(18)}" to StatusSapphire
        is CrewAvailability.Conflict -> "CONFLICT" to StatusCrimson
    }

    GlassCard(cornerRadius = 18.dp, strong = false, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(member.name, style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                Text(
                    text = "${member.role}${if (member.phone.isNotBlank()) " • ${member.phone}" else ""}",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted
                )
                Spacer(Modifier.height(6.dp))
                StatusPill(label = availLabel, color = availColor, dotVisible = true)
            }
            Row {
                IconButton(onClick = onCall) {
                    Icon(Icons.Rounded.Call, contentDescription = "Call ${member.name}", tint = tokens.goldAccent, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onWhatsApp) {
                    Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp ${member.name}", tint = StatusEmerald, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (isOwner && (member.defaultRate != null && member.defaultRate > 0.0)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${member.payType} Rate: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                CurrencyText(
                    amount = member.defaultRate.roundToLong(),
                    privacyMasked = privacyMasked,
                    style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.goldText
                )
            }
        }

        if (member.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(member.notes, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onAssign) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Assign Shift", color = tokens.goldText, fontWeight = FontWeight.Bold)
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${member.name}", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${member.name}", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ShiftAssignmentCard(
    assignment: CrewAssignmentEntity,
    crewMember: CrewMemberEntity?,
    eventTitle: String,
    eventVenue: String,
    hasConflict: Boolean,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onToggleAttendance: (String) -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val statusColor = when (assignment.status) {
        "Present", "Completed" -> StatusEmerald
        "Confirmed" -> StatusSapphire
        "Absent" -> StatusCrimson
        else -> StatusAmber
    }

    GlassCard(
        cornerRadius = 18.dp,
        strong = false,
        goldBorder = assignment.isTeamLeader,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = crewMember?.name ?: "Crew Member",
                        style = EventDeskTypography.titleLarge,
                        color = tokens.textPrimary
                    )
                    if (assignment.isTeamLeader) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill(label = "TL", color = tokens.goldAccent, dotVisible = false)
                    }
                    if (hasConflict) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill(label = "CONFLICT", color = StatusCrimson, dotVisible = false)
                    }
                }
                Text(
                    text = "$eventTitle • ${assignment.dutyRole}",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.goldText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${TeamDateUtils.formatShort(assignment.shiftDate)} • ${assignment.startTime}–${assignment.endTime}",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted
                )
                Text(
                    text = "Report: ${assignment.reportingLocation.ifBlank { eventVenue.ifBlank { "Event Venue" } }}",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(label = assignment.status.uppercase(), color = statusColor, dotVisible = false)
        }

        if (isOwner && ((assignment.agreedPay ?: 0.0) > 0.0 || assignment.advancePaid > 0.0)) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if ((assignment.agreedPay ?: 0.0) > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pay: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        CurrencyText(
                            amount = (assignment.agreedPay ?: 0.0).roundToLong(),
                            privacyMasked = privacyMasked,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.goldText
                        )
                    }
                }
                if (assignment.advancePaid > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Adv: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        CurrencyText(
                            amount = assignment.advancePaid.roundToLong(),
                            privacyMasked = privacyMasked,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = StatusEmerald
                        )
                    }
                }
            }
        }

        if (assignment.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(assignment.notes, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onToggleAttendance("Present") },
                    shape = RoundedCornerShape(10.dp),
                    color = if (assignment.status == "Present") StatusEmerald.copy(alpha = 0.25f) else tokens.chipFill,
                    border = BorderStroke(1.dp, if (assignment.status == "Present") StatusEmerald else tokens.subtleBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        "Present",
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (assignment.status == "Present") StatusEmerald else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    onClick = { onToggleAttendance("Absent") },
                    shape = RoundedCornerShape(10.dp),
                    color = if (assignment.status == "Absent") StatusCrimson.copy(alpha = 0.25f) else tokens.chipFill,
                    border = BorderStroke(1.dp, if (assignment.status == "Absent") StatusCrimson else tokens.subtleBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        "Absent",
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (assignment.status == "Absent") StatusCrimson else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            Row {
                IconButton(onClick = onWhatsApp) {
                    Icon(Icons.Rounded.Chat, contentDescription = "Send WhatsApp duty notice", tint = StatusEmerald, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit shift", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete shift", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

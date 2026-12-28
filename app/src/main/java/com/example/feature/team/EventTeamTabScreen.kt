package com.example.feature.team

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.DutySheetPdfGenerator
import com.example.core.types.EventRecord
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventTeamTabScreen(
    event: EventRecord,
    allEvents: List<EventRecord>,
    teamState: TeamPlanningDataState,
    teamViewModel: TeamPlanningViewModel,
    businessName: String,
    businessId: String,
    isOwner: Boolean,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    activeActorCode: String,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    val eventAssignments = remember(teamState.assignments, event.id) {
        teamState.assignmentsForEvent(event.id)
    }
    val leader = remember(eventAssignments, teamState.crewMembers) {
        eventAssignments.firstOrNull { it.isTeamLeader }?.let { teamState.crewById(it.crewMemberId) }
    }
    val presentCount = remember(eventAssignments) {
        eventAssignments.count { it.status == "Present" || it.status == "Completed" }
    }

    var showShiftDialog by remember { mutableStateOf(false) }
    var editingShift by remember { mutableStateOf<CrewAssignmentEntity?>(null) }
    var pendingDeleteShift by remember { mutableStateOf<CrewAssignmentEntity?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("event_team_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Assigned Event Crew", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                        Text(
                            text = if (leader != null) "Team Leader: ${leader.name} (${leader.phone})"
                            else "No Team Leader assigned yet",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                    StatusPill(
                        label = "$presentCount/${eventAssignments.size} IN",
                        color = if (eventAssignments.isEmpty()) StatusAmber else StatusEmerald,
                        dotVisible = false
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldPrimaryButton(
                        text = "+ Assign Crew",
                        onClick = {
                            editingShift = null
                            showShiftDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("event_assign_crew_button"),
                        leadingContent = {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                        }
                    )
                    Surface(
                        onClick = { showShareDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("event_share_duty_sheet_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                        }
                    }
                }
            }
        }

        if (eventAssignments.isEmpty()) {
            item {
                GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No crew assigned to this event yet", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap + Assign Crew to schedule cooks, waiters, drivers, or a Team Leader.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                }
            }
        } else {
            items(eventAssignments, key = { it.id }) { asg ->
                val member = teamState.crewById(asg.crewMemberId)
                val hasConflict = teamState.checkCandidateConflicts(
                    crewMemberId = asg.crewMemberId,
                    shiftDate = asg.shiftDate,
                    startTime = asg.startTime,
                    endTime = asg.endTime,
                    eventId = asg.eventId,
                    excludeAssignmentId = asg.id
                ).isNotEmpty()
                val dateLeader = eventAssignments
                    .firstOrNull { it.isTeamLeader && it.shiftDate == asg.shiftDate }
                    ?.let { teamState.crewById(it.crewMemberId) }

                ShiftAssignmentCard(
                    assignment = asg,
                    crewMember = member,
                    eventTitle = event.title,
                    eventVenue = event.venue,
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
                            eventTitle = event.title,
                            venue = event.venue,
                            shiftDateIso = asg.shiftDate,
                            startTime = asg.startTime,
                            endTime = asg.endTime,
                            dutyRole = asg.dutyRole,
                            reportingLocation = asg.reportingLocation,
                            isTeamLeader = asg.isTeamLeader,
                            teamLeaderName = dateLeader?.name,
                            teamLeaderPhone = dateLeader?.phone,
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

    if (showShiftDialog) {
        AssignEditShiftDialog(
            editingAssignment = editingShift,
            initialEventId = event.id,
            initialDateIso = TeamDateUtils.todayIso(),
            events = allEvents,
            teamState = teamState,
            isOwner = isOwner,
            activeActorCode = activeActorCode,
            onSave = { asg ->
                teamViewModel.saveAssignment(asg, activeActorCode) {
                    onToast("Saved shift for ${event.title}")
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

    pendingDeleteShift?.let { asg ->
        val name = teamState.crewById(asg.crewMemberId)?.name ?: "crew member"
        ConfirmTeamDeleteDialog(
            title = "Remove crew from event?",
            message = "Remove $name's ${asg.dutyRole} shift on ${TeamDateUtils.formatDisplay(asg.shiftDate)}?",
            onConfirm = {
                teamViewModel.deleteAssignment(asg.id, activeActorCode) {
                    onToast("Removed $name from shift")
                    pendingDeleteShift = null
                }
            },
            onDismiss = { pendingDeleteShift = null }
        )
    }

    if (showShareDialog) {
        ShareDutyPlanDialog(
            title = "Share Event Duty Sheet",
            subtitle = "${event.title} • ${eventAssignments.size} crew",
            shareLanguage = shareLanguage,
            onShareWhatsApp = {
                val msg = TeamShareFormatter.buildEventBroadcastMessage(
                    language = shareLanguage,
                    event = event,
                    assignments = eventAssignments,
                    crewById = teamState::crewById
                )
                TeamShareFormatter.launchTextShare(context, msg, "Broadcast Team Duty Sheet", onToast)
            },
            onSharePdf = {
                runCatching {
                    val file = DutySheetPdfGenerator.generateEventDutySheet(
                        context = context,
                        businessName = businessName,
                        businessId = businessId,
                        event = event,
                        assignments = eventAssignments,
                        crewById = teamState::crewById,
                        language = shareLanguage
                    )
                    DutySheetPdfGenerator.sharePdf(context, file, "${event.title} Duty Sheet")
                }.onFailure {
                    onToast("Unable to generate Event Duty Sheet PDF")
                }
            },
            onDismiss = { showShareDialog = false }
        )
    }
}

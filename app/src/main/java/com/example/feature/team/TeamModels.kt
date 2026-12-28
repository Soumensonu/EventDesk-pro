package com.example.feature.team

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.database.team.CrewRepository
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val CREW_ROLES = listOf(
    "Cook",
    "Helper",
    "Waiter",
    "Decorator",
    "Driver",
    "Sound Tech",
    "Supervisor",
    "Team Leader",
    "Other"
)

val CREW_FILTER_ROLES = listOf(
    "All",
    "Cook",
    "Waiter",
    "Helper",
    "Driver",
    "Decorator",
    "Sound Tech",
    "Supervisor",
    "Team Leader"
)

val CREW_PAY_TYPES = listOf(
    "Full-Day",
    "Half-Day",
    "Hourly",
    "Monthly"
)

val SHIFT_STATUSES = listOf(
    "Assigned",
    "Confirmed",
    "Present",
    "Absent",
    "Completed"
)

data class CrewConflictInfo(
    val crewMemberId: String,
    val crewName: String,
    val shiftDate: String,
    val assignments: List<CrewAssignmentEntity>,
    val eventNames: List<String>
)

sealed class CrewAvailability {
    data object Free : CrewAvailability()
    data class Booked(val eventTitle: String, val timeRange: String) : CrewAvailability()
    data class Conflict(val eventTitles: List<String>, val timeRange: String) : CrewAvailability()
}

data class TeamPlanningDataState(
    val isReady: Boolean = false,
    val crewMembers: List<CrewMemberEntity> = emptyList(),
    val assignments: List<CrewAssignmentEntity> = emptyList()
) {
    fun crewById(id: String): CrewMemberEntity? = crewMembers.firstOrNull { it.id == id }

    fun assignmentsForDate(isoDate: String): List<CrewAssignmentEntity> =
        assignments.filter { it.shiftDate == isoDate }
            .sortedWith(compareBy({ it.startTime }, { !it.isTeamLeader }))

    fun assignmentsForEvent(eventId: String): List<CrewAssignmentEntity> =
        assignments.filter { it.eventId == eventId }
            .sortedWith(compareBy({ it.shiftDate }, { !it.isTeamLeader }, { it.startTime }))

    fun conflictsForDate(
        isoDate: String,
        eventsById: Map<String, EventRecord>
    ): List<CrewConflictInfo> {
        val dayShifts = assignments.filter { it.shiftDate == isoDate && it.status != "Absent" }
        val grouped = dayShifts.groupBy { it.crewMemberId }
        return grouped.mapNotNull { (crewId, shifts) ->
            if (shifts.size < 2) return@mapNotNull null
            val overlapping = mutableSetOf<CrewAssignmentEntity>()
            for (i in shifts.indices) {
                for (j in i + 1 until shifts.size) {
                    val a = shifts[i]
                    val b = shifts[j]
                    if (a.eventId != b.eventId &&
                        CrewRepository.shiftsOverlap(a.startTime, a.endTime, b.startTime, b.endTime)
                    ) {
                        overlapping.add(a)
                        overlapping.add(b)
                    }
                }
            }
            if (overlapping.isEmpty()) return@mapNotNull null
            val crewName = crewById(crewId)?.name ?: "Unknown Crew"
            val evNames = overlapping.map { eventsById[it.eventId]?.title ?: "Event ${it.eventId.take(6)}" }.distinct()
            CrewConflictInfo(
                crewMemberId = crewId,
                crewName = crewName,
                shiftDate = isoDate,
                assignments = overlapping.sortedBy { it.startTime },
                eventNames = evNames
            )
        }.sortedBy { it.crewName }
    }

    fun availabilityForCrewOnDate(
        crewMemberId: String,
        isoDate: String,
        eventsById: Map<String, EventRecord>
    ): CrewAvailability {
        val shifts = assignments.filter {
            it.crewMemberId == crewMemberId &&
                it.shiftDate == isoDate &&
                it.status != "Absent"
        }.sortedBy { it.startTime }
        if (shifts.isEmpty()) return CrewAvailability.Free

        var hasOverlap = false
        for (i in shifts.indices) {
            for (j in i + 1 until shifts.size) {
                if (shifts[i].eventId != shifts[j].eventId &&
                    CrewRepository.shiftsOverlap(
                        shifts[i].startTime, shifts[i].endTime,
                        shifts[j].startTime, shifts[j].endTime
                    )
                ) {
                    hasOverlap = true
                    break
                }
            }
            if (hasOverlap) break
        }
        val names = shifts.map { eventsById[it.eventId]?.title ?: "Event" }.distinct()
        val range = "${shifts.first().startTime}–${shifts.last().endTime}"
        return if (hasOverlap) {
            CrewAvailability.Conflict(names, range)
        } else {
            CrewAvailability.Booked(names.first(), range)
        }
    }

    fun checkCandidateConflicts(
        crewMemberId: String,
        shiftDate: String,
        startTime: String,
        endTime: String,
        eventId: String,
        excludeAssignmentId: String? = null
    ): List<CrewAssignmentEntity> {
        return assignments.filter { other ->
            other.crewMemberId == crewMemberId &&
                other.shiftDate == shiftDate &&
                other.eventId != eventId &&
                other.id != excludeAssignmentId &&
                other.status != "Absent" &&
                CrewRepository.shiftsOverlap(startTime, endTime, other.startTime, other.endTime)
        }
    }
}

object TeamDateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val shortFormat get() = SimpleDateFormat("EEE, dd MMM", Locale.ENGLISH)

    fun todayIso(): String = isoFormat.format(Date())

    fun offsetIso(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFormat.format(cal.time)
    }

    fun epochToIso(millis: Long): String = isoFormat.format(Date(millis))

    fun isoToEpoch(iso: String): Long? = runCatching { isoFormat.parse(iso)?.time }.getOrNull()

    fun formatDisplay(iso: String): String {
        val date = runCatching { isoFormat.parse(iso) }.getOrNull() ?: return iso
        return displayFormat.format(date)
    }

    fun formatShort(iso: String): String {
        val date = runCatching { isoFormat.parse(iso) }.getOrNull() ?: return iso
        return shortFormat.format(date)
    }

    fun formatShiftWindow(start: String, end: String): String = "$start – $end"

    fun eventCoversIsoDate(event: EventRecord, isoDate: String): Boolean {
        val target = isoToEpoch(isoDate) ?: return false
        val start = parseFlexibleEventDate(event.startDate) ?: return false
        val end = parseFlexibleEventDate(event.endDate) ?: start
        val startDay = stripTime(start)
        val endDay = stripTime(end)
        val targetDay = stripTime(target)
        return targetDay in startDay..endDay
    }

    private fun parseFlexibleEventDate(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val patterns = listOf("dd MMM yyyy", "yyyy-MM-dd", "d MMM yyyy", "dd/MM/yyyy", "dd-MM-yyyy")
        for (p in patterns) {
            val parsed = runCatching { SimpleDateFormat(p, Locale.ENGLISH).parse(trimmed)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun stripTime(ms: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = ms
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}

object TeamShareFormatter {

    /**
     * Zero-price, zero-profit-leak individual WhatsApp duty notification respecting shareLanguage.
     */
    fun buildIndividualDutyMessage(
        language: AppLanguage,
        crewName: String,
        eventTitle: String,
        venue: String,
        shiftDateIso: String,
        startTime: String,
        endTime: String,
        dutyRole: String,
        reportingLocation: String,
        isTeamLeader: Boolean,
        teamLeaderName: String?,
        teamLeaderPhone: String?,
        notes: String
    ): String {
        val dateLabel = TeamDateUtils.formatDisplay(shiftDateIso)
        val spot = reportingLocation.ifBlank { venue }
        val leaderLine = if (!teamLeaderName.isNullOrBlank()) {
            "$teamLeaderName${if (!teamLeaderPhone.isNullOrBlank()) " ($teamLeaderPhone)" else ""}"
        } else null

        return when (language) {
            AppLanguage.BENGALI -> buildString {
                appendLine("*EventDesk Pro • ডিউটি নোটিশ*")
                appendLine("নমস্কার *$crewName*,")
                appendLine("আপনার কাজের বিবরণ নিচে দেওয়া হলো:")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("📅 তারিখ: *$dateLabel*")
                appendLine("🎪 অনুষ্ঠান: *$eventTitle*")
                appendLine("📍 ভেন্যু: $venue")
                appendLine("📌 রিপোর্টিং স্থান: $spot")
                appendLine("⏰ সময়: *$startTime – $endTime*")
                appendLine("🧑‍🔧 দায়িত্ব: *$dutyRole*${if (isTeamLeader) " (টিম লিডার)" else ""}")
                if (leaderLine != null && !isTeamLeader) appendLine("👤 টিম লিডার: $leaderLine")
                if (notes.isNotBlank()) appendLine("📝 নির্দেশনা: $notes")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("সময়মতো উপস্থিত থাকবেন। ধন্যবাদ!")
            }

            AppLanguage.HINDI -> buildString {
                appendLine("*EventDesk Pro • ड्यूटी सूचना*")
                appendLine("नमस्ते *$crewName*,")
                appendLine("आपकी ड्यूटी का विवरण नीचे है:")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("📅 तारीख: *$dateLabel*")
                appendLine("🎪 इवेंट: *$eventTitle*")
                appendLine("📍 वेन्यू: $venue")
                appendLine("📌 रिपोर्टिंग स्थान: $spot")
                appendLine("⏰ समय: *$startTime – $endTime*")
                appendLine("🧑‍🔧 ड्यूटी: *$dutyRole*${if (isTeamLeader) " (टीम लीडर)" else ""}")
                if (leaderLine != null && !isTeamLeader) appendLine("👤 टीम लीडर: $leaderLine")
                if (notes.isNotBlank()) appendLine("📝 निर्देश: $notes")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("कृपया समय पर पहुँचें। धन्यवाद!")
            }

            else -> buildString {
                appendLine("*EventDesk Pro • Duty Notice*")
                appendLine("Hello *$crewName*,")
                appendLine("Here is your shift assignment:")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("📅 Date: *$dateLabel*")
                appendLine("🎪 Event: *$eventTitle*")
                appendLine("📍 Venue: $venue")
                appendLine("📌 Reporting Spot: $spot")
                appendLine("⏰ Shift: *$startTime – $endTime*")
                appendLine("🧑‍🔧 Duty: *$dutyRole*${if (isTeamLeader) " (Team Leader)" else ""}")
                if (leaderLine != null && !isTeamLeader) appendLine("👤 Team Leader: $leaderLine")
                if (notes.isNotBlank()) appendLine("📝 Note: $notes")
                appendLine("━━━━━━━━━━━━━━")
                appendLine("Please report on time. Thank you!")
            }
        }
    }

    /**
     * Broadcast duty summary for a single event (zero prices, zero client billing, zero crew pay).
     */
    fun buildEventBroadcastMessage(
        language: AppLanguage,
        event: EventRecord,
        assignments: List<CrewAssignmentEntity>,
        crewById: (String) -> CrewMemberEntity?
    ): String {
        val leader = assignments.firstOrNull { it.isTeamLeader }?.let { crewById(it.crewMemberId) }
        val heading = when (language) {
            AppLanguage.BENGALI -> "*EventDesk Pro • টিম ডিউটি লিস্ট*"
            AppLanguage.HINDI -> "*EventDesk Pro • टीम ड्यूटी लिस्ट*"
            else -> "*EventDesk Pro • Team Duty Sheet*"
        }
        return buildString {
            appendLine(heading)
            appendLine("🎪 *${event.title}*")
            appendLine("📍 ${event.venue}")
            if (leader != null) {
                appendLine("👤 Team Leader: *${leader.name}* (${leader.phone})")
            }
            appendLine("━━━━━━━━━━━━━━")
            if (assignments.isEmpty()) {
                appendLine("No crew assigned yet.")
            } else {
                assignments.sortedWith(compareBy({ it.shiftDate }, { !it.isTeamLeader }, { it.startTime }))
                    .forEachIndexed { idx, asg ->
                        val name = crewById(asg.crewMemberId)?.name ?: "Crew"
                        val tlTag = if (asg.isTeamLeader) " ★TL" else ""
                        val spot = asg.reportingLocation.ifBlank { event.venue }
                        appendLine("${idx + 1}. *$name*$tlTag — ${asg.dutyRole}")
                        appendLine("   📅 ${TeamDateUtils.formatShort(asg.shiftDate)} • ⏰ ${asg.startTime}–${asg.endTime}")
                        appendLine("   📌 $spot • [${asg.status}]")
                    }
            }
            appendLine("━━━━━━━━━━━━━━")
            append("EventDesk Pro • Hybrid Duty Plan")
        }
    }

    /**
     * Full day duty plan across all events on a given date (zero prices / zero profit leaks).
     */
    fun buildDayDutyPlanMessage(
        language: AppLanguage,
        isoDate: String,
        eventsById: Map<String, EventRecord>,
        assignments: List<CrewAssignmentEntity>,
        crewById: (String) -> CrewMemberEntity?
    ): String {
        val dateLabel = TeamDateUtils.formatDisplay(isoDate)
        val heading = when (language) {
            AppLanguage.BENGALI -> "*EventDesk Pro • দৈনিক ডিউটি প্ল্যান*"
            AppLanguage.HINDI -> "*EventDesk Pro • दैनिक ड्यूटी प्लान*"
            else -> "*EventDesk Pro • Day Duty Plan*"
        }
        val grouped = assignments.groupBy { it.eventId }
        return buildString {
            appendLine(heading)
            appendLine("📅 *$dateLabel* • ${assignments.size} Shifts")
            appendLine("━━━━━━━━━━━━━━")
            if (grouped.isEmpty()) {
                appendLine("No crew shifts scheduled for this date.")
            } else {
                grouped.forEach { (evId, list) ->
                    val ev = eventsById[evId]
                    appendLine("🎪 *${ev?.title ?: "Event"}*")
                    if (!ev?.venue.isNullOrBlank()) appendLine("📍 ${ev?.venue}")
                    val leader = list.firstOrNull { it.isTeamLeader }?.let { crewById(it.crewMemberId) }
                    if (leader != null) {
                        appendLine("👤 TL: ${leader.name} (${leader.phone})")
                    }
                    list.sortedWith(compareBy({ !it.isTeamLeader }, { it.startTime })).forEach { asg ->
                        val member = crewById(asg.crewMemberId)
                        val tl = if (asg.isTeamLeader) " ★TL" else ""
                        appendLine("• ${member?.name ?: "Crew"}$tl (${asg.dutyRole}) — ${asg.startTime}–${asg.endTime}")
                    }
                    appendLine()
                }
            }
            append("EventDesk Pro • Hybrid Duty Plan")
        }
    }

    fun launchDial(context: Context, phone: String, onError: (String) -> Unit) {
        val clean = phone.trim()
        if (clean.isBlank()) {
            onError("No phone number saved")
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
        }.onFailure {
            onError("Unable to open phone dialer")
        }
    }

    fun launchWhatsApp(context: Context, phone: String, message: String, onError: (String) -> Unit) {
        val digits = phone.filter(Char::isDigit).let {
            when {
                it.length == 10 -> "91$it"
                else -> it
            }
        }
        val encoded = runCatching { URLEncoder.encode(message, "UTF-8") }.getOrDefault(message)
        if (digits.isNotBlank()) {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encoded"))
            val opened = runCatching { context.startActivity(waIntent) }.isSuccess
            if (opened) return
        }
        launchTextShare(context, message, "Share Duty Notice", onError)
    }

    fun launchTextShare(context: Context, message: String, chooserTitle: String, onError: (String) -> Unit) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        }.onFailure {
            onError("Unable to share message")
        }
    }
}

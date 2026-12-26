package com.example.feature.maintenance

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

enum class MaintenanceCategory(val label: String, val chipLabel: String) {
    CATERING_EQUIPMENT("Catering Equipment", "Catering"),
    TENT_PANDAL("Tent & Pandal", "Tent"),
    SOUND_LIGHT("Sound & Light", "Sound & Light"),
    DECOR_PROPS("Decor Props", "Decor"),
    TRAVELS_VEHICLE("Travels & Vehicle", "Vehicles"),
    GENERATOR("Generator", "Generator"),
    OTHER("Other", "Other")
}

enum class ServiceType(val label: String) {
    REPAIR("Repair"),
    WELDING("Welding"),
    REGULAR_SERVICE("Regular Service"),
    REPLACEMENT_PART("Replacement Part")
}

enum class MaintenanceStatus(val label: String) {
    IN_SERVICE("In Service"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

enum class ComplianceDocType(val label: String) {
    INSURANCE("Insurance"),
    FITNESS("Fitness Certificate"),
    PUC("PUC Pollution"),
    PERMIT("Road Permit"),
    ROAD_TAX("Road Tax"),
    CUSTOM("Custom Document")
}

enum class ExpiryUrgency {
    EXPIRED,
    EXPIRING_SOON,
    VALID
}

fun daysUntilEpoch(targetMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
    val diff = targetMs - nowMs
    return ceil(diff / 86_400_000.0).toInt()
}

fun expiryUrgency(expiryDateMs: Long, reminderDaysBefore: Int, nowMs: Long = System.currentTimeMillis()): ExpiryUrgency {
    val days = daysUntilEpoch(expiryDateMs, nowMs)
    return when {
        days < 0 -> ExpiryUrgency.EXPIRED
        days <= reminderDaysBefore.coerceAtLeast(1) -> ExpiryUrgency.EXPIRING_SOON
        else -> ExpiryUrgency.VALID
    }
}

fun formatOpsDate(epochMs: Long): String = try {
    SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(epochMs))
} catch (_: Exception) {
    "TBD"
}

fun isInCurrentMonth(epochMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
    val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return cal.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
        cal.get(Calendar.MONTH) == calNow.get(Calendar.MONTH)
}

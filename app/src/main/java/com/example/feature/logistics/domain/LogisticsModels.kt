package com.example.feature.logistics.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class GuestSideTag(val label: String) {
    BRIDE_SIDE("Bride Side"),
    GROOM_SIDE("Groom Side"),
    VIP("VIP"),
    SPEAKER_EXEC("Speaker / Exec"),
    GENERAL("General")
}

enum class GuestDietTag(val label: String) {
    NON_VEG("Non-Veg"),
    VEG("Veg"),
    JAIN("Jain"),
    DIABETIC("Diabetic"),
    SPECIAL("Special")
}

enum class RsvpStatus(val label: String) {
    CONFIRMED("Confirmed"),
    ARRIVED("Arrived"),
    DEPARTED("Departed")
}

enum class FloorTag(val label: String, val shortBadge: String, val isElderlyFriendly: Boolean) {
    GROUND_FLOOR("Ground Floor", "GROUND FLOOR", true),
    LIFT_ACCESS("Lift Access", "LIFT ACCESS", true),
    UPPER_FLOOR("Upper Floor (Stairs)", "UPPER FLOOR", false)
}

enum class RoomCheckInStatus(val label: String) {
    BOOKED("Booked"),
    CHECKED_IN("Checked In"),
    CHECKED_OUT("Checked Out")
}

enum class VehicleType(val label: String) {
    DECORATED_CAR("Decorated Car"),
    SEDAN("Sedan"),
    SUV("SUV / Innova"),
    TEMPO_TRAVELLER("Tempo Traveller"),
    BUS("Bus / Baraat"),
    SHUTTLE("Hotel-Venue Shuttle"),
    GOODS_VAN("Goods Van")
}

enum class TripStatus(val label: String) {
    SCHEDULED("Scheduled"),
    ON_THE_WAY("On The Way"),
    COMPLETED("Completed")
}

enum class PrintItemType(val label: String) {
    INVITATION_CARD("Invitation Card"),
    FLEX_BANNER("Flex Banner"),
    STAGE_BACKDROP("Stage Backdrop"),
    HOARDING("Hoarding"),
    ROLLUP_STANDEE("Roll-Up Standee"),
    WELCOME_BOARD("Welcome Board"),
    POSTER("Poster"),
    MENU_CARD("Menu Card"),
    CORPORATE_ID_BADGE("Corporate ID Badge"),
    BROCHURE("Brochure"),
    STICKER("Sticker / Label"),
    CUSTOM("Custom Print")
}

enum class PrintPricingMode(val label: String) {
    SQ_FT("Sq.Ft"),
    PER_PIECE("Per Piece")
}

enum class PrintWorkflowStage(val label: String, val shortLabel: String, val stepIndex: Int) {
    CONTENT_RECEIVED("Content Received", "Content", 0),
    DESIGNING("Designing", "Design", 1),
    CLIENT_PROOF_APPROVED("Client Proof Approved", "Proof Locked", 2),
    SENT_TO_PRESS("Sent to Press", "Press", 3),
    DELIVERED_MOUNTED("Delivered / Mounted", "Mounted", 4)
}

enum class ChecklistCategory(val label: String) {
    RITUAL_DASHAKARMA("Ritual / Dashakarma"),
    VENUE_SETUP("Venue Setup"),
    CORPORATE_AV("Corporate AV"),
    PUBLIC_PERMISSIONS("Public Permissions"),
    GENERATOR_SOUND("Generator / Sound"),
    CUSTOM("Custom")
}

data class PrintingCostBreakdown(
    val totalAreaSqFt: Double,
    val vendorCost: Long,
    val clientPrice: Long,
    val profitMargin: Long
)

data class LogisticsFinanceSummary(
    val eventId: String,
    val lodgingRoomsCount: Int,
    val lodgingBaseTotal: Long,
    val lodgingExtrasTotal: Long,
    val lodgingTotal: Long,
    val vehiclesCount: Int,
    val travelsTotal: Long,
    val printingOrdersCount: Int,
    val printingVendorTotal: Long,
    val printingClientTotal: Long,
    val printingProfit: Long,
    val checklistEstimatedTotal: Long
) {
    val totalVendorPayableImpact: Long
        get() = lodgingTotal + travelsTotal + printingVendorTotal
    val totalClientBillImpact: Long
        get() = printingClientTotal
}

data class ChecklistTemplateItemSpec(
    val category: ChecklistCategory,
    val title: String,
    val assignedPersonOrVendor: String,
    val dependencyNote: String,
    val estimatedCost: Long
)

data class ChecklistTemplatePack(
    val id: String,
    val name: String,
    val description: String,
    val items: List<ChecklistTemplateItemSpec>
)

fun formatLogisticsDate(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "TBD"
    return try {
        SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "TBD"
    }
}

fun formatLogisticsTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "--:--"
    return try {
        SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "--:--"
    }
}

fun formatLogisticsDateTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "TBD"
    return try {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "TBD"
    }
}

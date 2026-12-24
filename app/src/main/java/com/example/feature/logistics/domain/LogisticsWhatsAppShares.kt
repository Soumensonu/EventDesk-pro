package com.example.feature.logistics.domain

import android.content.Context
import android.content.Intent
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.TripScheduleEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.i18n.AppLanguage

object LogisticsWhatsAppShares {

    fun buildDriverTripSheet(
        language: AppLanguage,
        eventTitle: String,
        trip: TripScheduleEntity,
        vehicle: VehicleBookingEntity?,
        guestPhoneAndFlightNote: String
    ): String {
        val header = when (language) {
            AppLanguage.BENGALI -> "🚗 ড্রাইভার ট্রিপ শিট"
            AppLanguage.HINDI -> "🚗 ड्राइवर ट्रिप शीट"
            AppLanguage.ODIA -> "🚗 ଡ୍ରାଇଭର ଟ୍ରିପ୍ ଶିଟ୍"
            AppLanguage.TAMIL -> "🚗 ஓட்டுநர் பயண தாள்"
            AppLanguage.TELUGU -> "🚗 డ్రైవర్ ట్రిప్ షీట్"
            AppLanguage.KANNADA -> "🚗 ಡ್ರೈವರ್ ಟ್ರಿಪ್ ಶೀಟ್"
            AppLanguage.MALAYALAM -> "🚗 ഡ്രൈവർ ട്രിപ്പ് ഷീറ്റ്"
            AppLanguage.ENGLISH -> "🚗 DRIVER TRIP SHEET"
        }
        val pickupLabel = when (language) {
            AppLanguage.BENGALI -> "পিকআপ"
            AppLanguage.HINDI -> "पिकअप"
            AppLanguage.ODIA -> "ପିକଅପ୍"
            AppLanguage.TAMIL -> "பிக்கப்"
            AppLanguage.TELUGU -> "పికప్"
            AppLanguage.KANNADA -> "ಪಿಕಪ್"
            AppLanguage.MALAYALAM -> "പിക്കപ്പ്"
            AppLanguage.ENGLISH -> "Pickup"
        }
        val dropLabel = when (language) {
            AppLanguage.BENGALI -> "ড্রপ"
            AppLanguage.HINDI -> "ड्रॉप"
            AppLanguage.ODIA -> "ଡ୍ରପ୍"
            AppLanguage.TAMIL -> "இறக்குமிடம்"
            AppLanguage.TELUGU -> "డ్రాప్"
            AppLanguage.KANNADA -> "ಡ್ರಾಪ್"
            AppLanguage.MALAYALAM -> "ഡ്രോപ്പ്"
            AppLanguage.ENGLISH -> "Drop"
        }
        return buildString {
            appendLine("$header — $eventTitle")
            appendLine("• Trip: ${trip.tripTitle}")
            appendLine("• Time: ${formatLogisticsDateTime(trip.scheduledTime)}")
            appendLine("• Guests: ${trip.guestNames}")
            if (guestPhoneAndFlightNote.isNotBlank()) {
                appendLine("• Flight/Train & Info: $guestPhoneAndFlightNote")
            }
            appendLine("• $pickupLabel: ${trip.pickupLocation}")
            appendLine("• $dropLabel: ${trip.dropLocation}")
            if (vehicle != null) {
                appendLine("• Vehicle: ${vehicle.vehicleNumber} (${vehicle.driverName} • ${vehicle.driverPhone})")
                if (vehicle.floralDecorTimingNote.isNotBlank()) {
                    appendLine("• Decor Note: ${vehicle.floralDecorTimingNote}")
                }
            }
            append("EventDesk Pro • PLAN • MANAGE • DELIVER")
        }
    }

    fun buildHotelRoomAllocationList(
        language: AppLanguage,
        eventTitle: String,
        property: LodgingPropertyEntity,
        rooms: List<RoomAllocationEntity>
    ): String {
        val header = when (language) {
            AppLanguage.BENGALI -> "🏨 হোটেল রুম অ্যালোকেশন তালিকা"
            AppLanguage.HINDI -> "🏨 होटल रूम आवंटन सूची"
            AppLanguage.ODIA -> "🏨 ହୋଟେଲ ରୁମ୍ ଆବଣ୍ଟନ ତାଲିକା"
            AppLanguage.TAMIL -> "🏨 ஹோட்டல் அறை ஒதுக்கீடு பட்டியல்"
            AppLanguage.TELUGU -> "🏨 హోటల్ గదుల కేటాయింపు జాబితా"
            AppLanguage.KANNADA -> "🏨 ಹೋಟೆಲ್ ರೂಮ್ ಹಂಚಿಕೆ ಪಟ್ಟಿ"
            AppLanguage.MALAYALAM -> "🏨 ഹോട്ടൽ റൂം അലോക്കേഷൻ ലിസ്റ്റ്"
            AppLanguage.ENGLISH -> "🏨 HOTEL ROOM ALLOCATION LIST"
        }
        return buildString {
            appendLine("$header")
            appendLine("${property.hotelName} • $eventTitle")
            appendLine("Check-In: ${property.checkInRuleTime} | Check-Out: ${property.checkOutRuleTime}")
            appendLine("──────────────────")
            rooms.forEach { room ->
                val floor = runCatching { FloorTag.valueOf(room.floorTag).label }.getOrDefault(room.floorTag)
                val status = runCatching { RoomCheckInStatus.valueOf(room.checkInStatus).label }.getOrDefault(room.checkInStatus)
                appendLine("• Room ${room.roomNumber} [$floor] — ${room.assignedGuestNames} (${room.guestCount} guests)")
                if (room.extraMattressCount > 0) {
                    appendLine("   + Extra Mattresses: ${room.extraMattressCount} | Status: $status")
                } else {
                    appendLine("   Status: $status${if (room.notes.isNotBlank()) " • ${room.notes}" else ""}")
                }
            }
            append("EventDesk Pro • Total Rooms: ${rooms.size}")
        }
    }

    fun buildPrintingPressJobOrder(
        language: AppLanguage,
        eventTitle: String,
        order: PrintingOrderEntity
    ): String {
        val header = when (language) {
            AppLanguage.BENGALI -> "🖨️ প্রিন্টিং প্রেস জব অর্ডার"
            AppLanguage.HINDI -> "🖨️ प्रिंटिंग प्रेस जॉब ऑर्डर"
            AppLanguage.ODIA -> "🖨️ ପ୍ରିଣ୍ଟିଂ ପ୍ରେସ୍ ଜବ୍ ଅର୍ଡର"
            AppLanguage.TAMIL -> "🖨️ அச்சகப் பணி ஆணை"
            AppLanguage.TELUGU -> "🖨️ ప్రింటింగ్ ప్రెస్ జాబ్ ఆర్డర్"
            AppLanguage.KANNADA -> "🖨️ ಪ್ರಿಂಟಿಂಗ್ ಪ್ರೆಸ್ ಜಾಬ್ ಆರ್ಡರ್"
            AppLanguage.MALAYALAM -> "🖨️ പ്രിന്റിംഗ് പ്രസ് ജോബ് ഓർഡർ"
            AppLanguage.ENGLISH -> "🖨️ PRINTING PRESS JOB ORDER"
        }
        val mode = runCatching { PrintPricingMode.valueOf(order.pricingMode) }.getOrDefault(PrintPricingMode.PER_PIECE)
        val stage = runCatching { PrintWorkflowStage.valueOf(order.workflowStage) }.getOrDefault(PrintWorkflowStage.CONTENT_RECEIVED)
        val proofStatus = if (order.proofApprovedAt != null || stage.stepIndex >= PrintWorkflowStage.CLIENT_PROOF_APPROVED.stepIndex) {
            "LOCKED & APPROVED ✓"
        } else {
            "PROOF PENDING (HOLD PRINT)"
        }
        return buildString {
            appendLine("$header — $eventTitle")
            appendLine("• Item: ${order.itemName}")
            if (mode == PrintPricingMode.SQ_FT) {
                val area = order.widthFt * order.heightFt * order.quantity
                appendLine("• Size: ${order.widthFt} ft × ${order.heightFt} ft (Total ${"%.1f".format(area)} sq.ft)")
            }
            appendLine("• Qty: ${order.quantity}")
            appendLine("• Material: ${order.materialSpec}")
            appendLine("• Press Vendor: ${order.pressVendorName.ifBlank { "TBD" }}")
            appendLine("• Proof Status: $proofStatus")
            appendLine("• Deadline: ${formatLogisticsDateTime(order.deliveryDeadline)}")
            if (order.notes.isNotBlank()) {
                appendLine("• Notes: ${order.notes}")
            }
            append("EventDesk Pro • PLAN • MANAGE • DELIVER")
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}

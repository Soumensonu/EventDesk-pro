package com.example.feature.stock.domain

import com.example.core.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StockCategory(val label: String) {
    TENT_PANDAL("Tent & Pandal"),
    LIGHTING_SOUND("Lighting & Sound"),
    DECOR_FLORALS("Decor & Florals"),
    CROCKERY_UTENSILS("Crockery & Utensils"),
    FURNITURE("Furniture"),
    GENERATOR_POWER("Generator & Power"),
    CUSTOM("Custom")
}

enum class OwnershipMode(val label: String) {
    OWN_ONLY("Own Only"),
    RENT_ONLY("Rent Only"),
    HYBRID("Hybrid (Own + Rent)")
}

enum class PricingBasis(val label: String) {
    PER_DAY("Per Day"),
    PER_EVENT("Per Event")
}

enum class AllocationStatus(val label: String) {
    PLANNED("Planned"),
    DISPATCHED("Dispatched"),
    PARTIAL_RETURN("Partial Return"),
    SHORTAGE_DAMAGE("Shortage / Damage"),
    CLEARED("Cleared")
}

enum class ChallanType(val label: String, val badge: String, val isOwn: Boolean, val isOutgoing: Boolean) {
    OWN_DISPATCH("Own Out (Dispatch)", "OWN OUT", true, true),
    OWN_RETURN("Own In (Return)", "OWN IN", true, false),
    VENDOR_IN("Vendor In (Receive)", "VENDOR IN", false, false),
    VENDOR_RETURN("Vendor Out (Return)", "VENDOR OUT", false, true)
}

enum class ChallanStatus(val label: String) {
    OPEN("Open"),
    PARTIAL_RETURN("Partial Return"),
    SHORTAGE_DAMAGE("Shortage / Damage"),
    CLEARED("Cleared")
}

enum class SettlementStatus(val label: String) {
    PENDING("Pending"),
    PENALTY_APPLIED("Penalty Applied"),
    REPLACED("Replaced"),
    WAIVED("Waived")
}

data class StockClashDetail(
    val conflictingEventId: String,
    val conflictingEventName: String,
    val conflictingQty: Int,
    val blockWindowLabel: String
)

data class AvailabilityResult(
    val itemId: String,
    val totalOwnQty: Int,
    val underRepairQty: Int,
    val bookedByOthersQty: Int,
    val availableOwnQty: Int,
    val recommendedOwnAlloc: Int,
    val shortageToRent: Int,
    val hasClash: Boolean,
    val clashes: List<StockClashDetail>,
    val writtenOffQty: Int = 0
)

data class DeadlineAlert(
    val allocationId: String,
    val itemName: String,
    val vendorName: String,
    val isOverdue: Boolean,
    val hoursRemaining: Long
)

enum class StockType(val label: String) {
    RETURNABLE_ASSET("Reusable Items"),
    ONE_TIME_CONSUMABLE("Disposable / Fuel")
}

enum class TrackingMode(val label: String) {
    BULK_QUANTITY("Total Count"),
    SINGLE_ASSET("Single Asset")
}

enum class StockTransactionType(val label: String) {
    PURCHASE_IN("Stock In (Purchase)"),
    CONSUMABLE_OUT("Consumable Out"),
    AUDIT_ADJUSTMENT_LOST("Audit Shortage"),
    AUDIT_ADJUSTMENT_FOUND("Audit Found"),
    SCRAP("Scrap / Write-Off"),
    DISPATCH_COUNT("Event Dispatch")
}

enum class VendorIncidentType(val label: String) {
    LATE_DELIVERY("Late Delivery"),
    SHORT_QUANTITY("Short Quantity"),
    DAMAGED_ITEM("Damaged Item"),
    LAST_MINUTE_CANCEL("Last-Minute Cancel"),
    RATE_DISPUTE("Rate Dispute"),
    OTHER("Other")
}

enum class IncidentSeverity(val label: String, val penaltyWeight: Double) {
    LOW("Low", 0.2),
    MEDIUM("Medium", 0.5),
    HIGH("High", 1.0)
}

val STOCK_UNITS = listOf("pcs", "set", "pair", "sqft", "roll", "box", "pack", "mtr", "kg", "gm", "ltr", "ml")

val VENDOR_RATE_UNITS = listOf("pcs", "set", "pair", "sqft", "event", "day", "box", "pack", "mtr", "kg", "gm", "ltr", "ml", "roll")

fun isDecimalStockUnit(unit: String): Boolean =
    unit.trim().lowercase(Locale.ENGLISH) in setOf("ltr", "ml", "gm", "kg", "mtr")

fun filterDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    for (ch in raw) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !seenDot -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}

fun parseStockQtyInput(raw: String): Int? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == ".") return null
    val asDouble = trimmed.toDoubleOrNull() ?: return null
    return kotlin.math.round(asDouble).toInt().coerceAtLeast(0)
}

fun formatStockDate(epochMs: Long): String {
    return try {
        SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "TBD"
    }
}

fun formatStockFullDate(epochMs: Long): String {
    return try {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "TBD"
    }
}

fun formatStockDateTime(epochMs: Long): String {
    return try {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(epochMs))
    } catch (_: Exception) {
        "TBD"
    }
}

data class ChallanPdfLabels(
    val title: String,
    val challanNo: String,
    val event: String,
    val venue: String,
    val date: String,
    val vendor: String,
    val vehicle: String,
    val supervisor: String,
    val colItem: String,
    val colExpected: String,
    val colGood: String,
    val colDamaged: String,
    val colMissing: String,
    val colNotes: String,
    val defectHeading: String,
    val handedOverBy: String,
    val receivedBy: String,
    val footerNote: String
)

object ChallanPdfLocalization {
    fun labelsFor(lang: AppLanguage): ChallanPdfLabels = when (lang) {
        AppLanguage.BENGALI -> ChallanPdfLabels(
            title = "স্টক ও চালান রশিদ",
            challanNo = "চালান নং",
            event = "ইভেন্ট",
            venue = "ভেন্যু",
            date = "তারিখ",
            vendor = "ভেন্ডর",
            vehicle = "গাড়ি নং",
            supervisor = "সুপারভাইজার",
            colItem = "সামগ্রী",
            colExpected = "মোট",
            colGood = "ভালো",
            colDamaged = "ক্ষতি",
            colMissing = "নিখোঁজ",
            colNotes = "নোট",
            defectHeading = "পূর্ববর্তী ত্রুটি / নোট:",
            handedOverBy = "হস্তান্তরকারী (স্বাক্ষর)",
            receivedBy = "গ্রহণকারী (স্বাক্ষর)",
            footerNote = "EventDesk Pro দ্বারা প্রস্তুত • অফলাইন চালান ইঞ্জিন"
        )
        AppLanguage.HINDI -> ChallanPdfLabels(
            title = "स्टॉक और चालान रसीद",
            challanNo = "चालान सं.",
            event = "इवेंट",
            venue = "स्थान",
            date = "तिथि",
            vendor = "वेंडर",
            vehicle = "वाहन सं.",
            supervisor = "सुपरवाइज़र",
            colItem = "सामग्री",
            colExpected = "अपेक्षित",
            colGood = "सही",
            colDamaged = "क्षतिग्रस्त",
            colMissing = "गायब",
            colNotes = "नोट",
            defectHeading = "पूर्व-मौजूदा दोष / टिप्पणियां:",
            handedOverBy = "हस्तांतरणकर्ता (हस्ताक्षर)",
            receivedBy = "प्राप्तकर्ता (हस्ताक्षर)",
            footerNote = "EventDesk Pro द्वारा निर्मित • ऑफ़लाइन चालान इंजन"
        )
        AppLanguage.ODIA -> ChallanPdfLabels(
            title = "ଷ୍ଟକ୍ ଓ ଚାଲାଣ ରସିଦ",
            challanNo = "ଚାଲାଣ ନଂ",
            event = "ଇଭେଣ୍ଟ",
            venue = "ସ୍ଥାନ",
            date = "ତାରିଖ",
            vendor = "ଭେଣ୍ଡର",
            vehicle = "ଗାଡ଼ି ନଂ",
            supervisor = "ସୁପରଭାଇଜର",
            colItem = "ସାମଗ୍ରୀ",
            colExpected = "ମୋଟ",
            colGood = "ଭଲ",
            colDamaged = "କ୍ଷତି",
            colMissing = "ନିଖୋଜ",
            colNotes = "ଟିପ୍ପଣୀ",
            defectHeading = "ପୂର୍ବ ତ୍ରୁଟି ନୋଟ୍:",
            handedOverBy = "ହସ୍ତାନ୍ତରକାରୀ (ସ୍ୱାକ୍ଷର)",
            receivedBy = "ଗ୍ରହଣକାରୀ (ସ୍ୱାକ୍ଷର)",
            footerNote = "EventDesk Pro ଦ୍ୱାରା ପ୍ରସ୍ତୁତ"
        )
        AppLanguage.TAMIL -> ChallanPdfLabels(
            title = "சரக்கு மற்றும் சலான்",
            challanNo = "சலான் எண்",
            event = "நிகழ்வு",
            venue = "இடம்",
            date = "தேதி",
            vendor = "விற்பனையாளர்",
            vehicle = "வாகன எண்",
            supervisor = "மேற்பார்வையாளர்",
            colItem = "பொருள்",
            colExpected = "மொத்தம்",
            colGood = "நல்லது",
            colDamaged = "சேதம்",
            colMissing = "காணாமல்",
            colNotes = "குறிப்பு",
            defectHeading = "முன்பே இருந்த குறைகள்:",
            handedOverBy = "வழங்கியவர் (கையொப்பம்)",
            receivedBy = "பெற்றவர் (கையொப்பம்)",
            footerNote = "EventDesk Pro • ஆஃப்லைன் சலான்"
        )
        AppLanguage.TELUGU -> ChallanPdfLabels(
            title = "స్టాక్ & చలాన్ రసీదు",
            challanNo = "చలాన్ నం.",
            event = "ఈవెంట్",
            venue = "వేదిక",
            date = "తేదీ",
            vendor = "వెండర్",
            vehicle = "వాహన నం.",
            supervisor = "సూపర్‌వైజర్",
            colItem = "వస్తువు",
            colExpected = "మొత్తం",
            colGood = "మంచి",
            colDamaged = "దెబ్బతిన్న",
            colMissing = "తగ్గినవి",
            colNotes = "గమనిక",
            defectHeading = "ముందున్న లోపాలు / గమనికలు:",
            handedOverBy = "అందజేసినవారు (సంతకం)",
            receivedBy = "స్వీకరించినవారు (సంతకం)",
            footerNote = "EventDesk Pro • ఆఫ్‌లైన్ చలాన్"
        )
        AppLanguage.KANNADA -> ChallanPdfLabels(
            title = "ಸ್ಟಾಕ್ ಮತ್ತು ಚಲನ್",
            challanNo = "ಚಲನ್ ಸಂ.",
            event = "ಈವೆಂಟ್",
            venue = "ಸ್ಥಳ",
            date = "ದಿನಾಂಕ",
            vendor = "ವೆಂಡರ್",
            vehicle = "ವಾಹನ ಸಂ.",
            supervisor = "ಮೇಲ್ವಿಚಾರಕ",
            colItem = "ವಸ್ತು",
            colExpected = "ಒಟ್ಟು",
            colGood = "ಒಳ್ಳೆಯ",
            colDamaged = "ಹಾನಿ",
            colMissing = "ಕಾಣೆ",
            colNotes = "ಟಿಪ್ಪಣಿ",
            defectHeading = "ಮೊದಲಿನ ದೋಷಗಳ ಟಿಪ್ಪಣಿ:",
            handedOverBy = "ಹಸ್ತಾಂತರಿಸಿದವರು (ಸಹಿ)",
            receivedBy = "ಸ್ವೀಕರಿಸಿದವರು (ಸಹಿ)",
            footerNote = "EventDesk Pro • ಆಫ್‌ಲೈನ್ ಚಲನ್"
        )
        AppLanguage.MALAYALAM -> ChallanPdfLabels(
            title = "സ്റ്റോക്ക് & ചലാൻ രസീത്",
            challanNo = "ചലാൻ നം.",
            event = "ഇവന്റ്",
            venue = "വേദി",
            date = "തീയതി",
            vendor = "വെണ്ടർ",
            vehicle = "വാഹന നം.",
            supervisor = "സൂപ്പർവൈസർ",
            colItem = "ഇനം",
            colExpected = "ആകെ",
            colGood = "നല്ലത്",
            colDamaged = "കേടുപാട്",
            colMissing = "നഷ്ടപ്പെട്ടത്",
            colNotes = "കുറിപ്പ്",
            defectHeading = "മുൻകാല കേടുപാടുകൾ:",
            handedOverBy = "കൈമാറിയത് (ഒപ്പ്)",
            receivedBy = "സ്വീകരിച്ചത് (ഒപ്പ്)",
            footerNote = "EventDesk Pro • ഓഫ്‌ലൈൻ ചലാൻ"
        )
        AppLanguage.ENGLISH -> ChallanPdfLabels(
            title = "STOCK & CHALLAN RECEIPT",
            challanNo = "Challan No",
            event = "Event",
            venue = "Venue",
            date = "Date",
            vendor = "Vendor",
            vehicle = "Vehicle No",
            supervisor = "Supervisor",
            colItem = "Item",
            colExpected = "Expected",
            colGood = "Good",
            colDamaged = "Damaged",
            colMissing = "Missing",
            colNotes = "Notes",
            defectHeading = "Pre-Existing Defects / Challan Notes:",
            handedOverBy = "Handed Over By (Signature)",
            receivedBy = "Received By (Signature)",
            footerNote = "Generated by EventDesk Pro • Hybrid Challan Engine"
        )
    }
}

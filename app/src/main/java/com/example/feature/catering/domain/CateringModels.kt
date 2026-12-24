package com.example.feature.catering.domain

import com.example.core.database.catering.GroceryItemEntity
import com.example.core.i18n.AppLanguage
import java.util.Locale

enum class CateringMode(val label: String, val shortLabel: String, val description: String) {
    FULL_CATERING("Full Catering", "Full", "Menu, grocery buying, consumables, staff & profit radar"),
    LABOR_CONTRACT("Labor Contract", "Labor", "Shareable client grocery list + cook & staff wages"),
    OUTSOURCED_VENDOR("Outsourced Vendor", "Vendor", "Menu summary, plate count & client vs vendor margin")
}

enum class ServiceStyle(val label: String) {
    BUFFET("Buffet"),
    SIT_DOWN("Sit-Down"),
    HYBRID("Hybrid (VIP Sit-Down + Buffet)")
}

enum class BufferType(val label: String) {
    NONE("None"),
    PERCENT("% Buffer"),
    FIXED("Fixed Guests")
}

enum class RecipeCategory(val label: String, val order: Int) {
    STARTER("Starters", 1),
    MAIN_COURSE("Main Course", 2),
    RICE_BREAD("Rice & Bread", 3),
    DAL_CURRY("Dal & Veg Curry", 4),
    DESSERT("Desserts", 5),
    BEVERAGE("Beverages", 6)
}

enum class RegionTag(val label: String) {
    PAN_INDIA("Pan-India"),
    BENGALI("Bengali"),
    NORTH_INDIAN("North Indian"),
    SOUTH_INDIAN("South Indian"),
    ODIA("Odia")
}

enum class DietTag(val label: String) {
    ALL("All"),
    NON_VEG_ONLY("Non-Veg"),
    VEG_ONLY("Veg")
}

enum class ShopCategory(val label: String, val order: Int) {
    GROCERY_SPICES("Grocery & Spices", 1),
    FRESH_VEG_FRUITS("Fresh Veg & Fruits", 2),
    MEAT_FISH_EGGS("Meat, Fish & Eggs", 3),
    DAIRY_SWEETS("Dairy & Sweets", 4),
    FUEL_CONSUMABLES("Fuel & Consumables", 5)
}

enum class CounterMode(val label: String) {
    OWN_COUNTER("Own Counter"),
    VENDOR_OUTSOURCED("Vendor Outsourced")
}

enum class VendorPricingType(val label: String) {
    FIXED_CONTRACT("Fixed Contract"),
    PER_UNIT("Per Unit")
}

enum class SettlementAction(val label: String) {
    RETURNED_TO_VENDOR("Return to Vendor"),
    MOVED_TO_OWN_PANTRY("Save to Pantry"),
    HANDED_TO_CLIENT("Give to Client")
}

fun formatQty(qty: Double, unit: String): String {
    val clean = if (qty % 1.0 == 0.0) {
        qty.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
    }
    return "$clean $unit"
}

data class PantryMatchSuggestion(
    val groceryItemId: String,
    val pantryId: String,
    val itemName: String,
    val neededQty: Double,
    val availableQty: Double,
    val unit: String,
    val deductibleQty: Double
)

data class StaffCrockeryEstimate(
    val buffetGuests: Int,
    val sitDownGuests: Int,
    val totalBatches: Int,
    val headCook: Int,
    val helpers: Int,
    val servingStaff: Int,
    val cleaners: Int,
    val totalStaff: Int,
    val boneChinaPlates: Int,
    val sitDownPlates: Int,
    val glasses: Int,
    val chafingDishes: Int,
    val fuelGels: Int,
    val buffetTables: Int,
    val sitDownTables: Int,
    val chairs: Int,
    val servingBuckets: Int,
    val waterJars20L: Int,
    val gasCylinders19Kg: Int
)

data class ProfitRadarSummary(
    val effectivePlates: Int,
    val totalActualGroceryCost: Long,
    val fuelConsumablesCost: Long,
    val staffWages: Long,
    val outsourcedCountersCost: Long,
    val vendorReturnsDeduction: Long,
    val movedToPantryDeduction: Long,
    val netTotalCost: Long,
    val netPlateCost: Long,
    val clientPlateRate: Long,
    val netProfitPerPlate: Long,
    val totalMargin: Long,
    val vendorPlateRate: Long
)

object CateringWhatsAppFormatter {
    fun formatShopList(
        language: AppLanguage,
        eventTitle: String,
        venue: String,
        eventDate: String,
        sessionName: String,
        batchLabel: String,
        guestCount: Int,
        shopCategory: ShopCategory,
        items: List<GroceryItemEntity>
    ): String {
        val header = when (language) {
            AppLanguage.BENGALI -> "ইভেন্টডেস্ক প্রো — বাজার তালিকা"
            AppLanguage.HINDI -> "इवेंटडेस्क प्रो — खरीद सूची"
            AppLanguage.ODIA -> "ଇଭେଣ୍ଟଡେସ୍କ ପ୍ରୋ — ବଜାର ତାଲିକା"
            AppLanguage.TAMIL -> "இவென்ட்டெஸ்க் ப்ரோ — கொள்முதல் பட்டியல்"
            AppLanguage.TELUGU -> "ఈవెంట్‌డెస్క్ ప్రో — కొనుగోలు జాబితా"
            AppLanguage.KANNADA -> "ಇವೆಂಟ್‌ಡೆಸ್ಕ್ ಪ್ರೋ — ಖರೀದಿ ಪಟ್ಟಿ"
            AppLanguage.MALAYALAM -> "ഇവന്റ്ഡെസ്ക് പ്രോ — പർച്ചേസ് ലിസ്റ്റ്"
            AppLanguage.ENGLISH -> "EventDesk Pro — Shopping List"
        }
        val guestsLabel = when (language) {
            AppLanguage.BENGALI -> "অতিথি সংখ্যা"
            AppLanguage.HINDI -> "कुल मेहमान"
            AppLanguage.ODIA -> "ଅତିଥି ସଂଖ୍ୟା"
            AppLanguage.TAMIL -> "விருந்தினர்"
            AppLanguage.TELUGU -> "అతిథులు"
            AppLanguage.KANNADA -> "ಅತಿಥಿಗಳು"
            AppLanguage.MALAYALAM -> "അതിഥികൾ"
            AppLanguage.ENGLISH -> "Guests Covered"
        }
        val shopLabel = when (language) {
            AppLanguage.BENGALI -> "বিভাগ"
            AppLanguage.HINDI -> "श्रेणी"
            AppLanguage.ODIA -> "ବିଭାଗ"
            AppLanguage.TAMIL -> "பிரிவு"
            AppLanguage.TELUGU -> "విభాగం"
            AppLanguage.KANNADA -> "ವಿಭಾಗ"
            AppLanguage.MALAYALAM -> "വിഭാഗം"
            AppLanguage.ENGLISH -> "Shop"
        }
        val footer = when (language) {
            AppLanguage.BENGALI -> "প্রেরণ: EventDesk Pro (অফলাইন-ফার্স্ট ক্যাটারিং)"
            AppLanguage.HINDI -> "प्रेषक: EventDesk Pro (ऑफ़लाइन कैटरिंग)"
            else -> "Sent via EventDesk Pro • Offline-First Catering OS"
        }

        val lines = buildString {
            appendLine("*$header*")
            appendLine("━━━━━━━━━━━━━━")
            appendLine("*$eventTitle* ($sessionName)")
            appendLine("📍 $venue")
            appendLine("📅 $eventDate")
            appendLine("👥 $guestsLabel: $guestCount ($batchLabel)")
            appendLine("🛒 $shopLabel: *${shopCategory.label}*")
            appendLine("━━━━━━━━━━━━━━")
            items.forEachIndexed { idx, item ->
                val rawQty = item.manualAdjustedQty ?: item.autoCalculatedQty
                val netQty = (rawQty - item.pantryDeductedQty).coerceAtLeast(0.0)
                val check = if (item.isPurchased) "✅" else "▫️"
                val note = if (item.prepNote.isNotBlank()) " _(${item.prepNote})_" else ""
                appendLine("$check ${idx + 1}. ${item.ingredientName}: *${formatQty(netQty, item.unit)}*$note")
            }
            appendLine("━━━━━━━━━━━━━━")
            appendLine(footer)
        }
        return lines.trim()
    }
}

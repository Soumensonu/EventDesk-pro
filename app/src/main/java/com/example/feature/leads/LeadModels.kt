package com.example.feature.leads

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.database.crm.LeadEntity
import com.example.core.database.crm.QuotePackageEntity
import com.example.core.i18n.AppLanguage
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LEAD_EVENT_TYPES = listOf(
    "Wedding",
    "Reception",
    "Birthday",
    "Corporate",
    "Pooja / Religious",
    "Other"
)

val LEAD_STAGES = listOf(
    "New Inquiry",
    "Quote Sent",
    "Follow-Up",
    "Confirmed",
    "Lost"
)

val LEAD_STAGE_FILTERS = listOf("All") + LEAD_STAGES

val LEAD_SOURCES = listOf(
    "WhatsApp",
    "Phone Call",
    "Referral",
    "Walk-in",
    "Social Media",
    "Other"
)

val QUOTE_TIER_NAMES = listOf("Silver", "Gold", "Royal")

data class LeadsDataState(
    val isReady: Boolean = false,
    val leads: List<LeadEntity> = emptyList(),
    val quotePackages: List<QuotePackageEntity> = emptyList(),
    val stageCounts: Map<String, Int> = emptyMap(),
    val overdueFollowUps: List<LeadEntity> = emptyList()
) {
    fun packagesForLead(leadId: String): List<QuotePackageEntity> =
        quotePackages.filter { it.leadId == leadId }

    fun selectedPackageForLead(leadId: String): QuotePackageEntity? =
        quotePackages.firstOrNull { it.leadId == leadId && it.isSelected }

    fun countForFilter(filter: String): Int =
        if (filter == "All") leads.size else (stageCounts[filter] ?: 0)
}

object LeadDateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    fun todayIso(): String = isoFormat.format(Date())

    fun epochToIso(millis: Long): String = isoFormat.format(Date(millis))

    fun isoToEpoch(iso: String?): Long? =
        if (iso.isNullOrBlank()) null else runCatching { isoFormat.parse(iso)?.time }.getOrNull()

    fun formatDisplay(iso: String?): String {
        if (iso.isNullOrBlank()) return "Not set"
        val date = runCatching { isoFormat.parse(iso) }.getOrNull() ?: return iso
        return displayFormat.format(date)
    }

    fun isOverdueOrDueToday(lead: LeadEntity, todayIso: String = todayIso()): Boolean {
        val fDate = lead.followUpDate
        if (fDate.isNullOrBlank()) return false
        if (lead.stage == "Confirmed" || lead.stage == "Lost") return false
        return fDate <= todayIso
    }
}

object LeadShareFormatter {

    fun buildFollowUpMessage(
        language: AppLanguage,
        lead: LeadEntity,
        selectedPkg: QuotePackageEntity?,
        includePrice: Boolean
    ): String {
        val dateStr = LeadDateUtils.formatDisplay(lead.preferredDate)
        val guestsStr = lead.guestCount?.let { "$it guests" }.orEmpty()
        return when (language) {
            AppLanguage.BENGALI -> buildString {
                appendLine("নমস্কার *${lead.clientName}*,")
                appendLine("*EventDesk Pro* থেকে আপনার *${lead.eventType}* অনুষ্ঠানের বিষয়ে যোগাযোগ করছি।")
                if (!lead.preferredDate.isNullOrBlank()) appendLine("📅 তারিখ: $dateStr")
                if (guestsStr.isNotBlank()) appendLine("👥 অতিথি: $guestsStr")
                if (includePrice && selectedPkg != null && selectedPkg.totalPackageAmount > 0.0) {
                    appendLine("✨ পছন্দের প্যাকেজ: *${selectedPkg.tierName}* (₹${selectedPkg.totalPackageAmount.toLong()})")
                }
                appendLine("কোনো পরিবর্তন বা প্রশ্ন থাকলে দয়া করে জানান। ধন্যবাদ!")
            }

            AppLanguage.HINDI -> buildString {
                appendLine("नमस्ते *${lead.clientName}* जी,")
                appendLine("*EventDesk Pro* से आपके *${lead.eventType}* इवेंट के बारे में फॉलो-अप कर रहे हैं।")
                if (!lead.preferredDate.isNullOrBlank()) appendLine("📅 तारीख: $dateStr")
                if (guestsStr.isNotBlank()) appendLine("👥 मेहमान: $guestsStr")
                if (includePrice && selectedPkg != null && selectedPkg.totalPackageAmount > 0.0) {
                    appendLine("✨ पैकेज विकल्प: *${selectedPkg.tierName}* (₹${selectedPkg.totalPackageAmount.toLong()})")
                }
                appendLine("अगर कोई बदलाव या सवाल हो तो कृपया बताएं। धन्यवाद!")
            }

            else -> buildString {
                appendLine("Hello *${lead.clientName}*,")
                appendLine("Following up from *EventDesk Pro* regarding your *${lead.eventType}* inquiry.")
                if (!lead.preferredDate.isNullOrBlank()) appendLine("📅 Date: $dateStr")
                if (guestsStr.isNotBlank()) appendLine("👥 Guests: $guestsStr")
                if (includePrice && selectedPkg != null && selectedPkg.totalPackageAmount > 0.0) {
                    appendLine("✨ Package Option: *${selectedPkg.tierName}* (₹${selectedPkg.totalPackageAmount.toLong()})")
                }
                appendLine("Please let us know if you would like to confirm or adjust anything. Thank you!")
            }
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
        }.onFailure { onError("Unable to open phone dialer") }
    }

    fun launchWhatsApp(context: Context, phone: String, message: String, onError: (String) -> Unit) {
        val digits = phone.filter(Char::isDigit).let {
            if (it.length == 10) "91$it" else it
        }
        val encoded = runCatching { URLEncoder.encode(message, "UTF-8") }.getOrDefault(message)
        if (digits.isNotBlank()) {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encoded"))
            if (runCatching { context.startActivity(waIntent) }.isSuccess) return
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(share, "Share Follow-Up"))
        }.onFailure { onError("Unable to share message") }
    }
}

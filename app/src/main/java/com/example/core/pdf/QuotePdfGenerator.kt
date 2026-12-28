package com.example.core.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.core.database.crm.LeadEntity
import com.example.core.database.crm.QuotePackageEntity
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.i18n.AppLanguage
import com.example.feature.leads.LeadDateUtils
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Branded printable A4 3-Tier Quotation PDF Generator (Silver / Gold / Royal comparison).
 * Uses StaticLayout + TextPaint for crisp Indic/Unicode rendering across Pan-India share languages.
 */
object QuotePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f
    private const val CONTENT_W = PAGE_WIDTH - (MARGIN * 2)

    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SILVER = Color.parseColor("#64748B")
    private val ROYAL = Color.parseColor("#7C3AED")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val GOLD_BG = Color.parseColor("#FFFBEB")

    fun generateThreeTierQuotePdf(
        context: Context,
        businessName: String,
        businessId: String,
        lead: LeadEntity,
        packages: List<QuotePackageEntity>,
        language: AppLanguage,
        includePrices: Boolean = true,
        clientSignature: DocumentSignatureEntity? = null
    ): File {
        val inr = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        val heading = when (language) {
            AppLanguage.BENGALI -> "৩-স্তরের ইভেন্ট কোটেশন"
            AppLanguage.HINDI -> "3-टियर इवेंट कोटेशन"
            else -> "3-TIER EVENT QUOTATION"
        }
        val preparedFor = when (language) {
            AppLanguage.BENGALI -> "প্রস্তুত করা হয়েছে:"
            AppLanguage.HINDI -> "तैयार किया गया:"
            else -> "Prepared For:"
        }
        val includesLabel = when (language) {
            AppLanguage.BENGALI -> "প্যাকেজে অন্তর্ভুক্ত"
            AppLanguage.HINDI -> "पैकेज में शामिल"
            else -> "WHAT'S INCLUDED"
        }
        val recommendedLabel = when (language) {
            AppLanguage.BENGALI -> "নির্বাচিত"
            AppLanguage.HINDI -> "चयनित"
            else -> "SELECTED"
        }

        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER
        }

        // Top luxury banner
        fill.color = NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 92f, fill)
        fill.color = GOLD
        canvas.drawRect(0f, 88f, PAGE_WIDTH.toFloat(), 92f, fill)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(businessName.uppercase(), MARGIN, 40f, titlePaint)
        canvas.drawText("$heading  •  $businessId", MARGIN, 64f, subPaint)

        // Client summary card
        val clientRect = RectF(MARGIN, 110f, PAGE_WIDTH - MARGIN, 190f)
        fill.color = LIGHT_BG
        canvas.drawRoundRect(clientRect, 10f, 10f, fill)
        canvas.drawRoundRect(clientRect, 10f, 10f, stroke)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText(preparedFor, MARGIN + 14f, 130f, labelPaint)
        canvas.drawText(lead.clientName, MARGIN + 14f, 148f, boldPaint)
        canvas.drawText(lead.phone.ifBlank { "Phone on file" }, MARGIN + 14f, 166f, mutedPaint)

        val rightX = PAGE_WIDTH / 2f + 16f
        canvas.drawText("Event: ${lead.eventType}", rightX, 132f, boldPaint)
        canvas.drawText("Preferred Date: ${LeadDateUtils.formatDisplay(lead.preferredDate)}", rightX, 150f, bodyPaint)
        canvas.drawText(
            "Guests: ${lead.guestCount?.toString() ?: "TBD"}  •  Venue: ${lead.venue.ifBlank { "TBD" }}",
            rightX,
            168f,
            mutedPaint
        )

        // 3 Side-by-Side Comparison Columns
        val orderedTiers = listOf("Silver", "Gold", "Royal").map { tier ->
            packages.firstOrNull { it.tierName.equals(tier, ignoreCase = true) }
                ?: QuotePackageEntity(
                    id = "empty_$tier",
                    workspaceId = "",
                    ownerBusinessId = "",
                    updatedAt = 0L,
                    updatedBy = "",
                    syncStatus = "",
                    isDeleted = false,
                    leadId = lead.id,
                    tierName = tier,
                    perPlateRate = null,
                    totalPackageAmount = 0.0,
                    includedSummary = "Custom package available on request."
                )
        }

        val gap = 12f
        val colW = (CONTENT_W - gap * 2f) / 3f
        val colTop = 212f
        val colBottom = 678f

        orderedTiers.forEachIndexed { idx, pkg ->
            val left = MARGIN + idx * (colW + gap)
            val right = left + colW
            val accent = when (pkg.tierName) {
                "Gold" -> GOLD
                "Royal" -> ROYAL
                else -> SILVER
            }
            val bg = if (pkg.tierName == "Gold" || pkg.isSelected) GOLD_BG else LIGHT_BG

            val cardRect = RectF(left, colTop, right, colBottom)
            fill.color = bg
            canvas.drawRoundRect(cardRect, 12f, 12f, fill)

            val borderPaint = Paint(stroke).apply {
                color = if (pkg.isSelected) GOLD else accent
                strokeWidth = if (pkg.isSelected || pkg.tierName == "Gold") 2f else 1f
            }
            canvas.drawRoundRect(cardRect, 12f, 12f, borderPaint)

            // Tier Header Pill Bar
            val headRect = RectF(left, colTop, right, colTop + 44f)
            fill.color = accent
            canvas.drawRoundRect(headRect, 12f, 12f, fill)
            canvas.drawRect(left, colTop + 26f, right, colTop + 44f, fill)

            val tierPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 14f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(pkg.tierName.uppercase(), headRect.centerX(), colTop + 27f, tierPaint)

            var y = colTop + 62f

            if (pkg.isSelected) {
                val badge = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = GOLD
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("★ $recommendedLabel ★", headRect.centerX(), y, badge)
                y += 18f
            }

            if (includePrices) {
                val pricePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = NAVY
                    textSize = 16f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val totalStr = if (pkg.totalPackageAmount > 0.0) "₹${inr.format(pkg.totalPackageAmount.roundToLong())}" else "On Request"
                canvas.drawText(totalStr, headRect.centerX(), y, pricePaint)
                y += 16f

                val rateStr = if (pkg.perPlateRate != null && pkg.perPlateRate > 0.0) {
                    "₹${inr.format(pkg.perPlateRate.roundToLong())} / plate"
                } else {
                    "All-inclusive package"
                }
                val ratePaint = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText(rateStr, headRect.centerX(), y, ratePaint)
                y += 18f
            } else {
                val hiddenPaint = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText("Pricing on Owner copy", headRect.centerX(), y + 8f, hiddenPaint)
                y += 30f
            }

            fill.color = BORDER
            canvas.drawLine(left + 12f, y, right - 12f, y, fill)
            y += 16f

            canvas.drawText(includesLabel, left + 12f, y, labelPaint)
            y += 12f

            val bulletText = pkg.includedSummary
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n\n") { line -> if (line.startsWith("•")) line else "• $line" }
                .ifBlank { "• Customizable per requirement" }

            drawStatic(canvas, bulletText, left + 12f, y, (colW - 24f).toInt(), bodyPaint)
        }

        // Notes / Validity + Optional Client Signature Box
        val noteRight = if (clientSignature != null) PAGE_WIDTH - MARGIN - 196f else PAGE_WIDTH - MARGIN
        val noteRect = RectF(MARGIN, 696f, noteRight, 788f)
        fill.color = LIGHT_BG
        canvas.drawRoundRect(noteRect, 8f, 8f, fill)
        canvas.drawRoundRect(noteRect, 8f, 8f, stroke)
        canvas.drawText("Notes & Validity", MARGIN + 12f, 714f, labelPaint)
        val noteBody = buildString {
            append("Quotation valid for 7 days from issue date. Final guest guarantee & GST (if applicable) confirmed upon booking.")
            if (lead.notes.isNotBlank()) append("\nClient Note: ${lead.notes}")
        }
        drawStatic(canvas, noteBody, MARGIN + 12f, 724f, (noteRect.width() - 24f).toInt(), mutedPaint)

        if (clientSignature != null) {
            val sigRect = RectF(noteRight + 12f, 696f, PAGE_WIDTH - MARGIN, 788f)
            fill.color = Color.WHITE
            canvas.drawRoundRect(sigRect, 8f, 8f, fill)
            canvas.drawRoundRect(sigRect, 8f, 8f, stroke)
            PdfProofRenderer.drawSignatureInBox(canvas, sigRect, clientSignature, "Client Acceptance Signature", labelPaint)
        }

        canvas.drawText("Generated by $businessName • EventDesk Pro", MARGIN, PAGE_HEIGHT - 28f, mutedPaint)
        val rightFooter = TextPaint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page 1", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 28f, rightFooter)

        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "quotes").apply { mkdirs() }
        val safeName = lead.clientName.filter { it.isLetterOrDigit() }.take(14).ifBlank { "client" }
        val outFile = File(outDir, "quote_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }

    fun sharePdf(context: Context, pdfFile: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share 3-Tier Quote PDF"))
    }

    private fun drawStatic(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint
    ) {
        if (text.isEmpty()) return
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(24))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}

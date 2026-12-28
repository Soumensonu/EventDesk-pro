package com.example.core.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.core.database.events.CueStatus
import com.example.core.database.events.SubEventEntity
import com.example.core.database.events.TimelineCueEntity
import com.example.core.database.events.TimelineTimeUtils
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import java.io.File
import java.io.FileOutputStream

/**
 * Printable A4 Run-of-Show Timeline PDF Generator (Master or single Vendor/Team filtered).
 * STRICTLY ZERO rupee prices, ZERO billing, ZERO profit leaks.
 */
object TimelinePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 30f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val EMERALD = Color.parseColor("#047857")
    private val AMBER = Color.parseColor("#B45309")
    private val CRIMSON = Color.parseColor("#B91C1C")

    fun generateTimelinePdf(
        context: Context,
        businessName: String,
        businessId: String,
        event: EventRecord,
        subEvents: List<SubEventEntity>,
        cues: List<TimelineCueEntity>,
        vendorFilter: String? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ): File {
        val subById = subEvents.associateBy { it.id }
        val filtered = cues
            .filter { vendorFilter.isNullOrBlank() || vendorFilter == "All" || it.assignedVendorOrRole.equals(vendorFilter, true) }
            .sortedWith(compareBy({ it.startTimeMinutes }, { it.sortOrder }))

        val heading = when (language) {
            AppLanguage.BENGALI -> if (vendorFilter.isNullOrBlank() || vendorFilter == "All") "ইভেন্ট রান-অফ-শো সময়সূচি" else "টিম সময়সূচি — $vendorFilter"
            AppLanguage.HINDI -> if (vendorFilter.isNullOrBlank() || vendorFilter == "All") "इवेंट रन-ऑफ-शो समय सारणी" else "टीम समय सारणी — $vendorFilter"
            else -> if (vendorFilter.isNullOrBlank() || vendorFilter == "All") "MASTER RUN-OF-SHOW TIMELINE" else "VENDOR TIMELINE — ${vendorFilter.uppercase()}"
        }

        val footerNote = when (language) {
            AppLanguage.BENGALI -> "শুধুমাত্র অপারেশনাল সময়সূচি • কোনো বিলিং বা মূল্য নেই"
            AppLanguage.HINDI -> "केवल संचालन समय सारणी • कोई बिलिंग या मूल्य नहीं"
            else -> "Operational schedule only • Strictly no billing or pricing included"
        }

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = BORDER
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8f
        }

        val cTime = CONTENT_WIDTH * 0.21f
        val cCue = CONTENT_WIDTH * 0.36f
        val cTeam = CONTENT_WIDTH * 0.16f
        val cFunc = CONTENT_WIDTH * 0.15f
        val cStatus = CONTENT_WIDTH * 0.12f

        fun drawHeader() {
            fillPaint.color = NAVY
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 80f, fillPaint)
            fillPaint.color = GOLD
            canvas.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 80f, fillPaint)
            canvas.drawText(businessName.uppercase(), MARGIN, 34f, titlePaint)
            drawTextCell(canvas, "$heading  •  $businessId", MARGIN, 46f, 400, subPaint)
            val pill = RectF(PAGE_WIDTH - MARGIN - 110f, 24f, PAGE_WIDTH - MARGIN, 52f)
            fillPaint.color = GOLD
            canvas.drawRoundRect(pill, 6f, 6f, fillPaint)
            val pillTxt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("${filtered.size} CUES", pill.centerX(), pill.centerY() + 3.5f, pillTxt)
        }

        fun drawTableHeader(topY: Float): Float {
            fillPaint.color = NAVY
            canvas.drawRect(MARGIN, topY, MARGIN + CONTENT_WIDTH, topY + 22f, fillPaint)
            var x = MARGIN
            drawTextCell(canvas, "Time", x + 6f, topY + 6f, (cTime - 8f).toInt(), thPaint); x += cTime
            drawTextCell(canvas, "Cue / Activity", x + 6f, topY + 6f, (cCue - 8f).toInt(), thPaint); x += cCue
            drawTextCell(canvas, "Team", x + 6f, topY + 6f, (cTeam - 8f).toInt(), thPaint); x += cTeam
            drawTextCell(canvas, "Function", x + 6f, topY + 6f, (cFunc - 8f).toInt(), thPaint); x += cFunc
            drawTextCell(canvas, "Status", x + 6f, topY + 6f, (cStatus - 8f).toInt(), thPaint)
            return topY + 22f
        }

        drawHeader()
        var y = 94f
        val infoRect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 40f)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(infoRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(infoRect, 6f, 6f, strokePaint)
        drawTextCell(
            canvas,
            "Event: ${event.title}   •   Venue: ${event.venue}   •   Dates: ${event.startDate} – ${event.endDate}",
            MARGIN + 10f,
            y + 9f,
            (CONTENT_WIDTH - 20f).toInt(),
            boldPaint
        )
        drawTextCell(
            canvas,
            "Filter: ${if (vendorFilter.isNullOrBlank() || vendorFilter == "All") "All Teams / Master Sheet" else vendorFilter}   •   Guests: ${event.guestCount}",
            MARGIN + 10f,
            y + 23f,
            (CONTENT_WIDTH - 20f).toInt(),
            mutedPaint
        )

        y = infoRect.bottom + 14f
        y = drawTableHeader(y)

        if (filtered.isEmpty()) {
            drawTextCell(canvas, "No timeline cues matched this filter.", MARGIN + 10f, y + 14f, 360, mutedPaint)
        } else {
            filtered.forEachIndexed { idx, cue ->
                val rowH = if (!cue.locationNote.isNullOrBlank()) 36f else 26f
                if (y + rowH > PAGE_HEIGHT - 56f) {
                    val foot = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
                    canvas.drawText("$footerNote  •  Page $pageNumber", PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, foot)
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    drawHeader()
                    y = drawTableHeader(94f)
                }

                if (idx % 2 == 1) {
                    fillPaint.color = LIGHT_BG
                    canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + rowH, fillPaint)
                }
                canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + rowH, strokePaint)

                var x = MARGIN
                val range = TimelineTimeUtils.formatRange(cue.startTimeMinutes, cue.durationMinutes)
                drawTextCell(canvas, range, x + 5f, y + 6f, (cTime - 8f).toInt(), boldPaint)
                drawTextCell(canvas, TimelineTimeUtils.formatDuration(cue.durationMinutes), x + 5f, y + 18f, (cTime - 8f).toInt(), mutedPaint)
                x += cTime

                drawTextCell(canvas, cue.title, x + 5f, y + 6f, (cCue - 8f).toInt(), bodyPaint)
                if (!cue.locationNote.isNullOrBlank()) {
                    drawTextCell(canvas, "Loc: ${cue.locationNote}", x + 5f, y + 19f, (cCue - 8f).toInt(), mutedPaint)
                }
                x += cCue

                drawTextCell(canvas, cue.assignedVendorOrRole, x + 5f, y + 8f, (cTeam - 8f).toInt(), bodyPaint)
                x += cTeam

                val funcTitle = subById[cue.subEventId]?.title ?: "Main"
                drawTextCell(canvas, funcTitle, x + 5f, y + 8f, (cFunc - 8f).toInt(), mutedPaint)
                x += cFunc

                val statusColor = when (cue.status) {
                    CueStatus.DONE -> EMERALD
                    CueStatus.IN_PROGRESS -> AMBER
                    CueStatus.DELAYED -> CRIMSON
                    else -> SLATE
                }
                val sPaint = TextPaint(boldPaint).apply { color = statusColor; textSize = 8f }
                drawTextCell(canvas, cue.status, x + 5f, y + 9f, (cStatus - 8f).toInt(), sPaint)

                y += rowH
            }
        }

        val foot = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("$footerNote  •  Page $pageNumber", PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, foot)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "timelines").apply { mkdirs() }
        val tag = if (vendorFilter.isNullOrBlank() || vendorFilter == "All") "MASTER" else vendorFilter.replace("[^A-Za-z0-9]".toRegex(), "_")
        val file = File(dir, "TIMELINE_${event.id.take(8)}_${tag}_${language.code}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun sharePdf(context: Context, pdfFile: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $subject"))
    }

    private fun drawTextCell(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint
    ) {
        val safeW = width.coerceAtLeast(24)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}

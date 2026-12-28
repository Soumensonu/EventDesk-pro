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
import com.example.core.database.events.SubEventEntity
import com.example.core.database.events.TimelineCueEntity
import com.example.core.database.events.TimelineTimeUtils
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.stock.ui.StockDataState
import java.io.File
import java.io.FileOutputStream

/**
 * Printable A4 Banquet Event Order (BEO) Staff Sheet Generator.
 * Tailored for kitchen, catering, decor, and floor crew.
 * STRICTLY ZERO rupee prices, ZERO billing, ZERO profit leaks.
 */
object BeoPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 30f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val GOLD_BG = Color.parseColor("#FEF9E7")

    fun generateBeoPdf(
        context: Context,
        businessName: String,
        businessId: String,
        event: EventRecord,
        subEvents: List<SubEventEntity>,
        cues: List<TimelineCueEntity>,
        crewAssignments: List<CrewAssignmentEntity>,
        crewById: (String) -> CrewMemberEntity?,
        cateringState: CateringDataState,
        stockState: StockDataState,
        language: AppLanguage = AppLanguage.ENGLISH
    ): File {
        val heading = when (language) {
            AppLanguage.BENGALI -> "ব্যাঙ্কোয়েট ইভেন্ট অর্ডার (স্টাফ শিট)"
            AppLanguage.HINDI -> "बैंक्वेट इवेंट ऑर्डर (स्टाफ शीट)"
            else -> "BANQUET EVENT ORDER (BEO)"
        }
        val footerNote = when (language) {
            AppLanguage.BENGALI -> "স্টাফ ও কিচেন অপারেশন শিট • কোনো মূল্য বা বিলিং তথ্য নেই"
            AppLanguage.HINDI -> "स्टाफ एवं किचन संचालन शीट • कोई मूल्य या बिलिंग जानकारी नहीं"
            else -> "Internal Staff & Kitchen Sheet • Strictly zero pricing, billing, or profit data"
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
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8f
        }

        var y = 0f

        fun drawHeader() {
            fillPaint.color = NAVY
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 78f, fillPaint)
            fillPaint.color = GOLD
            canvas.drawRect(0f, 74f, PAGE_WIDTH.toFloat(), 78f, fillPaint)
            canvas.drawText(businessName.uppercase(), MARGIN, 33f, titlePaint)
            drawTextBlock(canvas, "$heading  •  $businessId", MARGIN, 46f, 400, subPaint)

            val pill = RectF(PAGE_WIDTH - MARGIN - 102f, 22f, PAGE_WIDTH - MARGIN, 50f)
            fillPaint.color = GOLD
            canvas.drawRoundRect(pill, 6f, 6f, fillPaint)
            val pillTxt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("STAFF SHEET", pill.centerX(), pill.centerY() + 3.5f, pillTxt)
            y = 92f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 44f) {
                val foot = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText("$footerNote  •  Page $pageNumber", PAGE_WIDTH / 2f, PAGE_HEIGHT - 20f, foot)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                drawHeader()
            }
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(28f)
            fillPaint.color = GOLD_BG
            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 18f, fillPaint)
            fillPaint.color = GOLD
            canvas.drawRect(MARGIN, y, MARGIN + 4f, y + 18f, fillPaint)
            canvas.drawText(title, MARGIN + 10f, y + 12.5f, sectionPaint)
            y += 23f
        }

        drawHeader()

        // 1. Event Overview Box (NO billing / NO budget)
        val totalSubGuests = subEvents.sumOf { it.guestCount ?: 0 }
        val displayGuests = if (totalSubGuests > 0) "${event.guestCount} (Main) / $totalSubGuests (Functions sum)" else "${event.guestCount}"
        val metaRect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 58f)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(metaRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(metaRect, 6f, 6f, strokePaint)
        drawTextBlock(canvas, "Event: ${event.title}", MARGIN + 10f, y + 9f, 270, boldPaint)
        drawTextBlock(canvas, "Client: ${event.clientName.ifBlank { "Private Client" }}", MARGIN + 290f, y + 9f, 230, bodyPaint)
        drawTextBlock(canvas, "Dates: ${event.startDate} – ${event.endDate}", MARGIN + 10f, y + 25f, 270, bodyPaint)
        drawTextBlock(canvas, "Venue: ${event.venue}", MARGIN + 290f, y + 25f, 230, bodyPaint)
        drawTextBlock(canvas, "Expected Guests: $displayGuests", MARGIN + 10f, y + 41f, 500, boldPaint)
        y = metaRect.bottom + 14f

        // 2. Sub-Events Schedule
        drawSectionTitle("1. FUNCTIONS / SUB-EVENTS SCHEDULE (${subEvents.size})")
        if (subEvents.isEmpty()) {
            drawTextBlock(canvas, "Single-day event (${event.startDate}). No separate functions configured.", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), mutedPaint)
            y += 18f
        } else {
            subEvents.sortedWith(compareBy({ it.eventDate }, { it.sortOrder })).forEach { sub ->
                ensureSpace(22f)
                val line = "${sub.title}  •  ${sub.eventDate}  (${sub.startTime}–${sub.endTime})  •  Hall: ${sub.venueHall.ifBlank { event.venue }}  •  Guests: ${sub.guestCount ?: event.guestCount}"
                drawTextBlock(canvas, line, MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), bodyPaint)
                y += 15f
                if (sub.notes.isNotBlank()) {
                    drawTextBlock(canvas, "   Note: ${sub.notes}", MARGIN + 6f, y, (CONTENT_WIDTH - 16f).toInt(), mutedPaint)
                    y += 13f
                }
            }
        }
        y += 8f

        // 3. Run-of-Show Timeline Cues
        val subById = subEvents.associateBy { it.id }
        drawSectionTitle("2. RUN-OF-SHOW TIMELINE (${cues.size} cues)")
        if (cues.isEmpty()) {
            drawTextBlock(canvas, "No timeline cues added yet.", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), mutedPaint)
            y += 18f
        } else {
            cues.sortedWith(compareBy({ it.startTimeMinutes }, { it.sortOrder })).forEach { cue ->
                ensureSpace(22f)
                val timeStr = TimelineTimeUtils.formatRange(cue.startTimeMinutes, cue.durationMinutes)
                val funcTag = subById[cue.subEventId]?.title?.let { " [$it]" }.orEmpty()
                drawTextBlock(canvas, "$timeStr  —  ${cue.title}$funcTag", MARGIN + 6f, y, 365, boldPaint)
                drawTextBlock(canvas, "${cue.assignedVendorOrRole} • ${cue.status}", MARGIN + 380f, y, 148, mutedPaint)
                y += 15f
            }
        }
        y += 8f

        // 4. Assigned Crew & Team Leaders (NO pay rates!)
        val sortedCrew = crewAssignments
            .filter { it.eventId == event.id }
            .sortedWith(compareBy({ !it.isTeamLeader }, { it.shiftDate }, { it.startTime }))
        drawSectionTitle("3. ASSIGNED CREW & TEAM LEADERS (${sortedCrew.size})")
        if (sortedCrew.isEmpty()) {
            drawTextBlock(canvas, "No crew shifts assigned yet.", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), mutedPaint)
            y += 18f
        } else {
            sortedCrew.take(28).forEach { asg ->
                ensureSpace(18f)
                val member = crewById(asg.crewMemberId)
                val tlPrefix = if (asg.isTeamLeader) "[TL] " else "• "
                val name = member?.name ?: "Crew Member"
                val phone = member?.phone?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                drawTextBlock(
                    canvas,
                    "$tlPrefix$name$phone  —  ${asg.dutyRole}  •  ${asg.shiftDate} ${asg.startTime}-${asg.endTime}",
                    MARGIN + 6f,
                    y,
                    (CONTENT_WIDTH - 12f).toInt(),
                    if (asg.isTeamLeader) boldPaint else bodyPaint
                )
                y += 14f
            }
        }
        y += 8f

        // 5. Catering / Menu Highlights & Special Instructions
        val sessions = cateringState.sessionsForEvent(event.id)
        drawSectionTitle("4. MENU / CATERING HIGHLIGHTS (${sessions.size} sessions)")
        if (sessions.isEmpty()) {
            drawTextBlock(canvas, "No catering sessions configured.", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), mutedPaint)
            y += 18f
        } else {
            sessions.forEach { ses ->
                ensureSpace(28f)
                drawTextBlock(
                    canvas,
                    "${ses.sessionName}  •  ${ses.confirmedGuests} guests (${ses.serviceStyle}, ${ses.cateringMode})",
                    MARGIN + 6f,
                    y,
                    (CONTENT_WIDTH - 12f).toInt(),
                    boldPaint
                )
                y += 13f
                val dishNames = cateringState.dishesForSession(ses.id).mapNotNull { dish ->
                    cateringState.recipesById[dish.recipeId]?.name
                }
                val dishLine = if (dishNames.isNotEmpty()) {
                    "Dishes: ${dishNames.joinToString(", ")}"
                } else if (ses.outsourcedMenuSummary.isNotBlank()) {
                    "Menu: ${ses.outsourcedMenuSummary}"
                } else "Dishes pending menu selection."
                drawTextBlock(canvas, dishLine, MARGIN + 10f, y, (CONTENT_WIDTH - 20f).toInt(), mutedPaint)
                y += 15f
            }
        }
        if (event.notes.isNotBlank()) {
            ensureSpace(24f)
            drawTextBlock(canvas, "Special Instructions / Allergy Notes: ${event.notes}", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), bodyPaint)
            y += 18f
        }
        y += 6f

        // 6. Dispatched Stock / Kit Checklist Summary (NO prices!)
        val allocs = stockState.allocationsForEvent(event.id)
        drawSectionTitle("5. DISPATCHED STOCK & KIT CHECKLIST (${allocs.size} items)")
        if (allocs.isEmpty()) {
            drawTextBlock(canvas, "No stock allocations dispatched yet.", MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), mutedPaint)
            y += 18f
        } else {
            allocs.take(30).forEach { alloc ->
                ensureSpace(16f)
                val check = "[ ] ${alloc.itemName}  —  Qty: ${alloc.totalRequiredQty} (Own: ${alloc.ownAllocatedQty}, Rent: ${alloc.rentedQty})  •  ${alloc.status}"
                drawTextBlock(canvas, check, MARGIN + 6f, y, (CONTENT_WIDTH - 12f).toInt(), bodyPaint)
                y += 13.5f
            }
        }

        val foot = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("$footerNote  •  Page $pageNumber", PAGE_WIDTH / 2f, PAGE_HEIGHT - 20f, foot)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "beos").apply { mkdirs() }
        val file = File(dir, "BEO_${event.id.take(10)}_${language.code}.pdf")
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

    private fun drawTextBlock(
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

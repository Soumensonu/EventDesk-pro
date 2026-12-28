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
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.feature.team.TeamDateUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Printable A4 Duty Sheet PDF generator (ZERO prices, ZERO client billing, ZERO profit leaks, ZERO crew pay rates).
 * Supports both Single Event Duty Sheet and Full Day Duty Plan across multiple pages safely.
 */
object DutySheetPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val TL_BG = Color.parseColor("#FEF3C7")

    fun generateEventDutySheet(
        context: Context,
        businessName: String,
        businessId: String,
        event: EventRecord,
        assignments: List<CrewAssignmentEntity>,
        crewById: (String) -> CrewMemberEntity?,
        language: AppLanguage
    ): File {
        val heading = when (language) {
            AppLanguage.BENGALI -> "ইভেন্ট ডিউটি শিট"
            AppLanguage.HINDI -> "इवेंट ड्यूटी शीट"
            else -> "EVENT DUTY SHEET"
        }
        val sections = listOf(
            DutySheetSection(
                title = event.title,
                subtitle = "${event.venue}  •  ${event.startDate} – ${event.endDate}",
                assignments = assignments.sortedWith(compareBy({ it.shiftDate }, { !it.isTeamLeader }, { it.startTime }))
            )
        )
        return buildPdf(
            context = context,
            filePrefix = "duty_event_${event.id.take(10)}",
            businessName = businessName,
            businessId = businessId,
            heading = heading,
            metaRight = "TEAM: ${assignments.size}",
            metaSummary = "Event: ${event.title}  •  Venue: ${event.venue}",
            sections = sections,
            crewById = crewById
        )
    }

    fun generateDayDutyPlan(
        context: Context,
        businessName: String,
        businessId: String,
        isoDate: String,
        eventsById: Map<String, EventRecord>,
        assignments: List<CrewAssignmentEntity>,
        crewById: (String) -> CrewMemberEntity?,
        language: AppLanguage
    ): File {
        val dateLabel = TeamDateUtils.formatDisplay(isoDate)
        val heading = when (language) {
            AppLanguage.BENGALI -> "দৈনিক ডিউটি প্ল্যান"
            AppLanguage.HINDI -> "दैनिक ड्यूटी प्लान"
            else -> "DAY DUTY PLAN"
        }
        val grouped = assignments.groupBy { it.eventId }
        val sections = grouped.map { (evId, list) ->
            val ev = eventsById[evId]
            DutySheetSection(
                title = ev?.title ?: "Event ($evId)",
                subtitle = ev?.venue ?: "Reporting venue as assigned",
                assignments = list.sortedWith(compareBy({ !it.isTeamLeader }, { it.startTime }))
            )
        }
        return buildPdf(
            context = context,
            filePrefix = "duty_day_${isoDate.replace("-", "")}",
            businessName = businessName,
            businessId = businessId,
            heading = heading,
            metaRight = dateLabel,
            metaSummary = "Date: $dateLabel  •  Events: ${sections.size}  •  Total Shifts: ${assignments.size}",
            sections = sections,
            crewById = crewById
        )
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
        context.startActivity(Intent.createChooser(intent, "Share Duty Sheet PDF"))
    }

    private data class DutySheetSection(
        val title: String,
        val subtitle: String,
        val assignments: List<CrewAssignmentEntity>
    )

    private fun buildPdf(
        context: Context,
        filePrefix: String,
        businessName: String,
        businessId: String,
        heading: String,
        metaRight: String,
        metaSummary: String,
        sections: List<DutySheetSection>,
        crewById: (String) -> CrewMemberEntity?
    ): File {
        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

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
        val subBannerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        fun drawBanner(c: Canvas, isFirstPage: Boolean): Float {
            c.drawColor(Color.WHITE)
            fillPaint.color = NAVY
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, fillPaint)
            fillPaint.color = GOLD
            c.drawRect(0f, 72f, PAGE_WIDTH.toFloat(), 76f, fillPaint)

            c.drawText(businessName.uppercase(), MARGIN, 34f, titlePaint)
            c.drawText("$heading  •  $businessId", MARGIN, 54f, subBannerPaint)

            val badgeRect = RectF(PAGE_WIDTH - MARGIN - 118f, 22f, PAGE_WIDTH - MARGIN, 52f)
            fillPaint.color = GOLD
            c.drawRoundRect(badgeRect, 6f, 6f, fillPaint)
            val badgeText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(metaRight, badgeRect.centerX(), badgeRect.centerY() + 3.5f, badgeText)

            var curY = 92f
            if (isFirstPage) {
                val summaryRect = RectF(MARGIN, curY, PAGE_WIDTH - MARGIN, curY + 32f)
                fillPaint.color = LIGHT_BG
                c.drawRoundRect(summaryRect, 6f, 6f, fillPaint)
                c.drawRoundRect(summaryRect, 6f, 6f, strokePaint)
                drawStatic(c, metaSummary, MARGIN + 10f, curY + 10f, (CONTENT_WIDTH - 20f).toInt(), boldBodyPaint)
                curY += 44f
            }
            return curY
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            fillPaint.color = BORDER
            c.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, fillPaint)
            c.drawText(
                "EventDesk Pro • Crew Duty Sheet (Operational Copy — No Prices / Billing Included)",
                MARGIN,
                PAGE_HEIGHT - 22f,
                mutedPaint
            )
            val rightFooter = TextPaint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Page $pNum", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 22f, rightFooter)
        }

        fun nextPage(): Float {
            drawFooter(canvas, pageNum)
            pdf.finishPage(page)
            pageNum += 1
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            return drawBanner(canvas, isFirstPage = false)
        }

        var y = drawBanner(canvas, isFirstPage = true)

        // Column X offsets across CONTENT_WIDTH (531f)
        val colNameW = 112f
        val colRoleW = 72f
        val colTimeW = 86f
        val colSpotW = 128f
        val colPhoneW = 75f
        val colStatusW = CONTENT_WIDTH - (colNameW + colRoleW + colTimeW + colSpotW + colPhoneW)

        val xName = MARGIN
        val xRole = xName + colNameW
        val xTime = xRole + colRoleW
        val xSpot = xTime + colTimeW
        val xPhone = xSpot + colSpotW
        val xStatus = xPhone + colPhoneW

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            fillPaint.color = NAVY
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f, fillPaint)
            c.drawText("Crew Name", xName + 6f, topY + 14.5f, headerCellPaint)
            c.drawText("Duty Role", xRole + 4f, topY + 14.5f, headerCellPaint)
            c.drawText("Date / Shift", xTime + 4f, topY + 14.5f, headerCellPaint)
            c.drawText("Reporting / Notes", xSpot + 4f, topY + 14.5f, headerCellPaint)
            c.drawText("Phone", xPhone + 4f, topY + 14.5f, headerCellPaint)
            c.drawText("Status", xStatus + 4f, topY + 14.5f, headerCellPaint)
            return topY + 22f
        }

        if (sections.isEmpty()) {
            drawStatic(canvas, "No crew assignments scheduled for this selection.", MARGIN, y + 12f, CONTENT_WIDTH.toInt(), mutedPaint)
        } else {
            sections.forEach { section ->
                if (y > PAGE_HEIGHT - 120f) {
                    y = nextPage()
                }
                val leader = section.assignments.firstOrNull { it.isTeamLeader }?.let { crewById(it.crewMemberId) }
                canvas.drawText(section.title, MARGIN, y + 14f, sectionTitlePaint)
                y += 18f
                val subLine = buildString {
                    append(section.subtitle)
                    if (leader != null) {
                        append("  •  Team Leader: ${leader.name} (${leader.phone})")
                    }
                }
                drawStatic(canvas, subLine, MARGIN, y, CONTENT_WIDTH.toInt(), mutedPaint)
                y += 16f

                y = drawTableHeader(canvas, y)

                if (section.assignments.isEmpty()) {
                    fillPaint.color = LIGHT_BG
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, fillPaint)
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, strokePaint)
                    canvas.drawText("No crew assigned yet.", MARGIN + 8f, y + 15f, mutedPaint)
                    y += 32f
                } else {
                    section.assignments.forEachIndexed { idx, asg ->
                        val member = crewById(asg.crewMemberId)
                        val nameText = (member?.name ?: "Crew") + if (asg.isTeamLeader) " [TL]" else ""
                        val timeText = "${TeamDateUtils.formatShort(asg.shiftDate)}\n${asg.startTime}–${asg.endTime}"
                        val spotText = buildString {
                            append(asg.reportingLocation.ifBlank { "Venue gate" })
                            if (asg.notes.isNotBlank()) append("\n${asg.notes}")
                        }
                        val phoneText = member?.phone?.ifBlank { "—" } ?: "—"

                        val hName = measureHeight(nameText, (colNameW - 10f).toInt(), boldBodyPaint)
                        val hRole = measureHeight(asg.dutyRole, (colRoleW - 8f).toInt(), bodyPaint)
                        val hTime = measureHeight(timeText, (colTimeW - 8f).toInt(), bodyPaint)
                        val hSpot = measureHeight(spotText, (colSpotW - 8f).toInt(), bodyPaint)
                        val rowH = maxOf(26f, hName + 10f, hRole + 10f, hTime + 10f, hSpot + 10f)

                        if (y + rowH > PAGE_HEIGHT - 54f) {
                            y = nextPage()
                            y = drawTableHeader(canvas, y)
                        }

                        fillPaint.color = when {
                            asg.isTeamLeader -> TL_BG
                            idx % 2 == 1 -> LIGHT_BG
                            else -> Color.WHITE
                        }
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                        drawStatic(canvas, nameText, xName + 5f, y + 5f, (colNameW - 10f).toInt(), boldBodyPaint)
                        drawStatic(canvas, asg.dutyRole, xRole + 4f, y + 5f, (colRoleW - 8f).toInt(), bodyPaint)
                        drawStatic(canvas, timeText, xTime + 4f, y + 5f, (colTimeW - 8f).toInt(), bodyPaint)
                        drawStatic(canvas, spotText, xSpot + 4f, y + 5f, (colSpotW - 8f).toInt(), bodyPaint)
                        drawStatic(canvas, phoneText, xPhone + 4f, y + 5f, (colPhoneW - 8f).toInt(), mutedPaint)
                        drawStatic(canvas, asg.status, xStatus + 4f, y + 5f, (colStatusW - 6f).toInt(), boldBodyPaint)

                        y += rowH
                    }
                    y += 18f
                }
            }
        }

        drawFooter(canvas, pageNum)
        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "duty_sheets").apply { mkdirs() }
        val outFile = File(outDir, "${filePrefix}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }

    private fun measureHeight(text: String, width: Int, paint: TextPaint): Float {
        if (text.isEmpty()) return 10f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(24))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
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

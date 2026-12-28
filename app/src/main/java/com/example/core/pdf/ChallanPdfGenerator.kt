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
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofPhotoEntity
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.i18n.AppLanguage
import com.example.feature.stock.domain.ChallanPdfLocalization
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.formatStockDateTime
import java.io.File
import java.io.FileOutputStream

/**
 * Native zero-dependency A4 PDF Challan Generator using PdfDocument + TextPaint + StaticLayout
 * for full Unicode/Indic script rendering across all 8 Pan-India languages.
 */
object ChallanPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 32f

    private val NAVY = Color.parseColor("#111827")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#4B5563")
    private val BORDER = Color.parseColor("#D1D5DB")
    private val LIGHT_BG = Color.parseColor("#F9F7F1")

    fun generateChallanPdf(
        context: Context,
        businessName: String,
        businessId: String,
        eventTitle: String,
        venue: String,
        challan: ChallanEntity,
        items: List<ChallanItemEntity>,
        language: AppLanguage,
        signatures: List<DocumentSignatureEntity> = emptyList(),
        proofPhotos: List<ProofPhotoEntity> = emptyList()
    ): File {
        val labels = ChallanPdfLocalization.labelsFor(language)
        val type = runCatching { ChallanType.valueOf(challan.challanType) }.getOrDefault(ChallanType.OWN_DISPATCH)

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        // White print-friendly background
        canvas.drawColor(Color.WHITE)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER
        }

        // Top Obsidian-Navy Header Banner
        fillPaint.color = NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, fillPaint)
        fillPaint.color = GOLD
        canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, fillPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(businessName.uppercase(), MARGIN, 42f, titlePaint)
        canvas.drawText("${labels.title}  •  $businessId", MARGIN, 66f, subtitlePaint)

        // Challan Type Badge (Right side of header)
        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 130f, 28f, PAGE_WIDTH - MARGIN, 62f)
        fillPaint.color = GOLD
        canvas.drawRoundRect(badgeRect, 8f, 8f, fillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(type.badge, badgeRect.centerX(), badgeRect.centerY() + 4f, badgeTextPaint)

        var y = 118f

        // Metadata Box
        val metaRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 96f)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(metaRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(metaRect, 8f, 8f, strokePaint)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val col1X = MARGIN + 12f
        val col2X = PAGE_WIDTH / 2f + 6f
        y += 20f
        drawMetaPair(canvas, labels.challanNo, challan.challanNumber, col1X, y, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.date, formatStockDateTime(challan.timestamp), col2X, y, labelPaint, bodyPaint)
        y += 22f
        drawMetaPair(canvas, labels.event, eventTitle.take(32), col1X, y, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.vendor, challan.vendorName.take(28), col2X, y, labelPaint, bodyPaint)
        y += 22f
        drawMetaPair(canvas, labels.venue, venue.take(32), col1X, y, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.vehicle, challan.vehicleNumber.ifBlank { "-" }, col2X, y, labelPaint, bodyPaint)
        y += 22f
        drawMetaPair(canvas, labels.supervisor, "${challan.supervisorName} (${challan.driverPhone.ifBlank { "-" }})", col1X, y, labelPaint, bodyPaint)

        y = metaRect.bottom + 20f

        // Table Header
        val tableLeft = MARGIN
        val tableRight = PAGE_WIDTH - MARGIN
        val tableWidth = tableRight - tableLeft
        val colWidths = floatArrayOf(0.32f, 0.11f, 0.10f, 0.12f, 0.11f, 0.24f)
        val headers = listOf(labels.colItem, labels.colExpected, labels.colGood, labels.colDamaged, labels.colMissing, labels.colNotes)

        fillPaint.color = NAVY
        canvas.drawRect(tableLeft, y, tableRight, y + 28f, fillPaint)
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var cx = tableLeft
        headers.forEachIndexed { idx, h ->
            val w = tableWidth * colWidths[idx]
            drawStaticCell(canvas, h, cx + 6f, y + 8f, (w - 10f).toInt(), thPaint)
            cx += w
        }
        y += 28f

        // Table Rows
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9.5f
        }
        items.forEachIndexed { rowIdx, item ->
            val noteText = item.preExistingDefectNote.ifBlank { "-" }
            val nameLayout = buildStaticLayout(item.itemName, (tableWidth * colWidths[0] - 10f).toInt(), cellPaint)
            val noteLayout = buildStaticLayout(noteText, (tableWidth * colWidths[5] - 10f).toInt(), cellPaint)
            val rowHeight = maxOf(28f, maxOf(nameLayout.height, noteLayout.height) + 12f)

            if (rowIdx % 2 == 1) {
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRect(tableLeft, y, tableRight, y + rowHeight, fillPaint)
            }
            canvas.drawRect(tableLeft, y, tableRight, y + rowHeight, strokePaint)

            var rx = tableLeft
            val values = listOf(
                item.itemName,
                item.expectedQty.toString(),
                item.goodQty.toString(),
                item.damagedQty.toString(),
                item.missingQty.toString(),
                noteText
            )
            values.forEachIndexed { idx, text ->
                val w = tableWidth * colWidths[idx]
                drawStaticCell(canvas, text, rx + 6f, y + 6f, (w - 10f).toInt(), cellPaint)
                rx += w
                if (idx < values.lastIndex) {
                    canvas.drawLine(rx, y, rx, y + rowHeight, strokePaint)
                }
            }
            y += rowHeight
        }

        // Pre-existing defect / notes box
        y += 18f
        val notesRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 70f)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(notesRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(notesRect, 6f, 6f, strokePaint)
        drawStaticCell(canvas, labels.defectHeading, MARGIN + 10f, y + 8f, (tableWidth - 20f).toInt(), labelPaint)
        val combinedNotes = buildString {
            if (challan.notes.isNotBlank()) append(challan.notes)
            val defectNotes = items.filter { it.preExistingDefectNote.isNotBlank() }
                .joinToString(" | ") { "${it.itemName}: ${it.preExistingDefectNote}" }
            if (defectNotes.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append(defectNotes)
            }
            if (isEmpty()) append("No pre-existing defects recorded at gate check.")
        }
        drawStaticCell(canvas, combinedNotes, MARGIN + 10f, y + 26f, (tableWidth - 20f).toInt(), bodyPaint)

        // Dual Signature Boxes at bottom
        val sigTop = PAGE_HEIGHT - 138f
        val sigWidth = (tableWidth - 24f) / 2f
        val leftSig = RectF(MARGIN, sigTop, MARGIN + sigWidth, sigTop + 72f)
        val rightSig = RectF(MARGIN + sigWidth + 24f, sigTop, PAGE_WIDTH - MARGIN, sigTop + 72f)
        canvas.drawRoundRect(leftSig, 6f, 6f, strokePaint)
        canvas.drawRoundRect(rightSig, 6f, 6f, strokePaint)

        val handedOverSig = signatures.firstOrNull {
            it.signerRole.equals("Storekeeper", true) || it.signerRole.equals("Supervisor", true)
        } ?: signatures.firstOrNull()
        val receivedBySig = signatures.firstOrNull {
            it.id != handedOverSig?.id &&
                (it.signerRole.equals("Vendor", true) || it.signerRole.equals("Client", true))
        } ?: signatures.firstOrNull { it.id != handedOverSig?.id }

        PdfProofRenderer.drawSignatureInBox(canvas, leftSig, handedOverSig, labels.handedOverBy, labelPaint)
        PdfProofRenderer.drawSignatureInBox(canvas, rightSig, receivedBySig, labels.receivedBy, labelPaint)

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.footerNote, PAGE_WIDTH / 2f, PAGE_HEIGHT - 28f, footerPaint)

        pdf.finishPage(page)

        // Append trailing Visual Proof Annex page(s) when proof photos exist
        PdfProofRenderer.appendVisualProofAnnexPages(
            pdf = pdf,
            startPageNumber = 2,
            documentTitle = "${challan.challanNumber} • ${eventTitle.take(28)}",
            businessName = businessName,
            photos = proofPhotos,
            pageWidth = PAGE_WIDTH,
            pageHeight = PAGE_HEIGHT,
            margin = MARGIN
        )

        val dir = File(context.cacheDir, "challans").apply { mkdirs() }
        val file = File(dir, "${challan.challanNumber}_${language.code}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF Challan"))
    }

    private fun drawMetaPair(
        canvas: android.graphics.Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        labelPaint: TextPaint,
        bodyPaint: TextPaint
    ) {
        canvas.drawText("$label: ", x, y, labelPaint)
        val offset = labelPaint.measureText("$label: ")
        canvas.drawText(value, x + offset, y, bodyPaint)
    }

    private fun buildStaticLayout(text: String, width: Int, paint: TextPaint): StaticLayout {
        val safeW = width.coerceAtLeast(24)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticCell(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint
    ) {
        val layout = buildStaticLayout(text, width, paint)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}

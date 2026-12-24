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
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.PaymentSlabEntity
import com.example.core.i18n.AppLanguage
import com.example.feature.finance.domain.EventFinanceSnapshot
import com.example.feature.finance.domain.FinanceDocType
import com.example.feature.finance.domain.InvoicePdfLocalization
import com.example.feature.finance.domain.formatFinanceDate
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

/**
 * Native zero-dependency A4 PDF Quotation & Final Invoice Generator using
 * PdfDocument + TextPaint + StaticLayout for full Indic Unicode script support
 * across all 8 Pan-India share languages.
 */
object InvoicePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f

    private val NAVY = Color.parseColor("#111827")
    private val GOLD = Color.parseColor("#B8860B")
    private val EMERALD = Color.parseColor("#047857")
    private val CRIMSON = Color.parseColor("#B91C1C")
    private val SLATE = Color.parseColor("#4B5563")
    private val BORDER = Color.parseColor("#D1D5DB")
    private val LIGHT_BG = Color.parseColor("#F9F7F1")

    private fun fmtInr(amount: Long): String {
        val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        return "₹${nf.format(amount)}"
    }

    fun generatePdf(
        context: Context,
        businessName: String,
        businessId: String,
        eventTitle: String,
        venue: String,
        docType: FinanceDocType,
        snapshot: EventFinanceSnapshot,
        quotation: ClientQuotationEntity?,
        slabs: List<PaymentSlabEntity>,
        language: AppLanguage
    ): File {
        val labels = InvoicePdfLocalization.labelsFor(language)
        val docTitle = if (docType == FinanceDocType.QUOTATION) labels.quotationTitle else labels.invoiceTitle
        val docNumber = if (docType == FinanceDocType.QUOTATION) {
            quotation?.quotationNumber ?: "QT-2026-000"
        } else {
            quotation?.invoiceNumber ?: "INV-2026-000"
        }
        val clientName = quotation?.clientName?.ifBlank { "Private Client" } ?: "Private Client"
        val clientPhone = quotation?.clientPhone?.ifBlank { "-" } ?: "-"
        val clientAddress = quotation?.clientAddress.orEmpty()

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER
        }

        // Top Obsidian-Navy + Gold Header
        fillPaint.color = NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, fillPaint)
        fillPaint.color = GOLD
        canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, fillPaint)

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
        canvas.drawText(businessName.uppercase(), MARGIN, 42f, titlePaint)
        drawStaticCell(canvas, "$docTitle  •  $businessId", MARGIN, 56f, 340, subPaint)

        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 134f, 30f, PAGE_WIDTH - MARGIN, 62f)
        fillPaint.color = GOLD
        canvas.drawRoundRect(badgeRect, 8f, 8f, fillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(docNumber, badgeRect.centerX(), badgeRect.centerY() + 4f, badgeTextPaint)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Metadata Card
        var y = 114f
        val metaRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(metaRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(metaRect, 8f, 8f, strokePaint)

        val col1X = MARGIN + 12f
        val col2X = PAGE_WIDTH / 2f + 10f
        drawMetaPair(canvas, labels.docNo, docNumber, col1X, y + 18f, labelPaint, boldBodyPaint)
        drawMetaPair(canvas, labels.date, formatFinanceDate(System.currentTimeMillis()), col2X, y + 18f, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.client, clientName.take(28), col1X, y + 38f, labelPaint, boldBodyPaint)
        drawMetaPair(canvas, labels.phone, clientPhone, col2X, y + 38f, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.event, eventTitle.take(28), col1X, y + 58f, labelPaint, bodyPaint)
        drawMetaPair(canvas, labels.venue, venue.take(26), col2X, y + 58f, labelPaint, bodyPaint)
        if (clientAddress.isNotBlank()) {
            drawStaticCell(canvas, clientAddress.take(78), col1X, y + 66f, 500, labelPaint)
        }

        y = metaRect.bottom + 18f

        // Billing Line Items Table
        val tableLeft = MARGIN
        val tableRight = PAGE_WIDTH - MARGIN
        val tableWidth = tableRight - tableLeft
        val colW1 = tableWidth * 0.46f
        val colW2 = tableWidth * 0.30f
        val colW3 = tableWidth * 0.24f

        fillPaint.color = NAVY
        canvas.drawRect(tableLeft, y, tableRight, y + 26f, fillPaint)
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        drawStaticCell(canvas, labels.colDescription, tableLeft + 8f, y + 7f, (colW1 - 12f).toInt(), thPaint)
        drawStaticCell(canvas, labels.colDetails, tableLeft + colW1 + 8f, y + 7f, (colW2 - 12f).toInt(), thPaint)
        drawStaticCell(canvas, labels.colAmount, tableLeft + colW1 + colW2 + 8f, y + 7f, (colW3 - 12f).toInt(), thPaint)
        y += 26f

        val lines = buildList {
            add(Triple(labels.basePackage, quotation?.status ?: "ACTIVE", fmtInr(snapshot.basePackageAmount)))
            if (snapshot.autoExtraPlatesAmount > 0L) {
                add(Triple(labels.extraPlates, "${snapshot.extraPlatesCount} × ${fmtInr(snapshot.extraPlateRate)}", fmtInr(snapshot.autoExtraPlatesAmount)))
            }
            if (snapshot.autoClientDamageRecovery > 0L) {
                add(Triple(labels.damageRecovery, "From Challans", fmtInr(snapshot.autoClientDamageRecovery)))
            }
            if (snapshot.lodgingClientAddOn > 0L) {
                add(Triple(labels.lodgingAddOn, "Rooms & Extras", fmtInr(snapshot.lodgingClientAddOn)))
            }
            if (snapshot.travelsClientAddOn > 0L) {
                add(Triple(labels.travelsAddOn, "Fleet & Transfers", fmtInr(snapshot.travelsClientAddOn)))
            }
            if (snapshot.printingClientAddOn > 0L) {
                add(Triple(labels.printingAddOn, "Invites & Branding", fmtInr(snapshot.printingClientAddOn)))
            }
            if (snapshot.discountAmount > 0L) {
                add(Triple(labels.discount, "Agreed rebate", "-${fmtInr(snapshot.discountAmount)}"))
            }
        }

        lines.forEachIndexed { idx, (desc, detail, amt) ->
            val rowH = 24f
            if (idx % 2 == 1) {
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRect(tableLeft, y, tableRight, y + rowH, fillPaint)
            }
            canvas.drawRect(tableLeft, y, tableRight, y + rowH, strokePaint)
            drawStaticCell(canvas, desc, tableLeft + 8f, y + 6f, (colW1 - 12f).toInt(), bodyPaint)
            drawStaticCell(canvas, detail, tableLeft + colW1 + 8f, y + 6f, (colW2 - 12f).toInt(), labelPaint)
            drawStaticCell(canvas, amt, tableLeft + colW1 + colW2 + 8f, y + 6f, (colW3 - 12f).toInt(), boldBodyPaint)
            canvas.drawLine(tableLeft + colW1, y, tableLeft + colW1, y + rowH, strokePaint)
            canvas.drawLine(tableLeft + colW1 + colW2, y, tableLeft + colW1 + colW2, y + rowH, strokePaint)
            y += rowH
        }

        // Totals Box
        y += 14f
        val totalsWidth = 250f
        val totalsLeft = tableRight - totalsWidth
        val totalsBoxH = if (docType == FinanceDocType.FINAL_INVOICE) 118f else 78f
        val totalsRect = RectF(totalsLeft, y, tableRight, y + totalsBoxH)
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(totalsRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(totalsRect, 8f, 8f, strokePaint)

        var ty = y + 18f
        drawTotalLine(canvas, labels.subtotal, fmtInr(snapshot.taxableSubtotal), totalsLeft + 10f, tableRight - 10f, ty, labelPaint, bodyPaint)
        ty += 18f
        val gstLabel = if (snapshot.gstEnabled) "${labels.gst} (${snapshot.gstPercent}%)" else "${labels.gst} (Exempt)"
        drawTotalLine(canvas, gstLabel, fmtInr(snapshot.gstAmount), totalsLeft + 10f, tableRight - 10f, ty, labelPaint, bodyPaint)
        ty += 22f
        val grandPaint = TextPaint(boldBodyPaint).apply { color = GOLD; textSize = 11.5f }
        drawTotalLine(canvas, labels.grandTotal, fmtInr(snapshot.grandClientReceivable), totalsLeft + 10f, tableRight - 10f, ty, boldBodyPaint, grandPaint)

        if (docType == FinanceDocType.FINAL_INVOICE) {
            ty += 22f
            val paidPaint = TextPaint(boldBodyPaint).apply { color = EMERALD }
            drawTotalLine(canvas, labels.paidReceived, fmtInr(snapshot.clientCollected), totalsLeft + 10f, tableRight - 10f, ty, labelPaint, paidPaint)
            ty += 18f
            val duePaint = TextPaint(boldBodyPaint).apply { color = if (snapshot.clientBalanceDue > 0L) CRIMSON else EMERALD }
            drawTotalLine(canvas, labels.balanceDue, fmtInr(snapshot.clientBalanceDue), totalsLeft + 10f, tableRight - 10f, ty, boldBodyPaint, duePaint)
        }

        // Payment Slabs Section (left side beside totals or below)
        val slabTop = totalsRect.bottom + 18f
        var nextY = slabTop
        if (slabs.isNotEmpty()) {
            drawStaticCell(canvas, labels.paymentSlabs, MARGIN, nextY, 320, boldBodyPaint)
            nextY += 16f
            slabs.take(5).forEach { slab ->
                val statusText = if (slab.isPaid) labels.statusPaid else labels.statusDue
                val statusColor = if (slab.isPaid) EMERALD else CRIMSON
                val pillPaint = TextPaint(labelPaint).apply { color = statusColor }
                val lineText = "${slab.slabTitle}  •  ${slab.dueDate}  •  ${fmtInr(slab.expectedAmount)}"
                drawStaticCell(canvas, lineText, MARGIN + 6f, nextY, 410, bodyPaint)
                drawStaticCell(canvas, statusText, tableRight - 70f, nextY, 68, pillPaint)
                nextY += 16f
            }
            nextY += 8f
        }

        // Terms & Notes
        val terms = quotation?.termsAndNotes?.ifBlank { "Thank you for partnering with $businessName." }
            ?: "Thank you for partnering with $businessName."
        val termsRect = RectF(MARGIN, nextY, tableRight, (nextY + 62f).coerceAtMost(PAGE_HEIGHT - 160f))
        fillPaint.color = LIGHT_BG
        canvas.drawRoundRect(termsRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(termsRect, 6f, 6f, strokePaint)
        drawStaticCell(canvas, labels.termsHeading, MARGIN + 10f, termsRect.top + 8f, (tableWidth - 20f).toInt(), labelPaint)
        drawStaticCell(canvas, terms, MARGIN + 10f, termsRect.top + 24f, (tableWidth - 20f).toInt(), bodyPaint)

        // Signatures
        val sigTop = PAGE_HEIGHT - 128f
        val sigW = (tableWidth - 24f) / 2f
        val leftSig = RectF(MARGIN, sigTop, MARGIN + sigW, sigTop + 66f)
        val rightSig = RectF(MARGIN + sigW + 24f, sigTop, tableRight, sigTop + 66f)
        canvas.drawRoundRect(leftSig, 6f, 6f, strokePaint)
        canvas.drawRoundRect(rightSig, 6f, 6f, strokePaint)
        drawStaticCell(canvas, labels.authSign, leftSig.left + 10f, leftSig.bottom - 18f, (sigW - 20f).toInt(), labelPaint)
        drawStaticCell(canvas, labels.clientSign, rightSig.left + 10f, rightSig.bottom - 18f, (sigW - 20f).toInt(), labelPaint)

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.footer, PAGE_WIDTH / 2f, PAGE_HEIGHT - 26f, footerPaint)

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val prefix = if (docType == FinanceDocType.QUOTATION) "QUOTE" else "INVOICE"
        val file = File(dir, "${prefix}_${docNumber}_${language.code}.pdf")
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
        context.startActivity(Intent.createChooser(intent, "Share $title"))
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

    private fun drawTotalLine(
        canvas: android.graphics.Canvas,
        label: String,
        value: String,
        leftX: Float,
        rightX: Float,
        y: Float,
        labelPaint: TextPaint,
        valPaint: TextPaint
    ) {
        canvas.drawText(label, leftX, y, labelPaint)
        val w = valPaint.measureText(value)
        canvas.drawText(value, rightX - w, y, valPaint)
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

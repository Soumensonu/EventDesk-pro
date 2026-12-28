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
import com.example.core.database.ops.GuestPassEntity
import com.example.core.database.ops.PassTier
import com.example.core.types.EventRecord
import com.example.feature.stock.qr.QrCodeUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Generates printable A4 sheets of attendee E-Passes / Badges with offline QR codes.
 * 2 columns × 4 rows = 8 passes per A4 page.
 * STRICTLY ZERO billing or pricing information.
 */
object EPassPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 24f
    private const val GAP_X = 14f
    private const val GAP_Y = 14f
    private const val COLS = 2
    private const val ROWS = 4
    private const val PASSES_PER_PAGE = COLS * ROWS

    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val BG = Color.parseColor("#F8FAFC")
    private val VIP_BG = Color.parseColor("#FEF3C7")
    private val STAFF_BG = Color.parseColor("#DCFCE7")
    private val VENDOR_BG = Color.parseColor("#DBEAFE")

    fun generatePassesPdf(
        context: Context,
        businessName: String,
        event: EventRecord,
        passes: List<GuestPassEntity>
    ): File {
        val pdf = PdfDocument()
        val cardW = (PAGE_WIDTH - MARGIN * 2f - GAP_X) / COLS
        val cardH = (PAGE_HEIGHT - MARGIN * 2f - GAP_Y * (ROWS - 1) - 18f) / ROWS

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER
        }
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val guestPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8.5f
        }
        val tierPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 7.5f
            textAlign = Paint.Align.CENTER
        }

        val chunks = passes.ifEmpty { emptyList() }.chunked(PASSES_PER_PAGE)
        val pageChunks = if (chunks.isEmpty()) listOf(emptyList()) else chunks

        pageChunks.forEachIndexed { pageIndex, pagePasses ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            pagePasses.forEachIndexed { idx, pass ->
                val col = idx % COLS
                val row = idx / COLS
                val left = MARGIN + col * (cardW + GAP_X)
                val top = MARGIN + row * (cardH + GAP_Y)
                val rect = RectF(left, top, left + cardW, top + cardH)

                fillPaint.color = BG
                canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
                canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

                // Dark navy header bar on each badge
                fillPaint.color = NAVY
                canvas.drawRoundRect(RectF(left, top, left + cardW, top + 34f), 10f, 10f, fillPaint)
                canvas.drawRect(left, top + 20f, left + cardW, top + 34f, fillPaint)
                fillPaint.color = GOLD
                canvas.drawRect(left, top + 33f, left + cardW, top + 35.5f, fillPaint)

                drawTextBlock(canvas, event.title.take(30), left + 10f, top + 9f, (cardW - 20f).toInt(), headerPaint)
                val dateSub = TextPaint(metaPaint).apply { color = Color.parseColor("#F5DF98"); textSize = 7.5f }
                canvas.drawText("${event.startDate}  •  $businessName", left + 10f, top + 28f, dateSub)

                // QR code on the right side
                val qrSize = 86f
                val qrLeft = left + cardW - qrSize - 10f
                val qrTop = top + 46f
                val qrBmp = QrCodeUtils.generateQrBitmap(pass.qrCodeToken, 240)
                if (qrBmp != null) {
                    canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)
                    qrBmp.recycle()
                }
                val tokenPaint = TextPaint(metaPaint).apply { textSize = 6.2f; textAlign = Paint.Align.CENTER }
                canvas.drawText(pass.id.take(14), qrLeft + qrSize / 2f, qrTop + qrSize + 9f, tokenPaint)

                // Left details
                val textW = (cardW - qrSize - 28f).toInt()
                drawTextBlock(canvas, pass.guestName, left + 10f, top + 48f, textW, guestPaint)

                // Tier pill
                val pillColor = when (pass.passTier) {
                    PassTier.VIP -> VIP_BG
                    PassTier.STAFF -> STAFF_BG
                    PassTier.VENDOR -> VENDOR_BG
                    else -> Color.parseColor("#E2E8F0")
                }
                val pillRect = RectF(left + 10f, top + 88f, left + 74f, top + 106f)
                fillPaint.color = pillColor
                canvas.drawRoundRect(pillRect, 9f, 9f, fillPaint)
                canvas.drawText(pass.passTier.uppercase(), pillRect.left + 10f, pillRect.centerY() + 3f, tierPaint)

                if (!pass.tableOrZone.isNullOrBlank()) {
                    drawTextBlock(canvas, "Zone: ${pass.tableOrZone}", left + 10f, top + 114f, textW, metaPaint)
                }
                drawTextBlock(canvas, event.venue.take(28), left + 10f, top + 132f, textW, metaPaint)
            }

            canvas.drawText(
                "$businessName • Printable E-Pass Sheet • Page ${pageIndex + 1} of ${pageChunks.size}",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 12f,
                footerPaint
            )
            pdf.finishPage(page)
        }

        val dir = File(context.cacheDir, "passes").apply { mkdirs() }
        val file = File(dir, "EPASSES_${event.id.take(10)}.pdf")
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
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(24))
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

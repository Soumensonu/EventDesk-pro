package com.example.core.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.StockKitEntity
import com.example.feature.stock.domain.StockCategory
import com.example.feature.stock.qr.QrCodeUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QrLabelSpec(
    val payload: String,
    val title: String,
    val category: String,
    val codeLabel: String,
    val isKit: Boolean = false
) {
    companion object {
        fun forItem(item: InventoryMasterEntity): QrLabelSpec {
            val catLabel = runCatching { StockCategory.valueOf(item.category).label }
                .getOrDefault(item.category.replace('_', ' '))
            return QrLabelSpec(
                payload = QrCodeUtils.stockQrPayload(item.id),
                title = item.itemName,
                category = catLabel,
                codeLabel = item.qrCodeLabel?.takeIf { it.isNotBlank() } ?: item.id.uppercase(Locale.ENGLISH),
                isKit = false
            )
        }

        fun forKit(kit: StockKitEntity, itemCount: Int): QrLabelSpec {
            val catLabel = runCatching { StockCategory.valueOf(kit.category).label }
                .getOrDefault(kit.category.replace('_', ' '))
            return QrLabelSpec(
                payload = QrCodeUtils.kitQrPayload(kit.id),
                title = kit.name,
                category = "KIT • $catLabel ($itemCount items)",
                codeLabel = kit.id.uppercase(Locale.ENGLISH),
                isKit = true
            )
        }
    }
}

/**
 * Generates printable A4 QR sticker sheets (3 columns x 6 rows = 18 labels/page)
 * fully offline using ZXing QR bitmaps and Android PdfDocument.
 */
object QrLabelPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 24f
    private const val MARGIN_TOP = 54f
    private const val MARGIN_BOTTOM = 30f
    private const val COLS = 3
    private const val ROWS = 6
    private const val GAP = 10f

    private val NAVY = Color.parseColor("#111827")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#4B5563")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val KIT_BG = Color.parseColor("#FEF9E7")

    fun generateLabelSheetPdf(
        context: Context,
        businessName: String,
        labels: List<QrLabelSpec>,
        filePrefix: String = "qr_labels"
    ): File {
        val safeLabels = if (labels.isEmpty()) {
            listOf(QrLabelSpec(QrCodeUtils.stockQrPayload("SAMPLE"), "Sample Item", "Stock", "EDP-SAMPLE"))
        } else {
            labels
        }

        val pdf = PdfDocument()
        val cellW = (PAGE_WIDTH - MARGIN_X * 2 - GAP * (COLS - 1)) / COLS
        val cellH = (PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - GAP * (ROWS - 1)) / ROWS
        val perPage = COLS * ROWS
        val totalPages = ((safeLabels.size + perPage - 1) / perPage).coerceAtLeast(1)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 9f
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 7.5f
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            textSize = 7.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = BORDER
            strokeWidth = 0.8f
        }

        for (pageIndex in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            // Header bar
            val titleText = "$businessName • Printable QR Stock Labels"
            canvas.drawText(titleText, MARGIN_X, 28f, headerTitlePaint)
            canvas.drawText(
                "Generated $dateStr • ${safeLabels.size} label(s) • Page ${pageIndex + 1} of $totalPages",
                MARGIN_X,
                42f,
                headerSubPaint
            )

            val sliceStart = pageIndex * perPage
            val sliceEnd = (sliceStart + perPage).coerceAtMost(safeLabels.size)
            for (idx in sliceStart until sliceEnd) {
                val localIdx = idx - sliceStart
                val row = localIdx / COLS
                val col = localIdx % COLS
                val left = MARGIN_X + col * (cellW + GAP)
                val top = MARGIN_TOP + row * (cellH + GAP)
                val rect = RectF(left, top, left + cellW, top + cellH)
                val spec = safeLabels[idx]

                cardFill.color = if (spec.isKit) KIT_BG else Color.WHITE
                canvas.drawRoundRect(rect, 6f, 6f, cardFill)
                canvas.drawRoundRect(rect, 6f, 6f, cardStroke)

                // QR bitmap on the left side of the sticker
                val qrSize = (cellH - 18f).coerceAtMost(76f).toInt()
                val qrBitmap = QrCodeUtils.generateQrBitmap(spec.payload, sizePx = 220)
                val qrLeft = (left + 8f).toInt()
                val qrTop = (top + (cellH - qrSize) / 2f).toInt()
                if (qrBitmap != null) {
                    canvas.drawBitmap(
                        qrBitmap,
                        null,
                        Rect(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                        null
                    )
                    qrBitmap.recycle()
                }

                val textLeft = left + 14f + qrSize
                val maxTextW = (left + cellW - 8f - textLeft).coerceAtLeast(24f)

                val ellipsizedName = TextUtils.ellipsize(spec.title, namePaint, maxTextW, TextUtils.TruncateAt.END).toString()
                val ellipsizedCat = TextUtils.ellipsize(spec.category, metaPaint, maxTextW, TextUtils.TruncateAt.END).toString()
                val ellipsizedCode = TextUtils.ellipsize(spec.codeLabel, codePaint, maxTextW, TextUtils.TruncateAt.END).toString()
                val ellipsizedPayload = TextUtils.ellipsize(spec.payload, metaPaint, maxTextW, TextUtils.TruncateAt.END).toString()

                var ty = top + 24f
                if (spec.isKit) {
                    canvas.drawText("KIT BUNDLE", textLeft, ty, codePaint)
                    ty += 12f
                }
                canvas.drawText(ellipsizedName, textLeft, ty, namePaint)
                ty += 13f
                canvas.drawText(ellipsizedCat, textLeft, ty, metaPaint)
                ty += 13f
                canvas.drawText(ellipsizedCode, textLeft, ty, codePaint)
                ty += 12f
                canvas.drawText(ellipsizedPayload, textLeft, ty, metaPaint)
            }

            // Footer
            val footer = "EventDesk Pro • Cut along border lines • Scan offline via Godown → Scan QR"
            canvas.drawText(footer, MARGIN_X, PAGE_HEIGHT - 12f, headerSubPaint)
            pdf.finishPage(page)
        }

        val dir = File(context.cacheDir, "qr_labels").apply { mkdirs() }
        val safePrefix = filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "qr_labels" }
        val file = File(dir, "${safePrefix}_${System.currentTimeMillis() % 100000}.pdf")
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
        context.startActivity(Intent.createChooser(intent, "Print or Share QR Labels"))
    }
}

package com.example.core.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofPhotoEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object PdfProofRenderer {
    private val TIME_FMT = SimpleDateFormat("dd MMM yy, hh:mm a", Locale.getDefault())
    private val NAVY = Color.parseColor("#0F172A")
    private val GOLD = Color.parseColor("#B8860B")
    private val SLATE = Color.parseColor("#475569")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val AMBER = Color.parseColor("#D97706")
    private val EMERALD = Color.parseColor("#059669")

    fun formatTimestamp(epochMs: Long): String = runCatching {
        TIME_FMT.format(Date(epochMs))
    }.getOrDefault("")

    /**
     * Safely decodes a local image file scaled down to fit within [maxDim] px to prevent OOM.
     */
    fun decodeScaledBitmap(path: String, maxDim: Int = 800): Bitmap? {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    /**
     * Draws a saved signature PNG, signer name, and timestamp cleanly inside [boxRect],
     * leaving bottom space for [fallbackLabel].
     */
    fun drawSignatureInBox(
        canvas: Canvas,
        boxRect: RectF,
        signature: DocumentSignatureEntity?,
        fallbackLabel: String,
        labelPaint: TextPaint
    ) {
        if (signature == null) {
            drawStatic(canvas, fallbackLabel, boxRect.left + 10f, boxRect.bottom - 18f, (boxRect.width() - 20f).toInt(), labelPaint)
            return
        }

        val bmp = decodeScaledBitmap(signature.imagePath, maxDim = 600)
        if (bmp != null) {
            val pad = 6f
            val availW = (boxRect.width() - pad * 2f).coerceAtLeast(10f)
            val availH = (boxRect.height() - 28f).coerceAtLeast(10f)
            val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val left = boxRect.left + (boxRect.width() - drawW) / 2f
            val top = boxRect.top + pad + (availH - drawH) / 2f
            val dest = RectF(left, top, left + drawW, top + drawH)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmp, null, dest, bmpPaint)
            bmp.recycle()
        }

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val caption = "${signature.signerName} (${signature.signerRole}) • ${formatTimestamp(signature.signedAt)}"
        drawStatic(canvas, caption, boxRect.left + 8f, boxRect.bottom - 20f, (boxRect.width() - 16f).toInt(), metaPaint)
        drawStatic(canvas, fallbackLabel, boxRect.left + 8f, boxRect.bottom - 10f, (boxRect.width() - 16f).toInt(), TextPaint(labelPaint).apply { textSize = 7f })
    }

    /**
     * Appends compact A4 "Visual Proof Annex" trailing pages (4 photos/page in a crisp 2x2 grid)
     * whenever [photos] is non-empty.
     */
    fun appendVisualProofAnnexPages(
        pdf: PdfDocument,
        startPageNumber: Int,
        documentTitle: String,
        businessName: String,
        photos: List<ProofPhotoEntity>,
        pageWidth: Int = 595,
        pageHeight: Int = 842,
        margin: Float = 32f
    ) {
        if (photos.isEmpty()) return
        val chunks = photos.chunked(4)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DF98")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE
            textSize = 8f
        }

        val contentW = pageWidth - margin * 2f
        val gap = 14f
        val cellW = (contentW - gap) / 2f
        val cellH = 310f

        chunks.forEachIndexed { chunkIdx, pagePhotos ->
            val pageNum = startPageNumber + chunkIdx
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            // Header bar
            fill.color = NAVY
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 66f, fill)
            fill.color = GOLD
            canvas.drawRect(0f, 62f, pageWidth.toFloat(), 66f, fill)

            canvas.drawText("VISUAL PROOF ANNEX", margin, 30f, titlePaint)
            canvas.drawText("$documentTitle  •  $businessName", margin, 49f, subPaint)

            val gridTop = 88f
            pagePhotos.forEachIndexed { idx, photo ->
                val col = idx % 2
                val row = idx / 2
                val left = margin + col * (cellW + gap)
                val top = gridTop + row * (cellH + gap)
                val card = RectF(left, top, left + cellW, top + cellH)

                fill.color = LIGHT_BG
                canvas.drawRoundRect(card, 10f, 10f, fill)
                canvas.drawRoundRect(card, 10f, 10f, stroke)

                // Phase pill bar
                val pillColor = if (photo.phase == "BEFORE") AMBER else EMERALD
                val pillRect = RectF(left + 10f, top + 10f, left + 92f, top + 28f)
                fill.color = pillColor
                canvas.drawRoundRect(pillRect, 6f, 6f, fill)
                val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 8f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(photo.phase, pillRect.centerX(), pillRect.centerY() + 3f, pillTextPaint)

                // Image area
                val imgTop = top + 36f
                val imgBottom = top + cellH - 52f
                val imgRect = RectF(left + 10f, imgTop, left + cellW - 10f, imgBottom)
                val bmp = decodeScaledBitmap(photo.imagePath, maxDim = 900)
                if (bmp != null) {
                    val scale = minOf(imgRect.width() / bmp.width.toFloat(), imgRect.height() / bmp.height.toFloat())
                    val dw = bmp.width * scale
                    val dh = bmp.height * scale
                    val dx = imgRect.left + (imgRect.width() - dw) / 2f
                    val dy = imgRect.top + (imgRect.height() - dh) / 2f
                    val dest = RectF(dx, dy, dx + dw, dy + dh)
                    canvas.drawBitmap(bmp, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    bmp.recycle()
                } else {
                    canvas.drawRoundRect(imgRect, 6f, 6f, stroke)
                    drawStatic(canvas, "Image unavailable", imgRect.left + 10f, imgRect.centerY(), (imgRect.width() - 20f).toInt(), mutedPaint)
                }

                // Caption & timestamp
                val captionLine = photo.caption?.takeIf { it.isNotBlank() } ?: "${photo.refType.replace('_', ' ')} proof"
                drawStatic(canvas, captionLine, left + 10f, imgBottom + 10f, (cellW - 20f).toInt(), capPaint)
                val metaLine = "By ${photo.capturedBy.ifBlank { "Staff" }} • ${formatTimestamp(photo.capturedAt)}"
                drawStatic(canvas, metaLine, left + 10f, imgBottom + 26f, (cellW - 20f).toInt(), mutedPaint)
            }

            // Footer
            val footerPaint = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText("Page $pageNum • Attached Audit Photo Proof ($businessName)", pageWidth / 2f, pageHeight - 24f, footerPaint)
            pdf.finishPage(page)
        }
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

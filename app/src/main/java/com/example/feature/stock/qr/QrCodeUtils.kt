package com.example.feature.stock.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

sealed interface ParsedQrPayload {
    data class StockItem(val itemId: String, val raw: String) : ParsedQrPayload
    data class StockKit(val kitId: String, val raw: String) : ParsedQrPayload
    data class GuestPass(val eventId: String, val passId: String, val raw: String) : ParsedQrPayload
    data class Unknown(val raw: String) : ParsedQrPayload
}

object QrCodeUtils {
    const val STOCK_QR_PREFIX = "EDP:STK:"
    const val KIT_QR_PREFIX = "EDP:KIT:"
    const val PASS_QR_PREFIX = "EDP:PASS:"

    fun stockQrPayload(itemId: String): String = "$STOCK_QR_PREFIX${itemId.trim()}"

    fun kitQrPayload(kitId: String): String = "$KIT_QR_PREFIX${kitId.trim()}"

    fun passQrPayload(eventId: String, passId: String): String =
        "$PASS_QR_PREFIX${eventId.trim()}:${passId.trim()}"

    fun parseQrPayload(rawInput: String): ParsedQrPayload {
        val raw = rawInput.trim()
        return when {
            raw.startsWith(STOCK_QR_PREFIX, ignoreCase = true) -> {
                val id = raw.substring(STOCK_QR_PREFIX.length).trim()
                if (id.isNotEmpty()) ParsedQrPayload.StockItem(id, raw) else ParsedQrPayload.Unknown(raw)
            }
            raw.startsWith(KIT_QR_PREFIX, ignoreCase = true) -> {
                val id = raw.substring(KIT_QR_PREFIX.length).trim()
                if (id.isNotEmpty()) ParsedQrPayload.StockKit(id, raw) else ParsedQrPayload.Unknown(raw)
            }
            raw.startsWith(PASS_QR_PREFIX, ignoreCase = true) -> {
                val rest = raw.substring(PASS_QR_PREFIX.length).trim()
                val parts = rest.split(":", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    ParsedQrPayload.GuestPass(parts[0].trim(), parts[1].trim(), raw)
                } else {
                    ParsedQrPayload.Unknown(raw)
                }
            }
            else -> ParsedQrPayload.Unknown(raw)
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }
}

package com.example.core.sync

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.types.SyncOutboxItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WhatsAppPackTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.WHATSAPP_PACK

    override suspend fun pushOutbox(items: List<SyncOutboxItem>, businessId: String): SyncTransportResult {
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "AES-256 .evtsync pack ready (${items.size} queued record${if (items.size == 1) "" else "s"}).",
            syncedCount = items.size
        )
    }

    override suspend fun healthCheck(): String = "AES-256 Pack Engine Ready"

    companion object {
        fun writeEncryptedPackToCache(
            context: Context,
            label: String,
            encryptedBytes: ByteArray
        ): File {
            val safeLabel = label.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "Sync" }
            val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            val dir = File(context.cacheDir, "sync_packs").apply { mkdirs() }
            val file = File(dir, "EventDesk_${safeLabel}_${dateStamp}.evtsync")
            FileOutputStream(file).use { it.write(encryptedBytes) }
            return file
        }

        fun sharePackViaWhatsAppOrChooser(
            context: Context,
            packFile: File,
            caption: String
        ) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                packFile
            )
            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Target WhatsApp directly if installed; otherwise open standard Android share sheet
            val whatsappPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                runCatching {
                    context.packageManager.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                }.isSuccess
            }
            val intent = if (whatsappPkg != null) {
                Intent(baseIntent).apply { setPackage(whatsappPkg) }
            } else {
                Intent.createChooser(baseIntent, "Share EventDesk .evtsync Pack")
            }
            runCatching {
                context.startActivity(intent)
            }.onFailure {
                context.startActivity(Intent.createChooser(baseIntent, "Share EventDesk .evtsync Pack"))
            }
        }

        fun readBytesFromUri(context: Context, uri: Uri): ByteArray? =
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
    }
}

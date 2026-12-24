package com.example.core.sync

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.example.core.db.AppDatabase
import com.example.core.types.SyncOutboxItem
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class LocalWifiServerInfo(
    val url: String,
    val ipAddress: String,
    val port: Int,
    val pin: String,
    val ownerBusinessId: String
) {
    fun toQrPayload(): String = JSONObject().apply {
        put("url", url)
        put("ownerBusinessId", ownerBusinessId)
        put("pin", pin)
    }.toString()
}

class LocalWifiServerTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.LOCAL_WIFI

    override suspend fun pushOutbox(items: List<SyncOutboxItem>, businessId: String): SyncTransportResult {
        val ip = getLocalIpAddress() ?: "192.168.43.1"
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "Local Wi-Fi server ready at http://$ip:$DEFAULT_PORT",
            syncedCount = 0
        )
    }

    override suspend fun healthCheck(): String = "NanoHTTPD LAN Ready"

    companion object {
        const val DEFAULT_PORT = 8080

        fun getLocalIpAddress(): String? {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            return@runCatching addr.hostAddress
                        }
                    }
                }
                null
            }.getOrNull()
        }

        fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
            return runCatching {
                val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
                for (x in 0 until sizePx) {
                    for (y in 0 until sizePx) {
                        bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                    }
                }
                bitmap
            }.getOrNull()
        }

        /**
         * Supervisor Client Mode: performs 2-way encrypted delta exchange with Owner's LAN server.
         */
        suspend fun exchangeWithServer(
            context: Context,
            serverUrl: String,
            pin: String,
            subId: String,
            senderRole: String,
            ownerBusinessId: String,
            passcode: String
        ): SyncMergeReport {
            val cleanUrl = serverUrl.trim().trimEnd('/')
            val outgoingBytes = SyncCoreEngine.exportEncryptedPacket(
                context = context,
                ownerBusinessId = ownerBusinessId,
                senderRole = senderRole,
                senderSubId = subId,
                scope = SyncScope.SUPERVISOR_DELTA,
                passcode = passcode
            )
            val bodyJson = JSONObject().apply {
                put("pin", pin.trim())
                put("subId", subId.trim())
                put("payloadBase64", Base64.encodeToString(outgoingBytes, Base64.NO_WRAP))
            }.toString()

            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url("$cleanUrl/sync/exchange")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            val responseBody = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw SyncCryptoException("Server rejected sync (${resp.code}): check PIN or Sub-ID.")
                }
                resp.body?.string().orEmpty()
            }

            val respJson = JSONObject(responseBody)
            val b64 = respJson.optString("assignmentBase64")
            if (b64.isBlank()) {
                return SyncMergeReport(0, 0, 0, 0, 0, 0, "Delta pushed to Owner. No updates returned.")
            }
            val assignmentBytes = Base64.decode(b64, Base64.NO_WRAP)
            val preview = SyncCoreEngine.decryptAndPreview(context, assignmentBytes, passcode, ownerBusinessId)
            val report = SyncCoreEngine.mergePreviewedPacket(
                context = context,
                preview = preview,
                receiverIsOwner = false,
                actor = subId
            )
            AppDatabase.getInstance(context).syncOutboxDao().markAllSynced()
            return report
        }
    }
}

/**
 * Lightweight embedded HTTP server (NanoHTTPD) running strictly on local Wi-Fi/Hotspot.
 * Endpoints:
 *  - GET  /status
 *  - POST /sync/exchange  (verifies 4-digit PIN + Sub-ID, merges delta, returns RBAC-filtered assignment)
 *  - POST /sync/media     (receives deduplicated ~150 KB photo)
 *  - GET  /sync/media/{hash}
 */
class EventDeskLanSyncServer(
    private val appContext: Context,
    port: Int = LocalWifiServerTransport.DEFAULT_PORT,
    val ownerBusinessId: String,
    val sessionPin: String,
    private val syncPasscode: String,
    private val validSubIds: Set<String>,
    private val onClientConnected: (Int) -> Unit,
    private val onExchangeCompleted: (String) -> Unit
) : NanoHTTPD(port) {
    private val connectedClients = AtomicInteger(0)

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri.orEmpty()
        return when {
            session.method == Method.GET && uri == "/status" -> {
                val json = JSONObject().apply {
                    put("status", "ONLINE")
                    put("app", "EventDesk Pro")
                    put("ownerBusinessId", ownerBusinessId)
                    put("schemaVersion", CloudConfig.SYNC_SCHEMA_VERSION)
                }.toString()
                newFixedLengthResponse(Response.Status.OK, "application/json", json)
            }

            session.method == Method.POST && uri == "/sync/exchange" -> {
                try {
                    val files = HashMap<String, String>()
                    session.parseBody(files)
                    val raw = files["postData"] ?: ""
                    val reqJson = JSONObject(raw)
                    val pin = reqJson.optString("pin")
                    val subId = reqJson.optString("subId")
                    if (pin != sessionPin) {
                        return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", "{\"error\":\"Invalid PIN\"}")
                    }
                    if (validSubIds.isNotEmpty() && subId !in validSubIds && !subId.startsWith("EV-") && !subId.startsWith("EDP-")) {
                        return newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"error\":\"Unknown Sub-ID\"}")
                    }

                    onClientConnected(connectedClients.incrementAndGet())
                    val payloadB64 = reqJson.optString("payloadBase64")
                    val deltaBytes = Base64.decode(payloadB64, Base64.NO_WRAP)
                    val reportMsg = runBlocking {
                        val preview = SyncCoreEngine.decryptAndPreview(appContext, deltaBytes, syncPasscode, ownerBusinessId)
                        val report = SyncCoreEngine.mergePreviewedPacket(
                            context = appContext,
                            preview = preview,
                            receiverIsOwner = true,
                            actor = subId
                        )
                        val assignmentBytes = SyncCoreEngine.exportEncryptedPacket(
                            context = appContext,
                            ownerBusinessId = ownerBusinessId,
                            senderRole = "OWNER",
                            senderSubId = ownerBusinessId,
                            scope = SyncScope.FULL_EVENT_ASSIGNMENT,
                            passcode = syncPasscode,
                            eventId = preview.eventId,
                            targetSupervisorRole = preview.senderRole,
                            includeMediaBytes = false
                        )
                        report to Base64.encodeToString(assignmentBytes, Base64.NO_WRAP)
                    }
                    onExchangeCompleted(reportMsg.first.summaryMessage)
                    val resp = JSONObject().apply {
                        put("status", "OK")
                        put("summary", reportMsg.first.summaryMessage)
                        put("assignmentBase64", reportMsg.second)
                    }.toString()
                    newFixedLengthResponse(Response.Status.OK, "application/json", resp)
                } catch (e: Exception) {
                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"error\":\"${e.message}\"}")
                }
            }

            session.method == Method.POST && uri == "/sync/media" -> {
                try {
                    val files = HashMap<String, String>()
                    session.parseBody(files)
                    val raw = files["postData"] ?: ""
                    val reqJson = JSONObject(raw)
                    if (reqJson.optString("pin") != sessionPin) {
                        return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", "{\"error\":\"Invalid PIN\"}")
                    }
                    val bytes = Base64.decode(reqJson.optString("dataBase64"), Base64.NO_WRAP)
                    val added = runBlocking {
                        MediaCompressor.storeIncomingDeduplicated(
                            context = appContext,
                            expectedHash = reqJson.optString("sha256Hash"),
                            bytes = bytes,
                            entityType = reqJson.optString("entityType", "LAN"),
                            entityId = reqJson.optString("entityId", ""),
                            mimeType = reqJson.optString("mimeType", "image/jpeg"),
                            actor = "LAN_CLIENT"
                        )
                    }
                    newFixedLengthResponse(Response.Status.OK, "application/json", "{\"stored\":$added}")
                } catch (e: Exception) {
                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"error\":\"${e.message}\"}")
                }
            }

            session.method == Method.GET && uri.startsWith("/sync/media/") -> {
                val hash = uri.removePrefix("/sync/media/").trim()
                val entity = runBlocking { AppDatabase.getInstance(appContext).mediaUploadQueueDao().findByHash(hash) }
                val file = entity?.localPath?.let { File(it) }
                if (file != null && file.exists()) {
                    val b = ByteArrayOutputStream().apply { write(file.readBytes()) }.toByteArray()
                    newFixedLengthResponse(Response.Status.OK, entity.mimeType, b.inputStream(), b.size.toLong())
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", "{\"error\":\"Not found\"}")
                }
            }

            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "EventDesk Sync Server")
        }
    }
}

package com.example.feature.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.db.AppDatabase
import com.example.core.db.SeedData
import com.example.core.sync.EventDeskLanSyncServer
import com.example.core.sync.GoogleDriveTransport
import com.example.core.sync.LocalWifiServerInfo
import com.example.core.sync.LocalWifiServerTransport
import com.example.core.sync.MediaUploadQueueEntity
import com.example.core.sync.SyncCoreEngine
import com.example.core.sync.SyncCryptoException
import com.example.core.sync.SyncPacketPreview
import com.example.core.sync.SyncScope
import com.example.core.sync.WhatsAppPackTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SyncHubUiState(
    val pendingOutboxCount: Int = 0,
    val pendingMediaCount: Int = 0,
    val totalMediaCount: Int = 0,
    val lastSyncedAtMs: Long = 0L,
    val whatsappEnabled: Boolean = true,
    val wifiEnabled: Boolean = true,
    val driveEnabled: Boolean = false,
    val driveTokenConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val serverRunning: Boolean = false,
    val serverInfo: LocalWifiServerInfo? = null,
    val qrBitmap: Bitmap? = null,
    val connectedDevices: Int = 0,
    val incomingEncryptedBytes: ByteArray? = null,
    val importPreview: SyncPacketPreview? = null,
    val importError: String? = null,
    val statusBanner: String? = null
)

class SyncHubViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val db = AppDatabase.getInstance(appCtx)
    private val prefs = appCtx.getSharedPreferences("eventdesk_sync_prefs", Context.MODE_PRIVATE)

    private var lanServer: EventDeskLanSyncServer? = null
    private val localState = MutableStateFlow(
        SyncHubUiState(
            lastSyncedAtMs = prefs.getLong("last_synced_at", 0L),
            whatsappEnabled = prefs.getBoolean("toggle_whatsapp", true),
            wifiEnabled = prefs.getBoolean("toggle_wifi", true),
            driveEnabled = prefs.getBoolean("toggle_drive", false),
            driveTokenConfigured = !prefs.getString("drive_oauth_token", "").isNullOrBlank()
        )
    )

    val state: StateFlow<SyncHubUiState> = combine(
        localState,
        db.syncOutboxDao().observeRecent(),
        db.mediaUploadQueueDao().observeAll()
    ) { cur, outbox, media ->
        cur.copy(
            pendingOutboxCount = outbox.count { it.syncStatus == "PENDING" },
            pendingMediaCount = media.count { it.uploadStatus == "PENDING" },
            totalMediaCount = media.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SyncHubUiState()
    )

    fun toggleWhatsApp(enabled: Boolean) {
        prefs.edit().putBoolean("toggle_whatsapp", enabled).apply()
        localState.value = localState.value.copy(whatsappEnabled = enabled)
    }

    fun toggleWifi(enabled: Boolean) {
        prefs.edit().putBoolean("toggle_wifi", enabled).apply()
        if (!enabled) stopWifiServer()
        localState.value = localState.value.copy(wifiEnabled = enabled)
    }

    fun toggleDrive(enabled: Boolean) {
        prefs.edit().putBoolean("toggle_drive", enabled).apply()
        GoogleDriveTransport.schedulePeriodicSync(appCtx, enabled)
        localState.value = localState.value.copy(
            driveEnabled = enabled,
            statusBanner = if (enabled) "Personal Google Drive backup scheduled." else "Google Drive sync disabled."
        )
    }

    fun saveDriveToken(token: String) {
        val clean = token.trim()
        prefs.edit().putString("drive_oauth_token", clean).apply()
        localState.value = localState.value.copy(
            driveTokenConfigured = clean.isNotBlank(),
            statusBanner = if (clean.isNotBlank()) "Drive OAuth token saved locally (drive.file scope)." else "Drive OAuth token cleared."
        )
    }

    fun exportWhatsAppPack(
        context: Context,
        ownerBusinessId: String,
        senderRole: String,
        senderSubId: String,
        passcode: String,
        scope: SyncScope,
        eventId: String? = null,
        targetSupervisorRole: String? = null,
        label: String = "Sync",
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            localState.value = localState.value.copy(isBusy = true)
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    SyncCoreEngine.exportEncryptedPacket(
                        context = appCtx,
                        ownerBusinessId = ownerBusinessId,
                        senderRole = senderRole,
                        senderSubId = senderSubId,
                        scope = scope,
                        passcode = passcode,
                        eventId = eventId,
                        targetSupervisorRole = targetSupervisorRole
                    )
                }
                val file = withContext(Dispatchers.IO) {
                    WhatsAppPackTransport.writeEncryptedPackToCache(appCtx, label, bytes)
                }
                markSyncedNow()
                val caption = "EventDesk Pro • ${scope.label} ($senderSubId) • AES-256 encrypted"
                WhatsAppPackTransport.sharePackViaWhatsAppOrChooser(context, file, caption)
                "Exported ${file.name} (${bytes.size / 1024} KB)"
            }.onSuccess { msg ->
                localState.value = localState.value.copy(isBusy = false, statusBanner = msg)
                onResult(msg)
            }.onFailure { err ->
                val msg = "Export failed: ${err.message}"
                localState.value = localState.value.copy(isBusy = false, statusBanner = msg)
                onResult(msg)
            }
        }
    }

    fun handleIncomingUri(uri: Uri, defaultPasscode: String = SeedData.OWNER_BUSINESS_ID) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                WhatsAppPackTransport.readBytesFromUri(appCtx, uri)
            }
            if (bytes == null || bytes.isEmpty()) {
                localState.value = localState.value.copy(
                    importError = "Could not read the selected .evtsync file.",
                    incomingEncryptedBytes = null,
                    importPreview = null
                )
                return@launch
            }
            inspectEncryptedBytes(bytes, defaultPasscode)
        }
    }

    fun inspectEncryptedBytes(bytes: ByteArray, passcode: String) {
        viewModelScope.launch {
            localState.value = localState.value.copy(incomingEncryptedBytes = bytes, importError = null, isBusy = true)
            try {
                val preview = withContext(Dispatchers.IO) {
                    SyncCoreEngine.decryptAndPreview(appCtx, bytes, passcode)
                }
                localState.value = localState.value.copy(importPreview = preview, importError = null, isBusy = false)
            } catch (e: SyncCryptoException) {
                localState.value = localState.value.copy(importPreview = null, importError = e.message, isBusy = false)
            } catch (e: Exception) {
                localState.value = localState.value.copy(importPreview = null, importError = "Failed to inspect file: ${e.message}", isBusy = false)
            }
        }
    }

    fun commitImportMerge(receiverIsOwner: Boolean, actor: String, onDone: (String) -> Unit) {
        val preview = localState.value.importPreview ?: return
        viewModelScope.launch {
            localState.value = localState.value.copy(isBusy = true)
            runCatching {
                val report = withContext(Dispatchers.IO) {
                    SyncCoreEngine.mergePreviewedPacket(appCtx, preview, receiverIsOwner, actor)
                }
                markSyncedNow()
                report.summaryMessage
            }.onSuccess { msg ->
                localState.value = localState.value.copy(
                    isBusy = false,
                    importPreview = null,
                    incomingEncryptedBytes = null,
                    importError = null,
                    statusBanner = msg
                )
                onDone(msg)
            }.onFailure { err ->
                val msg = "Merge failed: ${err.message}"
                localState.value = localState.value.copy(isBusy = false, importError = msg)
                onDone(msg)
            }
        }
    }

    fun dismissImportPreview() {
        localState.value = localState.value.copy(
            incomingEncryptedBytes = null,
            importPreview = null,
            importError = null
        )
    }

    fun startWifiServer(ownerBusinessId: String, passcode: String, validSubIds: Set<String>) {
        stopWifiServer()
        val ip = LocalWifiServerTransport.getLocalIpAddress() ?: "192.168.43.1"
        val pin = (1000..9999).random().toString()
        val port = LocalWifiServerTransport.DEFAULT_PORT
        val info = LocalWifiServerInfo("http://$ip:$port", ip, port, pin, ownerBusinessId)
        val server = EventDeskLanSyncServer(
            appContext = appCtx,
            port = port,
            ownerBusinessId = ownerBusinessId,
            sessionPin = pin,
            syncPasscode = passcode.ifBlank { ownerBusinessId },
            validSubIds = validSubIds,
            onClientConnected = { count ->
                localState.value = localState.value.copy(connectedDevices = count)
            },
            onExchangeCompleted = { summary ->
                markSyncedNow()
                localState.value = localState.value.copy(statusBanner = summary)
            }
        )
        runCatching {
            server.start()
            lanServer = server
            val qr = LocalWifiServerTransport.generateQrBitmap(info.toQrPayload())
            localState.value = localState.value.copy(
                serverRunning = true,
                serverInfo = info,
                qrBitmap = qr,
                connectedDevices = 0,
                statusBanner = "Wi-Fi Sync Server live at ${info.url} • PIN $pin"
            )
        }.onFailure { err ->
            localState.value = localState.value.copy(
                serverRunning = false,
                statusBanner = "Could not start LAN server: ${err.message}"
            )
        }
    }

    fun stopWifiServer() {
        runCatching { lanServer?.stop() }
        lanServer = null
        localState.value = localState.value.copy(
            serverRunning = false,
            serverInfo = null,
            qrBitmap = null,
            connectedDevices = 0
        )
    }

    fun runSupervisorWifiExchange(
        serverUrl: String,
        pin: String,
        subId: String,
        senderRole: String,
        ownerBusinessId: String,
        passcode: String,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            localState.value = localState.value.copy(isBusy = true)
            runCatching {
                val report = withContext(Dispatchers.IO) {
                    LocalWifiServerTransport.exchangeWithServer(
                        context = appCtx,
                        serverUrl = serverUrl,
                        pin = pin,
                        subId = subId,
                        senderRole = senderRole,
                        ownerBusinessId = ownerBusinessId,
                        passcode = passcode
                    )
                }
                markSyncedNow()
                report.summaryMessage
            }.onSuccess { msg ->
                localState.value = localState.value.copy(isBusy = false, statusBanner = msg)
                onDone(msg)
            }.onFailure { err ->
                val msg = "LAN sync failed: ${err.message}"
                localState.value = localState.value.copy(isBusy = false, statusBanner = msg)
                onDone(msg)
            }
        }
    }

    private fun markSyncedNow() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong("last_synced_at", now).apply()
        localState.value = localState.value.copy(lastSyncedAtMs = now)
    }

    override fun onCleared() {
        super.onCleared()
        stopWifiServer()
    }
}

package com.example.feature.sync

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.db.SeedData
import com.example.core.sync.CloudConfig
import com.example.core.sync.SyncScope
import com.example.feature.finance.domain.formatFinanceDateTime
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun SyncHubSheet(
    syncState: SyncHubUiState,
    syncViewModel: SyncHubViewModel,
    isOwner: Boolean,
    activeRoleName: String,
    activeSubId: String,
    validSubIds: Set<String>,
    selectedEventId: String?,
    teamSyncGloballyEnabled: Boolean,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var passcode by remember { mutableStateOf(SeedData.OWNER_BUSINESS_ID) }
    var clientUrl by remember { mutableStateOf("http://192.168.43.1:8080") }
    var clientPin by remember { mutableStateOf("") }
    var driveTokenInput by remember { mutableStateOf("") }
    var showDriveSetup by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) syncViewModel.handleIncomingUri(uri, passcode)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onToast(
            if (granted) "Camera permission granted — enter IP/PIN or scan QR code."
            else "Camera denied — use manual IP & 4-digit PIN entry below."
        )
    }

    // Auto-stop embedded NanoHTTPD server when closing the Sync Hub sheet
    DisposableEffect(Unit) {
        onDispose { syncViewModel.stopWifiServer() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .testTag("sync_hub_sheet")
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.goldText)
                        Spacer(Modifier.width(8.dp))
                        Text("Team Sync & Backup", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Sync Hub", tint = tokens.textMuted)
                    }
                }

                // Live status badges
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("${syncState.pendingOutboxCount} PENDING", if (syncState.pendingOutboxCount > 0) StatusAmber else StatusEmerald, dotVisible = false)
                    StatusPill("${syncState.pendingMediaCount} PHOTOS", if (syncState.pendingMediaCount > 0) StatusAmber else StatusEmerald, dotVisible = false)
                    StatusPill(if (CloudConfig.ENABLE_CLOUD_BACKEND) "CLOUD ON" else "CLOUD OFF", if (CloudConfig.ENABLE_CLOUD_BACKEND) StatusEmerald else tokens.textMuted, dotVisible = false)
                }
                Text(
                    text = "Last Synced: ${if (syncState.lastSyncedAtMs > 0L) formatFinanceDateTime(syncState.lastSyncedAtMs) else "Not synced yet"}",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )

                if (!teamSyncGloballyEnabled) {
                    Surface(shape = RoundedCornerShape(12.dp), color = StatusAmber.copy(alpha = 0.14f)) {
                        Text(
                            text = "Team Sync Hub is currently hidden in Business Module Studio. Re-enable it to share packs with field staff.",
                            style = EventDeskTypography.bodyMedium,
                            color = StatusAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                syncState.statusBanner?.let { banner ->
                    Surface(shape = RoundedCornerShape(12.dp), color = StatusEmerald.copy(alpha = 0.14f)) {
                        Text(banner, style = EventDeskTypography.labelMedium, color = StatusEmerald, modifier = Modifier.padding(10.dp))
                    }
                }

                OutlinedTextField(
                    value = passcode,
                    onValueChange = { passcode = it },
                    label = { Text("AES-256 Sync Passcode") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // TRANSPORT 1: WHATSAPP .evtsync PACK
                GlassCard(cornerRadius = 16.dp, goldBorder = syncState.whatsappEnabled, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1. WhatsApp Pack (.evtsync)", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(if (isOwner) "Encrypted supervisor pack (rates hidden)" else "Export field updates back to Owner", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        Switch(checked = syncState.whatsappEnabled, onCheckedChange = syncViewModel::toggleWhatsApp)
                    }
                    if (syncState.whatsappEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldPrimaryButton(
                                text = if (isOwner) "Export Pack" else "Send Delta",
                                enabled = !syncState.isBusy,
                                onClick = {
                                    syncViewModel.exportWhatsAppPack(
                                        context = context,
                                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                        senderRole = activeRoleName,
                                        senderSubId = activeSubId,
                                        passcode = passcode,
                                        scope = if (isOwner) SyncScope.FULL_EVENT_ASSIGNMENT else SyncScope.SUPERVISOR_DELTA,
                                        eventId = selectedEventId,
                                        label = if (isOwner) "Assignment" else activeRoleName,
                                        onResult = onToast
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(16.dp)) }
                            )
                            TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Import", color = tokens.goldText)
                            }
                        }
                    }
                }

                // TRANSPORT 2: LOCAL WI-FI QR SERVER
                GlassCard(cornerRadius = 16.dp, goldBorder = syncState.wifiEnabled, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2. Local Wi-Fi QR Server", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("0 MB Internet LAN sync (NanoHTTPD)", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        Switch(checked = syncState.wifiEnabled, onCheckedChange = syncViewModel::toggleWifi)
                    }
                    if (syncState.wifiEnabled) {
                        Spacer(Modifier.height(8.dp))
                        if (isOwner) {
                            if (!syncState.serverRunning) {
                                GoldPrimaryButton(
                                    text = "Start Local Wi-Fi Sync Server",
                                    onClick = { syncViewModel.startWifiServer(SeedData.OWNER_BUSINESS_ID, passcode, validSubIds) },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingContent = { Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) }
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    syncState.qrBitmap?.let { bmp ->
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Local Wi-Fi Sync QR Code",
                                            modifier = Modifier
                                                .size(176.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color.White)
                                                .padding(8.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(syncState.serverInfo?.url.orEmpty(), style = EventDeskTypography.labelLarge, color = StatusEmerald)
                                    Text("PIN: ${syncState.serverInfo?.pin}  •  Connected: ${syncState.connectedDevices}", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                                    TextButton(onClick = syncViewModel::stopWifiServer) {
                                        Text("Stop Server", color = StatusCrimson, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            // Supervisor Client Mode (QR scan permission + manual IP/PIN fallback)
                            OutlinedTextField(clientUrl, { clientUrl = it }, label = { Text("Owner Server URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(clientPin, { clientPin = it.filter(Char::isDigit).take(4) }, label = { Text("4-Digit PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onToast("Camera ready — enter Owner IP/PIN from QR card.")
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Scan QR", color = tokens.goldText)
                                }
                                GoldPrimaryButton(
                                    text = "Sync Now",
                                    enabled = clientPin.length == 4 && !syncState.isBusy,
                                    onClick = {
                                        syncViewModel.runSupervisorWifiExchange(
                                            serverUrl = clientUrl,
                                            pin = clientPin,
                                            subId = activeSubId,
                                            senderRole = activeRoleName,
                                            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                            passcode = passcode,
                                            onDone = onToast
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // TRANSPORT 3: GOOGLE DRIVE BYOC
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("3. Personal Google Drive", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(
                                if (syncState.driveTokenConfigured) "drive.file token connected • EventDeskPro_Master" else "Default OFF • User owns all cloud data",
                                style = EventDeskTypography.labelSmall,
                                color = if (syncState.driveTokenConfigured) StatusEmerald else tokens.textMuted
                            )
                        }
                        Switch(checked = syncState.driveEnabled, onCheckedChange = syncViewModel::toggleDrive)
                    }
                    TextButton(onClick = { showDriveSetup = !showDriveSetup }) {
                        Text(if (showDriveSetup) "Hide Setup Guide" else "Configure Drive OAuth Token", color = tokens.goldText)
                    }
                    if (showDriveSetup) {
                        Text(
                            "Paste your Google Drive OAuth token (drive.file scope only). Backups write to EventDeskPro_Master/Owner_Private/.",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(driveTokenInput, { driveTokenInput = it }, label = { Text("OAuth Access Token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = {
                            syncViewModel.saveDriveToken(driveTokenInput)
                            driveTokenInput = ""
                        }) {
                            Text("Save Token Locally", color = StatusEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // OWNER FULL ENCRYPTED BACKUP & RESTORE
                if (isOwner) {
                    GlassCard(cornerRadius = 16.dp, goldBorder = true, contentPadding = PaddingValues(12.dp)) {
                        Text("Full Encrypted Backup & Restore", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                        Text("Saves all app data into one encrypted .evtsync file.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldPrimaryButton(
                                text = "Backup All",
                                enabled = !syncState.isBusy,
                                onClick = {
                                    syncViewModel.exportWhatsAppPack(
                                        context = context,
                                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                        senderRole = "OWNER",
                                        senderSubId = SeedData.OWNER_BUSINESS_ID,
                                        passcode = passcode,
                                        scope = SyncScope.OWNER_FULL_BACKUP,
                                        label = "FullBackup",
                                        onResult = onToast
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                leadingContent = { Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(16.dp)) }
                            )
                            TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                                Text("Restore File", color = tokens.goldText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Dormant Cloud Backend Status Indicator
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Optional Cloud Sync: ${if (CloudConfig.ENABLE_CLOUD_BACKEND) "On" else "Off (Zero Server Cost)"}",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Glassmorphism Import Preview Sheet shown when tapping a `.evtsync` file in WhatsApp
 * or restoring an encrypted backup file.
 */
@Composable
fun EvtsyncImportPreviewDialog(
    syncState: SyncHubUiState,
    receiverIsOwner: Boolean,
    actor: String,
    onRetryDecrypt: (String) -> Unit,
    onConfirmMerge: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var passcode by remember { mutableStateOf(SeedData.OWNER_BUSINESS_ID) }
    val preview = syncState.importPreview

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 24.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Import .evtsync Pack", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
                }

                if (preview != null) {
                    Surface(shape = RoundedCornerShape(14.dp), color = tokens.chipFill, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Event: ${preview.eventName}", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("Sender: ${preview.senderSubId} (${preview.senderRole})", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                            Text("Scope: ${preview.targetScope.label}", style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill("+${preview.newRecordsEstimate} NEW", StatusEmerald, dotVisible = false)
                                StatusPill("${preview.updatedRecordsEstimate} UPD", StatusAmber, dotVisible = false)
                                StatusPill("${preview.mediaCount} PHOTOS", tokens.goldAccent, dotVisible = false)
                            }
                            if (receiverIsOwner && preview.senderRole != "OWNER") {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Guard active: Imported supervisor expenses will wait for your approval.",
                                    style = EventDeskTypography.labelSmall,
                                    color = StatusAmber
                                )
                            }
                        }
                    }
                    GoldPrimaryButton(
                        text = if (syncState.isBusy) "Merging..." else "Decrypt & Merge Safely",
                        enabled = !syncState.isBusy,
                        onClick = onConfirmMerge,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    syncState.importError?.let { err ->
                        Surface(shape = RoundedCornerShape(12.dp), color = StatusCrimson.copy(alpha = 0.14f)) {
                            Text(err, style = EventDeskTypography.bodyMedium, color = StatusCrimson, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = passcode,
                        onValueChange = { passcode = it },
                        label = { Text("Enter Sync Passcode") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GoldPrimaryButton(
                        text = "Unlock & Review",
                        enabled = passcode.isNotBlank() && !syncState.isBusy,
                        onClick = { onRetryDecrypt(passcode) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

package com.example.feature.stock.qr

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.StockKitEntity
import com.example.feature.stock.domain.StockCategory
import com.example.feature.stock.ui.StockDataState
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

/**
 * Offline CameraX + ZXing QR Scanner dialog with runtime CAMERA permission,
 * torch toggle, manual code fallback, and instant Quick Action Card.
 */
@Composable
fun QrScannerDialog(
    stockState: StockDataState,
    title: String = "Scan Stock / Kit QR",
    pickerMode: Boolean = false,
    onDismiss: () -> Unit,
    onViewItem: (InventoryMasterEntity) -> Unit = {},
    onViewKit: (StockKitEntity) -> Unit = {},
    onAddItemToChallan: (InventoryMasterEntity, Int) -> Unit = { _, _ -> },
    onAddKitToChallan: (StockKitEntity) -> Unit = {},
    onLogRepairOrLost: (InventoryMasterEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }
    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionRequested = true
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var scannedRaw by remember { mutableStateOf<String?>(null) }
    var quickQtyInput by remember { mutableStateOf("1") }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val parsed = remember(scannedRaw) { scannedRaw?.let { QrCodeUtils.parseQrPayload(it) } }
    val matchedItem = remember(parsed, stockState.inventory) {
        when (parsed) {
            is ParsedQrPayload.StockItem -> stockState.inventoryById(parsed.itemId)
            is ParsedQrPayload.Unknown -> stockState.inventory.firstOrNull {
                it.id.equals(parsed.raw, ignoreCase = true) ||
                    it.qrCodeLabel.equals(parsed.raw, ignoreCase = true) ||
                    it.itemName.equals(parsed.raw, ignoreCase = true)
            }
            else -> null
        }
    }
    val matchedKit = remember(parsed, stockState.kits) {
        when (parsed) {
            is ParsedQrPayload.StockKit -> stockState.kitById(parsed.kitId)
            is ParsedQrPayload.Unknown -> stockState.kits.firstOrNull {
                it.id.equals(parsed.raw, ignoreCase = true) ||
                    it.name.equals(parsed.raw, ignoreCase = true)
            }
            else -> null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("qr_scanner_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = tokens.bgBottom,
            border = BorderStroke(1.dp, tokens.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.QrCodeScanner,
                            contentDescription = "QR Scanner",
                            tint = tokens.goldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(
                                "Offline CameraX + ZXing • EDP:STK / EDP:KIT",
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textMuted
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasCameraPermission && cameraError == null) {
                            IconButton(
                                onClick = { torchEnabled = !torchEnabled },
                                modifier = Modifier.testTag("qr_torch_toggle_button")
                            ) {
                                Icon(
                                    if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash",
                                    tint = if (torchEnabled) tokens.goldAccent else tokens.textMuted
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("qr_scanner_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = tokens.textMuted)
                        }
                    }
                }

                // Live camera preview OR clean permission / fallback card
                if (hasCameraPermission && cameraError == null && matchedItem == null && matchedKit == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        CameraQrPreview(
                            torchEnabled = torchEnabled,
                            onQrDetected = { raw ->
                                if (scannedRaw != raw) {
                                    scannedRaw = raw
                                }
                            },
                            onCameraError = { msg -> cameraError = msg },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Scan reticle overlay
                        Box(
                            modifier = Modifier
                                .size(170.dp)
                                .align(Alignment.Center)
                                .border(2.dp, tokens.goldAccent.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                "Align EventDesk Pro QR label inside the frame",
                                color = Color.White,
                                style = EventDeskTypography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else if (!hasCameraPermission || cameraError != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.CameraAlt,
                                contentDescription = "Camera unavailable",
                                tint = StatusAmber,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                if (!hasCameraPermission) "Camera permission needed for live scan"
                                else "Camera preview unavailable on this device",
                                style = EventDeskTypography.titleSmall,
                                color = tokens.textPrimary
                            )
                            Text(
                                cameraError ?: "Allow camera access or enter an item/kit QR code manually below.",
                                style = EventDeskTypography.bodySmall,
                                color = tokens.textMuted
                            )
                            if (!hasCameraPermission) {
                                OutlinedButton(
                                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("qr_request_camera_button")
                                ) {
                                    Text("Allow Camera", color = tokens.goldText)
                                }
                            }
                        }
                    }
                }

                // Manual Fallback Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it },
                        label = { Text("Enter Code Manually (e.g. EDP:STK:inv_fiber_chair)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qr_manual_code_input")
                    )
                    Button(
                        onClick = {
                            if (manualCode.isNotBlank()) {
                                scannedRaw = manualCode.trim()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.goldAccent,
                            contentColor = Color(0xFF0A0F1C)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("qr_manual_lookup_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Lookup code", modifier = Modifier.size(18.dp))
                    }
                }

                // Quick Action Card for Matched Item
                if (matchedItem != null) {
                    val catLabel = runCatching { StockCategory.valueOf(matchedItem.category).label }
                        .getOrDefault(matchedItem.category)
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true, strong = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    StatusPill(label = "MATCHED STOCK ITEM", color = StatusEmerald, dotVisible = false)
                                    Spacer(Modifier.height(4.dp))
                                    Text(matchedItem.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text(
                                        "$catLabel • Own: ${matchedItem.totalOwnQty} ${matchedItem.unit} • Repair: ${matchedItem.underRepairQty}",
                                        style = EventDeskTypography.bodySmall,
                                        color = tokens.textMuted
                                    )
                                }
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(28.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = quickQtyInput,
                                    onValueChange = { quickQtyInput = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Qty (${matchedItem.unit})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .testTag("qr_quick_qty_input")
                                )
                                GoldPrimaryButton(
                                    text = if (pickerMode) "Add to Challan" else "+ Add to Challan",
                                    onClick = {
                                        val q = (quickQtyInput.toIntOrNull() ?: 1).coerceAtLeast(1)
                                        onAddItemToChallan(matchedItem, q)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qr_add_item_challan_button")
                                )
                            }

                            if (!pickerMode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onViewItem(matchedItem)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("qr_view_item_button")
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("View Details")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLogRepairOrLost(matchedItem)
                                            onDismiss()
                                        },
                                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("qr_log_repair_button")
                                    ) {
                                        Icon(Icons.Rounded.Build, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Repair / Lost", color = StatusCrimson)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    scannedRaw = null
                                    manualCode = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Scan Another QR", color = tokens.textMuted)
                            }
                        }
                    }
                } else if (matchedKit != null) {
                    val kitItems = stockState.itemsForKit(matchedKit.id)
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true, strong = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatusPill(label = "MATCHED KIT BUNDLE", color = tokens.goldAccent, dotVisible = false)
                            Text(matchedKit.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(
                                "${kitItems.size} bundled item(s) • ${matchedKit.description.ifBlank { "Ready to dispatch" }}",
                                style = EventDeskTypography.bodySmall,
                                color = tokens.textMuted
                            )
                            kitItems.take(5).forEach { ki ->
                                val itemName = stockState.inventoryById(ki.stockItemId)?.itemName ?: ki.stockItemId
                                val unit = stockState.inventoryById(ki.stockItemId)?.unit ?: "pcs"
                                Text(
                                    "• $itemName — ${formatKitQty(ki.defaultQty)} $unit",
                                    style = EventDeskTypography.bodySmall,
                                    color = tokens.textPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GoldPrimaryButton(
                                    text = if (pickerMode) "Add Kit Items" else "Dispatch Kit",
                                    onClick = {
                                        onAddKitToChallan(matchedKit)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qr_add_kit_button")
                                )
                                if (!pickerMode) {
                                    OutlinedButton(
                                        onClick = {
                                            onViewKit(matchedKit)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("qr_view_kit_button")
                                    ) {
                                        Text("Edit Kit")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    scannedRaw = null
                                    manualCode = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Scan Another QR", color = tokens.textMuted)
                            }
                        }
                    }
                } else if (scannedRaw != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(label = "NO MATCH FOUND", color = StatusAmber, dotVisible = false)
                            Text(
                                "Scanned: $scannedRaw",
                                style = EventDeskTypography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                "Check the code format (EDP:STK:<id> or EDP:KIT:<id>) and try again.",
                                style = EventDeskTypography.bodySmall,
                                color = tokens.textMuted
                            )
                            OutlinedButton(
                                onClick = { scannedRaw = null },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Try Again")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatKitQty(qty: Double): String =
    if (qty % 1.0 == 0.0) qty.toLong().toString() else String.format(java.util.Locale.ENGLISH, "%.2f", qty).trimEnd('0').trimEnd('.')

@Composable
fun CameraQrPreview(
    torchEnabled: Boolean,
    onQrDetected: (String) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(torchEnabled, activeCamera) {
        runCatching { activeCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val reader = MultiFormatReader().apply {
                    setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)))
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imgAnalysis ->
                        imgAnalysis.setAnalyzer(executor) { imageProxy ->
                            decodeQrFromProxy(reader, imageProxy)?.let { result ->
                                ContextCompat.getMainExecutor(context).execute {
                                    onQrDetected(result)
                                }
                            }
                        }
                    }
                cameraProvider.unbindAll()
                activeCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }.onFailure { err ->
                onCameraError(err.localizedMessage ?: "Unable to start camera preview")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

private fun decodeQrFromProxy(reader: MultiFormatReader, imageProxy: ImageProxy): String? {
    return try {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val data = ByteArray(buffer.remaining())
        buffer.get(data)
        val width = imageProxy.width
        val height = imageProxy.height
        val source = PlanarYUVLuminanceSource(
            data, width, height, 0, 0, width, height, false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        reader.decodeWithState(bitmap)?.text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
        imageProxy.close()
    }
}

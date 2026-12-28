package com.example.feature.passes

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.database.ops.GuestPassEntity
import com.example.core.database.ops.PassTier
import com.example.core.pdf.EPassPdfGenerator
import com.example.core.types.EventRecord
import com.example.feature.stock.qr.CameraQrPreview
import com.example.feature.stock.qr.QrCodeUtils
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventPassesTab(
    event: EventRecord,
    passes: List<GuestPassEntity>,
    businessName: String,
    activeActorCode: String,
    batch5ViewModel: Batch5ViewModel,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var selectedTierFilter by remember(event.id) { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var qrPreviewPass by remember { mutableStateOf<GuestPassEntity?>(null) }

    val checkedInCount = remember(passes) { passes.count { it.isCheckedIn } }
    val filtered = remember(passes, selectedTierFilter) {
        if (selectedTierFilter == "All") passes else passes.filter { it.passTier.equals(selectedTierFilter, true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("event_passes_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(cornerRadius = 20.dp, strong = true, goldBorder = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("GUEST E-PASSES & GATE CHECK-IN", style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                        Text(
                            text = "Checked In: $checkedInCount / ${passes.size}",
                            style = EventDeskTypography.headlineLarge,
                            color = if (passes.isNotEmpty() && checkedInCount == passes.size) StatusEmerald else tokens.goldText
                        )
                    }
                    Surface(
                        onClick = { showScannerDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.goldAccent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("scan_guest_pass_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Scan", style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0B0F1A))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Guest", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                    Surface(
                        onClick = { showBatchDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batch Add", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                    Surface(
                        onClick = {
                            if (passes.isEmpty()) {
                                onToast("Add at least one guest pass first")
                            } else {
                                val file = EPassPdfGenerator.generatePassesPdf(context, businessName, event, filtered)
                                EPassPdfGenerator.sharePdf(context, file, "E-Passes (${event.title})")
                                onToast("Exported ${filtered.size} printable E-Passes")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_epass_pdf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                }
            }
        }

        // Tier Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All") + PassTier.ALL) { tier ->
                    val selected = selectedTierFilter == tier
                    Surface(
                        onClick = { selectedTierFilter = tier },
                        shape = RoundedCornerShape(50),
                        color = if (selected) tokens.goldAccent else tokens.chipFill,
                        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            tier,
                            style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                    Text("No guest passes yet", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add guests individually or paste a list with Batch Add to generate offline QR badges.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { pass ->
                val tierColor = when (pass.passTier) {
                    PassTier.VIP -> tokens.goldAccent
                    PassTier.STAFF -> StatusEmerald
                    PassTier.VENDOR -> Color(0xFF60A5FA)
                    else -> tokens.textMuted
                }
                GlassCard(cornerRadius = 16.dp, goldBorder = pass.isCheckedIn, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            batch5ViewModel.toggleCheckIn(pass.id, !pass.isCheckedIn, activeActorCode)
                        }) {
                            Icon(
                                if (pass.isCheckedIn) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle check-in",
                                tint = if (pass.isCheckedIn) StatusEmerald else StatusAmber
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pass.guestName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(label = pass.passTier, color = tierColor, dotVisible = false)
                                pass.tableOrZone?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                        }
                        IconButton(onClick = { qrPreviewPass = pass }) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "View QR pass", tint = tokens.goldAccent)
                        }
                        IconButton(onClick = {
                            batch5ViewModel.deleteGuestPass(pass.id, activeActorCode) {
                                onToast("Removed pass for ${pass.guestName}")
                            }
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete pass", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddGuestPassDialog(
            eventId = event.id,
            onDismiss = { showAddDialog = false },
            onSave = { pass ->
                batch5ViewModel.saveGuestPass(pass, activeActorCode) {
                    showAddDialog = false
                    onToast("Created pass for ${pass.guestName}")
                }
            }
        )
    }

    if (showBatchDialog) {
        BatchAddPassesDialog(
            onDismiss = { showBatchDialog = false },
            onSave = { rawNames, tier, zone ->
                batch5ViewModel.batchAddPasses(event.id, rawNames, tier, zone, activeActorCode) { count ->
                    showBatchDialog = false
                    onToast("Added $count guest passes")
                }
            }
        )
    }

    if (showScannerDialog) {
        GuestPassScannerDialog(
            onDismiss = { showScannerDialog = false },
            onTokenScanned = { rawToken ->
                batch5ViewModel.checkInByToken(rawToken, activeActorCode) { matched ->
                    if (matched != null) {
                        onToast("Checked In: ${matched.guestName} (${matched.passTier})")
                        showScannerDialog = false
                    } else {
                        onToast("Pass token not found for this event")
                    }
                }
            }
        )
    }

    qrPreviewPass?.let { pass ->
        QrPassPreviewDialog(pass = pass, eventTitle = event.title, onDismiss = { qrPreviewPass = null })
    }
}

@Composable
private fun AddGuestPassDialog(
    eventId: String,
    onDismiss: () -> Unit,
    onSave: (GuestPassEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf(PassTier.GUEST) }
    var zone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Add Guest Pass", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Guest Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                EventDeskDropdownField(label = "Pass Tier", selectedText = tier, options = PassTier.ALL, optionLabel = { it }, onSelect = { tier = it })
                OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Table / Zone (Optional)") }, placeholder = { Text("e.g. VIP Table 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                EventDeskSheetActions(
                    primaryLabel = "Create Pass",
                    primaryEnabled = name.isNotBlank(),
                    onCancel = onDismiss,
                    onPrimary = {
                        onSave(
                            GuestPassEntity(
                                id = "",
                                eventId = eventId,
                                guestName = name.trim(),
                                phone = phone.trim().ifBlank { null },
                                passTier = tier,
                                tableOrZone = zone.trim().ifBlank { null },
                                qrCodeToken = ""
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BatchAddPassesDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    val tokens = EventDeskTokens.current
    var rawNames by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf(PassTier.GUEST) }
    var zone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Batch Add Guests", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Paste comma or line-separated guest names", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                OutlinedTextField(
                    value = rawNames,
                    onValueChange = { rawNames = it },
                    label = { Text("Guest Names") },
                    placeholder = { Text("Rohit Sharma\nPriya Sen\nAnil Das") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                EventDeskDropdownField(label = "Pass Tier", selectedText = tier, options = PassTier.ALL, optionLabel = { it }, onSelect = { tier = it })
                OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Table / Zone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                EventDeskSheetActions(
                    primaryLabel = "Add All",
                    primaryEnabled = rawNames.isNotBlank(),
                    onCancel = onDismiss,
                    onPrimary = { onSave(rawNames, tier, zone.trim().ifBlank { null }) }
                )
            }
        }
    }
}

@Composable
private fun GuestPassScannerDialog(
    onDismiss: () -> Unit,
    onTokenScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    var manualToken by remember { mutableStateOf("") }
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamera = granted
    }
    LaunchedEffect(Unit) {
        if (!hasCamera) launcher.launch(Manifest.permission.CAMERA)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gate QR Check-In", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = tokens.textPrimary)
                    }
                }
                if (hasCamera && cameraError == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        CameraQrPreview(
                            torchEnabled = false,
                            onQrDetected = { code -> onTokenScanned(code) },
                            onCameraError = { err -> cameraError = err },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Surface(color = tokens.chipFill, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            cameraError ?: "Camera permission needed to scan QR badges. You can still enter the pass token below.",
                            style = EventDeskTypography.bodyMedium,
                            color = tokens.textMuted,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = manualToken,
                    onValueChange = { manualToken = it },
                    label = { Text("Manual Pass Token") },
                    placeholder = { Text("EDP:PASS:...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GoldPrimaryButton(
                    text = "Check In Guest",
                    onClick = { if (manualToken.isNotBlank()) onTokenScanned(manualToken.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QrPassPreviewDialog(
    pass: GuestPassEntity,
    eventTitle: String,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val bmp = remember(pass.qrCodeToken) { QrCodeUtils.generateQrBitmap(pass.qrCodeToken, 380) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, goldBorder = true, contentPadding = PaddingValues(18.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(eventTitle, style = EventDeskTypography.labelMedium, color = tokens.goldAccent)
                Text(pass.guestName, style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                StatusPill(label = pass.passTier, color = StatusEmerald, dotVisible = false)
                pass.tableOrZone?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                }
                if (bmp != null) {
                    Surface(color = Color.White, shape = RoundedCornerShape(14.dp), modifier = Modifier.padding(6.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Guest QR pass code",
                            modifier = Modifier.size(196.dp).padding(10.dp)
                        )
                    }
                }
                Text(pass.qrCodeToken, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                GoldPrimaryButton(text = "Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

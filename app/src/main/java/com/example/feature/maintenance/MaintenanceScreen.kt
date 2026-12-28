package com.example.feature.maintenance

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.ops.MaintenanceRecordEntity
import com.example.core.database.ops.VehicleComplianceEntity
import com.example.core.database.proof.ProofRefType
import com.example.core.database.stock.InventoryMasterEntity
import com.example.feature.proof.ProofDataState
import com.example.feature.proof.ProofViewModel
import com.example.ui.components.PhotoProofSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import kotlin.math.abs

private enum class MaintenanceTab(val label: String) {
    REPAIRS("Service & Repairs"),
    VEHICLE_EXPIRY("Vehicle Expiry"),
    FUEL_TRIPS("Fuel & Trips")
}

private val REPAIR_FILTER_CHIPS = listOf(
    null to "All",
    MaintenanceCategory.CATERING_EQUIPMENT to "Catering",
    MaintenanceCategory.TENT_PANDAL to "Tent",
    MaintenanceCategory.SOUND_LIGHT to "Sound & Light",
    MaintenanceCategory.TRAVELS_VEHICLE to "Vehicles",
    MaintenanceCategory.GENERATOR to "Generator"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaintenanceScreen(
    opsState: OpsDataState,
    opsViewModel: OpsViewModel,
    inventoryItems: List<InventoryMasterEntity>,
    isOwner: Boolean,
    privacyMasked: Boolean,
    activeActorCode: String,
    initialTabIsExpiry: Boolean = false,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    proofState: ProofDataState? = null,
    proofViewModel: ProofViewModel? = null,
    batch5State: com.example.feature.passes.Batch5DataState? = null,
    batch5ViewModel: com.example.feature.passes.Batch5ViewModel? = null,
    allEvents: List<com.example.core.types.EventRecord> = emptyList()
) {
    BackHandler { onBack() }
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var activeTab by remember(initialTabIsExpiry) {
        mutableStateOf(if (initialTabIsExpiry) MaintenanceTab.VEHICLE_EXPIRY else MaintenanceTab.REPAIRS)
    }
    var selectedCategory by remember { mutableStateOf<MaintenanceCategory?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<MaintenanceRecordEntity?>(null) }
    var completingRecord by remember { mutableStateOf<MaintenanceRecordEntity?>(null) }
    var showComplianceDialog by remember { mutableStateOf(false) }
    var editingCompliance by remember { mutableStateOf<VehicleComplianceEntity?>(null) }
    var photoProofTarget by remember { mutableStateOf<MaintenanceRecordEntity?>(null) }

    val filteredRecords = remember(opsState.maintenanceRecords, selectedCategory) {
        if (selectedCategory == null) opsState.maintenanceRecords
        else opsState.maintenanceRecords.filter { it.category == selectedCategory!!.name }
    }
    val expiryAlertCount = opsState.complianceAlertCount()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("maintenance_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("maintenance_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Maintenance & Service", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Repairs, auto stock locks & vehicle expiry reminders", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
        }

        // Fixed Sub-tab switcher so Fuel & Trips owns its own LazyColumn (no nested scrolling)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MaintenanceTab.entries) { tab ->
                val selected = activeTab == tab
                val label = if (tab == MaintenanceTab.VEHICLE_EXPIRY && expiryAlertCount > 0) {
                    "${tab.label} ($expiryAlertCount)"
                } else tab.label
                Surface(
                    onClick = { activeTab = tab },
                    shape = RoundedCornerShape(50),
                    color = if (selected) tokens.goldAccent else tokens.chipFill,
                    border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = label,
                        style = EventDeskTypography.labelLarge,
                        color = if (selected) ObsidianBgTop else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (activeTab == MaintenanceTab.FUEL_TRIPS && batch5State != null && batch5ViewModel != null) {
            FuelAndTripsSection(
                logs = batch5State.fuelLogs,
                allEvents = allEvents,
                isOwner = isOwner,
                privacyMasked = privacyMasked,
                activeActorCode = activeActorCode,
                batch5ViewModel = batch5ViewModel,
                onToast = onToast
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary strip
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Text("In Service", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            Text("${opsState.inServiceCount}", style = EventDeskTypography.headlineLarge, color = StatusAmber)
                        }
                        GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Text("Due Soon", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            Text("${opsState.dueSoonMaintenanceCount() + expiryAlertCount}", style = EventDeskTypography.headlineLarge, color = if (expiryAlertCount > 0) StatusCrimson else tokens.textPrimary)
                        }
                        if (isOwner) {
                            GlassCard(modifier = Modifier.weight(1.25f), cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                                Text("This Month", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(opsState.totalSpentThisMonth.toLong(), privacyMasked, EventDeskTypography.titleLarge, tokens.goldText)
                            }
                        }
                    }
                }

                when (activeTab) {
                    MaintenanceTab.FUEL_TRIPS -> Unit
                    MaintenanceTab.REPAIRS -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(REPAIR_FILTER_CHIPS) { (cat, label) ->
                                val selected = selectedCategory == cat
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) tokens.goldAccent else tokens.chipFill,
                                    border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        label,
                                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ObsidianBgTop else tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        GoldPrimaryButton(
                            text = "+ Log Service / Repair",
                            onClick = {
                                editingRecord = null
                                showLogDialog = true
                            },
                            leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth().testTag("log_maintenance_button")
                        )
                    }

                    if (filteredRecords.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("No maintenance records in this category yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                    }

                    items(filteredRecords, key = { it.id }) { rec ->
                        val catLabel = runCatching { MaintenanceCategory.valueOf(rec.category).label }.getOrDefault(rec.category)
                        val svcLabel = runCatching { ServiceType.valueOf(rec.serviceType).label }.getOrDefault(rec.serviceType)
                        val isInService = rec.status == MaintenanceStatus.IN_SERVICE.name
                        val statusColor = when (rec.status) {
                            MaintenanceStatus.IN_SERVICE.name -> StatusAmber
                            MaintenanceStatus.COMPLETED.name -> StatusEmerald
                            else -> tokens.textMuted
                        }

                        GlassCard(cornerRadius = 18.dp, goldBorder = isInService, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Build, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.itemName} (×${rec.quantity})", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("$catLabel • $svcLabel", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                StatusPill(label = rec.status.replace('_', ' '), color = statusColor, dotVisible = isInService)
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(rec.issueDescription, style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)

                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (rec.workshopOrTechName.isNotBlank()) {
                                    Text("Workshop: ${rec.workshopOrTechName}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                Text("Sent: ${formatOpsDate(rec.sentDate)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                rec.expectedReturnDate?.let { ret ->
                                    Text("Expected: ${formatOpsDate(ret)}", style = EventDeskTypography.labelSmall, color = if (isInService) StatusAmber else tokens.textMuted)
                                }
                                if (rec.inventoryItemId != null && isInService) {
                                    StatusPill(label = "Stock Locked (${rec.quantity})", color = StatusCrimson, dotVisible = false)
                                }
                            }

                            if (isOwner) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    if (rec.estimatedCost > 0.0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Est: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(rec.estimatedCost.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary)
                                        }
                                    }
                                    if (rec.actualCost > 0.0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Actual: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(rec.actualCost.toLong(), privacyMasked, EventDeskTypography.labelLarge, StatusEmerald)
                                        }
                                    }
                                }
                            }

                            if (!rec.billPhotoUri.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                AsyncImage(
                                    model = rec.billPhotoUri,
                                    contentDescription = "Service bill photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }

                            if (proofViewModel != null) {
                                val maintPhotos = proofState?.photosFor(ProofRefType.MAINTENANCE, rec.id).orEmpty()
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { photoProofTarget = rec },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (maintPhotos.isNotEmpty()) StatusEmerald.copy(alpha = 0.55f) else tokens.glassBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("maintenance_proof_photos_${rec.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = if (maintPhotos.isNotEmpty()) StatusEmerald else tokens.goldText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (maintPhotos.isEmpty()) "Before / After Repair Photos"
                                        else "Repair Photos (${maintPhotos.size})",
                                        color = if (maintPhotos.isNotEmpty()) StatusEmerald else tokens.textPrimary
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isInService) {
                                    Button(
                                        onClick = { completingRecord = rec },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = Color(0xFF061B12)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mark Completed", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (rec.workshopPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${rec.workshopPhone.trim()}"))
                                            runCatching { context.startActivity(intent) }.onFailure { onToast("Unable to open dialer") }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, tokens.glassBorder),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Call Workshop", tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call", color = tokens.goldText)
                                    }
                                }
                                IconButton(onClick = { editingRecord = rec; showLogDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ticket", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                }
                                if (isOwner) {
                                    IconButton(
                                        onClick = {
                                            opsViewModel.deleteMaintenanceRecord(rec.id, activeActorCode) {
                                                onToast("Deleted ${rec.itemName}")
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ticket", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                MaintenanceTab.VEHICLE_EXPIRY -> {
                    item {
                        GoldPrimaryButton(
                            text = "+ Add Document",
                            onClick = {
                                editingCompliance = null
                                showComplianceDialog = true
                            },
                            leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth().testTag("add_vehicle_doc_button")
                        )
                    }

                    if (opsState.vehicleCompliance.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("No vehicle compliance documents tracked yet. Add Insurance, Fitness, PUC, or Permit expiry reminders.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                    }

                    items(opsState.vehicleCompliance, key = { it.id }) { doc ->
                        val urgency = expiryUrgency(doc.expiryDate, doc.reminderDaysBefore)
                        val daysLeft = daysUntilEpoch(doc.expiryDate)
                        val docLabel = runCatching { ComplianceDocType.valueOf(doc.documentType).label }.getOrDefault(doc.documentType)
                        val badgeColor = when (urgency) {
                            ExpiryUrgency.EXPIRED -> StatusCrimson
                            ExpiryUrgency.EXPIRING_SOON -> StatusAmber
                            ExpiryUrgency.VALID -> StatusEmerald
                        }
                        val badgeLabel = when {
                            daysLeft < 0 -> "Expired ${abs(daysLeft)}d ago"
                            daysLeft == 0 -> "Expires Today"
                            else -> "$daysLeft days left"
                        }

                        GlassCard(cornerRadius = 18.dp, goldBorder = urgency != ExpiryUrgency.EXPIRED, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${doc.vehicleNumber} • $docLabel", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text(doc.vehicleLabel, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                StatusPill(label = badgeLabel, color = badgeColor, dotVisible = urgency != ExpiryUrgency.VALID)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Expiry: ${formatOpsDate(doc.expiryDate)}", style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                                    if (doc.documentNumber.isNotBlank()) {
                                        Text("No.: ${doc.documentNumber}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    }
                                    if (isOwner && doc.renewalCost > 0.0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Renewal Est: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(doc.renewalCost.toLong(), privacyMasked, EventDeskTypography.labelMedium, tokens.goldText)
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingCompliance = doc; showComplianceDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit document", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                    }
                                    if (isOwner) {
                                        IconButton(
                                            onClick = {
                                                opsViewModel.deleteVehicleCompliance(doc.id, activeActorCode) {
                                                    onToast("Deleted ${doc.vehicleNumber} $docLabel")
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete document", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showLogDialog) {
        LogMaintenanceFullDialog(
            existing = editingRecord,
            inventoryItems = inventoryItems,
            onSave = { rec ->
                opsViewModel.saveMaintenanceRecord(rec, isOwner, activeActorCode) {
                    onToast("Saved service ticket for ${rec.itemName}")
                }
                showLogDialog = false
                editingRecord = null
            },
            onDismiss = {
                showLogDialog = false
                editingRecord = null
            }
        )
    }

    completingRecord?.let { rec ->
        CompleteMaintenanceDialog(
            record = rec,
            onConfirm = { actualCost, photoUri, note ->
                opsViewModel.markMaintenanceCompleted(
                    recordId = rec.id,
                    actualCost = actualCost,
                    billPhotoUri = photoUri,
                    completionNote = note,
                    isOwner = isOwner,
                    actor = activeActorCode
                ) {
                    onToast(
                        if (isOwner) "Completed & added to Business Expenses"
                        else "Completed & sent to Owner for cost approval"
                    )
                }
                completingRecord = null
            },
            onDismiss = { completingRecord = null },
            proofPhotos = proofState?.photosFor(ProofRefType.MAINTENANCE, rec.id).orEmpty(),
            onCaptureProofPhoto = proofViewModel?.let { vm ->
                { uri, phase ->
                    vm.saveProofPhoto(
                        sourceUri = uri,
                        refType = ProofRefType.MAINTENANCE,
                        refId = rec.id,
                        phase = phase,
                        caption = "${rec.itemName} ($phase)",
                        actor = activeActorCode
                    ) {
                        onToast("Saved compressed $phase service photo")
                    }
                }
            },
            onDeleteProofPhoto = proofViewModel?.let { vm ->
                { photo ->
                    vm.deleteProofPhoto(photo.id, activeActorCode) {
                        onToast("Service photo removed")
                    }
                }
            },
            onToast = onToast
        )
    }

    if (showComplianceDialog) {
        VehicleComplianceEditorDialog(
            existing = editingCompliance,
            onSave = { doc ->
                opsViewModel.saveVehicleCompliance(doc, activeActorCode) {
                    onToast("Saved ${doc.vehicleNumber} reminder")
                }
                showComplianceDialog = false
                editingCompliance = null
            },
            onDismiss = {
                showComplianceDialog = false
                editingCompliance = null
            }
        )
    }

    photoProofTarget?.let { rec ->
        if (proofViewModel != null) {
            val photos = proofState?.photosFor(ProofRefType.MAINTENANCE, rec.id).orEmpty()
            Dialog(
                onDismissRequest = { photoProofTarget = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                GlassCard(
                    cornerRadius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.itemName, style = EventDeskTypography.titleLarge, color = tokens.goldText)
                            Text("Before (Fault) & After (Repaired) Proof", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        IconButton(onClick = { photoProofTarget = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PhotoProofSection(
                        title = "Service Proof Photos",
                        beforeLabel = "Before (Fault / Damage)",
                        afterLabel = "After (Repaired / Done)",
                        photos = photos,
                        onPhotoCaptured = { uri, phase ->
                            proofViewModel.saveProofPhoto(
                                sourceUri = uri,
                                refType = ProofRefType.MAINTENANCE,
                                refId = rec.id,
                                phase = phase,
                                caption = "${rec.itemName} ($phase)",
                                actor = activeActorCode
                            ) {
                                onToast("Saved compressed $phase service photo")
                            }
                        },
                        onDeletePhoto = { photo ->
                            proofViewModel.deleteProofPhoto(photo.id, activeActorCode) {
                                onToast("Service photo removed")
                            }
                        },
                        onToast = onToast
                    )
                }
            }
        }
    }
}

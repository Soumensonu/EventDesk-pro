package com.example.feature.printing

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.db.SeedData
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.logistics.domain.LogisticsWhatsAppShares
import com.example.feature.logistics.domain.PrintItemType
import com.example.feature.logistics.domain.PrintPricingMode
import com.example.feature.logistics.domain.PrintWorkflowStage
import com.example.feature.logistics.domain.PrintingCalculator
import com.example.feature.logistics.domain.formatLogisticsDateTime
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.logistics.ui.LogisticsMiniChip
import com.example.feature.logistics.ui.LogisticsToggleRow
import com.example.feature.logistics.ui.LogisticsViewModel
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private const val KEY_PROOF_GUARD = "PRINTING::strict_proof_guard"
private const val KEY_SHOW_AREA_MATH = "PRINTING::show_area_math"
private const val KEY_SHOW_DEADLINES = "PRINTING::show_deadlines"

@Composable
fun PrintingBrandingTabScreen(
    event: EventRecord,
    logisticsState: LogisticsDataState,
    viewModel: LogisticsViewModel,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val orders = logisticsState.printingForEvent(event.id)
    val financeSummary = logisticsState.financeSummaryForEvent(event.id)

    val strictProofGuard = event.subFeatureOverrides[KEY_PROOF_GUARD] ?: true
    val showAreaMath = event.subFeatureOverrides[KEY_SHOW_AREA_MATH] ?: true
    val showDeadlines = event.subFeatureOverrides[KEY_SHOW_DEADLINES] ?: true

    var showTier3 by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<PrintingOrderEntity?>(null) }
    var guardOrderTarget by remember { mutableStateOf<PrintingOrderEntity?>(null) }
    var photoTargetOrder by remember { mutableStateOf<PrintingOrderEntity?>(null) }

    val proofPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTargetOrder
        if (uri != null && target != null) {
            viewModel.savePrintingOrder(
                target.copy(proofPhotoUri = uri.toString()),
                activeActorCode
            ) { onToast("Proof photo attached for ${target.itemName}") }
        }
        photoTargetOrder = null
    }

    val guardPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = guardOrderTarget
        if (uri != null && target != null) {
            val updated = target.copy(proofPhotoUri = uri.toString())
            viewModel.savePrintingOrder(updated, activeActorCode) {
                guardOrderTarget = updated
                onToast("Proof photo attached")
            }
        }
    }

    val proofPendingCount = orders.count {
        val st = runCatching { PrintWorkflowStage.valueOf(it.workflowStage) }.getOrDefault(PrintWorkflowStage.CONTENT_RECEIVED)
        st.stepIndex < PrintWorkflowStage.CLIENT_PROOF_APPROVED.stepIndex
    }
    val inPressCount = orders.count { it.workflowStage == PrintWorkflowStage.SENT_TO_PRESS.name }
    val deliveredCount = orders.count { it.workflowStage == PrintWorkflowStage.DELIVERED_MOUNTED.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("printing_branding_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Strip
        item {
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SummaryMiniStat("Total", "${orders.size}", tokens.textPrimary)
                    SummaryMiniStat("Proof Pend.", "$proofPendingCount", StatusAmber)
                    SummaryMiniStat("In Press", "$inPressCount", tokens.goldText)
                    SummaryMiniStat("Delivered", "$deliveredCount", StatusEmerald)
                }
                if (isOwner) {
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Vendor Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(financeSummary.printingVendorTotal, privacyMasked, EventDeskTypography.labelLarge, StatusCrimson, compact = true)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Client Bill", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(financeSummary.printingClientTotal, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText, compact = true)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Margin", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(financeSummary.printingProfit, privacyMasked, EventDeskTypography.labelLarge, StatusEmerald, compact = true)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.syncToEventFinance(event.id, activeActorCode) { onToast(it) } },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Printing Totals to Event Finance")
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Printing Orders (${orders.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { showTier3 = true }, modifier = Modifier.testTag("printing_tier3_gear")) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Printing controls", tint = tokens.goldAccent)
                }
                GoldPrimaryButton(
                    text = "Add Print",
                    onClick = { showEditor = true },
                    leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("add_print_order_button")
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                    Text("No printing orders yet. Tap 'Add Print' for Flex, Backdrops, Invites, or ID Badges.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                }
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val mode = runCatching { PrintPricingMode.valueOf(order.pricingMode) }.getOrDefault(PrintPricingMode.PER_PIECE)
                val stage = runCatching { PrintWorkflowStage.valueOf(order.workflowStage) }.getOrDefault(PrintWorkflowStage.CONTENT_RECEIVED)
                val calc = PrintingCalculator.calculate(order)
                val proofLocked = order.proofApprovedAt != null || stage.stepIndex >= PrintWorkflowStage.CLIENT_PROOF_APPROVED.stepIndex

                GlassCard(cornerRadius = 18.dp, goldBorder = proofLocked, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Print, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(order.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (mode == PrintPricingMode.SQ_FT) {
                                    if (showAreaMath) "${order.widthFt}×${order.heightFt} ft • Qty ${order.quantity} (${"%.1f".format(calc.totalAreaSqFt)} sq.ft)"
                                    else "${order.widthFt}×${order.heightFt} ft • Qty ${order.quantity}"
                                } else {
                                    "${order.quantity} pcs • ${order.materialSpec}"
                                },
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textMuted
                            )
                        }
                        IconButton(onClick = { editingOrder = order }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit order", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deletePrintingOrder(order.id, activeActorCode) { onToast("Removed print order") } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete order", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    Text(
                        text = buildString {
                            append("${order.materialSpec} • Press: ${order.pressVendorName.ifBlank { "TBD" }}")
                            if (showDeadlines) append(" • Due ${formatLogisticsDateTime(order.deliveryDeadline)}")
                        },
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )

                    Spacer(Modifier.height(8.dp))
                    // Interactive 5-Stage Workflow Progress Bar
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(PrintWorkflowStage.entries) { st ->
                            val reached = st.stepIndex <= stage.stepIndex
                            val isCurrent = st == stage
                            val bgColor = when {
                                isCurrent && st == PrintWorkflowStage.DELIVERED_MOUNTED -> StatusEmerald
                                isCurrent && st == PrintWorkflowStage.CLIENT_PROOF_APPROVED -> StatusEmerald
                                isCurrent -> tokens.goldAccent
                                reached -> StatusEmerald.copy(alpha = 0.2f)
                                else -> tokens.chipFill
                            }
                            Surface(
                                onClick = {
                                    if (strictProofGuard && PrintingCalculator.needsProofApprovalGuard(order, st)) {
                                        guardOrderTarget = order
                                    } else {
                                        val approvedAt = if (st.stepIndex >= PrintWorkflowStage.CLIENT_PROOF_APPROVED.stepIndex && order.proofApprovedAt == null) {
                                            System.currentTimeMillis()
                                        } else order.proofApprovedAt
                                        viewModel.savePrintingOrder(
                                            order.copy(workflowStage = st.name, proofApprovedAt = approvedAt),
                                            activeActorCode
                                        ) { onToast("${order.itemName} → ${st.shortLabel}") }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = bgColor,
                                border = BorderStroke(1.dp, if (isCurrent) bgColor else tokens.subtleBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = st.shortLabel,
                                    style = EventDeskTypography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (isCurrent) Color(0xFF0B0F1A) else if (reached) StatusEmerald else tokens.textMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Owner-Only Dual Rate & Profit Margin Row (STRICT RBAC)
                    if (isOwner) {
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row {
                                Text("Vendor: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.vendorCost, privacyMasked, EventDeskTypography.labelMedium, StatusCrimson)
                            }
                            Row {
                                Text("Client: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.clientPrice, privacyMasked, EventDeskTypography.labelMedium, tokens.goldText)
                            }
                            Row {
                                Text("Profit: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.profitMargin, privacyMasked, EventDeskTypography.labelMedium, StatusEmerald)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                photoTargetOrder = order
                                proofPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (order.proofPhotoUri != null) StatusEmerald.copy(alpha = 0.14f) else tokens.chipFill,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach proof photo", tint = if (order.proofPhotoUri != null) StatusEmerald else StatusAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (order.proofPhotoUri != null) "Proof Photo ✓" else "Attach Proof", style = EventDeskTypography.labelSmall, color = if (order.proofPhotoUri != null) StatusEmerald else tokens.textPrimary)
                            }
                        }
                        Surface(
                            onClick = {
                                val msg = LogisticsWhatsAppShares.buildPrintingPressJobOrder(shareLanguage, event.title, order)
                                LogisticsWhatsAppShares.shareText(context, msg, "Share Press Job Order")
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.goldAccent.copy(alpha = 0.16f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share job order", tint = tokens.goldText, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Press Order (WA)", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                            }
                        }
                    }
                }
            }
        }
    }

    // Proof Approval Safety Guard Amber Dialog
    guardOrderTarget?.let { target ->
        Dialog(onDismissRequest = { guardOrderTarget = null }) {
            GlassCard(cornerRadius = 22.dp, strong = true, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Proof Approval Guard", style = EventDeskTypography.headlineLarge, color = StatusAmber)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Client Proof is not locked yet! Approve proof first to avoid costly reprint errors.",
                    style = EventDeskTypography.bodyMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = {
                        guardPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, if (target.proofPhotoUri != null) StatusEmerald else StatusAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = if (target.proofPhotoUri != null) StatusEmerald else StatusAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (target.proofPhotoUri != null) "Signed Proof Photo Attached ✓" else "Attach Client Proof Photo (Optional)",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textPrimary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { guardOrderTarget = null }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                        Text("Hold")
                    }
                    GoldPrimaryButton(
                        text = "Approve & Lock Proof",
                        leadingContent = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(15.dp)) },
                        onClick = {
                            viewModel.savePrintingOrder(
                                target.copy(
                                    workflowStage = PrintWorkflowStage.CLIENT_PROOF_APPROVED.name,
                                    proofApprovedAt = System.currentTimeMillis()
                                ),
                                activeActorCode
                            ) { onToast("Proof Locked & Approved for ${target.itemName} ✓") }
                            guardOrderTarget = null
                        },
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        }
    }

    if (showTier3) {
        Dialog(onDismissRequest = { showTier3 = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Printing & Branding Controls", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                LogisticsToggleRow("Strict Proof Approval Guard", "Block 'Sent to Press' until Client Proof is locked", strictProofGuard) { onToggleSubFeature(KEY_PROOF_GUARD, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Show Sq.Ft Area Breakdown", "Display calculated total area on flex/backdrop cards", showAreaMath) { onToggleSubFeature(KEY_SHOW_AREA_MATH, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Show Delivery Deadlines", "Show press delivery due dates on each job card", showDeadlines) { onToggleSubFeature(KEY_SHOW_DEADLINES, it) }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(text = "Done", onClick = { showTier3 = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showEditor || editingOrder != null) {
        PrintOrderEditorDialog(
            eventId = event.id,
            existing = editingOrder,
            isOwner = isOwner,
            privacyMasked = privacyMasked,
            onSave = { o ->
                viewModel.savePrintingOrder(o, activeActorCode) { onToast("Saved ${o.itemName}") }
                showEditor = false
                editingOrder = null
            },
            onDismiss = { showEditor = false; editingOrder = null }
        )
    }
}

@Composable
private fun SummaryMiniStat(label: String, value: String, color: Color) {
    val tokens = EventDeskTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = EventDeskTypography.titleLarge, color = color)
        Text(label, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
    }
}

@Composable
private fun PrintOrderEditorDialog(
    eventId: String,
    existing: PrintingOrderEntity?,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onSave: (PrintingOrderEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var itemType by remember {
        mutableStateOf(runCatching { PrintItemType.valueOf(existing?.itemType ?: PrintItemType.FLEX_BANNER.name) }.getOrDefault(PrintItemType.FLEX_BANNER))
    }
    var typeMenu by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.itemName ?: "") }
    var mode by remember {
        mutableStateOf(runCatching { PrintPricingMode.valueOf(existing?.pricingMode ?: PrintPricingMode.SQ_FT.name) }.getOrDefault(PrintPricingMode.SQ_FT))
    }
    var widthText by remember { mutableStateOf((existing?.widthFt ?: 10.0).toString()) }
    var heightText by remember { mutableStateOf((existing?.heightFt ?: 6.0).toString()) }
    var qtyText by remember { mutableStateOf((existing?.quantity ?: 1).toString()) }
    var material by remember { mutableStateOf(existing?.materialSpec ?: "Star Flex") }
    var pressVendor by remember { mutableStateOf(existing?.pressVendorName ?: "") }
    var vendorRate by remember { mutableStateOf((existing?.vendorUnitRate ?: 25L).toString()) }
    var clientRate by remember { mutableStateOf((existing?.clientUnitRate ?: 45L).toString()) }
    var designCharge by remember { mutableStateOf((existing?.designCharge ?: 500L).toString()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val calc = PrintingCalculator.calculate(
        pricingMode = mode,
        widthFt = widthText.toDoubleOrNull() ?: 0.0,
        heightFt = heightText.toDoubleOrNull() ?: 0.0,
        quantity = qtyText.toIntOrNull() ?: 1,
        vendorUnitRate = vendorRate.toLongOrNull() ?: 0L,
        clientUnitRate = clientRate.toLongOrNull() ?: 0L,
        designCharge = designCharge.toLongOrNull() ?: 0L
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 700.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Print Order" else "Edit Print Order", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                com.example.ui.components.EventDeskDropdownField(
                    label = "Item Type",
                    selectedText = itemType.label,
                    options = PrintItemType.entries,
                    optionLabel = { it.label },
                    onSelect = { itemType = it },
                    testTag = "print_item_type_dropdown"
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Print Job Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrintPricingMode.entries.forEach { m ->
                        LogisticsMiniChip(label = m.label, selected = mode == m, onClick = { mode = m })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == PrintPricingMode.SQ_FT) {
                        OutlinedTextField(value = widthText, onValueChange = { widthText = it }, label = { Text("W (ft)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = heightText, onValueChange = { heightText = it }, label = { Text("H (ft)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it.filter(Char::isDigit) }, label = { Text("Qty") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                com.example.ui.components.EventDeskDropdownField(
                    label = "Printing Material",
                    selectedText = material,
                    options = listOf("Star Flex", "Normal Flex", "Vinyl Matte", "Vinyl Gloss", "300gsm Art Card", "Foam Board", "Canvas", "Fabric Backdrop"),
                    optionLabel = { it },
                    onSelect = { material = it },
                    testTag = "print_material_dropdown"
                )
                OutlinedTextField(value = pressVendor, onValueChange = { pressVendor = it }, label = { Text("Press Vendor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = vendorRate, onValueChange = { vendorRate = it.filter(Char::isDigit) }, label = { Text("Vendor ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = clientRate, onValueChange = { clientRate = it.filter(Char::isDigit) }, label = { Text("Client ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = designCharge, onValueChange = { designCharge = it.filter(Char::isDigit) }, label = { Text("Design ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (mode == PrintPricingMode.SQ_FT) {
                                Text("Total Area: ${"%.1f".format(calc.totalAreaSqFt)} sq.ft", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Vendor Cost:", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.vendorCost, privacyMasked, EventDeskTypography.labelMedium, StatusCrimson)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Client Price:", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.clientPrice, privacyMasked, EventDeskTypography.labelMedium, tokens.goldText)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Projected Margin:", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(calc.profitMargin, privacyMasked, EventDeskTypography.labelLarge, StatusEmerald)
                            }
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Mounting Instructions") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Print Order",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        PrintingOrderEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, itemType = itemType.name, itemName = name.trim(),
                            pricingMode = mode.name,
                            widthFt = widthText.toDoubleOrNull() ?: 0.0,
                            heightFt = heightText.toDoubleOrNull() ?: 0.0,
                            quantity = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            materialSpec = material.trim(),
                            pressVendorId = existing?.pressVendorId, pressVendorName = pressVendor.trim(),
                            vendorUnitRate = if (isOwner) vendorRate.toLongOrNull() ?: 0L else (existing?.vendorUnitRate ?: 0L),
                            clientUnitRate = if (isOwner) clientRate.toLongOrNull() ?: 0L else (existing?.clientUnitRate ?: 0L),
                            designCharge = if (isOwner) designCharge.toLongOrNull() ?: 0L else (existing?.designCharge ?: 0L),
                            workflowStage = existing?.workflowStage ?: PrintWorkflowStage.CONTENT_RECEIVED.name,
                            proofPhotoUri = existing?.proofPhotoUri,
                            proofApprovedAt = existing?.proofApprovedAt,
                            deliveryDeadline = existing?.deliveryDeadline ?: (System.currentTimeMillis() + 24 * 3600_000L),
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

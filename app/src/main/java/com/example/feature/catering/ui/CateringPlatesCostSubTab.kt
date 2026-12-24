package com.example.feature.catering.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.database.catering.CateringRulesEntity
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.GroceryItemEntity
import com.example.core.database.catering.LeftoverSettlementEntity
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.PlateCountLogEntity
import com.example.feature.catering.domain.CateringCalculators
import com.example.feature.catering.domain.ServiceStyle
import com.example.feature.catering.domain.SettlementAction
import com.example.feature.catering.domain.formatQty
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CateringPlatesCostSubTab(
    session: CateringSessionEntity,
    hotDishCount: Int,
    groceryItems: List<GroceryItemEntity>,
    counters: List<LiveCounterEntity>,
    plateLogs: List<PlateCountLogEntity>,
    leftovers: List<LeftoverSettlementEntity>,
    rules: CateringRulesEntity,
    showStaffCrockery: Boolean,
    showLeftovers: Boolean,
    isOwner: Boolean,
    ownerFieldMode: Boolean,
    privacyMasked: Boolean,
    onAppendPlates: (Int, String) -> Unit,
    onAdvanceBatch: (Int) -> Unit,
    onUpdateStaffWages: (Int, Long) -> Unit,
    onAddLeftover: (String, Double, String, Long, SettlementAction, String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val totalServed = plateLogs.sumOf { it.deltaPlates }.coerceAtLeast(0)
    val extraPlates = (totalServed - session.confirmedGuests).coerceAtLeast(0)
    val staffEst = CateringCalculators.estimateStaffAndCrockery(session, hotDishCount, rules)
    val profitRadar = CateringCalculators.calculateProfitRadar(session, totalServed, groceryItems, leftovers, counters)
    val style = runCatching { ServiceStyle.valueOf(session.serviceStyle) }.getOrDefault(ServiceStyle.BUFFET)

    var showLeftoverDialog by remember { mutableStateOf(false) }
    var showStaffDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Owner Field Mode highlight banner
        if (isOwner && ownerFieldMode) {
            item {
                StatusPill(label = "OWNER FIELD MODE: LARGE THUMB CONTROLS", color = StatusAmber, dotVisible = true)
            }
        }

        // 1. Live Append-Only Plate Counter Card
        item {
            GlassCard(
                cornerRadius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("live_plate_counter_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Plate Counter", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    if (extraPlates > 0) {
                        StatusPill(label = "+$extraPlates EXTRA", color = StatusCrimson, dotVisible = false)
                    } else {
                        StatusPill(label = "LIVE TOTAL", color = StatusEmerald, dotVisible = false)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("$totalServed", style = EventDeskTypography.displayLarge.copy(fontSize = 40.sp), color = tokens.textPrimary)
                        Text("of ${session.confirmedGuests} confirmed guests", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                    Text("${plateLogs.size} logs", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(+50, +10, +1, -5).forEach { delta ->
                        val isNeg = delta < 0
                        Surface(
                            onClick = { onAppendPlates(delta, "Quick tap ${if (delta > 0) "+" else ""}$delta") },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isNeg) StatusCrimson.copy(alpha = 0.2f) else tokens.goldAccent,
                            border = BorderStroke(1.dp, if (isNeg) StatusCrimson else tokens.goldAccent),
                            modifier = Modifier
                                .weight(1f)
                                .height(if (ownerFieldMode || !isOwner) 56.dp else 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (delta > 0) "+$delta" else "$delta",
                                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                                    color = if (isNeg) StatusCrimson else ObsidianBgTop
                                )
                            }
                        }
                    }
                }

                // Sit-Down / Hybrid Batch Progress Tracker
                if (style != ServiceStyle.BUFFET && staffEst.totalBatches > 0) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.chipFill)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sit-Down Batch ${session.currentSitDownBatch} / ${staffEst.totalBatches}", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                            Text("${session.sitDownBatchCapacity} seats/batch • Running → Cleaning", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        if (session.currentSitDownBatch < staffEst.totalBatches) {
                            TextButton(onClick = { onAdvanceBatch(session.currentSitDownBatch + 1) }) {
                                Text("Next Batch →", color = StatusEmerald, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            StatusPill(label = "FINAL BATCH", color = StatusEmerald, dotVisible = false)
                        }
                    }
                }
            }
        }

        // 2. Owner Profit Radar Card (STRICTLY HIDDEN FROM SUPERVISORS!)
        if (isOwner && !ownerFieldMode) {
            item {
                ProfitRadarCard(radar = profitRadar, privacyMasked = privacyMasked)
            }
        } else if (!isOwner) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Client plate rates, margins & Profit Radar are hidden for Supervisor Sub-IDs.", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                }
            }
        }

        // 3. Auto Staff & Crockery Estimate Card
        if (showStaffCrockery) {
            item {
                GlassCard(cornerRadius = 20.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Staff & Crockery Estimate",
                                style = EventDeskTypography.titleLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        TextButton(onClick = { showStaffDialog = true }) {
                            Text("Log Wages", color = tokens.goldText, maxLines = 1, softWrap = false)
                        }
                    }
                    Text(
                        text = "Est. Staff: ${staffEst.totalStaff} (Head ${staffEst.headCook}, Helpers ${staffEst.helpers}, Serving ${staffEst.servingStaff}, Cleaners ${staffEst.cleaners})",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Present: ${session.staffPresentCount}" + if (isOwner) " • Wages Logged: ₹${session.staffWagesLogged}" else "",
                        style = EventDeskTypography.labelMedium,
                        color = StatusEmerald
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (staffEst.boneChinaPlates > 0) MiniChip("Bone China: ${staffEst.boneChinaPlates}")
                        if (staffEst.sitDownPlates > 0) MiniChip("Sit-Down Plates: ${staffEst.sitDownPlates}")
                        MiniChip("Glasses: ${staffEst.glasses}")
                        if (staffEst.chafingDishes > 0) MiniChip("Chafing: ${staffEst.chafingDishes}")
                        if (staffEst.buffetTables > 0) MiniChip("Buffet Tables: ${staffEst.buffetTables}")
                        if (staffEst.sitDownTables > 0) MiniChip("Dining Tables: ${staffEst.sitDownTables}")
                        MiniChip("Chairs: ${staffEst.chairs}")
                        MiniChip("19kg Gas: ${staffEst.gasCylinders19Kg}")
                        MiniChip("20L Water: ${staffEst.waterJars20L}")
                    }
                }
            }
        }

        // 4. Leftover Settlement Card (Tier 3 controlled)
        if (showLeftovers) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Leftover Settlement (${leftovers.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    TextButton(onClick = { showLeftoverDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                        Text("Log Leftover", color = tokens.goldText)
                    }
                }
            }
            items(leftovers, key = { it.id }) { l ->
                val action = runCatching { SettlementAction.valueOf(l.settlementAction) }.getOrDefault(SettlementAction.HANDED_TO_CLIENT)
                GlassCard(cornerRadius = 14.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${l.itemName} • ${formatQty(l.quantity, l.unit)}", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(action.label, style = EventDeskTypography.labelSmall, color = StatusEmerald)
                        }
                        if (isOwner) {
                            CurrencyText(l.estimatedValue, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                        }
                    }
                }
            }
        }

        // Owner Profit Radar shown below in Field Mode too
        if (isOwner && ownerFieldMode) {
            item {
                ProfitRadarCard(radar = profitRadar, privacyMasked = privacyMasked)
            }
        }

        // Recent Plate Logs
        item {
            Text("Plate Log History", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
        }
        items(plateLogs.take(5), key = { it.id }) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.chipFill)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${log.loggedByName} • Batch ${log.batchNumber} (${log.note})", style = EventDeskTypography.labelMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                Text(
                    text = if (log.deltaPlates > 0) "+${log.deltaPlates}" else "${log.deltaPlates}",
                    style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (log.deltaPlates >= 0) StatusEmerald else StatusCrimson
                )
            }
        }
    }

    if (showStaffDialog) {
        var presentText by remember { mutableStateOf(session.staffPresentCount.toString()) }
        var wagesText by remember { mutableStateOf(session.staffWagesLogged.toString()) }
        Dialog(onDismissRequest = { showStaffDialog = false }) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Staff Attendance & Wages", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = presentText,
                    onValueChange = { presentText = it.filter(Char::isDigit) },
                    label = { Text("Staff Present Count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isOwner) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wagesText,
                        onValueChange = { wagesText = it.filter(Char::isDigit) },
                        label = { Text("Total Staff Wages (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Save Staff Log",
                    onClick = {
                        onUpdateStaffWages(
                            presentText.toIntOrNull() ?: session.staffPresentCount,
                            if (isOwner) (wagesText.toLongOrNull() ?: session.staffWagesLogged) else session.staffWagesLogged
                        )
                        showStaffDialog = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showLeftoverDialog) {
        var itemName by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("5") }
        var unitText by remember { mutableStateOf("L") }
        var valText by remember { mutableStateOf("850") }
        var action by remember { mutableStateOf(SettlementAction.MOVED_TO_OWN_PANTRY) }

        Dialog(onDismissRequest = { showLeftoverDialog = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Log Leftover Settlement", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Item Name") }, placeholder = { Text("e.g. Sealed Mustard Oil") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unitText, onValueChange = { unitText = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (isOwner) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = valText, onValueChange = { valText = it.filter(Char::isDigit) }, label = { Text("Est. Value (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettlementAction.entries.forEach { a ->
                        val sel = action == a
                        Surface(
                            onClick = { action = a },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) StatusEmerald.copy(alpha = 0.25f) else tokens.chipFill,
                            border = BorderStroke(1.dp, if (sel) StatusEmerald else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(a.label, style = EventDeskTypography.labelSmall, color = if (sel) StatusEmerald else tokens.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = "Save Settlement",
                    enabled = itemName.isNotBlank(),
                    onClick = {
                        onAddLeftover(itemName, qtyText.toDoubleOrNull() ?: 1.0, unitText.ifBlank { "kg" }, valText.toLongOrNull() ?: 0L, action, "")
                        showLeftoverDialog = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProfitRadarCard(
    radar: com.example.feature.catering.domain.ProfitRadarSummary,
    privacyMasked: Boolean
) {
    val tokens = EventDeskTokens.current
    val marginPositive = radar.netProfitPerPlate >= 0
    GlassCard(
        cornerRadius = 22.dp,
        strong = true,
        goldBorder = true,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.testTag("owner_profit_radar_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Owner Profit Radar", style = EventDeskTypography.titleLarge, color = tokens.goldText)
            }
            StatusPill(label = "OWNER ONLY", color = if (marginPositive) StatusEmerald else StatusCrimson, dotVisible = false)
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RadarStat("Client Quote / Plate", radar.clientPlateRate, privacyMasked, tokens.goldText, Modifier.weight(1f))
            RadarStat("Actual Cost / Plate", radar.netPlateCost, privacyMasked, StatusAmber, Modifier.weight(1f))
            RadarStat("Net Profit / Plate", radar.netProfitPerPlate, privacyMasked, if (marginPositive) StatusEmerald else StatusCrimson, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Total Catering Margin (${radar.effectivePlates} plates)", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            CurrencyText(
                amount = radar.totalMargin,
                privacyMasked = privacyMasked,
                style = EventDeskTypography.headlineLarge,
                color = if (marginPositive) StatusEmerald else StatusCrimson
            )
        }
    }
}

@Composable
private fun RadarStat(
    label: String,
    amount: Long,
    privacyMasked: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.chipFill)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(label, style = EventDeskTypography.labelSmall.copy(fontSize = 9.sp), color = tokens.textMuted, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        CurrencyText(amount, privacyMasked, EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold), color)
    }
}

@Composable
private fun MiniChip(text: String) {
    val tokens = EventDeskTokens.current
    Surface(shape = RoundedCornerShape(10.dp), color = tokens.chipFill, border = BorderStroke(1.dp, tokens.subtleBorder)) {
        Text(text, style = EventDeskTypography.labelSmall, color = tokens.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

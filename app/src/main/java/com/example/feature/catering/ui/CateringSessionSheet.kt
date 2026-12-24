package com.example.feature.catering.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.database.catering.CateringSessionEntity
import com.example.feature.catering.domain.BufferType
import com.example.feature.catering.domain.CateringMode
import com.example.feature.catering.domain.ServiceStyle
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusEmerald

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CateringSessionSheet(
    editing: CateringSessionEntity?,
    isOwner: Boolean,
    onSave: (
        name: String,
        mode: CateringMode,
        style: ServiceStyle,
        confirmedGuests: Int,
        bufferType: BufferType,
        bufferValue: Int,
        nonVegPct: Int,
        vegPct: Int,
        batchCap: Int,
        vipSitDown: Int,
        clientRate: Long,
        vendorRate: Long,
        laborRate: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler { onDismiss() }

    var name by remember { mutableStateOf(editing?.sessionName ?: "") }
    var mode by remember {
        mutableStateOf(
            runCatching { CateringMode.valueOf(editing?.cateringMode ?: "") }
                .getOrDefault(CateringMode.FULL_CATERING)
        )
    }
    var style by remember {
        mutableStateOf(
            runCatching { ServiceStyle.valueOf(editing?.serviceStyle ?: "") }
                .getOrDefault(ServiceStyle.BUFFET)
        )
    }
    var guestsText by remember { mutableStateOf((editing?.confirmedGuests ?: 250).toString()) }
    var bufferType by remember {
        mutableStateOf(
            runCatching { BufferType.valueOf(editing?.bufferType ?: "") }
                .getOrDefault(BufferType.PERCENT)
        )
    }
    var bufferValueText by remember { mutableStateOf((editing?.bufferValue ?: 10).toString()) }
    var nonVegPct by remember { mutableIntStateOf(editing?.nonVegPercent ?: 80) }
    var batchCapText by remember { mutableStateOf((editing?.sitDownBatchCapacity ?: 100).toString()) }
    var vipSitDownText by remember { mutableStateOf((editing?.vipSitDownGuests ?: 100).toString()) }
    var clientRateText by remember { mutableStateOf((editing?.clientPlateRate ?: 850L).toString()) }
    var vendorRateText by remember { mutableStateOf((editing?.vendorPlateRate ?: 580L).toString()) }
    var laborRateText by remember { mutableStateOf((editing?.laborContractRate ?: 240L).toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.bgBottom,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editing == null) "New Catering Session" else "Edit Catering Session",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Session Name *") },
                placeholder = { Text("e.g. Haldi Lunch, Wedding Dinner, High-Tea") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))
            Text("CATERING MODE", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CateringMode.entries.forEach { m ->
                    val sel = mode == m
                    Surface(
                        onClick = { mode = m },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) tokens.goldAccent else tokens.chipFill,
                        border = BorderStroke(1.dp, if (sel) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            m.label,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) Color(0xFF0B0F1A) else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(mode.description, style = EventDeskTypography.labelMedium, color = tokens.textMuted)

            Spacer(Modifier.height(14.dp))
            Text("SERVICE STYLE", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceStyle.entries.forEach { s ->
                    val sel = style == s
                    Surface(
                        onClick = { style = s },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) StatusEmerald.copy(alpha = 0.25f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (sel) StatusEmerald else tokens.subtleBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            s.label,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (sel) StatusEmerald else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = guestsText,
                    onValueChange = { guestsText = it.filter(Char::isDigit) },
                    label = { Text("Confirmed Guests") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bufferValueText,
                    onValueChange = { bufferValueText = it.filter(Char::isDigit) },
                    label = { Text(if (bufferType == BufferType.PERCENT) "Buffer %" else "Buffer Guests") },
                    enabled = bufferType != BufferType.NONE,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BufferType.entries.forEach { b ->
                    val sel = bufferType == b
                    Surface(
                        onClick = { bufferType = b },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) tokens.goldAccent.copy(alpha = 0.22f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (sel) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            b.label,
                            style = EventDeskTypography.labelSmall,
                            color = if (sel) tokens.goldText else tokens.textMuted,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }

            if (style == ServiceStyle.SIT_DOWN || style == ServiceStyle.HYBRID) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = batchCapText,
                        onValueChange = { batchCapText = it.filter(Char::isDigit) },
                        label = { Text("Sit-Down Batch Cap") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (style == ServiceStyle.HYBRID) {
                        OutlinedTextField(
                            value = vipSitDownText,
                            onValueChange = { vipSitDownText = it.filter(Char::isDigit) },
                            label = { Text("VIP Sit-Down Guests") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "NON-VEG ${nonVegPct}%  •  VEG ${100 - nonVegPct}%",
                style = EventDeskTypography.labelSmall,
                color = tokens.goldText
            )
            Slider(
                value = nonVegPct.toFloat(),
                onValueChange = { nonVegPct = it.toInt() },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.goldAccent,
                    activeTrackColor = Color(0xFFEF4444),
                    inactiveTrackColor = StatusEmerald
                )
            )

            if (isOwner) {
                Spacer(Modifier.height(8.dp))
                Text("OWNER RATES (HIDDEN FROM SUPERVISORS)", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == CateringMode.LABOR_CONTRACT) {
                        OutlinedTextField(
                            value = laborRateText,
                            onValueChange = { laborRateText = it.filter(Char::isDigit) },
                            label = { Text("Labor Rate / Guest (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OutlinedTextField(
                            value = clientRateText,
                            onValueChange = { clientRateText = it.filter(Char::isDigit) },
                            label = { Text("Client Plate Rate (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (mode == CateringMode.OUTSOURCED_VENDOR) {
                        OutlinedTextField(
                            value = vendorRateText,
                            onValueChange = { vendorRateText = it.filter(Char::isDigit) },
                            label = { Text("Vendor Plate Rate (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            GoldPrimaryButton(
                text = if (editing == null) "Create Session" else "Save Session",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name,
                        mode,
                        style,
                        guestsText.toIntOrNull() ?: 250,
                        bufferType,
                        bufferValueText.toIntOrNull() ?: 0,
                        nonVegPct,
                        100 - nonVegPct,
                        batchCapText.toIntOrNull() ?: 100,
                        vipSitDownText.toIntOrNull() ?: 0,
                        clientRateText.toLongOrNull() ?: 0L,
                        vendorRateText.toLongOrNull() ?: 0L,
                        laborRateText.toLongOrNull() ?: 0L
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

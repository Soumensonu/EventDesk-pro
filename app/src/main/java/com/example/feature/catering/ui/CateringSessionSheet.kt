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
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.rememberNonSwipeDismissSheetState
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
    val sheetState = rememberNonSwipeDismissSheetState()

    val initName = editing?.sessionName ?: ""
    val initMode = runCatching { CateringMode.valueOf(editing?.cateringMode ?: "") }.getOrDefault(CateringMode.FULL_CATERING)
    val initStyle = runCatching { ServiceStyle.valueOf(editing?.serviceStyle ?: "") }.getOrDefault(ServiceStyle.BUFFET)
    val initGuests = (editing?.confirmedGuests ?: 250).toString()
    val initBufferType = runCatching { BufferType.valueOf(editing?.bufferType ?: "") }.getOrDefault(BufferType.PERCENT)
    val initBufferVal = (editing?.bufferValue ?: 10).toString()
    val initNonVeg = editing?.nonVegPercent ?: 80

    var name by remember { mutableStateOf(initName) }
    var mode by remember { mutableStateOf(initMode) }
    var style by remember { mutableStateOf(initStyle) }
    var guestsText by remember { mutableStateOf(initGuests) }
    var bufferType by remember { mutableStateOf(initBufferType) }
    var bufferValueText by remember { mutableStateOf(initBufferVal) }
    var nonVegPct by remember { mutableIntStateOf(initNonVeg) }
    var batchCapText by remember { mutableStateOf((editing?.sitDownBatchCapacity ?: 100).toString()) }
    var vipSitDownText by remember { mutableStateOf((editing?.vipSitDownGuests ?: 100).toString()) }
    var clientRateText by remember { mutableStateOf((editing?.clientPlateRate ?: 850L).toString()) }
    var vendorRateText by remember { mutableStateOf((editing?.vendorPlateRate ?: 580L).toString()) }
    var laborRateText by remember { mutableStateOf((editing?.laborContractRate ?: 240L).toString()) }
    var showDiscard by remember { mutableStateOf(false) }

    val isDirty = name != initName ||
        mode != initMode ||
        style != initStyle ||
        guestsText != initGuests ||
        bufferType != initBufferType ||
        bufferValueText != initBufferVal ||
        nonVegPct != initNonVeg

    val requestClose: () -> Unit = {
        if (isDirty) showDiscard = true else onDismiss()
    }
    BackHandler { requestClose() }

    if (showDiscard) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscard = false
                onDismiss()
            },
            onKeepEditing = { showDiscard = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestClose,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = tokens.bgBottom,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            ModalSheetHeader(
                title = if (editing == null) "New Catering Session" else "Edit Catering Session",
                subtitle = "Configure service style, guest count & buffer",
                onClose = requestClose,
                closeTestTag = "catering_session_close"
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Session Name *") },
                placeholder = { Text("e.g. Haldi Lunch, Wedding Dinner, High-Tea") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
            EventDeskDropdownField(
                label = "Catering Mode",
                selectedText = mode.label,
                options = CateringMode.entries,
                optionLabel = { it.label },
                onSelect = { mode = it },
                supportingText = mode.description,
                testTag = "catering_mode_dropdown"
            )

            Spacer(Modifier.height(10.dp))
            EventDeskDropdownField(
                label = "Service Style",
                selectedText = style.label,
                options = ServiceStyle.entries,
                optionLabel = { it.label },
                onSelect = { style = it },
                testTag = "service_style_dropdown"
            )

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.TextButton(
                    onClick = requestClose,
                    modifier = Modifier
                        .weight(0.35f)
                        .height(48.dp)
                ) {
                    Text("Cancel", color = tokens.textMuted, fontWeight = FontWeight.SemiBold)
                }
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
                    modifier = Modifier.weight(0.65f)
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

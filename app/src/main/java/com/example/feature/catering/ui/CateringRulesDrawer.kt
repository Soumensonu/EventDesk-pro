package com.example.feature.catering.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.database.catering.CateringRulesEntity
import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.ModuleId
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.ModalSheetCancelBanner
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.rememberNonSwipeDismissSheetState
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CateringRulesDrawerSheet(
    overrides: Map<String, Boolean>,
    rules: CateringRulesEntity,
    isOwner: Boolean,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onSaveRules: (CateringRulesEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberNonSwipeDismissSheetState()

    val subFeatures = MasterLibraryDefaults.subFeaturesFor(ModuleId.CATERING)
    var buffetStaff by remember { mutableStateOf(rules.buffetStaffPerGuests.toString()) }
    var sitDownStaff by remember { mutableStateOf(rules.sitDownStaffPerBatchGuests.toString()) }
    var cleaners by remember { mutableStateOf(rules.sitDownCleanersPerBatch.toString()) }
    var plateMult by remember { mutableStateOf(rules.buffetPlateBufferMultiplier.toString()) }
    var gasPer by remember { mutableStateOf(rules.gasCylinder19KgPerGuests.toString()) }
    var waterPer by remember { mutableStateOf(rules.waterJar20LPerGuests.toString()) }
    var coalKg by remember { mutableStateOf(rules.coalKgPerTandoorSession.toString()) }
    var fuelGel by remember { mutableStateOf(rules.chafingDishFuelGelPer2Hrs.toString()) }
    var showDiscard by remember { mutableStateOf(false) }

    val isDirty = buffetStaff != rules.buffetStaffPerGuests.toString() ||
        sitDownStaff != rules.sitDownStaffPerBatchGuests.toString() ||
        cleaners != rules.sitDownCleanersPerBatch.toString() ||
        plateMult != rules.buffetPlateBufferMultiplier.toString() ||
        gasPer != rules.gasCylinder19KgPerGuests.toString() ||
        waterPer != rules.waterJar20LPerGuests.toString() ||
        coalKg != rules.coalKgPerTandoorSession.toString() ||
        fuelGel != rules.chafingDishFuelGelPer2Hrs.toString()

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
                title = "Catering Settings & Rules",
                subtitle = "Feature visibility & editable calculation formulas",
                badge = "CUSTOMIZE",
                onClose = requestClose,
                closeTestTag = "catering_rules_close"
            )
            Spacer(Modifier.height(10.dp))

            subFeatures.forEach { def ->
                val key = MasterLibraryDefaults.subFeatureKey(ModuleId.CATERING, def.key)
                val enabled = overrides[key] ?: def.defaultEnabled
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    cornerRadius = 14.dp,
                    goldBorder = enabled,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.label, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(def.description, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleSubFeature(key, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = tokens.bgTop, checkedTrackColor = tokens.goldAccent)
                        )
                    }
                }
            }

            if (isOwner) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = tokens.subtleBorder)
                Spacer(Modifier.height(12.dp))
                Text("CALCULATION FORMULAS", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buffetStaff,
                        onValueChange = { buffetStaff = it.filter(Char::isDigit) },
                        label = { Text("1 Buffet Staff / Guests") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plateMult,
                        onValueChange = { plateMult = it },
                        label = { Text("Plate Buffer Mult") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sitDownStaff,
                        onValueChange = { sitDownStaff = it.filter(Char::isDigit) },
                        label = { Text("1 Sit-Down Staff / Guests") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cleaners,
                        onValueChange = { cleaners = it.filter(Char::isDigit) },
                        label = { Text("Cleaners / Batch") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gasPer,
                        onValueChange = { gasPer = it.filter(Char::isDigit) },
                        label = { Text("19kg Gas / Guests") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waterPer,
                        onValueChange = { waterPer = it.filter(Char::isDigit) },
                        label = { Text("20L Water / Guests") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coalKg,
                        onValueChange = { coalKg = it.filter(Char::isDigit) },
                        label = { Text("Coal kg / Session") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fuelGel,
                        onValueChange = { fuelGel = it.filter(Char::isDigit) },
                        label = { Text("Fuel Gel / 2Hrs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Save Calculation Rules",
                    onClick = {
                        onSaveRules(
                            rules.copy(
                                buffetStaffPerGuests = buffetStaff.toIntOrNull()?.coerceAtLeast(1) ?: rules.buffetStaffPerGuests,
                                sitDownStaffPerBatchGuests = sitDownStaff.toIntOrNull()?.coerceAtLeast(1) ?: rules.sitDownStaffPerBatchGuests,
                                sitDownCleanersPerBatch = cleaners.toIntOrNull()?.coerceAtLeast(1) ?: rules.sitDownCleanersPerBatch,
                                buffetPlateBufferMultiplier = plateMult.toDoubleOrNull()?.coerceAtLeast(1.0) ?: rules.buffetPlateBufferMultiplier,
                                gasCylinder19KgPerGuests = gasPer.toIntOrNull()?.coerceAtLeast(1) ?: rules.gasCylinder19KgPerGuests,
                                waterJar20LPerGuests = waterPer.toIntOrNull()?.coerceAtLeast(1) ?: rules.waterJar20LPerGuests,
                                coalKgPerTandoorSession = coalKg.toIntOrNull()?.coerceAtLeast(0) ?: rules.coalKgPerTandoorSession,
                                chafingDishFuelGelPer2Hrs = fuelGel.toIntOrNull()?.coerceAtLeast(1) ?: rules.chafingDishFuelGelPer2Hrs
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(Modifier.height(12.dp))
                ModalSheetCancelBanner(label = "Done", onClick = requestClose)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

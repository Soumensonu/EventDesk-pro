package com.example.features.toggles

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.ModuleId
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubFeatureDrawerSheet(
    moduleId: ModuleId,
    overrides: Map<String, Boolean>,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val subFeatures = MasterLibraryDefaults.subFeaturesFor(moduleId)
    BackHandler { onDismiss() }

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
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("tier3_subfeature_drawer")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(moduleId.icon, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(moduleId.displayName, style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                        Text("Tier 3 • Sub-feature visibility for this event", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                }
                StatusPill(label = "TIER 3", color = tokens.goldAccent, dotVisible = false)
            }
            Spacer(Modifier.height(14.dp))

            subFeatures.forEach { def ->
                val key = MasterLibraryDefaults.subFeatureKey(moduleId, def.key)
                val enabled = overrides[key] ?: def.defaultEnabled
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    cornerRadius = 16.dp,
                    goldBorder = enabled,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.label, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(def.description, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleSubFeature(key, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = tokens.bgTop,
                                checkedTrackColor = tokens.goldAccent
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

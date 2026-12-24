package com.example.features.toggles

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.types.BusinessModuleConfig
import com.example.core.types.ModuleId
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun BusinessModuleStudioScreen(
    modules: List<BusinessModuleConfig>,
    bannerText: String,
    onToggleModule: (ModuleId, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val enabledCount = modules.count { it.isEnabled }
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("business_module_studio_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("module_studio_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Business Module Studio", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Tier 1 • $enabledCount of ${modules.size} modules active", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            }
            StatusPill(label = "TIER 1", color = tokens.goldAccent, dotVisible = false)
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Reassuring non-destructive banner
            item {
                GlassCard(
                    cornerRadius = 16.dp,
                    strong = true,
                    goldBorder = false,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StatusEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = bannerText,
                            style = EventDeskTypography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            // 2-Column Glass Tile Grid
            val pairs = modules.chunked(2)
            items(pairs.size) { rowIndex ->
                val pair = pairs[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { config ->
                        ModuleStudioTile(
                            config = config,
                            onToggle = { onToggleModule(config.moduleId, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ModuleStudioTile(
    config: BusinessModuleConfig,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    val mod = config.moduleId

    GlassCard(
        modifier = modifier
            .alpha(if (config.isEnabled) 1f else 0.72f)
            .testTag("tier1_module_${mod.name.lowercase()}"),
        cornerRadius = 18.dp,
        goldBorder = config.isEnabled,
        onClick = { onToggle(!config.isEnabled) },
        contentPadding = PaddingValues(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (config.isEnabled) tokens.goldAccent.copy(alpha = 0.18f)
                        else tokens.chipFill
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mod.icon,
                    contentDescription = mod.displayName,
                    tint = if (config.isEnabled) tokens.goldText else tokens.textMuted,
                    modifier = Modifier.size(21.dp)
                )
            }
            Switch(
                checked = config.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = tokens.bgTop,
                    checkedTrackColor = tokens.goldAccent
                )
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = mod.displayName,
            style = EventDeskTypography.titleMedium.copy(fontSize = 13.5.sp),
            color = tokens.textPrimary
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = mod.description,
            style = EventDeskTypography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = tokens.textMuted,
            minLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (config.isEnabled) "VISIBLE" else "HIDDEN",
                style = EventDeskTypography.labelSmall.copy(fontSize = 9.sp),
                color = if (config.isEnabled) StatusEmerald else tokens.textMuted
            )
            Text(
                text = mod.futureGroup,
                style = EventDeskTypography.labelSmall.copy(fontSize = 9.sp),
                color = tokens.textMuted
            )
        }
    }
}

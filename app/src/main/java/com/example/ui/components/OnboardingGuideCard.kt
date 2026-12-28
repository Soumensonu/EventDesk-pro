package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusEmerald

object OnboardingGuidePrefs {
    private const val PREFS_NAME = "eventdesk_onboarding_prefs"
    private const val KEY_DISMISSED = "quick_start_guide_dismissed"

    fun isDismissed(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISMISSED, false)

    fun setDismissed(context: Context, dismissed: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISMISSED, dismissed)
            .apply()
    }
}

@Composable
fun OnboardingGuideCard(
    onStepStock: () -> Unit,
    onStepEventsOrLeads: () -> Unit,
    onStepTeamOrAi: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_guide_card"),
        cornerRadius = 20.dp,
        strong = true,
        goldBorder = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = tokens.goldAccent.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    tint = tokens.goldAccent,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quick Start Guide (3 Steps)",
                    style = EventDeskTypography.titleLarge,
                    color = tokens.goldText
                )
                Text(
                    text = "Set up your event business in under 2 minutes",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OnboardingStepRow(
            stepNumber = "1",
            icon = Icons.Rounded.Inventory2,
            accent = tokens.goldAccent,
            title = "Add Your Stock / Kits",
            subtitle = "Track own gear, consumables & QR kits",
            testTag = "guide_step_stock",
            onClick = onStepStock
        )
        Spacer(Modifier.height(8.dp))
        OnboardingStepRow(
            stepNumber = "2",
            icon = Icons.Rounded.CalendarMonth,
            accent = StatusEmerald,
            title = "Create First Event or Lead",
            subtitle = "Plan functions, timelines & quotes",
            testTag = "guide_step_events",
            onClick = onStepEventsOrLeads
        )
        Spacer(Modifier.height(8.dp))
        OnboardingStepRow(
            stepNumber = "3",
            icon = Icons.Rounded.AutoAwesome,
            accent = Color(0xFF60A5FA),
            title = "Assign Team & Set AI Key",
            subtitle = "Schedule crew & enable Gemini assistant",
            testTag = "guide_step_team_ai",
            onClick = onStepTeamOrAi
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dismiss_onboarding_guide_button")
            ) {
                Text(
                    text = "Got it, hide guide",
                    style = EventDeskTypography.labelLarge,
                    color = tokens.goldText
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepRow(
    stepNumber: String,
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.chipFill,
        border = BorderStroke(1.dp, tokens.subtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(7.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary
                )
                Text(
                    text = subtitle,
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open step $stepNumber",
                tint = tokens.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

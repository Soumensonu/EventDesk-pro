package com.example.core.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    isDownloading: Boolean,
    downloadedBytes: Long,
    totalBytes: Long,
    awaitingInstallPermission: Boolean,
    hasDownloadedApk: Boolean,
    errorMessage: String?,
    onUpdateOrInstall: () -> Unit,
    onLater: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val progress = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val sizeText = AppUpdateChecker.formatBytes(if (totalBytes > 0L) totalBytes else release.apkSizeBytes)

    Dialog(
        onDismissRequest = { if (!isDownloading) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = false
        )
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("update_dialog")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.goldAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasDownloadedApk) Icons.Rounded.InstallMobile else Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = tokens.goldText,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Update Available",
                        style = EventDeskTypography.headlineMedium,
                        color = tokens.goldText
                    )
                    Text(
                        text = "${AppUpdateChecker.currentVersionDisplay} → v${release.versionName}" +
                            if (sizeText.isNotBlank()) " • $sizeText" else "",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            StatusPill(
                label = "New Version v${release.versionName}",
                color = if (hasDownloadedApk) StatusEmerald else tokens.goldAccent,
                dotVisible = true
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Release Notes",
                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.chipFill,
                border = BorderStroke(1.dp, tokens.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp, max = 190.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = release.releaseNotes,
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textPrimary
                    )
                }
            }

            if (isDownloading) {
                Spacer(Modifier.height(14.dp))
                if (totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = tokens.goldAccent,
                        trackColor = tokens.chipFill
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Downloading update… ${(progress * 100).toInt()}%",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.goldText
                        )
                        Text(
                            text = "${AppUpdateChecker.formatBytes(downloadedBytes)} / ${AppUpdateChecker.formatBytes(totalBytes)}",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = tokens.goldAccent,
                        trackColor = tokens.chipFill
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Downloading update… ${AppUpdateChecker.formatBytes(downloadedBytes)}",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.goldText
                    )
                }
            }

            if (awaitingInstallPermission && hasDownloadedApk && !isDownloading) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Allow 'Install unknown apps' for EventDesk Pro in Settings, then return and tap Install Now.",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!errorMessage.isNullOrBlank() && !isDownloading) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = EventDeskTypography.labelMedium,
                        color = StatusCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onLater,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.subtleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("update_later_button")
                ) {
                    Text(
                        text = "Later",
                        style = EventDeskTypography.labelLarge,
                        color = tokens.textPrimary
                    )
                }
                GoldPrimaryButton(
                    text = when {
                        isDownloading -> "Downloading…"
                        hasDownloadedApk -> "Install Now"
                        !errorMessage.isNullOrBlank() -> "Retry"
                        else -> "Update Now"
                    },
                    enabled = !isDownloading,
                    onClick = onUpdateOrInstall,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("update_now_button")
                )
            }
        }
    }
}

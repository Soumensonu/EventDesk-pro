package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.SIGNER_ROLES
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SIG_TIME_FMT = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

private fun formatSigTime(epochMs: Long): String = runCatching {
    SIG_TIME_FMT.format(Date(epochMs))
}.getOrDefault("")

/**
 * Renders captured finger strokes cleanly onto a white offscreen Bitmap using crisp navy ink
 * so signatures look sharp both in-app and when printed on white A4 PDFs.
 */
private fun renderStrokesToBitmap(
    strokes: List<List<Offset>>,
    canvasSize: IntSize,
    outWidth: Int = 800,
    outHeight: Int = 320
): Bitmap {
    val bmp = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(AndroidColor.WHITE)

    val srcW = canvasSize.width.coerceAtLeast(1).toFloat()
    val srcH = canvasSize.height.coerceAtLeast(1).toFloat()
    val scaleX = outWidth / srcW
    val scaleY = outHeight / srcH

    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0F172A")
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6.5f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }

    strokes.forEach { pts ->
        if (pts.isEmpty()) return@forEach
        if (pts.size == 1) {
            c.drawCircle(pts[0].x * scaleX, pts[0].y * scaleY, 3.2f, paint.apply { style = AndroidPaint.Style.FILL })
            paint.style = AndroidPaint.Style.STROKE
        } else {
            val path = AndroidPath()
            path.moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val midX = (prev.x + curr.x) / 2f * scaleX
                val midY = (prev.y + curr.y) / 2f * scaleY
                path.quadTo(prev.x * scaleX, prev.y * scaleY, midX, midY)
            }
            val last = pts.last()
            path.lineTo(last.x * scaleX, last.y * scaleY)
            c.drawPath(path, paint)
        }
    }
    return bmp
}

@Composable
fun SignaturePadDialog(
    title: String = "Capture Signature",
    subtitle: String = "Draw smoothly inside the box below",
    initialSignerName: String = "",
    initialRole: String = "Client",
    allowedRoles: List<String> = SIGNER_ROLES,
    roleLocked: Boolean = false,
    onSave: (signerName: String, signerRole: String, bitmap: Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var signerName by remember { mutableStateOf(initialSignerName) }
    var selectedRole by remember {
        mutableStateOf(if (initialRole in allowedRoles) initialRole else allowedRoles.firstOrNull() ?: "Client")
    }

    val completedStrokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }
    var strokeVersion by remember { mutableIntStateOf(0) }
    var padSize by remember { mutableStateOf(IntSize(1, 1)) }

    val hasInk = completedStrokes.isNotEmpty() || activeStroke.isNotEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("signature_pad_dialog")
        ) {
            ModalSheetHeader(
                title = title,
                subtitle = subtitle,
                onClose = onDismiss,
                closeTestTag = "signature_pad_close"
            )

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = signerName,
                onValueChange = { signerName = it },
                label = { Text("Signer Name *") },
                placeholder = { Text("e.g., Ramesh Sharma") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.goldAccent,
                    unfocusedBorderColor = tokens.glassBorder,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                    focusedLabelColor = tokens.goldText,
                    unfocusedLabelColor = tokens.textMuted,
                    focusedContainerColor = tokens.glassFill,
                    unfocusedContainerColor = tokens.glassFill
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signature_signer_name_input")
            )

            if (!roleLocked && allowedRoles.size > 1) {
                Spacer(Modifier.height(10.dp))
                Text("Signer Role", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allowedRoles) { role ->
                        val active = selectedRole == role
                        Surface(
                            onClick = { selectedRole = role },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (active) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("signature_role_${role.lowercase()}")
                        ) {
                            Text(
                                text = role,
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color(0xFF0B0F1A) else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // High-contrast white ink canvas for natural signature feel
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, if (hasInk) tokens.goldAccent else Color(0xFFCBD5E1)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .testTag("signature_canvas_box")
            ) {
                Box {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .onSizeChanged { padSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activeStroke.clear()
                                        activeStroke.add(offset)
                                        strokeVersion++
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStroke.add(change.position)
                                        strokeVersion++
                                    },
                                    onDragEnd = {
                                        if (activeStroke.isNotEmpty()) {
                                            completedStrokes.add(activeStroke.toList())
                                            activeStroke.clear()
                                            strokeVersion++
                                        }
                                    },
                                    onDragCancel = {
                                        activeStroke.clear()
                                        strokeVersion++
                                    }
                                )
                            }
                    ) {
                        // Read strokeVersion to guarantee immediate recomposition while drawing
                        val unusedVersion = strokeVersion
                        if (unusedVersion >= 0) {
                            val baselineY = size.height * 0.78f
                            drawLine(
                                color = Color(0xFFE2E8F0),
                                start = Offset(24f, baselineY),
                                end = Offset(size.width - 24f, baselineY),
                                strokeWidth = 2f
                            )

                            val allPaths = completedStrokes + listOf(activeStroke.toList())
                            allPaths.forEach { pts ->
                                if (pts.size == 1) {
                                    drawCircle(color = Color(0xFF0F172A), radius = 3.5f, center = pts[0])
                                } else if (pts.size > 1) {
                                    val path = Path().apply {
                                        moveTo(pts[0].x, pts[0].y)
                                        for (i in 1 until pts.size) {
                                            val prev = pts[i - 1]
                                            val curr = pts[i]
                                            quadraticTo(
                                                prev.x,
                                                prev.y,
                                                (prev.x + curr.x) / 2f,
                                                (prev.y + curr.y) / 2f
                                            )
                                        }
                                        lineTo(pts.last().x, pts.last().y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(0xFF0F172A),
                                        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }

                    if (!hasInk) {
                        Text(
                            text = "Sign here with your finger",
                            style = EventDeskTypography.labelMedium,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 18.dp)
                        )
                    }
                    Text(
                        text = "× $selectedRole",
                        style = EventDeskTypography.labelSmall,
                        color = Color(0xFF64748B),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        completedStrokes.clear()
                        activeStroke.clear()
                        strokeVersion++
                    },
                    enabled = hasInk,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("signature_clear_button")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = "Clear", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear", color = tokens.textPrimary)
                }
                GoldPrimaryButton(
                    text = "Save Signature",
                    enabled = hasInk && signerName.trim().isNotEmpty(),
                    onClick = {
                        val allStrokes = buildList {
                            addAll(completedStrokes)
                            if (activeStroke.isNotEmpty()) add(activeStroke.toList())
                        }
                        val bmp = renderStrokesToBitmap(allStrokes, padSize)
                        onSave(signerName.trim(), selectedRole, bmp)
                    },
                    leadingContent = {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signature_save_button")
                )
            }
        }
    }
}

/**
 * Compact saved-signature preview card with Re-sign and guarded Delete confirmation.
 */
@Composable
fun SavedSignaturePreviewRow(
    signature: DocumentSignatureEntity,
    onResign: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.chipFill,
        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                modifier = Modifier
                    .width(96.dp)
                    .height(44.dp)
            ) {
                AsyncImage(
                    model = File(signature.imagePath),
                    contentDescription = "Signature of ${signature.signerName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .padding(2.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = signature.signerName,
                    style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${signature.signerRole} • ${formatSigTime(signature.signedAt)}",
                    style = EventDeskTypography.labelSmall,
                    color = StatusEmerald
                )
            }
            TextButton(
                onClick = onResign,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Re-sign", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
            }
            IconButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete signature", tint = StatusCrimson, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = tokens.bgBottom,
            title = { Text("Remove signature?", style = EventDeskTypography.titleLarge, color = tokens.textPrimary) },
            text = {
                Text(
                    "Delete the saved ${signature.signerRole} signature by ${signature.signerName}?",
                    style = EventDeskTypography.bodyMedium,
                    color = tokens.textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = tokens.goldText)
                }
            }
        )
    }
}

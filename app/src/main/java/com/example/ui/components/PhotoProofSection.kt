package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.core.database.proof.ProofPhase
import com.example.core.database.proof.ProofPhotoEntity
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PROOF_TIME_FMT = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

private fun formatProofTime(epochMs: Long): String = runCatching {
    PROOF_TIME_FMT.format(Date(epochMs))
}.getOrDefault("")

private fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_tmp").apply { mkdirs() }
    val file = File(dir, "proof_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/**
 * Reusable Before / After Photo Proof card with runtime camera permission handling,
 * zero-permission Gallery Photo Picker, thumbnail strips, and full-screen zoomable preview.
 */
@Composable
fun PhotoProofSection(
    title: String = "Visual Photo Proof",
    beforeLabel: String = "Before (Dispatch / In)",
    afterLabel: String = "After (Return / Done)",
    photos: List<ProofPhotoEntity>,
    onPhotoCaptured: (uri: Uri, phase: String) -> Unit,
    onDeletePhoto: (ProofPhotoEntity) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var pendingPhase by remember { mutableStateOf(ProofPhase.BEFORE) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewPhoto by remember { mutableStateOf<ProofPhotoEntity?>(null) }

    val beforePhotos = remember(photos) { photos.filter { it.phase == ProofPhase.BEFORE } }
    val afterPhotos = remember(photos) { photos.filter { it.phase == ProofPhase.AFTER } }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            onPhotoCaptured(captured, pendingPhase)
        }
        pendingCameraUri = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoCaptured(uri, pendingPhase)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val uri = createTempCameraUri(context)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }.onFailure {
                onToast("Could not open camera. Try Gallery instead.")
            }
        } else {
            onToast("Camera permission denied. Use Gallery to attach proof photo.")
        }
    }

    fun launchCamera(phase: String) {
        pendingPhase = phase
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            runCatching {
                val uri = createTempCameraUri(context)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }.onFailure {
                onToast("Could not open camera. Try Gallery instead.")
            }
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery(phase: String) {
        pendingPhase = phase
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    GlassCard(
        cornerRadius = 18.dp,
        goldBorder = false,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
            }
            Text("${photos.size} saved", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
        }

        Spacer(Modifier.height(10.dp))

        ProofPhaseRow(
            label = beforeLabel,
            accent = StatusAmber,
            photos = beforePhotos,
            testTagPrefix = "proof_before",
            onTakePhoto = { launchCamera(ProofPhase.BEFORE) },
            onPickGallery = { launchGallery(ProofPhase.BEFORE) },
            onPreview = { previewPhoto = it }
        )

        Spacer(Modifier.height(12.dp))

        ProofPhaseRow(
            label = afterLabel,
            accent = StatusEmerald,
            photos = afterPhotos,
            testTagPrefix = "proof_after",
            onTakePhoto = { launchCamera(ProofPhase.AFTER) },
            onPickGallery = { launchGallery(ProofPhase.AFTER) },
            onPreview = { previewPhoto = it }
        )
    }

    previewPhoto?.let { photo ->
        ZoomableProofPhotoDialog(
            photo = photo,
            onDelete = {
                onDeletePhoto(photo)
                previewPhoto = null
            },
            onDismiss = { previewPhoto = null }
        )
    }
}

@Composable
private fun ProofPhaseRow(
    label: String,
    accent: Color,
    photos: List<ProofPhotoEntity>,
    testTagPrefix: String,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onPreview: (ProofPhotoEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$label (${photos.size})",
                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onTakePhoto,
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_camera_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Take $label photo", tint = accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Camera", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                    }
                }
                Surface(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.subtleBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_gallery_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pick $label from gallery", tint = tokens.textPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery", style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    }
                }
            }
        }

        if (photos.isEmpty()) {
            Text(
                text = "No photos yet",
                style = EventDeskTypography.labelSmall,
                color = tokens.textMuted
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(photos, key = { it.id }) { photo ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        color = tokens.chipFill,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPreview(photo) }
                    ) {
                        AsyncImage(
                            model = File(photo.imagePath),
                            contentDescription = "${photo.phase} proof photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableProofPhotoDialog(
    photo: ProofPhotoEntity,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1f) offset + panChange else Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            AsyncImage(
                model = File(photo.imagePath),
                contentDescription = "Full-screen ${photo.phase} proof photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .transformable(state = transformState)
            )

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (photo.phase == ProofPhase.BEFORE) StatusAmber.copy(alpha = 0.85f) else StatusEmerald.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = photo.phase,
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0B0F1A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete photo", tint = StatusCrimson)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }

            // Bottom metadata overlay
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!photo.caption.isNullOrBlank()) {
                        Text(photo.caption, style = EventDeskTypography.titleMedium, color = Color.White)
                    }
                    Text(
                        text = "Captured by ${photo.capturedBy.ifBlank { "Staff" }} • ${formatProofTime(photo.capturedAt)}",
                        style = EventDeskTypography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "Pinch to zoom • Drag to pan",
                        style = EventDeskTypography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = tokens.bgBottom,
            title = { Text("Delete proof photo?", style = EventDeskTypography.titleLarge, color = tokens.textPrimary) },
            text = { Text("Remove this ${photo.phase.lowercase()} photo from the audit proof record?", style = EventDeskTypography.bodyMedium, color = tokens.textMuted) },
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

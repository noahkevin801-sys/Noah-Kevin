package com.allstarz.app.ui.studio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.allstarz.app.core.design.AssetOrUriImage
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import java.io.File

private fun copyUriToInternalCover(context: Context, sourceUri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "covers").apply { mkdirs() }
        val dst = File(dir, "cov_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            dst.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        Uri.fromFile(dst).toString()
    }.getOrNull()
}

private fun createTempCameraCoverUri(context: Context): Pair<Uri, File> {
    val dir = File(context.filesDir, "covers").apply { mkdirs() }
    val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return uri to file
}

@Composable
fun StudioCoverArtwork(
    coverUri: String,
    coverColorHex: String,
    title: String,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 18
) {
    val baseColor = parseHexColor(coverColorHex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(
                Brush.linearGradient(
                    listOf(baseColor, baseColor.copy(alpha = 0.65f), Color(0xFF0F172A))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(cornerRadiusDp.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (coverUri.isNotBlank()) {
            AssetOrUriImage(
                pathOrUri = coverUri,
                contentDescription = title,
                fallbackInitials = title.ifBlank { "♪" },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = title.trim().take(2).ifBlank { "♪" }.uppercase(),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/**
 * Native Gallery + Camera + Color picker dialog for Single and Project covers.
 */
@Composable
fun StudioCoverSourceDialog(
    currentColorHex: String,
    hasImage: Boolean,
    onSelectImageUri: (String) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onClearImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = copyUriToInternalCover(context, uri) ?: uri.toString()
            onSelectImageUri(saved)
            onDismiss()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCameraFile
        if (ok && file != null && file.exists()) {
            onSelectImageUri(Uri.fromFile(file).toString())
            onDismiss()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (uri, file) = createTempCameraCoverUri(context)
            pendingCameraUri = uri
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pochette du projet",
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Importe depuis ta galerie, prends une photo ou choisis un thème couleur.",
                                color = p.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.glassSubtleBg)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("close", p.textPrimary, size = 15.dp)
                        }
                    }

                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        priority = true,
                        onClick = { galleryLauncher.launch("image/*") },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StarzIcon("upload", p.accentSky, size = 20.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Importer depuis la Galerie", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Sélectionner une image sur ton appareil", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }

                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val (uri, file) = createTempCameraCoverUri(context)
                                pendingCameraUri = uri
                                pendingCameraFile = file
                                cameraLauncher.launch(uri)
                            } else {
                                permLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StarzIcon("camera", p.accentPrimary, size = 20.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prendre une photo (Caméra)", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Capturer une pochette instantanément", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }

                    if (hasImage) {
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            onClick = {
                                onClearImage()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = "Supprimer la photo et revenir à la couleur",
                                color = Color(0xFFF87171),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text("Couleur de pochette", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioData.COVER_PALETTES.forEach { hex ->
                            val selected = currentColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable {
                                        onSelectColorHex(hex)
                                        onDismiss()
                                    }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(2.dp))
                }
            }
        }
    }
}

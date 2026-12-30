package com.allstarz.app.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor
import java.io.File

/**
 * Full Native Snap Starz App powered by Android CameraX:
 * - Real live PreviewView (front / back lens switch)
 * - Flash cycle (AUTO / ON / OFF)
 * - Real photo capture to app cache + gallery fallback (GetContent)
 * - Live filter overlays, stickers, captions & Discover stories with generated Canvas art.
 */
@Composable
fun SnapStarzApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPostSnap: (caption: String, filterId: String, sticker: String, mediaUri: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFFACC15)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activeTab by remember { mutableStateOf("camera") }
    var caption by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("neon") }
    var sticker by remember { mutableStateOf("🔥") }
    var pickedUri by remember { mutableStateOf("") }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var captureStatus by remember { mutableStateOf("") }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedUri = uri.toString()
            captureStatus = "Image importée depuis la galerie"
        }
    }

    val tabs = listOf(
        AppTabItem("camera", "Caméra", "camera"),
        AppTabItem("stories", "Stories", "sparkles"),
        AppTabItem("messages", "Snaps", "chat"),
        AppTabItem("profile", "Profil", "user")
    )

    val filterTint = when (filter) {
        "bw" -> Color(0x66475569)
        "vintage" -> Color(0x55B45309)
        "neon" -> Color(0x447C3AED)
        "warm" -> Color(0x44EA580C)
        "cool" -> Color(0x440284C7)
        else -> Color.Transparent
    }

    val fallbackBrush = when (filter) {
        "bw" -> Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A)))
        "vintage" -> Brush.verticalGradient(listOf(Color(0xFF92400E), Color(0xFF292524)))
        "neon" -> Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF0EA5E9)))
        "warm" -> Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFF7C2D12)))
        "cool" -> Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF1E1B4B)))
        else -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090D16)))
    }

    val flashLabel = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> "ON"
        ImageCapture.FLASH_MODE_OFF -> "OFF"
        else -> "AUTO"
    }

    StarzAppChrome(
        title = "Snap Starz",
        subtitle = "${gameState.snapStories.size} story(s) · CameraX natif & Galerie",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack,
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                "camera" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(fallbackBrush)
                    ) {
                        if (hasCameraPerm && pickedUri.isBlank()) {
                            CameraXPreviewBox(
                                useFrontCamera = useFrontCamera,
                                flashMode = flashMode,
                                lifecycleOwner = lifecycleOwner,
                                onImageCaptureReady = { cap -> imageCaptureRef = cap },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (pickedUri.isNotBlank()) {
                            StarzGeneratedArtwork(
                                seed = pickedUri,
                                title = "Snap importé",
                                subtitle = filter.uppercase(),
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = "#FACC15",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Live filter tint overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(filterTint)
                        )

                        // Top CameraX controls (Flash + Flip)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.54f))
                                    .clickable {
                                        flashMode = when (flashMode) {
                                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                            else -> ImageCapture.FLASH_MODE_AUTO
                                        }
                                        imageCaptureRef?.flashMode = flashMode
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StarzIcon("flash", if (flashMode == ImageCapture.FLASH_MODE_ON) accent else Color.White, size = 14.dp)
                                Text(flashLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.54f))
                                    .clickable { useFrontCamera = !useFrontCamera },
                                contentAlignment = Alignment.Center
                            ) {
                                StarzIcon("flip_camera", Color.White, size = 16.dp)
                            }
                        }

                        // Sticker overlay
                        Text(
                            text = sticker,
                            fontSize = 36.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 18.dp)
                        )

                        // Bottom action bar: Shutter + Gallery + Permission prompt
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .clickable { galleryLauncher.launch("image/*") }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Galerie", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            if (hasCameraPerm) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .border(4.dp, Color.White, CircleShape)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .clickable {
                                            val cap = imageCaptureRef
                                            if (cap != null) {
                                                val photoFile = File(context.cacheDir, "snap_${System.currentTimeMillis()}.jpg")
                                                val opts = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                                                cap.takePicture(
                                                    opts,
                                                    ContextCompat.getMainExecutor(context),
                                                    object : ImageCapture.OnImageSavedCallback {
                                                        override fun onImageSaved(out: ImageCapture.OutputFileResults) {
                                                            pickedUri = Uri.fromFile(photoFile).toString()
                                                            captureStatus = "Photo CameraX capturée !"
                                                        }
                                                        override fun onError(exc: ImageCaptureException) {
                                                            captureStatus = "Capture indisponible (${exc.imageCaptureError}) · réessaie ou utilise la galerie."
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(accent)
                                        .clickable { camPermLauncher.launch(Manifest.permission.CAMERA) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text("Activer Caméra", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(if (useFrontCamera) "AV" else "AR", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    if (captureStatus.isNotBlank()) {
                        Text(captureStatus, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("none", "bw", "vintage", "neon", "warm", "cool").forEach { f ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = filter == f,
                                onClick = { filter = f },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(f.uppercase(), color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("🔥", "🎤", "💿", "✨", "👑", "🎧", "🏆", "💜").forEach { st ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (sticker == st) accent.copy(alpha = 0.4f) else p.glassSubtleBg)
                                    .clickable { sticker = st },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(st, fontSize = 16.sp)
                            }
                        }
                    }

                    LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                        BasicTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            singleLine = true,
                            textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(accent),
                            decorationBox = { inner ->
                                if (caption.isEmpty()) Text("Légende de ta story…", color = p.textMuted, fontSize = 12.sp)
                                inner()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent)
                            .clickable {
                                onPostSnap(caption.ifBlank { "Backstage studio !" }, filter, sticker, pickedUri)
                                caption = ""
                                pickedUri = ""
                                captureStatus = ""
                                activeTab = "stories"
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Publier le Snap", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                "stories" -> {
                    Text("Tes stories", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    if (gameState.snapStories.isEmpty()) {
                        StarzEmptyState("sparkles", "Aucune story publiée", "Capture ton premier moment depuis l'onglet Caméra.", accent)
                    } else {
                        gameState.snapStories.forEach { st ->
                            LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StarzGeneratedArtwork(
                                        seed = st.id,
                                        title = st.sticker,
                                        subtitle = st.filterId,
                                        kind = ArtworkKind.BACKSTAGE,
                                        accentHex = st.accentHex,
                                        widthPx = 180,
                                        heightPx = 180,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st.sticker}  ${st.caption}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Text("${st.views} vues · Filtre ${st.filterId.uppercase()}", color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }
                    Text("Discover", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    catalogs.appsCatalog.snapDiscover.forEach { d ->
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzGeneratedArtwork(
                                    seed = d.title,
                                    title = d.tag,
                                    subtitle = d.channel,
                                    kind = ArtworkKind.THUMBNAIL,
                                    accentHex = d.color,
                                    widthPx = 220,
                                    heightPx = 160,
                                    modifier = Modifier
                                        .size(width = 74.dp, height = 50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column {
                                    Text("${d.tag} · ${d.title}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${d.channel} · ${d.views} vues", color = parseHexColor(d.color, accent), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                "messages" -> {
                    Text("Contacts rapides", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    gameState.chatThreads.take(8).forEach { th ->
                        LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzGeneratedAvatar(th.contactId, th.contactName, "#FACC15", 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(th.contactName, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${th.contactRole} · Flamme ${th.relationship}%", color = p.textMuted, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StarzGeneratedAvatar(gameState.artist.stageName, gameState.artist.stageName, gameState.avatar3d.neonAccentHex, 56.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(gameState.artist.stageName, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Snap Score : ${gameState.snapStories.sumOf { it.views } + gameState.artist.playerPostCount * 42}", color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Amis & contacts connectés : ${gameState.chatThreads.size}", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXPreviewBox(
    useFrontCamera: Boolean,
    flashMode: Int,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onImageCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(useFrontCamera, flashMode, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            runCatching {
                val provider = cameraProviderFuture.get()
                providerRef = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setFlashMode(flashMode)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                onImageCaptureReady(capture)
            }
        }, executor)

        onDispose {
            runCatching { providerRef?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

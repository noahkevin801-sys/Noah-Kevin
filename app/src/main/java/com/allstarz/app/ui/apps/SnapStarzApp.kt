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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor
import java.io.File

private data class SnapLensDef(
    val id: String,
    val label: String,
    val swatchHex: Long
)

private val SNAP_LENSES = listOf(
    SnapLensDef("none", "Normal", 0xFF334155),
    SnapLensDef("neon", "Néon", 0xFF8B5CF6),
    SnapLensDef("warm", "Sunset", 0xFFEA580C),
    SnapLensDef("cool", "Glacier", 0xFF0284C7),
    SnapLensDef("vintage", "Retro", 0xFFB45309),
    SnapLensDef("bw", "Noir", 0xFF475569)
)

/**
 * 100% Snapchat-faithful Snap Starz App powered by native Android CameraX:
 * - Launches directly into full-screen live CameraX viewfinder (no boxed chrome)
 * - Top transparent overlay: Back + Avatar profile pill + Gallery left; Flash + Flip + Stickers right
 * - Bottom camera shutter ring surrounded by circular Lens/Filter carousel + inline Caption & Snap Yellow publish
 * - Dark Snapchat bottom nav bar: Carte/Amis | Caméra (Yellow #FFFC00) | Stories/Discover (2-col grid).
 */
@Composable
fun SnapStarzApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPostSnap: (caption: String, filterId: String, sticker: String, mediaUri: String) -> Unit
) {
    val bgBlack = Color(0xFF000000)
    val surfaceDark = Color(0xFF141416)
    val snapYellow = Color(0xFFFFFC00)
    val snapBlue = Color(0xFF0FADFF)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activeTab by remember { mutableStateOf("camera") } // "friends" | "camera" | "stories"
    var profileOverlayOpen by remember { mutableStateOf(false) }
    var stickerTrayOpen by remember { mutableStateOf(false) }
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
            captureStatus = "Photo importée"
        }
    }

    val filterTint = when (filter) {
        "bw" -> Color(0x66475569)
        "vintage" -> Color(0x55B45309)
        "neon" -> Color(0x447C3AED)
        "warm" -> Color(0x44EA580C)
        "cool" -> Color(0x440284C7)
        else -> Color.Transparent
    }

    val fallbackBrush = when (filter) {
        "bw" -> Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF090D16)))
        "vintage" -> Brush.verticalGradient(listOf(Color(0xFF78350F), Color(0xFF1C1917)))
        "neon" -> Brush.verticalGradient(listOf(Color(0xFF6D28D9), Color(0xFF0284C7)))
        "warm" -> Brush.verticalGradient(listOf(Color(0xFFC2410C), Color(0xFF431407)))
        "cool" -> Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF1E1B4B)))
        else -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090D16)))
    }

    val flashLabel = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> "ON"
        ImageCapture.FLASH_MODE_OFF -> "OFF"
        else -> "AUTO"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBlack)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Main viewport above Snapchat bottom bar
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                "camera" -> {
                    // Full-screen rounded top viewfinder like real Snapchat
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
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
                                title = "Snap prêt",
                                subtitle = filter.uppercase(),
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = "#FFFC00",
                                widthPx = 540,
                                heightPx = 920,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Live Lens tint
                        Box(modifier = Modifier.fillMaxSize().background(filterTint))

                        // Subtle vignette scrim top & bottom for icon legibility
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Black.copy(alpha = 0.45f),
                                            0.2f to Color.Transparent,
                                            0.65f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )

                        // Top transparent Snapchat HUD
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            // Left: Back + Avatar + Search/Gallery
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .clickable(onClick = onBack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("back", Color.White, size = 18.dp, strokeWidthDp = 2.3f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .border(1.5.dp, snapYellow, CircleShape)
                                        .clickable { profileOverlayOpen = !profileOverlayOpen },
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzGeneratedAvatar(
                                        seed = gameState.playerId,
                                        name = gameState.artist.stageName,
                                        accentHex = gameState.avatar3d.neonAccentHex,
                                        sizeDp = 34.dp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .clickable { galleryLauncher.launch("image/*") }
                                        .padding(horizontal = 11.dp, vertical = 9.dp)
                                ) {
                                    Text("Galerie", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Right floating Snapchat side pill (Flip, Flash, Stickers)
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.42f))
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StarzIcon(
                                    "flip_camera",
                                    Color.White,
                                    size = 20.dp,
                                    modifier = Modifier.clickable { useFrontCamera = !useFrontCamera }
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        flashMode = when (flashMode) {
                                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                            else -> ImageCapture.FLASH_MODE_AUTO
                                        }
                                        imageCaptureRef?.flashMode = flashMode
                                    }
                                ) {
                                    StarzIcon(
                                        "flash",
                                        if (flashMode == ImageCapture.FLASH_MODE_ON) snapYellow else Color.White,
                                        size = 19.dp
                                    )
                                    Text(flashLabel, color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                }
                                StarzIcon(
                                    "sparkles",
                                    if (stickerTrayOpen) snapYellow else Color.White,
                                    size = 19.dp,
                                    modifier = Modifier.clickable { stickerTrayOpen = !stickerTrayOpen }
                                )
                            }
                        }

                        // Centered Sticker & Permission CTA if needed
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = sticker, fontSize = 44.sp)
                            if (!hasCameraPerm && pickedUri.isBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(snapYellow)
                                        .clickable { camPermLauncher.launch(Manifest.permission.CAMERA) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text("Activer la caméra", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        // Bottom Viewfinder Overlay: Sticker Tray + Caption + Circular Lens Carousel + Big Shutter Ring
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (captureStatus.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(captureStatus, color = snapYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (stickerTrayOpen) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.58f))
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("🔥", "🎤", "💿", "✨", "👑", "🎧", "🏆", "💜").forEach { st ->
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (sticker == st) snapYellow.copy(alpha = 0.35f) else Color.Transparent)
                                                .clickable { sticker = st; stickerTrayOpen = false },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(st, fontSize = 18.sp)
                                        }
                                    }
                                }
                            }

                            // Inline Caption strip + Instant Snap Publish button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.58f))
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    BasicTextField(
                                        value = caption,
                                        onValueChange = { caption = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                        cursorBrush = SolidColor(snapYellow),
                                        decorationBox = { inner ->
                                            if (caption.isEmpty()) Text("Ajouter une légende…", color = Color.White.copy(alpha = 0.7f), fontSize = 12.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(snapYellow)
                                        .clickable {
                                            onPostSnap(caption.ifBlank { "Backstage studio !" }, filter, sticker, pickedUri)
                                            caption = ""
                                            pickedUri = ""
                                            captureStatus = ""
                                            activeTab = "stories"
                                        }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text("Publier", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                        StarzIcon("send", Color.Black, size = 13.dp)
                                    }
                                }
                            }

                            // Snapchat Circular Shutter + Surrounding Lens Bubbles
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SNAP_LENSES.take(3).forEach { lens ->
                                    val selected = filter == lens.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { filter = lens.id }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 46.dp else 40.dp)
                                                .clip(CircleShape)
                                                .background(Color(lens.swatchHex).copy(alpha = 0.85f))
                                                .border(if (selected) 2.5.dp else 1.5.dp, if (selected) snapYellow else Color.White.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                lens.label.take(2).uppercase(),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                // Iconic Central Large Snapchat Shutter Ring
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .border(5.dp, Color.White, CircleShape)
                                        .padding(7.dp)
                                        .clip(CircleShape)
                                        .background(if (hasCameraPerm) Color.White.copy(alpha = 0.16f) else snapYellow.copy(alpha = 0.25f))
                                        .clickable {
                                            if (!hasCameraPerm) {
                                                camPermLauncher.launch(Manifest.permission.CAMERA)
                                            } else {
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
                                                                captureStatus = "Snap capturé !"
                                                            }
                                                            override fun onError(exc: ImageCaptureException) {
                                                                captureStatus = "Capture indisponible (${exc.imageCaptureError}) · utilise la galerie."
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                )

                                SNAP_LENSES.drop(3).forEach { lens ->
                                    val selected = filter == lens.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { filter = lens.id }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 46.dp else 40.dp)
                                                .clip(CircleShape)
                                                .background(Color(lens.swatchHex).copy(alpha = 0.85f))
                                                .border(if (selected) 2.5.dp else 1.5.dp, if (selected) snapYellow else Color.White.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                lens.label.take(2).uppercase(),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional Profile Quick Sheet when Avatar tapped
                        if (profileOverlayOpen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .clickable { profileOverlayOpen = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color(0xFF18181B))
                                        .clickable {}
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(snapYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzGeneratedAvatar(
                                            gameState.artist.stageName,
                                            gameState.artist.stageName,
                                            gameState.avatar3d.neonAccentHex,
                                            54.dp
                                        )
                                    }
                                    Text(gameState.artist.stageName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                    val snapScore = gameState.snapStories.sumOf { it.views } + gameState.artist.playerPostCount * 42
                                    Text("Score Snap : $snapScore", color = snapYellow, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Text("Amis connectés : ${gameState.chatThreads.size} · ${gameState.snapStories.size} story(s)", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFF27272A))
                                            .clickable { profileOverlayOpen = false }
                                            .padding(horizontal = 20.dp, vertical = 8.dp)
                                    ) {
                                        Text("Fermer", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                "friends" -> {
                    // Snapchat Friends / Snap Map & Streaks Screen
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgBlack)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                                StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, gameState.avatar3d.neonAccentHex, 32.dp)
                                Text("Carte & Amis", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(surfaceDark)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(gameState.artistLocation, color = snapYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Compact Snap Map Spotlight Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .height(130.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            StarzGeneratedArtwork(
                                seed = "snapmap_${gameState.artistLocation}",
                                title = "Snap Map • ${gameState.artistLocation}",
                                subtitle = "${gameState.chatThreads.size} amis à proximité",
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = "#0FADFF",
                                secondaryHex = "#0F172A",
                                widthPx = 600,
                                heightPx = 240,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StarzIcon("map_pin", snapYellow, size = 16.dp)
                                Text("${gameState.artist.stageName} • En direct", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            gameState.chatThreads.forEachIndexed { idx, th ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeTab = "camera" }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StarzGeneratedAvatar(th.contactId, th.contactName, "#FFFC00", 44.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(th.contactName, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(if (idx % 2 == 0) snapBlue else Color(0xFFF43F5E))
                                            )
                                            Text(
                                                if (idx % 2 == 0) "Nouveau Snap • ${th.contactRole}" else "Reçu • ${th.contactRole}",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                    Text("🔥 ${th.relationship}", color = snapYellow, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    StarzIcon("camera", Color(0xFF9CA3AF), size = 19.dp)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF1F1F23)))
                            }
                        }
                    }
                }

                else -> {
                    // Authentic Snapchat Stories & 2-column Discover Grid
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgBlack)
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                                Text("Stories & Discover", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(snapYellow)
                                    .clickable { activeTab = "camera" }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("+ Ma Story", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        // Amis / Mes Stories horizontales
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Abonnements",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                            if (gameState.snapStories.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(surfaceDark)
                                        .clickable { activeTab = "camera" }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StarzIcon("camera", snapYellow, size = 22.dp)
                                    Column {
                                        Text("Aucune story publiée", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("Prends une photo avec CameraX pour lancer ta story.", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    gameState.snapStories.forEach { st ->
                                        Box(
                                            modifier = Modifier
                                                .size(width = 104.dp, height = 160.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(1.5.dp, Color(0xFFA855F7), RoundedCornerShape(14.dp))
                                        ) {
                                            StarzGeneratedArtwork(
                                                seed = st.id,
                                                title = st.sticker,
                                                subtitle = st.filterId,
                                                kind = ArtworkKind.BACKSTAGE,
                                                accentHex = st.accentHex,
                                                widthPx = 220,
                                                heightPx = 320,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text("${st.sticker} ${st.caption}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Text("${st.views} vues", color = snapYellow, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2-Column Discover Editorial Grid
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Discover", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            catalogs.appsCatalog.snapDiscover.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { d ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.68f)
                                                .clip(RoundedCornerShape(14.dp))
                                        ) {
                                            StarzGeneratedArtwork(
                                                seed = d.title,
                                                title = d.tag,
                                                subtitle = d.channel,
                                                kind = ArtworkKind.THUMBNAIL,
                                                accentHex = d.color,
                                                widthPx = 260,
                                                heightPx = 380,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    d.channel.uppercase(),
                                                    color = parseHexColor(d.color, snapYellow),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    d.title,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text("${d.tag} · ${d.views} vues", color = Color(0xFFD4D4D8), fontSize = 10.sp)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Authentic Dark Snapchat Bottom Navigation Bar (#000000)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBlack)
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "friends" }
            ) {
                StarzIcon("map_pin", if (activeTab == "friends") Color(0xFF22C55E) else Color(0xFF9CA3AF), size = 21.dp)
                Text(
                    "Carte & Amis",
                    color = if (activeTab == "friends") Color.White else Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    fontWeight = if (activeTab == "friends") FontWeight.Bold else FontWeight.Medium
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "camera" }
            ) {
                StarzIcon("camera", if (activeTab == "camera") snapYellow else Color(0xFF9CA3AF), size = 22.dp)
                Text(
                    "Caméra",
                    color = if (activeTab == "camera") snapYellow else Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    fontWeight = if (activeTab == "camera") FontWeight.Bold else FontWeight.Medium
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "stories" }
            ) {
                StarzIcon("sparkles", if (activeTab == "stories") Color(0xFFA855F7) else Color(0xFF9CA3AF), size = 21.dp)
                Text(
                    "Stories",
                    color = if (activeTab == "stories") Color.White else Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    fontWeight = if (activeTab == "stories") FontWeight.Bold else FontWeight.Medium
                )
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

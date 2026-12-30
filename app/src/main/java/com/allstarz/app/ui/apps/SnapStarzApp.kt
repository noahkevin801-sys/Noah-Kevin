package com.allstarz.app.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native Snap Starz App:
 * Caméra (vrai runtime permission Android CAMERA + sélecteur galerie fallback) | Stories | Messages | Profil.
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
    var activeTab by remember { mutableStateOf("camera") }
    var caption by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("neon") }
    var sticker by remember { mutableStateOf("🔥") }
    var pickedUri by remember { mutableStateOf("") }
    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pickedUri = uri.toString()
    }

    val tabs = listOf(
        AppTabItem("camera", "Caméra", "camera"),
        AppTabItem("stories", "Stories", "sparkles"),
        AppTabItem("messages", "Snaps", "chat"),
        AppTabItem("profile", "Profil", "user")
    )

    val filterBrush = when (filter) {
        "bw" -> Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A)))
        "vintage" -> Brush.verticalGradient(listOf(Color(0xFF92400E), Color(0xFF292524)))
        "neon" -> Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF0EA5E9)))
        "warm" -> Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFF7C2D12)))
        "cool" -> Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF1E1B4B)))
        else -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090D16)))
    }

    StarzAppChrome(
        title = "Snap Starz",
        subtitle = "${gameState.snapStories.size} story(s) · Caméra native & Galerie",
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
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(filterBrush)
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(sticker, fontSize = 36.sp)
                            Text(
                                text = when {
                                    pickedUri.isNotBlank() -> "Média importé depuis la galerie"
                                    hasCameraPerm -> "Caméra autorisée · Filtre ${filter.uppercase()}"
                                    else -> "Autorise la caméra ou importe un média"
                                },
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!hasCameraPerm) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(accent)
                                        .clickable { camPermLauncher.launch(Manifest.permission.CAMERA) }
                                        .padding(horizontal = 13.dp, vertical = 7.dp)
                                ) {
                                    Text("Autoriser Caméra", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .clickable { galleryLauncher.launch("image/*") }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text("Importer Galerie", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
                            LiquidGlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                                Text("${st.sticker}  ${st.caption} · ${st.views} vues (${st.filterId})", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("Discover", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    catalogs.appsCatalog.snapDiscover.forEach { d ->
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Column {
                                Text("${d.tag} · ${d.title}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${d.channel} · ${d.views} vues", color = parseHexColor(d.color, accent), fontSize = 11.sp)
                            }
                        }
                    }
                }

                "messages" -> {
                    Text("Contacts rapides", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    gameState.chatThreads.take(8).forEach { th ->
                        LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InitialsAvatar(th.contactName, accent, 38)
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
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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

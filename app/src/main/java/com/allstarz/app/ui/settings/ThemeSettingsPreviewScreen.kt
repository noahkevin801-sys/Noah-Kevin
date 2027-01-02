package com.allstarz.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.AllStarzColorTheme
import com.allstarz.app.core.design.AllStarzUiStyle
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.DramaCatalog
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.i18n.StarzLocaleCatalog
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.Avatar3dConfig
import com.allstarz.app.core.model.DifficultyLevel
import com.allstarz.app.core.model.GraphicsSettingsState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.lot1.Lot1UiState
import com.allstarz.app.ui.profile3d.AllStarzAvatar3dView
import com.allstarz.app.ui.profile3d.AllStarzTrophy3dView
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Complete ALL STARZ 2.1.3 Native Profil & Paramètres Screen:
 * - Interactive 3D Avatar (OpenGL ES) w/ 5 Outfits, 6 Hairstyles, 5 Accessories, Skin & Neon, 3 Animations
 * - Rotating 3D Certification Trophy (Bronze 25K / Argent 50K / Or 100K / Platine 500K / Diamant 2M)
 * - Carte de carrière (Rang 1–8 + progression, Notoriété /100, Auditeurs/mois, Fans)
 * - Palmarès & Certifications
 * - Réputation médiatique & AllDrama (Jauge /100, Attaché de Presse, 7 trophées déblocables)
 * - Moteur Graphique & Performance (Performance / Balanced / Advanced + toggles + Low/Med/High)
 * - Langue & Région (10 langues avec aperçu dynamique dates, nombres, devises)
 * - Identité de l’Artiste (5 avatars prédéfinis + Nom de scène, Genre, Bio)
 * - Style d’interface, Mode sombre, 8 thèmes, Import JSON Web, Nouvelle carrière
 */
@Composable
fun ThemeSettingsPreviewScreen(
    state: Lot1UiState,
    gameState: AllStarzGameState = AllStarzGameState(),
    initialSectionTab: String = "profil",
    onSelectTheme: (AllStarzColorTheme) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectUiStyle: (AllStarzUiStyle) -> Unit,
    onResetCareer: () -> Unit,
    onImportLegacyJson: ((String) -> Unit)? = null,
    onUpdateAvatar3d: (Avatar3dConfig) -> Unit = {},
    onUpdateGraphics: (GraphicsSettingsState) -> Unit = {},
    onSelectLanguage: (String) -> Unit = {},
    onUpdateIdentity: (stageName: String, genreId: String, bio: String) -> Unit = { _, _, _ -> },
    onSelectAvatarPreset: (String) -> Unit = {},
    onHirePublicist: () -> Unit = {},
    onOpenDramaModal: () -> Unit = {},
    onSelectDifficulty: (DifficultyLevel) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var sectionTab by remember(initialSectionTab) { mutableStateOf(initialSectionTab) } // profil | carriere | systeme | apparence
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    var nameDraft by remember(gameState.artist.stageName) { mutableStateOf(gameState.artist.stageName) }
    var genreDraft by remember(gameState.artist.genreId) { mutableStateOf(gameState.artist.genreId) }
    var bioDraft by remember(gameState.socialBio) { mutableStateOf(gameState.socialBio) }

    val artist = gameState.artist
    val avatarCfg = gameState.avatar3d
    val gfx = gameState.graphicsSettings
    val totalStreams = artist.totalStreams.coerceAtLeast(gameState.songs.sumOf { it.totalStreams })

    val (certTier, certLabel, certColor) = when {
        totalStreams >= 2_000_000L -> Triple("diamond", "Diamant (2M+)", Color(0xFF67E8F9))
        totalStreams >= 500_000L -> Triple("platinum", "Platine (500K+)", Color(0xFFCBD5E1))
        totalStreams >= 100_000L -> Triple("gold", "Or (100K+)", Color(0xFFFACC15))
        totalStreams >= 50_000L -> Triple("silver", "Argent (50K+)", Color(0xFF94A3B8))
        totalStreams >= 25_000L -> Triple("bronze", "Bronze (25K+)", Color(0xFFD97706))
        else -> Triple("none", "En cours (→ Bronze 25K)", p.textMuted)
    }

    val rankThresholds = listOf(0, 12, 24, 38, 52, 66, 80, 92)
    val rankTitles = listOf(
        "Débutant Indé", "Révélation Locale", "Artiste Émergent", "Talent Confirmé",
        "Vedette Nationale", "Icône Pop", "Superstar Mondiale", "Légende All Starz"
    )
    val rankScore = ((artist.fame * 0.65) + (artist.hype * 0.20) + ((artist.concertsPlayed * 2).coerceAtMost(15))).toInt().coerceIn(0, 100)
    val rankIdx = rankThresholds.indexOfLast { rankScore >= it }.coerceIn(0, 7)
    val nextThreshold = rankThresholds.getOrElse(rankIdx + 1) { 100 }
    val curThreshold = rankThresholds[rankIdx]
    val rankProgress = if (rankIdx >= 7) 1f else ((rankScore - curThreshold).toFloat() / (nextThreshold - curThreshold).coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Profil & Paramètres",
                    color = p.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Avatar 3D, palmarès, moteur graphique, 10 langues et thèmes.",
                    color = p.textSecondary,
                    fontSize = 12.sp
                )
            }

            // Section selector pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "profil" to "Avatar 3D",
                    "carriere" to "Carrière",
                    "systeme" to "Moteur",
                    "apparence" to "Thèmes"
                ).forEach { (id, lbl) ->
                    LiquidGlassSubtleCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 999.dp,
                        priority = sectionTab == id,
                        onClick = { sectionTab = id },
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            when (sectionTab) {
                "profil" -> {
                    // Interactive 3D Avatar viewport
                    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF0A0D18))
                                    .border(1.dp, p.glassBorder, RoundedCornerShape(20.dp))
                            ) {
                                if (gfx.objects3dEnabled) {
                                    AllStarzAvatar3dView(
                                        config = avatarCfg,
                                        graphics = gfx,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StarzGeneratedAvatar(artist.stageName, artist.stageName, avatarCfg.neonAccentHex, 104.dp)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StarzIcon("cube", p.accentSky, size = 12.dp)
                                    Text("3D Temps Réel · Glisser 360°", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            // Animation pills: Idle / Scène / Victoire
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("idle" to "Idle", "stage" to "Scène", "victory" to "Victoire").forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 999.dp,
                                        priority = avatarCfg.animation == id,
                                        onClick = { onUpdateAvatar3d(avatarCfg.copy(animation = id)) },
                                        contentPadding = PaddingValues(vertical = 7.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }

                            // Outfits (5)
                            Text("Tenue de scène", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "streetwear_hoodie" to "Streetwear Hoodie",
                                    "gala_suit" to "Costume Gala",
                                    "metallic_stage" to "Scène Metallic",
                                    "cyber_night" to "Cyber Nuit",
                                    "varsity_retro" to "Varsity Rétro"
                                ).forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = avatarCfg.outfit == id,
                                        onClick = { onUpdateAvatar3d(avatarCfg.copy(outfit = id)) },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Hairstyles (6)
                            Text("Coiffure", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "taper" to "Dégradé Taper",
                                    "afro" to "Afro Sculpté",
                                    "locks" to "Locks / Tresses",
                                    "bob" to "Carré Studio",
                                    "mohawk" to "Crête Moderne",
                                    "bun" to "Chignon Scène"
                                ).forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = avatarCfg.hairstyle == id,
                                        onClick = { onUpdateAvatar3d(avatarCfg.copy(hairstyle = id)) },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Accessories (5 + none)
                            Text("Accessoire", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "none" to "Aucun",
                                    "sunglasses" to "Lunettes Noires",
                                    "gold_chain" to "Chaîne Or",
                                    "studio_headphones" to "Casque Studio",
                                    "cap" to "Casquette",
                                    "stage_mic" to "Micro Scène"
                                ).forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = avatarCfg.accessory == id,
                                        onClick = { onUpdateAvatar3d(avatarCfg.copy(accessory = id)) },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Skin Tone & Neon Accent
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Teint", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("#F1C27D", "#E0AC69", "#C68642", "#8D5524", "#5C3820").forEach { hex ->
                                            val sel = avatarCfg.skinToneHex.equals(hex, true)
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(hex))
                                                    .border(if (sel) 2.5.dp else 1.dp, Color.White.copy(alpha = if (sel) 1f else 0.3f), CircleShape)
                                                    .clickable { onUpdateAvatar3d(avatarCfg.copy(skinToneHex = hex)) }
                                            )
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                                    Text("Néon", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("#8B5CF6", "#38BDF8", "#EC4899", "#10B981", "#FACC15").forEach { hex ->
                                            val sel = avatarCfg.neonAccentHex.equals(hex, true)
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(hex))
                                                    .border(if (sel) 2.5.dp else 1.dp, Color.White.copy(alpha = if (sel) 1f else 0.3f), CircleShape)
                                                    .clickable { onUpdateAvatar3d(avatarCfg.copy(neonAccentHex = hex)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Identity & 5 Preset Avatars
                    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(15.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Identité de l’Artiste", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "pop" to "Lumière Studio",
                                    "urban" to "Ombre & Ambre",
                                    "electro" to "Prisme Verre",
                                    "rap" to "Booth Nocturne",
                                    "indie" to "Néon Urbain"
                                ).forEach { (id, lbl) ->
                                    val preset = Lot1Catalog.ARTIST_AVATARS.firstOrNull { it.id == id }
                                    val selected = preset != null && artist.avatarUrl == preset.assetPath
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable {
                                            if (preset != null) onSelectAvatarPreset(preset.assetPath)
                                        }
                                    ) {
                                        StarzGeneratedAvatar(
                                            seed = id,
                                            name = lbl,
                                            accentHex = when (id) {
                                                "pop" -> "#8B5CF6"
                                                "urban" -> "#F59E0B"
                                                "electro" -> "#0EA5E9"
                                                "rap" -> "#EC4899"
                                                else -> "#10B981"
                                            },
                                            sizeDp = 48.dp,
                                            borderColor = if (selected) p.accentPrimary else Color.White.copy(alpha = 0.25f)
                                        )
                                        Text(lbl.split(" ").first(), color = if (selected) p.accentPrimary else p.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                BasicTextField(
                                    value = nameDraft,
                                    onValueChange = { if (it.length <= 28) nameDraft = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(p.accentPrimary),
                                    decorationBox = { inner ->
                                        if (nameDraft.isEmpty()) Text("Nom de scène…", color = p.textMuted, fontSize = 12.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Lot1Catalog.GENRES.forEach { g ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = genreDraft == g.id,
                                        onClick = { genreDraft = g.id },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(g.name, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                BasicTextField(
                                    value = bioDraft,
                                    onValueChange = { if (it.length <= 160) bioDraft = it },
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp, lineHeight = 16.sp),
                                    cursorBrush = SolidColor(p.accentPrimary),
                                    decorationBox = { inner ->
                                        if (bioDraft.isEmpty()) Text("Biographie artiste…", color = p.textMuted, fontSize = 11.5.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.accentGradient)
                                    .clickable { onUpdateIdentity(nameDraft.trim(), genreDraft, bioDraft.trim()) }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Enregistrer l’identité", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                "carriere" -> {
                    // Rotating 3D Trophy Card
                    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Trophée 3D d’Objectif", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("$certLabel · ${Lot1Catalog.formatCompactNumber(totalStreams)} streams", color = certColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                StarzIcon("trophy", certColor, size = 22.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF0A0D18))
                                    .border(1.dp, certColor.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            ) {
                                if (gfx.objects3dEnabled) {
                                    AllStarzTrophy3dView(tier = certTier, modifier = Modifier.fillMaxSize())
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StarzIcon("trophy", certColor, size = 64.dp)
                                    }
                                }
                            }
                        }
                    }

                    // Carte de carrière (Rang 1–8)
                    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(15.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Rang ${rankIdx + 1}/8 · ${rankTitles[rankIdx]}", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Score de carrière : $rankScore/100", color = p.textMuted, fontSize = 11.sp)
                                }
                                Text("${(rankProgress * 100).toInt()}%", color = p.accentPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.statTrackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(rankProgress.coerceAtLeast(0.05f))
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentGradient)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 15.dp, contentPadding = PaddingValues(10.dp)) {
                                    Column {
                                        Text("${artist.fame}/100", color = p.accentAmber, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Notoriété", color = p.textMuted, fontSize = 10.sp)
                                    }
                                }
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 15.dp, contentPadding = PaddingValues(10.dp)) {
                                    Column {
                                        Text(Lot1Catalog.formatCompactNumber(artist.monthlyListeners), color = p.accentSky, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Auditeurs/mois", color = p.textMuted, fontSize = 10.sp)
                                    }
                                }
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 15.dp, contentPadding = PaddingValues(10.dp)) {
                                    Column {
                                        Text(Lot1Catalog.formatCompactNumber(artist.fans), color = p.accentEmerald, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Fans fidèles", color = p.textMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Palmarès & Certifications
                    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(15.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("Palmarès & Certifications", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            val thresholds = listOf(
                                Triple("Bronze", 25_000L, Color(0xFFD97706)),
                                Triple("Argent", 50_000L, Color(0xFFCBD5E1)),
                                Triple("Or", 100_000L, Color(0xFFFACC15)),
                                Triple("Platine", 500_000L, Color(0xFF93C5FD)),
                                Triple("Diamant", 2_000_000L, Color(0xFF67E8F9))
                            )
                            thresholds.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { (label, goal, col) ->
                                        val unlocked = totalStreams >= goal
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 15.dp,
                                            priority = unlocked,
                                            contentPadding = PaddingValues(11.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (unlocked) col.copy(alpha = 0.25f) else p.statTrackBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    StarzIcon(if (unlocked) "trophy" else "lock", if (unlocked) col else p.textMuted, size = 14.dp)
                                                }
                                                Column {
                                                    Text(label, color = if (unlocked) p.textPrimary else p.textMuted, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                                    Text(Lot1Catalog.formatCompactNumber(goal), color = if (unlocked) col else p.textMuted, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Réputation médiatique & AllDrama
                    val commProfile = DramaEngine.getCommManagerProfile(gameState)
                    val mediaRep = DramaEngine.getMediaReputation(gameState)
                    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(15.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Réputation médiatique & AllDrama", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Score médiatique : $mediaRep/100 · Crises résolues : ${gameState.dramaEngine.stats.totalCrises}", color = p.textMuted, fontSize = 11.sp)
                                }
                                Text(
                                    "Ouvrir",
                                    color = p.accentRose,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable { onOpenDramaModal() }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.statTrackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((mediaRep / 100f).coerceIn(0.05f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (mediaRep >= 60) p.accentEmerald else if (mediaRep >= 35) p.accentAmber else p.accentRose)
                                )
                            }

                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                onClick = { if (!commProfile.hired) onHirePublicist() },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (commProfile.hired) "Attaché de Presse actif" else "Recruter un Attaché de Presse", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(if (commProfile.hired) "${commProfile.level} · Protection sponsors & com’" else "2 500 € · Réduit l'impact des bad buzz & fakes", color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    Text(if (commProfile.hired) "ACTIF" else "2 500 €", color = if (commProfile.hired) p.accentEmerald else p.accentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Text("Trophées AllDrama (${gameState.dramaEngine.badges.size}/${DramaCatalog.DRAMA_BADGES.size})", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            DramaCatalog.DRAMA_BADGES.forEach { badge ->
                                val unlocked = badge.id in gameState.dramaEngine.badges
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, priority = unlocked, contentPadding = PaddingValues(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        StarzIcon(if (unlocked) "trophy" else "lock", if (unlocked) p.accentAmber else p.textMuted, size = 16.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(badge.label, color = if (unlocked) p.textPrimary else p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(badge.desc, color = p.textMuted, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "systeme" -> {
                    // Moteur Graphique & Performance
                    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Moteur Graphique & Performance", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("performance" to "Performance", "balanced" to "Balanced", "advanced" to "Advanced").forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 999.dp,
                                        priority = gfx.mode == id,
                                        onClick = {
                                            val updated = when (id) {
                                                "performance" -> gfx.copy(mode = id, advancedAnimations = false, depthEffects = false, shadows3d = false, textureQuality = "low")
                                                "advanced" -> gfx.copy(mode = id, objects3dEnabled = true, advancedAnimations = true, depthEffects = true, shadows3d = true, textureQuality = "high")
                                                else -> gfx.copy(mode = id, objects3dEnabled = true, advancedAnimations = true, depthEffects = true, shadows3d = true, textureQuality = "med")
                                            }
                                            onUpdateGraphics(updated)
                                        },
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }

                            @Composable
                            fun gfxSwitch(label: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(sub, color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = onChange,
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = p.accentPrimary)
                                    )
                                }
                            }

                            gfxSwitch("Objets & Avatars 3D", "Active OpenGL ES sur AllStage et Profil", gfx.objects3dEnabled) {
                                onUpdateGraphics(gfx.copy(objects3dEnabled = it))
                            }
                            gfxSwitch("Animations avancées", "Pulsations LED, mouvements Avatar & Trophée", gfx.advancedAnimations) {
                                onUpdateGraphics(gfx.copy(advancedAnimations = it))
                            }
                            gfxSwitch("Effets de profondeur", "Brouillard scénique & faisceaux volumétriques", gfx.depthEffects) {
                                onUpdateGraphics(gfx.copy(depthEffects = it))
                            }
                            gfxSwitch("Ombres 3D", "Éclairage directionnel contrasté sur scènes", gfx.shadows3d) {
                                onUpdateGraphics(gfx.copy(shadows3d = it))
                            }

                            Text("Qualité des textures", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("low" to "Low", "med" to "Med", "high" to "High").forEach { (id, lbl) ->
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 999.dp,
                                        priority = gfx.textureQuality == id,
                                        onClick = { onUpdateGraphics(gfx.copy(textureQuality = id)) },
                                        contentPadding = PaddingValues(vertical = 7.dp)
                                    ) {
                                        Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }

                    // Langue & Région (10 langues)
                    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Langue & Région (${StarzLocaleCatalog.LANGUAGES.size})", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            val activeLang = StarzLocaleCatalog.byCode(gameState.appLanguage)
                            LiquidGlassSubtleCard(cornerRadius = 15.dp, priority = true, contentPadding = PaddingValues(11.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Aperçu : ${activeLang.label} · ${activeLang.regionLabel}", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "Date : ${StarzLocaleCatalog.formatDatePreview(activeLang.code)}  |  Nb : ${StarzLocaleCatalog.formatNumberPreview(activeLang.code)}  |  ${StarzLocaleCatalog.formatCurrencyPreview(activeLang.code)}",
                                        color = p.accentSky,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            StarzLocaleCatalog.LANGUAGES.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    pair.forEach { lang ->
                                        val sel = gameState.appLanguage == lang.code
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 14.dp,
                                            priority = sel,
                                            onClick = { onSelectLanguage(lang.code) },
                                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                                        ) {
                                            Column {
                                                Text(lang.label, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                                Text(lang.currencyCode, color = p.textMuted, fontSize = 9.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Difficulté de simulation (changement dynamique sans réinitialisation)
                    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Difficulté de simulation", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(gameState.difficulty.shortBadge, color = p.accentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                "Modifiable à tout moment sans réinitialiser ta carrière, tes revenus ni tes contrats.",
                                color = p.textMuted,
                                fontSize = 11.sp
                            )
                            DifficultyLevel.entries.forEach { level ->
                                val selected = gameState.difficulty == level
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 15.dp,
                                    priority = selected,
                                    onClick = { onSelectDifficulty(level) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${level.label} · ${level.subtitle}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(level.description, color = p.textMuted, fontSize = 10.5.sp, lineHeight = 13.5.sp)
                                        }
                                        if (selected) {
                                            Text("ACTIF", color = p.accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Apparence : UI Style, Dark Mode, 8 Themes, Import JSON, Reset
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Style d’interface", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            AllStarzUiStyle.entries.forEach { style ->
                                val selected = state.uiStyle == style
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 18.dp,
                                    priority = selected,
                                    onClick = { onSelectUiStyle(style) },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${style.displayName} · ${style.badge}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(style.description, color = p.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
                                        }
                                        if (selected) {
                                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(p.accentPrimary), contentAlignment = Alignment.Center) {
                                                StarzIcon("check", Color.White, size = 14.dp, strokeWidthDp = 2.6f)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode sombre", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    if (state.uiStyle == AllStarzUiStyle.DARK_PREMIUM) "Toujours actif en mode Dark Premium" else "Bascule instantanée clair / sombre",
                                    color = p.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = state.darkMode || state.uiStyle == AllStarzUiStyle.DARK_PREMIUM,
                                enabled = state.uiStyle != AllStarzUiStyle.DARK_PREMIUM,
                                onCheckedChange = onToggleDarkMode,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = p.accentPrimary)
                            )
                        }
                    }

                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Thèmes de couleurs (8)", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            AllStarzColorTheme.entries.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { theme ->
                                        val selected = state.colorTheme == theme
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 18.dp,
                                            priority = selected,
                                            onClick = { onSelectTheme(theme) },
                                            contentPadding = PaddingValues(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Brush.linearGradient(listOf(theme.preview1, theme.preview2, theme.preview3)))
                                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(theme.displayName, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(theme.subtitle, color = p.textMuted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (onImportLegacyJson != null) {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 26.dp,
                            onClick = { showImportDialog = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Importer une sauvegarde Web (JSON)", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Migre automatiquement une sauvegarde all_starz_vanilla_save_v1 vers Room.", color = p.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
                                }
                                Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(p.accentPrimary.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                    StarzIcon(name = "upload", tint = p.accentPrimary, size = 16.dp, strokeWidthDp = 2.2f)
                                }
                            }
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onResetCareer),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            Text("Nouvelle carrière (réinitialiser l’onboarding)", color = p.accentRose, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog && onImportLegacyJson != null) {
        var validationError by remember { mutableStateOf<String?>(null) }

        Dialog(
            onDismissRequest = {
                showImportDialog = false
                validationError = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                LiquidGlassCard(
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                    cornerRadius = 28.dp,
                    highlighted = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Importer une sauvegarde Web", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Colle ici le contenu JSON exporté depuis l’ancienne version Web (clé all_starz_vanilla_save_v1).", color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 240.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(18.dp))
                                .padding(12.dp)
                        ) {
                            if (importJsonText.isEmpty()) Text("{\"artist\": { ... }}", color = p.textMuted, fontSize = 12.sp)
                            BasicTextField(
                                value = importJsonText,
                                onValueChange = { importJsonText = it; validationError = null },
                                textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp, lineHeight = 17.sp),
                                cursorBrush = SolidColor(p.accentPrimary),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 116.dp, max = 216.dp).verticalScroll(rememberScrollState())
                            )
                        }
                        validationError?.let { Text(it, color = p.accentRose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 999.dp,
                                onClick = { showImportDialog = false; validationError = null },
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    Text("Annuler", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.accentPrimary)
                                    .clickable {
                                        val trimmed = importJsonText.trim()
                                        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
                                            validationError = "Le JSON doit commencer par { et se terminer par }."
                                        } else {
                                            onImportLegacyJson(trimmed)
                                            importJsonText = ""
                                            validationError = null
                                            showImportDialog = false
                                        }
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Importer", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

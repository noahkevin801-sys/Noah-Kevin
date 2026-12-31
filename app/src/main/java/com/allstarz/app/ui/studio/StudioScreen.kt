package com.allstarz.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ProjectRecord
import com.allstarz.app.core.model.SongRecord

private enum class StudioSubView {
    DASHBOARD,
    CREATE_SINGLE,
    CREATE_ALBUM,
    WRITTEN_SINGLES,
    RECORDED_SINGLES,
    PROMO,
    COLLAB,
    UPGRADE_STUDIO,
    STATS,
    SINGLE_DETAIL,
    ALBUM_DETAIL
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF7C3AED)): Color {
    return runCatching {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

/**
 * Complete Studio Musical 2.1.3 Screen (100% Native Jetpack Compose).
 * - Floating `+` menu with exact 3 actions: `Écrire un single`, `Créer un projet`, `Collaboration`
 * - 3 tool buttons (`edit` Singles écrits, `mic` Enregistrés w/ badge, `megaphone` Promotion w/ badge)
 *   + dedicated `"Améliorer le Studio"` button
 * - Complete 4-step single wizard w/ Gallery/Camera cover picker, non-overlapping project wizard,
 *   5-tab Collaborations screen, and 2-chart Statistics dashboard.
 */
@Composable
fun StudioScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onImmersiveChange: (Boolean) -> Unit,
    onCreateSingle: (
        title: String,
        genreId: String,
        subGenres: List<String>,
        themes: List<String>,
        durationSec: Int,
        explicit: Boolean,
        isCollab: Boolean,
        featuringName: String,
        coverColorHex: String,
        releaseNow: Boolean,
        coverUri: String,
        isDissTrack: Boolean,
        lyrics: String,
        saveAsWritten: Boolean
    ) -> Unit,
    onRecordWrittenSingle: (String) -> Unit,
    onToggleReserveForAlbum: (String) -> Unit,
    onCreateAlbum: (
        title: String,
        trackIds: List<String>,
        coverColorHex: String,
        releaseNow: Boolean,
        format: String,
        concept: String,
        coverUri: String,
        scheduledDay: Int,
        platforms: List<String>,
        promoMethod: String,
        parentAlbumId: String
    ) -> Unit,
    onReleaseSingle: (songId: String, scheduledDay: Int, platforms: List<String>) -> Unit,
    onUpgradeMixMaster: (String, String) -> Unit,
    onShootVideo: (String) -> Unit,
    onLaunchPromo: (String, String) -> Unit,
    onPitchRadio: (stationId: String, songId: String) -> Unit,
    onSelectOrBuyStudio: (String) -> Unit,
    onBuyEquipment: (String) -> Unit,
    onSelectProducer: (String) -> Unit,
    onEnsureCollabsSeeded: () -> Unit,
    onSendCollab: (
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int,
        versesCount: Int,
        conditions: String,
        conceptNote: String
    ) -> Unit,
    onRespondCollab: (reqId: String, accept: Boolean, acceptCounter: Boolean) -> Unit,
    onConfirmCollab: (String) -> Unit,
    onCounterCollab: (reqId: String, fee: Long, revSplit: Int, rightsSplit: Int, verses: Int) -> Unit,
    onCancelCollab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var mainTab by remember { mutableStateOf("singles") } // "singles" | "albums"
    var subView by remember { mutableStateOf(StudioSubView.DASHBOARD) }
    var plusMenuOpen by remember { mutableStateOf(false) }

    var detailSongId by remember { mutableStateOf("") }
    var detailAlbumId by remember { mutableStateOf("") }
    var promoInitialSongId by remember { mutableStateOf("") }
    var statsInitialCat by remember { mutableStateOf("singles") }
    var statsInitialItemId by remember { mutableStateOf("") }
    var albumWizardInitFormat by remember { mutableStateOf("album") }
    var albumWizardParentId by remember { mutableStateOf("") }

    LaunchedEffect(subView) {
        onImmersiveChange(subView == StudioSubView.CREATE_SINGLE || subView == StudioSubView.CREATE_ALBUM)
    }

    val writtenCount = gameState.songs.count { it.status == "written" }
    val recordedCount = gameState.songs.count { !it.released && it.status != "written" }
    val releasedSingles = gameState.songs.filter { it.released }
    val standaloneReleasedSingles = releasedSingles.filter { it.projectId.isNullOrBlank() }
    val promoCount = releasedSingles.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgPage.copy(alpha = 0.2f))
    ) {
        when (subView) {
            StudioSubView.DASHBOARD -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp)
                            .padding(top = 12.dp, bottom = 104.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Row 1: [Singles | Albums]  [📊 Stats]  [+]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                    cornerRadius = 999.dp,
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        listOf("singles" to "Singles", "albums" to "Albums").forEach { (id, label) ->
                                            val active = mainTab == id
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (active) p.dockActiveBg else Color.Transparent)
                                                    .border(
                                                        width = if (active) 1.dp else 0.dp,
                                                        color = if (active) p.dockActiveBorder else Color.Transparent,
                                                        shape = RoundedCornerShape(999.dp)
                                                    )
                                                    .clickable {
                                                        plusMenuOpen = false
                                                        mainTab = id
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (active) p.textPrimary else p.textSecondary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Circular Stats Button
                                LiquidGlassCard(
                                    modifier = Modifier.size(54.dp),
                                    cornerRadius = 999.dp,
                                    onClick = {
                                        plusMenuOpen = false
                                        statsInitialCat = mainTab
                                        statsInitialItemId = ""
                                        subView = StudioSubView.STATS
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StarzIcon("chart", p.accentSky, size = 22.dp, strokeWidthDp = 2.1f)
                                    }
                                }

                                // Circular + Button (toggles exact 3-option floating menu)
                                LiquidGlassCard(
                                    modifier = Modifier.size(54.dp),
                                    cornerRadius = 999.dp,
                                    highlighted = true,
                                    onClick = { plusMenuOpen = !plusMenuOpen },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StarzIcon(
                                            name = if (plusMenuOpen) "close" else "plus",
                                            tint = p.textPrimary,
                                            size = 22.dp,
                                            strokeWidthDp = 2.5f
                                        )
                                    }
                                }
                            }

                            // Row 2: 3 tool buttons (Pencil ✏️, Mic 🎤 w/ badge, Megaphone 📣 w/ badge) + Dedicated "Améliorer le Studio" button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioToolBadgeButton(
                                    iconName = "edit",
                                    badgeCount = writtenCount,
                                    badgeColor = p.accentPrimary,
                                    onClick = {
                                        plusMenuOpen = false
                                        subView = StudioSubView.WRITTEN_SINGLES
                                    }
                                )
                                StudioToolBadgeButton(
                                    iconName = "mic",
                                    badgeCount = recordedCount,
                                    badgeColor = p.accentSky,
                                    onClick = {
                                        plusMenuOpen = false
                                        subView = StudioSubView.RECORDED_SINGLES
                                    }
                                )
                                StudioToolBadgeButton(
                                    iconName = "megaphone",
                                    badgeCount = promoCount,
                                    badgeColor = p.accentPrimary,
                                    onClick = {
                                        plusMenuOpen = false
                                        promoInitialSongId = ""
                                        subView = StudioSubView.PROMO
                                    }
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                // Dedicated button: "Améliorer le Studio"
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    priority = true,
                                    onClick = {
                                        plusMenuOpen = false
                                        subView = StudioSubView.UPGRADE_STUDIO
                                    },
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StarzIcon("sliders", p.accentSky, size = 14.dp, strokeWidthDp = 2.2f)
                                        Text(
                                            text = "Améliorer le Studio",
                                            color = p.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Main Catalog Body
                            val scrollState = rememberScrollState()
                            if (mainTab == "singles") {
                                if (standaloneReleasedSingles.isEmpty()) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Aucun single disponible",
                                                color = p.textSecondary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "Appuie sur + pour écrire un single, ou sur le micro pour publier un titre enregistré.",
                                                color = p.textMuted,
                                                fontSize = 12.5.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .verticalScroll(scrollState),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        standaloneReleasedSingles.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { song ->
                                                    SingleGridCard(
                                                        song = song,
                                                        modifier = Modifier.weight(1f),
                                                        onClick = {
                                                            detailSongId = song.id
                                                            subView = StudioSubView.SINGLE_DETAIL
                                                        }
                                                    )
                                                }
                                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (gameState.projects.isEmpty()) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Aucun album disponible",
                                                color = p.textSecondary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "Appuie sur + → « Créer un projet » pour assembler un Album, une Mixtape ou un Deluxe.",
                                                color = p.textMuted,
                                                fontSize = 12.5.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .verticalScroll(scrollState),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        gameState.projects.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { project ->
                                                    AlbumGridCard(
                                                        project = project,
                                                        modifier = Modifier.weight(1f),
                                                        onClick = {
                                                            detailAlbumId = project.id
                                                            subView = StudioSubView.ALBUM_DETAIL
                                                        }
                                                    )
                                                }
                                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating `+` Popover Menu with EXACT 3 options
                    if (plusMenuOpen) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(10f)
                                .background(Color.Black.copy(alpha = 0.28f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { plusMenuOpen = false }
                                )
                        ) {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .statusBarsPadding()
                                    .padding(top = 74.dp, end = 16.dp)
                                    .width(230.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {}
                                    ),
                                cornerRadius = 22.dp,
                                highlighted = true,
                                contentPadding = PaddingValues(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PlusMenuOptionRow(
                                        iconName = "edit",
                                        label = "Écrire un single",
                                        tint = p.accentPrimary
                                    ) {
                                        plusMenuOpen = false
                                        subView = StudioSubView.CREATE_SINGLE
                                    }
                                    PlusMenuOptionRow(
                                        iconName = "layers",
                                        label = "Créer un projet",
                                        tint = p.accentSky
                                    ) {
                                        plusMenuOpen = false
                                        albumWizardInitFormat = "album"
                                        albumWizardParentId = ""
                                        subView = StudioSubView.CREATE_ALBUM
                                    }
                                    PlusMenuOptionRow(
                                        iconName = "users",
                                        label = "Collaboration",
                                        tint = p.accentEmerald
                                    ) {
                                        plusMenuOpen = false
                                        subView = StudioSubView.COLLAB
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StudioSubView.CREATE_SINGLE -> CreateSingleWizard(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD },
                onComplete = { title, genreId, subGenres, themes, dur, exp, collab, feat, colorHex, relNow, covUri, diss, lyr, asWritten ->
                    onCreateSingle(title, genreId, subGenres, themes, dur, exp, collab, feat, colorHex, relNow, covUri, diss, lyr, asWritten)
                    subView = if (asWritten) StudioSubView.WRITTEN_SINGLES else StudioSubView.RECORDED_SINGLES
                }
            )

            StudioSubView.CREATE_ALBUM -> CreateAlbumWizard(
                gameState = gameState,
                initialFormat = albumWizardInitFormat,
                initialParentAlbumId = albumWizardParentId,
                onBack = { subView = StudioSubView.DASHBOARD },
                onComplete = { title, trackIds, colorHex, relNow, fmt, concept, covUri, schedDay, plats, promoM, parentId ->
                    onCreateAlbum(title, trackIds, colorHex, relNow, fmt, concept, covUri, schedDay, plats, promoM, parentId)
                    mainTab = "albums"
                    subView = StudioSubView.DASHBOARD
                }
            )

            StudioSubView.WRITTEN_SINGLES -> WrittenSinglesScreen(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD },
                onStartWriteSingle = { subView = StudioSubView.CREATE_SINGLE },
                onRecordWrittenSingle = onRecordWrittenSingle
            )

            StudioSubView.RECORDED_SINGLES -> RecordedSinglesScreen(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD },
                onReleaseSingle = { id, schedDay, plats ->
                    onReleaseSingle(id, schedDay, plats)
                    if (schedDay <= gameState.artist.dayOffset) {
                        mainTab = "singles"
                        subView = StudioSubView.DASHBOARD
                    }
                },
                onToggleReserveForAlbum = onToggleReserveForAlbum,
                onUpgradeMixMaster = onUpgradeMixMaster
            )

            StudioSubView.PROMO -> PromotionSinglesScreen(
                gameState = gameState,
                catalogs = catalogs,
                initialSongId = promoInitialSongId,
                onBack = { subView = StudioSubView.DASHBOARD },
                onShootVideo = onShootVideo,
                onLaunchPromo = onLaunchPromo,
                onPitchRadio = onPitchRadio
            )

            StudioSubView.COLLAB -> StudioCollaborationsScreen(
                gameState = gameState,
                onEnsureSeeded = onEnsureCollabsSeeded,
                onSendCollab = onSendCollab,
                onRespondCollab = onRespondCollab,
                onConfirmCollab = onConfirmCollab,
                onCounterCollab = onCounterCollab,
                onCancelCollab = onCancelCollab,
                onBack = { subView = StudioSubView.DASHBOARD }
            )

            StudioSubView.UPGRADE_STUDIO -> UpgradeStudioScreen(
                gameState = gameState,
                onSelectOrBuyStudio = onSelectOrBuyStudio,
                onBuyEquipment = onBuyEquipment,
                onSelectProducer = onSelectProducer,
                onBack = { subView = StudioSubView.DASHBOARD }
            )

            StudioSubView.STATS -> StudioStatsDashboard(
                gameState = gameState,
                initialCat = statsInitialCat,
                initialItemId = statsInitialItemId,
                onBack = { subView = StudioSubView.DASHBOARD }
            )

            StudioSubView.SINGLE_DETAIL -> {
                val song = gameState.songs.firstOrNull { it.id == detailSongId }
                if (song == null) {
                    subView = StudioSubView.DASHBOARD
                } else {
                    SingleDetailScreen(
                        song = song,
                        onBack = { subView = StudioSubView.DASHBOARD },
                        onOpenPromo = { sId ->
                            promoInitialSongId = sId
                            subView = StudioSubView.PROMO
                        },
                        onOpenStats = { sId ->
                            statsInitialCat = "singles"
                            statsInitialItemId = sId
                            subView = StudioSubView.STATS
                        }
                    )
                }
            }

            StudioSubView.ALBUM_DETAIL -> {
                val proj = gameState.projects.firstOrNull { it.id == detailAlbumId }
                if (proj == null) {
                    subView = StudioSubView.DASHBOARD
                } else {
                    AlbumDetailScreen(
                        project = proj,
                        allSongs = gameState.songs,
                        onBack = { subView = StudioSubView.DASHBOARD },
                        onOpenStats = { pId ->
                            statsInitialCat = "albums"
                            statsInitialItemId = pId
                            subView = StudioSubView.STATS
                        },
                        onStartDeluxe = { pId ->
                            albumWizardInitFormat = "deluxe"
                            albumWizardParentId = pId
                            subView = StudioSubView.CREATE_ALBUM
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlusMenuOptionRow(
    iconName: String,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            StarzIcon(iconName, tint, size = 15.dp, strokeWidthDp = 2.2f)
        }
        Text(
            text = label,
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun StudioToolBadgeButton(
    iconName: String,
    badgeCount: Int,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    Box(modifier = Modifier.size(48.dp)) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 999.dp,
            onClick = onClick,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StarzIcon(iconName, p.textPrimary, size = 19.dp, strokeWidthDp = 2f)
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(1.5.dp, Color(0xFF0A0E1A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else "$badgeCount",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SingleGridCard(
    song: SongRecord,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        onClick = onClick,
        contentPadding = PaddingValues(11.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioCoverArtwork(
                coverUri = song.coverUri,
                coverColorHex = song.coverColorHex,
                title = song.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                cornerRadiusDp = 16
            )
            Text(
                text = song.title,
                color = p.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = StudioData.getGenrePill(song.genreId).label,
                color = p.textMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlbumGridCard(
    project: ProjectRecord,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    val fmtLabel = when (project.format.lowercase()) {
        "mixtape" -> "Mixtape"
        "deluxe" -> "Deluxe"
        "ep" -> "EP"
        else -> "Album"
    }
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        onClick = onClick,
        contentPadding = PaddingValues(11.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioCoverArtwork(
                coverUri = project.coverUri,
                coverColorHex = project.coverColorHex,
                title = project.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                cornerRadiusDp = 16
            )
            Text(
                text = project.title,
                color = p.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$fmtLabel · ${StudioData.getGenrePill(project.genreId).label}",
                color = p.textMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

package com.allstarz.app.ui.apps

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.CollabRequestRecord
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * AllFeat — Réseau professionnel de Collaborations & Featurings.
 * Relié à GlobalSimulationEngine, StudioEngine, AllCharts & Firebase RTDB.
 */
@Composable
fun AllFeatApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSendCollab: (
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revSplit: Int,
        rightsSplit: Int,
        verses: Int,
        conditions: String,
        conceptNote: String
    ) -> Unit,
    onRespondCollab: (reqId: String, accept: Boolean, acceptCounter: Boolean) -> Unit,
    onConfirmCollab: (reqId: String) -> Unit,
    onCounterCollab: (reqId: String, fee: Long, revSplit: Int, rightsSplit: Int, verses: Int) -> Unit,
    onCancelCollab: (reqId: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val cyan = Color(0xFF0EA5E9)
    val electricBlue = Color(0xFF2563EB)
    val emerald = Color(0xFF10B981)
    val rose = Color(0xFFF43F5E)
    val amber = Color(0xFFF59E0B)

    var activeTab by remember { mutableStateOf("explore") } // explore | invites | active
    var search by remember { mutableStateOf("") }
    var genreFilter by remember { mutableStateOf("Tous") }
    var popFilter by remember { mutableStateOf("all") } // all | rising | mid | star
    var proposalPartner by remember { mutableStateOf<StudioEngine.CollabArtistProfile?>(null) }
    var counterModalReq by remember { mutableStateOf<CollabRequestRecord?>(null) }

    val directory = remember(gameState.rivals, gameState.artistRelations, gameState.collabRequests) {
        StudioEngine.getCollabDirectory(gameState)
    }

    val incomingPending = remember(gameState.collabRequests) {
        gameState.collabRequests.filter { it.direction == "incoming" && it.status == "incoming_pending" }
    }
    val incomingAll = remember(gameState.collabRequests) {
        gameState.collabRequests.filter { it.direction == "incoming" }
    }
    val confirmedCollabs = remember(gameState.collabRequests) {
        gameState.collabRequests.filter { it.status == "confirmed" }
    }
    val combinedReach = remember(confirmedCollabs, gameState.artist.monthlyListeners, gameState.rivals, gameState.globalSimulation) {
        val partnerAudience = confirmedCollabs
            .distinctBy { it.artistId }
            .sumOf { StudioEngine.getPartnerAudienceEstimate(gameState, it.artistId, it.artistPopularity) }
        gameState.artist.monthlyListeners + partnerAudience
    }

    StarzAppChrome(
        title = "AllFeat",
        subtitle = "Réseau de Collaborations",
        accentColor = cyan,
        isOnline = isOnline,
        onBack = onBack,
        tabs = listOf(
            AppTabItem("explore", "Explorer", "search"),
            AppTabItem("invites", "Invitations", "bell"),
            AppTabItem("active", "Collabs", "mic")
        ),
        activeTabId = activeTab,
        onSelectTab = { activeTab = it },
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (incomingPending.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(rose.copy(alpha = 0.22f))
                            .border(1.dp, rose.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .clickable { activeTab = "invites" }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${incomingPending.size} invit.",
                            color = rose,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSubtleBg)
                        .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                        color = p.textPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3 Top KPIs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill(
                    label = "Featurings réalisés",
                    value = "${confirmedCollabs.size}",
                    valueColor = cyan,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Invitations reçues",
                    value = "${incomingPending.size}",
                    valueColor = if (incomingPending.isNotEmpty()) rose else p.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Portée combinée",
                    value = Lot1Catalog.formatCompactNumber(combinedReach),
                    valueColor = emerald,
                    modifier = Modifier.weight(1f)
                )
            }

            when (activeTab) {
                "explore" -> {
                    Text(
                        text = "Explorer les artistes",
                        color = p.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    AppSearchField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = "Rechercher un artiste, genre ou @handle..."
                    )

                    // Genre pills
                    val genres = listOf("Tous", "Pop", "Hip-Hop", "R&B", "Afrobeats", "Trap", "Électronique")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        genres.forEach { g ->
                            val selected = genreFilter == g
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) cyan.copy(alpha = 0.24f) else p.glassSubtleBg)
                                    .border(
                                        1.dp,
                                        if (selected) cyan else p.glassSubtleBorder,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { genreFilter = g }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = g,
                                    color = if (selected) Color.White else p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Popularity filters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to "Toute pop.",
                            "rising" to "Émergents (<60)",
                            "mid" to "Confirmés (60-80)",
                            "star" to "Stars (80+)"
                        ).forEach { (id, lbl) ->
                            val sel = popFilter == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) electricBlue.copy(alpha = 0.24f) else p.glassSubtleBg)
                                    .border(1.dp, if (sel) electricBlue else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                    .clickable { popFilter = id }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) Color.White else p.textMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val filtered = directory.filter { artist ->
                        val matchQuery = search.isBlank() ||
                            artist.name.contains(search, true) ||
                            artist.handle.contains(search, true) ||
                            artist.genreLabel.contains(search, true)
                        val matchGenre = genreFilter == "Tous" ||
                            artist.genreLabel.contains(genreFilter, ignoreCase = true)
                        val matchPop = when (popFilter) {
                            "rising" -> artist.popularity < 60
                            "mid" -> artist.popularity in 60..80
                            "star" -> artist.popularity > 80
                            else -> true
                        }
                        matchQuery && matchGenre && matchPop
                    }

                    if (filtered.isEmpty()) {
                        StarzEmptyState(
                            icon = "search",
                            title = "Aucun artiste trouvé",
                            subtitle = "Modifie les filtres pour découvrir d'autres talents.",
                            accent = cyan
                        )
                    } else {
                        filtered.forEach { partner ->
                            val listeners = StudioEngine.getPartnerAudienceEstimate(
                                gameState,
                                partner.id,
                                partner.popularity
                            )
                            val freeExchangeAvailable = partner.relationScore >= 80
                            val avatarColor = when {
                                partner.popularity >= 80 -> electricBlue
                                partner.relationScore >= 80 -> emerald
                                else -> cyan
                            }
                            LiquidGlassCard(
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InitialsAvatar(name = partner.name, color = avatarColor, sizeDp = 44)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = partner.name,
                                                    color = p.textPrimary,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (partner.popularity >= 72) {
                                                    StarzVerifiedBadge(tint = cyan, sizeDp = 13)
                                                }
                                            }
                                            Text(
                                                text = "${partner.handle} · ${partner.genreLabel}",
                                                color = p.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (freeExchangeAvailable) emerald.copy(alpha = 0.22f)
                                                        else cyan.copy(alpha = 0.16f)
                                                    )
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (freeExchangeAvailable) "Échange gratuit"
                                                    else Lot1Catalog.formatCurrencyEuro(partner.baseFee),
                                                    color = if (freeExchangeAvailable) emerald else cyan,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = partner.bio,
                                        color = p.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MiniStatBadge("Pop.", "${partner.popularity}%", cyan, Modifier.weight(1f))
                                        MiniStatBadge(
                                            "Auditeurs",
                                            Lot1Catalog.formatCompactNumber(listeners),
                                            electricBlue,
                                            Modifier.weight(1f)
                                        )
                                        MiniStatBadge(
                                            "Relation",
                                            "${partner.relationScore}%",
                                            if (partner.relationScore >= 80) emerald else amber,
                                            Modifier.weight(1f)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Brush.horizontalGradient(listOf(cyan, electricBlue)))
                                            .clickable { proposalPartner = partner }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Proposer un Featuring",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "invites" -> {
                    Text(
                        text = "Invitations reçues (${incomingAll.size})",
                        color = p.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (incomingAll.isEmpty()) {
                        StarzEmptyState(
                            icon = "bell",
                            title = "Aucune invitation reçue",
                            subtitle = "Les artistes de l'industrie autonome t'enverront des propositions au fil de ta montée en notoriété.",
                            accent = cyan
                        )
                    } else {
                        incomingAll.forEach { req ->
                            val isPending = req.status == "incoming_pending"
                            LiquidGlassCard(
                                cornerRadius = 22.dp,
                                highlighted = isPending,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InitialsAvatar(name = req.artistName, color = cyan, sizeDp = 42)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.artistName,
                                                color = p.textPrimary,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "« ${req.songTitle} » · ${req.artistGenre} · Pop. ${req.artistPopularity}%",
                                                color = p.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        FeatStatusBadge(req.status, emerald, amber, rose, cyan)
                                    }
                                    Text(
                                        text = req.lastReason.ifBlank { req.conditions },
                                        color = p.textSecondary,
                                        fontSize = 12.sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MiniStatBadge("Cachet reçu", "+${Lot1Catalog.formatCurrencyEuro(req.feeOffer)}", emerald, Modifier.weight(1f))
                                        MiniStatBadge("Royalties", "${req.revenueSplit}%", cyan, Modifier.weight(1f))
                                        MiniStatBadge("Couplets", "${req.versesCount}", electricBlue, Modifier.weight(1f))
                                    }
                                    if (isPending) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(emerald)
                                                    .clickable { onRespondCollab(req.id, true, false) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Accepter (+${Lot1Catalog.formatCurrencyEuro(req.feeOffer)})",
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(rose.copy(alpha = 0.2f))
                                                    .border(1.dp, rose.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                    .clickable { onRespondCollab(req.id, false, false) }
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Refuser",
                                                    color = rose,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "active" -> {
                    val actionable = gameState.collabRequests.filter { it.direction == "outgoing" || it.status == "confirmed" }
                    Text(
                        text = "Collaborations & Négociations (${actionable.size})",
                        color = p.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (actionable.isEmpty()) {
                        StarzEmptyState(
                            icon = "mic",
                            title = "Aucune collaboration en cours",
                            subtitle = "Explore le répertoire d'artistes pour proposer un featuring.",
                            accent = cyan
                        )
                    } else {
                        actionable.forEach { req ->
                            LiquidGlassCard(
                                cornerRadius = 22.dp,
                                highlighted = req.status in setOf("accepted_pending_confirm", "countered"),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InitialsAvatar(name = req.artistName, color = electricBlue, sizeDp = 40)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "« ${req.songTitle} » feat. ${req.artistName}",
                                                color = p.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${req.artistGenre} · ${if (req.feeOffer == 0L) "Échange gratuit" else Lot1Catalog.formatCurrencyEuro(req.feeOffer)} · ${req.revenueSplit}% rev.",
                                                color = p.textMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                        FeatStatusBadge(req.status, emerald, amber, rose, cyan)
                                    }

                                    if (req.lastReason.isNotBlank()) {
                                        Text(
                                            text = req.lastReason,
                                            color = p.textSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }

                                    if (req.status == "countered" && req.counterFee > 0L) {
                                        LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(10.dp)) {
                                            Text(
                                                text = "Contre-offre : ${Lot1Catalog.formatCurrencyEuro(req.counterFee)} · ${req.counterRevenueSplit}% rev. · ${req.counterRightsSplit}% droits",
                                                color = amber,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    when (req.status) {
                                        "accepted_pending_confirm" -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Brush.horizontalGradient(listOf(emerald, cyan)))
                                                        .clickable { onConfirmCollab(req.id) }
                                                        .padding(vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (req.feeOffer == 0L) "Confirmer (Échange gratuit)"
                                                        else "Confirmer (${Lot1Catalog.formatCurrencyEuro(req.feeOffer)})",
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(p.glassSubtleBg)
                                                        .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                                        .clickable { onCancelCollab(req.id) }
                                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    Text("Annuler", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        "countered" -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(emerald)
                                                        .clickable { onRespondCollab(req.id, true, true) }
                                                        .padding(vertical = 9.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Accepter", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(cyan.copy(alpha = 0.22f))
                                                        .border(1.dp, cyan, RoundedCornerShape(12.dp))
                                                        .clickable { counterModalReq = req }
                                                        .padding(vertical = 9.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Négocier", color = cyan, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(rose.copy(alpha = 0.16f))
                                                        .clickable { onCancelCollab(req.id) }
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Annuler", color = rose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        "sent" -> {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(p.glassSubtleBg)
                                                    .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(12.dp))
                                                    .clickable { onCancelCollab(req.id) }
                                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                Text("Annuler la demande", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    if (req.history.isNotEmpty()) {
                                        val lastHist = req.history.last()
                                        Text(
                                            text = "Dernier suivi : ${lastHist.label}",
                                            color = p.textMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Featuring Proposal Dialog
    proposalPartner?.let { partner ->
        AllFeatProposalDialog(
            gameState = gameState,
            partner = partner,
            accentCyan = cyan,
            accentBlue = electricBlue,
            emerald = emerald,
            onDismiss = { proposalPartner = null },
            onSubmit = { trackMode, songId, futureTitle, feeOffer, revSplit, rightsSplit, verses, note ->
                onSendCollab(
                    partner.id,
                    trackMode,
                    songId,
                    futureTitle,
                    feeOffer,
                    revSplit,
                    rightsSplit,
                    verses,
                    "Crédit officiel en featuring & validation commune.",
                    note
                )
                proposalPartner = null
                activeTab = "active"
            }
        )
    }

    // Counter-Offer Dialog
    counterModalReq?.let { req ->
        AllFeatCounterDialog(
            req = req,
            cyan = cyan,
            onDismiss = { counterModalReq = null },
            onSubmit = { fee, rev, rights, verses ->
                onCounterCollab(req.id, fee, rev, rights, verses)
                counterModalReq = null
            }
        )
    }
}

@Composable
private fun AllFeatProposalDialog(
    gameState: AllStarzGameState,
    partner: StudioEngine.CollabArtistProfile,
    accentCyan: Color,
    accentBlue: Color,
    emerald: Color,
    onDismiss: () -> Unit,
    onSubmit: (
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revSplit: Int,
        rightsSplit: Int,
        verses: Int,
        conceptNote: String
    ) -> Unit
) {
    val p = LocalStarzPalette.current
    val studioSongs = remember(gameState.songs) { gameState.songs.take(12) }
    var trackMode by remember { mutableStateOf(if (studioSongs.isNotEmpty()) "existing" else "future") }
    var selectedSongId by remember { mutableStateOf(studioSongs.firstOrNull()?.id ?: "") }
    var futureTitle by remember { mutableStateOf("") }
    var useFreeExchange by remember { mutableStateOf(partner.relationScore >= 80) }
    val maxFee = max(partner.baseFee * 2L, 5000L).toFloat()
    var feeSlider by remember { mutableFloatStateOf(partner.baseFee.toFloat().coerceIn(0f, maxFee)) }
    var revSplit by remember { mutableIntStateOf(40) }
    var rightsSplit by remember { mutableIntStateOf(40) }
    var verses by remember { mutableIntStateOf(1) }
    var conceptNote by remember { mutableStateOf("") }

    val effectiveFee = if (useFreeExchange && partner.relationScore >= 80) 0L else feeSlider.roundToLong()
    val acceptProb = StudioEngine.computeCollabAcceptanceProbability(
        state = gameState,
        partner = partner,
        feeOffer = effectiveFee,
        revenueSplit = revSplit,
        rightsSplit = rightsSplit
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 14.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Proposer un Featuring",
                                color = p.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${partner.name} · ${partner.genreLabel} · Pop. ${partner.popularity}%",
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(p.glassSubtleBg)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("close", p.textPrimary, size = 15.dp)
                        }
                    }

                    // Acceptance Probability Indicator
                    LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Probabilité d'acceptation", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$acceptProb%",
                                    color = if (acceptProb >= 70) emerald else if (acceptProb >= 45) accentCyan else Color(0xFFF59E0B),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.statTrackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(acceptProb / 100f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (acceptProb >= 70) emerald else accentCyan)
                                )
                            }
                        }
                    }

                    // Track mode
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("existing" to "Morceau Studio", "future" to "Nouveau titre commun").forEach { (mode, lbl) ->
                            val active = trackMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) accentCyan.copy(alpha = 0.24f) else p.glassSubtleBg)
                                    .border(1.dp, if (active) accentCyan else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                    .clickable { trackMode = mode }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (active) Color.White else p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (trackMode == "existing") {
                        if (studioSongs.isEmpty()) {
                            Text(
                                text = "Aucun morceau en studio pour l'instant : passe sur « Nouveau titre commun ».",
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                studioSongs.forEach { s ->
                                    val sel = selectedSongId == s.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) accentBlue.copy(alpha = 0.28f) else p.glassSubtleBg)
                                            .border(1.dp, if (sel) accentBlue else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                            .clickable { selectedSongId = s.id }
                                            .padding(horizontal = 11.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${s.title} (${s.quality})",
                                            color = if (sel) Color.White else p.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        BasicTextFieldBox(
                            value = futureTitle,
                            onValueChange = { if (it.length <= 45) futureTitle = it },
                            placeholder = "Titre du featuring (ex. Horizon Nocturne)"
                        )
                    }

                    // Free exchange pill if relation >= 80
                    if (partner.relationScore >= 80) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (useFreeExchange) emerald.copy(alpha = 0.2f) else p.glassSubtleBg)
                                .border(1.dp, if (useFreeExchange) emerald else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                .clickable { useFreeExchange = !useFreeExchange }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Échange gratuit (Relation ${partner.relationScore}%)",
                                color = if (useFreeExchange) emerald else p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (useFreeExchange) "Actif" else "Désactivé",
                                color = if (useFreeExchange) emerald else p.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!useFreeExchange || partner.relationScore < 80) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cachet proposé", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(Lot1Catalog.formatCurrencyEuro(effectiveFee), color = accentCyan, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Slider(
                                value = feeSlider,
                                onValueChange = { feeSlider = it },
                                valueRange = 0f..maxFee,
                                colors = SliderDefaults.colors(thumbColor = accentCyan, activeTrackColor = accentCyan)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Partage royalties streaming", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text("$revSplit%", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Slider(
                            value = revSplit.toFloat(),
                            onValueChange = { revSplit = it.roundToInt(); rightsSplit = it.roundToInt() },
                            valueRange = 15f..70f,
                            colors = SliderDefaults.colors(thumbColor = accentBlue, activeTrackColor = accentBlue)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Couplets du partenaire", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3).forEach { v ->
                                val active = verses == v
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) accentCyan else p.glassSubtleBg)
                                        .clickable { verses = v }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("$v", color = if (active) Color.White else p.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    BasicTextFieldBox(
                        value = conceptNote,
                        onValueChange = { if (it.length <= 120) conceptNote = it },
                        placeholder = "Message / direction artistique (optionnel)"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(accentCyan, accentBlue)))
                            .clickable {
                                val resolvedMode = if (trackMode == "existing" && studioSongs.isNotEmpty()) "existing" else "future"
                                onSubmit(
                                    resolvedMode,
                                    selectedSongId,
                                    futureTitle,
                                    effectiveFee,
                                    revSplit,
                                    rightsSplit,
                                    verses,
                                    conceptNote
                                )
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Envoyer la proposition",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllFeatCounterDialog(
    req: CollabRequestRecord,
    cyan: Color,
    onDismiss: () -> Unit,
    onSubmit: (fee: Long, rev: Int, rights: Int, verses: Int) -> Unit
) {
    val p = LocalStarzPalette.current
    val maxVal = max(req.counterFee * 2L, 6000L).toFloat()
    var fee by remember { mutableFloatStateOf(req.feeOffer.toFloat().coerceIn(0f, maxVal)) }
    var rev by remember { mutableIntStateOf(req.revenueSplit.coerceIn(15, 70)) }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Renégocier avec ${req.artistName}", color = p.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("Contre-offre demandée : ${Lot1Catalog.formatCurrencyEuro(req.counterFee)} · ${req.counterRevenueSplit}%", color = p.textMuted, fontSize = 11.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Nouveau cachet", color = p.textSecondary, fontSize = 11.5.sp)
                    Text(Lot1Catalog.formatCurrencyEuro(fee.roundToLong()), color = cyan, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                Slider(value = fee, onValueChange = { fee = it }, valueRange = 0f..maxVal)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Royalties", color = p.textSecondary, fontSize = 11.5.sp)
                    Text("$rev%", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                Slider(value = rev.toFloat(), onValueChange = { rev = it.roundToInt() }, valueRange = 15f..70f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.glassSubtleBg)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Fermer", color = p.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cyan)
                            .clickable { onSubmit(fee.roundToLong(), rev, rev, req.versesCount) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Envoyer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BasicTextFieldBox(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (value.isEmpty()) Text(placeholder, color = p.textMuted, fontSize = 12.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(p.accentPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MiniStatBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(modifier = modifier, cornerRadius = 12.dp, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = p.textMuted, fontSize = 9.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FeatStatusBadge(status: String, emerald: Color, amber: Color, rose: Color, cyan: Color) {
    val (label, col) = when (status) {
        "confirmed" -> "Confirmé" to emerald
        "accepted_pending_confirm" -> "Prêt à confirmer" to emerald
        "countered" -> "Contre-offre" to amber
        "incoming_pending" -> "Reçue" to cyan
        "refused" -> "Refusée" to rose
        "cancelled" -> "Annulée" to Color(0xFF6B7280)
        else -> "Envoyée" to cyan
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(col.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, color = col, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

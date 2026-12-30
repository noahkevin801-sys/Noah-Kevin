package com.allstarz.app.ui.chat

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.ChatAiEngine
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.apps.AppSearchField

private data class CordServerDef(
    val id: String,
    val code: String,
    val title: String,
    val accentHex: Long,
    val channelIds: List<String>
)

private data class CordChannelDef(
    val id: String,
    val label: String,
    val topic: String
)

private val CORD_CHANNELS = listOf(
    CordChannelDef("room_global", "#général", "Salon principal All Starz"),
    CordChannelDef("room_collab", "#collabs-feats", "Featurings & placements"),
    CordChannelDef("room_beats", "#studio-beats", "Prods, stems & mixage"),
    CordChannelDef("room_feedback", "#avis-maquettes", "Écoutes et retours pros"),
    CordChannelDef("room_tour", "#dates-tournée", "Logistique AllTicket & scènes")
)

private val CORD_SERVERS = listOf(
    CordServerDef("srv_as", "AS", "All Starz Hub", 0xFF5865F2, listOf("room_global", "room_collab", "room_feedback")),
    CordServerDef("srv_st", "ST", "Studio Pro", 0xFF10B981, listOf("room_beats", "room_feedback", "room_collab")),
    CordServerDef("srv_tr", "TR", "Tournée & Live", 0xFFF59E0B, listOf("room_tour", "room_global"))
)

/**
 * Complete Native AllWhats & AllCord Messaging Experience:
 * - AllWhats: Discussions, Actus (Statuts contacts), Appels, "en ligne" green badge, search, 1-on-1 encrypted chat + smart chips.
 * - AllCord: Left server rail (AS, ST, TR), channel pills (#général, #collabs-feats, #studio-beats, #avis-maquettes, #dates-tournée), live channel composer.
 */
@Composable
fun ChatScreen(
    gameState: AllStarzGameState,
    initialMode: String = "allwhats",
    onImmersiveChange: (Boolean) -> Unit,
    onSendMessage: (contactId: String, text: String) -> Unit,
    onSendAllCordMessage: (channelId: String, text: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var appMode by remember(initialMode) { mutableStateOf(initialMode) } // "allwhats" | "allcord"
    var whatsTab by remember { mutableStateOf("discussions") } // "discussions" | "actus" | "appels"
    var search by remember { mutableStateOf("") }
    var activeContactId by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }
    var callStatusName by remember { mutableStateOf<String?>(null) }

    // AllCord state
    var activeServerId by remember { mutableStateOf("srv_as") }
    var activeChannelId by remember { mutableStateOf("room_global") }
    var cordDraft by remember { mutableStateOf("") }

    val whatsAccent = Color(0xFF22C55E)
    val cordAccent = Color(0xFF5865F2)

    LaunchedEffect(activeContactId, appMode) {
        onImmersiveChange(appMode == "allwhats" && activeContactId != null)
    }

    val activeThread = gameState.chatThreads.firstOrNull { it.contactId == activeContactId }

    if (appMode == "allwhats" && activeThread != null) {
        val suggestions = remember(activeThread.contactId, gameState.artist.dayOffset, gameState.dramaEngine.activeMajor) {
            ChatAiEngine.getSmartSuggestions(activeThread.archetype, gameState)
        }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(p.bgPage)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.size(42.dp),
                        cornerRadius = 999.dp,
                        onClick = { activeContactId = null },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            StarzIcon("back", p.textPrimary, size = 18.dp, strokeWidthDp = 2.3f)
                        }
                    }
                    StarzGeneratedAvatar(activeThread.contactId, activeThread.contactName, accentHex = "#22C55E", sizeDp = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeThread.contactName, color = p.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(whatsAccent))
                            Text("en ligne · Relation ${activeThread.relationship}%", color = whatsAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(whatsAccent.copy(alpha = 0.18f))
                            .clickable { callStatusName = activeThread.contactName },
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("phone", whatsAccent, size = 16.dp)
                    }
                }

                // Encrypted privacy chip
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSubtleBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    StarzIcon("lock", p.textMuted, size = 11.dp)
                    Text("AllWhats · Messages chiffrés de bout en bout", color = p.textMuted, fontSize = 9.5.sp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeThread.messages.isEmpty()) {
                        Text(
                            "Démarre la discussion avec ${activeThread.contactName} !",
                            color = p.textMuted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                    activeThread.messages.forEach { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.senderIsPlayer) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (msg.senderIsPlayer) whatsAccent else p.glassSubtleBg)
                                    .border(1.dp, if (msg.senderIsPlayer) Color.Transparent else p.glassBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = msg.text,
                                        color = if (msg.senderIsPlayer) Color.White else p.textPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                    Text(
                                        text = msg.timeLabel,
                                        color = if (msg.senderIsPlayer) Color.White.copy(alpha = 0.78f) else p.textMuted,
                                        fontSize = 9.sp,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart reply chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    suggestions.forEach { s ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            onClick = { onSendMessage(activeThread.contactId, s) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(s, color = whatsAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSubtleCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            singleLine = true,
                            textStyle = TextStyle(color = p.textPrimary, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(whatsAccent),
                            decorationBox = { inner ->
                                if (draftText.isEmpty()) Text("Écrire un message…", color = p.textMuted, fontSize = 13.sp)
                                inner()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(whatsAccent)
                            .clickable {
                                val trimmed = draftText.trim()
                                if (trimmed.isNotEmpty()) {
                                    onSendMessage(activeContactId!!, trimmed)
                                    draftText = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("send", Color.White, size = 18.dp, strokeWidthDp = 2.2f)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp, bottom = 100.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 450.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header + AllWhats / AllCord Mode Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (appMode == "allwhats") "AllWhats" else "AllCord",
                            color = p.textPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (appMode == "allwhats") whatsAccent else cordAccent)
                            )
                            Text(
                                text = if (appMode == "allwhats") "en ligne · ${gameState.chatThreads.size} contacts" else "Serveurs & salons pro en ligne",
                                color = if (appMode == "allwhats") whatsAccent else cordAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf("allwhats" to "AllWhats", "allcord" to "AllCord").forEach { (id, lbl) ->
                            val sel = appMode == id
                            val col = if (id == "allwhats") whatsAccent else cordAccent
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) col else Color.Transparent)
                                    .clickable { appMode = id }
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text(lbl, color = if (sel) Color.White else p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                if (callStatusName != null) {
                    LiquidGlassCard(cornerRadius = 18.dp, highlighted = true, contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StarzIcon("phone", whatsAccent, size = 16.dp)
                                Text("Appel vocal HD avec $callStatusName…", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Raccrocher", color = p.accentRose, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clickable { callStatusName = null })
                        }
                    }
                }

                if (appMode == "allwhats") {
                    // AllWhats Tabs: Discussions | Actus | Appels
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("discussions" to "Discussions", "actus" to "Actus", "appels" to "Appels").forEach { (id, lbl) ->
                            val sel = whatsTab == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) whatsAccent else p.glassSubtleBg)
                                    .border(1.dp, if (sel) whatsAccent else p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                    .clickable { whatsTab = id }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (sel) Color.White else p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    AppSearchField(search, { search = it }, "Rechercher un contact, message…")

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        when (whatsTab) {
                            "discussions" -> {
                                val filtered = gameState.chatThreads.filter {
                                    search.isBlank() || it.contactName.contains(search, true) || it.contactRole.contains(search, true)
                                }
                                filtered.forEach { thread ->
                                    val lastMsgObj = thread.messages.lastOrNull()
                                    val lastMsg = lastMsgObj?.text ?: thread.contactRole
                                    val timeLbl = lastMsgObj?.timeLabel ?: "En ligne"
                                    LiquidGlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 20.dp,
                                        onClick = { activeContactId = thread.contactId },
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box {
                                                StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#22C55E", sizeDp = 46.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(11.dp)
                                                        .clip(CircleShape)
                                                        .background(whatsAccent)
                                                        .border(1.5.dp, p.bgPage, CircleShape)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(thread.contactName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                                    Text(timeLbl, color = whatsAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Text(
                                                    text = lastMsg,
                                                    color = p.textMuted,
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            "actus" -> {
                                gameState.chatThreads.take(6).forEachIndexed { idx, thread ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 18.dp,
                                        onClick = { activeContactId = thread.contactId },
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .border(2.2.dp, whatsAccent, CircleShape)
                                                    .padding(3.dp)
                                            ) {
                                                StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#22C55E", sizeDp = 42.dp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(thread.contactName, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(
                                                    listOf("En session studio tard ce soir", "Nouvelles dispos AllTicket 2026", "Ouvert aux feats Pop / Afro", "Check tes messages privés", "Nouveau beat pack prêt", "Planning promo semaine")[idx % 6],
                                                    color = p.textSecondary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            Text("Il y a ${idx + 1}h", color = p.textMuted, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            else -> {
                                gameState.chatThreads.take(7).forEachIndexed { idx, thread ->
                                    LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                            StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#22C55E", sizeDp = 42.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(thread.contactName, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                                Text("${thread.contactRole} · ${if (idx % 2 == 0) "Appel sortant (4m12)" else "Appel vocal HD"}", color = p.textMuted, fontSize = 11.sp)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(whatsAccent.copy(alpha = 0.2f))
                                                    .clickable { callStatusName = thread.contactName },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                StarzIcon("phone", whatsAccent, size = 16.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // AllCord: Server rail (AS, ST, TR) + Channel pills + Live Channel Messages + Composer
                    val activeServer = CORD_SERVERS.firstOrNull { it.id == activeServerId } ?: CORD_SERVERS.first()
                    val activeChan = CORD_CHANNELS.firstOrNull { it.id == activeChannelId } ?: CORD_CHANNELS.first()
                    val channelMsgs = gameState.allCordMessages.filter { it.channelId == activeChannelId }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left server rail
                        Column(
                            modifier = Modifier
                                .width(54.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(20.dp))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CORD_SERVERS.forEach { srv ->
                                val sel = srv.id == activeServer.id
                                val sCol = Color(srv.accentHex)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(if (sel) 13.dp else 999.dp))
                                        .background(if (sel) sCol else sCol.copy(alpha = 0.22f))
                                        .border(1.5.dp, if (sel) Color.White.copy(alpha = 0.7f) else sCol.copy(alpha = 0.45f), RoundedCornerShape(if (sel) 13.dp else 999.dp))
                                        .clickable {
                                            activeServerId = srv.id
                                            if (activeChannelId !in srv.channelIds) {
                                                activeChannelId = srv.channelIds.first()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(srv.code, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        // Right channels & live chat feed
                        Column(
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(activeServer.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)

                            // Channel selector pills (all 5 rooms accessible)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CORD_CHANNELS.forEach { ch ->
                                    val sel = ch.id == activeChannelId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (sel) cordAccent else p.glassSubtleBg)
                                            .border(1.dp, if (sel) cordAccent else p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                            .clickable { activeChannelId = ch.id }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(ch.label, color = if (sel) Color.White else p.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                Text("${activeChan.label} · ${activeChan.topic}", color = p.textMuted, fontSize = 10.5.sp)
                            }

                            // Messages list
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (channelMsgs.isEmpty()) {
                                    Text("Aucun message dans ${activeChan.label}. Lance la discussion !", color = p.textMuted, fontSize = 12.sp)
                                } else {
                                    channelMsgs.forEach { msg ->
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 16.dp,
                                            priority = msg.senderIsPlayer,
                                            contentPadding = PaddingValues(10.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
                                                StarzGeneratedAvatar(
                                                    msg.senderName,
                                                    msg.senderName,
                                                    accentHex = if (msg.senderIsPlayer) "#5865F2" else "#10B981",
                                                    sizeDp = 32.dp
                                                )
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            msg.senderName,
                                                            color = if (msg.senderIsPlayer) cordAccent else p.textPrimary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                        Text(msg.timeLabel, color = p.textMuted, fontSize = 9.5.sp)
                                                    }
                                                    Text(msg.text, color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.5.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Channel message composer
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)) {
                                    BasicTextField(
                                        value = cordDraft,
                                        onValueChange = { cordDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(cordAccent),
                                        decorationBox = { inner ->
                                            if (cordDraft.isEmpty()) Text("Envoyer dans ${activeChan.label}…", color = p.textMuted, fontSize = 11.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(cordAccent)
                                        .clickable {
                                            val clean = cordDraft.trim()
                                            if (clean.isNotEmpty()) {
                                                onSendAllCordMessage(activeChannelId, clean)
                                                cordDraft = ""
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("send", Color.White, size = 16.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

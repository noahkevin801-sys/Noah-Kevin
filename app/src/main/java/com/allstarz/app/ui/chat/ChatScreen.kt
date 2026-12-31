package com.allstarz.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.ChatAiEngine
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState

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
    CordChannelDef("room_global", "général", "Salon principal All Starz"),
    CordChannelDef("room_collab", "collabs-feats", "Featurings & placements"),
    CordChannelDef("room_beats", "studio-beats", "Prods, stems & mixage"),
    CordChannelDef("room_feedback", "avis-maquettes", "Écoutes et retours pros"),
    CordChannelDef("room_tour", "dates-tournée", "Logistique AllTicket & scènes")
)

private val CORD_SERVERS = listOf(
    CordServerDef("srv_as", "AS", "All Starz Hub", 0xFF5865F2, listOf("room_global", "room_collab", "room_feedback")),
    CordServerDef("srv_st", "ST", "Studio Pro", 0xFF23A55A, listOf("room_beats", "room_feedback", "room_collab")),
    CordServerDef("srv_tr", "TR", "Tournée & Live", 0xFFF0B232, listOf("room_tour", "room_global"))
)

/**
 * 100% WhatsApp & Discord faithful Messaging Screen:
 * - AllWhats: Dark #0B141A canvas, #1F2C34 header, "Toutes / Non lues / Groupes / Actus / Appels" filter chips,
 *   edge-to-edge discussion rows with blue double-checks, and authentic green #005C4B / gray #202C33 bubbles.
 * - AllCord: Dark Discord #1E1F22 vertical server rail with white left active pill bar, #2B2D31 channel drawer
 *   ("# général", "# annonces/collabs", voice channel), #313338 chat feed with colored role usernames & #383A40 composer.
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
    var appMode by remember(initialMode) { mutableStateOf(initialMode) } // "allwhats" | "allcord"
    var whatsFilter by remember { mutableStateOf("Toutes") } // "Toutes" | "Non lues" | "Groupes" | "Actus" | "Appels"
    var searchOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var activeContactId by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }
    var callStatusName by remember { mutableStateOf<String?>(null) }

    // AllCord state
    var activeServerId by remember { mutableStateOf("srv_as") }
    var activeChannelId by remember { mutableStateOf("room_global") }
    var showChannelDrawer by remember { mutableStateOf(true) }
    var cordDraft by remember { mutableStateOf("") }

    // WhatsApp palette
    val waBg = Color(0xFF0B141A)
    val waHeader = Color(0xFF1F2C34)
    val waEmerald = Color(0xFF00A884)
    val waOutgoing = Color(0xFF005C4B)
    val waIncoming = Color(0xFF202C33)
    val waMuted = Color(0xFF8696A0)
    val waDivider = Color(0xFF222E35)
    val waBlueCheck = Color(0xFF53BDEB)

    // Discord palette
    val dcRail = Color(0xFF1E1F22)
    val dcSidebar = Color(0xFF2B2D31)
    val dcChat = Color(0xFF313338)
    val dcInput = Color(0xFF383A40)
    val dcBlurple = Color(0xFF5865F2)
    val dcGreen = Color(0xFF23A55A)
    val dcMuted = Color(0xFF949BA4)

    LaunchedEffect(activeContactId, appMode) {
        onImmersiveChange(appMode == "allwhats" && activeContactId != null)
    }

    val activeThread = gameState.chatThreads.firstOrNull { it.contactId == activeContactId }

    if (appMode == "allwhats" && activeThread != null) {
        // Full-Screen Immersive WhatsApp Chat Detail
        val suggestions = remember(activeThread.contactId, gameState.artist.dayOffset, gameState.dramaEngine.activeMajor) {
            ChatAiEngine.getSmartSuggestions(activeThread.archetype, gameState)
        }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(waBg)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // WhatsApp Chat Top App Bar (#1F2C34)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(waHeader)
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StarzIcon(
                    "back",
                    Color.White,
                    size = 20.dp,
                    strokeWidthDp = 2.2f,
                    modifier = Modifier.clickable { activeContactId = null }
                )
                StarzGeneratedAvatar(activeThread.contactId, activeThread.contactName, accentHex = "#00A884", sizeDp = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        activeThread.contactName,
                        color = Color(0xFFE9EDEF),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "en ligne · Relation ${activeThread.relationship}%",
                        color = Color(0xFF8696A0),
                        fontSize = 11.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { callStatusName = activeThread.contactName },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("phone", Color(0xFFE9EDEF), size = 18.dp)
                }
                StarzIcon("more_horiz", Color(0xFFE9EDEF), size = 18.dp)
            }

            if (callStatusName != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A332C))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarzIcon("phone", waEmerald, size = 15.dp)
                        Text("Appel vocal HD avec $callStatusName…", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Raccrocher", color = Color(0xFFF87171), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { callStatusName = null })
                }
            }

            // Messages Stream
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Encrypted WhatsApp notice banner
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF182229))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StarzIcon("lock", Color(0xFFFFD279), size = 11.dp)
                    Text(
                        "Les messages sont chiffrés de bout en bout.",
                        color = Color(0xFFFFD279),
                        fontSize = 10.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (activeThread.messages.isEmpty()) {
                    Text(
                        "Démarre la discussion avec ${activeThread.contactName} !",
                        color = waMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }

                activeThread.messages.forEach { msg ->
                    val isMe = msg.senderIsPlayer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 296.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = if (isMe) 12.dp else 4.dp,
                                        topEnd = if (isMe) 4.dp else 12.dp,
                                        bottomStart = 12.dp,
                                        bottomEnd = 12.dp
                                    )
                                )
                                .background(if (isMe) waOutgoing else waIncoming)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = msg.text,
                                    color = Color(0xFFE9EDEF),
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp
                                )
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = msg.timeLabel,
                                        color = Color(0xFF99BEB7),
                                        fontSize = 10.sp
                                    )
                                    if (isMe) {
                                        StarzIcon("double_check", waBlueCheck, size = 13.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smart Reply Quick Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                suggestions.forEach { s ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(waIncoming)
                            .border(0.8.dp, waEmerald.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable { onSendMessage(activeThread.contactId, s) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(s, color = waEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // WhatsApp Bottom Pill Composer + Green Send Circle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(waIncoming)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color(0xFFE9EDEF), fontSize = 14.sp),
                            cursorBrush = SolidColor(waEmerald),
                            decorationBox = { inner ->
                                if (draftText.isEmpty()) Text("Message", color = waMuted, fontSize = 14.sp)
                                inner()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    StarzIcon("camera", waMuted, size = 18.dp)
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(waEmerald)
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
        }
    } else if (appMode == "allwhats") {
        // 100% WhatsApp Main Screen (#0B141A)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(waBg)
                .padding(bottom = 100.dp)
        ) {
            // WhatsApp Header Bar (#1F2C34)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(waHeader)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "AllWhats",
                        color = Color(0xFFE9EDEF),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StarzIcon(
                            "search",
                            Color(0xFFE9EDEF),
                            size = 19.dp,
                            modifier = Modifier.clickable { searchOpen = !searchOpen }
                        )
                        // Clean Mode Switcher pill (AllWhats | AllCord)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(waBg)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("allwhats" to "Whats", "allcord" to "AllCord").forEach { (id, lbl) ->
                                val sel = appMode == id
                                val col = if (id == "allwhats") waEmerald else dcBlurple
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (sel) col else Color.Transparent)
                                        .clickable { appMode = id }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(lbl, color = if (sel) Color.White else waMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (searchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(waBg)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StarzIcon("search", waMuted, size = 16.dp)
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color(0xFFE9EDEF), fontSize = 13.5.sp),
                            cursorBrush = SolidColor(waEmerald),
                            decorationBox = { inner ->
                                if (search.isEmpty()) Text("Rechercher…", color = waMuted, fontSize = 13.sp)
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (search.isNotEmpty()) {
                            StarzIcon("close", waMuted, size = 15.dp, modifier = Modifier.clickable { search = "" })
                        }
                    }
                }
            }

            if (callStatusName != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A332C))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarzIcon("phone", waEmerald, size = 15.dp)
                        Text("Appel vocal HD avec $callStatusName…", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Raccrocher", color = Color(0xFFF87171), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { callStatusName = null })
                }
            }

            // WhatsApp Filter Chips ("Toutes", "Non lues", "Groupes", "Actus", "Appels")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Toutes", "Non lues", "Groupes", "Actus", "Appels").forEach { chip ->
                    val sel = whatsFilter == chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) Color(0xFF0A332C) else waIncoming)
                            .clickable { whatsFilter = chip }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            chip,
                            color = if (sel) waEmerald else waMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Content List (Edge-to-Edge WhatsApp rows separated by ultra-thin dividers)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when (whatsFilter) {
                    "Actus" -> {
                        gameState.chatThreads.take(6).forEachIndexed { idx, thread ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeContactId = thread.contactId }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(2.2.dp, waEmerald, CircleShape)
                                        .padding(3.dp)
                                ) {
                                    StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#00A884", sizeDp = 44.dp)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(thread.contactName, color = Color(0xFFE9EDEF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOf("En session studio tard ce soir", "Nouvelles dispos AllTicket 2026", "Ouvert aux feats Pop / Afro", "Check tes messages privés", "Nouveau beat pack prêt", "Planning promo semaine")[idx % 6],
                                        color = waMuted,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("Il y a ${idx + 1}h", color = waMuted, fontSize = 11.sp)
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(start = 76.dp).height(0.5.dp).background(waDivider))
                        }
                    }

                    "Appels" -> {
                        gameState.chatThreads.take(7).forEachIndexed { idx, thread ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#00A884", sizeDp = 46.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(thread.contactName, color = Color(0xFFE9EDEF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${if (idx % 2 == 0) "↗ Appel sortant · 4m12" else "↙ Appel entrant · 2m08"} · ${thread.contactRole}",
                                        color = waMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { callStatusName = thread.contactName },
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("phone", waEmerald, size = 18.dp)
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(start = 72.dp).height(0.5.dp).background(waDivider))
                        }
                    }

                    else -> {
                        val base = when (whatsFilter) {
                            "Non lues" -> gameState.chatThreads.filter { it.unreadCount > 0 || it.messages.lastOrNull()?.senderIsPlayer == false }
                                .ifEmpty { gameState.chatThreads.take(3) }
                            "Groupes" -> gameState.chatThreads.filter {
                                it.contactRole.contains("Studio", true) ||
                                    it.contactRole.contains("Label", true) ||
                                    it.contactRole.contains("Manager", true) ||
                                    it.contactRole.contains("Tourn", true)
                            }.ifEmpty { gameState.chatThreads.take(2) }
                            else -> gameState.chatThreads
                        }
                        val filtered = base.filter {
                            search.isBlank() || it.contactName.contains(search, true) || it.contactRole.contains(search, true)
                        }
                        filtered.forEach { thread ->
                            val lastMsgObj = thread.messages.lastOrNull()
                            val lastMsg = lastMsgObj?.text ?: thread.contactRole
                            val timeLbl = lastMsgObj?.timeLabel ?: "En ligne"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeContactId = thread.contactId }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StarzGeneratedAvatar(thread.contactId, thread.contactName, accentHex = "#00A884", sizeDp = 48.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            thread.contactName,
                                            color = Color(0xFFE9EDEF),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            timeLbl,
                                            color = if (thread.unreadCount > 0) waEmerald else waMuted,
                                            fontSize = 11.sp,
                                            fontWeight = if (thread.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (lastMsgObj == null || lastMsgObj.senderIsPlayer) {
                                            StarzIcon("double_check", waBlueCheck, size = 14.dp)
                                        }
                                        Text(
                                            text = lastMsg,
                                            color = waMuted,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (thread.unreadCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(waEmerald),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${thread.unreadCount}", color = waBg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(start = 74.dp).height(0.5.dp).background(waDivider))
                        }
                    }
                }
            }
        }
    } else {
        // 100% Discord-faithful AllCord Interface (#1E1F22 rail + #2B2D31 channels + #313338 chat)
        val activeServer = CORD_SERVERS.firstOrNull { it.id == activeServerId } ?: CORD_SERVERS.first()
        val activeChan = CORD_CHANNELS.firstOrNull { it.id == activeChannelId } ?: CORD_CHANNELS.first()
        val channelMsgs = gameState.allCordMessages.filter { it.channelId == activeChannelId }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(dcRail)
                .padding(bottom = 100.dp)
        ) {
            // Compact Discord Top Mode Switcher Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(dcRail)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(dcSidebar)
                            .clickable { showChannelDrawer = !showChannelDrawer }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (showChannelDrawer) "▾ Salons" else "▸ Salons",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        activeServer.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Switcher back to AllWhats
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(dcSidebar)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("allwhats" to "Whats", "allcord" to "AllCord").forEach { (id, lbl) ->
                        val sel = appMode == id
                        val col = if (id == "allwhats") waEmerald else dcBlurple
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) col else Color.Transparent)
                                .clickable { appMode = id }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(lbl, color = if (sel) Color.White else dcMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Main Split Discord Layout: Left Server Rail | Channel Sidebar | Dark Chat View
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Far-Left Server Rail (#1E1F22) with white active indicator bar on far left edge
                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .fillMaxHeight()
                        .background(dcRail)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CORD_SERVERS.forEach { srv ->
                        val sel = srv.id == activeServer.id
                        val sCol = Color(srv.accentHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeServerId = srv.id
                                    if (activeChannelId !in srv.channelIds) {
                                        activeChannelId = srv.channelIds.first()
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Signature white vertical pill indicator on far left edge
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(if (sel) 32.dp else 10.dp)
                                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                    .background(if (sel) Color.White else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(if (sel) 13.dp else 999.dp))
                                    .background(if (sel) sCol else dcSidebar),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(srv.code, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                // Channel Sidebar (#2B2D31)
                if (showChannelDrawer) {
                    Column(
                        modifier = Modifier
                            .width(126.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 14.dp))
                            .background(dcSidebar)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "SALONS TEXTUELS",
                            color = dcMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        CORD_CHANNELS.forEach { ch ->
                            val sel = ch.id == activeChannelId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) Color(0xFF404249) else Color.Transparent)
                                    .clickable { activeChannelId = ch.id }
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                StarzIcon("hash", if (sel) Color.White else dcMuted, size = 12.dp)
                                Text(
                                    ch.label,
                                    color = if (sel) Color.White else dcMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "SALONS VOCAUX",
                            color = dcMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF35373C))
                                .padding(horizontal = 7.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            StarzIcon("volume_on", dcGreen, size = 13.dp)
                            Text("Studio Live", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dcGreen))
                        }
                    }
                }

                // Right Discord Chat Area (#313338)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = if (showChannelDrawer) 0.dp else 14.dp))
                        .background(dcChat)
                ) {
                    // Channel header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(dcChat)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StarzIcon("hash", dcMuted, size = 15.dp)
                        Text(activeChan.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.weight(1f))
                        StarzIcon("users", dcMuted, size = 16.dp)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color(0xFF26272B)))

                    // Discord Channel Messages
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(dcInput),
                                contentAlignment = Alignment.Center
                            ) {
                                StarzIcon("hash", Color.White, size = 20.dp)
                            }
                            Text("Bienvenue dans #${activeChan.label} !", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(activeChan.topic, color = dcMuted, fontSize = 11.5.sp)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF3F4147)))

                        if (channelMsgs.isEmpty()) {
                            Text("Aucun message pour l'instant. Lance la discussion !", color = dcMuted, fontSize = 12.sp)
                        } else {
                            channelMsgs.forEach { msg ->
                                val roleColor = if (msg.senderIsPlayer) dcBlurple else if (msg.senderName.length % 2 == 0) dcGreen else Color(0xFFF0B232)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    StarzGeneratedAvatar(
                                        msg.senderName,
                                        msg.senderName,
                                        accentHex = if (msg.senderIsPlayer) "#5865F2" else "#23A55A",
                                        sizeDp = 34.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                msg.senderName,
                                                color = roleColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (msg.senderIsPlayer) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(dcBlurple)
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text("STAR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                            Text(msg.timeLabel, color = dcMuted, fontSize = 9.5.sp)
                                        }
                                        Text(
                                            msg.text,
                                            color = Color(0xFFDBDEE1),
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Discord Message Composer (#383A40 pill + Blurple Send)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(dcInput)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = cordDraft,
                                onValueChange = { cordDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFFDBDEE1), fontSize = 12.5.sp),
                                cursorBrush = SolidColor(dcBlurple),
                                decorationBox = { inner ->
                                    if (cordDraft.isEmpty()) Text("Envoyer dans #${activeChan.label}", color = dcMuted, fontSize = 12.sp, maxLines = 1)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(dcBlurple)
                                .clickable {
                                    val clean = cordDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        onSendAllCordMessage(activeChannelId, clean)
                                        cordDraft = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("send", Color.White, size = 15.dp)
                        }
                    }
                }
            }
        }
    }
}

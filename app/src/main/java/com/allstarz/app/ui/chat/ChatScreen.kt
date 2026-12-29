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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.allstarz.app.core.model.AllStarzGameState

/**
 * LOT 5 Complete Native Messaging Screen with 10 industry contacts,
 * relationship tracking, smart reply chips, and contextual ChatAiEngine replies.
 */
@Composable
fun ChatScreen(
    gameState: AllStarzGameState,
    onImmersiveChange: (Boolean) -> Unit,
    onSendMessage: (contactId: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var activeContactId by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }

    LaunchedEffect(activeContactId) {
        onImmersiveChange(activeContactId != null)
    }

    val activeThread = gameState.chatThreads.firstOrNull { it.contactId == activeContactId }

    if (activeThread == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Messagerie",
                    color = p.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Contacts industrie, producteurs, labels & médias.",
                    color = p.textSecondary,
                    fontSize = 12.5.sp
                )

                gameState.chatThreads.forEach { thread ->
                    val lastMsg = thread.messages.lastOrNull()?.text ?: thread.contactRole
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        onClick = { activeContactId = thread.contactId },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(p.accentGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = thread.contactName.take(2).uppercase(),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(thread.contactName, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Aff. ${thread.relationship}%", color = p.accentSky, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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
        }
    } else {
        val suggestions = remember(activeThread.contactId, gameState.artist.dayOffset, gameState.dramaEngine.activeMajor) {
            ChatAiEngine.getSmartSuggestions(activeThread.archetype, gameState)
        }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(p.bgPage)
                .statusBarsPadding()
                .navigationBarsPadding()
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeThread.contactName, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${activeThread.contactRole} · Relation ${activeThread.relationship}%", color = p.accentSky, fontSize = 11.sp)
                    }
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
                                    .background(if (msg.senderIsPlayer) p.accentPrimary else p.glassSubtleBg)
                                    .border(1.dp, if (msg.senderIsPlayer) Color.Transparent else p.glassBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = if (msg.senderIsPlayer) Color.White else p.textPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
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
                            Text(s, color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
                            cursorBrush = SolidColor(p.accentPrimary),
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
                            .background(p.accentPrimary)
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
    }
}

package com.allstarz.app.ui.apps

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState

/**
 * Full Native All GPT Strategic Career Assistant:
 * Multi-conversations | Historique | Recherche | Suggestions |
 * Explicit visual separation between Real Career Data vs Strategic Advice.
 */
@Composable
fun AllGptApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onNewThread: (title: String) -> Unit,
    onSendPrompt: (threadId: String, prompt: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF38BDF8)
    var activeTab by remember { mutableStateOf("chat") }
    var selectedThreadId by remember(gameState.gptThreads) { mutableStateOf(gameState.gptThreads.firstOrNull()?.id ?: "") }
    var prompt by remember { mutableStateOf("") }
    var historySearch by remember { mutableStateOf("") }

    val activeThread = gameState.gptThreads.firstOrNull { it.id == selectedThreadId } ?: gameState.gptThreads.firstOrNull()
    val tabs = listOf(
        AppTabItem("chat", "Chat", "sparkles"),
        AppTabItem("history", "Historique", "newspaper")
    )

    StarzAppChrome(
        title = "All GPT",
        subtitle = "Conseiller carrière · Données réelles du jeu",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack,
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it },
        headerAction = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .clickable {
                        onNewThread("Session ${gameState.gptThreads.size + 1}")
                        activeTab = "chat"
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("+ Nouveau", color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    ) {
        when (activeTab) {
            "chat" -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val msgs = activeThread?.messages.orEmpty()
                        if (msgs.isEmpty()) {
                            StarzEmptyState("sparkles", "Pose ta première question", "All GPT distingue tes données réelles de ses recommandations.", accent)
                        } else {
                            msgs.forEach { m ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (m.fromPlayer) Alignment.End else Alignment.Start
                                ) {
                                    if (!m.fromPlayer && m.dataSummary.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 4.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(p.accentEmerald.copy(alpha = 0.16f))
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text("DONNÉES DU JEU · ${m.dataSummary}", color = p.accentEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    LiquidGlassCard(
                                        cornerRadius = 18.dp,
                                        highlighted = m.fromPlayer,
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (!m.fromPlayer) {
                                                Text("CONSEIL STRATÉGIQUE", color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Text(m.text, color = p.textPrimary, fontSize = 12.5.sp, lineHeight = 18.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("Comment gagner plus d'argent ?", "Comment entrer dans le Top Charts ?", "Gérer un bad buzz").forEach { q ->
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    onClick = { activeThread?.id?.let { id -> onSendPrompt(id, q) } },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(q, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
                            BasicTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                singleLine = true,
                                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(accent),
                                decorationBox = { inner ->
                                    if (prompt.isEmpty()) Text("Pose une question stratégie…", color = p.textMuted, fontSize = 12.sp)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .clickable {
                                    if (prompt.isNotBlank() && activeThread != null) {
                                        onSendPrompt(activeThread.id, prompt.trim())
                                        prompt = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("send", Color.White, size = 18.dp, strokeWidthDp = 2.2f)
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppSearchField(historySearch, { historySearch = it }, "Rechercher dans tes conversations…")
                    gameState.gptThreads
                        .filter { historySearch.isBlank() || it.title.contains(historySearch, true) || it.messages.any { m -> m.text.contains(historySearch, true) } }
                        .forEach { th ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 17.dp,
                                highlighted = th.id == activeThread?.id,
                                onClick = { selectedThreadId = th.id; activeTab = "chat" },
                                contentPadding = PaddingValues(13.dp)
                            ) {
                                Column {
                                    Text(th.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${th.messages.size} message(s) · Jour ${th.createdDay + 1}", color = p.textMuted, fontSize = 10.5.sp)
                                }
                            }
                        }
                }
            }
        }
    }
}

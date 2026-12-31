package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState

/**
 * Full Native All GPT App — Google Gemini Mobile Dark App UI.
 */
@Composable
fun AllGptApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onNewThread: (title: String) -> Unit,
    onSendPrompt: (threadId: String, prompt: String) -> Unit
) {
    val bgRoot = Color(0xFF131314)
    val bgSurface = Color(0xFF1E1F20)
    val bgChip = Color(0xFF282A2C)
    val geminiBlue = Color(0xFFA8C7FA)
    val geminiGradient = Brush.linearGradient(
        listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570))
    )
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf("chat") } // chat | history
    var selectedThreadId by remember(gameState.gptThreads) { mutableStateOf(gameState.gptThreads.firstOrNull()?.id ?: "") }
    var prompt by remember { mutableStateOf("") }
    var historySearch by remember { mutableStateOf("") }
    var copiedMsgId by remember { mutableStateOf<String?>(null) }

    val activeThread = gameState.gptThreads.firstOrNull { it.id == selectedThreadId } ?: gameState.gptThreads.firstOrNull()
    val suggestions = listOf(
        "Écrire un couplet hit" to "Écris-moi un couplet hit adapté à mon style musical et à mes stats actuelles.",
        "Stratégie de sortie d'album" to "Quelle est la meilleure stratégie pour lancer mon prochain album et entrer dans les charts ?",
        "Analyser mes stats" to "Analyse mes performances actuelles (streams, cash, charts) et donne-moi les priorités.",
        "Préparer un clash" to "Comment gérer un bad buzz ou préparer une réplique sur AllX ?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimalist Gemini Top Bar (History/Back | "All GPT • Gemini" Pill | User Avatar)
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bgSurface)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", Color(0xFFE3E3E3), size = 16.dp)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bgSurface)
                        .clickable { activeTab = if (activeTab == "chat") "history" else "chat" },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("newspaper", if (activeTab == "history") geminiBlue else Color(0xFFE3E3E3), size = 16.dp)
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bgSurface)
                    .border(1.dp, borderSubtle, RoundedCornerShape(999.dp))
                    .clickable { activeTab = "chat" }
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarzIcon("sparkles", geminiBlue, size = 14.dp)
                Text(
                    text = if (isOnline) "All GPT • Gemini Live" else "All GPT • Gemini",
                    color = Color(0xFFE3E3E3),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            InitialsAvatar(gameState.artist.stageName, Color(0xFF4285F4), sizeDp = 34)
        }

        if (activeTab == "chat") {
            val msgs = activeThread?.messages.orEmpty()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (msgs.isEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    // Gemini Blue-Violet-Coral Gradient Greeting
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Bonjour, ${gameState.artist.stageName}",
                            style = TextStyle(
                                brush = geminiGradient,
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            )
                        )
                        Text(
                            text = "Comment puis-je booster ta carrière aujourd'hui ?",
                            color = Color(0xFF9AA0A6),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 28.sp
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Horizontal Dark Suggestion Cards Carousel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        suggestions.forEach { (title, fullPrompt) ->
                            Column(
                                modifier = Modifier
                                    .width(176.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(bgSurface)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                                    .clickable {
                                        activeThread?.id?.let { id -> onSendPrompt(id, fullPrompt) }
                                    }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = Color(0xFFE3E3E3),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 19.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(bgChip),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("sparkles", geminiBlue, size = 16.dp)
                                }
                            }
                        }
                    }
                } else {
                    msgs.forEachIndexed { idx, m ->
                        if (m.fromPlayer) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 310.dp)
                                        .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                                        .background(bgChip)
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(m.text, color = Color(0xFFE3E3E3), fontSize = 13.5.sp, lineHeight = 19.sp)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F2A44)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("sparkles", geminiBlue, size = 14.dp)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (m.dataSummary.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "DONNÉES DU JEU · ${m.dataSummary}",
                                                color = Color(0xFF34D399),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = m.text,
                                        color = Color(0xFFE3E3E3),
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    )
                                    // Copy & Regenerate Action Buttons
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    clipboard.setText(AnnotatedString(m.text))
                                                    copiedMsgId = "${idx}_${m.text.take(8)}"
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StarzIcon("copy", Color(0xFF9AA0A6), size = 14.dp)
                                            Text(
                                                text = if (copiedMsgId == "${idx}_${m.text.take(8)}") "Copié" else "Copier",
                                                color = Color(0xFF9AA0A6),
                                                fontSize = 11.sp
                                            )
                                        }
                                        val lastUserPrompt = msgs.take(idx).lastOrNull { it.fromPlayer }?.text
                                        if (lastUserPrompt != null && activeThread != null) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { onSendPrompt(activeThread.id, lastUserPrompt) }
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StarzIcon("rotate", Color(0xFF9AA0A6), size = 14.dp)
                                                Text("Régénérer", color = Color(0xFF9AA0A6), fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Rounded Bottom Gemini Pill Input (+ | Demander à All GPT | Mic | Send)
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(bgSurface)
                    .border(1.dp, borderSubtle, RoundedCornerShape(28.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bgChip)
                        .clickable {
                            onNewThread("Session ${gameState.gptThreads.size + 1}")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("plus", Color(0xFFE3E3E3), size = 16.dp)
                }

                Box(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(geminiBlue),
                        decorationBox = { inner ->
                            if (prompt.isEmpty()) Text("Demander à All GPT", color = Color(0xFF9AA0A6), fontSize = 13.5.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (prompt.isBlank()) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                activeThread?.id?.let { id -> onSendPrompt(id, suggestions.first().second) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("mic", Color(0xFFE3E3E3), size = 17.dp)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (prompt.isNotBlank()) Color(0xFF4285F4) else bgChip)
                        .clickable {
                            if (prompt.isNotBlank() && activeThread != null) {
                                onSendPrompt(activeThread.id, prompt.trim())
                                prompt = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("send", Color.White, size = 16.dp)
                }
            }
        } else {
            // Conversation History Drawer View
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Discussions récentes", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF4285F4))
                            .clickable {
                                onNewThread("Session ${gameState.gptThreads.size + 1}")
                                activeTab = "chat"
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+ Nouvelle", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                AppSearchField(historySearch, { historySearch = it }, "Rechercher dans tes conversations…")

                gameState.gptThreads
                    .filter { historySearch.isBlank() || it.title.contains(historySearch, true) || it.messages.any { m -> m.text.contains(historySearch, true) } }
                    .forEach { th ->
                        val selected = th.id == activeThread?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgSurface)
                                .border(1.dp, if (selected) geminiBlue.copy(alpha = 0.6f) else borderSubtle, RoundedCornerShape(16.dp))
                                .clickable { selectedThreadId = th.id; activeTab = "chat" }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(th.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${th.messages.size} message(s) · Jour ${th.createdDay + 1}", color = Color(0xFF9AA0A6), fontSize = 11.sp)
                            }
                            StarzIcon("sparkles", if (selected) geminiBlue else Color(0xFF9AA0A6), size = 16.dp)
                        }
                    }
            }
        }
    }
}

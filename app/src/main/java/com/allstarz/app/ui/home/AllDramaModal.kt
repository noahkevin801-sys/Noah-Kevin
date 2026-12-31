package com.allstarz.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.design.StarzSelectablePill
import com.allstarz.app.core.engine.DramaCatalog
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.core.model.DramaEvent
import com.allstarz.app.core.model.DramaState
import com.allstarz.app.ui.apps.InitialsAvatar

/**
 * Full Native AllDrama Crisis & Tabloid Buzz Modal — TMZ / The Shade Room Urgent Breaking Style.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllDramaCrisisModal(
    dramaState: DramaState,
    commManagerHired: Boolean,
    onChooseEscalation: (String) -> Unit,
    onChoosePeak: (String) -> Unit,
    onSubmitStatement: (toneId: String, text: String) -> Unit,
    onVerifyClues: (Set<String>) -> Unit,
    onResolveImpersonation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    val major = dramaState.activeMajor
    val minor = dramaState.activeMinor
    val activeEvent: DramaEvent? = major ?: minor

    val bgTabloid = Color(0xFF09090B)
    val bgCard = Color(0xFF141419)
    val tmzRed = Color(0xFFDC2626)
    val tmzYellow = Color(0xFFFACC15)

    var selectedTone by remember { mutableStateOf(DramaCatalog.STATEMENT_TONES.first().id) }
    var statementText by remember { mutableStateOf("") }
    var selectedClues by remember { mutableStateOf(setOf<String>()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 14.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(bgTabloid)
                    .border(1.5.dp, tmzRed.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // TMZ / The Shade Room Urgent Breaking Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tmzRed)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tmzYellow)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("BREAKING NEWS", color = Color.Black, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            text = "BUZZ & CLASHS",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("close", Color.White, size = 15.dp)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeEvent == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgCard)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                .padding(15.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("ALERTE MÉDIAS · CALME PLAT", color = tmzYellow, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text(
                                    text = "Aucun scandale ni clash en cours.",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Crises résolues : ${dramaState.stats.totalCrises} · Badges débloqués : ${dramaState.badges.size}/${DramaCatalog.DRAMA_BADGES.size}",
                                    color = Color(0xFF9A9AA6),
                                    fontSize = 12.sp
                                )
                            }
                        }
                        return@Column
                    }

                    val threshold = DramaEngine.getBuzzThreshold(activeEvent.buzzMeter)
                    val phaseInfo = DramaCatalog.PHASE_DEFS.firstOrNull { it.id == activeEvent.currentPhase }

                    // Red Breaking News Headline Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgCard)
                            .border(1.dp, tmzRed.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${activeEvent.hashtag.uppercase()} · PHASE ${activeEvent.currentPhase}/4 (${phaseInfo?.label.orEmpty()})",
                            color = tmzYellow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = activeEvent.title.uppercase(),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = activeEvent.summary,
                            color = Color(0xFFD4D4DE),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }

                    // Face-to-Face "VS" Card + Buzz / Polémique Meter
                    val leftName = activeEvent.artistName.ifBlank { "Toi" }
                    val rightName = activeEvent.rivalName.ifBlank { activeEvent.originChannel.ifBlank { "Médias" } }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgCard)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                InitialsAvatar(leftName, Color(0xFF38BDF8), sizeDp = 52)
                                Text(leftName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${activeEvent.supportersPct}% soutien", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tmzYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("VS", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                InitialsAvatar(rightName, tmzRed, sizeDp = 52)
                                Text(rightName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${activeEvent.detractorsPct}% hostiles", color = Color(0xFFF87171), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Buzz / Polémique Thermometer Bar
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("JAUGE DE BUZZ / POLÉMIQUE", color = Color(0xFF9A9AA6), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("${threshold.label} (${activeEvent.buzzMeter}/100)", color = tmzYellow, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((activeEvent.buzzMeter / 100f).coerceIn(0.06f, 1f))
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tmzRed)
                                )
                            }
                        }
                    }

                    // Quick Direct Player Reactions ("Répondre par un clash" | "Ignorer" | "Démentir sur AllX")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tmzRed)
                                .clickable {
                                    if (major != null && major.escalationChoice == null) {
                                        val clashId = DramaCatalog.ESCALATION_DECISIONS.firstOrNull {
                                            it.id.contains("attack", true) || it.id.contains("clash", true) || it.id.contains("reply", true)
                                        }?.id ?: DramaCatalog.ESCALATION_DECISIONS.first().id
                                        onChooseEscalation(clashId)
                                    } else {
                                        val toneId = DramaCatalog.STATEMENT_TONES.lastOrNull()?.id ?: selectedTone
                                        onSubmitStatement(toneId, "Réplique directe contre $rightName sur les réseaux !")
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Répondre (Clash)", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }

                        Box(
                            modifier = Modifier
                                .weight(0.8f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgCard)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable {
                                    if (major != null && major.escalationChoice == null) {
                                        val ignoreId = DramaCatalog.ESCALATION_DECISIONS.firstOrNull {
                                            it.id.contains("ignore", true) || it.id.contains("silence", true)
                                        }?.id ?: DramaCatalog.ESCALATION_DECISIONS.last().id
                                        onChooseEscalation(ignoreId)
                                    } else {
                                        onDismiss()
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Ignorer", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tmzYellow)
                                .clickable {
                                    if (activeEvent.statement == null) {
                                        onSubmitStatement(selectedTone, "Démenti officiel publié sur AllX : ces rumeurs sont infondées.")
                                    } else {
                                        onDismiss()
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Démentir AllX", color = Color.Black, fontSize = 10.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                    }

                    // Major Bad Buzz Decision Flow
                    if (major != null) {
                        if (major.escalationChoice == null) {
                            Text(
                                text = "1RE DÉCISION · ESCALADE",
                                color = tmzYellow,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black
                            )
                            DramaCatalog.ESCALATION_DECISIONS.forEach { opt ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgCard)
                                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                                        .clickable { onChooseEscalation(opt.id) }
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(opt.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(opt.badge, color = tmzYellow, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                        }
                                        Text(opt.desc, color = Color(0xFFD4D4DE), fontSize = 11.5.sp)
                                        Text(opt.preview, color = Color(0xFF9A9AA6), fontSize = 10.5.sp)
                                    }
                                }
                            }
                        } else if (major.peakChoice == null) {
                            Text(
                                text = "2E DÉCISION · PIC MÉDIATIQUE",
                                color = tmzYellow,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black
                            )
                            DramaCatalog.PEAK_DECISIONS[major.escalationChoice].orEmpty().forEach { opt ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgCard)
                                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                                        .clickable { onChoosePeak(opt.id) }
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(opt.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(opt.desc, color = Color(0xFFD4D4DE), fontSize = 11.5.sp)
                                        Text(opt.preview, color = Color(0xFF9A9AA6), fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Impersonation Verification & Actions
                    if (major == null && minor != null) {
                        Text(
                            text = "VÉRIFICATION D'INDICES (${minor.fakeAccount?.handle ?: ""})",
                            color = tmzYellow,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DramaCatalog.VERIFICATION_CLUES.forEach { clue ->
                                val picked = selectedClues.contains(clue.id)
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    priority = picked,
                                    onClick = {
                                        selectedClues = if (picked) selectedClues - clue.id else selectedClues + clue.id
                                    },
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(clue.label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text("${clue.weight} pt", color = tmzYellow, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tmzRed)
                                    .clickable { onVerifyClues(selectedClues) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (minor.verificationDone) "Usurpation vérifiée (${minor.verificationScore} pts)" else "Vérifier les indices",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Text(
                            text = "ACTIONS CONTRE L'USURPATION",
                            color = tmzYellow,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        DramaCatalog.IMPERSONATION_DECISIONS.forEach { opt ->
                            val enabled = !opt.requiresComm || commManagerHired
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgCard)
                                    .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                                    .then(if (enabled) Modifier.clickable { onResolveImpersonation(opt.id) } else Modifier)
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(opt.label, color = if (enabled) Color.White else p.textMuted, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(opt.badge, color = tmzYellow, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(opt.desc, color = Color(0xFFD4D4DE), fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Official Statement Composer
                    if (activeEvent.statement == null) {
                        Text(
                            text = "COMMUNIQUÉ OFFICIEL (ALLPRESS / ALLX)",
                            color = tmzYellow,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DramaCatalog.STATEMENT_TONES.forEach { tone ->
                                StarzSelectablePill(
                                    text = tone.label,
                                    selected = selectedTone == tone.id,
                                    onClick = { selectedTone = tone.id }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgCard)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = statementText,
                                onValueChange = { if (it.length <= 260) statementText = it },
                                cursorBrush = SolidColor(tmzYellow),
                                textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (statementText.isEmpty()) {
                                        Text("Rédige ta déclaration publique…", color = Color(0xFF8E8E98), fontSize = 11.5.sp)
                                    }
                                    inner()
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tmzRed)
                                .clickable { onSubmitStatement(selectedTone, statementText) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("PUBLIER LE COMMUNIQUÉ", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    // Live Reactions Feed
                    if (activeEvent.generatedPosts.isNotEmpty()) {
                        Text(
                            text = "RÉACTIONS À CHAUD (${activeEvent.generatedPosts.size})",
                            color = tmzYellow,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        activeEvent.generatedPosts.take(4).forEach { post ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgCard)
                                    .padding(11.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${post.authorName} · ${post.authorHandle}", color = tmzYellow, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(post.text, color = Color(0xFFE2E2EA), fontSize = 12.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.design.StarzSelectablePill
import com.allstarz.app.core.engine.DramaCatalog
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.core.model.DramaEvent
import com.allstarz.app.core.model.DramaState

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
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = 700.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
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
                                text = "AllDrama Engine 1.1",
                                color = p.accentRose,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = activeEvent?.title ?: "Aucune crise active",
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassSubtleBorder, CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("close", p.textPrimary, size = 16.dp)
                        }
                    }

                    if (activeEvent == null) {
                        LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Climat médiatique calme.",
                                    color = p.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Crises résolues : ${dramaState.stats.totalCrises} · Badges débloqués : ${dramaState.badges.size}/${DramaCatalog.DRAMA_BADGES.size}",
                                    color = p.textMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        return@Column
                    }

                    val threshold = DramaEngine.getBuzzThreshold(activeEvent.buzzMeter)
                    val phaseInfo = DramaCatalog.PHASE_DEFS.firstOrNull { it.id == activeEvent.currentPhase }

                    // Buzz meter + phase bar
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), priority = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${activeEvent.hashtag} · Phase ${activeEvent.currentPhase}/4 (${phaseInfo?.label ?: ""})",
                                    color = p.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${threshold.label} (${activeEvent.buzzMeter})",
                                    color = Color(threshold.colorHex),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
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
                                        .fillMaxWidth((activeEvent.buzzMeter / 100f).coerceIn(0.05f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(threshold.colorHex))
                                )
                            }
                            Text(
                                text = activeEvent.summary,
                                color = p.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Major Bad Buzz Decision Flow
                    if (major != null) {
                        if (major.escalationChoice == null) {
                            Text(
                                text = "1re Décision · Escalade",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            DramaCatalog.ESCALATION_DECISIONS.forEach { opt ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onChooseEscalation(opt.id) },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(opt.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(opt.badge, color = p.accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(opt.desc, color = p.textSecondary, fontSize = 11.5.sp)
                                        Text(opt.preview, color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        } else if (major.peakChoice == null) {
                            Text(
                                text = "2e Décision · Pic médiatique",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            DramaCatalog.PEAK_DECISIONS[major.escalationChoice].orEmpty().forEach { opt ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onChoosePeak(opt.id) },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(opt.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(opt.desc, color = p.textSecondary, fontSize = 11.5.sp)
                                        Text(opt.preview, color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Impersonation Verification & Actions
                    if (major == null && minor != null) {
                        Text(
                            text = "Vérification d’indices (${minor.fakeAccount?.handle ?: ""})",
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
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
                                        Text(clue.label, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text("${clue.weight} pt", color = p.accentSky, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.accentPrimary)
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
                            text = "Actions contre l’usurpation",
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        DramaCatalog.IMPERSONATION_DECISIONS.forEach { opt ->
                            val enabled = !opt.requiresComm || commManagerHired
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = if (enabled) ({ onResolveImpersonation(opt.id) }) else null,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(opt.label, color = if (enabled) p.textPrimary else p.textMuted, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(opt.badge, color = p.accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(opt.desc, color = p.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Official statement composer
                    if (activeEvent.statement == null) {
                        Text(
                            text = "Communiqué officiel (AllPress)",
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.inputBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = statementText,
                                onValueChange = { if (it.length <= 260) statementText = it },
                                cursorBrush = SolidColor(p.accentPrimary),
                                textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (statementText.isEmpty()) {
                                        Text("Écris ton message (ou laisse vide pour un communiqué standard)…", color = p.textMuted, fontSize = 11.5.sp)
                                    }
                                    inner()
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentGradient)
                                .clickable { onSubmitStatement(selectedTone, statementText) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Publier le communiqué", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Live reaction feed preview
                    if (activeEvent.generatedPosts.isNotEmpty()) {
                        Text(
                            text = "Réactions en direct (${activeEvent.generatedPosts.size})",
                            color = p.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        activeEvent.generatedPosts.take(4).forEach { post ->
                            LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${post.authorName} · ${post.authorHandle}", color = p.accentSky, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(post.text, color = p.textSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.allstarz.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.AssetOrUriImage
import com.allstarz.app.core.design.DayWeekMonthPillButton
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzSelectablePill
import com.allstarz.app.core.engine.DifficultyEngine
import com.allstarz.app.core.model.DifficultyLevel
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Exact onboarding creation screen using original `ARTIST_AVATARS` (6 JPGs),
 * 10 `GENRES`, and 3 `ORIGINS` from `script.js` lines 61-99.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingLot1Screen(
    onStartCareer: (stageName: String, genreId: String, originId: String, avatarUrl: String, difficulty: DifficultyLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var stageName by remember { mutableStateOf("Nova") }
    var selectedGenreId by remember { mutableStateOf(Lot1Catalog.GENRES.first().id) }
    var selectedOriginId by remember { mutableStateOf(Lot1Catalog.ORIGINS.first().id) }
    var selectedAvatar by remember { mutableStateOf(Lot1Catalog.ARTIST_AVATARS.first().assetPath) }
    var selectedDifficulty by remember { mutableStateOf(DifficultyLevel.NORMAL) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ALL STARZ",
                        color = p.accentPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Crée ton artiste",
                        color = p.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Tu commences à 16 ans, le 30 Octobre 2026, prêt à bâtir ta légende.",
                        color = p.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                // Stage Name Input
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Nom de scène",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(p.inputBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            BasicTextField(
                                value = stageName,
                                onValueChange = { if (it.length <= 28) stageName = it },
                                singleLine = true,
                                cursorBrush = SolidColor(p.accentPrimary),
                                textStyle = TextStyle(
                                    color = p.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (stageName.isEmpty()) {
                                        Text(
                                            text = "Ex : Nova, Kael, Aya…",
                                            color = p.textMuted,
                                            fontSize = 15.sp
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }
                }

                // 6 Original Portraits Grid
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Portrait de l’artiste",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Lot1Catalog.ARTIST_AVATARS.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { avatar ->
                                    val selected = selectedAvatar == avatar.assetPath
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (selected) p.accentPrimary.copy(alpha = 0.16f) else p.glassSubtleBg)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) p.accentPrimary else p.glassSubtleBorder,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable { selectedAvatar = avatar.assetPath }
                                            .padding(5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        AssetOrUriImage(
                                            pathOrUri = avatar.assetPath,
                                            contentDescription = avatar.label,
                                            fallbackInitials = stageName.ifBlank { "AS" },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Text(
                                            text = avatar.label,
                                            color = if (selected) p.accentPrimary else p.textSecondary,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 10 Original Genres
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Style musical principal",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Lot1Catalog.GENRES.forEach { genre ->
                                StarzSelectablePill(
                                    text = genre.name,
                                    selected = selectedGenreId == genre.id,
                                    onClick = { selectedGenreId = genre.id }
                                )
                            }
                        }
                        Lot1Catalog.GENRES.firstOrNull { it.id == selectedGenreId }?.let { activeGenre ->
                            Text(
                                text = activeGenre.tagline,
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                // 3 Original Origins
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Origine de carrière",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Lot1Catalog.ORIGINS.forEach { origin ->
                            val selected = selectedOriginId == origin.id
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                priority = selected,
                                onClick = { selectedOriginId = origin.id },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = origin.name,
                                            color = p.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = Lot1Catalog.formatCurrencyEuro(origin.startingCash),
                                            color = if (selected) p.accentPrimary else p.accentEmerald,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = origin.description,
                                        color = p.textSecondary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )
                                    Text(
                                        text = origin.perkLabel,
                                        color = p.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // 5-Level Difficulty Selector
                val activeDiffCfg = DifficultyEngine.configFor(selectedDifficulty)
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Difficulté de carrière",
                                color = p.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = selectedDifficulty.label,
                                color = p.accentPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        DifficultyLevel.entries.forEach { level ->
                            val selected = selectedDifficulty == level
                            val cfg = DifficultyEngine.configFor(level)
                            val originBase = Lot1Catalog.ORIGINS.firstOrNull { it.id == selectedOriginId }?.startingCash ?: 5000L
                            val previewCash = max(500L, (originBase * cfg.startingCashMult).roundToLong())
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                priority = selected,
                                onClick = { selectedDifficulty = level },
                                contentPadding = PaddingValues(11.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${level.label} (${level.subtitle})",
                                            color = p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = Lot1Catalog.formatCurrencyEuro(previewCash),
                                            color = if (selected) p.accentPrimary else p.accentEmerald,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = level.description,
                                        color = p.textSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }

                DayWeekMonthPillButton(
                    text = "Commencer (${selectedDifficulty.subtitle} · ${Lot1Catalog.formatCurrencyEuro(max(500L, ((Lot1Catalog.ORIGINS.firstOrNull { it.id == selectedOriginId }?.startingCash ?: 5000L) * activeDiffCfg.startingCashMult).roundToLong()))})",
                    onClick = {
                        onStartCareer(
                            stageName.ifBlank { "Nova" },
                            selectedGenreId,
                            selectedOriginId,
                            selectedAvatar,
                            selectedDifficulty
                        )
                    },
                    minHeight = 54.dp,
                    fontSizeSp = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

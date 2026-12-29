package com.allstarz.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.AllStarzColorTheme
import com.allstarz.app.core.design.AllStarzUiStyle
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.ui.lot1.Lot1UiState

/**
 * Live theme & UI style selector (8 themes + Light/Dark + Liquid Glass / Dark Premium)
 * persisted immediately to DataStore in LOT 1.
 */
@Composable
fun ThemeSettingsPreviewScreen(
    state: Lot1UiState,
    onSelectTheme: (AllStarzColorTheme) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectUiStyle: (AllStarzUiStyle) -> Unit,
    onResetCareer: () -> Unit,
    onImportLegacyJson: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Paramètres",
                    color = p.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Apparence, style d’interface et 8 thèmes natifs All Starz.",
                    color = p.textSecondary,
                    fontSize = 12.5.sp
                )
            }

            // UI Style: Liquid Glass vs Dark Premium
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Style d’interface",
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    AllStarzUiStyle.entries.forEach { style ->
                        val selected = state.uiStyle == style
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            priority = selected,
                            onClick = { onSelectUiStyle(style) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${style.displayName} · ${style.badge}",
                                        color = p.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = style.description,
                                        color = p.textMuted,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(p.accentPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon("check", Color.White, size = 14.dp, strokeWidthDp = 2.6f)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dark Mode Toggle
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mode sombre",
                            color = p.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (state.uiStyle == AllStarzUiStyle.DARK_PREMIUM) {
                                "Toujours actif en mode Dark Premium"
                            } else {
                                "Bascule instantanée clair / sombre"
                            },
                            color = p.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.darkMode || state.uiStyle == AllStarzUiStyle.DARK_PREMIUM,
                        enabled = state.uiStyle != AllStarzUiStyle.DARK_PREMIUM,
                        onCheckedChange = onToggleDarkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = p.accentPrimary
                        )
                    )
                }
            }

            // 8 Exact Color Themes
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Thèmes de couleurs (8)",
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    AllStarzColorTheme.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { theme ->
                                val selected = state.colorTheme == theme
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 18.dp,
                                    priority = selected,
                                    onClick = { onSelectTheme(theme) },
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(theme.preview1, theme.preview2, theme.preview3)
                                                    )
                                                )
                                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = theme.displayName,
                                                color = p.textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = theme.subtitle,
                                                color = p.textMuted,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legacy web save JSON importer (native migration without WebView)
            if (onImportLegacyJson != null) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    onClick = { showImportDialog = true },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Importer une sauvegarde Web (JSON)",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Migre automatiquement une sauvegarde all_starz_vanilla_save_v1 vers Room.",
                                color = p.textMuted,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.accentPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon(
                                name = "upload",
                                tint = p.accentPrimary,
                                size = 16.dp,
                                strokeWidthDp = 2.2f
                            )
                        }
                    }
                }
            }

            // Reset career action
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onResetCareer),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Nouvelle carrière (réinitialiser l’onboarding)",
                        color = p.accentRose,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showImportDialog && onImportLegacyJson != null) {
        var validationError by remember { mutableStateOf<String?>(null) }

        Dialog(
            onDismissRequest = {
                showImportDialog = false
                validationError = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(),
                    cornerRadius = 28.dp,
                    highlighted = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Importer une sauvegarde Web",
                            color = p.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "Colle ici le contenu JSON exporté depuis l’ancienne version Web (clé all_starz_vanilla_save_v1).",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 240.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(18.dp))
                                .padding(12.dp)
                        ) {
                            if (importJsonText.isEmpty()) {
                                Text(
                                    text = "{\"artist\": { ... }}",
                                    color = p.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                            BasicTextField(
                                value = importJsonText,
                                onValueChange = {
                                    importJsonText = it
                                    validationError = null
                                },
                                textStyle = TextStyle(
                                    color = p.textPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                ),
                                cursorBrush = SolidColor(p.accentPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 116.dp, max = 216.dp)
                                    .verticalScroll(rememberScrollState())
                            )
                        }

                        validationError?.let { errorText ->
                            Text(
                                text = errorText,
                                color = p.accentRose,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 999.dp,
                                onClick = {
                                    showImportDialog = false
                                    validationError = null
                                },
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Annuler",
                                        color = p.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.accentPrimary)
                                    .clickable {
                                        val trimmed = importJsonText.trim()
                                        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
                                            validationError = "Le JSON doit commencer par { et se terminer par }."
                                        } else {
                                            onImportLegacyJson(trimmed)
                                            importJsonText = ""
                                            validationError = null
                                            showImportDialog = false
                                        }
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Importer",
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
    }
}

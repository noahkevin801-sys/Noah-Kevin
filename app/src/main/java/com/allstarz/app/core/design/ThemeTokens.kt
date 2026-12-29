package com.allstarz.app.core.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AllStarzUiStyle(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String
) {
    LIQUID_GLASS(
        "liquid_glass",
        "Liquid Glass",
        "Translucide & Fluide",
        "Surfaces vitrées, reflets lumineux, profondeur et effets de transparence."
    ),
    DARK_PREMIUM(
        "dark_premium",
        "Dark Premium",
        "Sobre & Luxueux",
        "Noir profond, bleu nuit, gris anthracite opaque, bordures fines et bleu électrique."
    );

    companion object {
        fun fromId(id: String?): AllStarzUiStyle =
            entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
    }
}

enum class AllStarzColorTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val preview1: Color,
    val preview2: Color,
    val preview3: Color
) {
    LIGHT("light", "Clair", "Verre clair lumineux", Color(0xFF9333EA), Color(0xFF7C3AED), Color(0xFFE2E8F0)),
    DARK("dark", "Sombre", "Obsidienne profonde #050508", Color(0xFF9333EA), Color(0xFF7C3AED), Color(0xFF050508)),
    ROYAL_PURPLE("royal_purple", "Royal Purple", "Violet impérial & néon", Color(0xFF9333EA), Color(0xFF6D28D9), Color(0xFFC084FC)),
    GOLD_LUXURY("gold_luxury", "Gold Luxury", "Or champagne & prestige", Color(0xFFD97706), Color(0xFFB45309), Color(0xFFFBBF24)),
    OCEAN_BLUE("ocean_blue", "Ocean Blue", "Bleu profond & horizon", Color(0xFF0284C7), Color(0xFF1D4ED8), Color(0xFF38BDF8)),
    EMERALD("emerald", "Emerald", "Émeraude vive & studio", Color(0xFF10B981), Color(0xFF047857), Color(0xFF6EE7B7)),
    CRIMSON("crimson", "Crimson", "Rubis scénique & énergie", Color(0xFFE11D48), Color(0xFFBE123C), Color(0xFFFB7185)),
    LAVENDER("lavender", "Lavender", "Lavande douce & cristal", Color(0xFF8B5CF6), Color(0xFF7C3AED), Color(0xFFDDD6FE));

    val isLightOnly: Boolean get() = this == LIGHT

    companion object {
        fun fromId(id: String?): AllStarzColorTheme =
            entries.firstOrNull { it.id == id } ?: ROYAL_PURPLE
    }
}

/**
 * Exact Kotlin port of `style.css` design tokens (`:root`, `html.dark`, 6 color themes Light+Dark,
 * and `html[data-ui-style="dark_premium"]`).
 */
data class StarzPalette(
    val isDark: Boolean,
    val uiStyle: AllStarzUiStyle,
    val colorTheme: AllStarzColorTheme,
    val bgPage: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val glassBgStart: Color,
    val glassBgMid: Color,
    val glassBgEnd: Color,
    val glassBorder: Color,
    val glassSheenTop: Color,
    val glassSheenMid: Color,
    val glassSubtleBg: Color,
    val glassSubtleBorder: Color,
    val glassDockTop: Color,
    val glassDockBottom: Color,
    val hairline: Color,
    val inputBg: Color,
    val accentPrimary: Color,
    val accentPrimaryHover: Color,
    val accentSky: Color,
    val accentEmerald: Color,
    val accentAmber: Color,
    val accentRose: Color,
    val themeAccent1: Color,
    val themeAccent2: Color,
    val themeAccent3: Color,
    val themeGlow: Color,
    val orbA: Color,
    val orbB: Color,
    val orbC: Color,
    val dockActiveBg: Color,
    val dockActiveBorder: Color,
    val statTrackBg: Color,
    val statTrackBorder: Color,
    val electricBlue: Color = Color(0xFF3B82F6),
    val electricBlueBright: Color = Color(0xFF60A5FA),
) {
    val isDarkPremium: Boolean get() = uiStyle == AllStarzUiStyle.DARK_PREMIUM

    val glassBrush: Brush
        get() = Brush.linearGradient(listOf(glassBgStart, glassBgMid, glassBgEnd))

    val glassSheenBrush: Brush
        get() = Brush.verticalGradient(
            0f to glassSheenTop,
            0.24f to glassSheenMid,
            0.58f to Color.Transparent,
            1f to Color.Transparent
        )

    val dockBrush: Brush
        get() = Brush.verticalGradient(listOf(glassDockTop, glassDockBottom))

    val accentGradient: Brush
        get() = Brush.linearGradient(listOf(themeAccent1, themeAccent2))

    val dayWeekButtonBrush: Brush
        get() = Brush.linearGradient(
            listOf(themeAccent1.copy(alpha = 0.86f), themeAccent2.copy(alpha = 0.90f))
        )

    val barGradient: Brush
        get() = Brush.horizontalGradient(
            0f to themeAccent2,
            0.68f to themeAccent1,
            1f to themeAccent3
        )

    val ringGradient: Brush
        get() = Brush.linearGradient(listOf(themeAccent3, accentSky))
}

object ThemeTokenRegistry {

    fun resolve(
        colorTheme: AllStarzColorTheme,
        darkMode: Boolean,
        uiStyle: AllStarzUiStyle
    ): StarzPalette {
        val effectiveDark = when (colorTheme) {
            AllStarzColorTheme.LIGHT -> false
            AllStarzColorTheme.DARK -> true
            else -> darkMode
        }

        val base = when (colorTheme) {
            AllStarzColorTheme.LIGHT -> lightDefault(uiStyle)
            AllStarzColorTheme.DARK -> darkDefault(uiStyle)
            AllStarzColorTheme.ROYAL_PURPLE -> if (effectiveDark) royalPurpleDark(uiStyle) else royalPurpleLight(uiStyle)
            AllStarzColorTheme.GOLD_LUXURY -> if (effectiveDark) goldLuxuryDark(uiStyle) else goldLuxuryLight(uiStyle)
            AllStarzColorTheme.OCEAN_BLUE -> if (effectiveDark) oceanBlueDark(uiStyle) else oceanBlueLight(uiStyle)
            AllStarzColorTheme.EMERALD -> if (effectiveDark) emeraldDark(uiStyle) else emeraldLight(uiStyle)
            AllStarzColorTheme.CRIMSON -> if (effectiveDark) crimsonDark(uiStyle) else crimsonLight(uiStyle)
            AllStarzColorTheme.LAVENDER -> if (effectiveDark) lavenderDark(uiStyle) else lavenderLight(uiStyle)
        }

        return if (uiStyle == AllStarzUiStyle.DARK_PREMIUM) {
            base.copy(
                isDark = true,
                bgPage = Color(0xFF05070D),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF8B95A7),
                glassBgStart = Color(0xFF131926),
                glassBgMid = Color(0xFF101622),
                glassBgEnd = Color(0xFF0E131F),
                glassBorder = Color(0x2494A3B8),
                glassSheenTop = Color.Transparent,
                glassSheenMid = Color.Transparent,
                glassSubtleBg = Color(0xFF161D2C),
                glassSubtleBorder = Color(0x1F94A3B8),
                glassDockTop = Color(0xFF0B101B),
                glassDockBottom = Color(0xFF0B101B),
                hairline = Color(0x2194A3B8),
                inputBg = Color(0xFF090D16),
                accentSky = Color(0xFF3B82F6),
                dockActiveBg = Color(0xFF13203B),
                dockActiveBorder = Color(0xFF3B82F6),
                statTrackBg = Color(0xFF0D1320),
                statTrackBorder = Color(0x2694A3B8),
            )
        } else {
            base
        }
    }

    private fun lightDefault(style: AllStarzUiStyle) = StarzPalette(
        isDark = false,
        uiStyle = style,
        colorTheme = AllStarzColorTheme.LIGHT,
        bgPage = Color(0xFFEEF2F7),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF64748B),
        glassBgStart = Color(0xC2FFFFFF),
        glassBgMid = Color(0x8FFFFFFF),
        glassBgEnd = Color(0xA6F1F5FF),
        glassBorder = Color(0xD9FFFFFF),
        glassSheenTop = Color(0xA6FFFFFF),
        glassSheenMid = Color(0x1FFFFFFF),
        glassSubtleBg = Color(0x99FFFFFF),
        glassSubtleBorder = Color(0xB3FFFFFF),
        glassDockTop = Color(0xD4FFFFFF),
        glassDockBottom = Color(0xE8F4F7FF),
        hairline = Color(0x1A0F172A),
        inputBg = Color(0xBDFFFFFF),
        accentPrimary = Color(0xFF7C3AED),
        accentPrimaryHover = Color(0xFF6D28D9),
        accentSky = Color(0xFF0284C7),
        accentEmerald = Color(0xFF059669),
        accentAmber = Color(0xFFD97706),
        accentRose = Color(0xFFE11D48),
        themeAccent1 = Color(0xFF9333EA),
        themeAccent2 = Color(0xFF7C3AED),
        themeAccent3 = Color(0xFFC084FC),
        themeGlow = Color(0x857C3AED),
        orbA = Color(0x4D8B5CF6),
        orbB = Color(0x470EA5E9),
        orbC = Color(0x33EC4899),
        dockActiveBg = Color(0x297C3AED),
        dockActiveBorder = Color(0x527C3AED),
        statTrackBg = Color(0x210F172A),
        statTrackBorder = Color(0x290F172A),
    )

    private fun darkDefault(style: AllStarzUiStyle) = StarzPalette(
        isDark = true,
        uiStyle = style,
        colorTheme = AllStarzColorTheme.DARK,
        bgPage = Color(0xFF050508),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        glassBgStart = Color(0x21FFFFFF),
        glassBgMid = Color(0xB010111D),
        glassBgEnd = Color(0x0DFFFFFF),
        glassBorder = Color(0x2BFFFFFF),
        glassSheenTop = Color(0x2BFFFFFF),
        glassSheenMid = Color(0x0AFFFFFF),
        glassSubtleBg = Color(0x14FFFFFF),
        glassSubtleBorder = Color(0x21FFFFFF),
        glassDockTop = Color(0x26FFFFFF),
        glassDockBottom = Color(0xD40E0F1A),
        hairline = Color(0x1CFFFFFF),
        inputBg = Color(0xB80C0E18),
        accentPrimary = Color(0xFF8B5CF6),
        accentPrimaryHover = Color(0xFF7C3AED),
        accentSky = Color(0xFF38BDF8),
        accentEmerald = Color(0xFF34D399),
        accentAmber = Color(0xFFFBBF24),
        accentRose = Color(0xFFFB7185),
        themeAccent1 = Color(0xFF9333EA),
        themeAccent2 = Color(0xFF7C3AED),
        themeAccent3 = Color(0xFFC084FC),
        themeGlow = Color(0x947C3AED),
        orbA = Color(0x5C8B5CF6),
        orbB = Color(0x6B1E3A8A),
        orbC = Color(0x386D28D9),
        dockActiveBg = Color(0x29FFFFFF),
        dockActiveBorder = Color(0x42FFFFFF),
        statTrackBg = Color(0x14FFFFFF),
        statTrackBorder = Color(0x24FFFFFF),
    )

    private fun royalPurpleLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.ROYAL_PURPLE,
        bgPage = Color(0xFFEFECF8),
        textPrimary = Color(0xFF141026),
        textSecondary = Color(0xFF433B63),
        textMuted = Color(0xFF655E84),
        glassBgStart = Color(0xC7FFFFFF),
        glassBgMid = Color(0x8CF4F0FF),
        glassBgEnd = Color(0xA6EBE5FF),
        glassSubtleBg = Color(0x9EF9F6FF),
        glassSubtleBorder = Color(0x247C3AED),
        glassDockTop = Color(0xD6FCFAFF),
        glassDockBottom = Color(0xE6EEE8FF),
        hairline = Color(0x1C22154A),
        themeAccent1 = Color(0xFF9333EA),
        themeAccent2 = Color(0xFF6D28D9),
        themeAccent3 = Color(0xFFC084FC),
        orbA = Color(0x578B5CF6),
        orbB = Color(0x3D0EA5E9),
        orbC = Color(0x33EC4899),
    )

    private fun royalPurpleDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.ROYAL_PURPLE,
        bgPage = Color(0xFF050508),
        textPrimary = Color(0xFFF8F7FF),
        textSecondary = Color(0xFFD4CFF0),
        textMuted = Color(0xFF9B94BD),
        glassBgMid = Color(0xB3100F1C),
        themeAccent1 = Color(0xFF9333EA),
        themeAccent2 = Color(0xFF6D28D9),
        themeAccent3 = Color(0xFFC084FC),
    )

    private fun goldLuxuryLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.GOLD_LUXURY,
        bgPage = Color(0xFFF5F0E6),
        textPrimary = Color(0xFF1C150C),
        textSecondary = Color(0xFF57452E),
        textMuted = Color(0xFF78644A),
        glassBgStart = Color(0xD1FFFCF5),
        glassBgMid = Color(0x99FAF1DE),
        glassBgEnd = Color(0xA8F6E9CC),
        glassSubtleBg = Color(0xA8FFF9EC),
        glassSubtleBorder = Color(0x29B45309),
        glassDockTop = Color(0xDBFFFBF2),
        glassDockBottom = Color(0xEBF5EAD2),
        accentPrimary = Color(0xFFB45309),
        accentPrimaryHover = Color(0xFF92400E),
        accentSky = Color(0xFF0F766E),
        themeAccent1 = Color(0xFFD97706),
        themeAccent2 = Color(0xFF92400E),
        themeAccent3 = Color(0xFFFBBF24),
        themeGlow = Color(0x7AD97706),
        orbA = Color(0x47F59E0B),
        orbB = Color(0x33B45309),
        orbC = Color(0x38FBBF24),
        dockActiveBg = Color(0x29B45309),
        dockActiveBorder = Color(0x52B45309),
    )

    private fun goldLuxuryDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.GOLD_LUXURY,
        bgPage = Color(0xFF0C0905),
        textPrimary = Color(0xFFFDF8EE),
        textSecondary = Color(0xFFE2D4B7),
        textMuted = Color(0xFFAD9C7C),
        glassBgStart = Color(0xB82E2414),
        glassBgMid = Color(0x9E16110A),
        glassBgEnd = Color(0xAB221A0F),
        glassBorder = Color(0x38FBBF24),
        glassSubtleBg = Color(0x94261D10),
        glassSubtleBorder = Color(0x21FBBF24),
        glassDockTop = Color(0xCC281F12),
        glassDockBottom = Color(0xE6110D07),
        accentPrimary = Color(0xFFF59E0B),
        accentPrimaryHover = Color(0xFFD97706),
        accentSky = Color(0xFF2DD4BF),
        themeAccent1 = Color(0xFFF59E0B),
        themeAccent2 = Color(0xFFB45309),
        themeAccent3 = Color(0xFFFDE68A),
        themeGlow = Color(0x80F59E0B),
        orbA = Color(0x45F59E0B),
        orbB = Color(0x3692400E),
        orbC = Color(0x2EFBBF24),
    )

    private fun oceanBlueLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.OCEAN_BLUE,
        bgPage = Color(0xFFEAF3FA),
        textPrimary = Color(0xFF0B1B2B),
        textSecondary = Color(0xFF334E68),
        textMuted = Color(0xFF557089),
        glassBgStart = Color(0xCCFFFFFF),
        glassBgMid = Color(0x8CE8F5FF),
        glassBgEnd = Color(0xA6DBEFFF),
        glassSubtleBg = Color(0xA3F2F9FF),
        glassSubtleBorder = Color(0x290284C7),
        glassDockTop = Color(0xDBF6FBFF),
        glassDockBottom = Color(0xEBE0F1FF),
        accentPrimary = Color(0xFF0284C7),
        accentPrimaryHover = Color(0xFF0369A1),
        accentSky = Color(0xFF0891B2),
        themeAccent1 = Color(0xFF0EA5E9),
        themeAccent2 = Color(0xFF1D4ED8),
        themeAccent3 = Color(0xFF38BDF8),
        themeGlow = Color(0x800EA5E9),
        orbA = Color(0x520EA5E9),
        orbB = Color(0x422563EB),
        orbC = Color(0x3806B6D4),
        dockActiveBg = Color(0x290284C7),
        dockActiveBorder = Color(0x520284C7),
    )

    private fun oceanBlueDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.OCEAN_BLUE,
        bgPage = Color(0xFF050C16),
        textPrimary = Color(0xFFF0F7FF),
        textSecondary = Color(0xFFBFD7ED),
        textMuted = Color(0xFF84A6C4),
        glassBgStart = Color(0xB810243E),
        glassBgMid = Color(0x9E091424),
        glassBgEnd = Color(0xAB0D1D32),
        glassBorder = Color(0x337DD3FC),
        glassSubtleBg = Color(0x940F2036),
        glassSubtleBorder = Color(0x217DD3FC),
        glassDockTop = Color(0xCC10223A),
        glassDockBottom = Color(0xE607101D),
        accentPrimary = Color(0xFF38BDF8),
        accentPrimaryHover = Color(0xFF0EA5E9),
        accentSky = Color(0xFF22D3EE),
        themeAccent1 = Color(0xFF0EA5E9),
        themeAccent2 = Color(0xFF1D4ED8),
        themeAccent3 = Color(0xFF38BDF8),
        themeGlow = Color(0x800EA5E9),
        orbA = Color(0x4D0EA5E9),
        orbB = Color(0x471D4ED8),
        orbC = Color(0x2E22D3EE),
    )

    private fun emeraldLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.EMERALD,
        bgPage = Color(0xFFEBF6F1),
        textPrimary = Color(0xFF0B2017),
        textSecondary = Color(0xFF2E5343),
        textMuted = Color(0xFF507565),
        glassBgStart = Color(0xCCFFFFFF),
        glassBgMid = Color(0x8CE8FBF2),
        glassBgEnd = Color(0xA6D9F7E9),
        glassSubtleBg = Color(0xA3F2FDF8),
        glassSubtleBorder = Color(0x29059669),
        glassDockTop = Color(0xDBF6FEFA),
        glassDockBottom = Color(0xEBE0F6EB),
        accentPrimary = Color(0xFF059669),
        accentPrimaryHover = Color(0xFF047857),
        accentSky = Color(0xFF0D9488),
        themeAccent1 = Color(0xFF10B981),
        themeAccent2 = Color(0xFF047857),
        themeAccent3 = Color(0xFF34D399),
        themeGlow = Color(0x7A10B981),
        orbA = Color(0x4D10B981),
        orbB = Color(0x3D14B8A6),
        orbC = Color(0x3334D399),
        dockActiveBg = Color(0x29059669),
        dockActiveBorder = Color(0x52059669),
    )

    private fun emeraldDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.EMERALD,
        bgPage = Color(0xFF05100C),
        textPrimary = Color(0xFFEFFDF6),
        textSecondary = Color(0xFFBFE4D3),
        textMuted = Color(0xFF82B09C),
        glassBgStart = Color(0xB8102E23),
        glassBgMid = Color(0x9E081913),
        glassBgEnd = Color(0xAB0D241B),
        glassBorder = Color(0x336EE7B7),
        glassSubtleBg = Color(0x940E261D),
        glassSubtleBorder = Color(0x216EE7B7),
        glassDockTop = Color(0xCC102A20),
        glassDockBottom = Color(0xE607140F),
        accentPrimary = Color(0xFF10B981),
        accentPrimaryHover = Color(0xFF059669),
        accentSky = Color(0xFF2DD4BF),
        themeAccent1 = Color(0xFF10B981),
        themeAccent2 = Color(0xFF047857),
        themeAccent3 = Color(0xFF34D399),
        themeGlow = Color(0x7A10B981),
        orbA = Color(0x4510B981),
        orbB = Color(0x40047857),
        orbC = Color(0x2B2DD4BF),
    )

    private fun crimsonLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.CRIMSON,
        bgPage = Color(0xFFFAF0F2),
        textPrimary = Color(0xFF260D14),
        textSecondary = Color(0xFF63323F),
        textMuted = Color(0xFF875562),
        glassBgStart = Color(0xCCFFFFFF),
        glassBgMid = Color(0x8CFFECF1),
        glassBgEnd = Color(0xA6FDE2EA),
        glassSubtleBg = Color(0xA3FFF4F7),
        glassSubtleBorder = Color(0x29E11D48),
        glassDockTop = Color(0xDBFFF8FA),
        glassDockBottom = Color(0xEBFBE4EB),
        accentPrimary = Color(0xFFE11D48),
        accentPrimaryHover = Color(0xFFBE123C),
        accentSky = Color(0xFFEA580C),
        themeAccent1 = Color(0xFFE11D48),
        themeAccent2 = Color(0xFFBE123C),
        themeAccent3 = Color(0xFFFB7185),
        themeGlow = Color(0x80E11D48),
        orbA = Color(0x4DE11D48),
        orbB = Color(0x3DEF4444),
        orbC = Color(0x2EF97316),
        dockActiveBg = Color(0x29E11D48),
        dockActiveBorder = Color(0x52E11D48),
    )

    private fun crimsonDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.CRIMSON,
        bgPage = Color(0xFF110509),
        textPrimary = Color(0xFFFFF5F7),
        textSecondary = Color(0xFFEBC5CF),
        textMuted = Color(0xFFB88894),
        glassBgStart = Color(0xB834131D),
        glassBgMid = Color(0x9E1A090F),
        glassBgEnd = Color(0xAB280E16),
        glassBorder = Color(0x33FDA4AF),
        glassSubtleBg = Color(0x942C1019),
        glassSubtleBorder = Color(0x21FDA4AF),
        glassDockTop = Color(0xCC2E111A),
        glassDockBottom = Color(0xE615070C),
        accentPrimary = Color(0xFFFB7185),
        accentPrimaryHover = Color(0xFFF43F5E),
        accentSky = Color(0xFFFB923C),
        themeAccent1 = Color(0xFFE11D48),
        themeAccent2 = Color(0xFFBE123C),
        themeAccent3 = Color(0xFFFB7185),
        themeGlow = Color(0x80E11D48),
        orbA = Color(0x4DE11D48),
        orbB = Color(0x409F1239),
        orbC = Color(0x2EF97316),
    )

    private fun lavenderLight(style: AllStarzUiStyle) = lightDefault(style).copy(
        colorTheme = AllStarzColorTheme.LAVENDER,
        bgPage = Color(0xFFF4EFFB),
        textPrimary = Color(0xFF1B112C),
        textSecondary = Color(0xFF4E3B6E),
        textMuted = Color(0xFF715E90),
        glassBgStart = Color(0xD1FFFFFF),
        glassBgMid = Color(0x94F7F0FF),
        glassBgEnd = Color(0xABEFE5FF),
        glassSubtleBg = Color(0xA8FAF5FF),
        glassSubtleBorder = Color(0x269333EA),
        glassDockTop = Color(0xE0FCF9FF),
        glassDockBottom = Color(0xEBF2E8FF),
        accentPrimary = Color(0xFF9333EA),
        accentPrimaryHover = Color(0xFF7E22CE),
        accentSky = Color(0xFFC026D3),
        themeAccent1 = Color(0xFFA855F7),
        themeAccent2 = Color(0xFF7E22CE),
        themeAccent3 = Color(0xFFDDD6FE),
        themeGlow = Color(0x7AA855F7),
        orbA = Color(0x57C084FC),
        orbB = Color(0x47A78BFA),
        orbC = Color(0x33F472B6),
        dockActiveBg = Color(0x299333EA),
        dockActiveBorder = Color(0x529333EA),
    )

    private fun lavenderDark(style: AllStarzUiStyle) = darkDefault(style).copy(
        colorTheme = AllStarzColorTheme.LAVENDER,
        bgPage = Color(0xFF0A0714),
        textPrimary = Color(0xFFFAF5FF),
        textSecondary = Color(0xFFDFD0F7),
        textMuted = Color(0xFFA693C4),
        glassBgStart = Color(0xB8281D40),
        glassBgMid = Color(0x9E140E22),
        glassBgEnd = Color(0xAB1E1532),
        glassBorder = Color(0x38D8B4FE),
        glassSubtleBg = Color(0x94221836),
        glassSubtleBorder = Color(0x24D8B4FE),
        glassDockTop = Color(0xCC241A3A),
        glassDockBottom = Color(0xE6100B1C),
        accentPrimary = Color(0xFFC084FC),
        accentPrimaryHover = Color(0xFFA855F7),
        accentSky = Color(0xFFE879F9),
        themeAccent1 = Color(0xFFA855F7),
        themeAccent2 = Color(0xFF7E22CE),
        themeAccent3 = Color(0xFFE9D5FF),
        themeGlow = Color(0x7AA855F7),
        orbA = Color(0x4DA855F7),
        orbB = Color(0x426D28D9),
        orbC = Color(0x2EE879F9),
    )
}

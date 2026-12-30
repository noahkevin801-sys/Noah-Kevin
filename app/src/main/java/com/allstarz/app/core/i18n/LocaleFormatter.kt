package com.allstarz.app.core.i18n

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 10 Complete Language & Region Definitions for All Starz 2.1.3
 * with live date, number, and currency format previews.
 */
data class StarzLanguageDef(
    val code: String,
    val label: String,
    val regionLabel: String,
    val locale: Locale,
    val currencyCode: String,
    val currencySymbol: String
)

object StarzLocaleCatalog {
    val LANGUAGES: List<StarzLanguageDef> = listOf(
        StarzLanguageDef("fr", "Français", "France (FR)", Locale.FRANCE, "EUR", "€"),
        StarzLanguageDef("en", "English", "United States (US)", Locale.US, "USD", "$"),
        StarzLanguageDef("es", "Español", "España (ES)", Locale("es", "ES"), "EUR", "€"),
        StarzLanguageDef("pt", "Português", "Portugal (PT)", Locale("pt", "PT"), "EUR", "€"),
        StarzLanguageDef("pt_br", "Português Brasil", "Brasil (BR)", Locale("pt", "BR"), "BRL", "R$"),
        StarzLanguageDef("de", "Deutsch", "Deutschland (DE)", Locale.GERMANY, "EUR", "€"),
        StarzLanguageDef("it", "Italiano", "Italia (IT)", Locale.ITALY, "EUR", "€"),
        StarzLanguageDef("ja", "日本語", "日本 (JP)", Locale.JAPAN, "JPY", "¥"),
        StarzLanguageDef("ko", "한국어", "대한민국 (KR)", Locale.KOREA, "KRW", "₩"),
        StarzLanguageDef("zh", "简体中文", "中国 (CN)", Locale.SIMPLIFIED_CHINESE, "CNY", "¥")
    )

    fun byCode(code: String): StarzLanguageDef =
        LANGUAGES.firstOrNull { it.code == code } ?: LANGUAGES.first()

    fun formatDatePreview(code: String, baseDate: LocalDate = LocalDate.of(2026, 10, 30)): String {
        val def = byCode(code)
        return runCatching {
            baseDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", def.locale))
        }.getOrDefault("30 Oct 2026")
    }

    fun formatNumberPreview(code: String, value: Long = 1_250_400L): String {
        val def = byCode(code)
        return runCatching {
            NumberFormat.getIntegerInstance(def.locale).format(value)
        }.getOrDefault(value.toString())
    }

    fun formatCurrencyPreview(code: String, amount: Long = 125_000L): String {
        val def = byCode(code)
        val num = formatNumberPreview(code, amount)
        return if (def.code == "en" || def.code == "ja" || def.code == "ko" || def.code == "zh" || def.code == "pt_br") {
            "${def.currencySymbol}$num"
        } else {
            "$num ${def.currencySymbol}"
        }
    }
}

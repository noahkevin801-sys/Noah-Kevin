package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.FinanceEntry
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Market & Centralized Financial Ledger Engine.
 * Single source of truth for AllFinance, AllForbes, Accueil, and Studio/Tour transactions.
 * Tracks origin, recipient, gross vs tax/fee deductions, status, and event linkage.
 */
data class MarketFinancialSummary(
    val totalGrossRevenue: Long,
    val totalExpenses: Long,
    val totalTaxesAndFees: Long,
    val netBalance: Long
)

object MarketEngine {

    fun recordTransaction(
        state: AllStarzGameState,
        label: String,
        category: String,
        amount: Long,
        origin: String = inferOrigin(category),
        recipient: String = if (amount >= 0L) state.artist.stageName else inferRecipient(category),
        status: String = "completed",
        eventId: String = "",
        applyTaxOrFee: Boolean = false,
        feePctOverride: Double? = null,
        system: String = "MarketEngine"
    ): AllStarzGameState {
        if (amount == 0L) return state
        val diff = DifficultyEngine.fromGame(state)
        val gross = abs(amount)
        val taxOrFee = if (amount > 0L && applyTaxOrFee) {
            val pct = (feePctOverride ?: diff.taxRatePct).coerceIn(0.0, 0.55)
            (gross * pct).roundToLong()
        } else 0L

        val netAmount = if (amount > 0L) max(0L, amount - taxOrFee) else amount
        val day = state.artist.dayOffset
        val dateLabel = Lot1Catalog.formatAccueilDateSingle(day)
        val entry = FinanceEntry(
            id = "fin_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}",
            week = state.artist.weeksActive.coerceAtLeast(1),
            dayOffset = day,
            label = label,
            category = category,
            amount = netAmount,
            origin = origin,
            recipient = recipient,
            status = status,
            grossAmount = gross,
            taxOrFeeAmount = taxOrFee,
            eventId = eventId,
            dateLabel = dateLabel
        )

        val a = state.artist
        val nextCash = max(0L, a.cash + netAmount)
        val nextRev = if (netAmount > 0L) a.totalRevenue + netAmount else a.totalRevenue
        val nextExp = if (netAmount < 0L) a.totalExpenses + abs(netAmount) else a.totalExpenses
        val nextTaxes = a.taxesPaidTotal + taxOrFee

        val updated = state.copy(
            artist = a.copy(
                cash = nextCash,
                totalRevenue = nextRev,
                totalExpenses = nextExp,
                taxesPaidTotal = nextTaxes
            ),
            finances = (listOf(entry) + state.finances).take(160)
        )
        return StatisticsIntegrityEngine.recordArtistAudit(
            before = state,
            after = updated,
            cause = "$label ($category)",
            eventId = eventId.ifBlank { entry.id },
            system = system
        )
    }

    fun computeFinancialSummary(state: AllStarzGameState): MarketFinancialSummary {
        var rev = 0L
        var exp = 0L
        var taxes = 0L
        state.finances.forEach { f ->
            if (f.amount >= 0L) rev += f.amount else exp += abs(f.amount)
            taxes += max(0L, f.taxOrFeeAmount)
        }
        return MarketFinancialSummary(
            totalGrossRevenue = rev,
            totalExpenses = exp,
            totalTaxesAndFees = max(taxes, state.artist.taxesPaidTotal),
            netBalance = rev - exp
        )
    }

    fun scaleCostForDifficulty(state: AllStarzGameState, baseCost: Long): Long {
        if (baseCost <= 0L) return 0L
        val mult = DifficultyEngine.fromGame(state).costMult
        return max(1L, (baseCost * mult).roundToLong())
    }

    private fun inferOrigin(category: String): String = when (category.lowercase()) {
        "streaming" -> "Alltify & Plateformes"
        "tour" -> "AllTicket Live"
        "contract", "brand" -> "AllDeals & Marques"
        "merch" -> "StarzMerch"
        "royalties" -> "Droits & Catalogues"
        "studio" -> "Studio Session"
        "promo" -> "Marketing & Radio"
        "salary" -> "Équipe & Agence"
        "lifestyle" -> "StarzLuxe"
        "training" -> "Coaching"
        "drama" -> "AllDrama RP"
        "collab" -> "AllFeat"
        "event" -> "AllAwards & Objectifs"
        else -> "Système"
    }

    private fun inferRecipient(category: String): String = when (category.lowercase()) {
        "studio" -> "Producteur & Studio"
        "promo" -> "Médias & Radios"
        "salary" -> "Staff & Exécutifs"
        "lifestyle" -> "Patrimoine StarzLuxe"
        "training" -> "Coach Vocal/Scène"
        "drama" -> "Agence RP & Juridique"
        "collab" -> "Artiste Partenaire"
        else -> "Fournisseur Industrie"
    }
}

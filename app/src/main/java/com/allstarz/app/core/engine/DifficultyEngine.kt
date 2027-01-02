package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.DifficultyLevel

/**
 * Parameterized 5-level Difficulty Engine affecting economy, competition,
 * audience retention, and industry strictness without resetting player saves.
 */
data class DifficultyConfig(
    val level: DifficultyLevel,
    val startingCashMult: Double,
    val streamYieldMult: Double,
    val costMult: Double,
    val taxRatePct: Double,
    val competitorAggressiveness: Double,
    val labelStrictnessOffset: Int,
    val mediaStrictnessOffset: Int,
    val listenerToFanConversionMult: Double,
    val retentionDecayMult: Double,
    val monthlyLivingExpense: Long
)

object DifficultyEngine {

    fun configFor(level: DifficultyLevel): DifficultyConfig = when (level) {
        DifficultyLevel.FACILE -> DifficultyConfig(
            level = DifficultyLevel.FACILE,
            startingCashMult = 1.30,
            streamYieldMult = 1.28,
            costMult = 0.80,
            taxRatePct = 0.05,
            competitorAggressiveness = 0.78,
            labelStrictnessOffset = -6,
            mediaStrictnessOffset = -5,
            listenerToFanConversionMult = 1.25,
            retentionDecayMult = 0.75,
            monthlyLivingExpense = 120L
        )
        DifficultyLevel.NORMAL -> DifficultyConfig(
            level = DifficultyLevel.NORMAL,
            startingCashMult = 1.00,
            streamYieldMult = 1.00,
            costMult = 1.00,
            taxRatePct = 0.10,
            competitorAggressiveness = 1.00,
            labelStrictnessOffset = 0,
            mediaStrictnessOffset = 0,
            listenerToFanConversionMult = 1.00,
            retentionDecayMult = 1.00,
            monthlyLivingExpense = 180L
        )
        DifficultyLevel.DIFFICILE -> DifficultyConfig(
            level = DifficultyLevel.DIFFICILE,
            startingCashMult = 0.85,
            streamYieldMult = 0.84,
            costMult = 1.22,
            taxRatePct = 0.16,
            competitorAggressiveness = 1.22,
            labelStrictnessOffset = 8,
            mediaStrictnessOffset = 6,
            listenerToFanConversionMult = 0.82,
            retentionDecayMult = 1.18,
            monthlyLivingExpense = 320L
        )
        DifficultyLevel.EXTREME -> DifficultyConfig(
            level = DifficultyLevel.EXTREME,
            startingCashMult = 0.70,
            streamYieldMult = 0.72,
            costMult = 1.42,
            taxRatePct = 0.22,
            competitorAggressiveness = 1.42,
            labelStrictnessOffset = 15,
            mediaStrictnessOffset = 12,
            listenerToFanConversionMult = 0.68,
            retentionDecayMult = 1.35,
            monthlyLivingExpense = 480L
        )
        DifficultyLevel.REALISTE -> DifficultyConfig(
            level = DifficultyLevel.REALISTE,
            startingCashMult = 0.80,
            streamYieldMult = 0.78,
            costMult = 1.35,
            taxRatePct = 0.28,
            competitorAggressiveness = 1.30,
            labelStrictnessOffset = 12,
            mediaStrictnessOffset = 10,
            listenerToFanConversionMult = 0.62,
            retentionDecayMult = 1.28,
            monthlyLivingExpense = 620L
        )
    }

    fun fromGame(state: AllStarzGameState): DifficultyConfig = configFor(state.difficulty)
}

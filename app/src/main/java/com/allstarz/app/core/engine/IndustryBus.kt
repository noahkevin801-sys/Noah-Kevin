package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.IndustryEventRecord
import kotlin.random.Random

/**
 * Faithful Kotlin port of `starz-industry-bus.js`:
 * Persistent internal event bus connecting Studio, Music, Drama, Empire, Tours & Social apps.
 * - MAX_EVENTS = 250
 * - Dedupe keys trimmed from >600 down to 450 oldest-first
 */
object IndustryBus {
    private const val MAX_EVENTS = 250
    private const val MAX_DEDUPE_KEYS = 600
    private const val TRIM_DEDUPE_TARGET = 450

    private val listeners = mutableMapOf<String, MutableList<(IndustryEventRecord, AllStarzGameState) -> Unit>>()

    fun subscribe(
        type: String,
        handler: (IndustryEventRecord, AllStarzGameState) -> Unit
    ): () -> Unit {
        val list = listeners.getOrPut(type) { mutableListOf() }
        list.add(handler)
        return {
            listeners[type]?.remove(handler)
        }
    }

    fun emit(
        state: AllStarzGameState,
        type: String,
        origin: String = "system",
        dedupeKey: String? = null,
        summary: String = "",
        payloadJson: String = "{}"
    ): Pair<AllStarzGameState, IndustryEventRecord?> {
        if (type.isBlank()) return state to null

        val mem = state.industryMemory
        if (!dedupeKey.isNullOrBlank() && mem.processedKeys.containsKey(dedupeKey)) {
            return state to null
        }

        val now = System.currentTimeMillis()
        val id = "ievt_${now}_${Random.nextInt(10000, 99999)}"
        val record = IndustryEventRecord(
            id = id,
            type = type,
            origin = origin,
            dayOffset = state.artist.dayOffset,
            week = state.artist.weeksActive.coerceAtLeast(1),
            timestampMs = now,
            dedupeKey = dedupeKey?.takeIf { it.isNotBlank() },
            summary = summary,
            payloadJson = payloadJson,
            status = "processed"
        )

        val nextKeys = mem.processedKeys.toMutableMap()
        if (!dedupeKey.isNullOrBlank()) {
            nextKeys[dedupeKey] = now
        }
        val trimmedKeys = if (nextKeys.size > MAX_DEDUPE_KEYS) {
            nextKeys.entries
                .sortedBy { it.value }
                .drop(nextKeys.size - TRIM_DEDUPE_TARGET)
                .associate { it.key to it.value }
        } else {
            nextKeys
        }

        val nextEvents = (listOf(record) + mem.events).take(MAX_EVENTS)
        val updatedState = state.copy(
            industryMemory = mem.copy(
                events = nextEvents,
                processedKeys = trimmedKeys
            )
        )

        val typeHandlers = listeners[type].orEmpty()
        val wildHandlers = listeners["*"].orEmpty()
        (typeHandlers + wildHandlers).forEach { handler ->
            runCatching { handler(record, updatedState) }
        }

        return updatedState to record
    }

    fun getEvents(
        state: AllStarzGameState,
        type: String? = null,
        origin: String? = null,
        limit: Int = 50
    ): List<IndustryEventRecord> {
        return state.industryMemory.events
            .asSequence()
            .filter { e -> type == null || e.type == type }
            .filter { e -> origin == null || e.origin == origin }
            .take(limit)
            .toList()
    }
}

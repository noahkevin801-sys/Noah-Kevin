package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.IntegrityAlertRecord
import com.allstarz.app.core.model.StatIntegrityState
import com.allstarz.app.core.model.StatMutationRecord
import kotlin.math.max
import kotlin.math.min

/**
 * Statistics Integrity Engine — Central audit trail and invariant enforcement.
 * Ensures every mutation on core player stats can be traced to a real event/system,
 * prevents impossible values (negative counts, uniqueListeners > totalStreams),
 * and exposes validation reports for tests and diagnostics.
 */
data class IntegrityCheckReport(
    val passed: Boolean,
    val alerts: List<IntegrityAlertRecord>,
    val repairedCount: Int
)

object StatisticsIntegrityEngine {

    private const val MAX_MUTATION_HISTORY = 180
    private const val MAX_ALERTS_HISTORY = 40

    fun recordMutation(
        state: AllStarzGameState,
        stat: String,
        previousValue: Long,
        newValue: Long,
        cause: String,
        eventId: String = "",
        system: String = "CoreEngine"
    ): AllStarzGameState {
        if (previousValue == newValue) return state
        val rec = StatMutationRecord(
            id = "mut_${state.artist.dayOffset}_${stat}_${System.nanoTime()}",
            dayOffset = state.artist.dayOffset,
            stat = stat,
            previousValue = previousValue,
            newValue = newValue,
            cause = cause,
            eventId = eventId,
            system = system
        )
        val nextList = (listOf(rec) + state.statIntegrity.mutations).take(MAX_MUTATION_HISTORY)
        return state.copy(
            statIntegrity = state.statIntegrity.copy(mutations = nextList)
        )
    }

    fun recordArtistAudit(
        before: AllStarzGameState,
        after: AllStarzGameState,
        cause: String,
        eventId: String = "",
        system: String = "CoreEngine"
    ): AllStarzGameState {
        var audited = after
        val a0 = before.artist
        val a1 = after.artist

        if (a0.cash != a1.cash) audited = recordMutation(audited, "cash", a0.cash, a1.cash, cause, eventId, system)
        if (a0.totalRevenue != a1.totalRevenue) audited = recordMutation(audited, "totalRevenue", a0.totalRevenue, a1.totalRevenue, cause, eventId, system)
        if (a0.totalExpenses != a1.totalExpenses) audited = recordMutation(audited, "totalExpenses", a0.totalExpenses, a1.totalExpenses, cause, eventId, system)
        if (a0.fans != a1.fans) audited = recordMutation(audited, "fans", a0.fans, a1.fans, cause, eventId, system)
        if (a0.subscribers != a1.subscribers) audited = recordMutation(audited, "subscribers", a0.subscribers, a1.subscribers, cause, eventId, system)
        if (a0.uniqueListeners != a1.uniqueListeners) audited = recordMutation(audited, "uniqueListeners", a0.uniqueListeners, a1.uniqueListeners, cause, eventId, system)
        if (a0.monthlyListeners != a1.monthlyListeners) audited = recordMutation(audited, "monthlyListeners", a0.monthlyListeners, a1.monthlyListeners, cause, eventId, system)
        if (a0.totalStreams != a1.totalStreams) audited = recordMutation(audited, "totalStreams", a0.totalStreams, a1.totalStreams, cause, eventId, system)
        if (a0.fame != a1.fame) audited = recordMutation(audited, "fame", a0.fame.toLong(), a1.fame.toLong(), cause, eventId, system)
        if (a0.hype != a1.hype) audited = recordMutation(audited, "hype", a0.hype.toLong(), a1.hype.toLong(), cause, eventId, system)
        if (a0.reputation != a1.reputation) audited = recordMutation(audited, "reputation", a0.reputation.toLong(), a1.reputation.toLong(), cause, eventId, system)

        return audited
    }

    /**
     * Validates mathematical & domain consistency across ArtistState, SongRecords, and Finance ledger.
     * Repairs any invalid drift (e.g., from legacy saves) cleanly and logs an alert.
     */
    fun validateAndAuditState(state: AllStarzGameState): Pair<AllStarzGameState, IntegrityCheckReport> {
        val alerts = mutableListOf<IntegrityAlertRecord>()
        var repaired = 0
        val day = state.artist.dayOffset
        val a = state.artist

        val catalogStreams = state.songs.sumOf { max(0L, it.totalStreams) }
        val safeTotalStreams = max(max(0L, a.totalStreams), catalogStreams)
        if (safeTotalStreams != a.totalStreams) {
            repaired++
            alerts += IntegrityAlertRecord(
                id = "alt_streams_$day",
                code = "STREAMS_SYNC",
                severity = "fixed",
                message = "Total streams réconcilié avec le catalogue ($safeTotalStreams).",
                dayOffset = day
            )
        }

        val fixedSongs = state.songs.map { song ->
            val cleanTotal = max(0L, song.totalStreams)
            val cleanUnique = min(cleanTotal, max(0L, song.uniqueListeners))
            val cleanRecurrent = min(cleanUnique, max(0L, song.recurrentListeners))
            if (cleanTotal != song.totalStreams || cleanUnique != song.uniqueListeners || cleanRecurrent != song.recurrentListeners) {
                repaired++
                song.copy(
                    totalStreams = cleanTotal,
                    uniqueListeners = cleanUnique,
                    recurrentListeners = cleanRecurrent
                )
            } else song
        }

        val safeUnique = min(safeTotalStreams, max(0L, a.uniqueListeners))
        if (safeUnique != a.uniqueListeners) {
            repaired++
            alerts += IntegrityAlertRecord(
                id = "alt_unique_$day",
                code = "UNIQUE_LISTENERS_CAP",
                severity = "fixed",
                message = "Auditeurs uniques plafonnés aux écoutes totales ($safeUnique).",
                dayOffset = day
            )
        }

        val safeRecurrent = min(safeUnique, max(0L, a.recurrentListeners))
        val safeFans = max(0L, a.fans)
        val safeSubscribers = max(0L, a.subscribers)
        val safeCash = max(0L, a.cash)
        val safeFame = a.fame.coerceIn(0, 100)
        val safeHype = a.hype.coerceIn(0, 100)
        val safeRep = a.reputation.coerceIn(0, 100)

        val nextArtist = a.copy(
            cash = safeCash,
            totalStreams = safeTotalStreams,
            uniqueListeners = safeUnique,
            recurrentListeners = safeRecurrent,
            fans = safeFans,
            subscribers = safeSubscribers,
            fame = safeFame,
            hype = safeHype,
            reputation = safeRep
        )

        val passed = alerts.isEmpty()
        val mergedAlerts = (alerts + state.statIntegrity.alerts).take(MAX_ALERTS_HISTORY)
        val nextState = state.copy(
            artist = nextArtist,
            songs = fixedSongs,
            statIntegrity = state.statIntegrity.copy(
                alerts = mergedAlerts,
                lastCheckedDay = day,
                lastCheckPassed = passed
            )
        )
        return nextState to IntegrityCheckReport(passed = passed, alerts = alerts, repairedCount = repaired)
    }
}

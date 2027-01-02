package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.SongRecord
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Behavioral Audience Engine.
 * Strictly separates:
 * - streams (total plays)
 * - uniqueListeners (individual people reached, always <= totalStreams)
 * - recurrentListeners (listeners coming back regularly)
 * - activeListeners vs casualListeners
 * - subscribers (followed profiles on AllGram/AllX/AllTok — never inflated by postCount*3)
 * - fans (committed fanbase formed via retention & quality, never 1:1 with listeners)
 * - audienceCommunities (origin breakdown across streaming, radio, allgram, allx, alltok, live)
 */
object AudienceEngine {

    /**
     * Converts new listening volume on a track into distinct listeners, recurrent listeners,
     * and slow organic committed fan conversion. Enforces totalStreams >= uniqueListeners >= recurrentListeners.
     */
    fun applyTrackListening(
        state: AllStarzGameState,
        song: SongRecord,
        streamsAdded: Long,
        sourceChannel: String = "streaming" // streaming | radio | playlist | viral
    ): Pair<SongRecord, AllStarzGameState> {
        if (streamsAdded <= 0L) return song to state
        val diff = DifficultyEngine.fromGame(state)
        val a = state.artist

        // Average plays per unique listener depends on song quality & channel
        val playsPerListener = when (sourceChannel) {
            "radio" -> 1.85
            "playlist" -> 2.10
            "viral" -> 1.65
            else -> (1.75 + (song.quality / 140.0)).coerceIn(1.7, 2.7)
        }
        val rawUniqueGain = max(1L, (streamsAdded / playsPerListener).roundToLong()).coerceAtMost(streamsAdded)
        val nextSongTotal = song.totalStreams + streamsAdded
        val nextSongUnique = min(nextSongTotal, song.uniqueListeners + rawUniqueGain)
        val actualUniqueGain = max(0L, nextSongUnique - song.uniqueListeners)

        // Recurrent listeners grow slower, scaled by quality & loyalty
        val loyaltyFactor = (state.globalSimulation.playerPopularity.fanLoyalty / 100.0).coerceIn(0.15, 0.72)
        val recurrentRate = ((song.quality / 150.0) * 0.42 + loyaltyFactor * 0.30).coerceIn(0.12, 0.58)
        val rawRecurrentGain = (actualUniqueGain * recurrentRate).roundToLong()
        val nextSongRecurrent = min(nextSongUnique, song.recurrentListeners + rawRecurrentGain)
        val actualRecurrentGain = max(0L, nextSongRecurrent - song.recurrentListeners)

        // Fans are a SMALL committed subset of recurrent listeners (never 1:1 with unique listeners!)
        val fanConvRate = (0.14 + (song.quality / 500.0)) * diff.listenerToFanConversionMult
        val fanGain = (actualRecurrentGain * fanConvRate).roundToLong()
        val subGain = (actualUniqueGain * 0.08 * diff.listenerToFanConversionMult).roundToLong()

        val updatedSong = song.copy(
            uniqueListeners = nextSongUnique,
            recurrentListeners = nextSongRecurrent,
            streamsFromRadio = song.streamsFromRadio + if (sourceChannel == "radio") streamsAdded else 0L,
            streamsFromPlaylists = song.streamsFromPlaylists + if (sourceChannel == "playlist") streamsAdded else 0L,
            streamsFromOrganic = song.streamsFromOrganic + if (sourceChannel != "radio" && sourceChannel != "playlist") streamsAdded else 0L
        )

        val nextCommunities = a.audienceCommunities.toMutableMap()
        val commKey = when (sourceChannel) {
            "radio" -> "radio"
            "viral" -> "alltok"
            else -> "streaming"
        }
        nextCommunities[commKey] = (nextCommunities[commKey] ?: 0L) + max(fanGain, actualRecurrentGain / 3L)

        val artistTotalStreams = a.totalStreams + streamsAdded
        val artistUnique = min(artistTotalStreams, a.uniqueListeners + actualUniqueGain)
        val artistRecurrent = min(artistUnique, a.recurrentListeners + actualRecurrentGain)
        val nextActive = max(artistRecurrent, (artistUnique * 0.38).roundToLong())
        val nextCasual = max(0L, artistUnique - nextActive)

        val updatedState = state.copy(
            artist = a.copy(
                totalStreams = artistTotalStreams,
                uniqueListeners = artistUnique,
                recurrentListeners = artistRecurrent,
                activeListeners = nextActive,
                casualListeners = nextCasual,
                monthlyListeners = max(a.monthlyListeners, (artistUnique * 0.65).roundToLong()),
                subscribers = a.subscribers + subGain,
                fans = a.fans + fanGain,
                audienceCommunities = nextCommunities
            )
        )
        return updatedSong to updatedState
    }

    /**
     * Converts social engagement (AllGram, AllX, AllTok) into subscribers & trickle fans
     * based on reach and credibility, never fake postCount * 3 formulas.
     */
    fun applySocialPublication(
        state: AllStarzGameState,
        platform: String,
        views: Int,
        likes: Int,
        hypeBonus: Int = 2,
        cause: String = "Publication ${platform.uppercase()}"
    ): Triple<AllStarzGameState, Long, Long> {
        val diff = DifficultyEngine.fromGame(state)
        val a = state.artist
        val reachQuality = (0.45 + (a.fame / 160.0) + (a.reputation / 200.0)).coerceIn(0.45, 1.45)

        // Subscribers gained authentically from views & engagement (diminishing returns on spam)
        val recentPostDensity = (a.playerPostCount % 8).coerceAtLeast(0)
        val saturationPenalty = (1.0 - recentPostDensity * 0.05).coerceIn(0.60, 1.0)
        val subsGain = max(
            2L,
            ((likes * 0.32 + views * 0.015) * reachQuality * saturationPenalty * diff.listenerToFanConversionMult).roundToLong()
        )
        // Only a fraction of new subscribers convert into committed fans
        val fanGain = max(1L, (subsGain * 0.34).roundToLong())
        val uniqueDiscovery = max(subsGain, (views * 0.35).roundToLong())

        val nextCommunities = a.audienceCommunities.toMutableMap()
        val key = platform.lowercase()
        nextCommunities[key] = (nextCommunities[key] ?: 0L) + subsGain

        val cappedUnique = if (a.totalStreams > 0L) {
            min(a.totalStreams, a.uniqueListeners + uniqueDiscovery)
        } else {
            a.uniqueListeners // Do not report streaming uniqueListeners if 0 songs streamed
        }

        val updated = state.copy(
            artist = a.copy(
                playerPostCount = a.playerPostCount + 1,
                hype = (a.hype + hypeBonus).coerceIn(0, 100),
                subscribers = a.subscribers + subsGain,
                fans = a.fans + fanGain,
                uniqueListeners = cappedUnique,
                audienceCommunities = nextCommunities
            )
        )
        val audited = StatisticsIntegrityEngine.recordArtistAudit(state, updated, cause, system = "AudienceEngine")
        return Triple(audited, subsGain, fanGain)
    }

    /**
     * Daily organic retention & listener drift (no arbitrary `fans * 0.008 * days` inflation).
     * Retention depends on catalog freshness, fanLoyalty, and difficulty decay multiplier.
     */
    fun tickDailyAudience(state: AllStarzGameState): AllStarzGameState {
        val a = state.artist
        if (a.fans == 0L && a.uniqueListeners == 0L && state.songs.none { it.released }) return state

        val diff = DifficultyEngine.fromGame(state)
        val loyalty = state.globalSimulation.playerPopularity.fanLoyalty.coerceIn(10, 100)
        val activeSongs = state.songs.count { it.released && (a.dayOffset - it.releaseDay) <= 30 }

        // Slight daily decay of casual listeners if completely inactive, slow steady discovery if catalog active
        val retentionFactor = (0.985 + (loyalty / 5000.0) - (0.006 * diff.retentionDecayMult)).coerceIn(0.96, 1.005)
        val nextCasual = max(0L, (a.casualListeners * retentionFactor).roundToLong())
        val organicFanGain = if (activeSongs > 0 && a.recurrentListeners > 0L) {
            max(1L, ((a.recurrentListeners * 0.004) * activeSongs * diff.listenerToFanConversionMult).roundToLong())
        } else 0L

        val nextState = state.copy(
            artist = a.copy(
                casualListeners = nextCasual,
                fans = a.fans + organicFanGain,
                monthlyListeners = max(a.recurrentListeners, ((a.activeListeners + nextCasual) * 0.85).roundToLong())
            )
        )
        return StatisticsIntegrityEngine.recordArtistAudit(
            before = state,
            after = nextState,
            cause = "Évolution quotidienne audience",
            system = "AudienceEngine"
        )
    }
}

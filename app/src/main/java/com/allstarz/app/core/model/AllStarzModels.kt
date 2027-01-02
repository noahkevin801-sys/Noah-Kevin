package com.allstarz.app.core.model

import kotlinx.serialization.Serializable

/**
 * Full persistent game state models for ALL STARZ Native (LOT 2 Core Engine).
 * Directly mirrors `script.js`, `starz-empire-engine.js`, `starz-drama-engine.js`,
 * and `starz-industry-bus.js` schemas so saves remain 100% faithful.
 */
@Serializable
data class ArtistSkills(
    val vocals: Int = 24,
    val writing: Int = 34,
    val production: Int = 38,
    val stage: Int = 18
)

@Serializable
data class Reputation6(
    val artistique: Int = 45,
    val commerciale: Int = 41,
    val professionnelle: Int = 47,
    val mediatique: Int = 28,
    val internationale: Int = 10,
    val entrepreneuriale: Int = 39
) {
    fun average(): Int =
        ((artistique + commerciale + professionnelle + mediatique + internationale + entrepreneuriale) / 6.0)
            .toInt()
            .coerceIn(0, 100)
}

@Serializable
enum class DifficultyLevel(
    val label: String,
    val subtitle: String,
    val shortBadge: String,
    val description: String
) {
    FACILE(
        label = "Rising Star",
        subtitle = "Facile",
        shortBadge = "Rising Star",
        description = "Croissance fluide, coûts maîtrisés et labels ouverts."
    ),
    NORMAL(
        label = "Artist Life",
        subtitle = "Normal",
        shortBadge = "Artist Life",
        description = "Équilibre authentique entre opportunités et concurrence."
    ),
    DIFFICILE(
        label = "Industry Pressure",
        subtitle = "Difficile",
        shortBadge = "Pressure",
        description = "Concurrence accrue, coûts plus lourds et labels exigeants."
    ),
    EXTREME(
        label = "Superstar Challenge",
        subtitle = "Extrême",
        shortBadge = "Challenge",
        description = "Marché impitoyable, presse critique et marges serrées."
    ),
    REALISTE(
        label = "Industry Simulator",
        subtitle = "Réaliste",
        shortBadge = "Réaliste",
        description = "Modèle économique réaliste, fiscalité complète et rétention stricte."
    )
}

@Serializable
data class ArtistState(
    val stageName: String = "Nova",
    val genreId: String = "pop",
    val originId: String = "bedroom",
    val avatarUrl: String = "assets/images/artist_portrait_pop_1795252244416.jpg",
    val homeCity: String = "Paris",
    val labelId: String = "independent",
    val labelName: String = "",
    val startAge: Int = 16,
    val dayOffset: Int = 0,
    val weeksActive: Int = 1,
    val cash: Long = 5000L,
    val totalRevenue: Long = 0L,
    val totalExpenses: Long = 0L,
    val energy: Int = 100,
    val maxEnergy: Int = 100,
    val inspiration: Int = 82,
    val hype: Int = 0,
    val fame: Int = 0,
    val popularity: Int = 0,
    val reputation: Int = 45,
    val fans: Long = 0L,
    val monthlyListeners: Long = 0L,
    val totalStreams: Long = 0L,
    val onlineFollowerCount: Long = 0L,
    val playerPostCount: Int = 0,
    val concertsPlayed: Int = 0,
    val bestChartRank: Int = 999,
    val hiredStaffIds: List<String> = emptyList(),
    val cityFame: Map<String, Int> = emptyMap(),
    val skills: ArtistSkills = ArtistSkills(),
    // World Simulation Engine: separated audience & tax tracking (backward-compatible defaults)
    val subscribers: Long = 0L,
    val uniqueListeners: Long = 0L,
    val recurrentListeners: Long = 0L,
    val activeListeners: Long = 0L,
    val casualListeners: Long = 0L,
    val audienceCommunities: Map<String, Long> = emptyMap(),
    val taxesPaidTotal: Long = 0L
)

@Serializable
data class SongRecord(
    val id: String,
    val title: String,
    val genreId: String,
    val quality: Int = 60,
    val released: Boolean = false,
    val releaseDay: Int = 0,
    val releaseWeek: Int = 1,
    val projectId: String? = null,
    val weeklyStreams: Long = 0L,
    val totalStreams: Long = 0L,
    val bestWeekStreams: Long = 0L,
    val lifecyclePhase: String = "sortie",
    val certification: String = "none",
    val streamMultiplier: Double = 1.0,
    // LOT 3 Studio 2.1.3 extended metadata
    val subGenres: List<String> = emptyList(),
    val themes: List<String> = emptyList(),
    val durationSec: Int = 195,
    val explicit: Boolean = false,
    val isCollab: Boolean = false,
    val featuringName: String = "",
    val producerId: String = "prod_nino_b",
    val studioId: String = "home",
    val status: String = "finalise",
    val mixTier: String = "standard",
    val masterTier: String = "standard",
    val hasClip: Boolean = false,
    val platforms: List<String> = listOf("alltify", "allmusic"),
    val promoMethods: List<String> = emptyList(),
    val coverColorHex: String = "#7C3AED",
    val radioAirplay: Long = 0L,
    val digitalSales: Long = 0L,
    val viralScore: Int = 0,
    val inVault: Boolean = false,
    val writingStepsDone: Int = 8,
    val coverUri: String = "",
    val isDissTrack: Boolean = false,
    val reservedForAlbum: Boolean = false,
    val scheduledDay: Int = -1,
    val lyrics: String = "",
    val revenueEarned: Long = 0L,
    val streamHistory: List<Long> = emptyList(),
    val salesHistory: List<Long> = emptyList(),
    // World Simulation Engine: granular music performance tracking
    val uniqueListeners: Long = 0L,
    val recurrentListeners: Long = 0L,
    val playlistAdds: Int = 0,
    val streamsFromRadio: Long = 0L,
    val streamsFromPlaylists: Long = 0L,
    val streamsFromOrganic: Long = 0L
)

@Serializable
data class ProjectRecord(
    val id: String,
    val title: String,
    val format: String = "single",
    val released: Boolean = false,
    val releaseWeek: Int = 1,
    val trackIds: List<String> = emptyList(),
    val genreId: String = "pop",
    val coverColorHex: String = "#6366F1",
    val description: String = "",
    val promoMethods: List<String> = emptyList(),
    val totalStreams: Long = 0L,
    val weeklyStreams: Long = 0L,
    val isDeluxe: Boolean = false,
    val bonusTrackIds: List<String> = emptyList(),
    val coverUri: String = "",
    val concept: String = "",
    val scheduledDay: Int = -1,
    val platforms: List<String> = listOf("alltify", "allmusic", "allcloud", "allradio", "alltub"),
    val parentAlbumId: String = "",
    val salesCount: Long = 0L,
    val revenueEarned: Long = 0L,
    val streamHistory: List<Long> = emptyList(),
    val salesHistory: List<Long> = emptyList()
)

@Serializable
data class CollabHistoryItem(
    val actor: String,
    val label: String
)

@Serializable
data class CollabRequestRecord(
    val id: String,
    val artistId: String,
    val artistName: String,
    val artistHandle: String,
    val artistGenre: String,
    val artistPopularity: Int = 50,
    val direction: String = "outgoing", // "incoming" | "outgoing"
    val status: String = "sent", // "incoming_pending" | "sent" | "countered" | "accepted_pending_confirm" | "confirmed" | "refused" | "cancelled"
    val trackMode: String = "future", // "future" | "existing"
    val songId: String = "",
    val songTitle: String = "",
    val feeOffer: Long = 1200L,
    val revenueSplit: Int = 40,
    val rightsSplit: Int = 40,
    val versesCount: Int = 1,
    val counterFee: Long = 0L,
    val counterRevenueSplit: Int = 0,
    val counterRightsSplit: Int = 0,
    val counterVersesCount: Int = 0,
    val conditions: String = "Crédit officiel en featuring & validation commune.",
    val conceptNote: String = "",
    val lastReason: String = "",
    val dayOffset: Int = 0,
    val history: List<CollabHistoryItem> = emptyList()
)

@Serializable
data class FinanceEntry(
    val id: String,
    val week: Int,
    val dayOffset: Int,
    val label: String,
    val category: String,
    val amount: Long,
    val origin: String = "Système",
    val recipient: String = "Artiste",
    val status: String = "completed",
    val grossAmount: Long = 0L,
    val taxOrFeeAmount: Long = 0L,
    val eventId: String = "",
    val dateLabel: String = ""
)

@Serializable
data class StatMutationRecord(
    val id: String = "",
    val dayOffset: Int = 0,
    val stat: String = "",
    val previousValue: Long = 0L,
    val newValue: Long = 0L,
    val cause: String = "",
    val eventId: String = "",
    val system: String = "CoreEngine"
)

@Serializable
data class IntegrityAlertRecord(
    val id: String = "",
    val code: String = "",
    val severity: String = "info", // info | warning | fixed
    val message: String = "",
    val dayOffset: Int = 0
)

@Serializable
data class StatIntegrityState(
    val schemaVersion: Int = 1,
    val mutations: List<StatMutationRecord> = emptyList(),
    val alerts: List<IntegrityAlertRecord> = emptyList(),
    val lastCheckedDay: Int = -1,
    val lastCheckPassed: Boolean = true
)

@Serializable
data class IndustryEventRecord(
    val id: String,
    val type: String,
    val origin: String,
    val dayOffset: Int,
    val week: Int,
    val timestampMs: Long,
    val dedupeKey: String? = null,
    val summary: String = "",
    val payloadJson: String = "{}",
    val status: String = "processed"
)

@Serializable
data class IndustryMemory(
    val schemaVersion: Int = 1,
    val events: List<IndustryEventRecord> = emptyList(),
    val processedKeys: Map<String, Long> = emptyMap()
)

@Serializable
data class PressReleaseRecord(
    val id: String,
    val title: String,
    val body: String,
    val summary: String,
    val dateLabel: String,
    val category: String = "press"
)

@Serializable
data class StreamNewsRecord(
    val id: String,
    val title: String,
    val detail: String,
    val dateLabel: String,
    val category: String = "news",
    val deltaText: String = ""
)

@Serializable
data class NotificationRecord(
    val id: String,
    val week: Int,
    val title: String,
    val message: String,
    val category: String = "system",
    val read: Boolean = false,
    val timeLabel: String = "À l’instant"
)

@Serializable
data class StudioDna(
    val primaryGenre: String = "pop",
    val secondaryGenre: String = "rnb",
    val signatureName: String = "Signature Pop Nocturne",
    val warmth: Int = 62,
    val aggression: Int = 42,
    val innovation: Int = 58,
    val mainstream: Int = 64,
    val coherence: Int = 76
)

@Serializable
data class HiredExecutive(
    val roleId: String,
    val id: String,
    val name: String,
    val salary: Long,
    val skill: Int,
    val specialty: String
)

@Serializable
data class MarketGenreState(
    val id: String,
    val name: String,
    val share: Int,
    val trend: Int,
    val status: String
)

@Serializable
data class TerritoryState(
    val id: String,
    val unlocked: Boolean,
    val presence: Int,
    val demand: Int,
    val listeners: Long,
    val promoRuns: Int = 0
)

@Serializable
data class DealOfferRecord(
    val id: String,
    val kind: String,
    val brandId: String = "",
    val partner: String,
    val title: String,
    val amount: Long,
    val durationWeeks: Int,
    val obligations: String,
    val royaltySharePct: Int = 0,
    val status: String = "pending",
    val week: Int = 1,
    val endWeek: Int = 7,
    val dramaSuspended: Boolean = false,
    val suspendedUntilDay: Int = -1
)

@Serializable
data class AcquiredCatalogRecord(
    val id: String,
    val title: String,
    val value: Long,
    val weeklyYield: Long
)

@Serializable
data class RightsState(
    val ownedMasterPct: Int = 100,
    val ownedPublishingPct: Int = 100,
    val acquiredCatalogs: List<AcquiredCatalogRecord> = emptyList(),
    val totalRoyaltiesEarned: Long = 0L
)

@Serializable
data class LegacyState(
    val score: Int = 0,
    val tier: String = "Émergent",
    val milestones: List<String> = emptyList()
)

@Serializable
data class TimelineEntry(
    val id: String,
    val week: Int,
    val day: Int,
    val kind: String,
    val title: String,
    val detail: String,
    val impact: String
)

@Serializable
data class ArchiveEntry(
    val id: String,
    val year: Int,
    val kind: String,
    val title: String,
    val artist: String,
    val impact: String,
    val isPlayer: Boolean = false
)

@Serializable
data class CreativeCrisisActive(
    val id: String,
    val title: String,
    val severity: String,
    val description: String,
    val createdWeek: Int
)

@Serializable
data class EmpireState(
    val dna: StudioDna = StudioDna(),
    val labelName: String = "Indépendant Records",
    val labelLevel: Int = 1,
    val labelValue: Long = 25000L,
    val influenceScore: Int = 8,
    val trendPushGenre: String = "pop",
    val publicPosture: String = "accessible",
    val board: Map<String, HiredExecutive> = emptyMap(),
    val marketLastWeek: Int = 1,
    val marketGenres: List<MarketGenreState> = emptyList(),
    val territories: Map<String, TerritoryState> = emptyMap(),
    val dealOffers: List<DealOfferRecord> = emptyList(),
    val brandDeals: List<DealOfferRecord> = emptyList(),
    val brandHistory: List<DealOfferRecord> = emptyList(),
    val rights: RightsState = RightsState(),
    val reputation6: Reputation6 = Reputation6(),
    val legacy: LegacyState = LegacyState(),
    val timeline: List<TimelineEntry> = emptyList(),
    val archive: List<ArchiveEntry> = emptyList(),
    val pendingCreativeCrisis: CreativeCrisisActive? = null,
    val awardsWinsCount: Int = 0,
    val revivalsCount: Int = 0,
    val vaultCount: Int = 0,
    val totalRadioAirplay: Long = 0L
)

@Serializable
data class RivalArtistState(
    val id: String,
    val name: String,
    val handle: String,
    val genreId: String,
    val personality: String = "neutre",
    val city: String = "Paris",
    val fame: Int = 10,
    val popularity: Int = 10,
    val fans: Long = 0L,
    val monthlyListeners: Long = 0L,
    val totalStreams: Long = 0L,
    val isDebut: Boolean = false,
    val avatarUrl: String = ""
)

@Serializable
data class DramaPost(
    val id: String,
    val archetype: String,
    val authorName: String,
    val authorHandle: String,
    val platform: String,
    val verified: Boolean,
    val lang: String = "fr",
    val isRumor: Boolean = false,
    val sentiment: String = "neutral",
    val text: String,
    val hashtag: String,
    val reach: Int,
    val likes: Int,
    val reposts: Int,
    val createdHour: Int
)

@Serializable
data class DramaChoiceRecord(
    val phase: Int,
    val id: String,
    val label: String,
    val note: String
)

@Serializable
data class DramaContractImpact(
    val dealId: String,
    val partner: String,
    val title: String,
    val reaction: String,
    val statusTag: String
)

@Serializable
data class DramaMarketImpact(
    val code: String,
    val label: String,
    val lang: String,
    val isOrigin: Boolean
)

@Serializable
data class DramaAutonomousReaction(
    val id: String,
    val actor: String,
    val handle: String,
    val stance: String,
    val text: String,
    val phase: Int
)

@Serializable
data class DramaStatement(
    val toneId: String,
    val toneLabel: String,
    val text: String,
    val qualityBonus: Int,
    val createdAt: Long
)

@Serializable
data class DramaFakeAccount(
    val handle: String,
    val displayName: String,
    val fakeTrackTitle: String,
    val createdDaysAgo: Int = 3,
    val certified: Boolean = false,
    val clueIds: List<String> = emptyList()
)

@Serializable
data class DramaEvent(
    val eventId: String,
    val type: String, // "bad_buzz" | "impersonation"
    val isMajor: Boolean,
    val scenarioId: String,
    val title: String,
    val summary: String,
    val rumorNote: String = "",
    val originChannel: String = "AllX",
    val severity: Int = 1,
    val status: String = "active", // "active" | "resolved"
    val startDay: Int = 0,
    val startTs: Long = 0L,
    val elapsedHours: Int = 0,
    val currentPhase: Int = 1,
    val buzzMeter: Int = 10,
    val peakBuzz: Int = 10,
    val hashtag: String = "#AllDrama",
    val artistName: String = "",
    val rivalName: String = "",
    val songTitle: String = "",
    val originCity: String = "Paris",
    val labelName: String = "",
    val supportersPct: Int = 55,
    val detractorsPct: Int = 45,
    val escalationChoice: String? = null,
    val peakChoice: String? = null,
    val statement: DramaStatement? = null,
    val fakeAccount: DramaFakeAccount? = null,
    val verificationDone: Boolean = false,
    val verificationScore: Int = 0,
    val playerChoices: List<DramaChoiceRecord> = emptyList(),
    val generatedPosts: List<DramaPost> = emptyList(),
    val autonomousReactions: List<DramaAutonomousReaction> = emptyList(),
    val affectedContracts: List<DramaContractImpact> = emptyList(),
    val affectedMarkets: List<DramaMarketImpact> = emptyList(),
    val internationalized: Boolean = false,
    val seed: Long = 482917L,
    val streamEffectBase: Double = 0.0,
    val economicImpact: Long = 0L
)

@Serializable
data class DramaHistoryRecord(
    val eventId: String,
    val type: String,
    val title: String,
    val hashtag: String,
    val severity: Int,
    val outcome: String, // "reussi" | "mitige" | "echec"
    val summary: String,
    val dayStart: Int,
    val dayEnd: Int,
    val peakBuzz: Int,
    val economicImpact: Long = 0L,
    val internationalized: Boolean = false,
    val unlockedBadges: List<String> = emptyList(),
    val resolvedAt: Long = 0L
)

@Serializable
data class DramaPendingConsequence(
    val id: String,
    val kind: String, // "legal_resolution" | "deepfake_ignored" | "deferred_stream_shift"
    val eventId: String,
    val triggerDay: Int,
    val extendedOnce: Boolean = false,
    val pct: Int = 0,
    val days: Int = 7,
    val label: String = ""
)

@Serializable
data class DramaModifier(
    val pct: Int = 0,
    val untilDay: Int = -1,
    val label: String = ""
)

@Serializable
data class DramaCooldowns(
    val lastMajorResolvedDay: Int = -999,
    val lastRandomBadBuzzDay: Int = -999,
    val lastImpersonationDay: Int = -999
)

@Serializable
data class DramaStats(
    val totalCrises: Int = 0,
    val goodManaged: Int = 0,
    val badManaged: Int = 0,
    val criticalSurvived: Int = 0,
    val clashesWon: Int = 0,
    val fakesResolved: Int = 0,
    val internationalCrises: Int = 0,
    val highPopRecovered: Int = 0
)

@Serializable
data class DramaState(
    val schemaVersion: Int = 1,
    val activeMajor: DramaEvent? = null,
    val activeMinor: DramaEvent? = null,
    val history: List<DramaHistoryRecord> = emptyList(),
    val pendingConsequences: List<DramaPendingConsequence> = emptyList(),
    val badges: List<String> = emptyList(),
    val processedKeys: Map<String, Long> = emptyMap(),
    val cooldowns: DramaCooldowns = DramaCooldowns(),
    val lastScenarioId: String = "",
    val lastSimulatedAt: Long = 0L,
    val lastSimulatedDay: Int = 0,
    val offlineRecapHeadline: String? = null,
    val streamModifiers: DramaModifier = DramaModifier(),
    val ticketModifiers: DramaModifier = DramaModifier(),
    val stats: DramaStats = DramaStats()
)

// LOT 3 Studio ownership
@Serializable
data class StudioOwnershipState(
    val activeStudioId: String = "home",
    val ownedStudioIds: Set<String> = setOf("home"),
    val ownedEquipmentIds: Set<String> = emptySet(),
    val activeProducerId: String = "prod_nino_b",
    val hiredStaffIds: Set<String> = emptySet(),
    val signedProducerIds: Set<String> = setOf("prod_nino_b")
)

// LOT 4 AllStage & Tours
@Serializable
data class StageElementInstance(
    val id: String,
    val type: String,
    val category: String,
    val label: String,
    val x: Float = 0f, // -16f .. 16f
    val y: Float = 0f, // height offset
    val z: Float = 0f, // -12f .. 12f
    val w: Float = 3f,
    val h: Float = 1f,
    val d: Float = 2f,
    val rotationDeg: Float = 0f,
    val rx: Float = 0f,
    val rz: Float = 0f,
    val colorHex: String = "#38BDF8",
    val material: String = "matte_dark",
    val shape: String = "box",
    val locked: Boolean = false,
    val hidden: Boolean = false,
    val opacity: Float = 1f,
    // Lighting Pro properties (spotlights, bars, FX beams)
    val lightEnabled: Boolean = true,
    val lightIntensity: Float = 1.5f,
    val lightRange: Float = 14f,
    val lightAngle: Float = 28f,
    // LED Pro properties (screens)
    val ledPreset: String = "aurora_pulse",
    val ledBrightness: Float = 1.0f, // 0.0f..2.0f (0%..200%)
    val ledCustomText: String = "",
    val ledColorA: String = "#0EA5E9",
    val ledColorB: String = "#8B5CF6",
    val ledResolution: String = "uhd4k",
    // Motion animation properties
    val motionEnabled: Boolean = false,
    val motionType: String = "rotate_y", // rotate_y | oscillate_y | slide_x | slide_z | tilt_x | pulse_light
    val motionAmount: Float = 45f,
    val motionDuration: Float = 6f
)

@Serializable
data class StageDesignState(
    val name: String = "Scène Principale",
    val templateId: String = "arena_mainstream",
    val paletteId: String = "midnight_cyan",
    val lightingPresetId: String = "arena_electric",
    val showroomEnvId: String = "arena",
    val beamMode: String = "slow_sweep", // static | slow_sweep | strobe | synced
    val motionPlaying: Boolean = true,
    val lightingExposure: Float = 1.08f,
    val lightingFogDensity: Float = 0.018f,
    val elements: List<StageElementInstance> = emptyList()
)

@Serializable
data class SavedStageProject(
    val id: String,
    val design: StageDesignState = StageDesignState(),
    val isFavorite: Boolean = false,
    val associatedTourId: String? = null,
    val collection: String = "",
    val updatedDay: Int = 0
)

@Serializable
data class TourStopRecord(
    val id: String,
    val city: String,
    val country: String,
    val venueName: String,
    val capacity: Int,
    val rentCost: Long,
    val standardPrice: Int = 38,
    val premiumPrice: Int = 78,
    val vipPrice: Int = 145,
    val backstagePrice: Int = 290,
    val openerName: String = "",
    val sponsorName: String = "",
    val ticketsSold: Int = 0,
    val grossRevenue: Long = 0L,
    val merchRevenue: Long = 0L,
    val netProfit: Long = 0L,
    val rating: Int = 0,
    val played: Boolean = false,
    val dayOffset: Int = 0,
    val lat: Double = 48.8566,
    val lng: Double = 2.3522
)

@Serializable
data class TourRecord(
    val id: String,
    val name: String,
    val typeId: String = "national_tour",
    val stops: List<TourStopRecord> = emptyList(),
    val totalRevenue: Long = 0L,
    val totalProfit: Long = 0L,
    val totalTicketsSold: Int = 0,
    val status: String = "active", // "active" | "completed"
    val concept: String = "",
    val movieTitle: String = "",
    val hasConcertFilm: Boolean = false,
    val setlistSongIds: List<String> = emptyList(),
    val stageTemplateId: String = "arena_mainstream",
    val totalDistanceKm: Double = 0.0
)

// LOT 5 Apps & Chat + 2.1.3 Finalisation Integrale Models
@Serializable
data class SocialCommentRecord(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val likes: Int = 0,
    val timeLabel: String = "À l'instant",
    val isPlayer: Boolean = false
)

@Serializable
data class SocialPostRecord(
    val id: String,
    val platform: String, // "allx" | "allgram" | "alltok"
    val authorName: String,
    val authorHandle: String,
    val isPlayer: Boolean = false,
    val verified: Boolean = false,
    val text: String,
    val hashtag: String = "",
    val likes: Int = 0,
    val reposts: Int = 0,
    val comments: Int = 0,
    val views: Int = 0,
    val dayOffset: Int = 0,
    val accentHex: String = "#8B5CF6",
    val category: String = "Musique",
    val mediaLabel: String = "",
    val mediaUri: String = "",
    val commentItems: List<SocialCommentRecord> = emptyList()
)

@Serializable
data class AllTokVideoRecord(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val verified: Boolean = false,
    val isPlayer: Boolean = false,
    val caption: String,
    val soundTitle: String,
    val soundArtist: String,
    val soundUses: Int = 1200,
    val category: String = "Tendances", // "Pour toi" | "Abos" | "Tendances" | "Musique" | "Artistes"
    val hashtag: String = "#AllTok",
    val likes: Int = 0,
    val comments: Int = 0,
    val shares: Int = 0,
    val accentHex: String = "#8B5CF6",
    val secondaryHex: String = "#EC4899",
    val durationSec: Int = 24,
    val songId: String = "",
    val commentItems: List<SocialCommentRecord> = emptyList()
)

@Serializable
data class AllGramStoryRecord(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val isPlayer: Boolean = false,
    val caption: String,
    val accentHex: String = "#EC4899",
    val viewed: Boolean = false,
    val timeLabel: String = "Il y a 1 h"
)

@Serializable
data class SnapStoryRecord(
    val id: String,
    val authorName: String,
    val caption: String,
    val filterId: String = "none",
    val sticker: String = "🔥",
    val views: Int = 0,
    val dayOffset: Int = 0,
    val accentHex: String = "#7C3AED",
    val mediaUri: String = ""
)

@Serializable
data class AlltifyPlaylistRecord(
    val id: String,
    val name: String,
    val description: String = "",
    val songIds: List<String> = emptyList(),
    val accentHex: String = "#10B981",
    val isUserCreated: Boolean = true
)

@Serializable
data class AllPressArticleRecord(
    val id: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val author: String = "Rédaction AllPress",
    val category: String = "Musique", // "Musique" | "Business" | "Tendances" | "Tournées" | "Récompenses" | "Crises"
    val dateLabel: String = "Aujourd'hui",
    val accentHex: String = "#6366F1",
    val isBreaking: Boolean = false,
    val readTimeMin: Int = 3
)

@Serializable
data class DealNegotiationRecord(
    val dealId: String,
    val partner: String,
    val title: String,
    val kind: String,
    val originalAmount: Long,
    val currentOffer: Long,
    val status: String = "pending", // "pending" | "countered" | "accepted" | "refused"
    val partnerReply: String = "",
    val dayOffset: Int = 0
)

@Serializable
data class BrandCampaignRecord(
    val id: String,
    val brandName: String,
    val title: String,
    val channel: String,
    val cost: Long,
    val revenue: Long,
    val hypeGain: Int,
    val dayOffset: Int = 0
)

@Serializable
data class OwnedBrandRecord(
    val id: String,
    val name: String,
    val sector: String,
    val tagline: String,
    val value: Long = 18000L,
    val totalRevenue: Long = 0L,
    val collections: List<String> = emptyList(),
    val accentHex: String = "#F43F5E"
)

@Serializable
data class ChartSnapshotRecord(
    val week: Int,
    val chartId: String,
    val playerBestRank: Int = 999,
    val playerTopScore: Long = 0L
)

@Serializable
data class RadioPitchRecord(
    val id: String,
    val stationId: String,
    val stationName: String,
    val songId: String,
    val songTitle: String,
    val accepted: Boolean,
    val rotationGain: Long = 0L,
    val dayOffset: Int = 0
)

@Serializable
data class AwardWinRecord(
    val id: String,
    val ceremonyId: String,
    val ceremonyName: String,
    val categoryName: String,
    val year: Int,
    val won: Boolean
)

@Serializable
data class AwardVoteRecord(
    val ceremonyId: String,
    val categoryId: String,
    val nomineeName: String,
    val isPlayerNominee: Boolean,
    val year: Int
)

@Serializable
data class ChatMessageRecord(
    val id: String,
    val senderIsPlayer: Boolean,
    val text: String,
    val timeLabel: String = "Maintenant"
)

@Serializable
data class ChatThreadRecord(
    val contactId: String,
    val contactName: String,
    val contactRole: String,
    val handle: String,
    val archetype: String,
    val relationship: Int = 45,
    val unreadCount: Int = 0,
    val messages: List<ChatMessageRecord> = emptyList()
)

@Serializable
data class AllCordMessageRecord(
    val id: String,
    val channelId: String,
    val senderName: String,
    val senderIsPlayer: Boolean = false,
    val text: String,
    val timeLabel: String = "Maintenant"
)

@Serializable
data class AllGptMessageRecord(
    val id: String,
    val fromPlayer: Boolean,
    val dataSummary: String = "",
    val text: String,
    val timeLabel: String = "Maintenant"
)

@Serializable
data class AllGptThreadRecord(
    val id: String,
    val title: String,
    val createdDay: Int = 0,
    val messages: List<AllGptMessageRecord> = emptyList()
)

@Serializable
data class AllStarzGameState(
    val saveVersion: Int = 5,
    val playerId: String = "",
    val hasStartedCareer: Boolean = false,
    val updatedAt: Long = 0L,
    val artist: ArtistState = ArtistState(),
    val songs: List<SongRecord> = emptyList(),
    val projects: List<ProjectRecord> = emptyList(),
    val finances: List<FinanceEntry> = emptyList(),
    val claimedMissionIds: Set<String> = emptySet(),
    val pressReleases: List<PressReleaseRecord> = emptyList(),
    val streamNews: List<StreamNewsRecord> = emptyList(),
    val notifications: List<NotificationRecord> = emptyList(),
    val industryMemory: IndustryMemory = IndustryMemory(),
    val empire: EmpireState = EmpireState(),
    val dramaEngine: DramaState = DramaState(),
    val rivals: List<RivalArtistState> = emptyList(),
    // LOT 3-5 extensions
    val studio: StudioOwnershipState = StudioOwnershipState(),
    val stageDesign: StageDesignState = StageDesignState(),
    val tours: List<TourRecord> = emptyList(),
    val socialPosts: List<SocialPostRecord> = emptyList(),
    val snapStories: List<SnapStoryRecord> = emptyList(),
    val radioPitches: List<RadioPitchRecord> = emptyList(),
    val awardWins: List<AwardWinRecord> = emptyList(),
    val signedDealIds: Set<String> = emptySet(),
    val signedBrandIds: Set<String> = emptySet(),
    val chatThreads: List<ChatThreadRecord> = emptyList(),
    val pitchedPlaylistIds: Set<String> = emptySet(),
    val completedJobIds: Set<String> = emptySet(),
    val viralChallengesCount: Int = 0,
    // 2.1.3 Finalisation Integrale extensions
    val socialUniverseSeeded: Boolean = false,
    val userPlaylists: List<AlltifyPlaylistRecord> = emptyList(),
    val favoriteSongIds: Set<String> = emptySet(),
    val followedHandles: Set<String> = emptySet(),
    val likedPostIds: Set<String> = emptySet(),
    val repostedPostIds: Set<String> = emptySet(),
    val bookmarkedPostIds: Set<String> = emptySet(),
    val allTokVideos: List<AllTokVideoRecord> = emptyList(),
    val allGramStories: List<AllGramStoryRecord> = emptyList(),
    val pressArticles: List<AllPressArticleRecord> = emptyList(),
    val savedArticleIds: Set<String> = emptySet(),
    val readArticleIds: Set<String> = emptySet(),
    val dealNegotiations: List<DealNegotiationRecord> = emptyList(),
    val ownedBrands: List<OwnedBrandRecord> = emptyList(),
    val brandCampaigns: List<BrandCampaignRecord> = emptyList(),
    val chartSnapshots: List<ChartSnapshotRecord> = emptyList(),
    val awardVotes: List<AwardVoteRecord> = emptyList(),
    val gptThreads: List<AllGptThreadRecord> = emptyList(),
    val socialBio: String = "Artiste indépendant · Studio, scène et vision globale.",
    val artistLocation: String = "Paris, FR",
    val pendingSyncCount: Int = 0,
    val lastCloudSyncAt: Long = 0L,
    // 2.1.3 Native 3D / Graphics / Locale / Profile extensions
    val avatar3d: Avatar3dConfig = Avatar3dConfig(),
    val graphicsSettings: GraphicsSettingsState = GraphicsSettingsState(),
    val appLanguage: String = "fr",
    // 2.1.3 AllStage Accueil, AllCord & AllX subscription extensions
    val stageProjects: List<SavedStageProject> = emptyList(),
    val activeStageProjectId: String = "",
    val allCordMessages: List<AllCordMessageRecord> = emptyList(),
    val allxVerified: Boolean = false,
    // Studio 2.1.3 Collaborations
    val collabRequests: List<CollabRequestRecord> = emptyList(),
    val artistRelations: Map<String, Int> = emptyMap(),
    // Global Industry Simulation Engine 1.0
    val globalSimulation: GlobalSimulationState = GlobalSimulationState(),
    // StarzMerch, StarzLuxe & StarzAgency persistent records
    val merchDrops: List<MerchDropRecord> = emptyList(),
    val merchTotalRevenue: Long = 0L,
    val merchTotalUnitsSold: Int = 0,
    val lastMerchSalesWeek: Int = 0,
    val ownedLuxuryAssets: List<OwnedLuxuryAssetRecord> = emptyList(),
    val primaryResidenceId: String = "",
    val agencyStaff: List<AgencyStaffMemberRecord> = emptyList(),
    val agencyCandidates: List<AgencyCandidateRecord> = emptyList(),
    val lastMonthlyEmpireBillingMonth: Int = 0,
    // World Simulation Engine: Difficulty & Statistics Integrity Audit Trail
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val statIntegrity: StatIntegrityState = StatIntegrityState()
)

@Serializable
data class MerchDropRecord(
    val id: String,
    val itemType: String,
    val linkedProjectId: String = "",
    val linkedProjectTitle: String = "",
    val qualityTier: String = "Standard", // "Standard" | "Premium" | "Luxe"
    val unitPrice: Long = 35L,
    val unitCost: Long = 14L,
    val initialStock: Int = 250,
    val remainingStock: Int = 250,
    val unitsSoldTotal: Int = 0,
    val unitsSoldLastPeriod: Int = 0,
    val totalRevenue: Long = 0L,
    val satisfactionScore: Int = 78,
    val status: String = "En stock", // "En stock" | "Presque épuisé" | "Sold Out"
    val createdDay: Int = 0
)

@Serializable
data class OwnedLuxuryAssetRecord(
    val id: String,
    val catalogId: String,
    val category: String, // "real_estate" | "vehicle" | "watch_jet"
    val name: String,
    val subtitle: String = "",
    val purchasePrice: Long = 0L,
    val monthlyUpkeep: Long = 0L,
    val inspBonusMonthly: Int = 0,
    val repBonus: Int = 0,
    val vipUnlockTier: Int = 0,
    val purchasedDay: Int = 0,
    val isPrimaryResidence: Boolean = false
)

@Serializable
data class AgencyStaffMemberRecord(
    val roleId: String, // "manager" | "executive_producer" | "press_attache" | "tour_agent"
    val candidateId: String,
    val name: String,
    val tier: String = "Junior", // "Junior" | "Confirmé" | "Légendaire"
    val skillPct: Int = 60,
    val signingFee: Long = 1500L,
    val monthlySalary: Long = 1200L,
    val specialty: String = "",
    val hiredDay: Int = 0
)

@Serializable
data class AgencyCandidateRecord(
    val id: String,
    val roleId: String,
    val name: String,
    val tier: String = "Junior",
    val skillPct: Int = 60,
    val signingFee: Long = 1500L,
    val monthlySalary: Long = 1200L,
    val specialty: String = "",
    val bio: String = ""
)

@Serializable
data class Avatar3dConfig(
    val outfit: String = "streetwear_hoodie", // streetwear_hoodie | gala_suit | metallic_stage | cyber_night | varsity_retro
    val hairstyle: String = "taper",          // taper | afro | locks | bob | mohawk | bun
    val accessory: String = "stage_mic",      // none | sunglasses | gold_chain | studio_headphones | cap | stage_mic
    val skinToneHex: String = "#C68642",
    val neonAccentHex: String = "#8B5CF6",
    val animation: String = "idle"            // idle | stage | victory
)

@Serializable
data class GraphicsSettingsState(
    val mode: String = "balanced",            // performance | balanced | advanced
    val objects3dEnabled: Boolean = true,
    val advancedAnimations: Boolean = true,
    val depthEffects: Boolean = true,
    val shadows3d: Boolean = true,
    val textureQuality: String = "med"        // low | med | high
)

@Serializable
data class WorldStateArtistSeed(
    val playerId: String,
    val stageName: String,
    val genre: String = "pop",
    val avatarUrl: String = "",
    val bio: String = "",
    val monthlyListeners: Long = 0L,
    val fans: Long = 0L,
    val totalStreams: Long = 0L,
    val fame: Int = 0,
    val reputation: Int = 50,
    val concertsPlayed: Int = 0
)

@Serializable
data class WorldStateSeed(
    val artists: Map<String, WorldStateArtistSeed> = emptyMap()
)

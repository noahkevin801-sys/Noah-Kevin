package com.allstarz.app.core.model

import kotlinx.serialization.Serializable

/**
 * Global Industry Simulation Engine 1.0 — Backward-compatible models.
 * Every field carries safe Kotlin defaults so existing Room saves deserialize cleanly.
 */
@Serializable
data class PopularityProfileState(
    val notoriety: Int = 0,            // Notoriété globale durable (0..100)
    val currentAttention: Int = 0,     // Attention / tendance instantanée (0..100)
    val fanLoyalty: Int = 35,          // Fidélité du socle fan (0..100)
    val artisticCredibility: Int = 40, // Crédibilité artistique (0..100)
    val influence: Int = 10,           // Influence culturelle & industrie (0..100)
    val internationalReach: Int = 8    // Portée internationale multi-marchés (0..100)
) {
    fun compositeScore(): Int =
        ((notoriety * 0.25) +
            (currentAttention * 0.22) +
            (fanLoyalty * 0.18) +
            (artisticCredibility * 0.13) +
            (influence * 0.12) +
            (internationalReach * 0.10)).toInt().coerceIn(0, 100)
}

@Serializable
data class FanSegmentsState(
    val casualListeners: Long = 0L,
    val regularFans: Long = 0L,
    val loyalFans: Long = 0L,
    val superfans: Long = 0L
) {
    fun totalCommitted(): Long = regularFans + loyalFans + superfans
    fun totalAudience(): Long = casualListeners + regularFans + loyalFans + superfans
}

@Serializable
data class ActorMemoryProfile(
    val lastOutcomes: List<String> = emptyList(),
    val consecutiveFlops: Int = 0,
    val consecutiveHits: Int = 0,
    val cautionLevel: Int = 25, // 0..100
    val trustByActorId: Map<String, Int> = emptyMap(),
    val lastEventSummary: String = ""
)

@Serializable
data class NpcSongRecord(
    val id: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val title: String = "",
    val genreId: String = "pop",
    val quality: Int = 65,
    val releaseDay: Int = 0,
    val releaseWeek: Int = 1,
    val weeklyStreams: Long = 0L,
    val totalStreams: Long = 0L,
    val radioAirplay: Long = 0L,
    val digitalSales: Long = 0L,
    val viralScore: Int = 0,
    val lifecyclePhase: String = "sortie", // sortie | croissance | pic | stabilisation | declin | redecouverte
    val certification: String = "none",
    val featuringArtistName: String = "",
    val albumId: String = "",
    val isLeadSingle: Boolean = false,
    val isFlop: Boolean = false,
    val isBreakout: Boolean = false,
    val lastChartRank: Int = 999,
    val uniqueListeners: Long = 0L,
    val recurrentListeners: Long = 0L,
    val playlistAdds: Int = 0,
    val accruedWeekStreams: Long = 0L
)

@Serializable
data class NpcAlbumRecord(
    val id: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val title: String = "",
    val genreId: String = "pop",
    val releaseDay: Int = 0,
    val releaseWeek: Int = 1,
    val songIds: List<String> = emptyList(),
    val weeklyStreams: Long = 0L,
    val totalStreams: Long = 0L,
    val salesCount: Long = 0L,
    val eraTheme: String = "",
    val isDeluxe: Boolean = false
)

@Serializable
data class NpcTourRecord(
    val id: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val title: String = "",
    val scope: String = "national", // national | european | world | festival | residency
    val active: Boolean = true,
    val showsRemaining: Int = 0,
    val totalShowsPlayed: Int = 0,
    val currentCity: String = "Paris",
    val ticketsSoldTotal: Long = 0L,
    val grossRevenue: Long = 0L
)

@Serializable
data class NpcArtistSimState(
    val artistId: String = "",
    val tier: Int = 2, // 1 = Top/Detailled daily | 2 = Active periodic | 3 = Background aggregate
    val lifecycleStatus: String = "active", // emerging | active | touring | hiatus | comeback
    val labelId: String = "independent",
    val labelName: String = "Indépendant",
    val budgetCash: Long = 8000L,
    val skillsAvg: Int = 55,
    val ambition: Int = 60,       // 0..100
    val consistency: Int = 60,    // 0..100
    val riskAppetite: Int = 50,   // 0..100
    val popularity: PopularityProfileState = PopularityProfileState(),
    val fanSegments: FanSegmentsState = FanSegmentsState(),
    val songs: List<NpcSongRecord> = emptyList(),
    val albums: List<NpcAlbumRecord> = emptyList(),
    val activeTour: NpcTourRecord? = null,
    val lastReleaseDay: Int = -14,
    val nextDecisionDay: Int = 1,
    val hiatusUntilDay: Int = -1,
    val awardsWonCount: Int = 0,
    val activeSponsorBrandId: String = "",
    val preferredProducerId: String = "prod_nino_b",
    val careerGoal: String = "chart_top", // chart_top | album_era | world_tour | label_deal | viral_breakout
    val managerId: String = "",
    val memory: ActorMemoryProfile = ActorMemoryProfile()
)

@Serializable
data class SimulatedLabelState(
    val id: String = "",
    val name: String = "",
    val focusGenre: String = "pop",
    val tier: String = "indie", // indie | mid | major
    val treasury: Long = 250000L,
    val prestige: Int = 55,
    val rosterArtistIds: List<String> = emptyList(),
    val strategy: String = "talent_scout", // talent_scout | hit_factory | prestige_indie | global_major
    val royaltySharePct: Int = 22,
    val marketingBudgetWeekly: Long = 6000L,
    val totalRevenue: Long = 0L,
    val minFameRequired: Int = 10,
    val cautionLevel: Int = 25,
    val memory: ActorMemoryProfile = ActorMemoryProfile()
)

@Serializable
data class SimulatedProducerState(
    val id: String = "",
    val name: String = "",
    val specialtyGenre: String = "pop",
    val reputation: Int = 60,
    val busyUntilDay: Int = 0,
    val fee: Long = 1200L,
    val hitsProduced: Int = 0,
    val workingWithArtistId: String = "",
    val flopsProduced: Int = 0,
    val memory: ActorMemoryProfile = ActorMemoryProfile()
)

@Serializable
data class SimulatedManagerState(
    val id: String = "",
    val name: String = "",
    val specialty: String = "negociation", // negociation | international | festival | image
    val negotiationSkill: Int = 60,
    val commissionPct: Int = 15,
    val minFameRequired: Int = 10,
    val reputation: Int = 58,
    val rosterArtistIds: List<String> = emptyList(),
    val memory: ActorMemoryProfile = ActorMemoryProfile()
)

@Serializable
data class SimulatedMediaOutletState(
    val id: String = "",
    val name: String = "",
    val channel: String = "press", // press | radio | viral
    val editorialBias: String = "balanced", // prestige | viral | critical | mainstream
    val credibility: Int = 72,
    val reach: Long = 800000L,
    val artistTrust: Map<String, Int> = emptyMap(),
    val articlesPublished: Int = 0,
    val memory: ActorMemoryProfile = ActorMemoryProfile()
)

@Serializable
data class WorldCohortEntry(
    val cohortId: String = "",
    val region: String = "Europe",
    val genreId: String = "pop",
    val artistCount: Int = 400,
    val avgQuality: Int = 56,
    val saturationIndex: Double = 0.50,
    val momentum: Int = 0,
    val weeklyCohortStreams: Long = 2_400_000L
)

@Serializable
data class WorldCohortPoolState(
    val totalSimulatedPoolArtists: Int = 2800,
    val cohorts: List<WorldCohortEntry> = emptyList(),
    val globalCompetitionIndex: Double = 1.0,
    val lastUpdatedDay: Int = 0,
    val breakoutPromotionsCount: Int = 0
)

@Serializable
data class SimulatedRadioState(
    val id: String = "",
    val name: String = "",
    val genre: String = "Pop",
    val minPop: Int = 10,
    val reach: Long = 1000000L,
    val currentRotationSongIds: List<String> = emptyList(),
    val featuredArtistName: String = "",
    val featuredSongTitle: String = "",
    val lastRotationDay: Int = 0
)

@Serializable
data class SimulatedBrandState(
    val id: String = "",
    val name: String = "",
    val sector: String = "Mode",
    val budgetPool: Long = 40000L,
    val minFame: Int = 15,
    val activeArtistIds: List<String> = emptyList()
)

@Serializable
data class AwardSeasonWinnerRecord(
    val ceremonyId: String = "",
    val ceremonyName: String = "",
    val categoryName: String = "",
    val year: Int = 2026,
    val winnerArtistId: String = "",
    val winnerArtistName: String = "",
    val isPlayer: Boolean = false,
    val nominees: List<String> = emptyList()
)

@Serializable
data class GlobalSimulationState(
    val schemaVersion: Int = 1,
    val initialized: Boolean = false,
    val lastRealCatchupMs: Long = 0L,
    val lastSimulatedDay: Int = 0,
    val lastSimulatedWeek: Int = 1,
    val totalBackgroundTicks: Int = 0,
    val totalWorldEventsEmitted: Int = 0,
    val playerPopularity: PopularityProfileState = PopularityProfileState(),
    val playerFanSegments: FanSegmentsState = FanSegmentsState(),
    val npcArtists: Map<String, NpcArtistSimState> = emptyMap(),
    val labels: List<SimulatedLabelState> = emptyList(),
    val producers: List<SimulatedProducerState> = emptyList(),
    val radios: List<SimulatedRadioState> = emptyList(),
    val brands: List<SimulatedBrandState> = emptyList(),
    val awardWinners: List<AwardSeasonWinnerRecord> = emptyList(),
    val lastAwardYearSimulated: Int = 2025,
    val headlineLog: List<String> = emptyList(),
    val lastBackgroundSyncSummary: String = "",
    val managers: List<SimulatedManagerState> = emptyList(),
    val mediaOutlets: List<SimulatedMediaOutletState> = emptyList(),
    val worldCohortPool: WorldCohortPoolState = WorldCohortPoolState()
)

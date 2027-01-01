package com.allstarz.app.core.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class WorldCitySeed(
    val id: String,
    val name: String,
    val country: String = "",
    val countryCode: String = "",
    val continent: String = "Europe",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val region: String = "global"
)

@Serializable
data class WorldVenueSeed(
    val id: String,
    val name: String,
    val city: String = "",
    val country: String = "",
    val region: String = "",
    val capacity: Int = 500,
    val rent: Long = 1500L,
    val minFame: Int = 0,
    val type: String = "Salle",
    val tier: Int = 1
)

@Serializable
data class TourOpenerSeed(
    val id: String,
    val name: String,
    val genre: String = "pop",
    val costPerShow: Long = 500L,
    val hypeBoost: Int = 3
)

@Serializable
data class TourSponsorSeed(
    val id: String,
    val name: String,
    val minFame: Int = 0,
    val payout: Long = 5000L,
    val desc: String = ""
)

@Serializable
data class WorldVenuesCatalog(
    val cities: List<WorldCitySeed> = emptyList(),
    val venues: List<WorldVenueSeed> = emptyList(),
    val openers: List<TourOpenerSeed> = emptyList(),
    val sponsors: List<TourSponsorSeed> = emptyList()
)

@Serializable
data class StagePaletteSeed(
    val id: String,
    val label: String,
    val primary: String = "#111827",
    val secondary: String = "#1E293B",
    val accent: String = "#38BDF8",
    val light: String = "#38BDF8"
)

@Serializable
data class StageMaterialSeed(
    val id: String,
    val label: String,
    val roughness: Float = 0.6f,
    val metalness: Float = 0.2f,
    val opacity: Float = 1f,
    val emissive: Float = 0f
)

@Serializable
data class StageLedPresetSeed(
    val id: String,
    val label: String,
    val a: String = "#0EA5E9",
    val b: String = "#8B5CF6",
    val c: String = "#22D3EE"
)

@Serializable
data class StageLightingSeed(
    val id: String,
    val name: String,
    val ambientColor: String = "#1E293B",
    val keyColor: String = "#DBEAFE",
    val accentColor: String = "#38BDF8",
    val secondaryColor: String = "#A855F7",
    val fogDensity: Float = 0.018f,
    val fogColor: String = "#060913",
    val exposure: Float = 1.08f
)

@Serializable
data class StageShowroomEnvSeed(
    val id: String,
    val label: String,
    val bg: String = "#0C1020",
    val floor: String = "#111624",
    val fogDensity: Float = 0.016f
)

@Serializable
data class StageTemplateSeed(
    val id: String,
    val name: String,
    val tag: String = "",
    val recommendedFor: String = "salle",
    val desc: String = "",
    val paletteId: String = "midnight_cyan",
    val lightingPresetId: String = "arena_electric"
)

@Serializable
data class StageElementSeed(
    val type: String,
    val category: String,
    val label: String,
    val w: Float = 2f,
    val h: Float = 1f,
    val d: Float = 2f,
    val color: String = "#38BDF8",
    val material: String = "matte_dark",
    val shape: String = "box",
    val buildCost: Long = 0L,
    val transportCost: Long = 0L,
    val installCost: Long = 0L,
    val crew: Int = 1,
    val powerKw: Float = 1f,
    val impact: Int = 2
)

@Serializable
data class StageCatalogBundle(
    val materials: List<StageMaterialSeed> = emptyList(),
    val palettes: List<StagePaletteSeed> = emptyList(),
    val ledPresets: List<StageLedPresetSeed> = emptyList(),
    val lightingPresets: List<StageLightingSeed> = emptyList(),
    val showroomEnvs: List<StageShowroomEnvSeed> = emptyList(),
    val templates: List<StageTemplateSeed> = emptyList(),
    val elements: List<StageElementSeed> = emptyList()
)

@Serializable
data class RadioStationSeed(
    val id: String,
    val code: String = "RD",
    val name: String,
    val freq: String = "98.4",
    val country: String = "France",
    val city: String = "Paris",
    val genre: String = "Pop",
    val reach: Long = 1000000L,
    val color: String = "#38BDF8",
    val type: String = "National",
    val pop: Int = 80,
    val fee: Long = 900L,
    val minPop: Int = 5,
    val schedule: String = "",
    val editorial: String = ""
)

@Serializable
data class AwardCategorySeed(val id: String, val name: String, val metric: String = "overall")

@Serializable
data class AwardCeremonySeed(
    val id: String,
    val shortName: String,
    val name: String,
    val date: String = "",
    val city: String = "Paris",
    val prestige: Int = 90,
    val accent: String = "#FBBF24",
    val desc: String = "",
    val publicVote: Boolean = true,
    val categories: List<AwardCategorySeed> = emptyList()
)

@Serializable
data class BrandSeed(
    val id: String,
    val code: String = "BR",
    val name: String,
    val sector: String = "Mode",
    val value: Long = 100000000L,
    val fame: Int = 80,
    val positioning: String = "",
    val budget: Long = 15000L,
    val minFame: Int = 5,
    val minRep: Int = 20,
    val accent: String = "#F97316",
    val desc: String = ""
)

@Serializable
data class ForbesPersonSeed(
    val id: String,
    val name: String,
    val age: Int = 30,
    val role: String = "",
    val category: String = "artist",
    val netWorth: Long = 50000000L,
    val annualRev: Long = 10000000L,
    val trend: String = "+10%",
    val bio: String = ""
)

@Serializable
data class ForbesArticleSeed(
    val id: String,
    val date: String = "",
    val author: String = "",
    val title: String,
    val tag: String = "ÉCONOMIE",
    val summary: String = "",
    val body: String = ""
)

@Serializable
data class IndustryCompanySeed(
    val id: String,
    val name: String,
    val type: String = "",
    val city: String = "Paris",
    val employees: Int = 50,
    val valuation: Long = 10000000L,
    val verified: Boolean = true,
    val desc: String = ""
)

@Serializable
data class IndustryProSeed(
    val id: String,
    val name: String,
    val role: String = "",
    val company: String = "",
    val city: String = "Paris",
    val exp: String = "",
    val bio: String = ""
)

@Serializable
data class IndustryJobSeed(
    val id: String,
    val company: String = "",
    val title: String,
    val type: String = "Contrat",
    val budget: Long = 10000L,
    val location: String = "Paris",
    val desc: String = ""
)

@Serializable
data class DealMarketplaceSeed(
    val id: String,
    val kind: String = "distribution",
    val partner: String,
    val title: String,
    val baseAmount: Long = 15000L,
    val revSharePct: Int = 15,
    val durationWeeks: Int = 12,
    val obligations: String = ""
)

@Serializable
data class SnapDiscoverSeed(
    val id: String,
    val title: String,
    val channel: String,
    val tag: String,
    val color: String = "#4F46E5",
    val views: String = "100K"
)

@Serializable
data class ContactSeed(
    val id: String,
    val name: String,
    val role: String = "Industrie",
    val handle: String = "@contact",
    val archetype: String = "friend",
    val bio: String = ""
)

@Serializable
data class LabelOfferSeed(
    val id: String,
    val name: String,
    val advance: Long = 10000L,
    val royaltyPct: Int = 30,
    val minFans: Long = 0L,
    val minFame: Int = 0,
    val desc: String = ""
)

@Serializable
data class StaffSeed(
    val id: String,
    val name: String,
    val role: String = "",
    val weeklyCost: Long = 250L,
    val bonusDesc: String = ""
)

@Serializable
data class PlaylistSeed(
    val id: String,
    val name: String,
    val minQuality: Int = 50,
    val minListeners: Long = 0L,
    val boostPct: Int = 10,
    val desc: String = ""
)

@Serializable
data class RivalSeed(
    val id: String,
    val name: String,
    val handle: String = "",
    val genreId: String = "pop",
    val personality: String = "ambitieux",
    val city: String = "Paris",
    val fame: Int = 20,
    val popularity: Int = 20,
    val fans: Long = 15000L,
    val monthlyListeners: Long = 45000L,
    val totalStreams: Long = 120000L
)

@Serializable
data class AppsCatalogBundle(
    val rivals: List<RivalSeed> = emptyList(),
    val contacts: List<ContactSeed> = emptyList(),
    val labelOffers: List<LabelOfferSeed> = emptyList(),
    val staffCatalog: List<StaffSeed> = emptyList(),
    val playlists: List<PlaylistSeed> = emptyList(),
    val radioStations: List<RadioStationSeed> = emptyList(),
    val awardCeremonies: List<AwardCeremonySeed> = emptyList(),
    val brands: List<BrandSeed> = emptyList(),
    val forbesPeople: List<ForbesPersonSeed> = emptyList(),
    val forbesArticles: List<ForbesArticleSeed> = emptyList(),
    val companies: List<IndustryCompanySeed> = emptyList(),
    val pros: List<IndustryProSeed> = emptyList(),
    val jobs: List<IndustryJobSeed> = emptyList(),
    val dealMarketplace: List<DealMarketplaceSeed> = emptyList(),
    val snapDiscover: List<SnapDiscoverSeed> = emptyList()
)

data class LoadedAllStarzCatalogs(
    val worldVenues: WorldVenuesCatalog = WorldVenuesCatalog(),
    val stageCatalog: StageCatalogBundle = StageCatalogBundle(),
    val appsCatalog: AppsCatalogBundle = AppsCatalogBundle()
)

object BundledCatalogsLoader {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun loadAll(context: Context): LoadedAllStarzCatalogs = withContext(Dispatchers.IO) {
        val venues = loadAsset<WorldVenuesCatalog>(context, "data/world-venues.json") ?: WorldVenuesCatalog()
        val stage = loadAsset<StageCatalogBundle>(context, "data/stage-catalog.json") ?: StageCatalogBundle()
        val apps = loadAsset<AppsCatalogBundle>(context, "data/apps-catalog.json") ?: AppsCatalogBundle()
        LoadedAllStarzCatalogs(venues, stage, apps)
    }

    private inline fun <reified T> loadAsset(context: Context, path: String): T? {
        return runCatching {
            val raw = context.assets.open(path).bufferedReader().use { it.readText() }
            json.decodeFromString<T>(raw)
        }.getOrNull()
    }
}

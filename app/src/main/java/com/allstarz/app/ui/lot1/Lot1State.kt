package com.allstarz.app.ui.lot1

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.allstarz.app.core.design.AllStarzColorTheme
import com.allstarz.app.core.design.AllStarzUiStyle
import com.allstarz.app.core.model.DifficultyLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

private val Context.allStarzLot1Store by preferencesDataStore(name = "all_starz_lot1_prefs")

data class ArtistAvatarOption(
    val id: String,
    val label: String,
    val assetPath: String
)

data class ArtistGenreOption(
    val id: String,
    val name: String,
    val tagline: String,
    val songTitles: List<String>
)

data class ArtistOriginOption(
    val id: String,
    val name: String,
    val description: String,
    val perkLabel: String,
    val startingCash: Long,
    val startingFans: Long,
    val startingHype: Int,
    val startingFame: Int,
    val vocals: Int,
    val writing: Int,
    val production: Int,
    val stage: Int
)

object Lot1Catalog {
    val BASE_DATE: LocalDate = LocalDate.of(2026, 10, 30)

    val ARTIST_AVATARS: List<ArtistAvatarOption> = listOf(
        ArtistAvatarOption("pop", "Lumière Studio", "assets/images/artist_portrait_pop_1795252244416.jpg"),
        ArtistAvatarOption("urban", "Ombre & Ambre", "assets/images/artist_portrait_urban_1795252245054.jpg"),
        ArtistAvatarOption("electro", "Prisme Verre", "assets/images/artist_portrait_electro_1795252245354.jpg"),
        ArtistAvatarOption("soul", "Soul Dorée", "assets/images/avatar_producer_soul_1798219115710.jpg"),
        ArtistAvatarOption("rap", "Booth Nocturne", "assets/images/avatar_rapper_studio_1798219117199.jpg"),
        ArtistAvatarOption("indie", "Néon Urbain", "assets/images/avatar_singer_indie_1798219116273.jpg"),
    )

    val GENRES: List<ArtistGenreOption> = listOf(
        ArtistGenreOption("pop", "Pop", "Mélodies immédiates et grand public", listOf("Verre Liquide", "Minuit sur la Seine", "Éclat d’Été", "Mirage Doré", "Dernier Rappel")),
        ArtistGenreOption("urban", "Rap", "Plumes acérées et basses profondes", listOf("Béton & Cristal", "Couronne Froide", "Ligne 13", "Sans Sommeil", "Or Liquide")),
        ArtistGenreOption("hiphop", "Hip-hop", "Groove boom-bap et storytelling", listOf("Rive Droite", "Vieux Vinyle", "Quartier Nord", "Sous la Pluie", "Chapitre Un")),
        ArtistGenreOption("rnb", "R&B", "Harmonies feutrées et émotion vocale", listOf("Velours & Pluie", "Deux Heures du Matin", "Silence d’Or", "Lueur Ambrée", "Nuance")),
        ArtistGenreOption("afrobeat", "Afrobeat", "Percussions solaires et portée mondiale", listOf("Soleil d’Abidjan", "Ondes Dorées", "Rythme Clair", "Lagos Paris", "Horizon Chaud")),
        ArtistGenreOption("electro", "Électro", "Synthés analogiques et festivals", listOf("Réfraction", "Ondes Claires", "Prisme 04", "Aube Cobalt", "Vitesse Lumière")),
        ArtistGenreOption("trap", "Trap", "808 percutantes et énergie nocturne", listOf("Nuit Noire", "Chrome", "Vitesse Max", "Sans Détour", "Étage 40")),
        ArtistGenreOption("soul", "Soul", "Cuivres organiques et voix puissante", listOf("À Contre-Cœur", "L’Aube Blanche", "Satin", "Promesse", "Lumière Douce")),
        ArtistGenreOption("indie", "Rock / Indé", "Guitares organiques et authenticité", listOf("Verre Brisé", "Route Côtière", "Les Jours Lents", "Polaroïd", "Chambre 402")),
        ArtistGenreOption("latin", "Latin", "Rythmes reggaeton et tubes estivaux", listOf("Fuego Blanco", "Noche Clara", "Costa Azul", "Brisa", "Ritmo Vivo")),
    )

    val ORIGINS: List<ArtistOriginOption> = listOf(
        ArtistOriginOption(
            id = "bedroom",
            name = "Prodige de Chambre",
            description = "Des nuits entières à sculpter ton son sans réseau ni public.",
            perkLabel = "+15 Production · 5 000 € · Popularité 0",
            startingCash = 5000L,
            startingFans = 0L,
            startingHype = 0,
            startingFame = 0,
            vocals = 24,
            writing = 34,
            production = 38,
            stage = 18
        ),
        ArtistOriginOption(
            id = "stage",
            name = "Bête de Scène",
            description = "Prêt pour les premières petites salles locales à partir de zéro.",
            perkLabel = "+16 Scène · 5 500 € · Popularité 0",
            startingCash = 5500L,
            startingFans = 0L,
            startingHype = 0,
            startingFame = 0,
            vocals = 34,
            writing = 24,
            production = 20,
            stage = 38
        ),
        ArtistOriginOption(
            id = "viral",
            name = "Plume Indépendante",
            description = "Un carnet rempli d’idées brutes et une envie de percer par le texte.",
            perkLabel = "+14 Plume · 4 500 € · Popularité 0",
            startingCash = 4500L,
            startingFans = 0L,
            startingHype = 0,
            startingFame = 0,
            vocals = 28,
            writing = 38,
            production = 24,
            stage = 22
        ),
    )

    private val FRENCH_MONTHS = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    fun formatAccueilDateSingle(dayOffset: Int): String {
        val date = BASE_DATE.plusDays(max(0, dayOffset).toLong())
        val monthName = FRENCH_MONTHS[(date.monthValue - 1).coerceIn(0, 11)]
        return "${date.dayOfMonth} $monthName ${date.year}"
    }

    fun getArtistAge(startAge: Int, dayOffset: Int, weeksActive: Int): Int {
        val days = max(0, dayOffset)
        val weeks = max(1, weeksActive)
        val yearsElapsed = max(floor(days / 365.0).toInt(), floor((weeks - 1) / 52.0).toInt())
        return startAge + yearsElapsed
    }

    fun formatCurrencyEuro(amount: Long): String {
        val nf = NumberFormat.getIntegerInstance(Locale.FRANCE)
        val formatted = nf.format(amount).replace('\u00A0', ' ').replace('\u202F', ' ')
        return "$formatted €"
    }

    fun formatFullNumber(value: Long): String {
        val nf = NumberFormat.getIntegerInstance(Locale.FRANCE)
        return nf.format(value).replace('\u00A0', ' ').replace('\u202F', ' ')
    }

    fun formatCompactNumber(value: Long): String {
        val absVal = kotlin.math.abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> {
                val n = absVal / 1_000_000_000.0
                "$sign${String.format(Locale.FRANCE, if (n >= 10) "%.0f" else "%.1f", n).replace(",0", "")}Md"
            }
            absVal >= 1_000_000L -> {
                val n = absVal / 1_000_000.0
                "$sign${String.format(Locale.FRANCE, if (n >= 10) "%.0f" else "%.1f", n).replace(",0", "")}M"
            }
            absVal >= 1_000L -> {
                val n = absVal / 1_000.0
                "$sign${String.format(Locale.FRANCE, if (n >= 10) "%.0f" else "%.1f", n).replace(",0", "")}K"
            }
            else -> "$sign$absVal"
        }
    }
}

data class Lot1ArtistSkills(
    val vocals: Int = 24,
    val writing: Int = 34,
    val production: Int = 38,
    val stage: Int = 18
)

data class Lot1ArtistState(
    val stageName: String = "Nova",
    val genreId: String = "pop",
    val originId: String = "bedroom",
    val avatarUrl: String = Lot1Catalog.ARTIST_AVATARS.first().assetPath,
    val startAge: Int = 16,
    val dayOffset: Int = 0,
    val weeksActive: Int = 1,
    val cash: Long = 5000L,
    val energy: Int = 100,
    val maxEnergy: Int = 100,
    val inspiration: Int = 82,
    val hype: Int = 0,
    val fame: Int = 0,
    val reputation: Int = 45,
    val fans: Long = 0L,
    val monthlyListeners: Long = 0L,
    val onlineFollowerCount: Long = 0L,
    val playerPostCount: Int = 0,
    val totalRevenue: Long = 0L,
    val concertsPlayed: Int = 0,
    val songsRecorded: Int = 0,
    val songsReleased: Int = 0,
    val projectsReleased: Int = 0,
    val maxSongStreams: Long = 0L,
    val bestChartRank: Int = 999,
    val skills: Lot1ArtistSkills = Lot1ArtistSkills(),
    val subscribers: Long = 0L,
    val uniqueListeners: Long = 0L
) {
    val lifePercent: Int
        get() = ((energy.toFloat() / max(100, maxEnergy).toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    val popularityPercent: Int
        get() = ((hype * 0.65f + fame * 0.35f).roundToInt()).coerceIn(0, 100)

    val reputationPercent: Int
        get() = reputation.coerceIn(0, 100)

    val subscribersCount: Long
        get() = max(subscribers, onlineFollowerCount)

    val age: Int
        get() = Lot1Catalog.getArtistAge(startAge, dayOffset, weeksActive)

    val formattedDate: String
        get() = Lot1Catalog.formatAccueilDateSingle(dayOffset)

    val genreName: String
        get() = Lot1Catalog.GENRES.firstOrNull { it.id == genreId }?.name ?: "Pop"
}

data class Lot1Mission(
    val id: String,
    val title: String,
    val description: String,
    val rewardCash: Long,
    val rewardHype: Int,
    val targetValue: Long,
    val currentValue: Long,
    val completed: Boolean,
    val claimed: Boolean
)

enum class Lot1NewsTarget {
    MUSIC,
    CHARTS,
    APPS,
    ALLPRESS,
    FAN_MODAL,
    CLAIM_MISSION
}

data class Lot1NewsItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val meta: String,
    val priority: Boolean = false,
    val target: Lot1NewsTarget,
    val missionId: String? = null
)

data class Lot1TimeDeltaSummary(
    val periodLabel: String,
    val daysAdvanced: Int,
    val newDateLabel: String,
    val cashDelta: Long,
    val energyDelta: Int,
    val inspirationDelta: Int,
    val fansDelta: Long,
    val listenersDelta: Long,
    val highlightNote: String
)

data class Lot1TimeTransitionState(
    val isRunning: Boolean = false,
    val label: String = "",
    val summary: Lot1TimeDeltaSummary? = null
)

data class Lot1NotificationBadges(
    val chat: Int = 0,
    val apps: Int = 0,
    val music: Int = 0
)

data class Lot1UiState(
    val hasStartedCareer: Boolean = false,
    val isHydrated: Boolean = false,
    val colorTheme: AllStarzColorTheme = AllStarzColorTheme.ROYAL_PURPLE,
    val darkMode: Boolean = true,
    val uiStyle: AllStarzUiStyle = AllStarzUiStyle.LIQUID_GLASS,
    val artist: Lot1ArtistState = Lot1ArtistState(),
    val claimedMissionIds: Set<String> = emptySet(),
    val streamNews: List<Lot1NewsItem> = emptyList(),
    val badges: Lot1NotificationBadges = Lot1NotificationBadges(),
    val timeTransition: Lot1TimeTransitionState = Lot1TimeTransitionState(),
    val feedbackBanner: String? = null,
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL
) {
    val missions: List<Lot1Mission>
        get() = computeLot1Missions(artist, claimedMissionIds)

    val newsFeed: List<Lot1NewsItem>
        get() = buildAccueilNewsFeed(artist, missions, streamNews)
}

fun computeLot1Missions(
    artist: Lot1ArtistState,
    claimedMissionIds: Set<String>
): List<Lot1Mission> {
    data class Def(
        val id: String,
        val title: String,
        val desc: String,
        val cash: Long,
        val hype: Int,
        val target: Long,
        val current: Long
    )

    val defs = listOf(
        Def("m_first_song", "Première session studio", "Enregistre ton premier morceau dans Music.", 350L, 5, 1L, minOf(1L, artist.songsRecorded.toLong())),
        Def("m_first_release", "Première sortie officielle", "Publie un single sur Alltify.", 500L, 8, 1L, minOf(1L, artist.songsReleased.toLong())),
        Def("m_first_concert", "Baptême de la scène", "Joue ton premier concert ou showcase.", 650L, 8, 1L, minOf(1L, artist.concertsPlayed.toLong())),
        Def("m_1000_fans", "Cap des 1 000 fans", "Construis une base de 1 000 fans fidèles.", 1200L, 10, 1000L, minOf(1000L, artist.fans)),
        Def("m_top_200", "Entrée dans le Top 200 Global", "Place un titre dans le classement Chartz.", 1800L, 12, 1L, if (artist.bestChartRank <= 200) 1L else 0L),
        Def("m_first_project", "Premier Album ou EP", "Publie un EP, Mixtape, Album ou Deluxe.", 4500L, 16, 1L, minOf(1L, artist.projectsReleased.toLong())),
        Def("m_cert_gold", "Disque d’Or (100k écoutes)", "Atteins 100 000 écoutes sur un titre.", 8000L, 20, 100_000L, minOf(100_000L, artist.maxSongStreams)),
    )

    return defs.map { d ->
        Lot1Mission(
            id = d.id,
            title = d.title,
            description = d.desc,
            rewardCash = d.cash,
            rewardHype = d.hype,
            targetValue = d.target,
            currentValue = d.current,
            completed = d.current >= d.target,
            claimed = claimedMissionIds.contains(d.id)
        )
    }
}

private fun buildAccueilNewsFeed(
    artist: Lot1ArtistState,
    missions: List<Lot1Mission>,
    streamNews: List<Lot1NewsItem>
): List<Lot1NewsItem> {
    val items = mutableListOf<Lot1NewsItem>()

    missions.filter { it.completed && !it.claimed }.forEach { m ->
        items += Lot1NewsItem(
            id = "claim_${m.id}",
            title = m.title,
            subtitle = "Récompense : +${Lot1Catalog.formatCurrencyEuro(m.rewardCash)}",
            meta = "Réclamer",
            priority = true,
            target = Lot1NewsTarget.CLAIM_MISSION,
            missionId = m.id
        )
    }

    items += streamNews.take(4)

    if (items.size < 4) {
        val needed = 4 - items.size
        missions.filter { !it.completed }.take(needed).forEach { m ->
            val target = when (m.id) {
                "m_top_200" -> Lot1NewsTarget.CHARTS
                "m_first_concert", "m_1000_fans" -> Lot1NewsTarget.APPS
                else -> Lot1NewsTarget.MUSIC
            }
            items += Lot1NewsItem(
                id = "next_${m.id}",
                title = m.title,
                subtitle = m.description,
                meta = "${Lot1Catalog.formatCompactNumber(m.currentValue)}/${Lot1Catalog.formatCompactNumber(m.targetValue)}",
                priority = false,
                target = target
            )
        }
    }

    if (artist.dayOffset == 0 && streamNews.isEmpty() && items.size < 4) {
        items += Lot1NewsItem(
            id = "welcome_press",
            title = "Bienvenue dans ALL STARZ",
            subtitle = "Démarre ta carrière dans le Studio ou avance le temps.",
            meta = "AllPress",
            priority = false,
            target = Lot1NewsTarget.ALLPRESS
        )
    }

    return items.take(8)
}

class Lot1ViewModel(application: Application) : AndroidViewModel(application) {

    private object PrefKeys {
        val HAS_STARTED = booleanPreferencesKey("has_started_career")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val STAGE_NAME = stringPreferencesKey("stage_name")
        val GENRE_ID = stringPreferencesKey("genre_id")
        val ORIGIN_ID = stringPreferencesKey("origin_id")
        val AVATAR_URL = stringPreferencesKey("avatar_url")
        val DAY_OFFSET = intPreferencesKey("day_offset")
        val WEEKS_ACTIVE = intPreferencesKey("weeks_active")
        val CASH = longPreferencesKey("cash")
        val ENERGY = intPreferencesKey("energy")
        val INSPIRATION = intPreferencesKey("inspiration")
        val HYPE = intPreferencesKey("hype")
        val FAME = intPreferencesKey("fame")
        val REPUTATION = intPreferencesKey("reputation")
        val FANS = longPreferencesKey("fans")
        val LISTENERS = longPreferencesKey("listeners")
        val VOCALS = intPreferencesKey("vocals")
        val WRITING = intPreferencesKey("writing")
        val PRODUCTION = intPreferencesKey("production")
        val STAGE = intPreferencesKey("stage")
        val CLAIMED_MISSIONS = stringSetPreferencesKey("claimed_missions")
    }

    private val dataStore = application.allStarzLot1Store
    private val _uiState = MutableStateFlow(Lot1UiState())
    val uiState: StateFlow<Lot1UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = dataStore.data.first()
            val colorTheme = AllStarzColorTheme.fromId(prefs[PrefKeys.COLOR_THEME])
            val uiStyle = AllStarzUiStyle.fromId(prefs[PrefKeys.UI_STYLE])
            val darkMode = prefs[PrefKeys.DARK_MODE] ?: true
            val hasStarted = prefs[PrefKeys.HAS_STARTED] ?: false

            val artist = Lot1ArtistState(
                stageName = prefs[PrefKeys.STAGE_NAME] ?: "Nova",
                genreId = prefs[PrefKeys.GENRE_ID] ?: "pop",
                originId = prefs[PrefKeys.ORIGIN_ID] ?: "bedroom",
                avatarUrl = prefs[PrefKeys.AVATAR_URL] ?: Lot1Catalog.ARTIST_AVATARS.first().assetPath,
                dayOffset = prefs[PrefKeys.DAY_OFFSET] ?: 0,
                weeksActive = prefs[PrefKeys.WEEKS_ACTIVE] ?: 1,
                cash = prefs[PrefKeys.CASH] ?: 5000L,
                energy = prefs[PrefKeys.ENERGY] ?: 100,
                inspiration = prefs[PrefKeys.INSPIRATION] ?: 82,
                hype = prefs[PrefKeys.HYPE] ?: 0,
                fame = prefs[PrefKeys.FAME] ?: 0,
                reputation = prefs[PrefKeys.REPUTATION] ?: 45,
                fans = prefs[PrefKeys.FANS] ?: 0L,
                monthlyListeners = prefs[PrefKeys.LISTENERS] ?: 0L,
                skills = Lot1ArtistSkills(
                    vocals = prefs[PrefKeys.VOCALS] ?: 24,
                    writing = prefs[PrefKeys.WRITING] ?: 34,
                    production = prefs[PrefKeys.PRODUCTION] ?: 38,
                    stage = prefs[PrefKeys.STAGE] ?: 18
                )
            )
            val claimed = prefs[PrefKeys.CLAIMED_MISSIONS] ?: emptySet()

            _uiState.value = Lot1UiState(
                hasStartedCareer = hasStarted,
                isHydrated = true,
                colorTheme = colorTheme,
                darkMode = darkMode,
                uiStyle = uiStyle,
                artist = artist,
                claimedMissionIds = claimed
            )
        }
    }

    private fun persistState(state: Lot1UiState) {
        viewModelScope.launch {
            dataStore.edit { p ->
                p[PrefKeys.HAS_STARTED] = state.hasStartedCareer
                p[PrefKeys.COLOR_THEME] = state.colorTheme.id
                p[PrefKeys.DARK_MODE] = state.darkMode
                p[PrefKeys.UI_STYLE] = state.uiStyle.id
                p[PrefKeys.STAGE_NAME] = state.artist.stageName
                p[PrefKeys.GENRE_ID] = state.artist.genreId
                p[PrefKeys.ORIGIN_ID] = state.artist.originId
                p[PrefKeys.AVATAR_URL] = state.artist.avatarUrl
                p[PrefKeys.DAY_OFFSET] = state.artist.dayOffset
                p[PrefKeys.WEEKS_ACTIVE] = state.artist.weeksActive
                p[PrefKeys.CASH] = state.artist.cash
                p[PrefKeys.ENERGY] = state.artist.energy
                p[PrefKeys.INSPIRATION] = state.artist.inspiration
                p[PrefKeys.HYPE] = state.artist.hype
                p[PrefKeys.FAME] = state.artist.fame
                p[PrefKeys.REPUTATION] = state.artist.reputation
                p[PrefKeys.FANS] = state.artist.fans
                p[PrefKeys.LISTENERS] = state.artist.monthlyListeners
                p[PrefKeys.VOCALS] = state.artist.skills.vocals
                p[PrefKeys.WRITING] = state.artist.skills.writing
                p[PrefKeys.PRODUCTION] = state.artist.skills.production
                p[PrefKeys.STAGE] = state.artist.skills.stage
                p[PrefKeys.CLAIMED_MISSIONS] = state.claimedMissionIds
            }
        }
    }

    fun startCareer(stageName: String, genreId: String, originId: String, avatarUrl: String) {
        val origin = Lot1Catalog.ORIGINS.firstOrNull { it.id == originId } ?: Lot1Catalog.ORIGINS.first()
        val cleanName = stageName.trim().ifBlank { "Nova" }.take(28)
        val newArtist = Lot1ArtistState(
            stageName = cleanName,
            genreId = genreId,
            originId = origin.id,
            avatarUrl = avatarUrl.ifBlank { Lot1Catalog.ARTIST_AVATARS.first().assetPath },
            startAge = 16,
            dayOffset = 0,
            weeksActive = 1,
            cash = origin.startingCash,
            energy = 100,
            maxEnergy = 100,
            inspiration = 82,
            hype = origin.startingHype,
            fame = origin.startingFame,
            reputation = 45,
            fans = origin.startingFans,
            monthlyListeners = 0L,
            skills = Lot1ArtistSkills(
                vocals = origin.vocals,
                writing = origin.writing,
                production = origin.production,
                stage = origin.stage
            )
        )
        val updated = _uiState.value.copy(
            hasStartedCareer = true,
            artist = newArtist,
            claimedMissionIds = emptySet(),
            streamNews = listOf(
                Lot1NewsItem(
                    id = "launch_${System.currentTimeMillis()}",
                    title = "$cleanName lance sa carrière",
                    subtitle = "${origin.name} · ${newArtist.genreName} · AllPress",
                    meta = "Jour 1",
                    priority = true,
                    target = Lot1NewsTarget.ALLPRESS
                )
            ),
            feedbackBanner = "Carrière lancée avec ${Lot1Catalog.formatCurrencyEuro(origin.startingCash)} !"
        )
        _uiState.value = updated
        persistState(updated)
    }

    fun resetCareer() {
        val updated = _uiState.value.copy(
            hasStartedCareer = false,
            artist = Lot1ArtistState(),
            claimedMissionIds = emptySet(),
            streamNews = emptyList(),
            timeTransition = Lot1TimeTransitionState()
        )
        _uiState.value = updated
        persistState(updated)
    }

    fun setColorTheme(theme: AllStarzColorTheme) {
        val newDark = when (theme) {
            AllStarzColorTheme.LIGHT -> false
            AllStarzColorTheme.DARK -> true
            else -> _uiState.value.darkMode
        }
        val updated = _uiState.value.copy(colorTheme = theme, darkMode = newDark)
        _uiState.value = updated
        persistState(updated)
    }

    fun setDarkMode(dark: Boolean) {
        val currentTheme = _uiState.value.colorTheme
        val nextTheme = if (dark && currentTheme == AllStarzColorTheme.LIGHT) {
            AllStarzColorTheme.DARK
        } else if (!dark && currentTheme == AllStarzColorTheme.DARK) {
            AllStarzColorTheme.LIGHT
        } else {
            currentTheme
        }
        val updated = _uiState.value.copy(darkMode = dark, colorTheme = nextTheme)
        _uiState.value = updated
        persistState(updated)
    }

    fun setUiStyle(style: AllStarzUiStyle) {
        val updated = _uiState.value.copy(uiStyle = style)
        _uiState.value = updated
        persistState(updated)
    }

    fun setAvatarUrl(url: String) {
        if (url.isBlank()) return
        val updated = _uiState.value.copy(
            artist = _uiState.value.artist.copy(avatarUrl = url),
            feedbackBanner = "Photo de profil mise à jour."
        )
        _uiState.value = updated
        persistState(updated)
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackBanner = null) }
    }

    fun dismissTimeTransition() {
        _uiState.update { it.copy(timeTransition = Lot1TimeTransitionState()) }
    }

    fun trainSkill(skillKey: String) {
        val current = _uiState.value
        val a = current.artist
        if (skillKey == "rest") {
            val restCost = if (a.cash >= 90L) 90L else 0L
            val nextEnergy = (a.energy + 38).coerceAtMost(a.maxEnergy)
            val nextInsp = (a.inspiration + 24).coerceAtMost(100)
            val updated = current.copy(
                artist = a.copy(
                    cash = a.cash - restCost,
                    energy = nextEnergy,
                    inspiration = nextInsp
                ),
                feedbackBanner = if (restCost > 0L) {
                    "Repos terminé (-90 €) : +38 Vie · +24 Inspiration."
                } else {
                    "Repos gratuit terminé : +38 Vie · +24 Inspiration."
                }
            )
            _uiState.value = updated
            persistState(updated)
            return
        }

        if (a.cash < 80L) {
            _uiState.update { it.copy(feedbackBanner = "Il te faut 80 € pour une séance de coaching.") }
            return
        }
        if (a.energy < 15) {
            _uiState.update { it.copy(feedbackBanner = "Vie insuffisante (15 requis). Repose-toi d'abord !") }
            return
        }

        fun boost(currentVal: Int): Int {
            val gain = when {
                currentVal < 50 -> 4
                currentVal < 80 -> 3
                else -> 2
            }
            return (currentVal + gain).coerceAtMost(100)
        }

        val (nextSkills, label) = when (skillKey) {
            "vocals" -> a.skills.copy(vocals = boost(a.skills.vocals)) to "Voix"
            "writing" -> a.skills.copy(writing = boost(a.skills.writing)) to "Plume"
            "production" -> a.skills.copy(production = boost(a.skills.production)) to "Prod"
            "stage" -> a.skills.copy(stage = boost(a.skills.stage)) to "Scène"
            else -> return
        }

        val updated = current.copy(
            artist = a.copy(
                cash = a.cash - 80L,
                energy = (a.energy - 15).coerceAtLeast(0),
                inspiration = (a.inspiration + 5).coerceAtMost(100),
                skills = nextSkills
            ),
            feedbackBanner = "Coaching $label réussi (-80 € · -15 Vie · +5 Insp.) !"
        )
        _uiState.value = updated
        persistState(updated)
    }

    fun claimMission(missionId: String) {
        val current = _uiState.value
        val mission = current.missions.firstOrNull { it.id == missionId } ?: return
        if (!mission.completed || mission.claimed) return
        val a = current.artist
        val updated = current.copy(
            artist = a.copy(
                cash = a.cash + mission.rewardCash,
                totalRevenue = a.totalRevenue + mission.rewardCash
            ),
            claimedMissionIds = current.claimedMissionIds + missionId,
            feedbackBanner = "Objectif validé : +${Lot1Catalog.formatCurrencyEuro(mission.rewardCash)} !"
        )
        _uiState.value = updated
        persistState(updated)
    }

    fun advanceTime(mode: String) {
        if (_uiState.value.timeTransition.isRunning) return
        val (days, label) = when (mode) {
            "day" -> 1 to "Passage au jour suivant…"
            "week" -> 7 to "Simulation de la semaine…"
            else -> 30 to "Simulation du mois…"
        }

        _uiState.update {
            it.copy(timeTransition = Lot1TimeTransitionState(isRunning = true, label = label, summary = null))
        }

        viewModelScope.launch {
            delay(if (days == 1) 420L else if (days == 7) 580L else 720L)

            val current = _uiState.value
            val a = current.artist
            val newDay = a.dayOffset + days
            val newWeeks = max(1, (newDay / 7) + 1)

            // Passive daily recovery & gentle autonomous audience drift (expanded in LOT 2 full engine)
            val energyGain = when (days) {
                1 -> 12
                7 -> 28
                else -> 40
            }
            val inspGain = when (days) {
                1 -> 6
                7 -> 14
                else -> 22
            }
            val nextEnergy = (a.energy + energyGain).coerceAtMost(a.maxEnergy)
            val nextInsp = (a.inspiration + inspGain).coerceAtMost(100)

            val organicFanDelta = if (a.fans > 0L) {
                max(1L, ((a.fans * 0.008) * days * (0.85 + Random.nextDouble() * 0.35)).roundToLong())
            } else {
                0L
            }
            val listenersDelta = if (a.monthlyListeners > 0L || a.songsReleased > 0) {
                max(0L, (organicFanDelta * 1.4).roundToLong())
            } else {
                0L
            }
            val livingCost = if (days >= 30) -180L else 0L
            val cashDelta = livingCost

            val newDate = Lot1Catalog.formatAccueilDateSingle(newDay)
            val highlight = when {
                days >= 30 -> "Nouveau mois : vie & inspiration régénérées. Frais personnels : -180 €."
                days == 7 -> "Semaine écoulée : ton énergie remonte. Prêt pour le Studio !"
                else -> "Nouvelle journée au calendrier."
            }

            val newsEntry = Lot1NewsItem(
                id = "time_${System.currentTimeMillis()}",
                title = when (days) {
                    1 -> "Journée du $newDate"
                    7 -> "Bilan hebdo · Semaine $newWeeks"
                    else -> "Bilan mensuel · $newDate"
                },
                subtitle = highlight,
                meta = "+${nextEnergy - a.energy} Vie",
                priority = false,
                target = Lot1NewsTarget.ALLPRESS
            )

            val updatedArtist = a.copy(
                dayOffset = newDay,
                weeksActive = newWeeks,
                cash = max(0L, a.cash + cashDelta),
                energy = nextEnergy,
                inspiration = nextInsp,
                fans = a.fans + organicFanDelta,
                monthlyListeners = a.monthlyListeners + listenersDelta
            )

            val summary = Lot1TimeDeltaSummary(
                periodLabel = when (days) {
                    1 -> "+1 Jour"
                    7 -> "+1 Semaine"
                    else -> "+1 Mois"
                },
                daysAdvanced = days,
                newDateLabel = newDate,
                cashDelta = updatedArtist.cash - a.cash,
                energyDelta = nextEnergy - a.energy,
                inspirationDelta = nextInsp - a.inspiration,
                fansDelta = organicFanDelta,
                listenersDelta = listenersDelta,
                highlightNote = highlight
            )

            val updated = current.copy(
                artist = updatedArtist,
                streamNews = (listOf(newsEntry) + current.streamNews).take(6),
                timeTransition = Lot1TimeTransitionState(
                    isRunning = false,
                    label = "",
                    summary = summary
                )
            )
            _uiState.value = updated
            persistState(updated)
        }
    }
}

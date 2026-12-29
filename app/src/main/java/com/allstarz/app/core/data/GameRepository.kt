package com.allstarz.app.core.data

import android.content.Context
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ArtistSkills
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.FinanceEntry
import com.allstarz.app.core.model.RivalArtistState
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.core.model.WorldStateSeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.UUID

/**
 * Handles:
 * - Room full state save & load
 * - Loading original bundled `assets/data/world-state.json`
 * - Zero-WebView migration from exported legacy JSON saves (`all_starz_vanilla_save_v1` & 8 legacy keys)
 */
class GameRepository(
    private val context: Context,
    private val database: AllStarzDatabase
) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    suspend fun loadGameState(): AllStarzGameState? = withContext(Dispatchers.IO) {
        val slot = database.gameSaveDao().getSlot("primary") ?: return@withContext null
        runCatching {
            json.decodeFromString<AllStarzGameState>(slot.payloadJson)
        }.getOrNull()
    }

    suspend fun saveGameState(state: AllStarzGameState) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val stamped = state.copy(updatedAt = now)
        val payload = json.encodeToString(stamped)
        database.gameSaveDao().upsertSlot(
            GameSaveEntity(
                slotId = "primary",
                playerId = stamped.playerId,
                saveVersion = stamped.saveVersion,
                payloadJson = payload,
                updatedAt = now
            )
        )

        if (stamped.finances.isNotEmpty()) {
            database.financeDao().insertAll(
                stamped.finances.take(120).map { f ->
                    FinanceEntryEntity(
                        id = f.id,
                        week = f.week,
                        dayOffset = f.dayOffset,
                        label = f.label,
                        category = f.category,
                        amount = f.amount
                    )
                }
            )
        }

        if (stamped.industryMemory.events.isNotEmpty()) {
            database.industryEventDao().insertAll(
                stamped.industryMemory.events.take(250).map { e ->
                    IndustryEventEntity(
                        id = e.id,
                        type = e.type,
                        origin = e.origin,
                        dayOffset = e.dayOffset,
                        week = e.week,
                        timestampMs = e.timestampMs,
                        dedupeKey = e.dedupeKey,
                        summary = e.summary,
                        status = e.status
                    )
                }
            )
        }

        if (stamped.dramaEngine.history.isNotEmpty()) {
            database.dramaHistoryDao().insertAll(
                stamped.dramaEngine.history.take(40).map { h ->
                    DramaHistoryEntity(
                        eventId = h.eventId,
                        type = h.type,
                        title = h.title,
                        hashtag = h.hashtag,
                        severity = h.severity,
                        outcome = h.outcome,
                        summary = h.summary,
                        dayStart = h.dayStart,
                        dayEnd = h.dayEnd,
                        peakBuzz = h.peakBuzz,
                        resolvedAt = h.resolvedAt
                    )
                }
            )
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        database.gameSaveDao().deleteSlot("primary")
        database.financeDao().clearAll()
        database.industryEventDao().clearAll()
        database.dramaHistoryDao().clearAll()
    }

    suspend fun loadBundledWorldStateRivals(): List<RivalArtistState> = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.assets.open("data/world-state.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext emptyList()

        val seed = runCatching {
            json.decodeFromString<WorldStateSeed>(raw)
        }.getOrNull() ?: return@withContext emptyList()

        val list = seed.artists.values.map { a ->
            RivalArtistState(
                id = a.playerId,
                name = a.stageName,
                handle = "@" + a.stageName.lowercase().replace(Regex("[^a-z0-9]"), ""),
                genreId = a.genre.ifBlank { "pop" },
                personality = "ambitieux",
                city = "Paris",
                fame = a.fame.coerceIn(0, 100),
                popularity = a.fame.coerceIn(0, 100),
                fans = a.fans,
                monthlyListeners = a.monthlyListeners,
                totalStreams = a.totalStreams,
                avatarUrl = a.avatarUrl
            )
        }

        if (list.isNotEmpty()) {
            database.onlinePlayerCacheDao().upsertAll(
                list.map { r ->
                    OnlinePlayerCacheEntity(
                        playerId = r.id,
                        stageName = r.name,
                        genre = r.genreId,
                        avatarUrl = r.avatarUrl,
                        fans = r.fans,
                        monthlyListeners = r.monthlyListeners,
                        totalStreams = r.totalStreams,
                        fame = r.fame,
                        reputation = 60,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            )
        }
        list
    }

    suspend fun cacheOnlinePlayers(players: List<OnlinePlayerCacheEntity>) = withContext(Dispatchers.IO) {
        if (players.isNotEmpty()) {
            database.onlinePlayerCacheDao().upsertAll(players)
        }
    }

    /**
     * Imports a legacy web JSON save (`all_starz_vanilla_save_v1` or any of the 8 legacy keys)
     * directly into native `AllStarzGameState` without WebView.
     */
    fun parseLegacyWebSaveJson(rawJson: String): Result<AllStarzGameState> = runCatching {
        val root = json.parseToJsonElement(rawJson.trim()).jsonObject
        val artistObj = root["artist"]?.jsonObject ?: throw IllegalArgumentException("Bloc 'artist' introuvable.")
        val skillsObj = artistObj["skills"]?.jsonObject

        val artist = ArtistState(
            stageName = artistObj["stageName"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Nova" } ?: "Nova",
            genreId = artistObj["genre"]?.jsonPrimitive?.contentOrNull ?: "pop",
            originId = artistObj["origin"]?.jsonPrimitive?.contentOrNull ?: "bedroom",
            avatarUrl = artistObj["avatarUrl"]?.jsonPrimitive?.contentOrNull
                ?: "assets/images/artist_portrait_pop_1795252244416.jpg",
            homeCity = artistObj["homeCity"]?.jsonPrimitive?.contentOrNull ?: "Paris",
            labelId = artistObj["labelId"]?.jsonPrimitive?.contentOrNull ?: "independent",
            labelName = artistObj["labelName"]?.jsonPrimitive?.contentOrNull ?: "",
            startAge = artistObj["startAge"]?.jsonPrimitive?.intOrNull ?: 16,
            dayOffset = artistObj["dayOffset"]?.jsonPrimitive?.intOrNull ?: 0,
            weeksActive = (artistObj["weeksActive"]?.jsonPrimitive?.intOrNull ?: 1).coerceAtLeast(1),
            cash = artistObj["cash"]?.jsonPrimitive?.longOrNull ?: 5000L,
            totalRevenue = artistObj["totalRevenue"]?.jsonPrimitive?.longOrNull ?: 0L,
            totalExpenses = artistObj["totalExpenses"]?.jsonPrimitive?.longOrNull ?: 0L,
            energy = (artistObj["energy"]?.jsonPrimitive?.intOrNull ?: 100).coerceIn(0, 100),
            maxEnergy = (artistObj["maxEnergy"]?.jsonPrimitive?.intOrNull ?: 100).coerceAtLeast(100),
            inspiration = (artistObj["inspiration"]?.jsonPrimitive?.intOrNull ?: 82).coerceIn(0, 100),
            hype = (artistObj["hype"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(0, 100),
            fame = (artistObj["fame"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(0, 100),
            popularity = (artistObj["popularity"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(0, 100),
            reputation = (artistObj["reputation"]?.jsonPrimitive?.intOrNull ?: 45).coerceIn(0, 100),
            fans = artistObj["fans"]?.jsonPrimitive?.longOrNull ?: 0L,
            monthlyListeners = artistObj["monthlyListeners"]?.jsonPrimitive?.longOrNull ?: 0L,
            totalStreams = artistObj["totalStreams"]?.jsonPrimitive?.longOrNull ?: 0L,
            concertsPlayed = artistObj["concertsPlayed"]?.jsonPrimitive?.intOrNull ?: 0,
            skills = ArtistSkills(
                vocals = (skillsObj?.get("vocals")?.jsonPrimitive?.intOrNull ?: 24).coerceIn(0, 100),
                writing = (skillsObj?.get("writing")?.jsonPrimitive?.intOrNull ?: 34).coerceIn(0, 100),
                production = (skillsObj?.get("production")?.jsonPrimitive?.intOrNull ?: 38).coerceIn(0, 100),
                stage = (skillsObj?.get("stage")?.jsonPrimitive?.intOrNull ?: 18).coerceIn(0, 100)
            )
        )

        val songs = root["songs"]?.jsonArray?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            SongRecord(
                id = o["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString(),
                title = o["title"]?.jsonPrimitive?.contentOrNull ?: "Titre sans nom",
                genreId = o["genre"]?.jsonPrimitive?.contentOrNull ?: artist.genreId,
                quality = o["quality"]?.jsonPrimitive?.intOrNull ?: 60,
                released = o["released"]?.jsonPrimitive?.booleanOrNull ?: false,
                weeklyStreams = o["weeklyStreams"]?.jsonPrimitive?.longOrNull ?: 0L,
                totalStreams = o["totalStreams"]?.jsonPrimitive?.longOrNull ?: 0L,
                bestWeekStreams = o["bestWeekStreams"]?.jsonPrimitive?.longOrNull ?: 0L,
                certification = o["certification"]?.jsonPrimitive?.contentOrNull ?: "none"
            )
        } ?: emptyList()

        val finances = root["finances"]?.jsonArray?.take(100)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            FinanceEntry(
                id = o["id"]?.jsonPrimitive?.contentOrNull ?: "fin_${System.nanoTime()}",
                week = o["week"]?.jsonPrimitive?.intOrNull ?: artist.weeksActive,
                dayOffset = o["dayOffset"]?.jsonPrimitive?.intOrNull ?: artist.dayOffset,
                label = o["label"]?.jsonPrimitive?.contentOrNull ?: "Opération",
                category = o["category"]?.jsonPrimitive?.contentOrNull ?: "other",
                amount = o["amount"]?.jsonPrimitive?.longOrNull ?: 0L
            )
        } ?: emptyList()

        val claimed = root["claimedMissionIds"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?.toSet() ?: emptySet()

        val playerId = root["playerId"]?.jsonPrimitive?.contentOrNull
            ?.ifBlank { "plr_${UUID.randomUUID().toString().take(8)}" }
            ?: "plr_${UUID.randomUUID().toString().take(8)}"

        AllStarzGameState(
            saveVersion = 3,
            playerId = playerId,
            hasStartedCareer = true,
            updatedAt = System.currentTimeMillis(),
            artist = artist,
            songs = songs,
            finances = finances,
            claimedMissionIds = claimed
        )
    }

    companion object {
        val LEGACY_SAVE_KEYS = listOf(
            "all_starz_vanilla_save_v1",
            "all_starz_save_v1",
            "all_starz_save",
            "allstarz_save_v1",
            "allstarz_vanilla_save_v1",
            "all_starz_state",
            "all_starz_game",
            "allstarz_save",
            "all_starz_career_v1"
        )
    }
}

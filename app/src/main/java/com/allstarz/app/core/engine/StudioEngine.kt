package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.CollabHistoryItem
import com.allstarz.app.core.model.CollabRequestRecord
import com.allstarz.app.core.model.ProjectRecord
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.core.model.StreamNewsRecord
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Complete Studio 2.1.3 Engine:
 * - Written singles ("Singles écrits" / Crayon), Zero-energy recording ("Enregistrés" / Micro)
 * - Immediate or scheduled single/project releases, "Garder pour un album" reserve
 * - Album / Mixtape / Deluxe creation with concept, cover URI, platforms & promo
 * - Full Collaborations directory + negotiation/accept/refuse/confirm/counter/history workflow
 * - Studio purchases, equipment upgrades, producer contracts, Mix/Master, Clips & Promo
 */
object StudioEngine {
    data class ActionResult(val state: AllStarzGameState, val message: String, val success: Boolean = true)

    data class CollabArtistProfile(
        val id: String,
        val name: String,
        val handle: String,
        val genreLabel: String,
        val popularity: Int,
        val reputation: Int,
        val relationScore: Int,
        val collabCount: Int,
        val baseFee: Long,
        val bio: String
    )

    fun createSingle(
        state: AllStarzGameState,
        title: String,
        genreId: String,
        subGenres: List<String>,
        themes: List<String>,
        durationSec: Int,
        explicit: Boolean,
        isCollab: Boolean,
        featuringName: String,
        coverColorHex: String,
        mixTier: String = "standard",
        masterTier: String = "standard",
        releaseImmediately: Boolean = false,
        coverUri: String = "",
        isDissTrack: Boolean = false,
        lyrics: String = "",
        saveAsWritten: Boolean = false
    ): ActionResult {
        val cleanTitle = title.trim().ifBlank { StudioData.RANDOM_SINGLE_TITLES.random() }.take(40)
        val producer = StudioData.getProducer(state.studio.activeProducerId)
        val studio = StudioData.getStudio(state.studio.activeStudioId)

        val effectiveCollab = isCollab || featuringName.isNotBlank()
        val agencyQuality = CareerEcosystemEngine.getAgencyQualityBonus(state)
        val quality = StudioData.computeQualityPreview(
            vocals = state.artist.skills.vocals,
            writing = state.artist.skills.writing,
            production = state.artist.skills.production,
            inspiration = state.artist.inspiration,
            genreId = genreId,
            producerId = producer.id,
            studioId = studio.id,
            ownedEquipmentIds = state.studio.ownedEquipmentIds,
            mixTierId = mixTier,
            masterTierId = masterTier,
            isCollab = effectiveCollab,
            agencyQualityBonus = agencyQuality
        )

        if (saveAsWritten) {
            val songId = "sng_${UUID.randomUUID().toString().take(8)}"
            val writtenSong = SongRecord(
                id = songId,
                title = cleanTitle,
                genreId = genreId,
                quality = quality,
                released = false,
                releaseDay = state.artist.dayOffset,
                releaseWeek = state.artist.weeksActive,
                lifecyclePhase = "ecriture",
                certification = "none",
                streamMultiplier = if (effectiveCollab) 1.25 else 1.0,
                subGenres = subGenres.take(3),
                themes = themes.take(3),
                durationSec = durationSec.coerceIn(60, 659),
                explicit = explicit,
                isCollab = effectiveCollab,
                featuringName = featuringName.trim(),
                producerId = producer.id,
                studioId = studio.id,
                status = "written",
                mixTier = mixTier,
                masterTier = masterTier,
                platforms = listOf("alltify", "allmusic", "allcloud"),
                coverColorHex = coverColorHex,
                coverUri = coverUri,
                isDissTrack = isDissTrack,
                lyrics = lyrics.trim(),
                viralScore = if (isDissTrack) 24 else 0
            )
            var next = state.copy(
                songs = listOf(writtenSong) + state.songs,
                artist = state.artist.copy(
                    skills = state.artist.skills.copy(
                        writing = (state.artist.skills.writing + 1).coerceAtMost(100)
                    )
                ),
                streamNews = (listOf(
                    StreamNewsRecord(
                        id = "sng_w_${System.currentTimeMillis()}",
                        title = "Single écrit : $cleanTitle",
                        detail = "Prêt à enregistrer dans ✏️ Singles écrits ($quality/100)",
                        dateLabel = "J${state.artist.dayOffset + 1}",
                        category = "music",
                        deltaText = "Écrit"
                    )
                ) + state.streamNews).take(40)
            )
            next = IndustryBus.emit(next, "song.written", "StudioEngine", "song_$songId", cleanTitle).first
            return ActionResult(next, "« $cleanTitle » enregistré dans Singles écrits ($quality/100) !")
        }

        val costReduction = StudioData.EQUIPMENT_UPGRADES
            .filter { it.id in state.studio.ownedEquipmentIds }
            .sumOf { it.costReductionPct }
            .coerceAtMost(35)
        val durMult = StudioData.computeDurationCostMultiplier(durationSec)
        val rawCost = (producer.baseFee * durMult * (1.0 - costReduction / 100.0)).roundToLong()
        val sessionCost = if (state.artist.cash >= rawCost) rawCost else 0L
        val energyCost = studio.energyCost.coerceAtLeast(6)

        if (state.artist.energy < energyCost) {
            return ActionResult(state, "Vie insuffisante ($energyCost requis). Repose-toi d'abord !", false)
        }

        val diff = DifficultyEngine.fromGame(state)
        val initialStreams = if (releaseImmediately) {
            max(120L, (((quality * 14L) + (state.artist.fans / 6L) + Random.nextLong(80, 420)) * diff.streamYieldMult).roundToLong())
        } else 0L
        val initialSales = if (releaseImmediately) max(8L, initialStreams / 45L) else 0L
        val initialRev = if (releaseImmediately) max(1L, (initialStreams * 0.0042).roundToLong()) else 0L
        val songId = "sng_${UUID.randomUUID().toString().take(8)}"

        var newSong = SongRecord(
            id = songId,
            title = cleanTitle,
            genreId = genreId,
            quality = quality,
            released = releaseImmediately,
            releaseDay = state.artist.dayOffset,
            releaseWeek = state.artist.weeksActive,
            weeklyStreams = initialStreams,
            totalStreams = 0L, // AudienceEngine adds initialStreams cleanly
            bestWeekStreams = initialStreams,
            lifecyclePhase = if (releaseImmediately) "sortie" else "maquette",
            certification = "none",
            streamMultiplier = (if (effectiveCollab) 1.25 else 1.0) + (if (isDissTrack) 0.15 else 0.0),
            subGenres = subGenres.take(3),
            themes = themes.take(3),
            durationSec = durationSec.coerceIn(60, 659),
            explicit = explicit,
            isCollab = effectiveCollab,
            featuringName = featuringName.trim(),
            producerId = producer.id,
            studioId = studio.id,
            status = "finalise",
            mixTier = mixTier,
            masterTier = masterTier,
            platforms = listOf("alltify", "allmusic", "allcloud"),
            coverColorHex = coverColorHex,
            coverUri = coverUri,
            isDissTrack = isDissTrack,
            lyrics = lyrics.trim(),
            digitalSales = initialSales,
            revenueEarned = initialRev,
            streamHistory = if (releaseImmediately) listOf(initialStreams) else emptyList(),
            salesHistory = if (releaseImmediately) listOf(initialSales) else emptyList(),
            viralScore = if (releaseImmediately) ((quality / 2) + if (isDissTrack) 14 else 0).coerceIn(10, 90) else 0
        )

        var next = state
        if (sessionCost > 0L) {
            next = EmpireEngine.addFinanceEntry(next, "Session Studio : $cleanTitle", "studio", -sessionCost)
        }
        if (releaseImmediately && initialStreams > 0L) {
            val (audSong, audState) = AudienceEngine.applyTrackListening(next, newSong, initialStreams, "streaming")
            newSong = audSong.copy(totalStreams = initialStreams)
            next = audState
        }
        val gainHype = (if (releaseImmediately) 6 else 2) + (if (isDissTrack) 3 else 0)
        next = next.copy(
            artist = next.artist.copy(
                energy = (next.artist.energy - energyCost).coerceAtLeast(0),
                inspiration = (next.artist.inspiration - 6).coerceAtLeast(10),
                hype = (next.artist.hype + gainHype).coerceIn(0, 100),
                skills = next.artist.skills.copy(
                    vocals = (next.artist.skills.vocals + 1).coerceAtMost(100),
                    writing = (next.artist.skills.writing + 1).coerceAtMost(100),
                    production = (next.artist.skills.production + 1).coerceAtMost(100)
                )
            ),
            songs = listOf(newSong) + next.songs,
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "sng_news_${System.currentTimeMillis()}",
                    title = if (releaseImmediately) "Nouveau single : $cleanTitle" else "Single enregistré : $cleanTitle",
                    detail = "Qualité $quality/100 · Prod. ${producer.name}",
                    dateLabel = "J${next.artist.dayOffset + 1}",
                    category = "music",
                    deltaText = if (sessionCost > 0L) "-$sessionCost €" else "Gratuit"
                )
            ) + next.streamNews).take(40)
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(state, next, "Création single $cleanTitle", songId, "StudioEngine")
        next = IndustryBus.emit(next, if (releaseImmediately) "song.released" else "song.recorded", "StudioEngine", "song_$songId", "$cleanTitle ($quality/100)").first
        val msg = if (releaseImmediately) "Single \"$cleanTitle\" publié ($quality/100) !" else "Single \"$cleanTitle\" enregistré dans 🎤 Enregistrés ($quality/100) !"
        return ActionResult(next, msg)
    }

    /**
     * Records a written single (status "written" -> "finalise") at 0 energy cost matching Studio 2.1.3 UX.
     */
    fun recordWrittenSingle(state: AllStarzGameState, songId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId }
            ?: return ActionResult(state, "Single introuvable.", false)
        if (song.status != "written") {
            return ActionResult(state, "Ce single est déjà enregistré.", false)
        }
        val producer = StudioData.getProducer(state.studio.activeProducerId)
        val studio = StudioData.getStudio(state.studio.activeStudioId)
        val recordedQuality = StudioData.computeQualityPreview(
            vocals = state.artist.skills.vocals,
            writing = state.artist.skills.writing,
            production = state.artist.skills.production,
            inspiration = state.artist.inspiration,
            genreId = song.genreId,
            producerId = producer.id,
            studioId = studio.id,
            ownedEquipmentIds = state.studio.ownedEquipmentIds,
            mixTierId = song.mixTier,
            masterTierId = song.masterTier,
            isCollab = song.isCollab,
            agencyQualityBonus = CareerEcosystemEngine.getAgencyQualityBonus(state)
        ).coerceAtLeast(song.quality)

        val updatedSong = song.copy(
            status = "finalise",
            quality = recordedQuality,
            producerId = producer.id,
            studioId = studio.id,
            lifecyclePhase = "maquette"
        )
        var next = state.copy(
            songs = state.songs.map { if (it.id == songId) updatedSong else it },
            artist = state.artist.copy(
                skills = state.artist.skills.copy(
                    vocals = (state.artist.skills.vocals + 1).coerceAtMost(100),
                    production = (state.artist.skills.production + 1).coerceAtMost(100)
                )
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "rec_${System.currentTimeMillis()}",
                    title = "Enregistré : ${song.title}",
                    detail = "Qualité $recordedQuality/100 · Disponible au Micro",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "music",
                    deltaText = "$recordedQuality/100"
                )
            ) + state.streamNews).take(40)
        )
        next = IndustryBus.emit(next, "song.recorded", "StudioEngine", "song_$songId", "${song.title} ($recordedQuality/100)").first
        return ActionResult(next, "« ${song.title} » enregistré ($recordedQuality/100) ! Disponible dans 🎤 Enregistrés.")
    }

    fun toggleReserveForAlbum(state: AllStarzGameState, songId: String, reserveFlag: Boolean? = null): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        val nextFlag = reserveFlag ?: !song.reservedForAlbum
        val next = state.copy(
            songs = state.songs.map { if (it.id == songId) it.copy(reservedForAlbum = nextFlag) else it }
        )
        return ActionResult(
            next,
            if (nextFlag) "« ${song.title} » gardé pour un album !"
            else "Réserve album retirée pour « ${song.title} »."
        )
    }

    fun releaseSingle(
        state: AllStarzGameState,
        songId: String,
        scheduledDay: Int = -1,
        platforms: List<String> = listOf("alltify", "allmusic", "allcloud")
    ): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        if (song.released) return ActionResult(state, "Déjà publié !", false)

        if (scheduledDay > state.artist.dayOffset) {
            val updatedSong = song.copy(
                status = "finalise",
                scheduledDay = scheduledDay,
                platforms = platforms.ifEmpty { listOf("alltify") }
            )
            val next = state.copy(
                songs = state.songs.map { if (it.id == songId) updatedSong else it },
                streamNews = (listOf(
                    StreamNewsRecord(
                        id = "sch_${System.currentTimeMillis()}",
                        title = "Sortie planifiée : ${song.title}",
                        detail = "Prévu au jour ${scheduledDay + 1}",
                        dateLabel = "J${state.artist.dayOffset + 1}",
                        category = "music",
                        deltaText = "Planifié"
                    )
                ) + state.streamNews).take(40)
            )
            return ActionResult(next, "Sortie de « ${song.title} » planifiée !")
        }

        val diff = DifficultyEngine.fromGame(state)
        val platMult = 1.0 + ((platforms.size - 1).coerceAtLeast(0) * 0.12)
        val firstStreams = max(180L, (((song.quality * 16L) + (state.artist.fans / 4L) + Random.nextLong(120, 650)) * platMult * diff.streamYieldMult).roundToLong())
        val firstSales = max(12L, firstStreams / 42L)
        val firstRev = max(1L, (firstStreams * 0.0042).roundToLong())
        val (audSong, audState) = AudienceEngine.applyTrackListening(state, song, firstStreams, "streaming")
        val updatedSong = audSong.copy(
            status = "finalise",
            released = true,
            scheduledDay = -1,
            releaseDay = state.artist.dayOffset,
            releaseWeek = state.artist.weeksActive,
            platforms = platforms.ifEmpty { listOf("alltify") },
            weeklyStreams = firstStreams,
            totalStreams = song.totalStreams + firstStreams,
            bestWeekStreams = max(song.bestWeekStreams, firstStreams),
            digitalSales = song.digitalSales + firstSales,
            revenueEarned = song.revenueEarned + firstRev,
            streamHistory = song.streamHistory + firstStreams,
            salesHistory = song.salesHistory + firstSales,
            viralScore = (song.quality / 2 + platforms.size * 4 + if (song.isDissTrack) 12 else 0).coerceIn(15, 95),
            lifecyclePhase = "sortie"
        )
        val pressHypeBonus = CareerEcosystemEngine.getAgencyPressHypeBonus(state)
        var next = audState.copy(
            songs = audState.songs.map { if (it.id == songId) updatedSong else it },
            artist = audState.artist.copy(
                hype = (audState.artist.hype + 8 + pressHypeBonus).coerceIn(0, 100),
                fame = (audState.artist.fame + if (song.quality >= 75) 3 else 1).coerceIn(0, 100)
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "rel_${System.currentTimeMillis()}",
                    title = "Sortie officielle : ${song.title}",
                    detail = "${platforms.size} plateformes · +$firstStreams streams",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "music",
                    deltaText = "+$firstStreams"
                )
            ) + audState.streamNews).take(40)
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(state, next, "Sortie single ${song.title}", songId, "StudioEngine")
        next = IndustryBus.emit(next, "song.released", "StudioEngine", "rel_$songId", song.title).first
        return ActionResult(next, "\"${song.title}\" est en ligne sur ${platforms.size} plateformes !")
    }

    fun upgradeMixMaster(state: AllStarzGameState, songId: String, tierId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        val tier = StudioData.getServiceTier(tierId)
        val totalCost = tier.mixCost + tier.masterCost
        if (state.artist.cash < totalCost) {
            return ActionResult(state, "Budget insuffisant ($totalCost € requis).", false)
        }
        val bonus = ((tier.mixBonus + tier.masterBonus) / 3).coerceAtLeast(3)
        val updated = song.copy(
            mixTier = tierId,
            masterTier = tierId,
            quality = (song.quality + bonus).coerceAtMost(99)
        )
        var next = EmpireEngine.addFinanceEntry(state, "Mix & Master ${tier.label} · ${song.title}", "studio", -totalCost)
        next = next.copy(songs = next.songs.map { if (it.id == songId) updated else it })
        return ActionResult(next, "Mix & Master ${tier.label} appliqué (+$bonus qualité) !")
    }

    fun shootMusicVideo(state: AllStarzGameState, songId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        if (song.hasClip) return ActionResult(state, "Ce titre possède déjà un clip vidéo.", false)
        val cost = 1400L
        if (state.artist.cash < cost) return ActionResult(state, "Budget insuffisant (1 400 € requis).", false)
        val streamBoost = max(450L, ((song.quality * 22L) + (state.artist.fans / 3L)))
        val salesBoost = max(10L, streamBoost / 60L)
        val revBoost = max(2L, (streamBoost * 0.0042).roundToLong())
        var next = EmpireEngine.addFinanceEntry(state, "Clip vidéo · ${song.title}", "promo", -cost)
        val (audSong, audState) = AudienceEngine.applyTrackListening(next, song, streamBoost, "viral")
        val updated = audSong.copy(
            hasClip = true,
            streamMultiplier = (song.streamMultiplier + 0.25).coerceAtMost(3.5),
            totalStreams = song.totalStreams + streamBoost,
            weeklyStreams = song.weeklyStreams + streamBoost,
            digitalSales = song.digitalSales + salesBoost,
            revenueEarned = song.revenueEarned + revBoost,
            streamHistory = (song.streamHistory + (song.weeklyStreams + streamBoost)).takeLast(24),
            salesHistory = (song.salesHistory + salesBoost).takeLast(24),
            viralScore = (song.viralScore + 18).coerceAtMost(100)
        )
        next = audState.copy(
            songs = audState.songs.map { if (it.id == songId) updated else it },
            artist = audState.artist.copy(
                hype = (audState.artist.hype + 10).coerceIn(0, 100),
                fame = (audState.artist.fame + 3).coerceIn(0, 100)
            )
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(state, next, "Clip vidéo ${song.title}", songId, "StudioEngine")
        return ActionResult(next, "Clip de \"${song.title}\" publié (+$streamBoost vues/streams) !")
    }

    fun launchPromo(state: AllStarzGameState, songId: String, promoId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        val promo = StudioData.PROMO_METHODS.firstOrNull { it.id == promoId } ?: return ActionResult(state, "Campagne introuvable.", false)
        if (promoId in song.promoMethods) return ActionResult(state, "Campagne déjà active sur ce titre.", false)
        if (state.artist.cash < promo.cost) return ActionResult(state, "Budget insuffisant (${promo.cost} € requis).", false)

        val instantStreams = max(320L, ((song.quality * 12L) + (promo.streamBoostPct * 18L) + (state.artist.fans / 5L)))
        val salesBoost = max(6L, instantStreams / 65L)
        val revBoost = max(1L, (instantStreams * 0.0042).roundToLong())
        var next = EmpireEngine.addFinanceEntry(state, "Promo ${promo.label} · ${song.title}", "promo", -promo.cost)
        val channel = if (promoId.contains("playlist", true)) "playlist" else if (promoId.contains("radio", true)) "radio" else "viral"
        val (audSong, audState) = AudienceEngine.applyTrackListening(next, song, instantStreams, channel)
        val updated = audSong.copy(
            promoMethods = song.promoMethods + promoId,
            playlistAdds = song.playlistAdds + if (channel == "playlist") 3 else 0,
            streamMultiplier = (song.streamMultiplier + promo.streamBoostPct / 100.0).coerceAtMost(4.0),
            weeklyStreams = song.weeklyStreams + instantStreams,
            totalStreams = song.totalStreams + instantStreams,
            digitalSales = song.digitalSales + salesBoost,
            revenueEarned = song.revenueEarned + revBoost,
            streamHistory = (song.streamHistory + (song.weeklyStreams + instantStreams)).takeLast(24),
            salesHistory = (song.salesHistory + salesBoost).takeLast(24),
            viralScore = (song.viralScore + promo.hypeGain).coerceAtMost(100)
        )
        next = audState.copy(
            songs = audState.songs.map { if (it.id == songId) updated else it },
            artist = audState.artist.copy(
                hype = (audState.artist.hype + promo.hypeGain).coerceIn(0, 100)
            )
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(state, next, "Promo ${promo.label}", songId, "StudioEngine")
        return ActionResult(next, "${promo.label} lancée sur \"${song.title}\" (+$instantStreams streams) !")
    }

    fun createAlbum(
        state: AllStarzGameState,
        title: String,
        trackIds: List<String>,
        coverColorHex: String,
        releaseNow: Boolean = true,
        format: String = "album",
        concept: String = "",
        coverUri: String = "",
        scheduledDay: Int = -1,
        platforms: List<String> = listOf("alltify", "allmusic", "allcloud", "allradio", "alltub"),
        promoMethod: String = "",
        parentAlbumId: String = ""
    ): ActionResult {
        val parentProj = if (format == "deluxe" && parentAlbumId.isNotBlank()) {
            state.projects.firstOrNull { it.id == parentAlbumId }
        } else null
        val mergedTrackIds = if (parentProj != null) {
            (parentProj.trackIds + trackIds).distinct()
        } else trackIds.distinct()

        if (mergedTrackIds.isEmpty()) return ActionResult(state, "Sélectionne au moins 1 titre pour le projet.", false)
        val cleanTitle = title.trim().ifBlank {
            when (format) {
                "mixtape" -> "Nouvelle Mixtape"
                "deluxe" -> if (parentProj != null) "${parentProj.title} (Deluxe)" else "Édition Deluxe"
                else -> "Nouvel Album"
            }
        }.take(45)

        val resolvedFormat = format.ifBlank {
            when {
                mergedTrackIds.size >= 7 -> "album"
                mergedTrackIds.size >= 3 -> "ep"
                else -> "mixtape"
            }
        }
        val selectedSongs = state.songs.filter { it.id in mergedTrackIds }
        val avgQuality = if (selectedSongs.isNotEmpty()) selectedSongs.map { it.quality }.average().toInt() else 65
        val projId = "prj_${UUID.randomUUID().toString().take(8)}"

        val isScheduled = scheduledDay > state.artist.dayOffset
        val publishNow = releaseNow && !isScheduled
        val promoMeta = if (promoMethod.isNotBlank()) StudioData.PROMO_METHODS.firstOrNull { it.id == promoMethod } else null
        val promoMult = if (promoMeta != null) 1.0 + (promoMeta.streamBoostPct / 100.0) else 1.0
        val projectStreams = if (publishNow) {
            max(600L, (((selectedSongs.size * avgQuality * 18L) + state.artist.fans) * promoMult).roundToLong())
        } else 0L
        val projectSales = if (publishNow) max(20L, projectStreams / 55L) else 0L
        val projectRev = if (publishNow) max(3L, (projectStreams * 0.0042).roundToLong()) else 0L

        val project = ProjectRecord(
            id = projId,
            title = cleanTitle,
            format = resolvedFormat,
            released = publishNow,
            releaseWeek = state.artist.weeksActive,
            trackIds = mergedTrackIds,
            genreId = selectedSongs.firstOrNull()?.genreId ?: state.artist.genreId,
            coverColorHex = coverColorHex,
            coverUri = coverUri,
            concept = concept.trim(),
            scheduledDay = if (isScheduled) scheduledDay else -1,
            platforms = platforms.ifEmpty { listOf("alltify", "allmusic") },
            promoMethods = if (promoMethod.isNotBlank()) listOf(promoMethod) else emptyList(),
            parentAlbumId = parentAlbumId,
            isDeluxe = resolvedFormat == "deluxe",
            bonusTrackIds = if (parentProj != null) trackIds else emptyList(),
            description = concept.trim().ifBlank {
                "${resolvedFormat.uppercase()} · ${mergedTrackIds.size} titres · Qualité moy. $avgQuality/100"
            },
            totalStreams = projectStreams,
            weeklyStreams = projectStreams,
            salesCount = projectSales,
            revenueEarned = projectRev,
            streamHistory = if (publishNow) listOf(projectStreams) else emptyList(),
            salesHistory = if (publishNow) listOf(projectSales) else emptyList()
        )

        val perTrackGain = if (publishNow && mergedTrackIds.isNotEmpty()) projectStreams / mergedTrackIds.size else 0L
        var audState = state
        val updatedSongs = state.songs.map { s ->
            if (s.id in mergedTrackIds) {
                val trackAlreadyReleased = s.released
                val (audSong, nextAudState) = if (publishNow && perTrackGain > 0L) {
                    AudienceEngine.applyTrackListening(audState, s, perTrackGain, "streaming")
                } else {
                    s to audState
                }
                audState = nextAudState
                audSong.copy(
                    projectId = projId,
                    reservedForAlbum = false,
                    released = s.released || publishNow,
                    scheduledDay = if (isScheduled && !s.released) scheduledDay else s.scheduledDay,
                    totalStreams = s.totalStreams + perTrackGain,
                    weeklyStreams = if (publishNow) s.weeklyStreams + perTrackGain else s.weeklyStreams,
                    streamHistory = if (publishNow && !trackAlreadyReleased) s.streamHistory + perTrackGain else s.streamHistory,
                    salesHistory = if (publishNow && !trackAlreadyReleased) s.salesHistory + max(1L, perTrackGain / 45L) else s.salesHistory
                )
            } else s
        }

        var next = audState.copy(
            projects = listOf(project) + audState.projects,
            songs = updatedSongs,
            artist = audState.artist.copy(
                hype = (audState.artist.hype + if (publishNow) 14 + (promoMeta?.hypeGain ?: 0) else 4).coerceIn(0, 100),
                fame = (audState.artist.fame + if (publishNow) 5 else 0).coerceIn(0, 100),
                totalStreams = max(audState.artist.totalStreams, state.artist.totalStreams + projectStreams)
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "alb_${System.currentTimeMillis()}",
                    title = if (isScheduled) "${resolvedFormat.uppercase()} planifié : $cleanTitle" else "Sortie ${resolvedFormat.uppercase()} : $cleanTitle",
                    detail = "${mergedTrackIds.size} titres · Qualité $avgQuality/100",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "music",
                    deltaText = if (publishNow) "+$projectStreams" else "Planifié"
                )
            ) + audState.streamNews).take(40)
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(state, next, "Création projet $cleanTitle", projId, "StudioEngine")
        next = IndustryBus.emit(next, if (publishNow) "project.released" else "project.scheduled", "StudioEngine", "prj_$projId", cleanTitle).first
        val msg = when {
            isScheduled -> "${resolvedFormat.uppercase()} \"$cleanTitle\" planifié !"
            publishNow -> "${resolvedFormat.uppercase()} \"$cleanTitle\" publié (${mergedTrackIds.size} titres) !"
            else -> "${resolvedFormat.uppercase()} \"$cleanTitle\" sauvegardé (${mergedTrackIds.size} titres) !"
        }
        return ActionResult(next, msg)
    }

    /**
     * Automatically publishes any single or album whose scheduledDay has been reached during time progression.
     */
    fun processScheduledReleases(state: AllStarzGameState): AllStarzGameState {
        var cur = state
        val curDay = cur.artist.dayOffset
        val dueSongs = cur.songs.filter { !it.released && it.scheduledDay in 0..curDay }
        dueSongs.forEach { s ->
            cur = releaseSingle(cur, s.id, scheduledDay = -1, platforms = s.platforms).state
        }
        val dueProjects = cur.projects.filter { !it.released && it.scheduledDay in 0..curDay }
        if (dueProjects.isNotEmpty()) {
            val releasedIds = dueProjects.map { it.id }.toSet()
            var addStreams = 0L
            val nextProjects = cur.projects.map { p ->
                if (p.id in releasedIds) {
                    val tracks = cur.songs.filter { it.id in p.trackIds }
                    val avgQ = if (tracks.isNotEmpty()) tracks.map { it.quality }.average().toInt() else 65
                    val diff = DifficultyEngine.fromGame(cur)
                    val streams = max(600L, ((tracks.size * avgQ * 18L + cur.artist.fans) * diff.streamYieldMult).roundToLong())
                    val sales = max(20L, streams / 55L)
                    val rev = max(3L, (streams * 0.0042).roundToLong())
                    addStreams += streams
                    p.copy(
                        released = true,
                        scheduledDay = -1,
                        releaseWeek = cur.artist.weeksActive,
                        totalStreams = p.totalStreams + streams,
                        weeklyStreams = streams,
                        salesCount = p.salesCount + sales,
                        revenueEarned = p.revenueEarned + rev,
                        streamHistory = p.streamHistory + streams,
                        salesHistory = p.salesHistory + sales
                    )
                } else p
            }
            val trackIdsToPublish = dueProjects.flatMap { it.trackIds }.toSet()
            val nextSongs = cur.songs.map { s ->
                if (s.id in trackIdsToPublish && !s.released) {
                    s.copy(released = true, scheduledDay = -1, releaseDay = curDay, releaseWeek = cur.artist.weeksActive)
                } else s
            }
            cur = cur.copy(
                projects = nextProjects,
                songs = nextSongs,
                artist = cur.artist.copy(hype = (cur.artist.hype + 10).coerceIn(0, 100))
            )
            val leadTrack = cur.songs.firstOrNull { it.id in trackIdsToPublish }
            if (leadTrack != null && addStreams > 0L) {
                val (updatedLead, withAud) = AudienceEngine.applyTrackListening(cur, leadTrack, addStreams, "streaming")
                cur = withAud.copy(
                    songs = withAud.songs.map {
                        if (it.id == updatedLead.id) updatedLead.copy(totalStreams = updatedLead.totalStreams + addStreams) else it
                    }
                )
            } else if (addStreams > 0L) {
                cur = cur.copy(artist = cur.artist.copy(totalStreams = cur.artist.totalStreams + addStreams))
            }
            cur = StatisticsIntegrityEngine.validateAndAuditState(cur).first
        }
        return cur
    }

    // ------------------------------------------------------------------------
    // COLLABORATIONS ENGINE (Envoyer, Reçues, Envoyées, Confirmées, Historique)
    // ------------------------------------------------------------------------

    fun getCollabDirectory(state: AllStarzGameState): List<CollabArtistProfile> {
        val existingRivals = state.rivals
        val fallbackArtists = if (existingRivals.size >= 8) emptyList() else listOf(
            CollabArtistProfile("clb_kairo", "Kairo Vance", "@kairovance", "Hip-Hop", 74, 70, 58, 1, 1400L, "Rappeur mélodique entre Paris et Bruxelles."),
            CollabArtistProfile("clb_lyra", "Lyra Solis", "@lyrasolis", "Pop", 82, 78, 52, 0, 2100L, "Voix Pop internationale à forte rotation."),
            CollabArtistProfile("clb_zayn_m", "Milo T", "@milot_off", "R&B", 61, 64, 66, 2, 950L, "Auteur-interprète R&B nocturne & soul."),
            CollabArtistProfile("clb_aya_n", "Soraia", "@soraia.wav", "Afrobeats", 77, 72, 60, 0, 1650L, "Groove Afro-fusion & refrains solaires."),
            CollabArtistProfile("clb_axel", "Axel K.", "@axelk", "Électronique", 68, 74, 54, 1, 1250L, "Producteur & toplineur French Touch."),
            CollabArtistProfile("clb_nina", "Nina Vesper", "@ninavesper", "Trap", 69, 65, 62, 0, 1150L, "Flow tranchant et esthétique sombre.")
        )

        val fromRivals = existingRivals.map { r ->
            val genreLabel = StudioData.getGenrePill(r.genreId).label
            val pop = r.popularity.coerceAtLeast(r.fame).coerceIn(10, 99)
            val baseRelation = state.artistRelations[r.id] ?: (42 + (abs(r.name.hashCode()) % 30)).coerceIn(25, 88)
            val collabCount = state.collabRequests.count { it.artistId == r.id && it.status == "confirmed" }
            val fee = max(350L, (pop * 28L + (if (r.fame >= 70) 600L else 0L)))
            CollabArtistProfile(
                id = r.id,
                name = r.name,
                handle = r.handle,
                genreLabel = genreLabel,
                popularity = pop,
                reputation = (pop - 4 + (abs(r.id.hashCode()) % 12)).coerceIn(20, 98),
                relationScore = baseRelation,
                collabCount = collabCount,
                baseFee = fee,
                bio = "Artiste ${genreLabel} basé à ${r.city} · Profil ${r.personality}."
            )
        }

        val merged = (fromRivals + fallbackArtists.filter { fb -> fromRivals.none { it.name.equals(fb.name, true) } })
        return merged.sortedByDescending { it.popularity }
    }

    fun ensureIncomingCollabSeeded(state: AllStarzGameState): AllStarzGameState {
        if (state.collabRequests.any { it.direction == "incoming" }) return state
        val dir = getCollabDirectory(state)
        val partner = dir.firstOrNull { it.popularity in 40..85 } ?: dir.firstOrNull() ?: return state
        val req = CollabRequestRecord(
            id = "clb_in_${abs(partner.id.hashCode())}",
            artistId = partner.id,
            artistName = partner.name,
            artistHandle = partner.handle,
            artistGenre = partner.genreLabel,
            artistPopularity = partner.popularity,
            direction = "incoming",
            status = "incoming_pending",
            trackMode = "future",
            songTitle = "Minuit sur la Ville",
            feeOffer = (partner.baseFee * 0.85).roundToLong().coerceAtLeast(450L),
            revenueSplit = 45,
            rightsSplit = 45,
            versesCount = 1,
            conditions = "Refrain partagé & sortie simultanée sur Alltify.",
            conceptNote = "Direction ${partner.genreLabel} moderne avec montée progressive.",
            lastReason = "${partner.name} apprécie ton univers et te propose un featuring.",
            dayOffset = state.artist.dayOffset,
            history = listOf(CollabHistoryItem("artist", "Proposition initiale envoyée"))
        )
        return state.copy(collabRequests = listOf(req) + state.collabRequests)
    }

    fun computeCollabAcceptanceProbability(
        state: AllStarzGameState,
        partner: CollabArtistProfile,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int
    ): Int {
        if (feeOffer == 0L && partner.relationScore >= 80) return 96
        val feeRatio = if (partner.baseFee > 0L) (feeOffer.toDouble() / partner.baseFee).coerceIn(0.0, 1.5) else 1.0
        val playerGenreLabel = StudioData.getGenrePill(state.artist.genreId).label
        val genreAffinity = if (partner.genreLabel.equals(playerGenreLabel, true)) 12 else 3
        val repGap = ((state.artist.reputation - partner.reputation) * 0.25).toInt()
        val relBonus = (partner.relationScore * 0.35).toInt()
        val splitBonus = (((revenueSplit + rightsSplit) / 2.0 - 35.0) * 0.45).toInt()
        val prob = (18 + (feeRatio * 46).toInt() + genreAffinity + repGap + relBonus + splitBonus)
        return prob.coerceIn(5, 98)
    }

    fun getPartnerAudienceEstimate(state: AllStarzGameState, artistId: String, fallbackPopularity: Int): Long {
        val npc = state.globalSimulation.npcArtists[artistId]
        if (npc != null) {
            return npc.fanSegments.totalAudience().coerceAtLeast(1200L)
        }
        val rival = state.rivals.firstOrNull { it.id == artistId }
        if (rival != null) {
            return max(rival.monthlyListeners, rival.fans).coerceAtLeast(1200L)
        }
        return (fallbackPopularity.toLong() * 850L).coerceAtLeast(1500L)
    }

    fun sendCollabRequest(
        state: AllStarzGameState,
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int,
        versesCount: Int,
        conditions: String,
        conceptNote: String
    ): ActionResult {
        val dir = getCollabDirectory(state)
        val partner = dir.firstOrNull { it.id == artistId }
            ?: return ActionResult(state, "Sélectionne un artiste partenaire.", false)
        val existingSong = if (trackMode == "existing") state.songs.firstOrNull { it.id == songId } else null
        val resolvedTitle = when {
            existingSong != null -> existingSong.title
            futureTitle.isNotBlank() -> futureTitle.trim()
            else -> "Nouveau Featuring (${partner.name})"
        }
        val freeExchange = feeOffer == 0L && partner.relationScore >= 80
        val safeFee = if (freeExchange) 0L else feeOffer.coerceAtLeast(0L)
        val safeRev = revenueSplit.coerceIn(5, 95)
        val safeRights = rightsSplit.coerceIn(5, 95)
        val safeVerses = versesCount.coerceIn(1, 3)

        val feeRatio = if (partner.baseFee > 0L) safeFee.toDouble() / partner.baseFee else 1.0
        val relBonus = partner.relationScore / 100.0
        val splitFriendly = (safeRev + safeRights) / 2.0

        val (status, reason, cFee, cRev, cRights) = when {
            freeExchange -> {
                Quintuple(
                    "accepted_pending_confirm",
                    "${partner.name} accepte un échange gratuit grâce à votre relation privilégiée (${partner.relationScore}%) !",
                    0L, 0, 0
                )
            }
            feeRatio < 0.35 && partner.relationScore < 65 -> {
                Quintuple(
                    "refused",
                    "${partner.name} juge le cachet trop éloigné de son tarif habituel (${partner.baseFee} €).",
                    0L, 0, 0
                )
            }
            feeRatio >= 0.90 || (feeRatio >= 0.70 && relBonus >= 0.60 && splitFriendly >= 35) -> {
                Quintuple(
                    "accepted_pending_confirm",
                    "${partner.name} est partant ! Confirme la session pour verrouiller le featuring.",
                    0L, 0, 0
                )
            }
            else -> {
                val targetFee = max(safeFee + 250L, (partner.baseFee * 0.95).roundToLong())
                val targetRev = max(safeRev, 45).coerceAtMost(65)
                val targetRights = max(safeRights, 45).coerceAtMost(65)
                Quintuple(
                    "countered",
                    "${partner.name} propose un ajustement de cachet et de partage avant signature.",
                    targetFee, targetRev, targetRights
                )
            }
        }

        val req = CollabRequestRecord(
            id = "clb_${UUID.randomUUID().toString().take(8)}",
            artistId = partner.id,
            artistName = partner.name,
            artistHandle = partner.handle,
            artistGenre = partner.genreLabel,
            artistPopularity = partner.popularity,
            direction = "outgoing",
            status = status,
            trackMode = trackMode,
            songId = existingSong?.id ?: "",
            songTitle = resolvedTitle,
            feeOffer = safeFee,
            revenueSplit = safeRev,
            rightsSplit = safeRights,
            versesCount = safeVerses,
            counterFee = cFee,
            counterRevenueSplit = cRev,
            counterRightsSplit = cRights,
            counterVersesCount = safeVerses,
            conditions = conditions.ifBlank { "Crédit officiel en featuring." },
            conceptNote = conceptNote.trim(),
            lastReason = reason,
            dayOffset = state.artist.dayOffset,
            history = listOf(
                CollabHistoryItem("player", "Demande envoyée ($safeFee € · $safeRev% rev.)"),
                CollabHistoryItem(
                    "artist",
                    when (status) {
                        "accepted_pending_confirm" -> "Accord de principe sur tes conditions"
                        "countered" -> "Contre-offre : $cFee € · $cRev% rev. · $cRights% droits"
                        else -> "Demande déclinée"
                    }
                )
            )
        )

        val next = state.copy(collabRequests = listOf(req) + state.collabRequests)
        return ActionResult(next, reason, status != "refused")
    }

    private data class Quintuple<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    fun respondCollabRequest(state: AllStarzGameState, reqId: String, accept: Boolean, acceptCounter: Boolean = false): ActionResult {
        val req = state.collabRequests.firstOrNull { it.id == reqId } ?: return ActionResult(state, "Demande introuvable.", false)
        if (req.status == "confirmed") return ActionResult(state, "Collaboration déjà confirmée !", false)
        if (!accept) {
            val updated = req.copy(
                status = "refused",
                lastReason = "Proposition refusée.",
                history = req.history + CollabHistoryItem("player", "Refusée")
            )
            return ActionResult(
                state.copy(collabRequests = state.collabRequests.map { if (it.id == reqId) updated else it }),
                "Collaboration avec ${req.artistName} refusée."
            )
        }

        val finalFee = if (acceptCounter && req.counterFee > 0L) req.counterFee else req.feeOffer
        val finalRev = if (acceptCounter && req.counterRevenueSplit > 0) req.counterRevenueSplit else req.revenueSplit
        val finalRights = if (acceptCounter && req.counterRightsSplit > 0) req.counterRightsSplit else req.rightsSplit
        val finalVerses = if (acceptCounter && req.counterVersesCount > 0) req.counterVersesCount else req.versesCount

        // Incoming accepted directly confirms and rewards or prepares; outgoing counter-offer goes to ready-to-confirm
        if (req.direction == "incoming") {
            val updated = req.copy(
                status = "confirmed",
                feeOffer = finalFee,
                revenueSplit = finalRev,
                rightsSplit = finalRights,
                versesCount = finalVerses,
                lastReason = "Collaboration confirmée avec ${req.artistName} !",
                history = req.history + CollabHistoryItem("player", "Proposition acceptée & confirmée")
            )
            val prevRel = state.artistRelations[req.artistId] ?: 50
            val partnerAudience = getPartnerAudienceEstimate(state, req.artistId, req.artistPopularity)
            val crossFans = max(35L, (partnerAudience * 0.045).roundToLong()).coerceAtMost(25_000L)
            val crossListeners = max(60L, (partnerAudience * 0.075).roundToLong()).coerceAtMost(45_000L)
            var next = if (finalFee > 0L) {
                EmpireEngine.addFinanceEntry(state, "Cachet featuring reçu : ${req.artistName}", "collab", finalFee)
            } else state
            next = applyCollabSongChartBoost(next, req)
            next = next.copy(
                collabRequests = next.collabRequests.map { if (it.id == reqId) updated else it },
                artistRelations = next.artistRelations + (req.artistId to (prevRel + 8).coerceAtMost(100)),
                artist = next.artist.copy(
                    hype = (next.artist.hype + 6).coerceIn(0, 100),
                    fans = next.artist.fans + crossFans,
                    monthlyListeners = next.artist.monthlyListeners + crossListeners
                )
            )
            return ActionResult(next, "Collaboration confirmée avec ${req.artistName} (+$finalFee € · +$crossFans fans) !")
        } else {
            val updated = req.copy(
                status = "accepted_pending_confirm",
                feeOffer = finalFee,
                revenueSplit = finalRev,
                rightsSplit = finalRights,
                versesCount = finalVerses,
                lastReason = "Contre-offre acceptée ! Confirme pour valider la session.",
                history = req.history + CollabHistoryItem("player", "Contre-offre acceptée ($finalFee €)")
            )
            return ActionResult(
                state.copy(collabRequests = state.collabRequests.map { if (it.id == reqId) updated else it }),
                "Conditions acceptées ! Clique sur Confirmer pour lancer la collab."
            )
        }
    }

    private fun applyCollabSongChartBoost(state: AllStarzGameState, req: CollabRequestRecord): AllStarzGameState {
        if (req.songId.isBlank()) return state
        val partnerAudience = getPartnerAudienceEstimate(state, req.artistId, req.artistPopularity)
        val streamBoost = max(350L, (partnerAudience * 0.14).roundToLong()).coerceAtMost(85_000L)
        var addedStreams = 0L
        val nextSongs = state.songs.map { s ->
            if (s.id == req.songId) {
                if (s.released) addedStreams = streamBoost
                s.copy(
                    isCollab = true,
                    featuringName = if (s.featuringName.isBlank()) req.artistName else s.featuringName,
                    streamMultiplier = max(s.streamMultiplier, 1.32),
                    weeklyStreams = if (s.released) s.weeklyStreams + streamBoost else s.weeklyStreams,
                    totalStreams = if (s.released) s.totalStreams + streamBoost else s.totalStreams,
                    bestWeekStreams = if (s.released) max(s.bestWeekStreams, s.weeklyStreams + streamBoost) else s.bestWeekStreams
                )
            } else s
        }
        return state.copy(
            songs = nextSongs,
            artist = state.artist.copy(totalStreams = state.artist.totalStreams + addedStreams)
        )
    }

    fun confirmCollabRequest(state: AllStarzGameState, reqId: String): ActionResult {
        val req = state.collabRequests.firstOrNull { it.id == reqId } ?: return ActionResult(state, "Demande introuvable.", false)
        if (req.status == "confirmed") return ActionResult(state, "Collaboration déjà confirmée !", false)
        if (req.feeOffer > state.artist.cash) {
            return ActionResult(state, "Budget insuffisant (${req.feeOffer} € requis pour le cachet).", false)
        }
        val updated = req.copy(
            status = "confirmed",
            lastReason = "Featuring confirmé ! Audiences croisées & boost AllCharts actif.",
            history = req.history + CollabHistoryItem("player", "Collaboration confirmée (${if (req.feeOffer > 0L) "-${req.feeOffer} €" else "Échange gratuit"})")
        )
        val prevRel = state.artistRelations[req.artistId] ?: 50
        val partnerAudience = getPartnerAudienceEstimate(state, req.artistId, req.artistPopularity)
        val crossFans = max(40L, (partnerAudience * 0.05).roundToLong()).coerceAtMost(30_000L)
        val crossListeners = max(75L, (partnerAudience * 0.09).roundToLong()).coerceAtMost(55_000L)
        var next = if (req.feeOffer > 0L) {
            EmpireEngine.addFinanceEntry(state, "Featuring AllFeat : ${req.artistName}", "collab", -req.feeOffer)
        } else state
        next = applyCollabSongChartBoost(next, req)
        next = next.copy(
            collabRequests = next.collabRequests.map { if (it.id == reqId) updated else it },
            artistRelations = next.artistRelations + (req.artistId to (prevRel + 10).coerceAtMost(100)),
            artist = next.artist.copy(
                hype = (next.artist.hype + 6).coerceIn(0, 100),
                fans = next.artist.fans + crossFans,
                monthlyListeners = next.artist.monthlyListeners + crossListeners
            )
        )
        return ActionResult(next, "Featuring avec ${req.artistName} confirmé (+$crossFans fans · +6% Hype) !")
    }

    fun counterCollabRequest(
        state: AllStarzGameState,
        reqId: String,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int,
        versesCount: Int
    ): ActionResult {
        val req = state.collabRequests.firstOrNull { it.id == reqId } ?: return ActionResult(state, "Demande introuvable.", false)
        val safeFee = feeOffer.coerceAtLeast(0L)
        val safeRev = revenueSplit.coerceIn(5, 95)
        val safeRights = rightsSplit.coerceIn(5, 95)
        val safeVerses = versesCount.coerceIn(1, 3)

        val accepted = safeFee >= (req.counterFee.takeIf { it > 0L } ?: req.feeOffer) * 0.85 || safeRev >= 40
        val updated = req.copy(
            status = if (accepted) "accepted_pending_confirm" else "countered",
            feeOffer = safeFee,
            revenueSplit = safeRev,
            rightsSplit = safeRights,
            versesCount = safeVerses,
            counterFee = if (accepted) 0L else safeFee + 150L,
            counterRevenueSplit = if (accepted) 0 else safeRev.coerceAtLeast(45),
            counterRightsSplit = if (accepted) 0 else safeRights.coerceAtLeast(45),
            lastReason = if (accepted) "${req.artistName} accepte ta contre-proposition !" else "${req.artistName} demande encore un léger effort.",
            history = req.history + CollabHistoryItem("player", "Contre-offre : $safeFee € · $safeRev% rev.")
        )
        return ActionResult(
            state.copy(collabRequests = state.collabRequests.map { if (it.id == reqId) updated else it }),
            updated.lastReason
        )
    }

    fun cancelCollabRequest(state: AllStarzGameState, reqId: String): ActionResult {
        val req = state.collabRequests.firstOrNull { it.id == reqId } ?: return ActionResult(state, "Demande introuvable.", false)
        val updated = req.copy(
            status = "cancelled",
            lastReason = "Demande annulée.",
            history = req.history + CollabHistoryItem("player", "Annulée")
        )
        return ActionResult(
            state.copy(collabRequests = state.collabRequests.map { if (it.id == reqId) updated else it }),
            "Demande annulée."
        )
    }

    // ------------------------------------------------------------------------
    // STUDIOS, EQUIPMENT, PRODUCERS, VAULT, DELUXE
    // ------------------------------------------------------------------------

    fun selectOrBuyStudio(state: AllStarzGameState, studioId: String): ActionResult {
        val studio = StudioData.getStudio(studioId)
        if (studioId in state.studio.ownedStudioIds) {
            return ActionResult(
                state.copy(studio = state.studio.copy(activeStudioId = studioId)),
                "Studio actif : ${studio.name}"
            )
        }
        if (state.artist.cash < studio.buyCost) {
            return ActionResult(state, "Budget insuffisant (${studio.buyCost} € requis pour acheter ${studio.name}).", false)
        }
        var next = EmpireEngine.addFinanceEntry(state, "Acquisition ${studio.name}", "studio", -studio.buyCost)
        next = next.copy(
            studio = next.studio.copy(
                activeStudioId = studioId,
                ownedStudioIds = next.studio.ownedStudioIds + studioId
            )
        )
        return ActionResult(next, "${studio.name} acheté et activé (+${studio.qualityBonus} bonus) !")
    }

    fun buyEquipment(state: AllStarzGameState, equipId: String): ActionResult {
        val eq = StudioData.EQUIPMENT_UPGRADES.firstOrNull { it.id == equipId } ?: return ActionResult(state, "Équipement introuvable.", false)
        if (equipId in state.studio.ownedEquipmentIds) return ActionResult(state, "Déjà installé !", false)
        if (state.artist.cash < eq.cost) return ActionResult(state, "Budget insuffisant (${eq.cost} € requis).", false)
        var next = EmpireEngine.addFinanceEntry(state, "Équipement : ${eq.name}", "studio", -eq.cost)
        next = next.copy(studio = next.studio.copy(ownedEquipmentIds = next.studio.ownedEquipmentIds + equipId))
        return ActionResult(next, "${eq.name} installé (+${eq.qualityBonus} qualité) !")
    }

    fun selectProducer(state: AllStarzGameState, producerId: String): ActionResult {
        val prod = StudioData.getProducer(producerId)
        val alreadySigned = producerId in state.studio.signedProducerIds
        return ActionResult(
            state.copy(
                studio = state.studio.copy(
                    activeProducerId = prod.id,
                    signedProducerIds = state.studio.signedProducerIds + prod.id
                )
            ),
            if (alreadySigned) "Producteur sélectionné : ${prod.name} (${prod.baseFee} €/titre)"
            else "Contrat signé avec ${prod.name} (${prod.baseFee} €/titre) !"
        )
    }

    fun toggleVault(state: AllStarzGameState, songId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Titre introuvable.", false)
        val nextInVault = !song.inVault
        val next = state.copy(
            songs = state.songs.map { if (it.id == songId) it.copy(inVault = nextInVault) else it },
            empire = state.empire.copy(
                vaultCount = state.songs.count { if (it.id == songId) nextInVault else it.inVault }
            )
        )
        return ActionResult(
            next,
            if (nextInVault) "\"${song.title}\" placé dans le Coffre-fort (Vault)."
            else "\"${song.title}\" restauré dans le catalogue actif."
        )
    }

    fun createDeluxeEdition(state: AllStarzGameState, projectId: String, bonusTrackIds: List<String>): ActionResult {
        val proj = state.projects.firstOrNull { it.id == projectId } ?: return ActionResult(state, "Album introuvable.", false)
        if (proj.isDeluxe) return ActionResult(state, "Édition Deluxe déjà sortie.", false)
        val mergedTracks = (proj.trackIds + bonusTrackIds).distinct()
        val boost = max(850L, bonusTrackIds.size * 680L + state.artist.fans / 4L)
        val next = state.copy(
            projects = state.projects.map {
                if (it.id == projectId) it.copy(
                    isDeluxe = true,
                    bonusTrackIds = bonusTrackIds,
                    trackIds = mergedTracks,
                    title = if (it.title.contains("Deluxe", true)) it.title else "${it.title} (Deluxe)",
                    totalStreams = it.totalStreams + boost,
                    weeklyStreams = it.weeklyStreams + boost
                ) else it
            },
            artist = state.artist.copy(
                totalStreams = state.artist.totalStreams + boost,
                hype = (state.artist.hype + 9).coerceIn(0, 100),
                fame = (state.artist.fame + 2).coerceIn(0, 100)
            )
        )
        return ActionResult(next, "Édition Deluxe publiée (+$boost streams) !")
    }
}

package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ProjectRecord
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.core.model.StreamNewsRecord
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * LOT 3 Complete Studio Engine.
 * Handles single recording, album creation, mix/master upgrades, music videos,
 * platform releases, promo campaigns, studio purchases, and equipment upgrades.
 */
object StudioEngine {
    data class ActionResult(val state: AllStarzGameState, val message: String, val success: Boolean = true)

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
        releaseImmediately: Boolean = false
    ): ActionResult {
        val cleanTitle = title.trim().ifBlank { StudioData.RANDOM_SINGLE_TITLES.random() }.take(40)
        val producer = StudioData.getProducer(state.studio.activeProducerId)
        val studio = StudioData.getStudio(state.studio.activeStudioId)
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
            isCollab = isCollab
        )

        val initialStreams = if (releaseImmediately) {
            max(120L, ((quality * 14L) + (state.artist.fans / 6L) + Random.nextLong(80, 420)))
        } else 0L
        val initialSales = if (releaseImmediately) max(8L, initialStreams / 28L) else 0L
        val songId = "sng_${UUID.randomUUID().toString().take(8)}"

        val newSong = SongRecord(
            id = songId,
            title = cleanTitle,
            genreId = genreId,
            quality = quality,
            released = releaseImmediately,
            releaseDay = state.artist.dayOffset,
            releaseWeek = state.artist.weeksActive,
            weeklyStreams = initialStreams,
            totalStreams = initialStreams,
            bestWeekStreams = initialStreams,
            lifecyclePhase = if (releaseImmediately) "sortie" else "maquette",
            certification = "none",
            streamMultiplier = if (isCollab) 1.25 else 1.0,
            subGenres = subGenres.take(3),
            themes = themes.take(3),
            durationSec = durationSec.coerceIn(60, 659),
            explicit = explicit,
            isCollab = isCollab,
            featuringName = featuringName.trim(),
            producerId = producer.id,
            studioId = studio.id,
            status = "finalise",
            mixTier = mixTier,
            masterTier = masterTier,
            platforms = listOf("alltify", "allmusic"),
            coverColorHex = coverColorHex,
            digitalSales = initialSales,
            viralScore = if (releaseImmediately) (quality / 2).coerceIn(10, 75) else 0
        )

        var next = state
        if (sessionCost > 0L) {
            next = EmpireEngine.addFinanceEntry(next, "Session Studio : $cleanTitle", "studio", -sessionCost)
        }
        val gainHype = if (releaseImmediately) 6 else 2
        val gainFans = if (releaseImmediately) max(15L, initialStreams / 14L) else 0L
        next = next.copy(
            artist = next.artist.copy(
                energy = (next.artist.energy - energyCost).coerceAtLeast(0),
                inspiration = (next.artist.inspiration - 6).coerceAtLeast(10),
                hype = (next.artist.hype + gainHype).coerceIn(0, 100),
                fans = next.artist.fans + gainFans,
                monthlyListeners = next.artist.monthlyListeners + (initialStreams / 2L),
                totalStreams = next.artist.totalStreams + initialStreams,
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
        next = IndustryBus.emit(next, if (releaseImmediately) "song.released" else "song.recorded", "StudioEngine", "song_$songId", "$cleanTitle ($quality/100)").first
        val msg = if (releaseImmediately) "Single \"$cleanTitle\" publié ($quality/100) !" else "Single \"$cleanTitle\" sauvegardé ($quality/100) !"
        return ActionResult(next, msg)
    }

    fun releaseSingle(state: AllStarzGameState, songId: String, platforms: List<String> = listOf("alltify", "allmusic", "allcloud")): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        if (song.released) return ActionResult(state, "Déjà publié !", false)

        val platMult = 1.0 + ((platforms.size - 1).coerceAtLeast(0) * 0.12)
        val firstStreams = max(180L, (((song.quality * 16L) + (state.artist.fans / 4L) + Random.nextLong(120, 650)) * platMult).roundToLong())
        val firstSales = max(12L, firstStreams / 24L)
        val updatedSong = song.copy(
            released = true,
            releaseDay = state.artist.dayOffset,
            releaseWeek = state.artist.weeksActive,
            platforms = platforms.ifEmpty { listOf("alltify") },
            weeklyStreams = firstStreams,
            totalStreams = song.totalStreams + firstStreams,
            bestWeekStreams = max(song.bestWeekStreams, firstStreams),
            digitalSales = song.digitalSales + firstSales,
            viralScore = (song.quality / 2 + platforms.size * 4).coerceIn(15, 95),
            lifecyclePhase = "sortie"
        )
        var next = state.copy(
            songs = state.songs.map { if (it.id == songId) updatedSong else it },
            artist = state.artist.copy(
                hype = (state.artist.hype + 8).coerceIn(0, 100),
                fame = (state.artist.fame + if (song.quality >= 75) 3 else 1).coerceIn(0, 100),
                fans = state.artist.fans + max(25L, firstStreams / 12L),
                monthlyListeners = state.artist.monthlyListeners + (firstStreams / 2L),
                totalStreams = state.artist.totalStreams + firstStreams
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
            ) + state.streamNews).take(40)
        )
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
        val updated = song.copy(
            hasClip = true,
            streamMultiplier = (song.streamMultiplier + 0.25).coerceAtMost(3.5),
            totalStreams = song.totalStreams + streamBoost,
            weeklyStreams = song.weeklyStreams + streamBoost,
            viralScore = (song.viralScore + 18).coerceAtMost(100)
        )
        var next = EmpireEngine.addFinanceEntry(state, "Clip vidéo · ${song.title}", "promo", -cost)
        next = next.copy(
            songs = next.songs.map { if (it.id == songId) updated else it },
            artist = next.artist.copy(
                hype = (next.artist.hype + 10).coerceIn(0, 100),
                fame = (next.artist.fame + 3).coerceIn(0, 100),
                fans = next.artist.fans + max(60L, streamBoost / 10L),
                totalStreams = next.artist.totalStreams + streamBoost
            )
        )
        return ActionResult(next, "Clip de \"${song.title}\" publié (+$streamBoost vues/streams) !")
    }

    fun launchPromo(state: AllStarzGameState, songId: String, promoId: String): ActionResult {
        val song = state.songs.firstOrNull { it.id == songId } ?: return ActionResult(state, "Single introuvable.", false)
        val promo = StudioData.PROMO_METHODS.firstOrNull { it.id == promoId } ?: return ActionResult(state, "Campagne introuvable.", false)
        if (promoId in song.promoMethods) return ActionResult(state, "Campagne déjà active sur ce titre.", false)
        if (state.artist.cash < promo.cost) return ActionResult(state, "Budget insuffisant (${promo.cost} € requis).", false)

        val instantStreams = max(320L, ((song.quality * 12L) + (promo.streamBoostPct * 18L) + (state.artist.fans / 5L)))
        val updated = song.copy(
            promoMethods = song.promoMethods + promoId,
            streamMultiplier = (song.streamMultiplier + promo.streamBoostPct / 100.0).coerceAtMost(4.0),
            weeklyStreams = song.weeklyStreams + instantStreams,
            totalStreams = song.totalStreams + instantStreams,
            viralScore = (song.viralScore + promo.hypeGain).coerceAtMost(100)
        )
        var next = EmpireEngine.addFinanceEntry(state, "Promo ${promo.label} · ${song.title}", "promo", -promo.cost)
        next = next.copy(
            songs = next.songs.map { if (it.id == songId) updated else it },
            artist = next.artist.copy(
                hype = (next.artist.hype + promo.hypeGain).coerceIn(0, 100),
                fans = next.artist.fans + max(35L, instantStreams / 12L),
                totalStreams = next.artist.totalStreams + instantStreams
            )
        )
        return ActionResult(next, "${promo.label} lancée sur \"${song.title}\" (+$instantStreams streams) !")
    }

    fun createAlbum(
        state: AllStarzGameState,
        title: String,
        trackIds: List<String>,
        coverColorHex: String,
        releaseNow: Boolean = true
    ): ActionResult {
        if (trackIds.isEmpty()) return ActionResult(state, "Sélectionne au moins 1 titre pour l'album.", false)
        val cleanTitle = title.trim().ifBlank { "Nouvel Album" }.take(40)
        val format = when {
            trackIds.size >= 7 -> "album"
            trackIds.size >= 3 -> "ep"
            else -> "mixtape"
        }
        val selectedSongs = state.songs.filter { it.id in trackIds }
        val avgQuality = if (selectedSongs.isNotEmpty()) selectedSongs.map { it.quality }.average().toInt() else 65
        val projId = "prj_${UUID.randomUUID().toString().take(8)}"
        val projectStreams = if (releaseNow) max(600L, (selectedSongs.size * avgQuality * 18L) + state.artist.fans) else 0L

        val project = ProjectRecord(
            id = projId,
            title = cleanTitle,
            format = format,
            released = releaseNow,
            releaseWeek = state.artist.weeksActive,
            trackIds = trackIds,
            genreId = selectedSongs.firstOrNull()?.genreId ?: state.artist.genreId,
            coverColorHex = coverColorHex,
            description = "$format · ${trackIds.size} titres · Qualité moy. $avgQuality/100",
            totalStreams = projectStreams,
            weeklyStreams = projectStreams
        )

        val updatedSongs = state.songs.map { s ->
            if (s.id in trackIds) {
                s.copy(
                    projectId = projId,
                    released = s.released || releaseNow,
                    totalStreams = s.totalStreams + if (releaseNow) projectStreams / trackIds.size else 0L
                )
            } else s
        }

        var next = state.copy(
            projects = listOf(project) + state.projects,
            songs = updatedSongs,
            artist = state.artist.copy(
                hype = (state.artist.hype + if (releaseNow) 14 else 4).coerceIn(0, 100),
                fame = (state.artist.fame + if (releaseNow) 5 else 0).coerceIn(0, 100),
                fans = state.artist.fans + if (releaseNow) max(120L, projectStreams / 10L) else 0L,
                totalStreams = state.artist.totalStreams + projectStreams,
                monthlyListeners = state.artist.monthlyListeners + (projectStreams / 2L)
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "alb_${System.currentTimeMillis()}",
                    title = "Sortie ${format.uppercase()} : $cleanTitle",
                    detail = "${trackIds.size} titres · Qualité $avgQuality/100",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "music",
                    deltaText = "+$projectStreams"
                )
            ) + state.streamNews).take(40)
        )
        next = IndustryBus.emit(next, "project.released", "StudioEngine", "prj_$projId", cleanTitle).first
        return ActionResult(next, "${format.uppercase()} \"$cleanTitle\" créé (${trackIds.size} titres) !")
    }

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


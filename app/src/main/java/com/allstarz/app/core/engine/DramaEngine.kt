package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.DramaAutonomousReaction
import com.allstarz.app.core.model.DramaChoiceRecord
import com.allstarz.app.core.model.DramaContractImpact
import com.allstarz.app.core.model.DramaEvent
import com.allstarz.app.core.model.DramaFakeAccount
import com.allstarz.app.core.model.DramaHistoryRecord
import com.allstarz.app.core.model.DramaMarketImpact
import com.allstarz.app.core.model.DramaModifier
import com.allstarz.app.core.model.DramaPendingConsequence
import com.allstarz.app.core.model.DramaPost
import com.allstarz.app.core.model.DramaStatement
import com.allstarz.app.core.model.NotificationRecord
import com.allstarz.app.core.model.PressReleaseRecord
import com.allstarz.app.core.model.StreamNewsRecord
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Faithful Kotlin port of `starz-drama-engine.js` (ALLDRAMA ENGINE 1.1).
 * Includes seeded deterministic RNG, 4 crisis phases, clue verification rule,
 * sponsor suspension/restore, pending consequences, stream/ticket multipliers & 7 badges.
 */
data class CommManagerProfile(
    val hired: Boolean = false,
    val level: String = "Aucun",
    val skill: Int = 0,
    val name: String = "",
    val hasCrisisSpecialist: Boolean = false,
    val statementQuality: Int = 0,
    val sponsorShield: Int = 0,
    val riskReduction: Int = 0,
    val mediaRelations: Int = 0
)

data class DramaActionResult(
    val ok: Boolean,
    val message: String,
    val state: AllStarzGameState
)

object DramaEngine {
    private const val MAJOR_COOLDOWN_DAYS = 7
    private const val BAD_BUZZ_MIN_GAP_DAYS = 14
    private const val DEEPFAKE_IGNORE_DAYS = 7
    private const val MAX_HISTORY = 40

    private fun fnv1aHash(str: String): Long {
        var h = 2166136261L
        for (ch in str) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return if (h == 0L) 482917L else h
    }

    private class Mulberry32(seed: Long) {
        private var a: Int = (seed.toInt().takeIf { it != 0 } ?: 1)
        fun nextDouble(): Double {
            a += 0x6D2B79F5
            var t = (a xor (a ushr 15)) * (1 or a)
            t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
            return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
        }
    }

    private fun sanitizeTag(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-zÀ-ÖØ-öø-ÿ0-9]"), "")
        return if (cleaned.isNotEmpty()) cleaned.take(18) else "Drama"
    }

    private fun replaceVars(tpl: String, artist: String, rival: String, song: String, city: String, label: String, hashtag: String): String {
        return tpl
            .replace("{artist}", artist.ifBlank { "Artiste" })
            .replace("{rival}", rival.ifBlank { "un rival" })
            .replace("{song}", song.ifBlank { "son dernier titre" })
            .replace("{city}", city.ifBlank { "Paris" })
            .replace("{label}", label.ifBlank { "son label" })
            .replace("{hashtag}", hashtag.ifBlank { "#AllStarz" })
    }

    fun getBuzzThreshold(buzz: Int): BuzzThresholdDef {
        val v = buzz.coerceIn(0, 100)
        return DramaCatalog.BUZZ_THRESHOLDS.firstOrNull { v in it.min..it.max }
            ?: DramaCatalog.BUZZ_THRESHOLDS.first()
    }

    fun getMediaReputation(state: AllStarzGameState): Int = state.empire.reputation6.mediatique.coerceIn(0, 100)

    fun getCommManagerProfile(state: AllStarzGameState): CommManagerProfile {
        val hasPublicist = state.artist.hiredStaffIds.contains("publicist")
        val comExec = state.empire.board["comms"]
        val agencyPress = state.agencyStaff.firstOrNull { it.roleId == "press_attache" }
        var bestSkill = if (hasPublicist) 72 else 0
        var name = if (hasPublicist) "Attaché de Presse" else ""
        var specialist = false

        if (comExec != null && comExec.skill > bestSkill) {
            bestSkill = comExec.skill
            name = comExec.name
            specialist = comExec.id == "com_david" || comExec.skill >= 88
        }
        if (agencyPress != null && agencyPress.skillPct > bestSkill) {
            bestSkill = agencyPress.skillPct
            name = agencyPress.name
            specialist = agencyPress.skillPct >= 82
        }

        if (bestSkill <= 0) return CommManagerProfile()
        val level = when {
            bestSkill >= 88 -> "Expert"
            bestSkill >= 78 -> "Professionnel"
            bestSkill >= 66 -> "Intermédiaire"
            else -> "Débutant"
        }
        val mult = bestSkill / 100.0
        return CommManagerProfile(
            hired = true,
            level = level,
            skill = bestSkill,
            name = name,
            hasCrisisSpecialist = specialist,
            statementQuality = (1.0 + mult * 3.0).roundToInt(),
            sponsorShield = (mult * 40.0).roundToInt(),
            riskReduction = (mult * 25.0).roundToInt(),
            mediaRelations = (mult * 30.0).roundToInt()
        )
    }

    fun getStreamMultiplier(state: AllStarzGameState): Double {
        val mod = state.dramaEngine.streamModifiers
        if (state.artist.dayOffset > mod.untilDay) return 1.0
        return 1.0 + mod.pct.coerceIn(-25, 30) / 100.0
    }

    fun getTicketDemandMultiplier(state: AllStarzGameState): Double {
        val mod = state.dramaEngine.ticketModifiers
        if (state.artist.dayOffset > mod.untilDay) return 1.0
        return 1.0 + mod.pct.coerceIn(-25, 20) / 100.0
    }

    fun computeBadBuzzProbability(state: AllStarzGameState): Pair<Boolean, Int> {
        val de = state.dramaEngine
        if (de.activeMajor != null) return false to 0
        val pop = state.artist.popularity.coerceIn(0, 100)
        val medRep = getMediaReputation(state)
        if (pop < 20 || medRep > 60) return false to 0
        if (state.artist.dayOffset - de.cooldowns.lastMajorResolvedDay < MAJOR_COOLDOWN_DAYS) return false to 0
        if (state.artist.dayOffset - de.cooldowns.lastRandomBadBuzzDay < BAD_BUZZ_MIN_GAP_DAYS) return false to 0

        var prob = 5
        if (pop > 50) prob += ((pop - 50) / 10) * 2
        if (medRep < 40) prob += 3
        if (state.artist.energy < 40) prob += 3
        val comm = getCommManagerProfile(state)
        if (comm.hired) prob -= (comm.riskReduction / 8.0).roundToInt()
        return true to prob.coerceIn(2, 20)
    }

    fun computeImpersonationProbability(state: AllStarzGameState): Pair<Boolean, Int> {
        val de = state.dramaEngine
        if (de.activeMinor != null) return false to 0
        val pop = state.artist.popularity.coerceIn(0, 100)
        if (pop < 15 || state.artist.fame < 20) return false to 0
        if (state.artist.dayOffset - de.cooldowns.lastImpersonationDay < 14) return false to 0
        var prob = 3
        if (pop > 30) prob += (pop - 30) / 10
        val comm = getCommManagerProfile(state)
        if (comm.hired && comm.hasCrisisSpecialist) prob = max(1, prob - 1)
        return true to prob.coerceIn(1, 15)
    }

    private fun pushDramaNews(state: AllStarzGameState, title: String, detail: String, deltaText: String = ""): AllStarzGameState {
        val news = StreamNewsRecord(
            id = "dnews_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
            title = title,
            detail = detail,
            dateLabel = "J${state.artist.dayOffset + 1}",
            category = "drama",
            deltaText = deltaText
        )
        val notif = NotificationRecord(
            id = "dnotif_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
            week = state.artist.weeksActive.coerceAtLeast(1),
            title = title,
            message = detail,
            category = "drama"
        )
        return state.copy(
            streamNews = (listOf(news) + state.streamNews).take(40),
            notifications = (listOf(notif) + state.notifications).take(50)
        )
    }

    private fun phaseFromHours(h: Int): Int = when {
        h >= 48 -> 4
        h >= 24 -> 3
        h >= 6 -> 2
        else -> 1
    }

    private fun generatePostsForEvent(evt: DramaEvent, state: AllStarzGameState, targetCount: Int): List<DramaPost> {
        val count = targetCount.coerceIn(1, 40)
        val rng = Mulberry32(fnv1aHash("${evt.seed}:${evt.currentPhase}:$count"))
        val out = evt.generatedPosts.toMutableList()
        val seen = out.map { it.id }.toMutableSet()
        val archetypes = listOf("music_media", "fan_loyal", "detractor", "influencer", "fan_disappointed", "people_media", "rival_artist", "journalist", "sponsor", "official")
        val fanNames = listOf("Camille R.", "Mehdi_92", "Chloé_Live", "Lucas B.", "Inès K.", "Théo_Mtl", "Nina_Wave", "Samy_Off")
        val baseReach = max(120, ((state.artist.popularity * 45 + state.artist.fame * 60 + evt.buzzMeter * 35) * (0.7 + rng.nextDouble() * 0.6)).roundToInt())

        var idx = out.size
        var guard = 0
        while (out.size < count && guard < 80) {
            guard++
            val pid = "${evt.eventId}_p$idx"
            if (seen.contains(pid)) {
                idx++
                continue
            }
            val arch = archetypes[idx % archetypes.size]
            val useEn = evt.affectedMarkets.any { it.lang == "en" } && rng.nextDouble() < 0.25 && arch in listOf("music_media", "influencer", "detractor")

            val (author, handle, platform, verified, text, sentiment, isRumor, lang) = when {
                useEn -> {
                    val t = replaceVars(DramaCatalog.POST_TEMPLATES_EN[(rng.nextDouble() * DramaCatalog.POST_TEMPLATES_EN.size).toInt()], evt.artistName, evt.rivalName, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag)
                    PostTuple("Global Beats Wire", "@globalbeatswire", "allpress", true, t, "neutral", true, "en")
                }
                arch == "fan_loyal" -> {
                    val nm = fanNames[(rng.nextDouble() * fanNames.size).toInt()]
                    val pool = DramaCatalog.POST_TEMPLATES_FR["fan_loyal"].orEmpty()
                    PostTuple(nm, "@${sanitizeTag(nm).lowercase()}", if (rng.nextDouble() < 0.45) "allgram" else "allx", false, replaceVars(pool[(rng.nextDouble() * pool.size).toInt()], evt.artistName, evt.rivalName, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag), "support", false, "fr")
                }
                arch == "detractor" -> {
                    val pool = DramaCatalog.POST_TEMPLATES_FR["detractor"].orEmpty()
                    PostTuple("Critique_${10 + (rng.nextDouble() * 89).toInt()}", "@avis_${100 + (rng.nextDouble() * 899).toInt()}", "allx", false, replaceVars(pool[(rng.nextDouble() * pool.size).toInt()], evt.artistName, evt.rivalName, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag), "negative", true, "fr")
                }
                arch == "music_media" || arch == "journalist" -> {
                    val pool = DramaCatalog.POST_TEMPLATES_FR[arch].orEmpty()
                    PostTuple("AllPress Rédac", "@allpress_fr", "allpress", true, replaceVars(pool[(rng.nextDouble() * pool.size).toInt()], evt.artistName, evt.rivalName, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag), "neutral", true, "fr")
                }
                arch == "rival_artist" -> {
                    val nm = evt.rivalName.ifBlank { "Kaelen" }
                    val pool = DramaCatalog.POST_TEMPLATES_FR["rival_provoc"].orEmpty()
                    PostTuple(nm, "@${sanitizeTag(nm).lowercase()}", "allx", true, replaceVars(pool.first(), evt.artistName, nm, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag), "negative", false, "fr")
                }
                else -> {
                    val key = if (DramaCatalog.POST_TEMPLATES_FR.containsKey(arch)) arch else "official"
                    val pool = DramaCatalog.POST_TEMPLATES_FR[key].orEmpty()
                    PostTuple(evt.artistName.ifBlank { "AllStarz" }, "@${sanitizeTag(evt.artistName).lowercase()}", "allx", true, replaceVars(pool.first(), evt.artistName, evt.rivalName, evt.songTitle, evt.originCity, evt.labelName, evt.hashtag), "neutral", false, "fr")
                }
            }

            val likes = max(8, (baseReach * (0.04 + rng.nextDouble() * 0.14)).roundToInt())
            out += DramaPost(
                id = pid,
                archetype = arch,
                authorName = author,
                authorHandle = handle,
                platform = platform,
                verified = verified,
                lang = lang,
                isRumor = isRumor,
                sentiment = sentiment,
                text = text,
                hashtag = evt.hashtag,
                reach = baseReach + (rng.nextDouble() * 1400).toInt(),
                likes = likes,
                reposts = max(1, (likes * (0.1 + rng.nextDouble() * 0.25)).roundToInt()),
                createdHour = evt.elapsedHours
            )
            seen += pid
            idx++
        }
        return out
    }

    private data class PostTuple(
        val author: String,
        val handle: String,
        val platform: String,
        val verified: Boolean,
        val text: String,
        val sentiment: String,
        val isRumor: Boolean,
        val lang: String
    )

    private fun evaluateMarkets(evt: DramaEvent, state: AllStarzGameState): List<DramaMarketImpact> {
        val cityLow = evt.originCity.lowercase()
        val active = DramaCatalog.INTERNATIONAL_MARKETS.mapNotNull { m ->
            val isOrigin = m.cities.any { cityLow.contains(it) }
            val intlTrigger = evt.buzzMeter >= 60 && evt.currentPhase >= 3 && (m.lang == "en" && state.artist.fame >= 65)
            if (isOrigin || intlTrigger) DramaMarketImpact(m.code, m.label, m.lang, isOrigin) else null
        }
        return if (active.isEmpty()) listOf(DramaMarketImpact("FR", "France", "fr", true)) else active.take(5)
    }

    private fun recomputeBuzz(evt: DramaEvent, deltaHint: Int): DramaEvent {
        val boundedDelta = deltaHint.coerceIn(-28, 28)
        val next = (evt.buzzMeter + boundedDelta).coerceIn(0, 100)
        return evt.copy(buzzMeter = next, peakBuzz = max(evt.peakBuzz, next))
    }

    private fun evaluateBadges(state: AllStarzGameState): AllStarzGameState {
        val de = state.dramaEngine
        val st = de.stats
        val badges = de.badges.toMutableList()
        fun tryAdd(id: String) {
            if (!badges.contains(id)) badges += id
        }
        if (st.goodManaged >= 2) tryAdd("bete_de_com")
        if (st.criticalSurvived >= 1) tryAdd("cible_medias")
        if (st.clashesWon >= 1) tryAdd("roi_du_clash")
        if (getMediaReputation(state) >= 75 && st.totalCrises >= 1) tryAdd("authentique")
        if (st.fakesResolved >= 1) tryAdd("impermeable_fakes")
        if (st.totalCrises >= 3) tryAdd("survivant_mediatique")
        if (st.highPopRecovered >= 1) tryAdd("icone_controversee")
        return state.copy(dramaEngine = de.copy(badges = badges))
    }

    fun createBadBuzzEvent(state: AllStarzGameState, forcedScenarioId: String? = null): AllStarzGameState {
        if (state.dramaEngine.activeMajor != null) return state
        val hasSong = state.songs.any { it.released }
        val hasConcert = state.artist.concertsPlayed > 0
        val hasLabel = state.artist.labelId != "independent"

        val eligible = DramaCatalog.BAD_BUZZ_SCENARIOS.filter { sc ->
            when (sc.requires) {
                "concert" -> hasConcert
                "concert_or_fame" -> hasConcert || state.artist.fame >= 25
                "label" -> hasLabel
                "song" -> hasSong
                "fame25" -> state.artist.fame >= 25
                "fame30" -> state.artist.fame >= 30
                else -> true
            }
        }.ifEmpty { DramaCatalog.BAD_BUZZ_SCENARIOS.filter { it.requires == "any" } }

        val nonRepeat = eligible.filter { it.id != state.dramaEngine.lastScenarioId }.ifEmpty { eligible }
        val sc = if (forcedScenarioId != null) {
            DramaCatalog.BAD_BUZZ_SCENARIOS.firstOrNull { it.id == forcedScenarioId } ?: nonRepeat.random()
        } else nonRepeat.random()

        val rivalName = state.rivals.randomOrNull()?.name ?: "Kaelen"
        val songTitle = state.songs.filter { it.released }.maxByOrNull { it.totalStreams }?.title ?: ""
        val hashtag = "#${sanitizeTag(state.artist.stageName)}${sanitizeTag(sc.hashtagBase)}"
        val id = "buzz_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
        val seed = fnv1aHash("$id:${state.artist.stageName}:${state.artist.dayOffset}")

        var evt = DramaEvent(
            eventId = id,
            type = "bad_buzz",
            isMajor = true,
            scenarioId = sc.id,
            title = replaceVars(sc.title, state.artist.stageName, rivalName, songTitle, state.artist.homeCity, state.artist.labelName, hashtag),
            summary = replaceVars(sc.summary, state.artist.stageName, rivalName, songTitle, state.artist.homeCity, state.artist.labelName, hashtag),
            rumorNote = replaceVars(sc.rumorNote, state.artist.stageName, rivalName, songTitle, state.artist.homeCity, state.artist.labelName, hashtag),
            originChannel = sc.originChannel,
            severity = sc.severity,
            startDay = state.artist.dayOffset,
            startTs = System.currentTimeMillis(),
            hashtag = hashtag,
            artistName = state.artist.stageName,
            rivalName = rivalName,
            songTitle = songTitle,
            originCity = state.artist.homeCity,
            labelName = state.artist.labelName,
            supportersPct = if (getMediaReputation(state) > 50) 60 else 50,
            detractorsPct = if (getMediaReputation(state) > 50) 40 else 50,
            seed = seed,
            streamEffectBase = sc.streamEffect
        )
        val markets = evaluateMarkets(evt, state)
        evt = evt.copy(affectedMarkets = markets, internationalized = markets.size > 1)
        evt = evt.copy(generatedPosts = generatePostsForEvent(evt, state, 6))

        var next = state.copy(
            dramaEngine = state.dramaEngine.copy(
                activeMajor = evt,
                lastScenarioId = sc.id,
                cooldowns = state.dramaEngine.cooldowns.copy(lastRandomBadBuzzDay = state.artist.dayOffset)
            )
        )
        next = pushDramaNews(next, "AllDrama · ${evt.title}", "${evt.summary} (${evt.hashtag})", "Buzz ${evt.buzzMeter}")
        return IndustryBus.emit(next, "drama.created", "DramaEngine", "created_$id", evt.title).first
    }

    fun createImpersonationEvent(state: AllStarzGameState): AllStarzGameState {
        if (state.dramaEngine.activeMinor != null) return state
        val tpl = DramaCatalog.IMPERSONATION_TEMPLATES.random()
        val id = "fake_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
        val handleFake = "@${sanitizeTag(state.artist.stageName).lowercase()}_officiel_99"
        val hashtag = "#${sanitizeTag(state.artist.stageName)}Fake"
        var evt = DramaEvent(
            eventId = id,
            type = "impersonation",
            isMajor = false,
            scenarioId = tpl.id,
            title = replaceVars(tpl.title, state.artist.stageName, "", "", state.artist.homeCity, "", hashtag),
            summary = replaceVars(tpl.summary, state.artist.stageName, "", "", state.artist.homeCity, "", hashtag),
            originChannel = "AllX / Alltify",
            severity = tpl.severity,
            startDay = state.artist.dayOffset,
            startTs = System.currentTimeMillis(),
            buzzMeter = 12,
            peakBuzz = 12,
            hashtag = hashtag,
            artistName = state.artist.stageName,
            originCity = state.artist.homeCity,
            supportersPct = 70,
            detractorsPct = 30,
            fakeAccount = DramaFakeAccount(
                handle = handleFake,
                displayName = "${state.artist.stageName} (Officiel)",
                fakeTrackTitle = tpl.fakeTrackTitle,
                clueIds = listOf("uncertified", "recent_account", "inconsistent_history", "contradictory_profile", "fake_content")
            ),
            seed = fnv1aHash("$id:fake:${state.artist.dayOffset}")
        )
        evt = evt.copy(generatedPosts = generatePostsForEvent(evt, state, 5))

        val pending = DramaPendingConsequence(
            id = "dfign_$id",
            kind = "deepfake_ignored",
            eventId = id,
            triggerDay = state.artist.dayOffset + DEEPFAKE_IGNORE_DAYS
        )
        var next = state.copy(
            dramaEngine = state.dramaEngine.copy(
                activeMinor = evt,
                pendingConsequences = state.dramaEngine.pendingConsequences + pending,
                cooldowns = state.dramaEngine.cooldowns.copy(lastImpersonationDay = state.artist.dayOffset)
            )
        )
        next = pushDramaNews(next, "Alerte Identité · ${evt.title}", evt.summary, "À vérifier")
        return next
    }

    private fun archiveResolved(state: AllStarzGameState, evt: DramaEvent, outcome: String, summary: String): AllStarzGameState {
        val de = state.dramaEngine
        if (de.history.any { it.eventId == evt.eventId }) return state
        val record = DramaHistoryRecord(
            eventId = evt.eventId,
            type = evt.type,
            title = evt.title,
            hashtag = evt.hashtag,
            severity = evt.severity,
            outcome = outcome,
            summary = summary,
            dayStart = evt.startDay,
            dayEnd = state.artist.dayOffset,
            peakBuzz = max(evt.peakBuzz, evt.buzzMeter),
            economicImpact = evt.economicImpact,
            internationalized = evt.internationalized,
            resolvedAt = System.currentTimeMillis()
        )
        val st = de.stats
        val nextStats = st.copy(
            totalCrises = st.totalCrises + 1,
            goodManaged = st.goodManaged + if (outcome == "reussi") 1 else 0,
            badManaged = st.badManaged + if (outcome == "echec") 1 else 0,
            criticalSurvived = st.criticalSurvived + if (record.peakBuzz >= 86) 1 else 0,
            internationalCrises = st.internationalCrises + if (evt.internationalized) 1 else 0
        )
        val nextCooldowns = if (evt.isMajor) de.cooldowns.copy(lastMajorResolvedDay = state.artist.dayOffset) else de.cooldowns
        val withHist = state.copy(
            dramaEngine = de.copy(
                history = (listOf(record) + de.history).take(MAX_HISTORY),
                stats = nextStats,
                cooldowns = nextCooldowns
            )
        )
        return evaluateBadges(IndustryBus.emit(withHist, "drama.resolved", "DramaEngine", "resolved_${evt.eventId}", "$outcome · ${evt.title}").first)
    }

    fun resolveMajorEvent(state: AllStarzGameState, evt: DramaEvent): AllStarzGameState {
        val comm = getCommManagerProfile(state)
        val rng = Mulberry32(fnv1aHash("${evt.seed}:resolve:${evt.escalationChoice ?: "none"}:${evt.peakChoice ?: "none"}"))
        var score = 0
        when (evt.escalationChoice) {
            "humour" -> score += if (rng.nextDouble() < 0.62 + comm.riskReduction * 0.005) 2 else -1
            "artistic" -> score += if (rng.nextDouble() < 0.68 + comm.mediaRelations * 0.004) 3 else 0
            "silence" -> score += if (evt.buzzMeter < 60) 1 else -1
            else -> score -= 2
        }
        when (evt.peakChoice) {
            "make_statement", "press_release", "defend_interview", "promo_campaign" -> score += 2
            "publish_meme", "organize_interview" -> score += if (rng.nextDouble() < 0.6) 2 else -1
            "let_numbers_speak", "end_comms" -> score += 1
            "keep_silence" -> score += if (evt.buzzMeter < 50) 0 else -1
            else -> score -= 1
        }
        if (evt.statement != null) score += evt.statement.qualityBonus

        val outcome = when {
            score >= 3 -> "reussi"
            score >= 0 -> "mitige"
            else -> "echec"
        }
        val sevScale = when (evt.severity) {
            3 -> 1.15
            1 -> 0.75
            else -> 1.0
        }
        val (dLife, dInsp, dPop, dRep) = when (outcome) {
            "reussi" -> listOf((-5 * sevScale).roundToInt(), 5, 5, (3 * sevScale).roundToInt())
            "mitige" -> listOf((-8 * sevScale).roundToInt(), 0, 1, (-3 * sevScale).roundToInt())
            else -> listOf((-15 * sevScale).roundToInt(), -10, -5, (-15 * sevScale).roundToInt())
        }

        var next = state.copy(
            artist = state.artist.copy(
                energy = (state.artist.energy + dLife).coerceIn(0, state.artist.maxEnergy),
                inspiration = (state.artist.inspiration + dInsp).coerceIn(0, 100),
                popularity = (state.artist.popularity + dPop).coerceIn(0, 100)
            )
        )
        next = EmpireEngine.adjustReputation6(next, mediatique = dRep)

        val day = next.artist.dayOffset
        val (streamMod, ticketMod) = when (outcome) {
            "reussi" -> DramaModifier((evt.streamEffectBase * 100 + 6).roundToInt().coerceIn(-25, 30), day + 7, "Effet curiosité ${evt.hashtag}") to DramaModifier(4, day + 7, "Engouement post-crise")
            "echec" -> DramaModifier(-8, day + 7, "Baisse post-crise ${evt.hashtag}") to DramaModifier(-8, day + 7, "Réticence billetterie")
            else -> DramaModifier((evt.streamEffectBase * 60).roundToInt().coerceIn(-25, 30), day + 5, "Curiosité médiatique") to next.dramaEngine.ticketModifiers
        }
        val nextStats = next.dramaEngine.stats.let { st ->
            if (outcome == "reussi") {
                st.copy(
                    clashesWon = st.clashesWon + if (evt.scenarioId == "artist_clash" || evt.escalationChoice == "artistic") 1 else 0,
                    highPopRecovered = st.highPopRecovered + if (evt.peakBuzz >= 61) 1 else 0
                )
            } else st
        }
        val summary = when (outcome) {
            "reussi" -> "Crise maîtrisée : image renforcée (+$dPop pop., +$dRep rép. média)."
            "mitige" -> "Impact contenu : discussions apaisées ($dRep rép. média)."
            else -> "Gestion difficile : perte de confiance ($dRep rép. média, $dLife Vie)."
        }

        // Restore suspended sponsors on success
        val restoredDeals = if (outcome == "reussi") {
            next.empire.brandDeals.map { d -> if (d.dramaSuspended) d.copy(dramaSuspended = false, status = "Actif", suspendedUntilDay = -1) else d }
        } else next.empire.brandDeals

        next = next.copy(
            empire = next.empire.copy(brandDeals = restoredDeals),
            dramaEngine = next.dramaEngine.copy(
                activeMajor = null,
                streamModifiers = streamMod,
                ticketModifiers = ticketMod,
                stats = nextStats
            )
        )
        next = archiveResolved(next, evt, outcome, summary)
        return pushDramaNews(next, "Bilan AllDrama · ${evt.title}", summary, outcome.replaceFirstChar { it.uppercase() })
    }

    fun chooseEscalationDecision(state: AllStarzGameState, optionId: String): DramaActionResult {
        val ev = state.dramaEngine.activeMajor ?: return DramaActionResult(false, "Aucune crise majeure active.", state)
        if (ev.escalationChoice != null) return DramaActionResult(false, "Première décision déjà prise.", state)

        val rng = Mulberry32(fnv1aHash("${ev.seed}:c1:$optionId"))
        val comm = getCommManagerProfile(state)
        var next = state

        val (updatedEv, msg) = when (optionId) {
            "artistic" -> {
                if (state.artist.inspiration < 15) {
                    return DramaActionResult(false, "Il faut 15 points d’Inspiration pour une réponse au Studio.", state)
                }
                val viral = rng.nextDouble() < (0.10 + comm.mediaRelations * 0.001)
                next = next.copy(
                    artist = next.artist.copy(
                        inspiration = (next.artist.inspiration - 15).coerceAtLeast(0),
                        popularity = (next.artist.popularity + if (viral) 3 else 0).coerceIn(0, 100)
                    ),
                    dramaEngine = if (viral) {
                        next.dramaEngine.copy(streamModifiers = DramaModifier(12, next.artist.dayOffset + 7, "Réponse artistique virale"))
                    } else next.dramaEngine
                )
                val sup = (ev.supportersPct + if (viral) 12 else 6).coerceIn(10, 90)
                recomputeBuzz(ev, if (viral) 16 else 9).copy(
                    escalationChoice = "artistic",
                    supportersPct = sup,
                    detractorsPct = 100 - sup,
                    elapsedHours = max(ev.elapsedHours, 24),
                    currentPhase = 3,
                    playerChoices = ev.playerChoices + DramaChoiceRecord(2, "artistic", "Réponse artistique (Studio)", if (viral) "Extrait viral !" else "Réception attentive")
                ) to if (viral) "Ta réponse artistique devient virale (+3 pop., +12% streams) !" else "Réponse préparée au Studio (-15 Inspiration). Le pic médiatique arrive."
            }
            "humour" -> {
                val good = rng.nextDouble() < (0.58 + comm.riskReduction * 0.005)
                if (good) {
                    val pGain = 2 + floor(rng.nextDouble() * 4).toInt()
                    next = next.copy(artist = next.artist.copy(popularity = (next.artist.popularity + pGain).coerceIn(0, 100)))
                    val sup = (ev.supportersPct + 10).coerceIn(10, 90)
                    recomputeBuzz(ev, 6).copy(
                        escalationChoice = "humour",
                        supportersPct = sup,
                        detractorsPct = 100 - sup,
                        elapsedHours = max(ev.elapsedHours, 24),
                        currentPhase = 3,
                        playerChoices = ev.playerChoices + DramaChoiceRecord(2, "humour", "Humour et autodérision", "Meme viral (+$pGain pop.)")
                    ) to "L’autodérision fait mouche ! Meme viral et +$pGain Popularité."
                } else {
                    next = EmpireEngine.adjustReputation6(next, mediatique = -5)
                    recomputeBuzz(ev, 10).copy(
                        escalationChoice = "humour",
                        elapsedHours = max(ev.elapsedHours, 24),
                        currentPhase = 3,
                        playerChoices = ev.playerChoices + DramaChoiceRecord(2, "humour", "Humour et autodérision", "Blague mal reçue (-5 rép.)")
                    ) to "Ton trait d’humour divise (-5 réputation médiatique)."
                }
            }
            "silence" -> {
                val cools = rng.nextDouble() < 0.55
                recomputeBuzz(ev, if (cools) -10 else 8).copy(
                    escalationChoice = "silence",
                    elapsedHours = max(ev.elapsedHours, 24),
                    currentPhase = 3,
                    playerChoices = ev.playerChoices + DramaChoiceRecord(2, "silence", "Silence médiatique", if (cools) "Désescalade" else "Rumeurs persistantes")
                ) to if (cools) "Le silence commence à calmer les discussions." else "Ton silence laisse les médias amplifier la rumeur."
            }
            else -> return DramaActionResult(false, "Décision invalide.", state)
        }

        val withPosts = updatedEv.copy(
            affectedMarkets = evaluateMarkets(updatedEv, next),
            generatedPosts = generatePostsForEvent(updatedEv, next, 16)
        )
        next = next.copy(dramaEngine = next.dramaEngine.copy(activeMajor = withPosts))
        return DramaActionResult(true, msg, next)
    }

    fun choosePeakDecision(state: AllStarzGameState, optionId: String): DramaActionResult {
        val ev = state.dramaEngine.activeMajor ?: return DramaActionResult(false, "Aucune crise majeure active.", state)
        val esc = ev.escalationChoice ?: return DramaActionResult(false, "Prends d’abord la décision d’escalade.", state)
        val branch = DramaCatalog.PEAK_DECISIONS[esc].orEmpty()
        val opt = branch.firstOrNull { it.id == optionId } ?: return DramaActionResult(false, "Option invalide.", state)

        var next = state
        var nextEv = ev
        if (opt.cashCost > 0L) {
            if (next.artist.cash < opt.cashCost) {
                return DramaActionResult(false, "Fonds insuffisants (${opt.cashCost} € requis).", state)
            }
            next = EmpireEngine.addFinanceEntry(next, "Campagne crise AllDrama : ${ev.hashtag}", "drama", -opt.cashCost)
            nextEv = nextEv.copy(economicImpact = nextEv.economicImpact - opt.cashCost)
        }

        nextEv = nextEv.copy(
            peakChoice = optionId,
            playerChoices = nextEv.playerChoices + DramaChoiceRecord(3, optionId, opt.label, "Phase Pic")
        )
        if (optionId == "end_comms" || optionId == "press_release") nextEv = recomputeBuzz(nextEv, -14)
        if (optionId == "make_statement" || optionId == "press_release") next = EmpireEngine.adjustReputation6(next, mediatique = 2)

        next = resolveMajorEvent(next, nextEv)
        return DramaActionResult(true, next.dramaEngine.history.firstOrNull()?.summary ?: "Crise résolue.", next)
    }

    fun submitOfficialStatement(state: AllStarzGameState, toneId: String, customText: String): DramaActionResult {
        val ev = state.dramaEngine.activeMajor ?: state.dramaEngine.activeMinor
            ?: return DramaActionResult(false, "Aucune crise active.", state)
        val tone = DramaCatalog.STATEMENT_TONES.firstOrNull { it.id == toneId } ?: DramaCatalog.STATEMENT_TONES.first()
        val comm = getCommManagerProfile(state)
        val expBonus = (if (state.artist.popularity >= 50) 1 else 0) + comm.statementQuality
        val repDelta = tone.repBonus + min(2, expBonus / 2)
        val text = customText.trim().take(260).ifBlank {
            "Déclaration officielle concernant ${ev.hashtag} : nous restons transparents et concentrés sur la musique."
        }
        val stmt = DramaStatement(tone.id, tone.label, text, if (repDelta > 0) 1 else 0, System.currentTimeMillis())
        val updatedEv = recomputeBuzz(ev, tone.buzzDelta).copy(statement = stmt)

        var next = EmpireEngine.adjustReputation6(state, mediatique = repDelta)
        if (tone.popDelta != 0) {
            next = next.copy(artist = next.artist.copy(popularity = (next.artist.popularity + tone.popDelta).coerceIn(0, 100)))
        }
        val pr = PressReleaseRecord(
            id = "pr_drama_${System.currentTimeMillis()}",
            title = "Communiqué officiel · ${ev.hashtag}",
            body = text,
            summary = "Ton ${tone.label} — AllPress",
            dateLabel = "AllDrama"
        )
        next = next.copy(
            pressReleases = (listOf(pr) + next.pressReleases).take(30),
            dramaEngine = if (ev.isMajor) next.dramaEngine.copy(activeMajor = updatedEv) else next.dramaEngine.copy(activeMinor = updatedEv)
        )
        val sign = if (repDelta >= 0) "+" else ""
        next = pushDramaNews(next, "Communiqué (${tone.label})", text, "${sign}$repDelta rép.")
        return DramaActionResult(true, "Communiqué diffusé sur AllPress (${sign}$repDelta rép. média).", next)
    }

    fun verifyImpersonationClues(state: AllStarzGameState, selectedClueIds: Set<String>): DramaActionResult {
        val ev = state.dramaEngine.activeMinor ?: return DramaActionResult(false, "Aucune alerte d’usurpation active.", state)
        val fake = ev.fakeAccount ?: return DramaActionResult(false, "Compte introuvable.", state)
        val onlyWeak = selectedClueIds.isNotEmpty() && selectedClueIds.all { it == "uncertified" || it == "recent_account" }
        if (onlyWeak) {
            return DramaActionResult(
                false,
                "Un compte ne peut pas être jugé frauduleux uniquement car il est récent ou non certifié. Sélectionne d’autres indices.",
                state
            )
        }
        val score: Long = selectedClueIds.sumOf { id ->
            val pts: Long = if (!fake.clueIds.contains(id)) 0L
            else when (id) {
                "fake_content" -> 3L
                "uncertified", "recent_account" -> 1L
                else -> 2L
            }
            pts
        }
        val verified = score >= 4L
        val next = state.copy(
            dramaEngine = state.dramaEngine.copy(
                activeMinor = ev.copy(verificationDone = verified, verificationScore = score.toInt())
            )
        )
        val msg = if (verified) {
            "Usurpation confirmée par faisceau d’indices ($score pts) !"
        } else {
            "Indices insuffisants ($score pts). Examine l’historique, le profil et le contenu frauduleux."
        }
        return DramaActionResult(verified, msg, next)
    }

    fun resolveImpersonationAction(state: AllStarzGameState, optionId: String): DramaActionResult {
        val ev = state.dramaEngine.activeMinor ?: return DramaActionResult(false, "Aucune usurpation active.", state)
        val de = state.dramaEngine
        val remainingPending = de.pendingConsequences.filterNot { it.kind == "deepfake_ignored" && it.eventId == ev.eventId }

        return when (optionId) {
            "legal_action" -> {
                if (state.artist.cash < 2000L) {
                    return DramaActionResult(false, "Fonds insuffisants (2 000 € requis).", state)
                }
                var next = EmpireEngine.addFinanceEntry(state, "Procédure juridique usurpation (${ev.fakeAccount?.handle})", "drama", -2000L)
                val legalPending = DramaPendingConsequence("legal_${ev.eventId}", "legal_resolution", ev.eventId, next.artist.dayOffset + 1)
                next = next.copy(
                    dramaEngine = next.dramaEngine.copy(
                        activeMinor = ev.copy(economicImpact = -2000L),
                        pendingConsequences = remainingPending + legalPending
                    )
                )
                DramaActionResult(true, "Procédure lancée (-2 000 €). Retrait sous 24h in-game.", next)
            }
            "public_denounce" -> {
                var next = EmpireEngine.adjustReputation6(state, mediatique = if (ev.verificationDone) 3 else -2)
                next = next.copy(
                    dramaEngine = next.dramaEngine.copy(
                        activeMinor = null,
                        pendingConsequences = remainingPending,
                        stats = next.dramaEngine.stats.copy(fakesResolved = next.dramaEngine.stats.fakesResolved + 1)
                    )
                )
                next = archiveResolved(next, ev, if (ev.verificationDone) "reussi" else "mitige", "Compte signalé via les outils de modération.")
                DramaActionResult(true, "Public informé et signalement transmis à la modération.", next)
            }
            "humour_fake" -> {
                val ok = Mulberry32(fnv1aHash("${ev.seed}:hfake")).nextDouble() < 0.62
                var next = state
                next = if (ok) {
                    EmpireEngine.adjustReputation6(next.copy(artist = next.artist.copy(popularity = (next.artist.popularity + 2).coerceIn(0, 100))), mediatique = 2)
                } else {
                    EmpireEngine.adjustReputation6(next, mediatique = -4)
                }
                next = next.copy(
                    dramaEngine = next.dramaEngine.copy(
                        activeMinor = null,
                        pendingConsequences = remainingPending,
                        stats = next.dramaEngine.stats.copy(fakesResolved = next.dramaEngine.stats.fakesResolved + 1)
                    )
                )
                next = archiveResolved(next, ev, if (ok) "reussi" else "mitige", if (ok) "Réponse humoristique réussie." else "Traitement humoristique risqué (-4 rép.).")
                DramaActionResult(true, if (ok) "Bonne réaction humoristique (+2 pop., +2 rép.) !" else "Le ton léger divise (-4 rép.), mais l’alerte est levée.", next)
            }
            "pro_pr" -> {
                val comm = getCommManagerProfile(state)
                if (!comm.hired) {
                    return DramaActionResult(false, "Recrute un Attaché de Presse / Responsable Com’ d’abord.", state)
                }
                var next = EmpireEngine.adjustReputation6(state, mediatique = 5)
                next = next.copy(
                    dramaEngine = next.dramaEngine.copy(
                        activeMinor = null,
                        pendingConsequences = remainingPending,
                        stats = next.dramaEngine.stats.copy(fakesResolved = next.dramaEngine.stats.fakesResolved + 1)
                    )
                )
                next = archiveResolved(next, ev, "reussi", "Géré par ${comm.name} (${comm.level}) : retrait demandé (+5 rép.).")
                DramaActionResult(true, "${comm.name} a géré le dossier (+5 rép. média).", next)
            }
            else -> DramaActionResult(false, "Option invalide.", state)
        }
    }

    fun processPendingConsequences(state: AllStarzGameState): AllStarzGameState {
        if (state.dramaEngine.pendingConsequences.isEmpty()) return state
        var cur = state
        val remaining = mutableListOf<DramaPendingConsequence>()
        val day = cur.artist.dayOffset

        for (pc in cur.dramaEngine.pendingConsequences) {
            if (day < pc.triggerDay) {
                remaining += pc
                continue
            }
            when (pc.kind) {
                "legal_resolution" -> {
                    val contested = Mulberry32(fnv1aHash("${pc.eventId}:legal")).nextDouble() < 0.22
                    if (contested && !pc.extendedOnce) {
                        remaining += pc.copy(extendedOnce = true, triggerDay = day + 1)
                        cur = pushDramaNews(cur, "Procédure juridique prolongée", "Décision reportée de 24h suite à contestation.")
                    } else {
                        cur = EmpireEngine.adjustReputation6(cur, mediatique = 5)
                        val minor = cur.dramaEngine.activeMinor
                        cur = cur.copy(
                            dramaEngine = cur.dramaEngine.copy(
                                activeMinor = if (minor?.eventId == pc.eventId) null else minor,
                                stats = cur.dramaEngine.stats.copy(fakesResolved = cur.dramaEngine.stats.fakesResolved + 1)
                            )
                        )
                        if (minor?.eventId == pc.eventId) {
                            cur = archiveResolved(cur, minor, "reussi", "Compte frauduleux retiré suite à la procédure juridique (+5 rép. média).")
                        }
                        cur = pushDramaNews(cur, "Compte usurpateur supprimé", "Procédure juridique réussie (+5 rép. média).", "+5 rép.")
                    }
                }
                "deepfake_ignored" -> {
                    val pen = -(5 + floor(Mulberry32(fnv1aHash("${pc.eventId}:dfpen")).nextDouble() * 11).toInt())
                    cur = cur.copy(
                        artist = cur.artist.copy(
                            energy = (cur.artist.energy - 5).coerceAtLeast(0),
                            inspiration = (cur.artist.inspiration - 5).coerceAtLeast(0),
                            popularity = (cur.artist.popularity - 3).coerceAtLeast(0)
                        ),
                        dramaEngine = cur.dramaEngine.copy(
                            streamModifiers = DramaModifier(pen, day + 7, "Confusion faux album / deepfake")
                        )
                    )
                    cur = EmpireEngine.adjustReputation6(cur, mediatique = -10)
                    val minor = cur.dramaEngine.activeMinor
                    if (minor?.eventId == pc.eventId) {
                        cur = cur.copy(dramaEngine = cur.dramaEngine.copy(activeMinor = null))
                        cur = archiveResolved(cur, minor, "echec", "Usurpation ignorée : $pen% streams pendant 7 jours.")
                    }
                    cur = pushDramaNews(cur, "Faux album repéré", "L’usurpation ignorée pénalise tes streams ($pen% / 7j).", "$pen% streams")
                }
                else -> Unit
            }
        }
        return cur.copy(dramaEngine = cur.dramaEngine.copy(pendingConsequences = remaining))
    }

    private fun advanceDramaHours(state: AllStarzGameState, hours: Int): AllStarzGameState {
        var cur = state
        val major = cur.dramaEngine.activeMajor
        if (major != null && major.status == "active") {
            val prevPhase = major.currentPhase
            val nextHours = min(DramaCatalog.TOTAL_CRISIS_HOURS, major.elapsedHours + hours)
            val nextPhase = phaseFromHours(nextHours)
            var nextEv = major.copy(elapsedHours = nextHours, currentPhase = nextPhase)

            if (nextPhase != prevPhase) {
                when (nextPhase) {
                    2 -> {
                        nextEv = recomputeBuzz(nextEv, 18)
                        nextEv = nextEv.copy(generatedPosts = generatePostsForEvent(nextEv, cur, 12))
                        cur = cur.copy(dramaEngine = cur.dramaEngine.copy(activeMajor = nextEv))
                        cur = pushDramaNews(cur, "Tendance : ${nextEv.hashtag}", "La crise entre en phase d’escalade !", "Buzz ${nextEv.buzzMeter}")
                    }
                    3 -> {
                        nextEv = recomputeBuzz(nextEv, 16)
                        val markets = evaluateMarkets(nextEv, cur)
                        nextEv = nextEv.copy(
                            affectedMarkets = markets,
                            internationalized = markets.size > 1,
                            generatedPosts = generatePostsForEvent(nextEv, cur, 20)
                        )
                        cur = cur.copy(dramaEngine = cur.dramaEngine.copy(activeMajor = nextEv))
                        cur = pushDramaNews(cur, "Pic médiatique : ${nextEv.title}", "Médias, artistes et sponsors réagissent.", "Buzz ${nextEv.buzzMeter}")
                    }
                    4 -> {
                        cur = resolveMajorEvent(cur, nextEv)
                    }
                }
            } else {
                cur = cur.copy(dramaEngine = cur.dramaEngine.copy(activeMajor = nextEv))
            }
        }
        return cur
    }

    fun tickDay(state: AllStarzGameState): AllStarzGameState {
        var cur = state.copy(
            dramaEngine = state.dramaEngine.copy(
                lastSimulatedAt = System.currentTimeMillis(),
                lastSimulatedDay = state.artist.dayOffset
            )
        )
        // Release expired sponsor suspensions
        val restored = cur.empire.brandDeals.map { d ->
            if (d.dramaSuspended && cur.artist.dayOffset >= d.suspendedUntilDay) {
                d.copy(dramaSuspended = false, status = "Actif", suspendedUntilDay = -1)
            } else d
        }
        cur = cur.copy(empire = cur.empire.copy(brandDeals = restored))
        cur = processPendingConsequences(cur)
        return advanceDramaHours(cur, 24)
    }

    fun tickWeek(state: AllStarzGameState): AllStarzGameState {
        var cur = tickDay(state)
        if (cur.dramaEngine.activeMajor == null) {
            val (eligible, prob) = computeBadBuzzProbability(cur)
            if (eligible && Random.nextInt(100) < prob) {
                cur = createBadBuzzEvent(cur)
            }
        }
        if (cur.dramaEngine.activeMinor == null) {
            val (eligible, prob) = computeImpersonationProbability(cur)
            if (eligible && Random.nextInt(100) < prob) {
                cur = createImpersonationEvent(cur)
            }
        }
        return cur
    }
}

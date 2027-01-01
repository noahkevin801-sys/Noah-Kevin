package com.allstarz.app.core.engine

import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.model.AllCordMessageRecord
import com.allstarz.app.core.model.AllGptMessageRecord
import com.allstarz.app.core.model.AllGptThreadRecord
import com.allstarz.app.core.model.AllGramStoryRecord
import com.allstarz.app.core.model.AllPressArticleRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.AllTokVideoRecord
import com.allstarz.app.core.model.AlltifyPlaylistRecord
import com.allstarz.app.core.model.ChartSnapshotRecord
import com.allstarz.app.core.model.SavedStageProject
import com.allstarz.app.core.model.SocialCommentRecord
import com.allstarz.app.core.model.SocialPostRecord
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max

/**
 * Deterministic fictional social universe populator for All Starz 2.1.3.
 * Ensures no internal app (AllX, AllGram, AllTok, AllPress, Alltify, AllGPT, AllCharts)
 * ever launches empty while staying 100% offline-first and synchronized with real career state.
 */
object SocialUniverseEngine {
    private val ACCENT_POOL = listOf(
        "#7C3AED", "#EC4899", "#0EA5E9", "#10B981", "#F97316", "#6366F1", "#EAB308", "#F43F5E"
    )

    fun ensurePopulated(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs
    ): AllStarzGameState {
        val rivals = state.rivals
        val existingPosts = state.socialPosts
        val seedPosts = if (existingPosts.size >= 8) existingPosts else buildSeedSocialPosts(state, catalogs)
        val seedVideos = if (state.allTokVideos.isNotEmpty()) state.allTokVideos else buildSeedAllTokVideos(rivals)
        val seedStories = if (state.allGramStories.isNotEmpty()) state.allGramStories else buildSeedStories(rivals)
        val seedArticles = if (state.pressArticles.isNotEmpty()) state.pressArticles else buildSeedPressArticles(state, catalogs)
        val seedPlaylists = if (state.userPlaylists.isNotEmpty()) state.userPlaylists else listOf(
            AlltifyPlaylistRecord(
                id = "pl_user_favs",
                name = "Titres Favoris",
                description = "Sélection personnelle synchronisée avec ton catalogue.",
                songIds = state.songs.take(3).map { it.id },
                accentHex = "#10B981",
                isUserCreated = true
            ),
            AlltifyPlaylistRecord(
                id = "pl_user_live",
                name = "Setlist Scène",
                description = "Préparation de tes prochains shows AllTicket.",
                songIds = state.songs.filter { it.released }.take(5).map { it.id },
                accentHex = "#8B5CF6",
                isUserCreated = true
            )
        )
        val seedGpt = if (state.gptThreads.isNotEmpty()) state.gptThreads else listOf(
            AllGptThreadRecord(
                id = "gpt_welcome",
                title = "Stratégie de lancement",
                createdDay = state.artist.dayOffset,
                messages = listOf(
                    AllGptMessageRecord(
                        id = "gpt_m0",
                        fromPlayer = false,
                        dataSummary = "Cash ${Lot1Catalog.formatCurrencyEuro(state.artist.cash)} · Fans ${Lot1Catalog.formatCompactNumber(state.artist.fans)} · ${state.songs.size} titre(s)",
                        text = ChatAiEngine.buildAllGptAnswer("bilan", state),
                        timeLabel = "Jour ${state.artist.dayOffset + 1}"
                    )
                )
            )
        )
        val seedSnapshots = if (state.chartSnapshots.isNotEmpty()) state.chartSnapshots else buildInitialSnapshots(state)
        val seedStageProjects = if (state.stageProjects.isNotEmpty()) {
            state.stageProjects
        } else {
            listOf(
                SavedStageProject(
                    id = "stg_default_main",
                    design = state.stageDesign,
                    isFavorite = true,
                    collection = "Tournée 2026",
                    updatedDay = state.artist.dayOffset
                ),
                SavedStageProject(
                    id = "stg_default_dome",
                    design = TourAndStageEngine.applyStageTemplate("dome_360", catalogs.stageCatalog).copy(name = "Dôme 360° Arena"),
                    isFavorite = false,
                    collection = "Scènes Pro",
                    updatedDay = state.artist.dayOffset
                )
            )
        }
        val activeStageId = state.activeStageProjectId.ifBlank { seedStageProjects.first().id }
        val seedCord = if (state.allCordMessages.isNotEmpty()) {
            state.allCordMessages
        } else {
            listOf(
                AllCordMessageRecord("ac_1", "room_global", "Mila Vance", false, "Bienvenue sur le serveur ALL STARZ Officiel ! Qui sort un single cette semaine ?", "Il y a 18 min"),
                AllCordMessageRecord("ac_2", "room_global", "Kylian O.", false, "On boucle le master ce soir et on balance l'extrait sur AllTok.", "Il y a 9 min"),
                AllCordMessageRecord("ac_3", "room_collab", "Nino B. (Prod)", false, "Dispo pour des toplines Pop/Rap FR cette semaine, envoyez vos maquettes !", "Il y a 25 min"),
                AllCordMessageRecord("ac_4", "room_beats", "Soraia", false, "Nouveau pack drums 808 calibré pour la scène Arena dispo au studio.", "Il y a 40 min"),
                AllCordMessageRecord("ac_5", "room_feedback", "AllPress Live", false, "Partagez vos maquettes ici pour un retour critique avant publication.", "Il y a 1 h"),
                AllCordMessageRecord("ac_6", "room_tour", "AllTicket Ops", false, "Pensez à associer votre scène AllStage avant d'ouvrir la billetterie VIP !", "Il y a 32 min")
            )
        }

        return state.copy(
            socialUniverseSeeded = true,
            socialPosts = seedPosts,
            allTokVideos = seedVideos,
            allGramStories = seedStories,
            pressArticles = seedArticles,
            userPlaylists = seedPlaylists,
            gptThreads = seedGpt,
            chartSnapshots = seedSnapshots,
            stageProjects = seedStageProjects,
            activeStageProjectId = activeStageId,
            allCordMessages = seedCord
        )
    }

    private fun buildSeedSocialPosts(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs
    ): List<SocialPostRecord> {
        val rivals = state.rivals
        val out = mutableListOf<SocialPostRecord>()

        val xTemplates = listOf(
            "Session studio tardive jusqu'à 4h du matin. Le prochain single va surprendre toute la scène." to "#StudioLife",
            "On annonce bientôt une série de dates européennes sur AllTicket. Soyez prêts." to "#AllTicket",
            "Les chiffres streaming explosent cette semaine, merci à ceux qui stream depuis le jour 1 !" to "#AllCharts",
            "Honnêtement le niveau de production cette année dans la scène francophone est incroyable." to "#Musique",
            "Un feat surprise entre deux gros artistes du Top 10 serait en discussion selon nos infos." to "#AllPress",
            "Nouvelle rotation sur Star FM ce soir à 21h ! Activez les alertes AllRadio." to "#AllRadio"
        )
        rivals.take(6).forEachIndexed { idx, r ->
            val (txt, tag) = xTemplates[idx % xTemplates.size]
            out += SocialPostRecord(
                id = "seed_x_${r.id}_$idx",
                platform = "allx",
                authorName = r.name,
                authorHandle = r.handle.ifBlank { "@${r.name.lowercase().replace(" ", "")}" },
                verified = r.fame >= 20,
                text = txt,
                hashtag = tag,
                likes = max(140, (r.fans / 45L).toInt().coerceAtMost(48000)),
                reposts = max(18, (r.fans / 280L).toInt().coerceAtMost(9200)),
                comments = max(9, (r.fans / 420L).toInt().coerceAtMost(3100)),
                views = max(2400, (r.fans / 4L).toInt().coerceAtMost(640000)),
                dayOffset = max(0, state.artist.dayOffset - idx),
                accentHex = ACCENT_POOL[idx % ACCENT_POOL.size],
                category = "Musique",
                commentItems = listOf(
                    SocialCommentRecord("sc_x_${idx}_1", "AllPress Live", "@allpress", "On surveille cette sortie de très près !", 34, "Il y a 2 h"),
                    SocialCommentRecord("sc_x_${idx}_2", "Léa Fan Club", "@leafans", "Hâte d'entendre ça sur scène.", 18, "Il y a 45 min")
                )
            )
        }

        // Add official media posts on AllX
        out += SocialPostRecord(
            id = "seed_x_allpress_0",
            platform = "allx",
            authorName = "AllPress Music",
            authorHandle = "@allpress_officiel",
            verified = true,
            text = "TENDANCES SEMAINE : Les sorties Pop, R&B et Afrobeats dominent le Global 200. Qui décrochera le #1 ce vendredi ?",
            hashtag = "#AllCharts",
            likes = 4820,
            reposts = 1140,
            comments = 392,
            views = 148200,
            dayOffset = state.artist.dayOffset,
            accentHex = "#6366F1",
            category = "Tendances"
        )
        out += SocialPostRecord(
            id = "seed_x_allticket_0",
            platform = "allx",
            authorName = "AllTicket Live",
            authorHandle = "@allticket",
            verified = true,
            text = "Plus de ${catalogs.worldVenues.cities.size.coerceAtLeast(241)} villes ouvertes à la réservation cette saison. Préparez votre scénographie AllStage.",
            hashtag = "#Tournee2026",
            likes = 3190,
            reposts = 680,
            comments = 214,
            views = 94600,
            dayOffset = state.artist.dayOffset,
            accentHex = "#0EA5E9",
            category = "Tournées"
        )

        // AllGram visual posts
        val gramTemplates = listOf(
            Triple("Backstage avant le soundcheck.", "#Backstage", "Soundcheck · Arena"),
            Triple("Nouvelle pochette validée au studio.", "#DropAlert", "Cover Art · Mastered"),
            Triple("Look officiel pour le tapis rouge des AllAwards.", "#AllAwards", "Red Carpet"),
            Triple("Mercis infinis Paris, quelle salle incroyable !", "#LiveTour", "Sold Out"),
            Triple("Enregistrement acoustique en fin de journée.", "#Session", "Live Session")
        )
        rivals.take(5).forEachIndexed { idx, r ->
            val (cap, tag, mediaLbl) = gramTemplates[idx % gramTemplates.size]
            out += SocialPostRecord(
                id = "seed_g_${r.id}_$idx",
                platform = "allgram",
                authorName = r.name,
                authorHandle = r.handle.ifBlank { "@${r.name.lowercase().replace(" ", "")}" },
                verified = r.fame >= 18,
                text = cap,
                hashtag = tag,
                likes = max(420, (r.fans / 22L).toInt().coerceAtMost(95000)),
                reposts = max(30, (r.fans / 200L).toInt().coerceAtMost(8400)),
                comments = max(24, (r.fans / 260L).toInt().coerceAtMost(4200)),
                dayOffset = max(0, state.artist.dayOffset - idx),
                accentHex = ACCENT_POOL[(idx + 2) % ACCENT_POOL.size],
                category = "Artistes",
                mediaLabel = mediaLbl,
                commentItems = listOf(
                    SocialCommentRecord("sc_g_${idx}_1", "Studio Bastille", "@bastillestudio", "La lumière est folle sur ce cliché.", 52, "Il y a 1 h"),
                    SocialCommentRecord("sc_g_${idx}_2", "Kora Mag", "@koramag", "Iconique comme toujours.", 27, "Il y a 30 min")
                )
            )
        }

        return out
    }

    private fun buildSeedAllTokVideos(rivals: List<com.allstarz.app.core.model.RivalArtistState>): List<AllTokVideoRecord> {
        val scripts = listOf(
            Triple("Extrait exclusif du refrain enregistré à 3h du matin.", "Nuit Électrique (Speed Up)", "Tendances"),
            Triple("POV : quand tu montes sur scène devant 12 000 personnes.", "Horizon (Live Edit)", "Musique"),
            Triple("Défi choré officiel : montre ta transition sur ce drop.", "Mirage Challenge", "Pour toi"),
            Triple("Coulisses de notre tournage clip sous la pluie.", "Velours (Teaser)", "Artistes"),
            Triple("Comment on a mixé la basse en 10 minutes au studio.", "Pulse Beat Stem", "Abos"),
            Triple("Top 3 des festivals où je veux jouer cet été.", "Solstice Summer Mix", "Tendances")
        )
        return (0 until 6).map { i ->
            val rival = rivals.getOrNull(i)
            val author = rival?.name ?: listOf("Mila Vance", "Kylian O.", "Soraia", "Nolan V.", "Tessa M.", "Yanis K.")[i]
            val handle = rival?.handle?.ifBlank { "@${author.lowercase().replace(" ", "")}" } ?: "@${author.lowercase().replace(" ", "").replace(".", "")}"
            val (cap, sound, cat) = scripts[i]
            AllTokVideoRecord(
                id = "tok_seed_$i",
                authorName = author,
                authorHandle = handle,
                verified = i % 2 == 0,
                caption = cap,
                soundTitle = sound,
                soundArtist = author,
                soundUses = 14200 + i * 8700,
                category = cat,
                hashtag = listOf("#AllTokMusic", "#StudioTok", "#DanceChallenge", "#Backstage", "#ProdTips", "#Festival")[i],
                likes = 12800 + i * 9400,
                comments = 340 + i * 190,
                shares = 890 + i * 420,
                accentHex = ACCENT_POOL[i % ACCENT_POOL.size],
                secondaryHex = ACCENT_POOL[(i + 3) % ACCENT_POOL.size],
                durationSec = 18 + i * 4,
                commentItems = listOf(
                    SocialCommentRecord("tc_${i}_1", "Clara D.", "@clarad", "Le son tourne déjà en boucle chez moi !", 128, "Il y a 18 min"),
                    SocialCommentRecord("tc_${i}_2", "Samir R.", "@samirr", "Balance la version complète sur Alltify !", 94, "Il y a 42 min")
                )
            )
        }
    }

    private fun buildSeedStories(rivals: List<com.allstarz.app.core.model.RivalArtistState>): List<AllGramStoryRecord> {
        return rivals.take(6).mapIndexed { idx, r ->
            AllGramStoryRecord(
                id = "gst_${r.id}",
                authorName = r.name,
                authorHandle = r.handle.ifBlank { "@${r.name.lowercase().replace(" ", "")}" },
                caption = listOf(
                    "Mix final bouclé cette nuit.",
                    "Répétition choré pour la tournée.",
                    "Merch limité bientôt dispo !",
                    "Q&A avec les fans ce soir.",
                    "Direction le studio avec l'équipe.",
                    "Merci pour le million de vues !"
                )[idx % 6],
                accentHex = ACCENT_POOL[idx % ACCENT_POOL.size],
                viewed = false,
                timeLabel = "Il y a ${idx + 1} h"
            )
        }
    }

    private fun buildSeedPressArticles(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs
    ): List<AllPressArticleRecord> {
        val artistName = state.artist.stageName
        val venuesCount = catalogs.worldVenues.cities.size.coerceAtLeast(241)
        return listOf(
            AllPressArticleRecord(
                id = "art_01",
                title = "AllCharts : la bataille du Top 10 mondial s'intensifie",
                subtitle = "Streaming, radio et ventes digitales redessinent le classement chaque semaine.",
                body = "Cette saison marque une accélération sans précédent sur les plateformes de streaming. Les artistes qui combinent qualité de production supérieure à 80/100, rotations régulières sur AllRadio et formats courts sur AllTok dominent désormais le classement Global 200.\n\nLes analystes soulignent également le retour en force des albums complets et des éditions Deluxe, qui maintiennent les auditeurs mensuels sur plusieurs mois. Pour $artistName, la fenêtre de tir est idéale pour installer une signature sonore durable.",
                category = "Musique",
                dateLabel = "Aujourd'hui",
                accentHex = "#7C3AED",
                isBreaking = true,
                readTimeMin = 4
            ),
            AllPressArticleRecord(
                id = "art_02",
                title = "Marché des tournées : $venuesCount villes prêtes pour la saison",
                subtitle = "AllTicket et AllStage stimulent la billetterie VIP et les spectacles immersifs.",
                body = "Les promoteurs confirment une hausse nette du panier moyen lorsque les artistes proposent une scénographie personnalisée conçue dans AllStage. Les packages VIP et Backstage représentent jusqu'à 30 % des revenus bruts sur les dates à guichets fermés.\n\nPlanifier un itinéraire cohérent pour limiter les distances entre deux dates améliore sensiblement la marge nette et préserve l'endurance artistique.",
                category = "Tournées",
                dateLabel = "Hier",
                accentHex = "#0EA5E9",
                readTimeMin = 3
            ),
            AllPressArticleRecord(
                id = "art_03",
                title = "Business : comment les contrats Starz Brands transforment la fortune des artistes",
                subtitle = "Les créations de marques propres rivalisent désormais avec le streaming.",
                body = "D'après le dernier baromètre All Forbes, les artistes qui lancent leur propre marque mode, beauté ou audio génèrent une valorisation patrimoniale multipliée par deux sur douze mois.\n\nAvant de signer un contrat sur AllDeals, la négociation des clauses d'exclusivité et des redevances reste décisive pour protéger son indépendance et ses masters.",
                category = "Business",
                dateLabel = "Il y a 2 j",
                accentHex = "#10B981",
                readTimeMin = 5
            ),
            AllPressArticleRecord(
                id = "art_04",
                title = "AllAwards 2026 : les votes du public sont officiellement ouverts",
                subtitle = "Six cérémonies prestigieuses récompenseront les révélations de l'année.",
                body = "Les jurys professionnels et le public disposent désormais de quelques semaines pour soutenir leurs nommés favoris. Une victoire en cérémonie apporte un coup d'accélérateur immédiat en notoriété, en hype et en tarifs de billetterie.",
                category = "Récompenses",
                dateLabel = "Il y a 3 j",
                accentHex = "#EAB308",
                readTimeMin = 3
            ),
            AllPressArticleRecord(
                id = "art_05",
                title = "Tendances : le format court Propulse les refrains en moins de 48 heures",
                subtitle = "AllTok devient le premier laboratoire de hits de la décennie.",
                body = "Un extrait de 20 secondes bien découpé peut désormais générer des centaines de milliers d'écoutes sur Alltify avant même la sortie du clip. Les équipes marketing privilégient des campagnes coordonnées entre AllTok, AllGram et AllX.",
                category = "Tendances",
                dateLabel = "Il y a 4 j",
                accentHex = "#EC4899",
                readTimeMin = 3
            ),
            AllPressArticleRecord(
                id = "art_06",
                title = "Gestion de crise : pourquoi le sang-froid paye face au bad buzz",
                subtitle = "Analyse AllDrama sur l'impact des communiqués mesurés sur la réputation.",
                body = "Face à une rumeur virale ou une usurpation de compte, les artistes qui vérifient les preuves et publient un communiqué factuel limitent jusqu'à 70 % de la perte de contrats et ressortent parfois renforcés auprès de leur communauté.",
                category = "Crises",
                dateLabel = "Il y a 5 j",
                accentHex = "#EF4444",
                readTimeMin = 4
            )
        )
    }

    private fun buildInitialSnapshots(state: AllStarzGameState): List<ChartSnapshotRecord> {
        val wk = state.artist.weeksActive.coerceAtLeast(1)
        val startRank = state.artist.bestChartRank.takeIf { it < 900 } ?: 18
        return (0..3).map { offset ->
            val w = max(1, wk - (3 - offset))
            ChartSnapshotRecord(
                week = w,
                chartId = "hot100",
                playerBestRank = (startRank + (3 - offset) * 2).coerceIn(1, 50),
                playerTopScore = max(1200L, (state.artist.totalStreams / (6L - offset).coerceAtLeast(1L)))
            )
        }
    }

    fun recordChartSnapshot(state: AllStarzGameState): AllStarzGameState {
        val wk = state.artist.weeksActive.coerceAtLeast(1)
        val singleRows = TourAndStageEngine.buildSingleChart(state, "hot100")
        val bestPlayer = singleRows.firstOrNull { it.isPlayer }
        val snap = ChartSnapshotRecord(
            week = wk,
            chartId = "hot100",
            playerBestRank = bestPlayer?.rank ?: 999,
            playerTopScore = bestPlayer?.score ?: 0L
        )
        val pruned = state.chartSnapshots.filterNot { it.week == wk && it.chartId == "hot100" }
        return state.copy(
            chartSnapshots = (pruned + snap).sortedBy { it.week }.takeLast(12),
            artist = if (bestPlayer != null && bestPlayer.rank < state.artist.bestChartRank) {
                state.artist.copy(bestChartRank = bestPlayer.rank)
            } else state.artist
        )
    }

    fun appendAutoPressArticle(
        state: AllStarzGameState,
        title: String,
        subtitle: String,
        body: String,
        category: String,
        accentHex: String = "#7C3AED",
        isBreaking: Boolean = false
    ): AllStarzGameState {
        if (state.pressArticles.any { it.title == title }) return state
        val art = AllPressArticleRecord(
            id = "art_auto_${System.nanoTime()}",
            title = title,
            subtitle = subtitle,
            body = body,
            category = category,
            dateLabel = "Jour ${state.artist.dayOffset + 1}",
            accentHex = accentHex,
            isBreaking = isBreaking,
            readTimeMin = 2
        )
        return state.copy(pressArticles = (listOf(art) + state.pressArticles).take(30))
    }

    fun appendAutoSocialPost(
        state: AllStarzGameState,
        platform: String,
        authorName: String,
        authorHandle: String,
        verified: Boolean,
        text: String,
        hashtag: String,
        fansCount: Long,
        category: String = "Musique",
        mediaLabel: String = ""
    ): AllStarzGameState {
        if (state.socialPosts.any { it.authorName == authorName && it.text == text }) return state
        val accent = ACCENT_POOL[kotlin.math.abs(authorName.hashCode()) % ACCENT_POOL.size]
        val baseLikes = max(48, (fansCount / 28L).toInt().coerceAtMost(85000))
        val post = SocialPostRecord(
            id = "auto_${platform}_${System.nanoTime()}",
            platform = platform,
            authorName = authorName,
            authorHandle = authorHandle,
            isPlayer = false,
            verified = verified,
            text = text,
            hashtag = hashtag,
            likes = baseLikes,
            reposts = max(6, baseLikes / 7),
            comments = max(4, baseLikes / 12),
            views = max(600, baseLikes * 11),
            dayOffset = state.artist.dayOffset,
            accentHex = accent,
            category = category,
            mediaLabel = mediaLabel
        )
        return state.copy(socialPosts = (listOf(post) + state.socialPosts).take(70))
    }

    fun appendAutoTokVideo(
        state: AllStarzGameState,
        authorName: String,
        authorHandle: String,
        verified: Boolean,
        caption: String,
        soundTitle: String,
        soundUses: Int,
        likes: Int
    ): AllStarzGameState {
        if (state.allTokVideos.any { it.authorName == authorName && it.soundTitle == soundTitle }) return state
        val idx = kotlin.math.abs(authorName.hashCode()) % ACCENT_POOL.size
        val video = AllTokVideoRecord(
            id = "tok_auto_${System.nanoTime()}",
            authorName = authorName,
            authorHandle = authorHandle,
            verified = verified,
            isPlayer = false,
            caption = caption,
            soundTitle = soundTitle,
            soundArtist = authorName,
            soundUses = soundUses.coerceAtLeast(100),
            category = "Tendances",
            hashtag = "#AllTokMusic",
            likes = likes.coerceAtLeast(120),
            comments = max(8, likes / 18),
            shares = max(12, likes / 12),
            accentHex = ACCENT_POOL[idx],
            secondaryHex = ACCENT_POOL[(idx + 3) % ACCENT_POOL.size],
            durationSec = 22
        )
        return state.copy(allTokVideos = (listOf(video) + state.allTokVideos).take(36))
    }

    fun appendAutoGramStory(
        state: AllStarzGameState,
        authorName: String,
        authorHandle: String,
        caption: String
    ): AllStarzGameState {
        val accent = ACCENT_POOL[kotlin.math.abs(authorName.hashCode()) % ACCENT_POOL.size]
        val story = AllGramStoryRecord(
            id = "gst_auto_${System.nanoTime()}",
            authorName = authorName,
            authorHandle = authorHandle,
            isPlayer = false,
            caption = caption,
            accentHex = accent,
            viewed = false,
            timeLabel = "Jour ${state.artist.dayOffset + 1}"
        )
        val deduped = listOf(story) + state.allGramStories.filterNot { it.authorName == authorName && it.caption == caption }
        return state.copy(allGramStories = deduped.take(24))
    }
}


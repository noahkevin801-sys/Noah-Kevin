package com.allstarz.app.core.engine

/**
 * Faithful Kotlin port of `starz-drama-data.js` (ALLDRAMA ENGINE 1.1).
 */
data class DramaPhaseDef(val id: Int, val key: String, val label: String, val minH: Int, val maxH: Int, val desc: String)
data class BuzzThresholdDef(val min: Int, val max: Int, val id: String, val label: String, val colorHex: Long)
data class BadBuzzScenarioDef(
    val id: String,
    val title: String,
    val severity: Int,
    val requires: String,
    val hashtagBase: String,
    val summary: String,
    val rumorNote: String,
    val originChannel: String,
    val streamEffect: Double
)
data class ImpersonationTemplateDef(
    val id: String,
    val title: String,
    val severity: Int,
    val summary: String,
    val fakeTrackTitle: String
)
data class VerificationClueDef(val id: String, val label: String, val weight: Int, val note: String)
data class DramaDecisionOptionDef(
    val id: String,
    val label: String,
    val badge: String = "",
    val desc: String,
    val preview: String,
    val inspirationCost: Int = 0,
    val cashCost: Long = 0L,
    val requiresComm: Boolean = false
)
data class StatementToneDef(
    val id: String,
    val label: String,
    val repBonus: Int,
    val buzzDelta: Int,
    val popDelta: Int,
    val sponsorTrust: Int
)
data class DramaBadgeDef(val id: String, val label: String, val desc: String)
data class DramaMarketDef(val code: String, val label: String, val lang: String, val cities: List<String>)

object DramaCatalog {
    const val TOTAL_CRISIS_HOURS = 72

    val PHASE_DEFS = listOf(
        DramaPhaseDef(1, "emergence", "Émergence", 0, 6, "Première publication et détection de la source."),
        DramaPhaseDef(2, "escalation", "Escalade", 6, 24, "Hashtag en tendance, réactions en chaîne et 1re décision."),
        DramaPhaseDef(3, "peak", "Pic médiatique", 24, 48, "Médias, artistes, sponsors et 2e décision stratégique."),
        DramaPhaseDef(4, "resolution", "Résolution", 48, 72, "Bilan final, mise à jour des jauges, historique et badges.")
    )

    val BUZZ_THRESHOLDS = listOf(
        BuzzThresholdDef(0, 30, "low", "Buzz faible", 0xFF38BDF8),
        BuzzThresholdDef(31, 60, "moderate", "Buzz modéré", 0xFFFBBF24),
        BuzzThresholdDef(61, 85, "high", "Buzz élevé", 0xFFFB923C),
        BuzzThresholdDef(86, 100, "critical", "Buzz critique", 0xFFFB7185)
    )

    val BAD_BUZZ_SCENARIOS = listOf(
        BadBuzzScenarioDef("old_video", "Ancienne vidéo ressortie", 2, "any", "Archive", "Un ancien extrait vidéo refait surface sur les réseaux et divise les internautes.", "Origine exacte du montage non confirmée — extrait sorti de son contexte.", "AllTok", 0.04),
        BadBuzzScenarioDef("misinterpreted_quote", "Déclaration mal interprétée", 1, "any", "HorsContexte", "Une phrase prononcée par {artist} est tronquée et massivement relayée sur AllX.", "Le passage intégral est en cours de vérification par plusieurs rédactions.", "AllX", 0.02),
        BadBuzzScenarioDef("artist_clash", "Clash avec {rival}", 2, "rival", "Clash", "Une pique lancée par {rival} déclenche une guerre de commentaires entre fanbases.", "Échange tendu entre entourages, aucune confirmation officielle d’un différend personnel.", "AllX", 0.06),
        BadBuzzScenarioDef("concert_incident", "Incident pendant le concert à {city}", 3, "concert", "Live", "Un problème technique et une tension en fosse lors du concert à {city} font le tour des réseaux.", "Les témoignages de spectateurs divergent sur l’origine exacte de l’incident.", "AllGram", 0.05),
        BadBuzzScenarioDef("event_delay", "Retard important lors d’un événement", 1, "concert_or_fame", "EnRetard", "Un retard remarqué de {artist} avant une apparition publique irrite une partie du public.", "Des sources proches évoquent des contraintes logistiques non confirmées.", "AllGram", -0.02),
        BadBuzzScenarioDef("label_rumor", "Rumeur de séparation avec {label}", 2, "label", "RumeurLabel", "Plusieurs comptes spécialisés prétendent que {artist} voudrait rompre son contrat avec {label}.", "Rumeur persistante : ni l’artiste ni {label} n’ont confirmé de départ.", "AllPress", 0.03),
        BadBuzzScenarioDef("authenticity_accusation", "Accusation de manque d’authenticité", 2, "song", "Authentique", "Un débat éclate autour de l’image artistique de {artist} et de la direction de « {song} ».", "Opinion polarisante alimentée par des influenceurs et chroniqueurs.", "AllTok", 0.03),
        BadBuzzScenarioDef("song_controversy", "Controverse autour de « {song} »", 2, "song", "Debat", "Certaines paroles et l’esthétique du single « {song} » suscitent un vif débat public.", "Les analyses divergent entre provocation artistique et maladresse.", "AllX", 0.08),
        BadBuzzScenarioDef("interview_controversy", "Passage controversé en interview", 2, "fame25", "Interview", "Un extrait d’interview de {artist} relance une vive discussion chez les médias musicaux.", "Citation reprise sans l’intégralité de la question initiale.", "AllPress", 0.03),
        BadBuzzScenarioDef("industry_disagreement", "Désaccord public avec une personnalité de l’industrie", 3, "fame30", "Industrie", "Un désaccord de vision entre {artist} et une figure reconnue de l’industrie devient viral.", "Différentes versions circulent dans la presse spécialisée.", "AllPress", 0.04)
    )

    val IMPERSONATION_TEMPLATES = listOf(
        ImpersonationTemplateDef("fake_single_drop", "Faux compte officiel & single frauduleux", 2, "Un compte suspect utilise ton identité et vient de publier un nouveau morceau.", "Édition Fantôme (Fuite)"),
        ImpersonationTemplateDef("deepfake_clip", "Extrait deepfake attribué à {artist}", 3, "Un compte non vérifié diffuse une séquence vocale synthétique imitée sur ta voix.", "Session Secrète (IA)"),
        ImpersonationTemplateDef("fake_giveaway", "Usurpation d’identité & fausse billetterie", 2, "Un profil imitateur prétend représenter {artist} pour annoncer des accès exclusifs douteux.", "Pass VIP Privé (Fake)")
    )

    val VERIFICATION_CLUES = listOf(
        VerificationClueDef("uncertified", "Absence de badge de certification", 1, "Signal utile mais insuffisant seul : certains comptes légitimes débutent sans badge."),
        VerificationClueDef("recent_account", "Compte créé très récemment", 1, "À croiser avec d’autres éléments avant de conclure à une fraude."),
        VerificationClueDef("inconsistent_history", "Historique de publications incohérent", 2, "Anciens messages sans lien avec le style ni la carrière réelle."),
        VerificationClueDef("unusual_posts", "Publications inhabituelles / syntaxe altérée", 2, "Tonalité et horaires incompatibles avec les habitudes officielles."),
        VerificationClueDef("contradictory_profile", "Informations de profil contradictoires", 2, "Ville, label ou dates de tournée contredisant les sources officielles."),
        VerificationClueDef("fake_content", "Contenu audio / visuel frauduleux attribué", 3, "Extrait absent du catalogue officiel et non distribué par le label.")
    )

    val ESCALATION_DECISIONS = listOf(
        DramaDecisionOptionDef("humour", "Humour et autodérision", "Risque modéré", "Tenter de désamorcer la polémique avec un ton léger et accessible.", "Pop. +2 à +5 si réussi · Risque rép. -5 · Chance de meme viral"),
        DramaDecisionOptionDef("artistic", "Réponse artistique (Studio)", "Créatif · 15 Insp.", "Préparer un morceau en réponse via ton Studio existant.", "Coût 15 Inspiration · Buzz initial ↑ · Pop. +3 si bien reçu · 10% chance de tube viral", inspirationCost = 15),
        DramaDecisionOptionDef("silence", "Silence médiatique", "Prudent", "Ne rien publier et laisser retomber la discussion publique.", "Désescalade possible · Risque d’aggravation si les médias s’en emparent")
    )

    val PEAK_DECISIONS = mapOf(
        "humour" to listOf(
            DramaDecisionOptionDef("publish_meme", "Publier un meme viral", desc = "Surfer sur la vague comique pour retourner le hashtag.", preview = "Buzz varié · Pop. +1 à +4 · Risque d’image -4"),
            DramaDecisionOptionDef("make_statement", "Faire une déclaration officielle", desc = "Poser des limites claires tout en restant mesuré.", preview = "Rép. média +2 à +5 · Buzz ↓ modéré"),
            DramaDecisionOptionDef("end_comms", "Mettre fin à la communication", desc = "Clore le sujet pour passer rapidement à autre chose.", preview = "Buzz ↓ fort · Impact neutralisé")
        ),
        "artistic" to listOf(
            DramaDecisionOptionDef("defend_interview", "Défendre le morceau en interview", desc = "Expliquer ta démarche artistique devant les rédactions.", preview = "Rép. média +3 à +6 · Pop. +2 · Vie -4"),
            DramaDecisionOptionDef("promo_campaign", "Lancer une campagne de promotion", desc = "Convertir le pic de curiosité en écoutes durables.", preview = "Coût 450 € · Streams ↑↑ · Buzz ↑ modéré", cashCost = 450L),
            DramaDecisionOptionDef("let_numbers_speak", "Laisser les chiffres parler", desc = "Rester concentré sur les classements et les retours fans.", preview = "Rép. +1 à +4 · Buzz ↓ progressif · Zéro risque")
        ),
        "silence" to listOf(
            DramaDecisionOptionDef("press_release", "Publier un communiqué officiel", desc = "Rétablir les faits sobrement sur AllPress.", preview = "Rép. média +3 à +6 · Buzz ↓ net · Sponsors rassurés"),
            DramaDecisionOptionDef("organize_interview", "Organiser une interview", desc = "Répondre directement aux questions des médias musicaux.", preview = "Pop. +1 à +4 · Rép. -3 à +5 selon ton · Vie -5"),
            DramaDecisionOptionDef("keep_silence", "Continuer à garder le silence", desc = "Assumer la retenue totale jusqu’à la résolution.", preview = "Buzz ↓ ou stagnation · Risque sponsors si critique")
        )
    )

    val IMPERSONATION_DECISIONS = listOf(
        DramaDecisionOptionDef("legal_action", "Procédure juridique", "2 000 € · 24h", "Déposer une demande officielle de retrait et de vérification d’identité.", "Coût 2 000 € · Rép. média +5 si fondée · Résolution sous 24h", cashCost = 2000L),
        DramaDecisionOptionDef("public_denounce", "Dénonciation publique (modération)", "Gratuit · Buzz ↑", "Alerter calmement ton public et utiliser la procédure de signalement officielle.", "Mobilisation fans · Buzz ↑ · Risque de controverse"),
        DramaDecisionOptionDef("humour_fake", "Réponse humoristique", "Viral", "Tourner l’imitation en dérision pour clarifier quel compte est le vrai.", "Pop. +1 à +4 possible · Chance de meme · Risque rép. -4"),
        DramaDecisionOptionDef("pro_pr", "Gestion professionnelle (Com’)", "Équipe Com’", "Confier la vérification, le communiqué et le retrait au responsable de communication.", "Nécessite un Attaché de Presse / Responsable Com’ recruté · Haute fiabilité", requiresComm = true)
    )

    val STATEMENT_TONES = listOf(
        StatementToneDef("professionnel", "Professionnel", 3, -8, 0, 12),
        StatementToneDef("conciliant", "Conciliant", 4, -10, 1, 14),
        StatementToneDef("ferme", "Ferme", 2, 4, 2, 6),
        StatementToneDef("humoristique", "Humoristique", -1, 7, 3, -2),
        StatementToneDef("neutre", "Neutre", 1, -6, 0, 5)
    )

    val DRAMA_BADGES = listOf(
        DramaBadgeDef("bete_de_com", "Bête de com’", "Résoudre 2 bad buzz avec un résultat positif (bien géré)."),
        DramaBadgeDef("cible_medias", "Cible des médias", "Traverser une crise ayant atteint un Buzz critique (86+)."),
        DramaBadgeDef("roi_du_clash", "Roi du clash", "Sortir gagnant d’une crise de type clash ou réponse artistique virale."),
        DramaBadgeDef("authentique", "Authentique", "Conserver une réputation médiatique ≥ 75 après une crise majeure."),
        DramaBadgeDef("impermeable_fakes", "Imperméable aux fakes", "Résoudre avec succès une usurpation d’identité ou un deepfake."),
        DramaBadgeDef("survivant_mediatique", "Survivant médiatique", "Surmonter 3 crises médiatiques complètes."),
        DramaBadgeDef("icone_controversee", "Icône controversée", "Transformer un pic médiatique élevé en gain de popularité.")
    )

    val INTERNATIONAL_MARKETS = listOf(
        DramaMarketDef("FR", "France", "fr", listOf("paris", "lyon", "marseille", "bordeaux", "lille", "toulouse")),
        DramaMarketDef("BE", "Belgique", "fr", listOf("bruxelles", "liège", "anvers")),
        DramaMarketDef("CH", "Suisse", "fr", listOf("genève", "zurich", "lausanne")),
        DramaMarketDef("GA", "Gabon", "fr", listOf("libreville", "port-gentil")),
        DramaMarketDef("CI", "Côte d’Ivoire", "fr", listOf("abidjan", "bouaké")),
        DramaMarketDef("CA", "Canada", "fr", listOf("montréal", "toronto", "québec")),
        DramaMarketDef("GB", "Royaume-Uni", "en", listOf("londres", "london", "manchester")),
        DramaMarketDef("US", "États-Unis", "en", listOf("new york", "los angeles", "miami", "atlanta"))
    )

    val POST_TEMPLATES_FR = mapOf(
        "fan_loyal" to listOf(
            "On est toujours derrière {artist} ! {hashtag} ne nous fera pas lâcher.",
            "Les vrais savent ce que {artist} apporte à la musique. Soutien total sur {hashtag}.",
            "Avant de juger {artist} pour {hashtag}, écoutez « {song} » en boucle."
        ),
        "fan_disappointed" to listOf(
            "J’adore « {song} » mais j’avoue que {hashtag} me laisse un peu perplexe…",
            "On attend une vraie explication de {artist} sur {hashtag}, avec respect."
        ),
        "detractor" to listOf(
            "Encore une polémique autour de {artist} ? {hashtag} résume tout.",
            "Difficile de prendre {artist} au sérieux après cette séquence {hashtag}."
        ),
        "music_media" to listOf(
            "Une nouvelle polémique touche actuellement {artist} : ce que l’on sait sur {hashtag}.",
            "Analyse : quel impact réel aura {hashtag} sur la dynamique de « {song} » dans AllCharts ?"
        ),
        "people_media" to listOf(
            "À {city}, tout le monde parle de {hashtag}. {artist} va-t-il briser le silence ?",
            "Coulisses : la discussion autour de {artist} prend une ampleur inattendue {hashtag}."
        ),
        "influencer" to listOf(
            "Cette histoire {hashtag} prend une ampleur complètement inattendue sur AllTok.",
            "Le nombre de réactions et de memes sur {hashtag} explose depuis ce matin."
        ),
        "rival_provoc" to listOf(
            "L’authenticité ne s’achète pas. Focus sur la musique pendant que certains alimentent {hashtag}."
        ),
        "rival_support" to listOf(
            "On est tous humains sous la pression médiatique. Courage {artist} pour {hashtag}."
        ),
        "journalist" to listOf(
            "Rappel déontologique : les éléments autour de {hashtag} relèvent encore d’extraits partiels."
        ),
        "sponsor" to listOf(
            "Nous suivons avec attention l’évolution de {hashtag} et restons en contact avec l’équipe de {artist}."
        ),
        "official" to listOf(
            "Message officiel de {artist} : merci de vérifier vos sources concernant {hashtag}."
        )
    )

    val POST_TEMPLATES_EN = listOf(
        "Trending worldwide now: {hashtag} involving {artist} is sparking debate across music feeds.",
        "International listeners reacting to {artist}’s latest buzz ({hashtag}) — unconfirmed rumors remain.",
        "From {city} to global charts: {hashtag} puts fresh eyes on « {song} »."
    )
}

package com.allstarz.app.core.engine

/**
 * Faithful Kotlin port of `starz-empire-data.js` catalogs.
 */
data class ExecutiveCandidate(
    val id: String,
    val name: String,
    val exp: String,
    val salary: Long,
    val skill: Int,
    val specialty: String,
    val bio: String
)

data class ExecutiveRoleDef(
    val id: String,
    val title: String,
    val shortTitle: String,
    val desc: String,
    val bonusLabel: String,
    val candidates: List<ExecutiveCandidate>
)

data class GlobalTerritoryDef(
    val id: String,
    val name: String,
    val code: String,
    val region: String,
    val potential: Int,
    val trendGenres: List<String>,
    val rival: String,
    val unlockCost: Long,
    val promoCost: Long,
    val baseDemand: Int,
    val radioPower: Int
)

data class BrandPartnerDef(
    val id: String,
    val name: String,
    val sector: String,
    val tier: String,
    val budget: Long,
    val minFame: Int,
    val minRep: Int,
    val desc: String
)

data class RadioStationDef(
    val id: String,
    val name: String,
    val freq: String,
    val country: String,
    val genre: String,
    val reach: Long,
    val type: String,
    val tagline: String
)

data class PublicPostureDef(
    val id: String,
    val label: String,
    val desc: String,
    val effectLabel: String,
    val medDelta: Int,
    val artDelta: Int,
    val hypeMul: Double,
    val brandBonusPct: Int
)

data class CreativeCrisisDef(
    val id: String,
    val title: String,
    val severity: String,
    val desc: String
)

data class ArchiveSeedDef(
    val id: String,
    val year: Int,
    val kind: String,
    val title: String,
    val artist: String,
    val impact: String
)

object EmpireCatalog {
    val EXECUTIVE_ROLES = listOf(
        ExecutiveRoleDef(
            id = "manager",
            title = "Manager Général",
            shortTitle = "Manager",
            desc = "Optimise les deals, l’agenda et la rentabilité globale.",
            bonusLabel = "Revenus +8% · Négociation +10",
            candidates = listOf(
                ExecutiveCandidate("mgr_claire", "Claire Delacroix", "12 ans · Ex-Mercury", 950, 84, "Contrats majeurs", "Architecte de trois carrières disque de diamant en Europe."),
                ExecutiveCandidate("mgr_karim", "Karim Benali", "8 ans · Indie Powerhouse", 620, 74, "Développement rapide", "Spécialiste des lancements viraux et tournées autofinancées."),
                ExecutiveCandidate("mgr_soren", "Soren Lindqvist", "16 ans · Global Talent", 1650, 93, "International", "Réseau direct aux États-Unis, Japon et Royaume-Uni.")
            )
        ),
        ExecutiveRoleDef(
            id = "art_director",
            title = "Directeur Artistique",
            shortTitle = "DA",
            desc = "Renforce la cohérence de l’univers d’album et la signature sonore.",
            bonusLabel = "Cohérence +12 · Qualité +4",
            candidates = listOf(
                ExecutiveCandidate("da_zoe", "Zoé Mercier", "9 ans · Visuel & Scène", 720, 82, "Concepts albums", "Connue pour ses pochettes iconiques et ses directions de clips."),
                ExecutiveCandidate("da_ren", "Ren Takahashi", "14 ans · Brutaliste Chic", 1380, 92, "Identité globale", "Fait passer les artistes indépendants au statut d’icône mode."),
                ExecutiveCandidate("da_leila", "Leïla Mansour", "6 ans · Digitale", 520, 71, "Clips & Reels", "Esthétique rapide pensée pour AllTok, Snap Starz et AllGram.")
            )
        ),
        ExecutiveRoleDef(
            id = "cfo",
            title = "Directeur Financier",
            shortTitle = "CFO",
            desc = "Protège la trésorerie, optimise les droits et réduit les coûts fixes.",
            bonusLabel = "Charges -10% · Royalties +6%",
            candidates = listOf(
                ExecutiveCandidate("cfo_marc", "Marc-Antoine Roche", "15 ans · Catalogues", 1100, 88, "Éditions & Masters", "Ancien banquier médias spécialisé dans la valorisation de catalogue."),
                ExecutiveCandidate("cfo_nadia", "Nadia Oukaci", "7 ans · Startups Culture", 640, 76, "Gestion de cash", "Maîtrise les budgets serrés et les avances stratégiques."),
                ExecutiveCandidate("cfo_elena", "Elena Novak", "11 ans · M&A Musique", 1420, 91, "Acquisitions", "Pilote les rachats de catalogues et les partenariats corporate.")
            )
        ),
        ExecutiveRoleDef(
            id = "marketing",
            title = "Responsable Marketing",
            shortTitle = "Marketing",
            desc = "Déclenche la croissance organique, les playlists et les ventes.",
            bonusLabel = "Streams +12% · Promo +15%",
            candidates = listOf(
                ExecutiveCandidate("mkt_lucas", "Lucas Meyer", "8 ans · Streaming Growth", 680, 80, "Alltify & AllTok", "Transforme les extraits de 15s en hits durables."),
                ExecutiveCandidate("mkt_aya", "Aya Diallo", "11 ans · Campagnes 360", 1080, 89, "Lancements albums", "Orchestres de sorties mondiales coordonnées."),
                ExecutiveCandidate("mkt_tom", "Thomas Girard", "5 ans · Guérilla Promo", 480, 69, "Street & Communauté", "Fort ancrage urbain et campagnes à petit budget.")
            )
        ),
        ExecutiveRoleDef(
            id = "comms",
            title = "Responsable Communication",
            shortTitle = "Comms",
            desc = "Gère l’image publique, les crises médiatiques et les relations presse.",
            bonusLabel = "Réputation +15% · Crises -30%",
            candidates = listOf(
                ExecutiveCandidate("com_ines", "Inès Bensaïd", "10 ans · RP Culture", 740, 84, "Presse & Galas", "Ouvre les portes d’AllPress, All Forbes et des cérémonies."),
                ExecutiveCandidate("com_david", "David Laurent", "13 ans · Crisis Desk", 1200, 90, "Gestion de crise", "Désamorce les polémiques avant qu’elles ne touchent les ventes."),
                ExecutiveCandidate("com_chloe", "Chloé Moreau", "6 ans · Social Media", 540, 73, "AllX & AllGram", "Maîtrise le storytelling de révélation et les teasings.")
            )
        ),
        ExecutiveRoleDef(
            id = "touring",
            title = "Responsable des Tournées",
            shortTitle = "Tournées",
            desc = "Amplifie l’expansion territoriale et la présence scénique mondiale.",
            bonusLabel = "Expansion +18% · Billetterie +8%",
            candidates = listOf(
                ExecutiveCandidate("trn_yann", "Yannick Perrot", "12 ans · Arénas Europe", 880, 85, "Logistique Live", "A produit plus de 400 dates européennes sans annulation."),
                ExecutiveCandidate("trn_maria", "María Silva", "14 ans · World Promoter", 1450, 92, "Marches Amériques", "Solide implantation en Amérique du Nord et Latine."),
                ExecutiveCandidate("trn_hugo", "Hugo Lambert", "6 ans · Clubs & Festivals", 560, 72, "Émergence Live", "Excelle dans les tournées clubs rentables et festivals.")
            )
        )
    )

    val GLOBAL_TERRITORIES = listOf(
        GlobalTerritoryDef("france", "France", "FR", "Europe", 92, listOf("rap", "pop", "urban", "french"), "Kaelen", 0, 2200, 80, 86),
        GlobalTerritoryDef("uk", "Royaume-Uni", "UK", "Europe", 89, listOf("pop", "electro", "hiphop", "rnb"), "Naya", 4500, 3400, 58, 90),
        GlobalTerritoryDef("germany", "Allemagne", "DE", "Europe", 84, listOf("electro", "rap", "pop", "rock"), "Soren K", 4000, 3100, 54, 82),
        GlobalTerritoryDef("spain", "Espagne & Latam", "ES", "Europe / Latam", 88, listOf("latin", "urban", "pop", "afro"), "Solana", 4800, 3200, 56, 84),
        GlobalTerritoryDef("usa", "États-Unis", "US", "Amérique du Nord", 98, listOf("hiphop", "pop", "rnb", "trap"), "Darius V", 12000, 6500, 48, 96),
        GlobalTerritoryDef("canada", "Canada", "CA", "Amérique du Nord", 81, listOf("rnb", "pop", "hiphop", "indie"), "Noah Sky", 6500, 3900, 50, 79),
        GlobalTerritoryDef("africa", "Afrique de l’Ouest", "NG", "Afrique", 86, listOf("afro", "urban", "pop", "rnb"), "Temson", 3800, 2600, 62, 80),
        GlobalTerritoryDef("japan", "Japon & Corée", "JP", "Asie", 91, listOf("pop", "electro", "rnb", "rock"), "Mina Sato", 10500, 5800, 46, 88)
    )

    val BRAND_PARTNERS = listOf(
        BrandPartnerDef("brd_maison_noir", "Maison Noir Paris", "Luxe & Couture", "prestige", 48000, 45, 60, "Défilés, campagne visuelle internationale et capsule limitée."),
        BrandPartnerDef("brd_aurora_audio", "Aurora Audio", "Casques & Audio Hi-Fi", "major", 24000, 20, 40, "Édition signature d’écouteurs et placements dans les clips."),
        BrandPartnerDef("brd_volt_drink", "Volt Energy", "Boissons & Festivals", "major", 19500, 15, 35, "Activation tournée, contenus courts AllTok et loges VIP."),
        BrandPartnerDef("brd_velours_beauty", "Velours Cosmetics", "Beauté & Parfums", "prestige", 36000, 35, 55, "Lancement d’un parfum signature lié à l’ère d’album."),
        BrandPartnerDef("brd_stratos_auto", "Stratos Electric", "Automobile Électrique", "elite", 72000, 62, 68, "Spot mondial diffusé aux cérémonies et droits sync exclusifs."),
        BrandPartnerDef("brd_kinetix_wear", "Kinetix Street", "Mode Urbaine", "starter", 9500, 5, 20, "Drop streetwear numéroté co-signé avec les fans."),
        BrandPartnerDef("brd_lumina_tech", "Lumina Mobile", "Smartphones & Tech", "elite", 64000, 55, 60, "Pré-chargement exclusif du prochain single et keynote live."),
        BrandPartnerDef("brd_soleil_watch", "Horlogerie Soleil", "Haute Horlogerie", "prestige", 54000, 50, 65, "Ambassadeur officiel tapis rouge et éditions privées.")
    )

    val RADIO_STATIONS = listOf(
        RadioStationDef("rad_star_fm", "Star FM 98.4", "98.4", "France", "Pop / Hits", 4_200_000, "National", "Les hits numéro 1 en continu."),
        RadioStationDef("rad_urban_wave", "Urban Wave 102.7", "102.7", "France", "Rap / Urban", 3_600_000, "National", "La référence rap, trap & R&B."),
        RadioStationDef("rad_nova_pulse", "Nova Pulse", "101.5", "France", "Indie / Electro", 1_850_000, "Culturel", "Découvertes avant tout le monde."),
        RadioStationDef("rad_bbc_starz", "London Air 1", "97.2", "Royaume-Uni", "Global Pop", 6_400_000, "International", "Breaking UK & worldwide premieres."),
        RadioStationDef("rad_ny_hot", "NYC Sound 105.1", "105.1", "États-Unis", "Hip-Hop / R&B", 8_900_000, "International", "New York’s biggest premiere station."),
        RadioStationDef("rad_tokyo_beat", "Tokyo Beat FM", "81.3", "Japon", "Pop / Electro", 5_100_000, "International", "Late-night futuristic rotations."),
        RadioStationDef("rad_afro_gold", "AfroGold Radio", "94.9", "Afrique", "Afrobeats", 3_900_000, "International", "Lagos to Paris nonstop rhythms."),
        RadioStationDef("rad_midnight_rnb", "Velvet 91.6", "91.6", "Europe", "R&B / Soul", 2_150_000, "Thématique", "Nocturnes doux et voix feutrées.")
    )

    val PUBLIC_POSTURES = listOf(
        PublicPostureDef("accessible", "Accessible", "Proche du public et des marques : fidélité renforcée et contrats facilités.", "+Partenariats · +Fidélité · Presse bienveillante", 1, 0, 1.0, 10),
        PublicPostureDef("discret", "Discret", "Peu d’apparitions média : crédibilité artistique solide et crises atténuées.", "+Artistique · -Crises · Presse mesurée", -1, 2, 0.94, 0),
        PublicPostureDef("mysterieux", "Mystérieux", "Rareté maîtrisée : forte attente autour des sorties et aura éditoriale.", "+Attente sorties · +Prestige · Buzz ciblé", 1, 1, 1.08, 5),
        PublicPostureDef("provocateur", "Provocateur", "Prises de position fortes : buzz viral élevé mais image média plus volatile.", "+Buzz viral · +Médiatisation · Risque polémique", 2, 0, 1.15, -5)
    )

    val CREATIVE_CRISIS_DECK = listOf(
        CreativeCrisisDef("cr_producer_clash", "Conflit avec le producteur", "high", "Ton producteur principal refuse la nouvelle direction du refrain et menace de quitter la session."),
        CreativeCrisisDef("cr_leak_demo", "Fuite d’une maquette non finalisée", "high", "Un extrait de 22 secondes circule sur AllX et Snap Starz avant la révélation officielle."),
        CreativeCrisisDef("cr_collab_drop", "Désistement d’un featuring", "medium", "L’invité prévu annonce un conflit d’agenda à quelques jours de la clôture du mixage."),
        CreativeCrisisDef("cr_concept_doubt", "Doute sur la cohérence artistique", "medium", "Ton Directeur Artistique estime que deux morceaux brisent l’identité sonore du projet.")
    )

    val INDUSTRY_ARCHIVE_SEED = listOf(
        ArchiveSeedDef("arch_1", 2021, "album", "Nébuleuse d’Argent", "Kaelen", "Redéfinit le son pop-urbain francophone avec plus de 180M de streams."),
        ArchiveSeedDef("arch_2", 2022, "record", "42 semaines n°1 AllCharts", "Naya", "Record absolu de longévité pour un single indépendant en Europe."),
        ArchiveSeedDef("arch_3", 2023, "collab", "Minuit sur Tokyo", "Mina Sato × Darius V", "Première collaboration Europe-Asie-US certifiée Diamant simultané."),
        ArchiveSeedDef("arch_4", 2024, "trend", "Vague Afro-Symphone", "Scène Mondiale", "Explosion des arrangements hybrides organiques et percussions d’Afrique de l’Ouest."),
        ArchiveSeedDef("arch_5", 2025, "award", "Grand Chelem ASMA", "Solana", "Cinq trophées majeurs en une seule cérémonie AllStar Music Awards.")
    )
}

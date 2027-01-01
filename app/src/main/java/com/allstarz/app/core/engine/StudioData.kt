package com.allstarz.app.core.engine

import kotlin.math.roundToInt

/**
 * Complete native Kotlin port of `starz-studio-data.js`.
 * Zero simplification: preserves all 12 producers, 4 studios, 8 equipment upgrades,
 * 3 mix/master tiers, 14 genre pills with sub-genres, 15 themes, 5 platforms, and 6 promo methods.
 */
data class ProducerCatalogItem(
    val id: String,
    val name: String,
    val identity: String,
    val category: String,
    val specialties: List<String>,
    val experience: Int,
    val creativity: Int,
    val technical: Int,
    val reputation: Int,
    val baseFee: Long,
    val genreRatings: Map<String, Int>
)

data class StudioCatalogItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val level: Int,
    val capacity: Int,
    val rentCost: Long,
    val buyCost: Long,
    val energyCost: Int,
    val qualityBonus: Int,
    val installQuality: Int,
    val minFans: Long,
    val defaultOwned: Boolean,
    val baseEquipment: List<String>
)

data class EquipmentUpgradeItem(
    val id: String,
    val name: String,
    val cost: Long,
    val qualityBonus: Int,
    val costReductionPct: Int,
    val minLevel: Int,
    val desc: String
)

data class ServiceTierItem(
    val id: String,
    val label: String,
    val mixCost: Long,
    val masterCost: Long,
    val mixBonus: Int,
    val masterBonus: Int,
    val desc: String
)

data class GenrePill213(
    val id: String,
    val label: String,
    val genreId: String,
    val subGenres: List<String>
)

data class Platform213(
    val id: String,
    val label: String,
    val short: String,
    val desc: String
)

data class PromoMethod213(
    val id: String,
    val label: String,
    val desc: String,
    val cost: Long,
    val streamBoostPct: Int,
    val hypeGain: Int
)

object StudioData {
    val COVER_PALETTES = listOf(
        "#7C3AED", "#EC4899", "#0EA5E9", "#10B981", "#F59E0B",
        "#EF4444", "#6366F1", "#14B8A6", "#F97316", "#334155"
    )

    val GENRE_PILLS = listOf(
        GenrePill213("pop", "Pop", "pop", listOf("Pop-dance", "Electro-pop", "Indie pop", "Synth-pop", "Hyperpop")),
        GenrePill213("hiphop", "Hip-Hop", "hiphop", listOf("Boom-bap", "Rap français", "Cloud rap", "Drill", "Conscious")),
        GenrePill213("rock", "Rock", "indie", listOf("Pop-rock", "Rock alternatif", "Indie rock", "Post-punk", "Garage")),
        GenrePill213("rnb", "R&B", "rnb", listOf("R&B alternatif", "Neo-soul", "Slow jam", "R&B urbain", "Trap-soul")),
        GenrePill213("reggae", "Reggae", "afrobeat", listOf("Dancehall", "Roots", "Dub", "Shatta", "Reggae fusion")),
        GenrePill213("gospel", "Gospel", "soul", listOf("Gospel urbain", "Chorale moderne", "Soul spirituelle", "Acoustic gospel")),
        GenrePill213("country", "Country", "indie", listOf("Country pop", "Folk moderne", "Americana", "Acoustic country")),
        GenrePill213("electronique", "Électronique", "electro", listOf("House", "Techno", "French touch", "Drum & Bass", "Deep house")),
        GenrePill213("jazz", "Jazz", "soul", listOf("Nu-jazz", "Lo-fi jazz", "Jazz fusion", "Smooth jazz", "Bossa")),
        GenrePill213("latin", "Latin", "latin", listOf("Reggaeton", "Latin pop", "Bachata", "Salsa moderne", "Dembow")),
        GenrePill213("kpop", "K-Pop", "pop", listOf("K-Pop dance", "K-R&B", "K-Hip-Hop", "Ballade K-Pop")),
        GenrePill213("afrobeats", "Afrobeats", "afrobeat", listOf("Amapiano", "Afro-pop", "Afro-fusion", "Afro-trap", "Alté")),
        GenrePill213("trap", "Trap", "trap", listOf("Melodic trap", "Drill", "Dark trap", "Rage", "Plugg")),
        GenrePill213("blues", "Blues", "soul", listOf("Blues moderne", "Soul-blues", "Blues rock", "Delta acoustique"))
    )

    val THEMES = listOf(
        "Amour", "Rupture", "Richesse", "Succès", "Ambition",
        "Liberté", "Nuit urbaine", "Résilience", "Fête", "Nostalgie",
        "Révolte", "Famille", "Rêves", "Solitude", "Ego-trip"
    )

    val DURATION_PRESETS_SEC = listOf(135, 165, 185, 215, 245, 276, 296, 330)

    val PLATFORMS = listOf(
        Platform213("alltify", "Alltify", "AT", "Streaming leader mondial"),
        Platform213("allmusic", "AllMusic", "AM", "Streaming Hi-Fi & éditorial"),
        Platform213("allcloud", "AllCloud", "AC", "Communauté & découvertes"),
        Platform213("allradio", "AllRadio", "AR", "Diffusion radio & playlists"),
        Platform213("alltub", "AllTub", "TB", "Audio & vidéo HD")
    )

    val PROMO_METHODS = listOf(
        PromoMethod213("social", "Réseaux sociaux", "AllGram, AllTok et AllX", 350L, 18, 4),
        PromoMethod213("ads", "Campagne publicitaire", "Visibilité payante ciblée", 900L, 32, 6),
        PromoMethod213("interviews", "Interviews médiatiques", "Presse et médias spécialisés", 620L, 24, 5),
        PromoMethod213("radio", "Promotion radio", "Rotation sur AllRadio", 1100L, 36, 7),
        PromoMethod213("clips", "Clips musicaux", "Mise en avant vidéo HD", 1800L, 48, 10),
        PromoMethod213("billboards", "Affichage publicitaire", "Affiches et panneaux urbains", 2400L, 54, 12)
    )

    val RANDOM_SINGLE_TITLES = listOf(
        "Minuit Doré", "Sans Détour", "Ciel Liquide", "Écho Sauvage", "Nuit Claire",
        "Ombre & Cristal", "Faux Départ", "Ligne 13", "Velours Noir", "Ondes Bleues",
        "Welcome back", "Money", "Solstice", "Altitude", "Mirage", "Dernier Train",
        "Lune Haute", "Feu Froid", "Brume d’Or", "Vitesse Max", "Horizon", "Aube Cobalt"
    )

    val SERVICE_TIERS = listOf(
        ServiceTierItem("standard", "Standard", 140L, 110L, 5, 5, "Équilibre propre et conforme aux plateformes."),
        ServiceTierItem("professionnel", "Professionnel", 420L, 340L, 12, 11, "Dynamique précise, voix avant et clarté radio."),
        ServiceTierItem("premium", "Premium", 1150L, 890L, 20, 18, "Finition analogique, stéréo large et mastering Dolby.")
    )

    val STUDIOS = listOf(
        StudioCatalogItem("home", "Home Studio", "Carte son compacte & cabine traitée", 1, 2, 0L, 0L, 14, 0, 48, 0L, true, listOf("Interface audio USB", "Micro dynamique")),
        StudioCatalogItem("indie", "Studio Bastille", "Ingénieur son & préamplis à lampes", 2, 4, 420L, 6500L, 12, 12, 68, 300L, false, listOf("Cabine voix isolée", "Préamplis lampes", "Monitoring 2 voies")),
        StudioCatalogItem("pro", "Studio Grande Armée", "Console analogique 48 pistes & live room", 3, 8, 1350L, 24000L, 10, 24, 85, 8000L, false, listOf("Console SSL", "Live Room acoustique", "Compresseurs rack")),
        StudioCatalogItem("prestige", "Domaine Miraval", "Résidence complète & Mastering Dolby Atmos", 4, 14, 3400L, 72000L, 9, 34, 96, 80000L, false, listOf("Salle Dolby Atmos 7.1.4", "Micros vintage", "Résidence artistique"))
    )

    val EQUIPMENT_UPGRADES = listOf(
        EquipmentUpgradeItem("eq_mic_tube", "Micro condensateur à lampe", 480L, 4, 0, 1, "Prises vocales plus riches et chaleureuses."),
        EquipmentUpgradeItem("eq_acoustic", "Traitement acoustique pro", 720L, 5, 3, 1, "Moins de réverbérations parasites, meilleures prises."),
        EquipmentUpgradeItem("eq_preamp", "Chaîne préamplis analogiques", 1150L, 6, 0, 1, "Grain analogique immédiat et moins de retouches."),
        EquipmentUpgradeItem("eq_monitors", "Moniteurs référence 3 voies", 1650L, 6, 5, 2, "Écoute chirurgicale pour le mixage."),
        EquipmentUpgradeItem("eq_synth_rack", "Rack synthétiseurs analogiques", 2400L, 7, 4, 2, "Textures originales sans location externe."),
        EquipmentUpgradeItem("eq_automation", "Console hybride & automation", 3900L, 8, 8, 3, "Accélère les sessions et baisse les coûts."),
        EquipmentUpgradeItem("eq_atmos_array", "Système immersif Dolby Atmos", 7500L, 10, 6, 3, "Standard mondial streaming haute résolution."),
        EquipmentUpgradeItem("eq_master_suite", "Suite mastering dédiée", 11000L, 11, 10, 4, "Finition prête pour les classements mondiaux.")
    )

    val PRODUCERS = listOf(
        ProducerCatalogItem("prod_nino_b", "Nino Beaulieu", "Beatmaker émergent · Lyon", "debutant", listOf("urban", "trap", "hiphop"), 28, 58, 44, 22, 180L, mapOf("pop" to 46, "hiphop" to 62, "rnb" to 44, "afrobeat" to 48, "electro" to 40, "trap" to 66, "soul" to 36, "indie" to 34, "latin" to 42)),
        ProducerCatalogItem("prod_clara_v", "Clara Vermeulen", "Productrice Pop & Indé · Lille", "debutant", listOf("pop", "indie"), 32, 62, 48, 25, 210L, mapOf("pop" to 67, "hiphop" to 36, "rnb" to 50, "afrobeat" to 38, "electro" to 52, "trap" to 30, "soul" to 48, "indie" to 68, "latin" to 40)),
        ProducerCatalogItem("prod_yanis_k", "Yanis Khoury", "Architecte R&B & Soul · Marseille", "independant", listOf("rnb", "soul"), 54, 72, 63, 46, 460L, mapOf("pop" to 58, "hiphop" to 54, "rnb" to 82, "afrobeat" to 56, "electro" to 44, "trap" to 42, "soul" to 80, "indie" to 41, "latin" to 50)),
        ProducerCatalogItem("prod_tessa_m", "Tessa Moreau", "Sound Designer Électro · Bruxelles", "independant", listOf("electro", "pop"), 52, 76, 69, 48, 510L, mapOf("pop" to 72, "hiphop" to 40, "rnb" to 48, "afrobeat" to 46, "electro" to 84, "trap" to 44, "soul" to 42, "indie" to 58, "latin" to 54)),
        ProducerCatalogItem("prod_koffi_a", "Koffi Adjei", "Arrangeur Afrobeat & Latin · Abidjan", "independant", listOf("afrobeat", "latin"), 58, 78, 65, 52, 540L, mapOf("pop" to 62, "hiphop" to 52, "rnb" to 62, "afrobeat" to 86, "electro" to 52, "trap" to 54, "soul" to 58, "indie" to 38, "latin" to 82)),
        ProducerCatalogItem("prod_julien_r", "Julien Roche", "Producteur Rock / Indé · Bordeaux", "professionnel", listOf("indie", "soul"), 72, 76, 80, 64, 890L, mapOf("pop" to 68, "hiphop" to 40, "rnb" to 56, "afrobeat" to 44, "electro" to 58, "trap" to 32, "soul" to 76, "indie" to 89, "latin" to 42)),
        ProducerCatalogItem("prod_samir_d", "Samir Darwich", "Producteur Rap & Trap · Paris 19e", "professionnel", listOf("urban", "trap", "hiphop"), 75, 80, 82, 68, 980L, mapOf("pop" to 58, "hiphop" to 86, "rnb" to 66, "afrobeat" to 62, "electro" to 50, "trap" to 91, "soul" to 54, "indie" to 40, "latin" to 58)),
        ProducerCatalogItem("prod_elena_s", "Elena Soler", "Directrice Pop & Latin · Madrid", "professionnel", listOf("pop", "latin", "afrobeat"), 70, 83, 79, 66, 940L, mapOf("pop" to 88, "hiphop" to 48, "rnb" to 70, "afrobeat" to 79, "electro" to 68, "trap" to 46, "soul" to 64, "indie" to 52, "latin" to 90)),
        ProducerCatalogItem("prod_marcus_t", "Marcus Toussaint", "Multi-Platine R&B · Montréal", "repute", listOf("rnb", "soul", "pop"), 86, 88, 89, 82, 1950L, mapOf("pop" to 84, "hiphop" to 72, "rnb" to 94, "afrobeat" to 68, "electro" to 62, "trap" to 60, "soul" to 92, "indie" to 58, "latin" to 64)),
        ProducerCatalogItem("prod_viktor_l", "Viktor Lindholm", "Architecte Électro & Pop · Stockholm", "repute", listOf("electro", "pop", "indie"), 88, 90, 92, 84, 2150L, mapOf("pop" to 93, "hiphop" to 52, "rnb" to 66, "afrobeat" to 60, "electro" to 95, "trap" to 52, "soul" to 62, "indie" to 82, "latin" to 66)),
        ProducerCatalogItem("prod_dre_m", "Andréa « A-Wave » M.", "Légende Urbaine · Paris / Atlanta", "elite", listOf("urban", "trap", "hiphop", "afrobeat"), 95, 94, 95, 94, 4200L, mapOf("pop" to 80, "hiphop" to 95, "rnb" to 84, "afrobeat" to 88, "electro" to 72, "trap" to 96, "soul" to 78, "indie" to 56, "latin" to 76)),
        ProducerCatalogItem("prod_helene_c", "Hélène Castelli", "Maestro Pop & Soul · Londres", "elite", listOf("pop", "soul", "rnb", "indie"), 96, 96, 96, 96, 4600L, mapOf("pop" to 98, "hiphop" to 66, "rnb" to 94, "afrobeat" to 72, "electro" to 84, "trap" to 58, "soul" to 97, "indie" to 90, "latin" to 74))
    )

    fun formatDurationMMSS(totalSec: Int): String {
        val clamped = totalSec.coerceIn(60, 659)
        val m = clamped / 60
        val s = clamped % 60
        return "%d:%02d".format(m, s)
    }

    fun getGenrePill(idOrLabel: String): GenrePill213 {
        val needle = idOrLabel.lowercase()
        return GENRE_PILLS.firstOrNull {
            it.id == needle || it.label.lowercase() == needle || it.genreId == needle
        } ?: GENRE_PILLS.first()
    }

    fun getProducer(id: String): ProducerCatalogItem =
        PRODUCERS.firstOrNull { it.id == id } ?: PRODUCERS.first()

    fun getStudio(id: String): StudioCatalogItem =
        STUDIOS.firstOrNull { it.id == id } ?: STUDIOS.first()

    fun getServiceTier(id: String): ServiceTierItem =
        SERVICE_TIERS.firstOrNull { it.id == id } ?: SERVICE_TIERS.first()

    fun computeDurationCostMultiplier(totalSec: Int): Double {
        val sec = totalSec.coerceIn(60, 659)
        val ratio = sec / 180.0
        return (0.75 + ratio * 0.28).coerceIn(0.82, 1.9)
    }

    fun computeQualityPreview(
        vocals: Int,
        writing: Int,
        production: Int,
        inspiration: Int,
        genreId: String,
        producerId: String,
        studioId: String,
        ownedEquipmentIds: Set<String>,
        mixTierId: String = "standard",
        masterTierId: String = "standard",
        isCollab: Boolean = false,
        agencyQualityBonus: Int = 0
    ): Int {
        val producer = getProducer(producerId)
        val studio = getStudio(studioId)
        val mix = getServiceTier(mixTierId)
        val master = getServiceTier(masterTierId)
        val genreFit = producer.genreRatings[genreId] ?: 60
        val equipBonus = EQUIPMENT_UPGRADES
            .filter { it.id in ownedEquipmentIds }
            .sumOf { it.qualityBonus }
            .coerceAtMost(24)

        val base = (vocals * 0.24) + (writing * 0.22) + (production * 0.20) +
            (inspiration * 0.14) + (genreFit * 0.20)
        val total = base + (studio.qualityBonus * 0.45) + (equipBonus * 0.35) +
            (mix.mixBonus * 0.35) + (master.masterBonus * 0.35) +
            (if (isCollab) 5.0 else 0.0) +
            agencyQualityBonus
        return total.roundToInt().coerceIn(32, 99)
    }
}

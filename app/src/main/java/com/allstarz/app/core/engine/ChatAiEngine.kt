package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog

/**
 * LOT 5 Native Contextual Chat AI Engine ported from `starz-chat-ai.js`.
 * Generates archetype-aware, career-grounded replies referencing real artist metrics,
 * latest single, active AllDrama crises, cash, and fans — 100% offline/local.
 */
object ChatAiEngine {
    fun getSmartSuggestions(archetype: String, state: AllStarzGameState): List<String> {
        val hasSong = state.songs.isNotEmpty()
        val hasDrama = state.dramaEngine.activeMajor != null
        val list = mutableListOf<String>()
        if (hasDrama) list += "On gère comment le bad buzz ?"
        when (archetype.lowercase()) {
            "manager" -> {
                list += "Analyse ma carrière actuelle"
                list += if (hasSong) "Stratégie promo pour mon single ?" else "Quel budget pour mon 1er titre ?"
                list += "Idée pour la prochaine tournée"
            }
            "producer", "collab" -> {
                list += "Dispo pour une session studio ?"
                list += "Quel style cartonne en ce moment ?"
                list += "On prépare un feat ?"
            }
            "label", "ar" -> {
                list += "Mon profil vous intéresse ?"
                list += "Quels objectifs pour signer ?"
                list += "Parlons de mes streams"
            }
            "press", "media" -> {
                list += "Intéressé par une interview ?"
                list += "Mon dernier son sort bientôt"
            }
            else -> {
                list += "Salut ! Tu fais quoi ?"
                list += "Tu as écouté mon dernier titre ?"
                list += "On se capte aux AllAwards ?"
            }
        }
        return list.take(3)
    }

    fun buildContextualReply(
        contactName: String,
        archetype: String,
        userText: String,
        state: AllStarzGameState
    ): Pair<String, Int> {
        val msg = userText.lowercase()
        val artist = state.artist
        val latestSong = state.songs.firstOrNull()
        val cashTxt = Lot1Catalog.formatCurrencyEuro(artist.cash)
        val fansTxt = Lot1Catalog.formatCompactNumber(artist.fans)
        val activeDrama = state.dramaEngine.activeMajor

        if (activeDrama != null && (msg.contains("buzz") || msg.contains("drama") || msg.contains("crise") || msg.contains("bad"))) {
            return "Sur ${activeDrama.hashtag} (buzz ${activeDrama.buzzMeter}/100), reste calme et factuel. Publie un communiqué officiel posé depuis la modale AllDrama pour rassurer tes $fansTxt fans et protéger tes contrats." to 4
        }

        if (msg.contains("studio") || msg.contains("session") || msg.contains("beat") || msg.contains("feat")) {
            val qual = latestSong?.quality ?: 60
            return "Carrément chaud ! Ton dernier niveau de prod ($qual/100) montre une vraie progression. Avec $cashTxt en trésorerie, on peut caler une session propre dès cette semaine." to 5
        }

        if (msg.contains("tourn") || msg.contains("concert") || msg.contains("scène") || msg.contains("scene")) {
            return "Vu tes $fansTxt fans et ${artist.concertsPlayed} concerts joués, passe par AllTicket pour viser une salle à ~85% de remplissage et n'oublie pas d'optimiser ta scène dans AllStage." to 4
        }

        if (msg.contains("sign") || msg.contains("label") || msg.contains("contrat") || msg.contains("deal")) {
            return "Ton profil (${artist.fame}/100 de notoriété, $fansTxt fans) attire déjà l'attention. Continue d'empiler les sorties dans AllCharts et checke AllDeals et Starz Brands pour les offres." to 3
        }

        if (msg.contains("analyse") || msg.contains("bilan") || msg.contains("stratég") || msg.contains("strateg")) {
            val tip = when {
                state.songs.isEmpty() -> "Priorité n°1 : va dans le Studio enregistrer et publier ton premier single."
                artist.energy < 40 -> "Attention à ta jauge de Vie (${artist.energy}%). Un repos te relancera vite."
                artist.hype < 35 -> "Lance une campagne promo ou un challenge AllTok pour relancer la hype."
                else -> "Tu es dans une super dynamique (${artist.hype}% de hype). Capitalise avec un album ou un show AllTicket !"
            }
            return "Point rapide pour ${artist.stageName} : $fansTxt fans, ${Lot1Catalog.formatCompactNumber(artist.totalStreams)} streams, $cashTxt cash. $tip" to 4
        }

        if (msg.contains("interview") || msg.contains("presse") || msg.contains("radio")) {
            return "Bonne idée ! Envoie ton meilleur titre sur AllRadio (Star FM, Urban Wave...) et garde ta réputation (${artist.reputation}/100) au vert pour maximiser les rotations." to 3
        }

        val reply = when (archetype.lowercase()) {
            "manager" -> "Bien reçu ${artist.stageName}. Je garde un œil sur tes $fansTxt fans et ta trésorerie ($cashTxt). Tu veux avancer sur le Studio, une promo ou une date AllTicket ?"
            "producer", "collab" -> "Stylé ! Dis-moi quand tu veux tester une nouvelle topline ensemble. Ton son ${latestSong?.title ?: "en préparation"} va bien tourner si on pousse le mix."
            "label", "ar" -> "On suit tes chiffres de près chez nous. Publie régulier sur Alltify et AllTok et reviens nous montrer tes pics d'écoutes."
            else -> "Merci pour ton message ! $contactName valide grave ce que tu fais en ce moment avec ${artist.stageName} ($fansTxt fans). On reste connectés !"
        }
        return reply to 2
    }

    /**
     * Deterministic career advisor for AllGPT (zero external API keys required).
     */
    fun buildAllGptAnswer(prompt: String, state: AllStarzGameState): String {
        val a = state.artist
        val bestSong = state.songs.maxByOrNull { it.totalStreams }
        val p = prompt.lowercase()
        return buildString {
            appendLine("📊 **Analyse AllGPT · ${a.stageName}**")
            appendLine("• Cash : ${Lot1Catalog.formatCurrencyEuro(a.cash)} | Fans : ${Lot1Catalog.formatCompactNumber(a.fans)}")
            appendLine("• Streams totaux : ${Lot1Catalog.formatCompactNumber(a.totalStreams)} | Hype : ${a.hype}% | Rép. : ${a.reputation}%")
            if (bestSong != null) {
                appendLine("• Meilleur titre : **${bestSong.title}** (${bestSong.quality}/100 · ${Lot1Catalog.formatCompactNumber(bestSong.totalStreams)} streams)")
            }
            appendLine()
            when {
                p.contains("argent") || p.contains("cash") || p.contains("riche") || p.contains("revenu") ->
                    appendLine("Conseil : cumule concerts AllTicket à fort taux de remplissage, contrats **Starz Brands** et **AllDeals** tout en conservant tes masters.")
                p.contains("top") || p.contains("chart") || p.contains("stream") || p.contains("hit") ->
                    appendLine("Conseil : combine qualité studio >80 (Mix Pro + bon producteur), un clip vidéo, une rotation **AllRadio** et un challenge **AllTok**.")
                p.contains("drama") || p.contains("buzz") ->
                    appendLine(if (state.dramaEngine.activeMajor != null) "Une crise est active : ouvre **AllDrama** et publie un communiqué mesuré." else "Aucune crise active. Maintiens ta réputation au-dessus de 65% pour attirer les marques de luxe.")
                else ->
                    appendLine("Plan immédiat : 1) Sors un single ou album au Studio, 2) Pitch le sur **AllRadio** & **Alltify**, 3) Joue un show sur **AllTicket**.")
            }
        }.trim()
    }
}

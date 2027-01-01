package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AgencyCandidateRecord
import com.allstarz.app.core.model.AgencyStaffMemberRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.MerchDropRecord
import com.allstarz.app.core.model.OwnedLuxuryAssetRecord
import com.allstarz.app.core.model.StreamNewsRecord
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Unified Native Engine for AllFeat helpers, StarzMerch, StarzLuxe, and StarzAgency.
 * Connects strictly to GlobalSimulationEngine, EmpireEngine (AllFinance), StudioEngine,
 * DramaEngine, and TourAndStageEngine with zero duplicate financial records.
 */
object CareerEcosystemEngine {
    data class ActionResult(
        val state: AllStarzGameState,
        val message: String,
        val success: Boolean = true
    )

    // ------------------------------------------------------------------------
    // STARZMERCH
    // ------------------------------------------------------------------------

    data class MerchItemSpec(
        val id: String,
        val label: String,
        val baseUnitCost: Long,
        val defaultPrice: Long,
        val minPrice: Long,
        val maxPrice: Long,
        val baseStock: Int,
        val demandWeight: Double
    )

    data class MerchQualitySpec(
        val id: String,
        val label: String,
        val costMultiplier: Double,
        val demandMultiplier: Double,
        val satisfactionBonus: Int
    )

    data class MerchEstimate(
        val unitCost: Long,
        val initialStock: Int,
        val upfrontCost: Long,
        val unitMargin: Long,
        val estimatedWeeklyUnits: Int,
        val satisfactionPreview: Int
    )

    val MERCH_ITEM_SPECS = listOf(
        MerchItemSpec("T-shirt Tour", "T-shirt Tour", 12L, 35L, 20L, 75L, 320, 1.18),
        MerchItemSpec("Hoodie Collector", "Hoodie Collector", 26L, 72L, 45L, 145L, 220, 0.96),
        MerchItemSpec("Casquette", "Casquette", 9L, 28L, 15L, 55L, 360, 1.10),
        MerchItemSpec("Vinyle Édition Limitée", "Vinyle Édition Limitée", 16L, 42L, 25L, 95L, 260, 1.02),
        MerchItemSpec("Coffret Deluxe", "Coffret Deluxe", 42L, 115L, 70L, 240L, 140, 0.72)
    )

    val MERCH_QUALITY_SPECS = listOf(
        MerchQualitySpec("Standard", "Standard", 1.0, 1.0, 0),
        MerchQualitySpec("Premium", "Premium", 1.45, 1.16, 10),
        MerchQualitySpec("Luxe", "Luxe", 2.05, 1.28, 19)
    )

    fun estimateMerchDrop(
        state: AllStarzGameState,
        itemType: String,
        qualityTier: String,
        unitPrice: Long,
        hasLinkedTour: Boolean = false
    ): MerchEstimate {
        val item = MERCH_ITEM_SPECS.firstOrNull { it.id == itemType || it.label == itemType }
            ?: MERCH_ITEM_SPECS.first()
        val quality = MERCH_QUALITY_SPECS.firstOrNull { it.id == qualityTier }
            ?: MERCH_QUALITY_SPECS.first()

        val unitCost = max(4L, (item.baseUnitCost * quality.costMultiplier).roundToLong())
        val scaleFans = (state.artist.fans / 40L).toInt().coerceIn(0, 600)
        val initialStock = (item.baseStock + scaleFans).coerceIn(120, 1200)
        val upfrontCost = unitCost * initialStock.toLong()
        val unitMargin = unitPrice - unitCost

        val priceRatio = item.defaultPrice.toDouble() / max(10L, unitPrice).toDouble()
        val priceElasticity = priceRatio.coerceIn(0.35, 1.55)
        val loyalPool = (state.globalSimulation.playerFanSegments.loyalFans +
            state.globalSimulation.playerFanSegments.superfans).coerceAtLeast(state.artist.fans / 5L)
        val fanDemand = 18.0 + (loyalPool * 0.045) + (state.artist.hype * 0.72)
        val tourMult = if (hasLinkedTour) 1.25 else 1.0
        val estimatedWeekly = (fanDemand * item.demandWeight * quality.demandMultiplier * priceElasticity * tourMult)
            .roundToInt()
            .coerceIn(6, initialStock)

        val priceFairnessPenalty = if (unitPrice > item.defaultPrice * 1.45) -14 else if (unitPrice <= item.defaultPrice) 6 else 0
        val satisfaction = (72 + quality.satisfactionBonus + priceFairnessPenalty).coerceIn(40, 99)

        return MerchEstimate(
            unitCost = unitCost,
            initialStock = initialStock,
            upfrontCost = upfrontCost,
            unitMargin = unitMargin,
            estimatedWeeklyUnits = estimatedWeekly,
            satisfactionPreview = satisfaction
        )
    }

    fun computeMerchLoyaltyIndex(state: AllStarzGameState): Int {
        val loyalty = state.globalSimulation.playerPopularity.fanLoyalty
        val avgSat = if (state.merchDrops.isEmpty()) 76 else {
            state.merchDrops.map { it.satisfactionScore }.average().roundToInt()
        }
        return ((loyalty * 0.55) + (avgSat * 0.45)).roundToInt().coerceIn(15, 99)
    }

    fun launchMerchDrop(
        state: AllStarzGameState,
        itemType: String,
        linkedProjectId: String,
        linkedProjectTitle: String,
        qualityTier: String,
        unitPrice: Long
    ): ActionResult {
        val cleanTitle = linkedProjectTitle.trim().ifBlank { "Collection Signature" }
        val hasTour = state.tours.any { it.id == linkedProjectId && it.status == "active" }
        val est = estimateMerchDrop(state, itemType, qualityTier, unitPrice, hasTour)
        if (state.artist.cash < est.upfrontCost) {
            return ActionResult(
                state,
                "Budget insuffisant (${est.upfrontCost} € requis pour produire le drop).",
                false
            )
        }
        val drop = MerchDropRecord(
            id = "mch_${UUID.randomUUID().toString().take(8)}",
            itemType = itemType,
            linkedProjectId = linkedProjectId,
            linkedProjectTitle = cleanTitle,
            qualityTier = qualityTier,
            unitPrice = unitPrice,
            unitCost = est.unitCost,
            initialStock = est.initialStock,
            remainingStock = est.initialStock,
            unitsSoldTotal = 0,
            unitsSoldLastPeriod = 0,
            totalRevenue = 0L,
            satisfactionScore = est.satisfactionPreview,
            status = "En stock",
            createdDay = state.artist.dayOffset
        )
        var next = EmpireEngine.addFinanceEntry(
            state,
            "Production StarzMerch : $itemType ($qualityTier)",
            "merch",
            -est.upfrontCost
        )
        next = next.copy(
            merchDrops = listOf(drop) + next.merchDrops,
            artist = next.artist.copy(hype = (next.artist.hype + 3).coerceIn(0, 100)),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "mch_news_${System.currentTimeMillis()}",
                    title = "Drop StarzMerch : $itemType",
                    detail = "$cleanTitle · ${est.initialStock} unités ($qualityTier)",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "merch",
                    deltaText = "-${est.upfrontCost} €"
                )
            ) + next.streamNews).take(40)
        )
        return ActionResult(next, "Drop « $itemType » lancé (${est.initialStock} unités en stock) !")
    }

    fun processWeeklyMerchSales(state: AllStarzGameState): AllStarzGameState {
        val week = state.artist.weeksActive.coerceAtLeast(1)
        if (state.lastMerchSalesWeek >= week) return state

        val activeDrops = state.merchDrops.filter { it.remainingStock > 0 }
        if (activeDrops.isEmpty()) {
            return state.copy(lastMerchSalesWeek = week)
        }

        val rng = Random(week * 6131L + state.artist.dayOffset * 19L + 7L)
        val seg = state.globalSimulation.playerFanSegments
        val loyalPool = (seg.loyalFans + seg.superfans * 2L).coerceAtLeast(state.artist.fans / 4L)
        val loyaltyBoost = 0.85 + (state.globalSimulation.playerPopularity.fanLoyalty / 180.0)
        val hypeBoost = 0.82 + (state.artist.hype / 130.0)

        var periodUnits = 0
        var periodRevenue = 0L
        var newlySoldOutCount = 0

        val updatedDrops = state.merchDrops.map { drop ->
            if (drop.remainingStock <= 0) {
                return@map drop.copy(unitsSoldLastPeriod = 0, status = "Sold Out")
            }
            val itemSpec = MERCH_ITEM_SPECS.firstOrNull { it.id == drop.itemType || it.label == drop.itemType }
                ?: MERCH_ITEM_SPECS.first()
            val qualSpec = MERCH_QUALITY_SPECS.firstOrNull { it.id == drop.qualityTier }
                ?: MERCH_QUALITY_SPECS.first()

            val priceElasticity = (itemSpec.defaultPrice.toDouble() / max(10L, drop.unitPrice).toDouble())
                .coerceIn(0.32, 1.50)
            val tourLinkBonus = if (state.tours.any { it.id == drop.linkedProjectId && it.status == "active" }) 1.28 else 1.0
            val rawDemand = (12.0 + loyalPool * 0.038) *
                itemSpec.demandWeight *
                qualSpec.demandMultiplier *
                priceElasticity *
                loyaltyBoost *
                hypeBoost *
                tourLinkBonus *
                rng.nextDouble(0.84, 1.18)

            val soldNow = rawDemand.roundToInt().coerceIn(2, drop.remainingStock)
            val nextStock = (drop.remainingStock - soldNow).coerceAtLeast(0)
            val revNow = soldNow.toLong() * drop.unitPrice
            val ratioLeft = nextStock.toDouble() / max(1, drop.initialStock).toDouble()
            val nextStatus = when {
                nextStock == 0 -> {
                    newlySoldOutCount += 1
                    "Sold Out"
                }
                ratioLeft <= 0.25 -> "Presque épuisé"
                else -> "En stock"
            }
            periodUnits += soldNow
            periodRevenue += revNow

            drop.copy(
                remainingStock = nextStock,
                unitsSoldTotal = drop.unitsSoldTotal + soldNow,
                unitsSoldLastPeriod = soldNow,
                totalRevenue = drop.totalRevenue + revNow,
                status = nextStatus
            )
        }

        var next = state.copy(
            merchDrops = updatedDrops,
            merchTotalRevenue = state.merchTotalRevenue + periodRevenue,
            merchTotalUnitsSold = state.merchTotalUnitsSold + periodUnits,
            lastMerchSalesWeek = week
        )
        if (periodRevenue > 0L) {
            next = EmpireEngine.addFinanceEntry(
                next,
                "Ventes StarzMerch · $periodUnits art. (S$week)",
                "merch",
                periodRevenue
            )
        }
        if (newlySoldOutCount > 0) {
            next = next.copy(
                artist = next.artist.copy(hype = (next.artist.hype + 3).coerceIn(0, 100)),
                streamNews = (listOf(
                    StreamNewsRecord(
                        id = "mch_so_${week}_${System.currentTimeMillis()}",
                        title = "Collection StarzMerch Sold Out !",
                        detail = "$periodUnits articles écoulés cette semaine (+$periodRevenue €)",
                        dateLabel = "S$week",
                        category = "merch",
                        deltaText = "+$periodRevenue €"
                    )
                ) + next.streamNews).take(40)
            )
        }
        return next
    }

    // ------------------------------------------------------------------------
    // STARZLUXE
    // ------------------------------------------------------------------------

    data class LuxuryCatalogItem(
        val id: String,
        val category: String, // "real_estate" | "vehicle" | "watch_jet"
        val name: String,
        val subtitle: String,
        val purchasePrice: Long,
        val monthlyUpkeep: Long,
        val inspBonusMonthly: Int,
        val repBonus: Int,
        val vipUnlockTier: Int,
        val perkSummary: String
    )

    data class VipLuxuryBrandOffer(
        val id: String,
        val brandName: String,
        val title: String,
        val payout: Long,
        val requiredVipTier: Int,
        val perks: String
    )

    data class LifestyleSummary(
        val tierLabel: String,
        val vipLevel: Int,
        val totalAssetValue: Long,
        val monthlyUpkeep: Long,
        val monthlyInspBonus: Int,
        val totalRepBonus: Int
    )

    val LUXURY_CATALOG = listOf(
        // Immobilier
        LuxuryCatalogItem(
            id = "luxe_studio_prive",
            category = "real_estate",
            name = "Suite Studio Acoustique",
            subtitle = "Loft privé traité acoustiquement · 110 m²",
            purchasePrice = 24_000L,
            monthlyUpkeep = 360L,
            inspBonusMonthly = 4,
            repBonus = 4,
            vipUnlockTier = 1,
            perkSummary = "+4% Insp./mois · +4 Réputation"
        ),
        LuxuryCatalogItem(
            id = "luxe_loft_paris",
            category = "real_estate",
            name = "Loft Panoramique Saint-Germain",
            subtitle = "Vue sur la Seine · Terrasses & salle d'écoute",
            purchasePrice = 145_000L,
            monthlyUpkeep = 1_250L,
            inspBonusMonthly = 7,
            repBonus = 8,
            vipUnlockTier = 1,
            perkSummary = "+7% Insp./mois · +8 Réputation · Débloque VIP 1"
        ),
        LuxuryCatalogItem(
            id = "luxe_villa_miami",
            category = "real_estate",
            name = "Villa Sunset Miami",
            subtitle = "Piscine miroir, studio marin & suite invités",
            purchasePrice = 620_000L,
            monthlyUpkeep = 3_600L,
            inspBonusMonthly = 12,
            repBonus = 14,
            vipUnlockTier = 2,
            perkSummary = "+12% Insp./mois · +14 Réputation · Contrats VIP 2"
        ),
        LuxuryCatalogItem(
            id = "luxe_estate_la",
            category = "real_estate",
            name = "Domaine Beverly Hills",
            subtitle = "Palais contemporain · Studio Dolby & cinéma privé",
            purchasePrice = 2_450_000L,
            monthlyUpkeep = 9_200L,
            inspBonusMonthly = 18,
            repBonus = 22,
            vipUnlockTier = 3,
            perkSummary = "+18% Insp./mois · +22 Réputation · Contrats Icône"
        ),
        // Véhicules
        LuxuryCatalogItem(
            id = "luxe_berline",
            category = "vehicle",
            name = "Berline Executive Classe S",
            subtitle = "Chauffeur privé · Salon arrière blindé",
            purchasePrice = 48_000L,
            monthlyUpkeep = 420L,
            inspBonusMonthly = 2,
            repBonus = 3,
            vipUnlockTier = 1,
            perkSummary = "+2% Insp./mois · +3 Réputation"
        ),
        LuxuryCatalogItem(
            id = "luxe_coupe_gt",
            category = "vehicle",
            name = "Coupé GT V8 Biturbo",
            subtitle = "Finition carbone mat · Pack audio studio",
            purchasePrice = 165_000L,
            monthlyUpkeep = 1_100L,
            inspBonusMonthly = 5,
            repBonus = 7,
            vipUnlockTier = 2,
            perkSummary = "+5% Insp./mois · +7 Réputation · Prestige VIP"
        ),
        LuxuryCatalogItem(
            id = "luxe_hypercar",
            category = "vehicle",
            name = "Hypercar Carbone 1/50",
            subtitle = "Série collector mondiale · 1 100 ch",
            purchasePrice = 890_000L,
            monthlyUpkeep = 3_100L,
            inspBonusMonthly = 9,
            repBonus = 13,
            vipUnlockTier = 3,
            perkSummary = "+9% Insp./mois · +13 Réputation · Icône Luxe"
        ),
        // Montres & Jets
        LuxuryCatalogItem(
            id = "luxe_watch_chrono",
            category = "watch_jet",
            name = "Chronographe Tourbillon Or",
            subtitle = "Haute horlogerie suisse · Or rose 18 carats",
            purchasePrice = 36_000L,
            monthlyUpkeep = 110L,
            inspBonusMonthly = 2,
            repBonus = 4,
            vipUnlockTier = 1,
            perkSummary = "+2% Insp./mois · +4 Réputation"
        ),
        LuxuryCatalogItem(
            id = "luxe_watch_diamond",
            category = "watch_jet",
            name = "Serti Diamant Custom",
            subtitle = "Pièce unique taillée sur mesure",
            purchasePrice = 135_000L,
            monthlyUpkeep = 280L,
            inspBonusMonthly = 4,
            repBonus = 8,
            vipUnlockTier = 2,
            perkSummary = "+4% Insp./mois · +8 Réputation · Contrats VIP 2"
        ),
        LuxuryCatalogItem(
            id = "luxe_jet_gulf",
            category = "watch_jet",
            name = "Jet Privé Starz G650",
            subtitle = "Long-courrier mondial · Salon conférence & repos",
            purchasePrice = 3_800_000L,
            monthlyUpkeep = 15_500L,
            inspBonusMonthly = 15,
            repBonus = 20,
            vipUnlockTier = 3,
            perkSummary = "+15% Insp./mois · +20 Réputation · Prestige Milliardaire"
        )
    )

    val VIP_LUXURY_BRANDS = listOf(
        VipLuxuryBrandOffer(
            id = "vip_valmont",
            brandName = "Maison Valmont Couture",
            title = "Égérie Défilé Privé Paris",
            payout = 32_000L,
            requiredVipTier = 1,
            perks = "Statut Confortable requis · +4 Fame & +4 Réputation"
        ),
        VipLuxuryBrandOffer(
            id = "vip_kronos",
            brandName = "Kronos Genève",
            title = "Ambassadeur Haute Horlogerie",
            payout = 72_000L,
            requiredVipTier = 2,
            perks = "Statut VIP requis · +6 Fame & +6 Réputation"
        ),
        VipLuxuryBrandOffer(
            id = "vip_aero_monaco",
            brandName = "Monaco Yacht & Aviation",
            title = "Partenariat Global Icône",
            payout = 145_000L,
            requiredVipTier = 3,
            perks = "Statut Icône Milliardaire requis · +9 Fame & +8 Réputation"
        )
    )

    fun computeLifestyleStatus(state: AllStarzGameState): LifestyleSummary {
        val totalValue = state.ownedLuxuryAssets.sumOf { it.purchasePrice }
        val monthlyUpkeep = state.ownedLuxuryAssets.sumOf { it.monthlyUpkeep }
        val monthlyInsp = state.ownedLuxuryAssets.sumOf { it.inspBonusMonthly }.coerceAtMost(45)
        val totalRep = state.ownedLuxuryAssets.sumOf { it.repBonus }
        val maxUnlock = state.ownedLuxuryAssets.maxOfOrNull { it.vipUnlockTier } ?: 0

        val (tierLabel, vipLevel) = when {
            totalValue >= 2_000_000L || (maxUnlock >= 3 && state.artist.cash >= 1_000_000L) ->
                "Icône Milliardaire" to 3
            totalValue >= 450_000L || maxUnlock >= 2 ->
                "VIP" to 2
            totalValue >= 35_000L || state.ownedLuxuryAssets.isNotEmpty() ->
                "Confortable" to 1
            else ->
                "Modeste" to 0
        }
        return LifestyleSummary(
            tierLabel = tierLabel,
            vipLevel = vipLevel,
            totalAssetValue = totalValue,
            monthlyUpkeep = monthlyUpkeep,
            monthlyInspBonus = monthlyInsp,
            totalRepBonus = totalRep
        )
    }

    fun buyLuxuryAsset(state: AllStarzGameState, catalogId: String): ActionResult {
        val item = LUXURY_CATALOG.firstOrNull { it.id == catalogId }
            ?: return ActionResult(state, "Bien introuvable.", false)
        if (state.ownedLuxuryAssets.any { it.catalogId == catalogId }) {
            return ActionResult(state, "Tu possèdes déjà « ${item.name} ».", false)
        }
        if (state.artist.cash < item.purchasePrice) {
            return ActionResult(
                state,
                "Fonds insuffisants (${item.purchasePrice} € requis pour ${item.name}).",
                false
            )
        }
        val ownedId = "lux_${UUID.randomUUID().toString().take(8)}"
        val makePrimary = item.category == "real_estate" && state.primaryResidenceId.isBlank()
        val record = OwnedLuxuryAssetRecord(
            id = ownedId,
            catalogId = item.id,
            category = item.category,
            name = item.name,
            subtitle = item.subtitle,
            purchasePrice = item.purchasePrice,
            monthlyUpkeep = item.monthlyUpkeep,
            inspBonusMonthly = item.inspBonusMonthly,
            repBonus = item.repBonus,
            vipUnlockTier = item.vipUnlockTier,
            purchasedDay = state.artist.dayOffset,
            isPrimaryResidence = makePrimary
        )
        var next = EmpireEngine.addFinanceEntry(
            state,
            "Acquisition StarzLuxe : ${item.name}",
            "lifestyle",
            -item.purchasePrice
        )
        next = next.copy(
            ownedLuxuryAssets = listOf(record) + next.ownedLuxuryAssets,
            primaryResidenceId = if (makePrimary) ownedId else next.primaryResidenceId,
            artist = next.artist.copy(
                reputation = (next.artist.reputation + item.repBonus).coerceIn(0, 100),
                fame = (next.artist.fame + max(1, item.repBonus / 3)).coerceIn(0, 100),
                hype = (next.artist.hype + 3).coerceIn(0, 100)
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "lux_buy_${System.currentTimeMillis()}",
                    title = "StarzLuxe : ${item.name}",
                    detail = item.perkSummary,
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "lifestyle",
                    deltaText = "-${item.purchasePrice} €"
                )
            ) + next.streamNews).take(40)
        )
        return ActionResult(next, "« ${item.name} » acquis (+${item.repBonus} Réputation) !")
    }

    fun sellLuxuryAsset(state: AllStarzGameState, ownedId: String): ActionResult {
        val owned = state.ownedLuxuryAssets.firstOrNull { it.id == ownedId }
            ?: return ActionResult(state, "Bien introuvable dans ton patrimoine.", false)
        val resaleValue = (owned.purchasePrice * 0.75).roundToLong().coerceAtLeast(1000L)
        val remaining = state.ownedLuxuryAssets.filterNot { it.id == ownedId }
        val nextPrimary = if (state.primaryResidenceId == ownedId) {
            remaining.firstOrNull { it.category == "real_estate" }?.id ?: ""
        } else {
            state.primaryResidenceId
        }
        val finalAssets = remaining.map { it.copy(isPrimaryResidence = it.id == nextPrimary) }
        var next = EmpireEngine.addFinanceEntry(
            state,
            "Revente StarzLuxe : ${owned.name}",
            "lifestyle",
            resaleValue
        )
        next = next.copy(
            ownedLuxuryAssets = finalAssets,
            primaryResidenceId = nextPrimary,
            artist = next.artist.copy(
                reputation = (next.artist.reputation - max(1, owned.repBonus / 2)).coerceIn(0, 100)
            )
        )
        return ActionResult(next, "« ${owned.name} » revendu (+$resaleValue €) !")
    }

    fun setPrimaryResidence(state: AllStarzGameState, ownedId: String): ActionResult {
        val target = state.ownedLuxuryAssets.firstOrNull { it.id == ownedId && it.category == "real_estate" }
            ?: return ActionResult(state, "Résidence invalide.", false)
        val updated = state.ownedLuxuryAssets.map {
            it.copy(isPrimaryResidence = it.id == ownedId)
        }
        val next = state.copy(
            ownedLuxuryAssets = updated,
            primaryResidenceId = ownedId
        )
        return ActionResult(next, "Résidence principale définie : ${target.name}")
    }

    fun signVipLuxuryBrand(state: AllStarzGameState, vipId: String): ActionResult {
        val offer = VIP_LUXURY_BRANDS.firstOrNull { it.id == vipId }
            ?: return ActionResult(state, "Partenariat introuvable.", false)
        if (vipId in state.signedBrandIds) {
            return ActionResult(state, "Contrat ${offer.brandName} déjà signé !", false)
        }
        val status = computeLifestyleStatus(state)
        if (status.vipLevel < offer.requiredVipTier) {
            return ActionResult(
                state,
                "Niveau StarzLuxe insuffisant (Tier VIP ${offer.requiredVipTier} requis).",
                false
            )
        }
        val dealMult = getAgencyDealMult(state)
        val finalPayout = (offer.payout * dealMult).roundToLong()
        var next = EmpireEngine.addFinanceEntry(
            state,
            "Contrat VIP Luxe : ${offer.brandName}",
            "brand",
            finalPayout
        )
        next = next.copy(
            signedBrandIds = next.signedBrandIds + vipId,
            artist = next.artist.copy(
                fame = (next.artist.fame + 4 + offer.requiredVipTier).coerceIn(0, 100),
                reputation = (next.artist.reputation + 3 + offer.requiredVipTier).coerceIn(0, 100),
                hype = (next.artist.hype + 5).coerceIn(0, 100)
            )
        )
        return ActionResult(next, "Contrat VIP ${offer.brandName} signé (+$finalPayout €) !")
    }

    // ------------------------------------------------------------------------
    // STARZAGENCY
    // ------------------------------------------------------------------------

    data class AgencyRoleSpec(
        val id: String,
        val title: String,
        val shortTitle: String,
        val icon: String,
        val impactLabel: String
    )

    val AGENCY_ROLES = listOf(
        AgencyRoleSpec(
            id = "manager",
            title = "Manager de Carrière",
            shortTitle = "Manager",
            icon = "briefcase",
            impactLabel = "Augmente les cachets AllDeals & Starz Brands (jusqu'à +25%)"
        ),
        AgencyRoleSpec(
            id = "executive_producer",
            title = "Producteur Exécutif",
            shortTitle = "Prod. Exécutif",
            icon = "sliders",
            impactLabel = "Booste la Qualité Artistique des singles enregistrés au Studio"
        ),
        AgencyRoleSpec(
            id = "press_attache",
            title = "Attaché de Presse",
            shortTitle = "Attaché Presse",
            icon = "megaphone",
            impactLabel = "Amplifie AllPress/Hype & protège des bad buzz dans AllDrama"
        ),
        AgencyRoleSpec(
            id = "tour_agent",
            title = "Agent de Tournée",
            shortTitle = "Agent Tournée",
            icon = "ticket",
            impactLabel = "Augmente le remplissage des salles AllTicket & réduit les coûts"
        )
    )

    fun ensureCandidatesPopulated(state: AllStarzGameState): AllStarzGameState {
        if (state.agencyCandidates.isNotEmpty()) return state
        return state.copy(agencyCandidates = generateAgencyCandidates(state.artist.dayOffset + 1))
    }

    fun generateAgencyCandidates(seed: Int = 1): List<AgencyCandidateRecord> {
        val rng = Random(seed * 4999L + System.currentTimeMillis() % 997L)
        val firstNames = listOf(
            "Camille", "Théo", "Inès", "Kylian", "Salomé", "Raphaël", "Léna",
            "Malo", "Yasmine", "Soren", "Noé", "Clara", "Bastien", "Nadia", "Éden", "Hugo"
        )
        val lastNames = listOf(
            "Vasseur", "Morel", "Delacroix", "Benali", "Keller", "Rivière",
            "Laurent", "Serrano", "Bouchard", "Carvalho", "Mendes", "Fabre"
        )
        val specialtiesByRole = mapOf(
            "manager" to listOf("Négociation Majeure", "Contrats Marques & Sync", "Stratégie 360°"),
            "executive_producer" to listOf("Direction Vocale & Mix", "Sound Design Premium", "Hits Mainstream"),
            "press_attache" to listOf("Relations Médias & TV", "Gestion de Crise AllDrama", "Couverture AllPress"),
            "tour_agent" to listOf("Booking Zénith & Arénas", "Logistique Internationale", "Maximisation Billetterie")
        )

        val tiers = listOf("Junior", "Confirmé", "Légendaire")
        val usedNames = mutableSetOf<String>()
        val result = mutableListOf<AgencyCandidateRecord>()

        AGENCY_ROLES.forEach { role ->
            val specs = specialtiesByRole[role.id] ?: listOf("Management")
            tiers.forEachIndexed { idx, tier ->
                var fullName = "${firstNames.random(rng)} ${lastNames.random(rng)}"
                var guard = 0
                while (fullName in usedNames && guard < 10) {
                    fullName = "${firstNames.random(rng)} ${lastNames.random(rng)}"
                    guard++
                }
                usedNames += fullName
                val skill = when (tier) {
                    "Junior" -> rng.nextInt(52, 66)
                    "Confirmé" -> rng.nextInt(69, 83)
                    else -> rng.nextInt(86, 97)
                }
                val signingFee = when (tier) {
                    "Junior" -> rng.nextLong(1_100L, 1_900L)
                    "Confirmé" -> rng.nextLong(3_200L, 5_400L)
                    else -> rng.nextLong(8_500L, 14_500L)
                }
                val monthlySalary = when (tier) {
                    "Junior" -> rng.nextLong(850L, 1_450L)
                    "Confirmé" -> rng.nextLong(2_100L, 3_600L)
                    else -> rng.nextLong(5_400L, 9_200L)
                }
                val spec = specs[idx % specs.size]
                result += AgencyCandidateRecord(
                    id = "cand_${role.id}_${idx}_${rng.nextInt(100, 999)}",
                    roleId = role.id,
                    name = fullName,
                    tier = tier,
                    skillPct = skill,
                    signingFee = signingFee,
                    monthlySalary = monthlySalary,
                    specialty = spec,
                    bio = "Profil $tier · Spécialité $spec ($skill% efficacité)."
                )
            }
        }
        return result
    }

    fun recruitStaffMember(state: AllStarzGameState, candidateId: String): ActionResult {
        val ensured = ensureCandidatesPopulated(state)
        val cand = ensured.agencyCandidates.firstOrNull { it.id == candidateId }
            ?: return ActionResult(state, "Candidat introuvable.", false)
        if (ensured.artist.cash < cand.signingFee) {
            return ActionResult(
                state,
                "Fonds insuffisants (${cand.signingFee} € de prime de signature requis).",
                false
            )
        }
        val member = AgencyStaffMemberRecord(
            roleId = cand.roleId,
            candidateId = cand.id,
            name = cand.name,
            tier = cand.tier,
            skillPct = cand.skillPct,
            signingFee = cand.signingFee,
            monthlySalary = cand.monthlySalary,
            specialty = cand.specialty,
            hiredDay = ensured.artist.dayOffset
        )
        val updatedStaff = ensured.agencyStaff.filterNot { it.roleId == cand.roleId } + member
        val roleTitle = AGENCY_ROLES.firstOrNull { it.id == cand.roleId }?.shortTitle ?: "Spécialiste"

        var next = EmpireEngine.addFinanceEntry(
            ensured,
            "Signature StarzAgency : ${cand.name} ($roleTitle)",
            "salary",
            -cand.signingFee
        )
        val nextHiredIds = if (cand.roleId == "press_attache") {
            next.artist.hiredStaffIds + "publicist"
        } else {
            next.artist.hiredStaffIds
        }.distinct()
        next = next.copy(
            agencyStaff = updatedStaff,
            agencyCandidates = next.agencyCandidates.filterNot { it.id == candidateId },
            artist = next.artist.copy(
                hiredStaffIds = nextHiredIds,
                reputation = (next.artist.reputation + 2).coerceIn(0, 100)
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "ag_rec_${System.currentTimeMillis()}",
                    title = "Recrutement StarzAgency : ${cand.name}",
                    detail = "$roleTitle (${cand.tier} · ${cand.skillPct}%)",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "staff",
                    deltaText = "-${cand.signingFee} €"
                )
            ) + next.streamNews).take(40)
        )
        return ActionResult(next, "${cand.name} recruté comme $roleTitle (${cand.skillPct}%) !")
    }

    fun promoteStaffMember(state: AllStarzGameState, roleId: String): ActionResult {
        val current = state.agencyStaff.firstOrNull { it.roleId == roleId }
            ?: return ActionResult(state, "Aucun membre en poste sur ce rôle.", false)
        if (current.skillPct >= 99) {
            return ActionResult(state, "${current.name} est déjà au niveau maximal (99%).", false)
        }
        val promoFee = max(900L, current.monthlySalary * 2L)
        if (state.artist.cash < promoFee) {
            return ActionResult(
                state,
                "Budget insuffisant ($promoFee € requis pour la promotion).",
                false
            )
        }
        val nextSkill = (current.skillPct + 8).coerceAtMost(99)
        val nextTier = when {
            nextSkill >= 85 -> "Légendaire"
            nextSkill >= 68 -> "Confirmé"
            else -> current.tier
        }
        val nextSalary = (current.monthlySalary * 1.24).roundToLong()
        val updated = current.copy(
            tier = nextTier,
            skillPct = nextSkill,
            monthlySalary = nextSalary
        )
        var next = EmpireEngine.addFinanceEntry(
            state,
            "Promotion StarzAgency : ${current.name}",
            "salary",
            -promoFee
        )
        next = next.copy(
            agencyStaff = next.agencyStaff.map { if (it.roleId == roleId) updated else it }
        )
        return ActionResult(next, "${current.name} promu ($nextTier · $nextSkill% · $nextSalary €/mois) !")
    }

    fun fireStaffMember(state: AllStarzGameState, roleId: String): ActionResult {
        val current = state.agencyStaff.firstOrNull { it.roleId == roleId }
            ?: return ActionResult(state, "Ce poste est déjà vacant.", false)
        val next = state.copy(
            agencyStaff = state.agencyStaff.filterNot { it.roleId == roleId }
        )
        return ActionResult(next, "${current.name} a quitté l'équipe StarzAgency.")
    }

    // Engine Bonus Accessors (hooked cleanly into Studio, Deals, Drama, Tour)
    fun getAgencyQualityBonus(state: AllStarzGameState): Int {
        val prod = state.agencyStaff.firstOrNull { it.roleId == "executive_producer" } ?: return 0
        return (prod.skillPct * 0.14).roundToInt().coerceIn(1, 14)
    }

    fun getAgencyDealMult(state: AllStarzGameState): Double {
        val mgr = state.agencyStaff.firstOrNull { it.roleId == "manager" } ?: return 1.0
        return (1.0 + mgr.skillPct * 0.0025).coerceIn(1.0, 1.25)
    }

    fun getAgencyTourFillBonus(state: AllStarzGameState): Double {
        val agent = state.agencyStaff.firstOrNull { it.roleId == "tour_agent" } ?: return 1.0
        return (1.0 + agent.skillPct * 0.0028).coerceIn(1.0, 1.28)
    }

    fun getAgencyTourCostDiscount(state: AllStarzGameState): Double {
        val agent = state.agencyStaff.firstOrNull { it.roleId == "tour_agent" } ?: return 0.0
        return (agent.skillPct * 0.0015).coerceIn(0.0, 0.15)
    }

    fun getAgencyPressHypeBonus(state: AllStarzGameState): Int {
        val press = state.agencyStaff.firstOrNull { it.roleId == "press_attache" } ?: return 0
        return (press.skillPct / 24).coerceIn(1, 4)
    }

    // ------------------------------------------------------------------------
    // MONTHLY BILLING (IDEMPOTENT ONCE PER MONTH — ZERO DUPLICATES)
    // ------------------------------------------------------------------------

    fun processMonthlyBilling(state: AllStarzGameState): AllStarzGameState {
        val targetMonth = (state.artist.dayOffset / 30).coerceAtLeast(0)
        if (targetMonth <= state.lastMonthlyEmpireBillingMonth) return state

        var cur = state
        for (m in (state.lastMonthlyEmpireBillingMonth + 1)..targetMonth) {
            val upkeep = cur.ownedLuxuryAssets.sumOf { it.monthlyUpkeep }
            if (upkeep > 0L) {
                cur = EmpireEngine.addFinanceEntry(
                    cur,
                    "Entretien patrimoine StarzLuxe (Mois $m)",
                    "lifestyle",
                    -upkeep
                )
            }
            val inspRegen = cur.ownedLuxuryAssets.sumOf { it.inspBonusMonthly }.coerceAtMost(45)
            if (inspRegen > 0) {
                cur = cur.copy(
                    artist = cur.artist.copy(
                        inspiration = (cur.artist.inspiration + inspRegen).coerceAtMost(100)
                    )
                )
            }
            val payroll = cur.agencyStaff.sumOf { it.monthlySalary }
            if (payroll > 0L) {
                cur = EmpireEngine.addFinanceEntry(
                    cur,
                    "Salaires équipe StarzAgency (Mois $m)",
                    "salary",
                    -payroll
                )
            }
            cur = cur.copy(lastMonthlyEmpireBillingMonth = m)
        }
        return cur
    }
}

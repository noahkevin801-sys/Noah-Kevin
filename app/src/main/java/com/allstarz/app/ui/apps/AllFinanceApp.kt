package com.allstarz.app.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.abs

/**
 * Full Native AllFinance App — Revolut / Apple Wallet Modern Banking Style.
 */
@Composable
fun AllFinanceApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val bgRoot = Color(0xFF0A0B0F)
    val bgCard = Color(0xFF151720)
    val bgElevated = Color(0xFF1E222E)
    val revolutBlue = Color(0xFF0075EB)
    val emerald = Color(0xFF10B981)
    val rose = Color(0xFFF43F5E)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    var activeTab by remember { mutableStateOf("overview") } // overview | revenue | expense | ledger
    var cardTierPlatinum by remember { mutableStateOf(false) }
    var periodFilter by remember { mutableStateOf("Mois") }
    var ledgerFilter by remember { mutableStateOf("all") }

    val catalogValue = gameState.songs.sumOf { it.totalStreams } / 50L
    val brandsValue = gameState.ownedBrands.sumOf { it.value }
    val netWorth = gameState.artist.cash + catalogValue + gameState.empire.labelValue + brandsValue
    val netFlow = gameState.artist.totalRevenue - gameState.artist.totalExpenses

    val revByCat = remember(gameState.finances) {
        gameState.finances.filter { it.amount > 0L }.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }
    }
    val expByCat = remember(gameState.finances) {
        gameState.finances.filter { it.amount < 0L }.groupBy { it.category }.mapValues { e -> e.value.sumOf { abs(it.amount) } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Revolut Top App Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(bgElevated)
                        .border(1.dp, borderSubtle, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", Color.White, size = 16.dp)
                }
                Text(
                    text = "AllFinance",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bgCard)
                    .border(1.dp, borderSubtle, RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Net ${Lot1Catalog.formatCurrencyEuro(netWorth)}",
                    color = emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                "overview" -> {
                    // Centered Hero Balance + Monthly Delta Pill
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Compte Principal · EUR" + if (isOnline) " • Synchro" else "",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1).sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (netFlow >= 0) emerald.copy(alpha = 0.16f) else rose.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${if (netFlow >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(netFlow)} net · Taxes ${Lot1Catalog.formatCurrencyEuro(gameState.artist.taxesPaidTotal)}",
                                color = if (netFlow >= 0) emerald else rose,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // 3 Circular Quick Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            Triple("Royalties", "arrow_up", "revenue"),
                            Triple("Investir", "trending", "expense"),
                            Triple("Transfert", "send", "ledger")
                        ).forEach { (lbl, icon, targetTab) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { activeTab = targetTab }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(revolutBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon(icon, Color.White, size = 21.dp)
                                }
                                Text(
                                    text = lbl,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Interactive Virtual Card ("All Starz Black" / "All Starz Platinum")
                    val cardGradient = if (cardTierPlatinum) {
                        Brush.linearGradient(
                            listOf(Color(0xFF475569), Color(0xFF94A3B8), Color(0xFF1E293B))
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(Color(0xFF14161F), Color(0xFF232736), Color(0xFF0A0B10))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardGradient)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                            .clickable { cardTierPlatinum = !cardTierPlatinum }
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (cardTierPlatinum) "ALL STARZ PLATINUM" else "ALL STARZ BLACK",
                                    color = if (cardTierPlatinum) Color(0xFF0F172A) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                )
                                StarzIcon("wifi", if (cardTierPlatinum) Color(0xFF0F172A) else Color.White, size = 18.dp)
                            }

                            // Metallic EMV Chip
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Canvas(modifier = Modifier.size(width = 36.dp, height = 26.dp)) {
                                    drawRoundRect(
                                        color = Color(0xFFEAB308),
                                        topLeft = Offset.Zero,
                                        size = size,
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    drawLine(Color(0xFF92400E), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.6f)
                                    drawLine(Color(0xFF92400E), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.6f)
                                }
                                Text(
                                    text = "••••  ••••  ••••  2130",
                                    color = if (cardTierPlatinum) Color(0xFF0F172A) else Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "TITULAIRE",
                                        color = if (cardTierPlatinum) Color(0xFF1E293B) else Color(0xFF94A3B8),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = gameState.artist.stageName.uppercase(),
                                        color = if (cardTierPlatinum) Color(0xFF0F172A) else Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = "Toucher pour changer",
                                    color = if (cardTierPlatinum) Color(0xFF1E293B) else Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // Asset Value Breakdown Row
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                .padding(13.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Catalogue musical", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                                Text(Lot1Catalog.formatCurrencyEuro(catalogValue), color = revolutBlue, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                .padding(13.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Label & Marques", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                                Text(Lot1Catalog.formatCurrencyEuro(gameState.empire.labelValue + brandsValue), color = Color(0xFFF59E0B), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // Cashflow Graph + Period Pills
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgCard)
                            .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Flux de trésorerie", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(periodFilter, color = revolutBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            val recent = gameState.finances.take(10).reversed()
                            val values = if (recent.size >= 2) {
                                var running = 0f
                                recent.map { running += it.amount.toFloat(); running }
                            } else listOf(1000f, gameState.artist.cash.toFloat().coerceAtLeast(1500f))
                            StarzLineChart(values, emerald)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Jour", "Semaine", "Mois", "Année", "Tout").forEach { lbl ->
                                    val selected = periodFilter == lbl
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) revolutBlue else bgElevated)
                                            .clickable { periodFilter = lbl }
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Recent Chronological Transactions
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Transactions récentes", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Tout voir", color = revolutBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { activeTab = "ledger" })
                        }

                        if (gameState.finances.isEmpty()) {
                            StarzEmptyState("wallet", "Aucune opération", "Tes revenus de streaming et cachets s'afficheront ici.", revolutBlue)
                        } else {
                            gameState.finances.take(6).forEach { f ->
                                val positive = f.amount >= 0
                                val iconName = when {
                                    f.category.contains("stream", true) -> "music"
                                    f.category.contains("concert", true) -> "ticket"
                                    f.category.contains("deal", true) || f.category.contains("marque", true) -> "briefcase"
                                    else -> if (positive) "arrow_up" else "dollar"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(bgCard)
                                        .border(1.dp, borderSubtle, RoundedCornerShape(15.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (positive) emerald.copy(alpha = 0.16f) else rose.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon(iconName, if (positive) emerald else rose, size = 16.dp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val originPart = f.origin.ifBlank { f.category.replaceFirstChar { it.uppercase() } }
                                        val taxPart = if (f.taxOrFeeAmount > 0L) " · Taxes -${Lot1Catalog.formatCurrencyEuro(f.taxOrFeeAmount)}" else ""
                                        Text("$originPart · S${f.week}$taxPart", color = Color(0xFF94A3B8), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        text = "${if (positive) "+" else ""}${Lot1Catalog.formatCurrencyEuro(f.amount)}",
                                        color = if (positive) emerald else Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                "revenue" -> {
                    Text("Sources de royalties & revenus", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    if (revByCat.isEmpty()) {
                        StarzEmptyState("wallet", "Aucun revenu enregistré", "Sors des singles, joue un concert ou signe un contrat.", emerald)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            StarzBarChart(
                                revByCat.values.map { it.toFloat() },
                                revByCat.keys.map { it.take(6).uppercase() },
                                emerald
                            )
                        }
                        revByCat.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("+${Lot1Catalog.formatCurrencyEuro(sum)}", color = emerald, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                "expense" -> {
                    Text("Répartition des dépenses", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    if (expByCat.isEmpty()) {
                        StarzEmptyState("dollar", "Aucune dépense", "Tes sessions studio, coaching et promos apparaîtront ici.", rose)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            StarzBarChart(
                                expByCat.values.map { it.toFloat() },
                                expByCat.keys.map { it.take(6).uppercase() },
                                rose
                            )
                        }
                        expByCat.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("-${Lot1Catalog.formatCurrencyEuro(sum)}", color = rose, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "Tout", "in" to "Entrées", "out" to "Sorties").forEach { (id, lbl) ->
                            val selected = ledgerFilter == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) revolutBlue else bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(999.dp))
                                    .clickable { ledgerFilter = id }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val entries = gameState.finances.filter {
                        when (ledgerFilter) {
                            "in" -> it.amount >= 0L
                            "out" -> it.amount < 0L
                            else -> true
                        }
                    }
                    if (entries.isEmpty()) {
                        StarzEmptyState("newspaper", "Aucune transaction", "Le grand livre se remplit au fil de ta carrière.", revolutBlue)
                    } else {
                        entries.take(50).forEach { f ->
                            val positive = f.amount >= 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    val subLine = buildString {
                                        append(f.dateLabel.ifBlank { "S${f.week} · J${f.dayOffset + 1}" })
                                        append(" · ")
                                        append(f.origin.ifBlank { f.category })
                                        if (f.taxOrFeeAmount > 0L) {
                                            append(" · Brut ${Lot1Catalog.formatCurrencyEuro(f.grossAmount)} (-${Lot1Catalog.formatCurrencyEuro(f.taxOrFeeAmount)} taxes)")
                                        }
                                    }
                                    Text(subLine, color = Color(0xFF94A3B8), fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "${if (positive) "+" else ""}${Lot1Catalog.formatCurrencyEuro(f.amount)}",
                                    color = if (positive) emerald else rose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Revolut Bottom Navigation Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(Color(0xFF101218))
                .border(1.dp, borderSubtle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("overview", "Banque", "wallet"),
                Triple("revenue", "Revenus", "arrow_up"),
                Triple("expense", "Dépenses", "arrow_down"),
                Triple("ledger", "Journal", "newspaper")
            ).forEach { (id, lbl, icon) ->
                val active = activeTab == id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { activeTab = id }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StarzIcon(icon, if (active) revolutBlue else Color(0xFF7D8596), size = 19.dp)
                    Text(
                        text = lbl,
                        color = if (active) Color.White else Color(0xFF7D8596),
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

package fr.zesit.admin.ui.traffic

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficStatsEnvelope
import fr.zesit.admin.ui.kpi.Chart
import fr.zesit.admin.ui.kpi.ChartAreaAmber
import fr.zesit.admin.ui.kpi.ChartCard
import fr.zesit.admin.ui.kpi.ChartZeroSlate
import fr.zesit.admin.ui.kpi.SeriesSpec
import fr.zesit.admin.ui.kpi.fmtAxisNum

/**
 * Timeline « requêtes par heure » de l'onglet Analyse — sous-échantillonnée
 * si trop de points (24h = 24 barres ; 7j = 56 ; tout = plafonné).
 *
 * Abscisses « jour/mois + heure » (l'heure seule est ambiguë dès que la
 * fenêtre dépasse un jour) : le graphique saute les labels qui se
 * chevauchent, l'infobulle (survol) donne le point exact sous le curseur
 * (« 01/06/2025 à 12h — Requêtes : N », graduation Y en comptes, pas en €).
 */
@Composable
internal fun TimelineCard(stats: TrafficStatsEnvelope) {
    val timeline = stats.stats.timeline
    if (timeline.isEmpty()) return
    val bucket = ((timeline.size - 1) / 56 + 1).coerceAtLeast(1)
    val chunks = timeline.chunked(bucket)
    val bars = chunks.map { chunk -> chunk.sumOf { it.c }.toDouble() }
    // Label = début du bloc (jour/mois + heure) ; l'infobulle porte la date complète.
    val xLabels = chunks.map { fmtTimelineHour(it.first().h) }
    val tipLabels = chunks.map { fmtTimelineHourFull(it.first().h) }
    ChartCard(
        title = "Requêtes par ${if (bucket == 1) "heure" else "bloc de ${bucket}h"}",
        legend = listOf("Requêtes" to ChartAreaAmber),
    ) {
        Chart(
            xLabels = xLabels,
            bars = listOf(SeriesSpec(values = bars, color = ChartAreaAmber)),
            lines = emptyList(),
            zeroColor = ChartZeroSlate,
            height = 220.dp,
            valueFormat = ::fmtAxisNum,
            tooltipLabels = tipLabels,
            seriesNames = listOf("Requêtes"),
        )
    }
}

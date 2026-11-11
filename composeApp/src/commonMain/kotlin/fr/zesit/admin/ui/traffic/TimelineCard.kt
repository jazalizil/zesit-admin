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

/**
 * Timeline « requêtes par heure » de l'onglet Analyse — sous-échantillonnée
 * si trop de points (24h = 24 barres ; 7j = 56 ; tout = plafonné).
 */
@Composable
internal fun TimelineCard(stats: TrafficStatsEnvelope) {
    val timeline = stats.stats.timeline
    if (timeline.isEmpty()) return
    val bucket = ((timeline.size - 1) / 56 + 1).coerceAtLeast(1)
    val bars = timeline.chunked(bucket).map { chunk -> chunk.sumOf { it.c }.toDouble() }
    val xLabels = timeline.chunked(bucket).map { chunk ->
        chunk.firstOrNull()?.h?.substringAfter("T")?.padStart(2, '0') ?: ""
    }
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
        )
    }
}

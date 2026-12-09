package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.MedusaComparison
import fr.zesit.admin.ui.kpi.Chart
import fr.zesit.admin.ui.kpi.ChartAreaAmber
import fr.zesit.admin.ui.kpi.ChartCard
import fr.zesit.admin.ui.kpi.ChartLineSky
import fr.zesit.admin.ui.kpi.SeriesSpec

/**
 * Graphiques de comparaison : prévu vs réel par format et par canal (barres),
 * puis cumul jour par jour (courbes, prévu pointillé).
 */
@Composable
internal fun ChartsGrid(comparison: MedusaComparison) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f)) {
                ChartCard(
                    "Par format — prévu vs réel (bouteilles)",
                    legend = listOf("Prévu" to BarPrevu, "Réel" to ChartLineSky),
                ) {
                    Chart(
                        xLabels = comparison.byFormat.map { "${it.format} cl" },
                        bars = listOf(
                            SeriesSpec(comparison.byFormat.map { it.prevu }, BarPrevu),
                            SeriesSpec(comparison.byFormat.map { it.reel }, ChartLineSky),
                        ),
                        lines = emptyList(),
                        height = 260.dp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
            Box(Modifier.weight(1f)) {
                ChartCard(
                    "Par canal de vente — prévu vs réel (bouteilles)",
                    legend = listOf("Prévu" to BarPrevu, "Réel" to ChartAreaAmber),
                ) {
                    Chart(
                        xLabels = comparison.byChannel.map { it.canal },
                        bars = listOf(
                            SeriesSpec(comparison.byChannel.map { it.prevu }, BarPrevu),
                            SeriesSpec(comparison.byChannel.map { it.reel }, ChartAreaAmber),
                        ),
                        lines = emptyList(),
                        height = 260.dp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
        ChartCard(
            "Cumul jour par jour — réel vs prévu",
            legend = listOf("Cumul prévu" to BarPrevu, "Cumul réel" to ChartLineSky),
        ) {
            Chart(
                xLabels = comparison.byDay.map { fmtDay(it.day) },
                bars = emptyList(),
                lines = listOf(
                    SeriesSpec(comparison.byDay.map { it.cumulPrevu }, BarPrevu, dashed = true),
                    SeriesSpec(comparison.byDay.map { it.cumulReel }, ChartLineSky),
                ),
                zeroColor = BarPrevu,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

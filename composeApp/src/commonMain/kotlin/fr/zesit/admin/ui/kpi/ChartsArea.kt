package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.KpiInputs
import fr.zesit.admin.kpi.KpiResponse
import kotlin.math.abs

/** Onglets du bloc graphiques (portage web). */
private val TABS = listOf("📊 Année 1", "🌡️ Sensibilité", "🧾 Détail mensuel")

/**
 * Bloc graphiques : onglets « Année 1 » (résultat mensuel/cumulé,
 * trésorerie), « Sensibilité » (prix de la pâte, mix CHR/GMS) et
 * « Détail mensuel » (tableau).
 */
@Composable
internal fun ChartsArea(model: KpiResponse, inputs: KpiInputs, modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TabRow(selectedTabIndex = tab) {
            TABS.forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
            }
        }
        when (tab) {
            0 -> Annee1Charts(model)
            1 -> SensibiliteCharts(model, inputs)
            2 -> MonthlyTable(model)
        }
    }
}

/** Onglet « 📊 Année 1 » : résultat mensuel + cumulé, puis trésorerie cumulée. */
@Composable
private fun Annee1Charts(model: KpiResponse) {
    val months = model.months
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ChartCard(
            "Résultat mensuel et cumulé",
            legend = listOf("Résultat mensuel" to ChartBarPositive, "Résultat cumulé" to ChartLineTeal),
        ) {
            Chart(
                xLabels = months.map { it.mois },
                bars = listOf(SeriesSpec(months.map { it.resultat }, ChartBarPositive, signColored = true)),
                lines = listOf(SeriesSpec(months.map { it.cumul }, ChartLineTeal)),
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        ChartCard(
            "Trésorerie cumulée",
            legend = listOf("Trésorerie" to ChartAreaAmber),
        ) {
            Chart(
                xLabels = months.map { it.mois },
                bars = emptyList(),
                lines = listOf(SeriesSpec(months.map { it.treso }, ChartAreaAmber, area = true)),
                zeroColor = ChartZeroRed,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

/** Onglet « 🌡️ Sensibilité » : résultat selon le prix de la pâte, puis selon le mix CHR/GMS. */
@Composable
private fun SensibiliteCharts(model: KpiResponse, inputs: KpiInputs) {
    val sensPate = model.sensibilite.pate
    val sensMix = model.sensibilite.mix
    // Index de l'hypothèse courante sur la courbe de sensibilité pâte (pas de 0,05 €/kg)
    val refIndex = sensPate.indexOfFirst { abs(it.pate - inputs.pate) < 0.026 }.takeIf { it >= 0 }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ChartCard(
            "Résultat année 1 selon le prix de la pâte de citron (1 à 2 €/kg, fret import en sus)",
            legend = listOf("Résultat année 1" to ChartLineSky),
        ) {
            Chart(
                xLabels = sensPate.map { fmtPate(it.pate) },
                bars = emptyList(),
                lines = listOf(SeriesSpec(sensPate.map { it.resultat }, ChartLineSky)),
                refIndex = refIndex,
                refLabel = "Hypothèse actuelle",
                zeroColor = ChartZeroRed,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        ChartCard(
            "Résultat année 1 selon le mix CHR / GMS (tous formats cumulés)",
            legend = listOf("Résultat année 1" to ChartBarPositive),
        ) {
            Chart(
                xLabels = sensMix.map { fmtMix(it.mix) },
                bars = listOf(SeriesSpec(sensMix.map { it.resultat }, ChartBarPositive, signColored = true)),
                lines = emptyList(),
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

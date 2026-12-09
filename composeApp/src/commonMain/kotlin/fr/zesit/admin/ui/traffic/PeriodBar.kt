package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/** Fenêtres d'analyse proposées (heures côté serveur, 0 = tout l'historique). */
private val PERIODS = listOf(
    24.0 to "24 h",
    168.0 to "7 jours",
    0.0 to "Tout",
)

/**
 * Choix de la fenêtre d'analyse : 24 h / 7 jours / tout — pilote tous les
 * appels de la page (KPIs, tops, alertes, journal, hôtes).
 */
@Composable
internal fun PeriodBar(state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Période :", style = MaterialTheme.typography.bodyMedium)
                PERIODS.forEach { (hours, label) ->
                    FilterChip(
                        selected = state.hours == hours,
                        onClick = { viewModel.setHours(hours) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Dashboard Traffic une fois connecté : bandeau santé, période, onglets
 * « Analyse » (KPIs, timeline, tops, IP bannies), « Alertes suspectes »
 * (tableau paginé, tout bannir) et « Journal des requêtes » (filtres + tri),
 * plus les fiches IP / requête en dialogues.
 */
@Composable
internal fun TrafficDashboard(state: TrafficUiState, viewModel: TrafficViewModel, modifier: Modifier) {
    val scroll = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthBar(state, viewModel)
                PeriodBar(state, viewModel)
                // Onglets : l'analyse (KPIs, tops, bannies), les alertes
                // suspectes (badge bannie, tout bannir, pagination) et le
                // journal (filtres + tableau triable).
                val tab = rememberSaveable { mutableStateOf(0) }
                TabRow(selectedTabIndex = tab.value) {
                    Tab(selected = tab.value == 0, onClick = { tab.value = 0 }, text = { Text("Analyse") })
                    Tab(
                        selected = tab.value == 1,
                        onClick = { tab.value = 1 },
                        text = { Text("Alertes suspectes") },
                    )
                    Tab(
                        selected = tab.value == 2,
                        onClick = { tab.value = 2 },
                        text = { Text("Journal des requêtes") },
                    )
                }
                when {
                    tab.value == 2 -> JournalTab(state, viewModel)
                    tab.value == 1 -> state.alerts
                        ?.let { AlertsTab(it, state, viewModel) }
                        ?: AlertsUnavailableCard()
                    state.stats != null -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatCards(state)
                        TimelineCard(state.stats)
                        TopsGrid(state, viewModel)
                        state.bans?.let { bans -> if (bans.total > 0) BansCard(bans, state, viewModel) }
                    }
                }
                state.error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    // Fiche IP (dialogue)
    if (state.ipLoading) {
        AlertDialog(
            onDismissRequest = viewModel::closeIp,
            title = { Text("Chargement de la fiche IP…") },
            text = { CircularProgressIndicator() },
            confirmButton = { TextButton(onClick = viewModel::closeIp) { Text("Fermer") } },
        )
    }
    state.ipSheet?.let { sheet ->
        IpSheetDialog(sheet, state, viewModel)
    }
    state.requestSheet?.let {
        RequestSheetDialog(state, viewModel)
    }
}

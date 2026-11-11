package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.KpiAuthPanel
import fr.zesit.admin.viewmodel.MedusaUiState
import fr.zesit.admin.viewmodel.MedusaViewModel

/**
 * Section « Réel / Prévisionnel » — portage Compose de RealVsForecast.tsx
 * (zesit-kpi/apps/web) : ventes Medusa synchronisées (1×/jour côté serveur)
 * comparées au prévisionnel du modèle chargé dans la section KPI.
 *
 * L'authentification au serveur KPI vit ici (état non connecté, même session
 * que la page KPI) : le panneau de connexion remplace l'ancien renvoi vers les
 * Réglages ; une fois connecté, la barre de période expose une Déconnexion
 * (power_off).
 *
 * Composant « expect » : l'agencement par plateforme vit dans l'`actual`
 * (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultRealForecastScreen]. Les sections de la page vivent chacune dans
 * leur fichier du package (période, alertes, KPI, graphiques, tableau,
 * mapping).
 */
@Composable
expect fun RealForecastScreen(
    viewModel: MedusaViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultRealForecastScreen(
    viewModel: MedusaViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()

    when {
        // Non connecté (jamais configuré, déconnexion ou identifiants refusés) :
        // panneau d'authentification sur la page même. Une session en cours de
        // login (configurée, sans erreur) affiche une progression.
        !state.connected -> KpiAuthPanel(
            savedUser = settings.kpiUser,
            savedPassword = settings.kpiPassword,
            baseUrl = viewModel.env.kpiBaseUrlDefault,
            connecting = state.configured && state.error == null,
            error = state.error,
            onConnect = viewModel::connectKpi,
            modifier = modifier,
        )
        else -> Content(state, viewModel, modifier)
    }
}

@Composable
internal fun Content(
    state: MedusaUiState,
    viewModel: MedusaViewModel,
    modifier: Modifier,
) {
    var showMapping by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                PeriodBar(state, viewModel, showMapping) { showMapping = !showMapping }
                state.comparison?.let { comparison ->
                    JoursManquantsAlert(comparison)
                    UnmappedAlert(comparison)
                    GlobalCards(comparison, state.status)
                    ChartsGrid(comparison)
                    DetailTable(comparison)
                }
                if (showMapping) {
                    MappingCard(state, viewModel)
                }
                state.notice?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.comparisonError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

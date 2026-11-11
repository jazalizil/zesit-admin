package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.KpiAuthPanel
import fr.zesit.admin.ui.common.StatePanel
import fr.zesit.admin.ui.theme.filledButtonColors
import fr.zesit.admin.viewmodel.KpiViewModel

/**
 * Section KPI du dashboard — portage Compose de la page DashboardPage.tsx
 * (zesit-kpi/apps/web) : KPI cards, formats, hypothèses, graphiques, tableau
 * mensuel et modèles enregistrés.
 *
 * L'authentification au serveur KPI vit ici (état non connecté) : le panneau
 * de connexion remplace l'ancien renvoi vers les Réglages ; une fois connecté,
 * l'en-tête expose une Déconnexion (power_off).
 *
 * Composant « expect » : l'agencement par plateforme vit dans l'`actual`
 * (desktop : desktopMain, fichier par composant) ; l'agencement commun de
 * référence est [DefaultKpiScreen]. Les sections du dashboard vivent chacune
 * dans leur fichier du package (en-tête, cartes, formats, graphiques, grille
 * responsive).
 */
@Composable
expect fun KpiScreen(
    viewModel: KpiViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultKpiScreen(
    viewModel: KpiViewModel,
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
        state.inputs == null || state.model == null ->
            LoadingState(state.error, viewModel::retryLoad, modifier)
        else -> DashboardContent(state, viewModel, modifier)
    }
}

/**
 * Chargement du modèle après connexion : spinner, ou l'erreur du calcul avec
 * un bouton Réessayer — sans lui, un échec réseau laisserait le spinner
 * tourner indéfiniment (session connectée mais [KpiUiState.model] jamais livré).
 */
@Composable
private fun LoadingState(error: String?, onRetry: () -> Unit, modifier: Modifier) {
    StatePanel(modifier) {
        if (error == null) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text("Chargement du prévisionnel…", style = MaterialTheme.typography.bodyMedium)
        } else {
            Icon(
                Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry, colors = filledButtonColors()) { Text("Réessayer") }
        }
    }
}

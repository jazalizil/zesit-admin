package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.StatePanel
import fr.zesit.admin.ui.common.TrafficAuthPanel
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.ui.theme.filledButtonColors
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Section « Traffic » — dashboard d'analyse des données traffic-inspector
 * (zesit-vps/traffic-inspector, /ti-api — VPN-only) : santé du service,
 * KPIs, timeline, tops, alertes suspectes et journal filtrable, fiche IP.
 *
 * L'authentification vit ici (état non connecté) ; une fois chargée, le
 * bandeau expose un bouton Déconnexion (power).
 *
 * Composant « expect » : l'agencement par plateforme vit dans l'`actual`
 * (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultTrafficScreen]. Les sections du dashboard vivent chacune dans
 * leur fichier du package (onglets, bandeaux, cartes, dialogues).
 */
@Composable
expect fun TrafficScreen(
    viewModel: TrafficViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultTrafficScreen(
    viewModel: TrafficViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()

    when {
        // Serveur non configuré : panneau de connexion sur la page même.
        !state.configured -> TrafficAuthPanel(
            baseUrl = viewModel.env.trafficBaseUrlDefault,
            tokenAvailable = viewModel.hasSecretToken(),
            error = state.error,
            onConnect = viewModel::connect,
            modifier = modifier,
        )
        // Configuration présente mais rien de chargé : erreur ou chargement.
        state.stats == null -> when {
            state.error != null -> TrafficErrorState(state.error, viewModel, modifier)
            else -> StatePanel(modifier) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Analyse du trafic…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        else -> TrafficDashboard(state, viewModel, modifier)
    }
}

/** Erreur au chargement : message + Réessayer + Déconnexion. */
@Composable
private fun TrafficErrorState(error: String?, viewModel: TrafficViewModel, modifier: Modifier) {
    StatePanel(modifier) {
        Icon(
            Icons.Default.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            error ?: "Connexion à traffic-inspector impossible.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::reloadAll, colors = filledButtonColors()) {
                Text("Réessayer")
            }
            VariantOutlinedButton(onClick = viewModel::disconnect, variant = OutlinedButtonVariant.DANGER) {
                Text("Déconnexion")
            }
        }
    }
}

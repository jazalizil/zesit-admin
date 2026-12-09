package fr.zesit.admin.ui.security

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
import fr.zesit.admin.ui.common.SecurityAuthPanel
import fr.zesit.admin.ui.common.StatePanel
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.SecurityViewModel

/**
 * Section « Sécurité » — analyse de vulnérabilités des images des conteneurs
 * du VPS (zesit-vps/security-scanner, /sc-api — VPN-only) : santé du scanner,
 * totaux par sévérité, fiche par image (deltas du dernier scan), détail des
 * CVE par image, scan manuel et historique des cycles.
 *
 * L'authentification vit ici (état non connecté) ; une fois chargée, le bandeau
 * expose « Relancer un scan » et Déconnexion.
 *
 * Composant « expect » : l'agencement par plateforme vit dans l'`actual`
 * (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultSecurityScreen]. Pattern de [fr.zesit.admin.ui.traffic.TrafficScreen],
 * les sections du dashboard vivent chacune dans leur fichier du package.
 */
@Composable
expect fun SecurityScreen(
    viewModel: SecurityViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultSecurityScreen(
    viewModel: SecurityViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()

    when {
        // Serveur non configuré : panneau de connexion sur la page même.
        !state.configured -> SecurityAuthPanel(
            baseUrl = viewModel.env.securityBaseUrlDefault,
            tokenAvailable = viewModel.hasSecretToken(),
            error = state.error,
            onConnect = viewModel::connect,
            modifier = modifier,
        )
        // Configuration présente mais rien de chargé : erreur ou chargement.
        state.summary == null -> when {
            state.error != null -> SecurityErrorState(state.error, viewModel, modifier)
            else -> StatePanel(modifier) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Analyse des vulnérabilités…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        else -> SecurityDashboard(state, viewModel, modifier)
    }
}

/** Erreur au chargement : message + Réessayer + Déconnexion. */
@Composable
private fun SecurityErrorState(error: String?, viewModel: SecurityViewModel, modifier: Modifier) {
    StatePanel(modifier) {
        Icon(
            Icons.Default.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            error ?: "Connexion à security-scanner impossible.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::reload) {
                Text("Réessayer")
            }
            VariantOutlinedButton(onClick = viewModel::disconnect, variant = OutlinedButtonVariant.DANGER) {
                Text("Déconnexion")
            }
        }
    }
}

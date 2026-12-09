package fr.zesit.admin.ui.security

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.SecurityUiState
import fr.zesit.admin.viewmodel.SecurityViewModel

/**
 * Dashboard Sécurité une fois connecté : bandeau santé, cartes de totaux,
 * images en ligne, historique des scans, et fiche d'image en dialogue.
 */
@Composable
internal fun SecurityDashboard(state: SecurityUiState, viewModel: SecurityViewModel, modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthBar(state, viewModel)
                TotalsCards(state)
                ImagesCard(state, viewModel)
                state.scans?.let { ScansCard(it) }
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

    // Fiche détaillée d'une image (dialogue)
    val detail = state.detail
    if (detail != null || state.detailLoading) {
        FindingsDialog(state, viewModel)
    }
}

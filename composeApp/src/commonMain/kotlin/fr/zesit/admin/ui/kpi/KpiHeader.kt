package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.KpiUiState
import fr.zesit.admin.viewmodel.KpiViewModel

/**
 * En-tête de la section KPI : chips d'état (prévisionnel, duo verre/PET,
 * recalcul en cours, connexion), titre + sous-titre et actions Réinitialiser /
 * Déconnexion, avec erreur et notification inline.
 */
@Composable
internal fun Header(state: KpiUiState, viewModel: KpiViewModel) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChipItem("Prévisionnel année 1")
            AssistChipItem("Duo verre / PET · 25 / 33 / 50 cl")
            if (state.loading || state.dirty) AssistChipItem("recalcul…")
            if (state.connected) AssistChipItem("Connecté${state.userName?.let { " ($it)" } ?: ""}")
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Dashboard prévisionnel — Citronnade tunisienne",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Choisissez vos formats et quantités, ajustez les prix : tout est recalculé en temps réel par l'API. " +
                "Les hypothèses sont sauvegardées automatiquement ; les scénarios peuvent être enregistrés sur le serveur.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            VariantOutlinedButton(
                onClick = viewModel::reset,
                enabled = !state.modelBusy,
                variant = OutlinedButtonVariant.DANGER,
            ) { Text("Réinitialiser") }
            VariantOutlinedButton(onClick = viewModel::logout, variant = OutlinedButtonVariant.ACCENT) {
                Icon(
                    Icons.Default.PowerOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Déconnexion")
            }
            state.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            state.notice?.let { n ->
                Text(
                    n.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (n.ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Chip d'information (contour) de la rangée d'état de l'en-tête. */
@Composable
private fun AssistChipItem(label: String) {
    OutlinedCard(colors = CardDefaults.outlinedCardColors()) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

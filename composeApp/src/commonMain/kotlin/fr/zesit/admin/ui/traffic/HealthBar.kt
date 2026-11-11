package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Bandeau santé de la page Traffic : bouton Rafraîchir (recharge tout),
 * état du service /ti-api (geoip, secrets, caddy, MAJ) et Déconnexion.
 */
@Composable
internal fun HealthBar(state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = viewModel::reloadAll) {
                    Icon(Icons.Default.Refresh, contentDescription = "Rafraîchir")
                }
            }
            Column(Modifier.weight(1f)) {
                val health = state.health
                if (health != null) {
                    Text(
                        if (health.api_enabled) "Service OK — API /ti-api active" else "API inactive",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        buildString {
                            append("geoip : ")
                            append(if (health.geoip_local) "local" else "absent")
                            append(" · secrets : ")
                            append(if (health.secrets_captured) "capturés" else "non captés")
                            append(" · caddy : ")
                            append(if (health.caddy_ingest) "ingéré" else "non ingéré")
                            state.stats?.generated_at?.let { append(" · MAJ $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            VariantOutlinedButton(onClick = viewModel::disconnect, variant = OutlinedButtonVariant.ACCENT) {
                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Déconnexion")
            }
        }
    }
}

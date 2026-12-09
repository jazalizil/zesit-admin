package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Onglet « Analyse » — cartes « Top » : Top IPs (clic = fiche IP), top chemins
 * (clic = recherche), top hôtes et top user-agents.
 */
@Composable
internal fun TopsGrid(state: TrafficUiState, viewModel: TrafficViewModel) {
    val stats = state.stats?.stats ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TopListCard(
            title = "Top IPs",
            rows = stats.top_ips.take(8).map { it.ip to it.c },
            modifier = Modifier.weight(1f),
            onClick = { viewModel.openIp(it) },
        )
        TopListCard(
            title = "Top chemins",
            rows = stats.top_paths.take(8).map { it.path to it.c },
            modifier = Modifier.weight(1f),
            onClick = { viewModel.setSearch(it) },
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TopListCard(
            title = "Top hôtes",
            rows = stats.top_hosts.take(8).map { it.host to it.c },
            modifier = Modifier.weight(1f),
        )
        TopListCard(
            title = "Top user-agents",
            rows = stats.top_uas.take(6).map { (it.ua.ifBlank { "?" }) to it.c },
            modifier = Modifier.weight(1f),
        )
    }
}

/** Carte « Top … » : libellé à gauche, compteur à droite, ligne cliquable si [onClick]. */
@Composable
private fun TopListCard(
    title: String,
    rows: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    onClick: ((String) -> Unit)? = null,
) {
    OutlinedCard(modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (rows.isEmpty()) {
                Text("Aucune donnée", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            rows.forEach { (label, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (onClick != null) Modifier.clickable { onClick(label) } else Modifier)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        fmtInt(count),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

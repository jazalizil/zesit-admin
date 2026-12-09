package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.TrafficUiState

/**
 * Cartes KPI de l'onglet Analyse (requêtes, suspectes, top IP, top chemin) —
 * grille responsive : 4 cartes desktop, empilées sur mobile.
 */
@Composable
internal fun StatCards(state: TrafficUiState) {
    val stats = state.stats?.stats ?: return
    val cards = listOf(
        Triple("Requêtes", fmtInt(stats.total), "IP uniques : ${fmtInt(stats.unique_ips)}"),
        Triple("Suspectes", fmtInt(stats.suspicious), "Sur la période"),
        Triple(
            "Top IP",
            stats.top_ips.firstOrNull()?.ip ?: "—",
            stats.top_ips.firstOrNull()?.let { "${fmtInt(it.c)} requêtes" } ?: "Aucune donnée",
        ),
        Triple(
            "Top chemin",
            stats.top_paths.firstOrNull()?.path ?: "—",
            stats.top_paths.firstOrNull()?.let { "${fmtInt(it.c)} requêtes" } ?: "Aucune donnée",
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.chunked(4).forEach { rows ->
            val used = rows
            if (used.size == 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    used.forEach { card ->
                        OutlinedCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(card.first, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    card.second,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    card.third,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                used.forEach { card ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(card.first, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(card.second, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(card.third, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

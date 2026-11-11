package fr.zesit.admin.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import fr.zesit.admin.viewmodel.SecurityUiState

/**
 * Cartes de totaux alignées sur les « Images en ligne » : les statiques du
 * résumé agrègent aussi l'historique des images retirées (`active=false`
 * dont les CVE d'un ancien scan), on recompte sur les images actives du
 * dernier cycle — les cartes reflètent exactement la liste affichée.
 */
@Composable
internal fun TotalsCards(state: SecurityUiState) {
    val summary = state.summary ?: return
    val online = summary.images.filter { it.active }
    val imagesError = online.count { it.status == "error" }
    val cards = listOf(
        Triple("Vulnérabilités", online.sumOf { it.total }, "Images en ligne du dernier scan"),
        Triple("Critiques", online.sumOf { it.counts["CRITICAL"] ?: 0 }, "À corriger en priorité"),
        Triple("Hautes", online.sumOf { it.counts["HIGH"] ?: 0 }, "Risque élevé"),
        Triple(
            "Images en ligne",
            online.size,
            if (imagesError > 0) "$imagesError en échec de scan" else "Aucune erreur de scan",
        ),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.forEach { (label, value, caption) ->
            OutlinedCard(Modifier.weight(1f)) {
                Column(Modifier.padding(14.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        fmtInt(value),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (label == "Critiques" && value > 0) {
                            severityColor("CRITICAL")
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

package fr.zesit.admin.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import fr.zesit.admin.security.SecurityScans

/**
 * Historique des cycles de scan (8 derniers) : id, date, déclencheur
 * (boot/manuel/planifié), images scannées et éventuels échecs.
 */
@Composable
internal fun ScansCard(scans: SecurityScans) {
    if (scans.runs.isEmpty()) return
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Historique des scans",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            scans.runs.take(8).forEach { run ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "#${run.id}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(38.dp),
                    )
                    Text(
                        run.started.take(16).replace('T', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.width(118.dp),
                    )
                    Text(
                        when (run.trigger) {
                            "startup" -> "boot"
                            "manual" -> "manuel"
                            else -> "planifié"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(52.dp),
                    )
                    Text(
                        listOfNotNull(
                            run.images_ok?.let { "$it images" },
                            run.images_error?.takeIf { it > 0 }?.let { "$it échecs" },
                        ).joinToString(" · ") + if (run.status == "error") " · ERREUR" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (run.status == "error") {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

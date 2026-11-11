package fr.zesit.admin.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import fr.zesit.admin.security.SecurityImage
import fr.zesit.admin.viewmodel.SecurityUiState
import fr.zesit.admin.viewmodel.SecurityViewModel

/**
 * Carte « Images en ligne » : images du dernier cycle uniquement (`active =
 * false` = l'image ne tourne plus : l'API garde son historique mais elle
 * n'est plus rescannée) — la liste reflète exactement le dernier scan.
 * Clic sur une ligne = fiche détaillée des vulnérabilités.
 */
@Composable
internal fun ImagesCard(state: SecurityUiState, viewModel: SecurityViewModel) {
    val summary = state.summary ?: return
    val online = summary.images.filter { it.active }
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Images en ligne — ${online.size}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (summary.images.isEmpty()) {
                Text(
                    "Aucun scan encore enregistré (le premier cycle démarre au boot du service).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (online.isEmpty()) {
                Text(
                    "Aucune image active au dernier scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            online.forEach { img -> ImageRow(img, viewModel) }
        }
    }
}

/** Ligne d'une image : pastille de sévérité, nom/ref, comptes et deltas du dernier scan. */
@Composable
private fun ImageRow(img: SecurityImage, viewModel: SecurityViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openDetail(img.image_id) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Pastille de sévérité (point coloré + count total)
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(severityColor(img.severity_top).copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                img.severity_top?.let { sevShort(it) } ?: "OK",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (img.severity_top != null) severityColor(img.severity_top) else MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    img.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (img.status == "error") {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ÉCHEC SCAN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Text(
                img.ref,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            // Comptes par sévérité (dans l'ordre usuel)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                img.counts.entries
                    .sortedBy { orderOf(it.key) }
                    .forEach { (sev, n) ->
                        Text(
                            "${sevShort(sev)} $n",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (n > 0) severityColor(sev) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
            }
            // Deltas du dernier scan : nouvelles / corrigées
            if (!img.first_scan && (img.new.isNotEmpty() || img.fixed.isNotEmpty())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (img.new.isNotEmpty()) {
                        Text(
                            "+${img.new.size} ${if (img.new.size > 1) "nouvelles" else "nouvelle"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = severityColor(
                                if (img.new.any { it.severity == "CRITICAL" }) "CRITICAL" else "HIGH",
                            ),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (img.fixed.isNotEmpty()) {
                        Text(
                            "${img.fixed.size} corrigée" + if (img.fixed.size > 1) "s" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

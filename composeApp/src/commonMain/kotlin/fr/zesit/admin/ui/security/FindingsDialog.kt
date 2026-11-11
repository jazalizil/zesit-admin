package fr.zesit.admin.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.security.SecurityFinding
import fr.zesit.admin.ui.theme.fieldColors
import fr.zesit.admin.viewmodel.SecurityUiState
import fr.zesit.admin.viewmodel.SecurityViewModel

/**
 * Fiche détaillée d'une image (dialogue) : filtres par sévérité, recherche
 * plein-texte et liste scrollable des vulnérabilités (« Charger plus » côté
 * serveur), bornée à l'espace du dialogue.
 */
@Composable
internal fun FindingsDialog(state: SecurityUiState, viewModel: SecurityViewModel) {
    val detail = state.detail
    AlertDialog(
        onDismissRequest = viewModel::closeDetail,
        title = {
            Text(
                if (detail != null) "Vulnérabilités — " + detail.image.name else "Chargement de la fiche…",
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (detail == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                } else {
                    // Filtres par sévérité (présentes dans l'image)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = state.detailSeverity == null,
                            onClick = { viewModel.setDetailSeverity(null) },
                            label = { Text("Toutes (${fmtInt(detail.total)})") },
                        )
                        (detail.image.counts.keys + listOf("CRITICAL", "HIGH", "MEDIUM", "LOW"))
                            .distinct()
                            .filter { (detail.image.counts[it] ?: 0) > 0 }
                            .sortedBy(::orderOf)
                            .forEach { sev ->
                                FilterChip(
                                    selected = state.detailSeverity == sev,
                                    onClick = { viewModel.setDetailSeverity(sev) },
                                    label = { Text("${sevShort(sev)} ${detail.image.counts[sev]}") },
                                )
                            }
                    }
                    OutlinedTextField(
                        value = state.detailSearch,
                        onValueChange = viewModel::setDetailSearch,
                        placeholder = { Text("Rechercher (CVE, paquet…)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors(),
                    )
                    // Liste scrollable : jusqu'à 50 lignes par page (voire plus
                    // après « Charger plus »), bornée à l'espace restant du
                    // dialogue — filtres et recherche restent épinglés.
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.detailLoading) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                        Text(
                            "${fmtInt(detail.findings.size)} / ${fmtInt(detail.total)} vulnérabilités",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        detail.findings.forEach { f -> FindingRow(f) }
                        if (detail.findings.size < detail.total) {
                            TextButton(onClick = viewModel::loadMoreDetail, enabled = !state.detailLoadingMore) {
                                if (state.detailLoadingMore) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Charger plus")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::closeDetail) { Text("Fermer") } },
    )
}

/** Ligne d'une vulnérabilité : sévérité, CVE, fix disponible, paquet/titre. */
@Composable
private fun FindingRow(f: SecurityFinding) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                sevShort(f.severity),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = severityColor(f.severity),
                modifier = Modifier.width(44.dp),
            )
            Text(
                f.cve_id,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "→ fix ${f.fixed ?: "?"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row {
            Text(
                listOfNotNull(
                    f.`package`?.let { pkg -> if (f.installed != null) "$pkg ${f.installed}" else pkg },
                    f.title?.take(60),
                ).joinToString(" — "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

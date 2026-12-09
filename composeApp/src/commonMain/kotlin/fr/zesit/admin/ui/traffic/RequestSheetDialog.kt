package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Modal détail d'une requête : la ligne cliquée s'affiche d'emblée, complétée
 * dès que l'API répond par le détail brut (`/requests/<id>` : protocole, TLS,
 * headers, body stocké) et par la fiche IP de l'émetteur (géo, ASN, AbuseIPDB).
 * Contenu scrollable borné à l'espace du dialogue — pattern FindingsDialog
 * (security), filtres/sections hors de la fenêtre évités.
 */
@Composable
internal fun RequestSheetDialog(state: TrafficUiState, viewModel: TrafficViewModel) {
    val req = state.requestSheet ?: return
    val detail = state.requestDetail
    AlertDialog(
        onDismissRequest = viewModel::closeRequest,
        title = { Text("Requête #${req.id}") },
        text = {
            Column {
                // Contenu scrollable borné à l'espace du dialogue — le dialogue
                // prend sa hauteur utile sans excéder la fenêtre (pattern
                // FindingsDialog, security).
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.requestLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Chargement du détail…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (detail == null && !state.requestLoading) {
                        Text(
                            "Détail brut indisponible (requête absente côté serveur ou appel en échec).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        req.method + " " + req.path + (req.query?.let { "?$it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                    )
                    if ((detail?.suspicious ?: req.suspicious) > 0 || (detail?.suspicious_reason ?: req.reason) != null) {
                        Text(
                            "⚠ ${detail?.suspicious_reason ?: req.reason ?: "suspecte"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    DetailLines(
                        listOfNotNull(
                            "Date" to req.ts.take(19),
                            "Protocole" to detail?.proto,
                            "Statut" to (detail?.status ?: req.status)?.toString(),
                            "Source" to sourceLabel(req.source),
                            "Durée" to detail?.duration_ms?.let { "$it ms" },
                            "TLS" to detail
                                ?.takeIf { it.tls_version != null || it.tls_cipher != null }
                                ?.let { listOfNotNull(it.tls_version, it.tls_cipher).joinToString(" · ") },
                            "Hôte" to (detail?.host ?: req.host),
                            "Referer" to (detail?.referer ?: req.referer),
                            "Type MIME" to detail?.content_type,
                            "Taille corps" to detail?.content_length?.let { "$it o" },
                            "Taille réponse" to detail?.resp_size?.let { "$it o" },
                            "Navigateur" to (detail?.ua_browser ?: req.ua_browser),
                            "OS" to (detail?.ua_os ?: req.ua_os),
                            "Appareil" to detail?.ua_device,
                            "User-Agent" to (detail?.user_agent ?: req.user_agent),
                        ).mapNotNull { (label, value) -> value?.let { label to it } },
                    )
                    detail?.headers?.takeIf { it.isNotEmpty() }?.let { headers ->
                        DetailSection("En-têtes (${headers.size})") {
                            headers.forEach { (k, v) ->
                                Text(
                                    "$k: $v",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                    detail?.body?.let { body ->
                        DetailSection("Corps de la requête") {
                            OutlinedCard {
                                Text(
                                    body,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                            if (detail.body_truncated > 0) {
                                Text(
                                    "Corps tronqué côté serveur (volumineux ou binaire).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (req.ip != null) {
                        DetailSection("IP — ${req.ip}") {
                            val sheet = state.requestIp
                            val intel = if (sheet != null) intelText(sheet.intel) else rowIpText(req)
                            if (intel.isNotBlank()) {
                                Text(intel, style = MaterialTheme.typography.bodySmall)
                            }
                            sheet?.let { s ->
                                Text(
                                    "${fmtInt(s.total)} requêtes de cette IP",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::closeRequest) { Text("Fermer") } },
        dismissButton = {
            if (state.requestIp != null) {
                TextButton(onClick = viewModel::openIpFromRequest) { Text("Fiche IP complète") }
            }
        },
    )
}

/** Paires « label — valeur » du détail, valeur sur la largeur restante. */
@Composable
private fun DetailLines(lines: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { (label, value) ->
            Row(Modifier.fillMaxWidth()) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(128.dp),
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Bloc du modal détail : séparateur, titre, contenu proprement dit. */
@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

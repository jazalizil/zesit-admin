package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficAlerts
import fr.zesit.admin.traffic.TrafficRequest
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.ALERTS_PAGE_SIZE
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel
import fr.zesit.admin.viewmodel.alertPageCount
import fr.zesit.admin.viewmodel.alertPageSlice
import fr.zesit.admin.viewmodel.bannableAlertIps

/**
 * Onglet « Alertes suspectes » : les requêtes suspectes de la fenêtre en
 * tableau paginé (côté client — le serveur ne pagine pas /alerts), un badge
 * « Bannie » sur les IP déjà coupées et le bannissement groupé « Tout
 * bannir » (dialogue de confirmation) des IP distinctes pas encore bannies.
 */
@Composable
internal fun AlertsTab(
    alerts: TrafficAlerts,
    state: TrafficUiState,
    viewModel: TrafficViewModel,
) {
    val bannedIps = state.bans?.bans?.mapTo(mutableSetOf()) { it.ip } ?: emptySet()
    val bannable = if (state.banAllBusy) emptyList() else bannableAlertIps(alerts.requests, bannedIps)
    val confirmBan = remember { mutableStateOf(false) }

    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Alertes suspectes — ${fmtInt(alerts.total)} sur la période",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (alerts.requests.size < alerts.total) {
                        Text(
                            "${fmtInt(alerts.requests.size)} premières chargées (le reste n'est pas disponible côté serveur)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                VariantOutlinedButton(
                    onClick = { confirmBan.value = true },
                    enabled = bannable.isNotEmpty() && !state.banAllBusy,
                    variant = OutlinedButtonVariant.DANGER,
                ) {
                    if (state.banAllBusy) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("${state.banAllDone} / ${state.banAllTotal}")
                    } else {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tout bannir · ${bannable.size}")
                    }
                }
            }

            if (alerts.requests.isEmpty()) {
                Text(
                    "Aucune requête suspecte sur la période.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // En-tête du tableau, colonnes partagées avec le journal.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Date", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(COL_TS))
                    Text("Méthode", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(COL_METHOD))
                    Text("Chemin", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(COL_PATH))
                    Text("IP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(COL_IP))
                    Text("Pays", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(COL_COUNTRY))
                    Text("Raison", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(COL_REASON))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val pages = alertPageCount(alerts.requests.size, ALERTS_PAGE_SIZE)
                val page = state.alertsPage.coerceIn(0, (pages - 1).coerceAtLeast(0))
                alertPageSlice(alerts.requests, page, ALERTS_PAGE_SIZE).forEach { req ->
                    AlertRow(req, banned = req.ip != null && req.ip in bannedIps, onClick = viewModel::openRequest)
                }
                // Pagination : découpe côté client des lignes chargées.
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(enabled = page > 0, onClick = { viewModel.setAlertsPage(page - 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Page précédente")
                    }
                    Text("Page ${page + 1} / $pages", style = MaterialTheme.typography.labelMedium)
                    IconButton(enabled = page < pages - 1, onClick = { viewModel.setAlertsPage(page + 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Page suivante")
                    }
                }
            }
        }
    }

    if (confirmBan.value) {
        AlertDialog(
            onDismissRequest = { confirmBan.value = false },
            title = { Text("Bannir ${bannable.size} IP ?") },
            text = {
                Text(
                    "Toutes les IP des alertes chargées qui ne sont pas déjà bannies seront coupées " +
                        "à la porte des sites par Caddy (raison « Requête suspecte »). " +
                        "Chacune reste débannissable depuis sa fiche IP ou la carte « IP bannies ».",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmBan.value = false
                    viewModel.banAllAlertIps()
                }) {
                    Text("Bannir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBan.value = false }) { Text("Annuler") }
            },
        )
    }
}

/** Alertes jamais chargées (appel best effort en échec) — dégradation simple. */
@Composable
internal fun AlertsUnavailableCard() {
    OutlinedCard {
        Text(
            "Alertes indisponibles — utilisez le bouton Rafraîchir du bandeau santé.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
        )
    }
}

/** Pastille « Bannie » : IP déjà coupée à la porte des sites (table bans). */
@Composable
private fun BannedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                RoundedCornerShape(4.dp),
            )
            .padding(horizontal = 5.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            Icons.Default.Block,
            contentDescription = "IP bannie",
            modifier = Modifier.size(10.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Text(
            "Bannie",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * Ligne d'alerte du tableau paginé : date, méthode, chemin, IP (badge
 * « Bannie »), pays et raison — clic = détail requête
 * ([RequestSheetDialog]).
 */
@Composable
private fun AlertRow(req: TrafficRequest, banned: Boolean, onClick: (TrafficRequest) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(req) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            req.ts.take(19).replace("T", " "),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(COL_TS),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(req.method, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(COL_METHOD), maxLines = 1)
        Text(
            req.path + (req.query?.let { "?$it" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(COL_PATH),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.weight(COL_IP),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                req.ip ?: "—",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (banned) BannedBadge()
        }
        Text(req.country_code ?: "—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(COL_COUNTRY), maxLines = 1)
        Text(
            "⚠ ${req.reason ?: "suspecte"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(COL_REASON),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    HorizontalDivider(Modifier.padding(top = 5.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

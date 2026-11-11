package fr.zesit.admin.ui.traffic

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficRequest
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.ui.theme.fieldColors
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/**
 * Onglet « Journal des requêtes » : tableau paginé des requêtes de la fenêtre
 * avec tri par colonne côté client et section « Filtres » repliable.
 *
 * Filtres du journal, tous repris en compte côté serveur (rechargement
 * débouncé) : recherche plein-texte, méthode et statut exacts (champs texte),
 * hôte (liste déroulante des hôtes vus), IP exacte, source
 * (honeypot/caddy access logs) et suspectes seules.
 */
@Composable
internal fun JournalTab(state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Section Filtres : repliée par défaut — le bouton porte le
            // nombre de filtres actifs, qui restent appliqués une fois repliés.
            val filtersOpen = rememberSaveable { mutableStateOf(false) }
            val activeFilters = countActiveJournalFilters(state)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VariantOutlinedButton(
                    onClick = { filtersOpen.value = !filtersOpen.value },
                    variant = OutlinedButtonVariant.ACCENT,
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (activeFilters > 0) "Filtres · $activeFilters" else "Filtres")
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        if (filtersOpen.value) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = viewModel::refreshJournal, enabled = !state.journalLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Rafraîchir le journal")
                }
                if (state.journalLoading) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
            Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filtersOpen.value) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.search,
                            onValueChange = viewModel::setSearch,
                            placeholder = { Text("Rechercher (path, IP, UA…)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            colors = fieldColors(),
                        )
                        OutlinedTextField(
                            value = state.method,
                            onValueChange = viewModel::setMethodFilter,
                            placeholder = { Text("Méthode (GET…)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(130.dp),
                            colors = fieldColors(),
                        )
                        OutlinedTextField(
                            value = state.status,
                            onValueChange = viewModel::setStatusFilter,
                            placeholder = { Text("Statut") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(88.dp),
                            colors = fieldColors(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Hôte : liste déroulante des hôtes réellement vus dans
                        // la fenêtre (/ti-api/hosts, top 100 par compteur).
                        HostDropdown(state, viewModel, Modifier.weight(1f))
                        OutlinedTextField(
                            value = state.ip,
                            onValueChange = viewModel::setIpFilter,
                            placeholder = { Text("IP") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(150.dp),
                            colors = fieldColors(),
                        )
                        VariantOutlinedButton(
                            onClick = viewModel::resetJournalFilters,
                            enabled = activeFilters > 0,
                            variant = OutlinedButtonVariant.DANGER,
                        ) {
                            Text("Réinitialiser")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.suspiciousOnly,
                            onClick = { viewModel.setSuspiciousOnly(!state.suspiciousOnly) },
                            label = { Text("Suspectes") },
                        )
                        FilterChip(
                            selected = state.source == null,
                            onClick = { viewModel.setSource(null) },
                            label = { Text("Toutes sources") },
                        )
                        FilterChip(
                            selected = state.source == "honeypot",
                            onClick = { viewModel.setSource("honeypot") },
                            label = { Text("honeypot") },
                        )
                        FilterChip(
                            selected = state.source == "caddy",
                            onClick = { viewModel.setSource("caddy") },
                            label = { Text("caddy") },
                        )
                    }
                }
            }
            state.journal?.let { journal ->
                Text(
                    "${fmtInt(journal.requests.size)} / ${fmtInt(journal.total)} requêtes — « Charger plus » étend les lignes, le tri s'applique aux lignes chargées",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortHeaderCell("Date", "ts", state.journalSort, viewModel::setJournalSort, Modifier.weight(COL_TS))
                    SortHeaderCell("Méthode", "method", state.journalSort, viewModel::setJournalSort, Modifier.width(COL_METHOD))
                    SortHeaderCell("Chemin", "path", state.journalSort, viewModel::setJournalSort, Modifier.weight(COL_PATH))
                    SortHeaderCell("Hôte", "host", state.journalSort, viewModel::setJournalSort, Modifier.weight(COL_HOST))
                    SortHeaderCell("IP", "ip", state.journalSort, viewModel::setJournalSort, Modifier.weight(COL_IP))
                    Text(
                        "Pays",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(COL_COUNTRY),
                    )
                    SortHeaderCell("Statut", "status", state.journalSort, viewModel::setJournalSort, Modifier.width(COL_STATUS))
                    Text(
                        "Source",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(COL_SOURCE),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                sortedRequests(journal.requests, state.journalSort).forEach { req ->
                    JournalTableRow(req, viewModel)
                }
                if (journal.requests.size < journal.total) {
                    VariantOutlinedButton(
                        onClick = viewModel::loadMore,
                        enabled = !state.loadingMore,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        if (state.loadingMore) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Charger plus")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Liste déroulante « Hôte » : bouton (choix courant ou « Tous les hôtes ») et
 * menu des hôtes de la fenêtre avec leur compteur de requêtes. L'entrée « Tous
 * les hôtes » (et « Réinitialiser ») vide le filtre.
 */
@Composable
private fun HostDropdown(state: TrafficUiState, viewModel: TrafficViewModel, modifier: Modifier = Modifier) {
    val open = remember { mutableStateOf(false) }
    Box(modifier) {
        VariantOutlinedButton(
            onClick = { open.value = true },
            variant = OutlinedButtonVariant.ACCENT,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                state.host.ifBlank { "Tous les hôtes" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(
            expanded = open.value,
            onDismissRequest = { open.value = false },
        ) {
            DropdownMenuItem(
                text = { Text("Tous les hôtes") },
                onClick = {
                    open.value = false
                    viewModel.setHostFilter("")
                },
            )
            state.hosts?.hosts?.forEach { h ->
                DropdownMenuItem(
                    text = { Text("${h.host} (${fmtInt(h.c)})") },
                    onClick = {
                        open.value = false
                        viewModel.setHostFilter(h.host)
                    },
                )
            }
        }
    }
}

/** En-tête de colonne triable : un clic bascule ascendant/descendant. */
@Composable
private fun SortHeaderCell(
    label: String,
    sortKey: String,
    current: String,
    onSort: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = current.substringBeforeLast("-") == sortKey
    val desc = current.substringAfterLast("-") == "desc"
    Text(
        if (active) "$label ${if (desc) "▼" else "▲"}" else label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.clickable { onSort(if (active && !desc) "$sortKey-desc" else "$sortKey-asc") },
    )
}

/** Ligne du journal : cellules mono alignées sur l'en-tête, clic = détail requête. */
@Composable
private fun JournalTableRow(req: TrafficRequest, viewModel: TrafficViewModel) {
    val path = req.path + (req.query?.let { "?$it" } ?: "")
    val suspicious = req.suspicious > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openRequest(req) },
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
            (if (suspicious) "⚠ " else "") + path,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(COL_PATH),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            req.host ?: "—",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(COL_HOST),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            req.ip ?: "—",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(COL_IP),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(req.country_code ?: "—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(COL_COUNTRY), maxLines = 1)
        Text(
            req.status?.toString() ?: "—",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(COL_STATUS),
            maxLines = 1,
        )
        Text(req.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(COL_SOURCE), maxLines = 1)
    }
    HorizontalDivider(Modifier.padding(top = 5.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/**
 * Tri des lignes chargées : les clés reprennent les paramètres du serveur
 * (id décroissant par défaut). Aucun appel réseau — le serveur pagine toujours
 * en id décroissant, le tri réordonne ce qui est affiché.
 */
private fun sortedRequests(list: List<TrafficRequest>, sort: String): List<TrafficRequest> {
    val col = sort.substringBeforeLast("-")
    val desc = sort.substringAfterLast("-") == "desc"
    val sorted = when (col) {
        "method" -> list.sortedBy { it.method }
        "path" -> list.sortedBy { it.path.lowercase() }
        "host" -> list.sortedBy { it.host.orEmpty().lowercase() }
        "ip" -> list.sortedBy { it.ip.orEmpty() }
        "status" -> list.sortedBy { it.status ?: -1 }
        else -> list.sortedBy { it.ts }
    }
    return if (desc) sorted.asReversed() else sorted
}

/**
 * Nombre de filtres actifs du journal : badge du bouton « Filtres », les
 * filtres restent appliqués même quand la section est repliée.
 */
private fun countActiveJournalFilters(st: TrafficUiState): Int = listOf(
    st.search.isNotBlank(),
    st.method.isNotBlank(),
    st.status.isNotBlank(),
    st.host.isNotBlank(),
    st.ip.isNotBlank(),
    st.source != null,
    st.suspiciousOnly,
).count { it }

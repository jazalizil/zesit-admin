package fr.zesit.admin.ui.traffic

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Button
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficIntel
import fr.zesit.admin.traffic.TrafficRequest
import fr.zesit.admin.traffic.TrafficStatsEnvelope
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.StatePanel
import fr.zesit.admin.ui.common.TrafficAuthPanel
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.ui.kpi.Chart
import fr.zesit.admin.ui.kpi.ChartAreaAmber
import fr.zesit.admin.ui.kpi.ChartCard
import fr.zesit.admin.ui.kpi.ChartZeroSlate
import fr.zesit.admin.ui.kpi.SeriesSpec
import fr.zesit.admin.ui.theme.filledButtonColors
import fr.zesit.admin.ui.theme.fieldColors
import fr.zesit.admin.viewmodel.ALERTS_PAGE_SIZE
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel
import fr.zesit.admin.viewmodel.alertPageCount
import fr.zesit.admin.viewmodel.alertPageSlice
import fr.zesit.admin.viewmodel.bannableAlertIps

/**
 * Section « Traffic » — dashboard d'analyse des données traffic-inspector
 * (zesit-vps/traffic-inspector, /ti-api — VPN-only) : santé du service,
 * KPIs, timeline, tops, alertes suspectes et journal filtrable, fiche IP.
 *
 * L'authentification vit ici (état non connecté) ; une fois chargée, le
 * bandeau expose un bouton Déconnexion (power).
 *
 * Composant « expect » : l'agencement par plateforme vit dans l'`actual`
 * (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultTrafficScreen].
 */
@Composable
expect fun TrafficScreen(
    viewModel: TrafficViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultTrafficScreen(
    viewModel: TrafficViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()

    when {
        // Serveur non configuré : panneau de connexion sur la page même.
        !state.configured -> TrafficAuthPanel(
            baseUrl = viewModel.env.trafficBaseUrlDefault,
            tokenAvailable = viewModel.hasSecretToken(),
            error = state.error,
            onConnect = viewModel::connect,
            modifier = modifier,
        )
        // Configuration présente mais rien de chargé : erreur ou chargement.
        state.stats == null -> when {
            state.error != null -> TrafficErrorState(state.error, viewModel, modifier)
            else -> StatePanel(modifier) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Analyse du trafic…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        else -> TrafficDashboard(state, viewModel, modifier)
    }
}

/** Erreur au chargement : message + Réessayer + Déconnexion. */
@Composable
private fun TrafficErrorState(error: String?, viewModel: TrafficViewModel, modifier: Modifier) {
    StatePanel(modifier) {
        Icon(
            Icons.Default.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            error ?: "Connexion à traffic-inspector impossible.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::reloadAll, colors = filledButtonColors()) {
                Text("Réessayer")
            }
            VariantOutlinedButton(onClick = viewModel::disconnect, variant = OutlinedButtonVariant.DANGER) {
                Text("Déconnexion")
            }
        }
    }
}

@Composable
private fun TrafficDashboard(state: TrafficUiState, viewModel: TrafficViewModel, modifier: Modifier) {
    val scroll = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthBar(state, viewModel)
                PeriodBar(state, viewModel)
                // Onglets : l'analyse (KPIs, tops, bannies), les alertes
                // suspectes (badge bannie, tout bannir, pagination) et le
                // journal (filtres + tableau triable).
                val tab = rememberSaveable { mutableStateOf(0) }
                TabRow(selectedTabIndex = tab.value) {
                    Tab(selected = tab.value == 0, onClick = { tab.value = 0 }, text = { Text("Analyse") })
                    Tab(
                        selected = tab.value == 1,
                        onClick = { tab.value = 1 },
                        text = { Text("Alertes suspectes") },
                    )
                    Tab(
                        selected = tab.value == 2,
                        onClick = { tab.value = 2 },
                        text = { Text("Journal des requêtes") },
                    )
                }
                when {
                    tab.value == 2 -> JournalTab(state, viewModel)
                    tab.value == 1 -> state.alerts
                        ?.let { AlertsTab(it, state, viewModel) }
                        ?: AlertsUnavailableCard()
                    state.stats != null -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatCards(state)
                        TimelineCard(state.stats)
                        TopsGrid(state, viewModel)
                        state.bans?.let { bans -> if (bans.total > 0) BansCard(bans, state, viewModel) }
                    }
                }
                state.error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    // Fiche IP (dialogue)
    if (state.ipLoading) {
        AlertDialog(
            onDismissRequest = viewModel::closeIp,
            title = { Text("Chargement de la fiche IP…") },
            text = { CircularProgressIndicator() },
            confirmButton = { TextButton(onClick = viewModel::closeIp) { Text("Fermer") } },
        )
    }
    state.ipSheet?.let { sheet ->
        IpSheetDialog(sheet, state, viewModel)
    }
    state.requestSheet?.let {
        RequestSheetDialog(state, viewModel)
    }
}

// --- Bandeau santé ---

@Composable
private fun HealthBar(state: TrafficUiState, viewModel: TrafficViewModel) {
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

// --- Période ---

private val PERIODS = listOf(
    24.0 to "24 h",
    168.0 to "7 jours",
    0.0 to "Tout",
)

@Composable
private fun PeriodBar(state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Période :", style = MaterialTheme.typography.bodyMedium)
                PERIODS.forEach { (hours, label) ->
                    FilterChip(
                        selected = state.hours == hours,
                        onClick = { viewModel.setHours(hours) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

// --- Cartes stats ---

@Composable
private fun StatCards(state: TrafficUiState) {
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
    // Grille responsive : 4 cartes desktop, empilées sur mobile.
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

// --- Timeline ---

@Composable
private fun TimelineCard(stats: TrafficStatsEnvelope) {
    val timeline = stats.stats.timeline
    if (timeline.isEmpty()) return
    // Sous-échantillonne si trop de points (24h = 24 barres ; 7j = 56 ; tout = plafonné).
    val bucket = ((timeline.size - 1) / 56 + 1).coerceAtLeast(1)
    val bars = timeline.chunked(bucket).map { chunk -> chunk.sumOf { it.c }.toDouble() }
    val xLabels = timeline.chunked(bucket).map { chunk ->
        chunk.firstOrNull()?.h?.substringAfter("T")?.padStart(2, '0') ?: ""
    }
    ChartCard(
        title = "Requêtes par ${if (bucket == 1) "heure" else "bloc de ${bucket}h"}",
        legend = listOf("Requêtes" to ChartAreaAmber),
    ) {
        Chart(
            xLabels = xLabels,
            bars = listOf(SeriesSpec(values = bars, color = ChartAreaAmber)),
            lines = emptyList(),
            zeroColor = ChartZeroSlate,
            height = 220.dp,
        )
    }
}

// --- Tops ---

@Composable
private fun TopsGrid(state: TrafficUiState, viewModel: TrafficViewModel) {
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

// --- Alertes suspectes (onglet) ---

/**
 * Onglet « Alertes suspectes » : les requêtes suspectes de la fenêtre en
 * tableau paginé (côté client — le serveur ne pagine pas /alerts), un badge
 * « Bannie » sur les IP déjà coupées et le bannissement groupé « Tout
 * bannir » (dialogue de confirmation) des IP distinctes pas encore bannies.
 */
@Composable
private fun AlertsTab(
    alerts: fr.zesit.admin.traffic.TrafficAlerts,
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
private fun AlertsUnavailableCard() {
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

// --- Journal (onglet : filtres + tableau triable) ---

/** Largeurs des colonnes du tableau (partagées en-tête/lignes pour l'alignement). */
private val COL_TS = 1.3f
private val COL_METHOD = 62.dp
private val COL_PATH = 2f
private val COL_HOST = 1.1f
private val COL_IP = 1.1f
private val COL_COUNTRY = 44.dp
private val COL_STATUS = 52.dp
private val COL_SOURCE = 74.dp

/** Colonne « Raison » du tableau des alertes. */
private val COL_REASON = 1.4f

/**
 * Filtres du journal, tous reprise en compte côté serveur (rechargement
 * débouncé) : recherche plein-texte, méthode et statut exacts (champs texte),
 * source (honeypot/caddy access logs) et suspectes seules.
 */
@Composable
private fun JournalTab(state: TrafficUiState, viewModel: TrafficViewModel) {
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

// --- Fiche IP ---

@Composable
private fun IpSheetDialog(
    sheet: fr.zesit.admin.traffic.TrafficIpSheet,
    state: TrafficUiState,
    viewModel: TrafficViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::closeIp,
        title = { Text("Fiche IP — ${sheet.ip}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val intel = sheet.intel
                Text(
                    intelText(intel).ifBlank { "Aucun enrichissement disponible." },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "${fmtInt(sheet.total)} requêtes de cette IP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                sheet.requests.take(5).forEach { req ->
                    Text(
                        listOfNotNull(
                            "${req.method} ${req.path.take(40)}",
                            req.host,
                            req.ts.take(19),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openRequest(req) },
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VariantOutlinedButton(
                    onClick = {
                        if (sheet.banned) viewModel.unbanIp(sheet.ip) else viewModel.banIp(sheet.ip)
                    },
                    enabled = sheet.ip !in state.banBusyIps,
                    variant = if (sheet.banned) OutlinedButtonVariant.ACCENT else OutlinedButtonVariant.DANGER,
                ) {
                    Icon(
                        Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (sheet.banned) "Débannir" else "Bannir")
                }
                TextButton(onClick = viewModel::closeIp) { Text("Fermer") }
            }
        },
    )
}

// --- IP bannies ---

@Composable
private fun BansCard(bans: fr.zesit.admin.traffic.TrafficBanList, state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "IP bannies — ${fmtInt(bans.total)} (coupées par Caddy)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            bans.bans.forEach { ban ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        ban.ip,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.openIp(ban.ip) },
                    )
                    Text(
                        listOfNotNull(ban.reason?.take(40), ban.created_at.take(10)).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    VariantOutlinedButton(
                        onClick = { viewModel.unbanIp(ban.ip) },
                        enabled = ban.ip !in state.banBusyIps,
                        variant = OutlinedButtonVariant.ACCENT,
                    ) {
                        Text("Débannir")
                    }
                }
            }
        }
    }
}

// --- Fiche détaillée requête (dialogue) ---

/**
 * Modal détail d'une requête : la ligne cliquée s'affiche d'emblée, complétée
 * dès que l'API répond par le détail brut (`/requests/<id>` : protocole, TLS,
 * headers, body stocké) et par la fiche IP de l'émetteur (géo, ASN, AbuseIPDB).
 * Contenu scrollable borné à l'espace du dialogue — pattern FindingsDialog
 * (security), filtres/sections hors de la fenêtre évités.
 */
@Composable
private fun RequestSheetDialog(state: TrafficUiState, viewModel: TrafficViewModel) {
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

/** Source de la requête : sondes honeypot (traffic.*) ou access logs caddy (sites réels). */
private fun sourceLabel(source: String): String = when (source) {
    "honeypot" -> "honeypot (traffic.*)"
    "caddy" -> "caddy (sites réels)"
    else -> source
}

/** Résumé de l'enrichissement IP servi par /ti-api/ip (géo, ASN, PTR, AbuseIPDB). */
private fun intelText(intel: TrafficIntel): String = listOfNotNull(
    intel.country?.let { c -> if (intel.city != null) "$c — ${intel.city}" else c },
    intel.as_org?.let { "AS${intel.asn ?: "?"} $it" },
    intel.ptr,
    intel.isp?.let { "FAI : $it" },
    intel.abuse_confidence?.let { "AbuseIPDB : $it% (${fmtInt(intel.abuse_reports ?: 0)} signalements)" },
    intel.abuse_usage,
    intel.abuse_emails.firstOrNull()?.let { "signaler : $it" },
).joinToString("\n")

/** Enrichissement réduit embarqué dans la ligne (tant que la fiche IP charge). */
private fun rowIpText(req: TrafficRequest): String = listOfNotNull(
    req.country?.let { c -> if (req.city != null) "$c — ${req.city}" else c } ?: req.country_code,
    req.as_org?.let { "AS${req.asn ?: "?"} $it" },
).joinToString("\n")

private fun fmtInt(n: Int): String = fr.zesit.admin.ui.kpi.fmtInt(n.toDouble())

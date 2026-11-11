package fr.zesit.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.zesit.admin.di.AppContainer
import fr.zesit.admin.traffic.TrafficApiDisabledException
import fr.zesit.admin.traffic.TrafficAuthException
import fr.zesit.admin.traffic.TrafficApiException
import fr.zesit.admin.traffic.TrafficHealth
import fr.zesit.admin.traffic.TrafficIpSheet
import fr.zesit.admin.traffic.TrafficQuery
import fr.zesit.admin.traffic.TrafficRequest
import fr.zesit.admin.traffic.TrafficRequestDetail
import fr.zesit.admin.traffic.TrafficRequestList
import fr.zesit.admin.traffic.TrafficAlerts
import fr.zesit.admin.traffic.TrafficBanList
import fr.zesit.admin.traffic.TrafficHostList
import fr.zesit.admin.traffic.TrafficStatsEnvelope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

data class TrafficUiState(
    val configured: Boolean = false,
    /** Dernière réponse /ti-api/health (api_enabled = TI_API_TOKEN configuré). */
    val health: TrafficHealth? = null,
    /** Fenêtre d'analyse en heures : 24, 168 ou 0 (= tout). */
    val hours: Double = 24.0,
    val stats: TrafficStatsEnvelope? = null,
    val alerts: TrafficAlerts? = null,
    val journal: TrafficRequestList? = null,
    // Filtres du journal
    val search: String = "",
    /** null = toutes sources ; "honeypot" ou "caddy". */
    val source: String? = null,
    val suspiciousOnly: Boolean = false,
    /** Filtre méthode exact (GET, POST, …) — vide = toutes. */
    val method: String = "",
    /** Filtre statut HTTP exact (200, 404, …) — vide = tous. */
    val status: String = "",
    /** Filtre hôte partiel, insensible à la casse — vide = tous. */
    val host: String = "",
    /** Hôtes distincts de la fenêtre (liste déroulante « Hôte ») — best effort. */
    val hosts: TrafficHostList? = null,
    /** Filtre IP exacte — vide = toutes. */
    val ip: String = "",
    /** Tri du journal (côté client, sur les lignes chargées) : <colonne>-asc|desc. */
    val journalSort: String = "ts-desc",
    val ipSheet: TrafficIpSheet? = null,
    val ipLoading: Boolean = false,
    /** IP bannies (table bans de traffic-inspector) — coupées à la porte par Caddy. */
    val bans: TrafficBanList? = null,
    /** Page courante de l'onglet Alertes (pagination côté client, 0-based). */
    val alertsPage: Int = 0,
    /** Page courante de la carte « IP bannies » (pagination côté client, 0-based). */
    val bansPage: Int = 0,
    /** Bannissement groupé des IP des alertes en cours (« Tout bannir »). */
    val banAllBusy: Boolean = false,
    /** Progression du bannissement groupé : IP traitées / IP à bannir. */
    val banAllDone: Int = 0,
    val banAllTotal: Int = 0,
    /** IP bannies/débannies en attente de réponse (bouton désactivé). */
    val banBusyIps: Set<String> = emptySet(),
    /** Ligne du journal/des alertes sélectionnée — ouvre le modal détail requête. */
    val requestSheet: TrafficRequest? = null,
    /** Détail brut de la requête sélectionnée (headers + body) — null tant que chargé, absent côté serveur ou en échec. */
    val requestDetail: TrafficRequestDetail? = null,
    /** Fiche IP de la requête sélectionnée — null si IP inconnue ou en échec. */
    val requestIp: TrafficIpSheet? = null,
    /** Chargement du détail et de la fiche IP de la requête sélectionnée. */
    val requestLoading: Boolean = false,
    val loading: Boolean = false,
    val journalLoading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
)

/**
 * Dashboard d'analyse du trafic web — consomme l'API JSON traffic-inspector
 * (`/ti-api`, zesit-vps/traffic-inspector, VPN-only). Réglages de connexion
 * (URL + token statique TI_API_TOKEN) édités depuis la page même : la moindre
 * modification des réglages relance le chargement complet.
 */
@OptIn(FlowPreview::class)
class TrafficViewModel(private val container: AppContainer) : ViewModel() {

    private val api get() = container.trafficApi

    private val _uiState = MutableStateFlow(TrafficUiState())
    val uiState: StateFlow<TrafficUiState> = _uiState.asStateFlow()

    /** Réglages enregistrés (pré-remplissage du panneau de connexion). */
    val settings get() = container.settingsRepository.appSettings

    /** Environnement d'exécution (plateforme, valeurs par défaut communes). */
    val env get() = container.env


    /** (baseUrl, token) courants — toute modification relance le chargement. */
    private var currentConfig: Pair<String, String>? = null

    /** L'auto-configuration ne s'applique qu'une fois par session : une Déconnexion explicite reste effective jusqu'au prochain lancement. */
    private var autoConfigAttempted = false

    /** Filtres du journal acheminés au pipeline de rechargement débouncé. */
    private data class JournalFilters(
        val search: String,
        val source: String?,
        val suspiciousOnly: Boolean,
        val method: String,
        val status: String,
        val host: String,
        val ip: String,
    )

    /** Pipeline des filtres du journal (recherche débouncée). */
    private val journalFilters = MutableStateFlow(JournalFilters("", null, false, "", "", "", ""))

    /** Applique les filtres courants de l'état au pipeline (rechargement débouncé). */
    private fun pushJournalFilters() {
        val st = _uiState.value
        journalFilters.value = JournalFilters(
            st.search, st.source, st.suspiciousOnly, st.method, st.status, st.host, st.ip,
        )
    }

    private var loadJob: Job? = null
    private var journalJob: Job? = null
    private var requestJob: Job? = null

    init {
        viewModelScope.launch {
            container.settingsRepository.appSettings.collectLatest { s ->
                // Auto-configuration (une fois par session) : si rien n'est saisi
                // mais que l'app dispose du token TI (env plateforme installé
                // dans les secrets), on branche l'URL par défaut de l'env — la
                // page se connecte seule.
                if (!autoConfigAttempted && !s.isTrafficConfigured) {
                    val token = container.secrets.trafficApiToken()
                    if (!token.isNullOrBlank()) {
                        autoConfigAttempted = true
                        container.settingsRepository.save(
                            s.copy(trafficBaseUrl = container.env.trafficBaseUrlDefault),
                        )
                        return@collectLatest
                    }
                }
                // Le token vient des secrets (installés depuis l'env plateforme).
                val cfg = s.normalizedTrafficBaseUrl to container.secrets.trafficApiToken().orEmpty()
                if (cfg != currentConfig) {
                    currentConfig = cfg
                    if (cfg.first.isBlank()) {
                        _uiState.value = TrafficUiState()
                    } else {
                        // Configuré dès maintenant : la page affiche le chargement
                        // (et non le panneau de connexion) pendant le premier appel.
                        _uiState.value = _uiState.value.copy(configured = true)
                        reloadAll()
                    }
                }
            }
        }
        viewModelScope.launch {
            journalFilters.debounce(400).collectLatest {
                // Recharger le journal à chaque changement de filtre (si connecté).
                if (_uiState.value.stats != null) loadJournal()
            }
        }
    }

    // --- Connexion / déconnexion ---

    /** Connexion depuis la page Traffic : URL et token viennent de l'environnement (aucune saisie). */
    fun connect() {
        val current = container.settingsRepository.appSettings.value
        container.settingsRepository.save(
            current.copy(trafficBaseUrl = container.env.trafficBaseUrlDefault.trim().trimEnd('/')),
        )
    }

    /** true si le token TI est disponible (installé depuis l'environnement). */
    fun hasSecretToken(): Boolean = !container.secrets.trafficApiToken().isNullOrBlank()

    /** Déconnexion (bouton power) : efface les réglages traffic-inspector. */
    fun disconnect() {
        val current = container.settingsRepository.appSettings.value
        container.settingsRepository.save(
            current.copy(trafficBaseUrl = ""),
        )
    }

    // --- Filtres ---

    fun setHours(hours: Double) {
        if (_uiState.value.hours == hours) return
        _uiState.value = _uiState.value.copy(hours = hours)
        reloadAll()
    }

    fun setSearch(search: String) {
        if (_uiState.value.search == search) return
        _uiState.value = _uiState.value.copy(search = search)
        pushJournalFilters()
    }

    fun setSource(source: String?) {
        if (_uiState.value.source == source) return
        _uiState.value = _uiState.value.copy(source = source)
        pushJournalFilters()
    }

    fun setSuspiciousOnly(on: Boolean) {
        if (_uiState.value.suspiciousOnly == on) return
        _uiState.value = _uiState.value.copy(suspiciousOnly = on)
        pushJournalFilters()
    }

    fun setMethodFilter(method: String) {
        if (_uiState.value.method == method) return
        _uiState.value = _uiState.value.copy(method = method)
        pushJournalFilters()
    }

    fun setStatusFilter(status: String) {
        if (_uiState.value.status == status) return
        _uiState.value = _uiState.value.copy(status = status)
        pushJournalFilters()
    }

    fun setHostFilter(host: String) {
        if (_uiState.value.host == host) return
        _uiState.value = _uiState.value.copy(host = host)
        pushJournalFilters()
    }

    fun setIpFilter(ip: String) {
        if (_uiState.value.ip == ip) return
        _uiState.value = _uiState.value.copy(ip = ip)
        pushJournalFilters()
    }

    /** Efface tous les filtres du journal (un seul rechargement débouncé). */
    fun resetJournalFilters() {
        _uiState.value = _uiState.value.copy(
            search = "", source = null, suspiciousOnly = false,
            method = "", status = "", host = "", ip = "",
        )
        pushJournalFilters()
    }

    /**
     * Tri du journal : purement client — les lignes chargées sont réordonnées,
     * aucun appel réseau (le serveur pagine toujours en id décroissant).
     */
    fun setJournalSort(sort: String) {
        if (_uiState.value.journalSort == sort) return
        _uiState.value = _uiState.value.copy(journalSort = sort)
    }

    fun loadMore() {
        val journal = _uiState.value.journal ?: return
        if (_uiState.value.loadingMore) return
        val base = currentConfig ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingMore = true)
            try {
                val query = TrafficQuery(
                    hours = _uiState.value.hours,
                    limit = PAGE_SIZE,
                    offset = journal.requests.size,
                    ip = _uiState.value.ip.trim().ifBlank { null },
                    method = _uiState.value.method.trim().ifBlank { null }?.uppercase(),
                    source = _uiState.value.source,
                    suspicious = if (_uiState.value.suspiciousOnly) 1 else null,
                    status = _uiState.value.status.trim().toIntOrNull(),
                    host = _uiState.value.host.trim().ifBlank { null },
                    search = _uiState.value.search.ifBlank { null },
                )
                val more = api.requests(base.first, base.second, query)
                _uiState.value = _uiState.value.copy(
                    journal = journal.copy(
                        requests = journal.requests + more.requests,
                        limit = journal.requests.size + more.requests.size,
                    ),
                    loadingMore = false,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loadingMore = false, error = friendly(e))
            }
        }
    }

    // --- Fiche IP ---

    fun openIp(ip: String) {
        val base = currentConfig ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(ipLoading = true)
            try {
                val sheet = api.ip(base.first, base.second, ip)
                _uiState.value = _uiState.value.copy(ipSheet = sheet, ipLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(ipLoading = false, error = friendly(e))
            }
        }
    }

    fun closeIp() {
        _uiState.value = _uiState.value.copy(ipSheet = null)
    }

    /**
     * Bannit une IP (fiche IP, carte des bannies) : coupée par Caddy à la
     * porte de tous les sites qui importent le snippet ban_check (n'est plus
     * capturée par le honeypot). La fiche ouverte et la liste suivent.
     */
    fun banIp(ip: String, reason: String? = null) {
        val base = currentConfig ?: return
        if (ip in _uiState.value.banBusyIps) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(banBusyIps = _uiState.value.banBusyIps + ip)
            try {
                api.banIp(base.first, base.second, ip, reason?.takeIf { it.isNotBlank() })
                val sheet = _uiState.value.ipSheet
                _uiState.value = _uiState.value.copy(
                    banBusyIps = _uiState.value.banBusyIps - ip,
                    ipSheet = sheet?.takeIf { it.ip == ip }?.copy(banned = true) ?: sheet,
                )
                refreshBans(base)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(banBusyIps = _uiState.value.banBusyIps - ip, error = friendly(e))
            }
        }
    }

    /** Débannit une IP — idempotent (404 = déjà débannie). */
    fun unbanIp(ip: String) {
        val base = currentConfig ?: return
        if (ip in _uiState.value.banBusyIps) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(banBusyIps = _uiState.value.banBusyIps + ip)
            try {
                api.unbanIp(base.first, base.second, ip)
                val sheet = _uiState.value.ipSheet
                _uiState.value = _uiState.value.copy(
                    banBusyIps = _uiState.value.banBusyIps - ip,
                    ipSheet = sheet?.takeIf { it.ip == ip }?.copy(banned = false) ?: sheet,
                )
                refreshBans(base)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(banBusyIps = _uiState.value.banBusyIps - ip, error = friendly(e))
            }
        }
    }

    /**
     * Bannit toutes les IP bannissables des alertes chargées (distinctes, non
     * déjà bannies) — coupées par Caddy à la porte des sites, raisons
     * « Requête suspecte ». Best effort par IP : les échecs sont comptés dans
     * l'erreur, la liste des bannies est rafraîchie à la fin.
     */
    fun banAllAlertIps() {
        val base = currentConfig ?: return
        val st = _uiState.value
        if (st.banAllBusy) return
        val banned = st.bans?.bans?.mapTo(mutableSetOf()) { it.ip } ?: emptySet()
        val ips = bannableAlertIps(st.alerts?.requests.orEmpty(), banned)
        if (ips.isEmpty()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(banAllBusy = true, banAllDone = 0, banAllTotal = ips.size)
            var failed = 0
            ips.forEachIndexed { i, ip ->
                try {
                    api.banIp(base.first, base.second, ip, BAN_ALL_REASON)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed++
                }
                _uiState.value = _uiState.value.copy(banAllDone = i + 1)
            }
            refreshBans(base)
            _uiState.value = _uiState.value.copy(banAllBusy = false)
            if (failed > 0) {
                _uiState.value = _uiState.value.copy(error = "$failed bannissement(s) en échec — voir la carte « IP bannies » et relancer au besoin.")
            }
        }
    }

    /** Page de l'onglet Alertes (0-based), bornée aux pages réellement chargées. */
    fun setAlertsPage(page: Int) {
        val loaded = _uiState.value.alerts?.requests?.size ?: 0
        val clamped = page.coerceIn(0, (pageCount(loaded, ALERTS_PAGE_SIZE) - 1).coerceAtLeast(0))
        if (_uiState.value.alertsPage == clamped) return
        _uiState.value = _uiState.value.copy(alertsPage = clamped)
    }

    /** Page de la carte « IP bannies » (0-based), bornée aux pages présentes. */
    fun setBansPage(page: Int) {
        val loaded = _uiState.value.bans?.bans?.size ?: 0
        val clamped = page.coerceIn(0, (pageCount(loaded, BANS_PAGE_SIZE) - 1).coerceAtLeast(0))
        if (_uiState.value.bansPage == clamped) return
        _uiState.value = _uiState.value.copy(bansPage = clamped)
    }

    /** Hôtes de la fenêtre pour la liste déroulante — best effort (endpoint
     *  absent du serveur déployé tant que vibe/ban-ips n'est pas mergé). */
    private suspend fun refreshHosts(base: Pair<String, String>) {
        try {
            val hosts = api.hosts(base.first, base.second, _uiState.value.hours)
            _uiState.value = _uiState.value.copy(hosts = hosts)
        } catch (_: Exception) {
            // best effort : rechargée au prochain refresh
        }
    }

    private suspend fun refreshBans(base: Pair<String, String>) {
        try {
            val bans = api.bans(base.first, base.second)
            _uiState.value = _uiState.value.copy(bans = bans)
        } catch (_: Exception) {
            // best effort : le prochain refresh ramènera la liste
        }
    }

    // --- Détail requête (modal) ---

    /**
     * Ouvre le modal détail d'une requête : charge en parallèle le détail brut
     * (`/requests/<id>` : headers, body store) et la fiche IP (`/ip/<ip>`).
     * Chaque appel est au mieux : le modal affiche d'emblée la ligne cliquée et
     * se remplit au retour, sections absentes si l'API échoue.
     */
    fun openRequest(req: TrafficRequest) {
        val base = currentConfig ?: return
        requestJob?.cancel()
        requestJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                requestSheet = req,
                requestDetail = null,
                requestIp = null,
                requestLoading = true,
            )
            coroutineScope {
                val detail = async { bestEffort { api.request(base.first, base.second, req.id) } }
                val ip = async { bestEffort { req.ip?.let { api.ip(base.first, base.second, it, REQUEST_IP_LIMIT) } } }
                _uiState.value = _uiState.value.copy(
                    requestDetail = detail.await(),
                    requestIp = ip.await(),
                    requestLoading = false,
                )
            }
        }
    }

    fun closeRequest() {
        requestJob?.cancel()
        _uiState.value = _uiState.value.copy(requestSheet = null, requestDetail = null, requestIp = null)
    }

    /**
     * Ouvre la fiche IP complète (modal dédié) depuis le détail d'une requête,
     * en réutilisant la fiche déjà chargée — le modal requête se referme.
     */
    fun openIpFromRequest() {
        val sheet = _uiState.value.requestIp ?: return
        requestJob?.cancel()
        _uiState.value = _uiState.value.copy(
            ipSheet = sheet,
            requestSheet = null,
            requestDetail = null,
            requestIp = null,
        )
    }

    /** Appel API au mieux : null en cas d'échec, mais laisse passer l'annulation. */
    private suspend fun <T : Any> bestEffort(block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    // --- Chargements ---

    /** Recharge santé + stats + alertes ; le journal suit via les filtres. */
    fun reloadAll() {
        val base = currentConfig ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            try {
                val health = api.health(base.first)
                if (!health.ok || !health.api_enabled) {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        error = if (health.api_enabled) {
                            "traffic-inspector signale un problème (${if (health.secrets_captured) "" else "secrets non capturés"})."
                        } else {
                            "API /ti-api désactivée côté serveur (TI_API_TOKEN vide)."
                        },
                    )
                    return@launch
                }
                val hours = _uiState.value.hours
                val stats = api.stats(base.first, base.second, hours)

                // Le journal rejoue les filtres courants dès que les stats sont là
                // (le collect des filtres ne se réveille pas seul si rien n'a changé).
                _uiState.value = _uiState.value.copy(
                    configured = true,
                    loading = false,
                    health = health,
                    stats = stats,
                )
                loadJournal()

                try {
                    val alerts = api.alerts(base.first, base.second, hours, limit = ALERTS_LIMIT)
                    _uiState.value = _uiState.value.copy(alerts = alerts, alertsPage = 0)
                } catch (_: Exception) {
                    // best effort : les alertes se rechargeront au prochain refresh
                }

                try {
                    val bans = api.bans(base.first, base.second)
                    _uiState.value = _uiState.value.copy(bans = bans, bansPage = 0)
                } catch (_: Exception) {
                    // best effort : la liste des bannies se rechargera au prochain refresh
                }

                refreshHosts(base)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = friendly(e))
            }
        }
    }

    /**
     * Rafraîchit le journal en rejouant les filtres courants (retour à la
     * première page) — sans toucher au reste du dashboard.
     */
    fun refreshJournal() {
        val base = currentConfig ?: return
        loadJournal()
        viewModelScope.launch { refreshHosts(base) }
    }

    private fun loadJournal() {
        val base = currentConfig ?: return
        journalJob?.cancel()
        journalJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(journalLoading = true)
            try {
                val query = TrafficQuery(
                    hours = _uiState.value.hours,
                    limit = PAGE_SIZE,
                    offset = 0,
                    ip = _uiState.value.ip.trim().ifBlank { null },
                    method = _uiState.value.method.trim().ifBlank { null }?.uppercase(),
                    source = _uiState.value.source,
                    suspicious = if (_uiState.value.suspiciousOnly) 1 else null,
                    status = _uiState.value.status.trim().toIntOrNull(),
                    host = _uiState.value.host.trim().ifBlank { null },
                    search = _uiState.value.search.ifBlank { null },
                )
                val list = api.requests(base.first, base.second, query)
                _uiState.value = _uiState.value.copy(journal = list, journalLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(journalLoading = false, error = friendly(e))
            }
        }
    }

    private fun friendly(e: Exception): String = when (e) {
        is TrafficApiDisabledException -> e.message ?: "API /ti-api désactivée côté serveur."
        is TrafficAuthException ->
            if (container.secrets.trafficApiToken() == null) {
                "Aucun token TI dans l'environnement : lancez l'app avec la variable " +
                    "TI_API_TOKEN définie (export TI_API_TOKEN=… puis relancez), valeur du " +
                    "TI_API_TOKEN du .env du VPS."
            } else {
                e.message ?: "Token traffic-inspector refusé (401) — TI_API_TOKEN ne correspond pas à celui du serveur."
            }
        is TrafficApiException -> e.message ?: "Erreur de l'API traffic-inspector."
        else -> e.message ?: "Connexion à traffic-inspector impossible."
    }

    private companion object {
        const val PAGE_SIZE = 50

        /** Requêtes récupérées sur la fiche IP embarquée du modal requête. */
        const val REQUEST_IP_LIMIT = 10

        /** Alertes chargées par rechargement : la pagination de l'onglet est
         *  côté client (le serveur ne pagine pas /alerts), on élargit la fenêtre
         *  pour donner de la matière aux pages (plafond serveur : 1000). */
        const val ALERTS_LIMIT = 500

        /** Raison enregistrée pour chaque IP du bannissement groupé. */
        const val BAN_ALL_REASON = "Requête suspecte"
    }
}

/** Taille de page de l'onglet Alertes (découpe côté client des lignes chargées). */
internal const val ALERTS_PAGE_SIZE = 20

/** Taille de page de la carte « IP bannies » de l'onglet Analyse. */
internal const val BANS_PAGE_SIZE = 15

/**
 * IP bannissables des alertes chargées (« Tout bannir ») : distinctes, non
 * nulles, pas déjà bannies — dans l'ordre de première apparition.
 */
internal fun bannableAlertIps(requests: List<TrafficRequest>, banned: Set<String>): List<String> {
    val seen = LinkedHashSet<String>()
    requests.forEach { r -> r.ip?.takeIf { it !in banned }?.let { seen.add(it) } }
    return seen.toList()
}

/** Nombre de pages d'une liste paginée côté client (0 ligne → 0 page). */
internal fun pageCount(loaded: Int, pageSize: Int): Int =
    if (pageSize <= 0 || loaded <= 0) 0 else (loaded + pageSize - 1) / pageSize

/** Lignes de la page demandée (0-based) — vide si hors bornes. */
internal fun <T> pageSlice(items: List<T>, page: Int, pageSize: Int): List<T> =
    if (page < 0 || pageSize <= 0) emptyList() else items.drop(page * pageSize).take(pageSize)

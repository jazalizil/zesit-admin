package fr.zesit.admin.ui.traffic

import fr.zesit.admin.traffic.TrafficIntel
import fr.zesit.admin.traffic.TrafficRequest

/**
 * Formatage et petits libellés de la page Traffic : compteurs, source des
 * requêtes et résumés d'enrichissement IP.
 */

/** Compteur : délègue au formateur KPI (1 234). */
internal fun fmtInt(n: Int): String = fr.zesit.admin.ui.kpi.fmtInt(n.toDouble())

/** Source de la requête : sondes honeypot (traffic.*) ou access logs caddy (sites réels). */
internal fun sourceLabel(source: String): String = when (source) {
    "honeypot" -> "honeypot (traffic.*)"
    "caddy" -> "caddy (sites réels)"
    else -> source
}

/** Résumé de l'enrichissement IP servi par /ti-api/ip (géo, ASN, PTR, AbuseIPDB). */
internal fun intelText(intel: TrafficIntel): String = listOfNotNull(
    intel.country?.let { c -> if (intel.city != null) "$c — ${intel.city}" else c },
    intel.as_org?.let { "AS${intel.asn ?: "?"} $it" },
    intel.ptr,
    intel.isp?.let { "FAI : $it" },
    intel.abuse_confidence?.let { "AbuseIPDB : $it% (${fmtInt(intel.abuse_reports ?: 0)} signalements)" },
    intel.abuse_usage,
    intel.abuse_emails.firstOrNull()?.let { "signaler : $it" },
).joinToString("\n")

/** Enrichissement réduit embarqué dans la ligne (tant que la fiche IP charge). */
internal fun rowIpText(req: TrafficRequest): String = listOfNotNull(
    req.country?.let { c -> if (req.city != null) "$c — ${req.city}" else c } ?: req.country_code,
    req.as_org?.let { "AS${req.asn ?: "?"} $it" },
).joinToString("\n")

/**
 * Abscisse de la timeline : « 2025-06-01T12 » → « 01/06 12h » (jour/mois +
 * heure). La fenêtre couvre plusieurs jours (7j/tout) : l'heure seule est
 * ambiguë, la date seule perd l'heure — les deux, compact.
 */
internal fun fmtTimelineHour(h: String): String {
    val date = h.substringBefore("T")
    val hour = h.substringAfter("T", "00").padStart(2, '0')
    val parts = date.split("-")
    if (parts.size != 3) return h
    return "${parts[2]}/${parts[1]} ${hour}h"
}

/** Infobulle de la timeline : « 2025-06-01T12 » → « 01/06/2025 à 12h » (date complète). */
internal fun fmtTimelineHourFull(h: String): String {
    val date = h.substringBefore("T")
    val hour = h.substringAfter("T", "00").padStart(2, '0')
    val parts = date.split("-")
    if (parts.size != 3) return h
    val (year, month, day) = parts
    return "$day/$month/$year à ${hour}h"
}

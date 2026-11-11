package fr.zesit.admin.ui.security

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Petits helpers de la page Sécurité : libellés, ordre et couleurs par
 * sévérité, formatage des compteurs.
 */

/** Libellé court par sévérité : CRITICAL -> CRIT, HIGH -> HIGH, MEDIUM -> MED, LOW -> LOW. */
internal fun sevShort(severity: String): String = when (severity.uppercase()) {
    "CRITICAL" -> "CRIT"
    "HIGH" -> "HIGH"
    "MEDIUM" -> "MED"
    "LOW" -> "LOW"
    else -> "?"
}

/** Ordre de tri des sévérités (CRITICAL < HIGH < MEDIUM < LOW). */
internal fun orderOf(severity: String): Int = when (severity.uppercase()) {
    "CRITICAL" -> 0
    "HIGH" -> 1
    "MEDIUM" -> 2
    "LOW" -> 3
    else -> 4
}

/** Couleur par sévérité (les basses restent neutres). */
@Composable
internal fun severityColor(severity: String?): Color = when (severity?.uppercase()) {
    "CRITICAL" -> MaterialTheme.colorScheme.error
    "HIGH" -> Color(0xFFE65100)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Compteur : délègue au formateur KPI (1 234). */
internal fun fmtInt(n: Int): String = fr.zesit.admin.ui.kpi.fmtInt(n.toDouble())

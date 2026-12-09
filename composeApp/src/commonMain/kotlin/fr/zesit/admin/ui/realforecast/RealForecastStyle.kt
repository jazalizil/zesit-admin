package fr.zesit.admin.ui.realforecast

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import fr.zesit.admin.ui.kpi.ChartZeroSlate

/**
 * Palette et petits helpers de la page Réel / Prévisionnel : couleurs des
 * encarts d'alerte (ambre/rouge), tons écart, couleur « prévu » des
 * graphiques, style d'en-tête de tableau et formatage court des dates.
 */
internal val AlertAmberBg = Color(0xFFFFFBEB)
internal val AlertAmberBorder = Color(0xFFFCD34D)
internal val AlertAmberText = Color(0xFF92400E)
internal val AlertRedBg = Color(0xFFFEF2F2)
internal val AlertRedBorder = Color(0xFFFECACA)
internal val AlertRedText = Color(0xFF991B1B)
internal val GoodEmerald = Color(0xFF059669)
internal val BadRed = Color(0xFFDC2626)

/** Barre « prévu » des graphiques comparatifs. */
internal val BarPrevu = ChartZeroSlate

/** Style des en-têtes de colonnes des tableaux (détail, mapping). */
@Composable
internal fun headerStyle(): TextStyle = MaterialTheme.typography.labelSmall

/** "2026-11-07" -> "07/11" (web : toLocaleDateString fr, 2 chiffres). */
internal fun fmtDay(iso: String): String {
    val parts = iso.take(10).split('-')
    if (parts.size != 3) return iso
    return "${parts[2]}/${parts[1]}"
}

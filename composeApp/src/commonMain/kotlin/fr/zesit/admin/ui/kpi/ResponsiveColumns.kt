package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Grille responsive par lignes de colonnes (BoxWithConstraints, non lazy car
 * scroll global) : découpe les items en rangées de la largeur disponible,
 * colonnes manquantes comblées par des Spacers pour garder les largeurs.
 */
@Composable
internal fun <T> ResponsiveColumns(
    items: List<T>,
    minColumnWidth: Dp,
    maxColumns: Int = 4,
    itemContent: @Composable (T) -> Unit,
) {
    BoxWithConstraints {
        val cols = (maxWidth / minColumnWidth).toInt().coerceIn(1, maxColumns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.chunked(cols).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { item ->
                        Box(Modifier.weight(1f)) { itemContent(item) }
                    }
                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

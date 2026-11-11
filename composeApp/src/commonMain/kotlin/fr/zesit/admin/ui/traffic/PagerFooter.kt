package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Pied de pagination partagé des listes (alertes suspectes, IP bannies) :
 * « ‹ Page X / Y › », boutons bornés, masqué quand tout tient sur une page.
 */
@Composable
internal fun PagerFooter(
    page: Int,
    pages: Int,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pages <= 1) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(enabled = page > 0, onClick = { onPage(page - 1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Page précédente")
        }
        Text("Page ${page + 1} / $pages", style = MaterialTheme.typography.labelMedium)
        IconButton(enabled = page < pages - 1, onClick = { onPage(page + 1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Page suivante")
        }
    }
}

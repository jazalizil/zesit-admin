package fr.zesit.admin.ui.notifications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.model.Notification
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

/**
 * Carte d'une notification reçue (historique local) : titre + priorité,
 * message, heure locale et tags.
 */
@Composable
internal fun NotificationCard(notif: Notification) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    notif.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                PriorityBadge(notif.priority)
            }
            if (notif.message.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(notif.message, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatTime(notif.time),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                notif.tags.forEach { tag ->
                    Spacer(Modifier.weight(1f / (notif.tags.size + 1)))
                    AssistChip(onClick = {}, label = { Text(tag, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
    }
}

/** Badge de priorité ntfy : 5 = MAX, 4 = HIGH, 1/2 = LOW (rien sinon). */
@Composable
private fun PriorityBadge(priority: Int) {
    val (label, color) = when (priority) {
        5 -> "MAX" to Color(0xFFE5484D)
        4 -> "HIGH" to Color(0xFFF76B15)
        1, 2 -> "LOW" to Color(0xFF6E7681)
        else -> null to Color.Transparent
    }
    if (label != null) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@OptIn(kotlin.time.ExperimentalTime::class)
private fun formatTime(epochSeconds: Long): String {
    val dt = Instant.fromEpochSeconds(epochSeconds).toLocalDateTime(TimeZone.currentSystemDefault())
    fun pad(n: Int) = n.toString().padStart(2, '0')
    return "${pad(dt.day)}/${pad(dt.month.number)}/${dt.year} ${pad(dt.hour)}:${pad(dt.minute)}"
}

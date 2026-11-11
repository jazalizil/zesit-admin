package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.MedusaComparison
import fr.zesit.admin.ui.kpi.fmtDec1
import fr.zesit.admin.ui.kpi.fmtInt
import kotlin.math.abs

/** Largeurs des colonnes numériques du tableau détaillé. */
private val TableColFormat = 80.dp
private val TableColNum = 84.dp
private val TableColPct = 80.dp

/**
 * Tableau détaillé de la comparaison par format × canal : prévu, réel, écart
 * et écart % (vert/rouge selon la tolérance ±10 %).
 */
@Composable
internal fun DetailTable(comparison: MedusaComparison) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(Modifier.padding(horizontal = 16.dp)) {
                Text("Format", style = headerStyle(), modifier = Modifier.width(TableColFormat))
                Text("Canal", style = headerStyle(), modifier = Modifier.weight(1f))
                Text("Prévu", style = headerStyle(), textAlign = TextAlign.End, modifier = Modifier.width(TableColNum))
                Text("Réel", style = headerStyle(), textAlign = TextAlign.End, modifier = Modifier.width(TableColNum))
                Text("Écart", style = headerStyle(), textAlign = TextAlign.End, modifier = Modifier.width(TableColNum))
                Text("Écart %", style = headerStyle(), textAlign = TextAlign.End, modifier = Modifier.width(TableColPct))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            comparison.byFormatChannel.forEach { r ->
                val ok = r.ecartPct?.let { abs(it) <= 10 }
                val ecartColor = when {
                    ok == null -> MaterialTheme.colorScheme.onSurface
                    ok -> GoodEmerald
                    else -> BadRed
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${r.format} cl", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(TableColFormat))
                    Text(r.canal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(fmtInt(r.prevu), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(TableColNum))
                    Text(fmtInt(r.reel), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(TableColNum))
                    Text(
                        "${if (r.ecart >= 0) "+" else ""}${fmtInt(r.ecart)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = ecartColor),
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(TableColNum),
                    )
                    Text(
                        r.ecartPct?.let { p -> "${if (p > 0) "+" else ""}${fmtDec1(p)} %" } ?: "—",
                        style = MaterialTheme.typography.bodySmall.copy(color = ecartColor),
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(TableColPct),
                    )
                }
            }
            if (comparison.byFormatChannel.isEmpty()) {
                Text(
                    "Aucune donnée mappée sur la période.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
        }
    }
}

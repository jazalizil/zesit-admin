package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.MedusaComparison
import fr.zesit.admin.ui.kpi.fmtInt

/**
 * Encarts d'alerte au-dessus des KPI : jours sans synchro Medusa (ambre —
 * le réel est incomplet) et bouteilles vendues sur des variantes/canaux non
 * mappés (rouge — exclues de la comparaison).
 */
@Composable
internal fun JoursManquantsAlert(comparison: MedusaComparison) {
    val nbJours = comparison.byDay.size
    val joursSync = comparison.sync.count { it.status == "ok" }
    val manquants = nbJours - joursSync
    if (manquants <= 0) return
    OutlinedCard(
        border = BorderStroke(1.dp, AlertAmberBorder),
        colors = CardDefaults.outlinedCardColors(containerColor = AlertAmberBg),
    ) {
        Text(
            "$manquants jour(s) sans synchro Medusa sur la période — le réel est incomplet. " +
                "Lancez « Synchroniser maintenant » ou vérifiez le service kpi-sync.",
            style = MaterialTheme.typography.bodyMedium,
            color = AlertAmberText,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
internal fun UnmappedAlert(comparison: MedusaComparison) {
    if (comparison.unmapped.isEmpty()) return
    val total = comparison.unmapped.sumOf { it.qty }
    val detail = comparison.unmapped.joinToString(", ") { u ->
        "${u.product_title ?: "?"} ${u.variant_title ?: u.variant_id} (${fmtInt(u.qty)})"
    }
    OutlinedCard(
        border = BorderStroke(1.dp, AlertRedBorder),
        colors = CardDefaults.outlinedCardColors(containerColor = AlertRedBg),
    ) {
        Text(
            "${fmtInt(total)} bouteille(s) vendue(s) sur des variantes non mappées ou des canaux " +
                "inconnus (exclues de la comparaison) : $detail → renseignez le mapping ci-dessous.",
            style = MaterialTheme.typography.bodyMedium,
            color = AlertRedText,
            modifier = Modifier.padding(12.dp),
        )
    }
}

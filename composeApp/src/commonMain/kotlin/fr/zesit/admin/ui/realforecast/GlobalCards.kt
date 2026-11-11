package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.MedusaComparison
import fr.zesit.admin.kpi.MedusaStatus
import fr.zesit.admin.ui.kpi.KpiCard
import fr.zesit.admin.ui.kpi.KpiTone
import fr.zesit.admin.ui.kpi.fmtDec1
import fr.zesit.admin.ui.kpi.fmtInt
import kotlin.math.abs

/**
 * Les 3 KPI de comparaison : ventes réelles mappées, prévisionnel sur la
 * même période et écart (réel − prévu), le ton suivant l'écart relatif (±10 %).
 */
@Composable
internal fun GlobalCards(comparison: MedusaComparison, status: MedusaStatus?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f)) {
            KpiCard(
                label = "Ventes réelles (mappées) — ${fmtDay(comparison.from)} → ${fmtDay(comparison.to)}",
                value = "${fmtInt(comparison.global.reel)} btl",
                sub = status?.let { "${fmtInt(it.totalQty.toDouble())} btl au total en base" },
                tone = KpiTone.NEUTRAL,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(Modifier.weight(1f)) {
            KpiCard(
                label = "Prévisionnel (modèle chargé) sur la même période",
                value = "${fmtInt(comparison.global.prevu)} btl",
                sub = "qty mensuelle × rampe du mois × (1 − casse) × part du canal",
                tone = KpiTone.NEUTRAL,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(Modifier.weight(1f)) {
            val pct = comparison.global.ecartPct
            KpiCard(
                label = "Écart réel − prévu",
                value = "${if (comparison.global.ecart >= 0) "+" else ""}${fmtInt(comparison.global.ecart)} btl",
                sub = pct?.let { "${if (it > 0) "+" else ""}${fmtDec1(it)} %" } ?: "—",
                tone = if ((pct ?: 0.0).let { abs(it) } <= 10) KpiTone.GOOD else KpiTone.BAD,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

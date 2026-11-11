package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.KpiInputs
import fr.zesit.admin.kpi.KpiResponse
import fr.zesit.admin.viewmodel.KpiViewModel

/**
 * Données d'une KPI card du dashboard : libellé, valeur formatée, sous-texte
 * et ton (neutre/bon/mauvais). Privé du fichier [KpiCardsGrid].
 */
private data class KpiCardData(
    val label: String,
    val value: String,
    val sub: String?,
    val tone: KpiTone,
)

/**
 * KPI cards du dashboard (CA année 1, résultat net, année 2, trésorerie,
 * volume, pâte de citron, seuil de rentabilité) en grille responsive.
 */
@Composable
internal fun KpiCardsGrid(model: KpiResponse, inputs: KpiInputs) {
    val formatsActifs = inputs.formats.filter { it.qty > 0 }
    val cards = listOf(
        KpiCardData(
            "CA année 1 (HT)", eur(model.totals.caTotal),
            "${fmtInt(model.totals.vendu)} bouteilles vendues", KpiTone.NEUTRAL,
        ),
        KpiCardData(
            "Résultat net année 1", eur(model.totals.resultat),
            "Marge s/ coûts var. : ${eur(model.totals.marge)}",
            if (model.totals.resultat >= 0) KpiTone.GOOD else KpiTone.BAD,
        ),
        KpiCardData(
            "Année 2 plein régime", eur(model.annee2), null,
            if (model.annee2 >= 0) KpiTone.GOOD else KpiTone.BAD,
        ),
        KpiCardData(
            "Trésorerie fin d'année", eur(model.tresoFin),
            "Point bas : ${eur(model.tresoMin)}",
            if (model.tresoMin >= 0) KpiTone.GOOD else KpiTone.BAD,
        ),
        KpiCardData(
            "Volume plein régime", "${fmtInt(model.volPlen)} L/mois",
            "${fmtInt(model.qtyTot)} btl/mois · " +
                formatsActifs.joinToString(" + ") { "${it.cl} cl" }.ifEmpty { "aucun format actif" },
            KpiTone.NEUTRAL,
        ),
        KpiCardData(
            "Pâte de citron nécessaire", "${fmtInt(model.pateKgMois)} kg/mois",
            "Année 1 : ${fmtInt(model.pateKgAn1)} kg · année 2 : ${fmtInt(model.pateKgAn2)} kg" +
                (model.pateCoutMois?.let { " · coût rendu ${eur(it)}/mois" } ?: ""),
            KpiTone.NEUTRAL,
        ),
        KpiCardData(
            "Seuil de rentabilité (estimé)",
            model.seuilL?.let { "${fmtInt(it)} L/mois" } ?: "—",
            model.seuilL?.let { "Charges : ${eur(model.chargesMois)}/mois · à mix et prix constants" } ?: "—",
            if (model.totals.resultat >= 0) KpiTone.GOOD else KpiTone.BAD,
        ),
    )

    ResponsiveColumns(items = cards, minColumnWidth = 250.dp) { card ->
        KpiCard(card.label, card.value, card.sub, card.tone, Modifier.fillMaxWidth())
    }
}

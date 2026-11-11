package fr.zesit.admin.ui.kpi

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.KpiInputs
import fr.zesit.admin.kpi.KpiResponse
import fr.zesit.admin.viewmodel.KpiViewModel

/**
 * Grille des formats de bouteilles (25/33/50 cl) : une carte éditable par
 * format actif — quantité, prix, éventuel prix promo (quantité 0 = format
 * inactif).
 */
@Composable
internal fun FormatsGrid(inputs: KpiInputs, model: KpiResponse, viewModel: KpiViewModel) {
    ResponsiveColumns(
        items = inputs.formats.mapIndexed { index, fmt -> index to fmt },
        minColumnWidth = 330.dp,
        maxColumns = 3,
    ) { (index, fmt) ->
        val computed = model.formats.firstOrNull { it.cl == fmt.cl }
        FormatCardEditor(
            input = fmt,
            computed = computed,
            onSet = { key, v -> viewModel.setFormat(index, key, v) },
        )
    }
}

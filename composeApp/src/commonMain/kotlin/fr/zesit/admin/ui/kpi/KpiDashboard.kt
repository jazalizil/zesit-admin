package fr.zesit.admin.ui.kpi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.KpiInputs
import fr.zesit.admin.kpi.KpiResponse
import fr.zesit.admin.viewmodel.KpiUiState
import fr.zesit.admin.viewmodel.KpiViewModel

/**
 * Dashboard KPI une fois connecté : en-tête, barre des modèles, KPI cards,
 * grille des formats, puis hypothèses + graphiques côte à côte (empilés
 * sous 900 dp de large).
 */
@Composable
internal fun DashboardContent(
    state: KpiUiState,
    viewModel: KpiViewModel,
    modifier: Modifier,
) {
    val model = state.model ?: return
    val inputs = state.inputs ?: return

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Header(state, viewModel)
                ModelsBar(
                    state = state,
                    onSelect = viewModel::selectModel,
                    onLoad = viewModel::loadSelectedModel,
                    onSave = viewModel::saveCurrentModel,
                    onDelete = viewModel::deleteSelectedModel,
                )
                KpiCardsGrid(model, inputs)

                Text(
                    "Formats de bouteilles — quantités et prix (quantité 0 = format inactif)",
                    style = MaterialTheme.typography.titleSmall,
                )
                FormatsGrid(inputs, model, viewModel)

                BoxWithConstraints {
                    if (maxWidth >= 900.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            HypothesesPanel(
                                inputs = inputs,
                                model = model,
                                onSet = viewModel::setInput,
                                modifier = Modifier.widthIn(max = 380.dp),
                            )
                            ChartsArea(model, inputs, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            HypothesesPanel(inputs = inputs, model = model, onSet = viewModel::setInput)
                            ChartsArea(model, inputs, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

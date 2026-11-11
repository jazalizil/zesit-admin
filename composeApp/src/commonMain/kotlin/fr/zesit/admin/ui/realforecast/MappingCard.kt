package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.zesit.admin.kpi.MedusaVariant
import fr.zesit.admin.viewmodel.MedusaUiState
import fr.zesit.admin.viewmodel.MedusaViewModel

/**
 * Carte « Mapping Medusa → prévisionnel » (affichée sur demande) : le format
 * (25/33/50 cl) se choisit par variante via une liste déroulante ; les sales
 * channels sont associés par id côté serveur (aucun mapping manuel).
 */
@Composable
internal fun MappingCard(state: MedusaUiState, viewModel: MedusaViewModel) {
    val mapping = state.mapping ?: return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Mapping Medusa → prévisionnel", style = MaterialTheme.typography.titleMedium)

            Text("Variantes de produit → format", style = MaterialTheme.typography.titleSmall)
            Column {
                Row(Modifier.padding(bottom = 4.dp)) {
                    Text("Variante", style = headerStyle(), modifier = Modifier.weight(1f))
                    Text("SKU", style = headerStyle(), modifier = Modifier.width(110.dp))
                    Text("Format", style = headerStyle())
                }
                mapping.variants.forEach { v -> VariantRow(v, viewModel) }
                if (mapping.variants.isEmpty()) {
                    EmptyMapping("Aucune variante connue — lancez une synchro pour peupler le catalogue.")
                }
            }

            Text(
                "Sales channels → canal de vente (nom Medusa, associé par id — aucun mapping manuel)",
                style = MaterialTheme.typography.titleSmall,
            )
            Column {
                Row(Modifier.padding(bottom = 4.dp)) {
                    Text("Sales channel", style = headerStyle(), modifier = Modifier.weight(1f))
                    Text("Canal utilisé dans la comparaison", style = headerStyle())
                }
                mapping.channels.forEach { c ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text(
                            c.sales_channel_id,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(c.name ?: "—", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (mapping.channels.isEmpty()) {
                    EmptyMapping("Aucun sales channel connu — lancez une synchro pour peupler le catalogue.")
                }
            }
        }
    }
}

/** Ligne de mapping d'une variante : titre, SKU et liste déroulante du format. */
@Composable
private fun VariantRow(v: MedusaVariant, viewModel: MedusaViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            "${v.product_title ?: "?"} — ${v.variant_title ?: v.variant_id}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            v.sku ?: "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Box {
            OutlinedButton(onClick = { menuOpen = true }) {
                Text(v.format_cl?.let { "$it cl" } ?: "— non mappé —", style = MaterialTheme.typography.bodySmall)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("— non mappé —") },
                    onClick = {
                        menuOpen = false
                        viewModel.saveVariantFormat(v.variant_id, null)
                    },
                )
                listOf(25, 33, 50).forEach { cl ->
                    DropdownMenuItem(
                        text = { Text("$cl cl") },
                        onClick = {
                            menuOpen = false
                            viewModel.saveVariantFormat(v.variant_id, cl)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyMapping(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(12.dp),
    )
}

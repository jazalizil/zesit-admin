package fr.zesit.admin.ui.realforecast

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.ui.theme.fieldColors
import fr.zesit.admin.viewmodel.MedusaUiState
import fr.zesit.admin.viewmodel.MedusaViewModel

/** Préréglages de période (web : mêmes boutons). */
private val PRESETS = listOf(
    "7" to "7 j",
    "30" to "30 j",
    "90" to "90 j",
    "month" to "Mois en cours",
)

/**
 * Barre de période + synchro (web : première Card) : préréglages, dates ISO
 * personnalisées, « Synchroniser maintenant », bouton mapping et Déconnexion,
 * plus la puce d'état de la dernière synchro.
 */
@Composable
internal fun PeriodBar(
    state: MedusaUiState,
    viewModel: MedusaViewModel,
    showMapping: Boolean,
    onToggleMapping: () -> Unit,
) {
    OutlinedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Période :", style = MaterialTheme.typography.bodyMedium)
                PRESETS.forEach { (key, label) ->
                    FilterChip(
                        selected = state.preset == key,
                        onClick = { viewModel.setPreset(key) },
                        label = { Text(label) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ISODateField(value = state.from) { from -> viewModel.setPeriod(from, state.to) }
                Text("→", style = MaterialTheme.typography.bodyMedium)
                ISODateField(value = state.to) { to -> viewModel.setPeriod(state.from, to) }
                VariantOutlinedButton(
                    onClick = viewModel::syncNow,
                    enabled = !state.syncing,
                    variant = OutlinedButtonVariant.ACCENT,
                ) {
                    if (state.syncing) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Synchro…")
                    } else {
                        Text("Synchroniser maintenant")
                    }
                }
                OutlinedButton(onClick = onToggleMapping) {
                    Text(if (showMapping) "Masquer le mapping" else "Mapping variantes / canaux")
                }
                VariantOutlinedButton(onClick = viewModel::disconnect, variant = OutlinedButtonVariant.ACCENT) {
                    Icon(
                        Icons.Default.PowerOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Déconnexion")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (state.loading) ChipItem("chargement…")
                val last = state.status?.last
                when {
                    last != null && last.status == "ok" ->
                        ChipItem("Dernière synchro : ${last.run_date} (${last.orders_count} cmd)")
                    last != null -> ChipItem("Synchro ${last.run_date} en échec", alert = true)
                    else -> ChipItem("Aucune synchro pour l'instant")
                }
            }
        }
    }
}

/** Champ date ISO (YYYY-MM-DD) — ne propage que les dates valides. */
@Composable
private fun ISODateField(value: String, onValid: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw
            val candidate = raw.take(10)
            if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(candidate) && candidate != value) onValid(candidate)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall,
        modifier = Modifier.width(130.dp),
        colors = fieldColors(),
    )
}

/** Puce d'information (contour), teintée rouge en cas d'alerte. */
@Composable
private fun ChipItem(label: String, alert: Boolean = false) {
    OutlinedCard(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (alert) AlertRedBg else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (alert) AlertRedText else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

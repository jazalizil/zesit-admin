package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficIpSheet
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel

/** Fiche IP (dialogue) : enrichissement, dernières requêtes, ban/déban. */
@Composable
internal fun IpSheetDialog(
    sheet: TrafficIpSheet,
    state: TrafficUiState,
    viewModel: TrafficViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::closeIp,
        title = { Text("Fiche IP — ${sheet.ip}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val intel = sheet.intel
                Text(
                    intelText(intel).ifBlank { "Aucun enrichissement disponible." },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "${fmtInt(sheet.total)} requêtes de cette IP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                sheet.requests.take(5).forEach { req ->
                    Text(
                        listOfNotNull(
                            "${req.method} ${req.path.take(40)}",
                            req.host,
                            req.ts.take(19),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openRequest(req) },
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VariantOutlinedButton(
                    onClick = {
                        if (sheet.banned) viewModel.unbanIp(sheet.ip) else viewModel.banIp(sheet.ip)
                    },
                    enabled = sheet.ip !in state.banBusyIps,
                    variant = if (sheet.banned) OutlinedButtonVariant.ACCENT else OutlinedButtonVariant.DANGER,
                ) {
                    Icon(
                        Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (sheet.banned) "Débannir" else "Bannir")
                }
                TextButton(onClick = viewModel::closeIp) { Text("Fermer") }
            }
        },
    )
}

package fr.zesit.admin.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.viewmodel.NotificationsViewModel

/**
 * Section Réglages — « expect » : l'agencement par plateforme vit dans
 * l'`actual` (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultSettingsScreen]. La ligne de réglage vit dans [SettingsRow].
 */
@Composable
expect fun SettingsScreen(
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
)

/**
 * Réglages de l'app — liste à texte (gauche) / valeur (droite) :
 *  - Apparence : cycle Système → Clair → Sombre (appliqué immédiatement)
 *  - Réinitialiser les données : efface credentials + session + caches
 *    (confirmation)
 *  - Version
 * Les identifiants ntfy / KPI se saisissent désormais depuis les pages du
 * dashboard (panneau de connexion en état non connecté).
 */
@Composable
internal fun DefaultSettingsScreen(
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val themeMode by viewModel.themeMode.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp)) {
                SettingsRow(
                    label = "Apparence",
                    value = themeMode.label,
                    onClick = { viewModel.setTheme(nextThemeMode(themeMode)) },
                )
                HorizontalDivider()
                SettingsRow(
                    label = "Réinitialiser les données",
                    value = "Réinitialiser",
                    valueColor = MaterialTheme.colorScheme.error,
                    onClick = { showResetDialog = true },
                )
                HorizontalDivider()
                SettingsRow(label = "Version", value = "${viewModel.env.version} · ${viewModel.env.platform}")
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Réinitialiser les données ?") },
            text = {
                Text(
                    "Efface les identifiants ntfy et KPI, la session, l'historique des " +
                        "notifications et les hypothèses KPI. L'apparence est conservée. " +
                        "Les pages du dashboard repasseront en mode connexion.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetData()
                    showResetDialog = false
                }) {
                    Text("Réinitialiser", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Annuler") }
            },
        )
    }
}

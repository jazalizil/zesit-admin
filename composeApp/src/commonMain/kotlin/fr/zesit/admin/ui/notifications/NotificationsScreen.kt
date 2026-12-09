package fr.zesit.admin.ui.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.zesit.admin.ui.common.NtfyAuthPanel
import fr.zesit.admin.viewmodel.NotificationsUiState
import fr.zesit.admin.viewmodel.NotificationsViewModel

/**
 * Section Notifications — « expect » : l'agencement par plateforme vit dans
 * l'`actual` (desktop : desktopMain) ; l'agencement commun de référence est
 * [DefaultNotificationsScreen]. La carte d'une notification vit dans
 * [NotificationCard].
 */
@Composable
expect fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
)

@Composable
internal fun DefaultNotificationsScreen(
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()

    when {
        // Serveur ntfy non configuré : panneau de connexion sur la page même
        // (remplace l'ancien renvoi vers les Réglages).
        !state.configured -> NtfyAuthPanel(
            savedTopic = settings.topic,
            baseUrl = viewModel.env.ntfyBaseUrlDefault,
            tokenAvailable = viewModel.hasSecretToken(),
            error = state.lastError,
            onConnect = viewModel::connectNtfy,
            modifier = modifier,
        )
        else -> ConnectedNotifications(state, viewModel, modifier)
    }
}

@Composable
private fun ConnectedNotifications(
    state: NotificationsUiState,
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Bandeau de statut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.refreshing) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Rafraîchir")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (state.connected) "Connecté (temps réel)" else "Hors ligne — poll manuel",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.connected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.lastError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                state.apnsStatus?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
            IconButton(onClick = viewModel::disconnectNtfy) {
                Icon(Icons.Default.PowerOff, contentDescription = "Déconnecter")
            }
        }

        if (state.notifications.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Aucune notification pour le moment.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                items(state.notifications, key = { it.id }) { notif ->
                    NotificationCard(notif)
                }
            }
        }
    }
}

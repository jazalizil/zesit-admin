package fr.zesit.admin.ui.traffic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.zesit.admin.traffic.TrafficBanList
import fr.zesit.admin.ui.common.OutlinedButtonVariant
import fr.zesit.admin.ui.common.VariantOutlinedButton
import fr.zesit.admin.viewmodel.BANS_PAGE_SIZE
import fr.zesit.admin.viewmodel.TrafficUiState
import fr.zesit.admin.viewmodel.TrafficViewModel
import fr.zesit.admin.viewmodel.pageCount
import fr.zesit.admin.viewmodel.pageSlice

/**
 * Carte « IP bannies » de l'onglet Analyse : IP coupées à la porte des sites
 * par Caddy, débannillables une à une (clic sur l'IP = fiche IP). Liste
 * paginée (15 par page, [PagerFooter]) — découpe côté client, la page vit
 * dans l'état (bornée à l'affichage : un déban peut raccourcir la liste).
 */
@Composable
internal fun BansCard(bans: TrafficBanList, state: TrafficUiState, viewModel: TrafficViewModel) {
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "IP bannies — ${fmtInt(bans.total)} (coupées par Caddy)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            val pages = pageCount(bans.bans.size, BANS_PAGE_SIZE)
            val page = state.bansPage.coerceIn(0, (pages - 1).coerceAtLeast(0))
            pageSlice(bans.bans, page, BANS_PAGE_SIZE).forEach { ban ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        ban.ip,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.openIp(ban.ip) },
                    )
                    Text(
                        listOfNotNull(ban.reason?.take(40), ban.created_at.take(10)).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    VariantOutlinedButton(
                        onClick = { viewModel.unbanIp(ban.ip) },
                        enabled = ban.ip !in state.banBusyIps,
                        variant = OutlinedButtonVariant.ACCENT,
                    ) {
                        Text("Débannir")
                    }
                }
            }
            PagerFooter(page, pages, viewModel::setBansPage, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

package fr.zesit.admin.ui.traffic

import androidx.compose.ui.unit.dp

/**
 * Largeurs des colonnes des tableaux de la page Traffic — en-têtes et lignes
 * partagent les mêmes largeurs pour rester alignés, et le tableau des alertes
 * suspectes réutilise celles du journal (pas de colonne Raison côté journal).
 */
internal val COL_TS = 1.3f
internal val COL_METHOD = 62.dp
internal val COL_PATH = 2f
internal val COL_HOST = 1.1f
internal val COL_IP = 1.1f
internal val COL_COUNTRY = 44.dp
internal val COL_STATUS = 52.dp
internal val COL_SOURCE = 74.dp

/** Colonne « Raison » du tableau des alertes. */
internal val COL_REASON = 1.4f

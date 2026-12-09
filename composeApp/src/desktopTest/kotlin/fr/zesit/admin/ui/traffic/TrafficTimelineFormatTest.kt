package fr.zesit.admin.ui.traffic

import fr.zesit.admin.ui.kpi.fmtAxisNum
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Formatages de la timeline (« Requêtes par heure ») : abscisses date+heure
 * et axe Y en comptes (sans unité €).
 */
class TrafficTimelineFormatTest {

    // --- abscisse (compacte) ---

    @Test
    fun fmtTimelineHour_jour_mois_et_heure() {
        assertEquals("01/06 12h", fmtTimelineHour("2025-06-01T12"))
        assertEquals("07/01 00h", fmtTimelineHour("2025-01-07T00"))
        assertEquals("31/12 23h", fmtTimelineHour("2025-12-31T23"))
    }

    @Test
    fun fmtTimelineHour_heure_sur_un_chiffre_paddee() {
        assertEquals("01/06 03h", fmtTimelineHour("2025-06-01T3"))
    }

    @Test
    fun fmtTimelineHour_sans_date_renvoie_telle_quelle() {
        assertEquals("12", fmtTimelineHour("12"))
        assertEquals("", fmtTimelineHour(""))
    }

    // --- infobulle (date complète) ---

    @Test
    fun fmtTimelineHourFull_date_complete_et_heure() {
        assertEquals("01/06/2025 à 12h", fmtTimelineHourFull("2025-06-01T12"))
        assertEquals("31/12/2024 à 00h", fmtTimelineHourFull("2024-12-31T0"))
    }

    // --- axe Y en comptes ---

    @Test
    fun fmtAxisNum_compact_sans_unité() {
        assertEquals("500", fmtAxisNum(500.0))
        assertEquals("1,2 k", fmtAxisNum(1234.0))
        assertEquals("3,2 M", fmtAxisNum(3_200_000.0))
    }
}

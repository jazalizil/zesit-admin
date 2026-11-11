package fr.zesit.admin.viewmodel

import fr.zesit.admin.traffic.TrafficRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Helpers de l'onglet « Alertes suspectes » (TrafficViewModel) : IP
 * bannissables du « Tout bannir » (distinctes, non bannies) et découpage
 * paginé côté client des alertes chargées.
 */
class TrafficAlertHelpersTest {

    private fun req(id: Long, ip: String?) = TrafficRequest(
        id = id,
        ts = "2025-01-01T00:00:00",
        method = "GET",
        path = "/wp-login.php",
        ip = ip,
    )

    // --- bannableAlertIps ---

    @Test
    fun bannableAlertIps_deduplique_et_garde_l_ordre_de_premiere_apparition() {
        val ips = bannableAlertIps(
            listOf(req(1, "1.1.1.1"), req(2, "2.2.2.2"), req(3, "1.1.1.1")),
            banned = emptySet(),
        )
        assertEquals(listOf("1.1.1.1", "2.2.2.2"), ips)
    }

    @Test
    fun bannableAlertIps_ignore_deja_bannies_et_lignes_sans_ip() {
        val ips = bannableAlertIps(
            listOf(req(1, "1.1.1.1"), req(2, "2.2.2.2"), req(3, null)),
            banned = setOf("2.2.2.2"),
        )
        assertEquals(listOf("1.1.1.1"), ips)
    }

    @Test
    fun bannableAlertIps_vide_quand_tout_est_banni_ou_sans_ip() {
        assertTrue(bannableAlertIps(listOf(req(1, "1.1.1.1")), banned = setOf("1.1.1.1")).isEmpty())
        assertTrue(bannableAlertIps(listOf(req(1, null), req(2, null)), banned = emptySet()).isEmpty())
    }

    // --- pagination côté client ---

    @Test
    fun alertPageCount_arrondit_au_plafond() {
        assertEquals(0, alertPageCount(0, ALERTS_PAGE_SIZE))
        assertEquals(1, alertPageCount(1, ALERTS_PAGE_SIZE))
        assertEquals(1, alertPageCount(ALERTS_PAGE_SIZE, ALERTS_PAGE_SIZE))
        assertEquals(2, alertPageCount(ALERTS_PAGE_SIZE + 1, ALERTS_PAGE_SIZE))
        // Fenêtre maximale chargée (500 alertes) = 25 pages.
        assertEquals(25, alertPageCount(500, ALERTS_PAGE_SIZE))
    }

    @Test
    fun alertPageSlice_pages_consecutives_sans_trou_et_derniere_partielle() {
        val reqs = (1..(2 * ALERTS_PAGE_SIZE + 5)).map { req(it.toLong(), "10.0.0.$it") }
        val page0 = alertPageSlice(reqs, 0, ALERTS_PAGE_SIZE)
        val page1 = alertPageSlice(reqs, 1, ALERTS_PAGE_SIZE)
        val page2 = alertPageSlice(reqs, 2, ALERTS_PAGE_SIZE)
        assertEquals(ALERTS_PAGE_SIZE, page0.size)
        assertEquals(ALERTS_PAGE_SIZE, page1.size)
        assertEquals(5, page2.size)
        assertEquals(reqs.first(), page0.first())
        assertEquals(reqs.last(), page2.last())
        assertEquals(reqs, page0 + page1 + page2)
    }

    @Test
    fun alertPageSlice_vide_hors_bornes() {
        val reqs = (1..ALERTS_PAGE_SIZE).map { req(it.toLong(), "10.0.0.$it") }
        assertTrue(alertPageSlice(reqs, -1, ALERTS_PAGE_SIZE).isEmpty())
        assertTrue(alertPageSlice(reqs, 1, ALERTS_PAGE_SIZE).isEmpty())
    }
}

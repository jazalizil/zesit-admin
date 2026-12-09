package fr.zesit.admin.viewmodel

import fr.zesit.admin.traffic.TrafficBan
import fr.zesit.admin.traffic.TrafficRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Helpers partagés du module Traffic (TrafficViewModel) : IP bannissables du
 * « Tout bannir » et listes paginées côté client (alertes suspectes comme IP
 * bannies).
 */
class TrafficHelpersTest {

    private fun req(id: Long, ip: String?) = TrafficRequest(
        id = id,
        ts = "2025-01-01T00:00:00",
        method = "GET",
        path = "/wp-login.php",
        ip = ip,
    )

    private fun ban(i: Int) = TrafficBan(
        ip = "10.1.0.$i",
        reason = "Requête suspecte",
        created_at = "2025-01-01T00:00:00",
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

    // --- pagination côté client (alertes : 20/page, IP bannies : 15/page) ---

    @Test
    fun pageCount_arrondit_au_plafond() {
        assertEquals(0, pageCount(0, ALERTS_PAGE_SIZE))
        assertEquals(1, pageCount(1, ALERTS_PAGE_SIZE))
        assertEquals(1, pageCount(ALERTS_PAGE_SIZE, ALERTS_PAGE_SIZE))
        assertEquals(2, pageCount(ALERTS_PAGE_SIZE + 1, ALERTS_PAGE_SIZE))
        // Fenêtre maximale chargée (500 alertes) = 25 pages.
        assertEquals(25, pageCount(500, ALERTS_PAGE_SIZE))
        // Carte « IP bannies » : 15 par page.
        assertEquals(1, pageCount(15, BANS_PAGE_SIZE))
        assertEquals(2, pageCount(16, BANS_PAGE_SIZE))
        assertEquals(3, pageCount(35, BANS_PAGE_SIZE))
    }

    @Test
    fun pageSlice_pages_consecutives_sans_trou_et_derniere_partielle() {
        val reqs = (1..(2 * ALERTS_PAGE_SIZE + 5)).map { req(it.toLong(), "10.0.0.$it") }
        val page0 = pageSlice(reqs, 0, ALERTS_PAGE_SIZE)
        val page1 = pageSlice(reqs, 1, ALERTS_PAGE_SIZE)
        val page2 = pageSlice(reqs, 2, ALERTS_PAGE_SIZE)
        assertEquals(ALERTS_PAGE_SIZE, page0.size)
        assertEquals(ALERTS_PAGE_SIZE, page1.size)
        assertEquals(5, page2.size)
        assertEquals(reqs.first(), page0.first())
        assertEquals(reqs.last(), page2.last())
        assertEquals(reqs, page0 + page1 + page2)
    }

    @Test
    fun pageSlice_découpe_aussi_les_listes_d_ip_bannies() {
        val bans = (1..32).map { ban(it) }
        val page0 = pageSlice(bans, 0, BANS_PAGE_SIZE)
        val page1 = pageSlice(bans, 1, BANS_PAGE_SIZE)
        val page2 = pageSlice(bans, 2, BANS_PAGE_SIZE)
        assertEquals(BANS_PAGE_SIZE, page0.size)
        assertEquals(BANS_PAGE_SIZE, page1.size)
        assertEquals(2, page2.size)
        assertEquals(bans.first(), page0.first())
        assertEquals(bans, page0 + page1 + page2)
    }

    @Test
    fun pageSlice_vide_hors_bornes() {
        val reqs = (1..ALERTS_PAGE_SIZE).map { req(it.toLong(), "10.0.0.$it") }
        assertTrue(pageSlice(reqs, -1, ALERTS_PAGE_SIZE).isEmpty())
        assertTrue(pageSlice(reqs, 1, ALERTS_PAGE_SIZE).isEmpty())
        val bans = (1..BANS_PAGE_SIZE).map { ban(it) }
        assertTrue(pageSlice(bans, -1, BANS_PAGE_SIZE).isEmpty())
        assertTrue(pageSlice(bans, 1, BANS_PAGE_SIZE).isEmpty())
    }
}

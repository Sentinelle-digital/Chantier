package com.example

import com.example.data.remote.TedBelgiumDataSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TedBelgiumDataSourceTest {

    private val source = TedBelgiumDataSource()
    private val refNow = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-12-18")!!

    @Test
    fun `parses real Belgian TED notice with publicprocurement link and ignores fake email`() {
        val sampleJson = """
            {
              "notices": [
                {
                  "publication-number": "167941-2026",
                  "notice-title": {"fra": "Belgique – Travaux d'équipement du bâtiment – Rénovation de 85 logements"},
                  "description-proc": {"fra": "Ce lot comprend des travaux de HVAC, sanitaires et d'électricités."},
                  "buyer-name": {"fra": ["La Famennoise"]},
                  "buyer-city": {"mul": ["Waha"]},
                  "buyer-email": ["wrong.email@email.be"],
                  "classification-cpv": ["45300000"],
                  "publication-date": "2026-03-11+01:00",
                  "deadline-receipt-request": ["2027-03-16T12:00:00+01:00"],
                  "BT-5071-Lot": ["BE343"],
                  "BT-15-Lot": ["https://www.publicprocurement.be/publication-workspaces/0879e929-722a-4644-8690-2b9ba4ec16bb/documents"],
                  "links": {"html": {"FRA": "https://ted.europa.eu/fr/notice/-/detail/167941-2026"}}
                },
                {
                  "publication-number": "877095-2026",
                  "notice-title": {"eng": "Photovoltaic Power Plan Project"},
                  "buyer-name": {"nld": ["Stad Geel"]},
                  "buyer-city": {"mul": ["Geel"]},
                  "buyer-post-code": ["B-2440"],
                  "buyer-email": ["aankopen@geel.be"],
                  "classification-cpv": ["45310000"],
                  "publication-date": "2026-11-20+01:00",
                  "deadline-receipt-request": ["2026-12-23T11:00:00+01:00"],
                  "BT-27-Procedure": 675000,
                  "BT-27-Lot": ["675000"],
                  "links": {"html": {"FRA": "https://ted.europa.eu/fr/notice/-/detail/877095-2026"}}
                }
              ]
            }
        """.trimIndent()

        val parsed = source.parseNoticesJson(sampleJson, refNow)
        assertEquals(2, parsed.size)

        val waha = parsed[0]
        assertFalse(waha.demoRecord)
        assertEquals("OFFICIAL_PORTAL", waha.sourceConfidence)
        assertEquals("167941-2026", waha.referenceCode)
        assertEquals("Luxembourg (BE)", waha.region)
        assertEquals("Techniques spéciales", waha.categoryGroup)
        assertTrue(waha.lots.contains("HVAC"))
        assertTrue(waha.lots.contains("Électricité"))
        assertNull(waha.lotBudgetEur)
        assertNull(waha.totalBudgetEur)
        assertEquals("UNKNOWN", waha.budgetStatus)
        assertTrue(waha.sourceUrl.contains("publicprocurement.be"))
        assertTrue(waha.hasPlans)
        assertFalse(waha.showContactPublicly)
        assertEquals("", waha.contactEmail)

        val geel = parsed[1]
        assertEquals("Anvers", geel.region)
        assertEquals(675000L, geel.totalBudgetEur)
        assertEquals(675000L, geel.lotBudgetEur)
        assertEquals("ESTIMATED", geel.budgetStatus)
        assertEquals("CRITICAL", geel.urgency)
        assertTrue(geel.showContactPublicly)
        assertEquals("aankopen@geel.be", geel.contactEmail)
        assertEquals("https://ted.europa.eu/fr/notice/-/detail/877095-2026", geel.sourceUrl)
    }

    @Test
    fun `parses real Belgian contract awards into winning contractors directory`() {
        val sampleAwards = """
            {
              "notices": [
                {
                  "publication-number": "759536-2026",
                  "notice-title": {"fra": "Belgique – Autres travaux d'installation électrique – Displays"},
                  "buyer-name": {"fra": ["SNCB"]},
                  "classification-cpv": ["45310000"],
                  "publication-date": "2026-11-02+01:00",
                  "winner-name": {"fra": ["EQUANS"]},
                  "winner-city": ["Saint-Josse-ten-Noode"],
                  "total-value": 7181060.75,
                  "BT-5071-Lot": ["BE100"],
                  "links": {"html": {"FRA": "https://ted.europa.eu/fr/notice/-/detail/759536-2026"}}
                },
                {
                  "publication-number": "781722-2026",
                  "notice-title": {"fra": "Belgique – Travaux de construction – Toitures"},
                  "buyer-name": {"fra": ["Commune"]},
                  "classification-cpv": ["45261000"],
                  "publication-date": "2026-11-10+01:00",
                  "winner-name": {"fra": ["FIRSTEP", "BSP Electricité"]},
                  "winner-city": ["Oupeye", "Anthisnes"],
                  "total-value": 839744.42,
                  "BT-5071-Lot": ["BE332"],
                  "links": {"html": {"FRA": "https://ted.europa.eu/fr/notice/-/detail/781722-2026"}}
                }
              ]
            }
        """.trimIndent()

        val actors = source.parseAwardedContractorsJson(sampleAwards)
        assertEquals(3, actors.size)
        assertEquals("EQUANS", actors[0].companyName)
        assertEquals("Bruxelles-Capitale", actors[0].region)
        assertEquals(7181060L, actors[0].contractValueEur)
        assertEquals("Techniques spéciales", actors[0].categoryGroup)
        assertEquals("Liège", actors[1].region)
        assertEquals("Enveloppe du bâtiment", actors[1].categoryGroup)
    }
}

package com.example

import com.example.core.AppLanguage
import com.example.core.TextSanitizer
import com.example.data.remote.TedBelgiumDataSource
import com.example.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TextSanitizerAndI18nTest {

    @Test
    fun sanitizerRepairsClassicFrenchAndEuroMojibake() {
        val corrupted = "RÃ©novation Ã©nergÃ©tique dâ€™une Ã©cole â€“ 1 250 â‚¬"
        val cleaned = TextSanitizer.clean(corrupted)
        assertEquals("Rénovation énergétique d’une école – 1 250 €", cleaned)
        assertFalse(TextSanitizer.containsMojibake(cleaned))
    }

    @Test
    fun sanitizerDecodesHtmlEntitiesAndNormalizesNbsp() {
        val input = "Travaux&nbsp;de&amp;toiture &rsquo;lot&nbsp;2&rsquo; &#8364;"
        val cleaned = TextSanitizer.clean(input)
        assertEquals("Travaux de&toiture ’lot 2’ €", cleaned)
    }

    @Test
    fun sanitizerNormalizesLegacyRomanianCedillaToCommaBelow() {
        val legacy = "Şantier în ţară: construcţii şi instalaţii"
        val cleaned = TextSanitizer.clean(legacy)
        assertEquals("Șantier în țară: construcții și instalații", cleaned)
        assertFalse(cleaned.contains('\u015F'))
        assertFalse(cleaned.contains('\u0163'))
        assertTrue(cleaned.contains('ș'))
        assertTrue(cleaned.contains('ț'))
    }

    @Test
    fun sanitizerPreservesCleanMultilingualUtf8() {
        val sample = "Électricité · België · Română șțâîă · Polski łńśźżćóęą · Português ãõç · Español ñ · Deutsch ßüöä"
        assertEquals(sample, TextSanitizer.clean(sample))
    }

    @Test
    fun allEightLanguagesAreCompleteAndMojibakeFree() {
        assertEquals(8, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            val allFields = listOf(
                s.appName, s.navDashboard, s.navRadar, s.navCrm, s.navAlerts, s.navWorkspace,
                s.authSubtitle, s.authSignInGoogle, s.dashboardGreeting, s.searchPlaceholder,
                s.budgetUnknown, s.verifiedBadge, s.aiScoreDisclaimer, s.publishTitle,
                s.workspaceTitle, s.languageLabel, s.signOut, s.emptyRadarTitle, s.emptyRadarBody
            )
            allFields.forEach { value ->
                assertTrue("Blank string for $lang", value.isNotBlank())
                assertFalse("Mojibake detected in $lang: $value", TextSanitizer.containsMojibake(value))
                assertFalse("Replacement char in $lang: $value", value.contains('\uFFFD'))
            }
        }
        val ro = stringsFor(AppLanguage.RO)
        assertTrue("Romanian should use comma-below ș/ț", ro.publishSubmit.contains('ș') || ro.workspaceTitle.contains('ț'))
        assertFalse("Romanian should not use legacy cedilla ş/ţ", ro.workspaceTitle.contains('\u015F') || ro.workspaceTitle.contains('\u0163'))
    }

    @Test
    fun tedParserPrefersRequestedLanguageAndSanitizesMojibake() {
        val json = """
            {
              "notices": [
                {
                  "publication-number": "999999-2026",
                  "notice-title": {
                    "fra": "RÃ©novation &amp; toiture Ã©cole",
                    "ron": "Renovare ÅŸi acoperiÅŸ ÅŸcoalÄƒ",
                    "pol": "Renowacja dachu szkoły"
                  },
                  "description-proc": {
                    "fra": "Budget estimÃ© : 250 000 â‚¬",
                    "ron": "Buget estimat: 250 000 â‚¬"
                  },
                  "buyer-name": { "fra": "Ville de LiÃ¨ge" },
                  "buyer-city": { "fra": "LiÃ¨ge" },
                  "buyer-post-code": ["4000"],
                  "classification-cpv": ["45261000"],
                  "publication-date": "2026-12-01",
                  "deadline-receipt-request": ["2027-02-01"],
                  "BT-27-Procedure": 250000
                }
              ]
            }
        """.trimIndent()

        val ds = TedBelgiumDataSource()

        val fr = ds.parseNoticesJson(json, preferredTedLang = "fra").single()
        assertEquals("Rénovation & toiture école", fr.title)
        assertEquals("Liège", fr.city)
        assertEquals("Ville de Liège", fr.clientName)
        assertTrue(fr.description.contains("250 000 €"))
        assertFalse(TextSanitizer.containsMojibake(fr.title))

        val ro = ds.parseNoticesJson(json, preferredTedLang = "ron").single()
        assertEquals("Renovare și acoperiș școală", ro.title)
        assertTrue(ro.description.contains("250 000 €"))
        assertTrue(ro.sourceUrl.contains("/ro/"))

        val pl = ds.parseNoticesJson(json, preferredTedLang = "pol").single()
        assertEquals("Renowacja dachu szkoły", pl.title)
    }
}

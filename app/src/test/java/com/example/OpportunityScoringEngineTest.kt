package com.example

import com.example.data.model.BudgetTier
import com.example.data.model.CompanyProfile
import com.example.data.model.Opportunity
import com.example.data.model.QuickFilter
import com.example.data.model.RadarFilterState
import com.example.data.model.RadarSort
import com.example.data.model.SavedSearch
import com.example.domain.OpportunityScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpportunityScoringEngineTest {

    private val company = CompanyProfile(
        id = "comp_1",
        userId = "uid_1",
        tradeName = "VoltTech SPRL",
        country = "Belgique",
        region = "Bruxelles-Capitale",
        specialties = listOf("Électricité", "HVAC"),
        serviceRegions = listOf("Bruxelles-Capitale", "Brabant wallon"),
    )

    private val strongOpp = Opportunity(
        id = "opp_1",
        title = "Tour Horizon — Lots techniques",
        country = "Belgique",
        region = "Bruxelles-Capitale",
        city = "Bruxelles",
        postalCode = "1000",
        categoryGroup = "Techniques spéciales",
        lots = listOf("Électricité", "HVAC", "Domotique"),
        totalBudgetEur = 12_000_000L,
        lotBudgetEur = 950_000L,
        budgetStatus = "CONFIRMED",
        hasTechnicalDossier = true,
        hasPlans = true,
        hasSpecifications = true,
        status = "OPEN",
        contractType = "PUBLIC",
        verificationStatus = "VERIFIED",
        deadlineIso = "2027-02-15",
        demoRecord = false,
    )

    private val weakUnknownOpp = Opportunity(
        id = "opp_2",
        title = "Entrepôt Nord — Peinture",
        country = "France",
        region = "Hauts-de-France",
        city = "Lille",
        postalCode = "59000",
        categoryGroup = "Finitions",
        lots = listOf("Peinture"),
        totalBudgetEur = null,
        lotBudgetEur = null,
        budgetStatus = "UNKNOWN",
        hasTechnicalDossier = false,
        hasPlans = false,
        hasSpecifications = false,
        status = "CLOSED",
        contractType = "PRIVATE",
        verificationStatus = "UNVERIFIED",
        deadlineIso = "2027-01-10",
        demoRecord = true,
    )

    @Test
    fun `strong matching opportunity scores high and within bounds`() {
        val breakdown = OpportunityScoringEngine.score(strongOpp, company)
        assertEquals(100, breakdown.totalScore)
        assertEquals("Hautement compatible", breakdown.label)
        assertEquals(5, breakdown.factors.size)
        assertTrue(breakdown.explanation.contains("Bruxelles"))
    }

    @Test
    fun `mismatched closed unknown opportunity scores much lower`() {
        val strongScore = OpportunityScoringEngine.score(strongOpp, company).totalScore
        val weakScore = OpportunityScoringEngine.score(weakUnknownOpp, company).totalScore
        assertTrue("Expected weakScore ($weakScore) < 40", weakScore < 40)
        assertTrue("Expected strongScore ($strongScore) > weakScore ($weakScore)", strongScore > weakScore)
        assertTrue(weakScore in 0..100)
    }

    @Test
    fun `unknown budget formats honestly as Inconnu`() {
        assertEquals("Inconnu", OpportunityScoringEngine.formatEur(null))
        assertEquals("Inconnu", OpportunityScoringEngine.formatCompactEur(null))
        assertTrue(OpportunityScoringEngine.formatEur(950_000L).contains("950"))
        assertTrue(OpportunityScoringEngine.formatEur(950_000L).endsWith("€"))
        assertEquals("950 k€", OpportunityScoringEngine.formatCompactEur(950_000L))
        assertTrue(OpportunityScoringEngine.formatCompactEur(12_000_000L).endsWith("M€"))
    }

    @Test
    fun `filterAndSort honors hideDemo dossier budget contract and quick filters`() {
        val list = listOf(strongOpp, weakUnknownOpp)

        val noDemo = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(hideDemo = true),
            company,
        )
        assertEquals(listOf("opp_1"), noDemo.map { it.first.id })

        val dossierOnly = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(requireTechnicalDossier = true),
            company,
        )
        assertEquals(listOf("opp_1"), dossierOnly.map { it.first.id })

        val minBudget = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(minLotBudgetEur = 500_000L),
            company,
        )
        assertEquals(listOf("opp_1"), minBudget.map { it.first.id })

        val publicOnly = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(contractType = "PUBLIC"),
            company,
        )
        assertEquals(listOf("opp_1"), publicOnly.map { it.first.id })

        val bigBudget = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(quickFilter = QuickFilter.BIG_BUDGET),
            company,
        )
        assertEquals(listOf("opp_1"), bigBudget.map { it.first.id })

        val myRegion = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(quickFilter = QuickFilter.MY_REGION),
            company,
        )
        assertEquals(listOf("opp_1"), myRegion.map { it.first.id })

        val byDeadline = OpportunityScoringEngine.filterAndSort(
            list,
            RadarFilterState(sortOption = RadarSort.DEADLINE_ASC),
            company,
        )
        assertEquals(listOf("opp_2", "opp_1"), byDeadline.map { it.first.id })
    }

    @Test
    fun `matchesSavedSearch excludes closed opportunities and enforces criteria`() {
        val search = SavedSearch(
            id = "srch_1",
            userId = "uid_1",
            name = "Élec Bruxelles",
            country = "Belgique",
            region = "Bruxelles-Capitale",
            categories = listOf("Électricité"),
            minLotBudgetEur = 500_000L,
            minScore = 70L,
            verifiedOnly = true,
            active = true,
        )

        assertTrue(OpportunityScoringEngine.matchesSavedSearch(strongOpp, search, company))
        assertFalse(OpportunityScoringEngine.matchesSavedSearch(weakUnknownOpp, search, company))

        val expiredStrong = strongOpp.copy(status = "EXPIRED")
        assertFalse(OpportunityScoringEngine.matchesSavedSearch(expiredStrong, search, company))

        val inactiveSearch = search.copy(active = false)
        assertFalse(OpportunityScoringEngine.matchesSavedSearch(strongOpp, inactiveSearch, company))
    }

    @Test
    fun `deduplication keys and signatures are normalized and deterministic`() {
        assertEquals(
            "srch_1:opp_1:NEW_MATCH",
            OpportunityScoringEngine.buildAlertDedupKey(" srch_1 ", " opp_1 ", "new_match"),
        )
        val oppA = strongOpp.copy(title = "  Tour   Horizon  ")
        val oppB = strongOpp.copy(title = "tour horizon")
        assertEquals(
            OpportunityScoringEngine.buildOpportunityDedupSignature(oppA),
            OpportunityScoringEngine.buildOpportunityDedupSignature(oppB),
        )
    }

    @Test
    fun `budgetTier filters small mid large and unknown budgets cleanly`() {
        val small = strongOpp.copy(id = "s", lotBudgetEur = 65_000L, totalBudgetEur = 65_000L)
        val mid = strongOpp.copy(id = "m", lotBudgetEur = 350_000L, totalBudgetEur = 350_000L)
        val big = strongOpp.copy(id = "b", lotBudgetEur = 1_200_000L, totalBudgetEur = 1_200_000L)
        val mega = strongOpp.copy(id = "x", lotBudgetEur = 4_500_000L, totalBudgetEur = 4_500_000L)
        val unknown = weakUnknownOpp.copy(id = "u", lotBudgetEur = null, totalBudgetEur = null)
        val all = listOf(small, mid, big, mega, unknown)

        assertEquals(listOf("s"), OpportunityScoringEngine.filterAndSort(all, RadarFilterState(budgetTier = BudgetTier.UNDER_100K), company).map { it.first.id })
        assertEquals(listOf("m"), OpportunityScoringEngine.filterAndSort(all, RadarFilterState(budgetTier = BudgetTier.FROM_100K_TO_500K), company).map { it.first.id })
        assertEquals(listOf("b"), OpportunityScoringEngine.filterAndSort(all, RadarFilterState(budgetTier = BudgetTier.FROM_500K_TO_2M), company).map { it.first.id })
        assertEquals(listOf("x"), OpportunityScoringEngine.filterAndSort(all, RadarFilterState(budgetTier = BudgetTier.OVER_2M), company).map { it.first.id })
        assertEquals(listOf("u"), OpportunityScoringEngine.filterAndSort(all, RadarFilterState(budgetTier = BudgetTier.UNKNOWN), company).map { it.first.id })
    }
}

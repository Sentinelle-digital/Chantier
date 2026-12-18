package com.example.domain

import com.example.data.model.BudgetTier
import com.example.data.model.CompanyProfile
import com.example.data.model.Opportunity
import com.example.data.model.QuickFilter
import com.example.data.model.RadarFilterState
import com.example.data.model.RadarSort
import com.example.data.model.SavedSearch
import com.example.data.model.ScoreBreakdown
import com.example.data.model.ScoreFactor
import java.text.NumberFormat
import java.util.Locale

object OpportunityScoringEngine {

    /**
     * Explainable compatibility score (0..100). Never presented as a guarantee of winning a tender.
     */
    fun score(opportunity: Opportunity, company: CompanyProfile?): ScoreBreakdown {
        val factors = mutableListOf<ScoreFactor>()

        // 1. Trade / Specialty match (max 32 pts)
        val tradePts = if (company == null || company.specialties.isEmpty()) {
            16
        } else {
            val lowerSpecs = company.specialties.map { it.lowercase() }.toSet()
            val oppLots = opportunity.lots.map { it.lowercase() }
            val matched = oppLots.count { lot -> lowerSpecs.any { spec -> lot.contains(spec) || spec.contains(lot) } }
            val groupMatch = lowerSpecs.any { opportunity.categoryGroup.lowercase().contains(it) }
            when {
                matched >= 2 -> 32
                matched == 1 -> 26
                groupMatch -> 18
                else -> 6
            }
        }
        val tradeDetail = if (company == null || company.specialties.isEmpty()) {
            "Complétez vos spécialités pour affiner ce score."
        } else if (tradePts >= 26) {
            "Lots compatibles avec vos métiers (${opportunity.lots.take(2).joinToString()})."
        } else if (tradePts >= 18) {
            "Catégorie ${opportunity.categoryGroup} proche de votre profil."
        } else {
            "Faible chevauchement avec vos spécialités déclarées."
        }
        factors += ScoreFactor("Spécialités", tradePts, 32, tradeDetail)

        // 2. Geography match (max 22 pts)
        val geoPts = if (company == null || company.serviceRegions.isEmpty()) {
            12
        } else {
            when {
                company.serviceRegions.any { it.equals(opportunity.region, ignoreCase = true) } -> 22
                company.region.equals(opportunity.region, ignoreCase = true) -> 22
                company.country.equals(opportunity.country, ignoreCase = true) -> 12
                else -> 4
            }
        }
        val geoDetail = when {
            geoPts == 22 -> "Zone couverte (${opportunity.city}, ${opportunity.region})."
            geoPts == 12 -> "Même pays (${opportunity.country}), hors région principale."
            else -> "Zone éloignée (${opportunity.region}, ${opportunity.country})."
        }
        factors += ScoreFactor("Géographie", geoPts, 22, geoDetail)

        // 3. Budget visibility & compatibility (max 14 pts)
        val budgetPts = when {
            opportunity.lotBudgetEur != null && opportunity.budgetStatus == "CONFIRMED" -> 14
            opportunity.lotBudgetEur != null && opportunity.budgetStatus == "ESTIMATED" -> 11
            opportunity.totalBudgetEur != null -> 8
            else -> 4
        }
        val budgetDetail = when {
            opportunity.lotBudgetEur != null && opportunity.budgetStatus == "CONFIRMED" ->
                "Budget du lot confirmé (${formatEur(opportunity.lotBudgetEur)})."
            opportunity.lotBudgetEur != null ->
                "Budget du lot estimé (${formatEur(opportunity.lotBudgetEur)})."
            opportunity.totalBudgetEur != null ->
                "Budget global connu, budget du lot inconnu."
            else -> "Budget inconnu — à confirmer lors du RFI."
        }
        factors += ScoreFactor("Budget", budgetPts, 14, budgetDetail)

        // 4. Dossier completeness (max 16 pts)
        val docCount = listOf(
            opportunity.hasTechnicalDossier,
            opportunity.hasPlans,
            opportunity.hasSpecifications
        ).count { it }
        val docPts = when (docCount) {
            3 -> 16
            2 -> 12
            1 -> 7
            else -> 2
        }
        val docDetail = when (docCount) {
            3 -> "Dossier complet (technique, plans et cahier des charges)."
            2 -> "2/3 pièces techniques disponibles."
            1 -> "1/3 pièce disponible — prévoir demande d'informations."
            else -> "Aucune pièce technique jointe."
        }
        factors += ScoreFactor("Dossier", docPts, 16, docDetail)

        // 5. Verification & Status freshness (max 16 pts)
        val statusPts = when (opportunity.status) {
            "OPEN" -> 8
            "IN_PROGRESS" -> 5
            else -> 0
        }
        val verifPts = when {
            opportunity.verificationStatus == "VERIFIED" -> 8
            opportunity.sourceConfidence == "OFFICIAL_PORTAL" -> 6
            opportunity.sourceConfidence == "VERIFIED_DIRECT" -> 5
            opportunity.demoRecord -> 2
            else -> 3
        }
        val trustDetail = buildString {
            append(if (opportunity.status == "OPEN") "Candidature ouverte" else "Statut: ${opportunity.status}")
            append(" · ")
            append(
                when {
                    opportunity.verificationStatus == "VERIFIED" -> "donneur d'ordre vérifié"
                    opportunity.demoRecord -> "donnée de démonstration"
                    else -> "vérification en attente"
                }
            )
        }
        factors += ScoreFactor("Fiabilité", statusPts + verifPts, 16, trustDetail)

        val total = factors.sumOf { it.points }.coerceIn(0, 100)
        val label = when {
            total >= 85 -> "Hautement compatible"
            total >= 70 -> "Très intéressante"
            total >= 50 -> "À examiner"
            else -> "Faible correspondance"
        }

        val summary = "$total/100 : ${opportunity.city} (${opportunity.region}), " +
            (if (tradePts >= 26) "lots alignés avec votre spécialité, " else "") +
            (if (opportunity.lotBudgetEur != null) "lot ${formatEur(opportunity.lotBudgetEur)}" else "budget du lot inconnu") +
            (if (docCount == 3) " et dossier technique complet." else ".")

        return ScoreBreakdown(totalScore = total, label = label, explanation = summary, factors = factors)
    }

    fun filterAndSort(
        opportunities: List<Opportunity>,
        filter: RadarFilterState,
        company: CompanyProfile?,
    ): List<Pair<Opportunity, ScoreBreakdown>> {
        val q = filter.query.trim().lowercase()
        val scored = opportunities.map { it to score(it, company) }

        val filtered = scored.filter { (opp, breakdown) ->
            if (filter.hideDemo && opp.demoRecord) return@filter false

            if (q.isNotBlank()) {
                val haystack = listOf(
                    opp.title, opp.description, opp.city, opp.region,
                    opp.referenceCode, opp.categoryGroup, opp.buildingType,
                    opp.clientName, opp.generalContractor, opp.lots.joinToString(" ")
                ).joinToString(" ").lowercase()
                if (!haystack.contains(q)) return@filter false
            }

            if (filter.country.isNotBlank() && !opp.country.equals(filter.country, ignoreCase = true)) {
                return@filter false
            }
            if (filter.region.isNotBlank() && !opp.region.equals(filter.region, ignoreCase = true)) {
                return@filter false
            }
            if (filter.categoryGroup.isNotBlank() && !opp.categoryGroup.equals(filter.categoryGroup, ignoreCase = true)) {
                return@filter false
            }
            if (filter.buildingType.isNotBlank() && !opp.buildingType.equals(filter.buildingType, ignoreCase = true)) {
                return@filter false
            }
            if (filter.contractType.isNotBlank() && !opp.contractType.equals(filter.contractType, ignoreCase = true)) {
                return@filter false
            }
            if (filter.projectNature.isNotBlank() && !opp.projectNature.equals(filter.projectNature, ignoreCase = true)) {
                return@filter false
            }
            if (filter.minLotBudgetEur != null) {
                val lot = opp.lotBudgetEur ?: return@filter false
                if (lot < filter.minLotBudgetEur) return@filter false
            }
            if (filter.maxLotBudgetEur != null) {
                val lot = opp.lotBudgetEur ?: return@filter false
                if (lot > filter.maxLotBudgetEur) return@filter false
            }
            if (filter.requireTechnicalDossier && !opp.hasTechnicalDossier) return@filter false
            if (filter.requirePlans && !opp.hasPlans) return@filter false
            if (filter.requireSpecs && !opp.hasSpecifications) return@filter false
            if (filter.verifiedOnly && opp.verificationStatus != "VERIFIED") return@filter false

            val refBudget = opp.lotBudgetEur ?: opp.totalBudgetEur
            val budgetOk = when (filter.budgetTier) {
                BudgetTier.ALL -> true
                BudgetTier.UNDER_100K -> refBudget != null && refBudget < 100_000L
                BudgetTier.FROM_100K_TO_500K -> refBudget != null && refBudget in 100_000L..500_000L
                BudgetTier.FROM_500K_TO_2M -> refBudget != null && refBudget in 500_001L..2_000_000L
                BudgetTier.OVER_2M -> refBudget != null && refBudget > 2_000_000L
                BudgetTier.UNKNOWN -> refBudget == null
            }
            if (!budgetOk) return@filter false

            when (filter.quickFilter) {
                QuickFilter.ALL -> true
                QuickFilter.NEW -> opp.status == "OPEN"
                QuickFilter.BIG_BUDGET -> (opp.lotBudgetEur ?: opp.totalBudgetEur ?: 0L) >= 750_000L
                QuickFilter.MY_REGION -> {
                    val regions = company?.serviceRegions.orEmpty().ifEmpty { listOfNotNull(company?.region) }
                    regions.isEmpty() || regions.any { it.equals(opp.region, ignoreCase = true) }
                }
                QuickFilter.STARTING_SOON -> opp.urgency == "HIGH" || opp.urgency == "CRITICAL"
                QuickFilter.MY_TRADES -> {
                    val specs = company?.specialties.orEmpty()
                    specs.isEmpty() || opp.lots.any { lot ->
                        specs.any { spec -> lot.contains(spec, ignoreCase = true) || spec.contains(lot, ignoreCase = true) }
                    } || breakdown.totalScore >= 70
                }
                QuickFilter.COMPLETE_DOSSIER -> opp.hasTechnicalDossier && opp.hasPlans && opp.hasSpecifications
                QuickFilter.OPEN -> opp.status == "OPEN"
                QuickFilter.VERIFIED -> opp.verificationStatus == "VERIFIED"
            }
        }

        return when (filter.sortOption) {
            RadarSort.SCORE_DESC -> filtered.sortedByDescending { it.second.totalScore }
            RadarSort.LOT_BUDGET_DESC -> filtered.sortedByDescending { it.first.lotBudgetEur ?: -1L }
            RadarSort.DEADLINE_ASC -> filtered.sortedBy { it.first.deadlineIso.ifBlank { "9999-12-31" } }
            RadarSort.RECENT -> filtered.sortedByDescending { it.first.createdAt?.seconds ?: 0L }
        }
    }

    /**
     * Pure matching helper used for SavedSearch -> Alert generation with strict deduplication keys.
     */
    fun matchesSavedSearch(
        opp: Opportunity,
        search: SavedSearch,
        company: CompanyProfile?,
    ): Boolean {
        if (!search.active || opp.status in setOf("EXPIRED", "CLOSED", "ARCHIVED")) return false
        if (search.country.isNotBlank() && !opp.country.equals(search.country, ignoreCase = true)) return false
        if (search.region.isNotBlank() && !opp.region.equals(search.region, ignoreCase = true)) return false
        if (search.contractType.isNotBlank() && !opp.contractType.equals(search.contractType, ignoreCase = true)) return false
        if (search.verifiedOnly && opp.verificationStatus != "VERIFIED") return false
        if (search.minLotBudgetEur != null) {
            val lot = opp.lotBudgetEur ?: return false
            if (lot < search.minLotBudgetEur) return false
        }
        if (search.maxLotBudgetEur != null) {
            val lot = opp.lotBudgetEur ?: return false
            if (lot > search.maxLotBudgetEur) return false
        }
        if (search.categories.isNotEmpty()) {
            val matchCat = search.categories.any { cat ->
                opp.categoryGroup.equals(cat, ignoreCase = true) ||
                    opp.lots.any { it.contains(cat, ignoreCase = true) }
            }
            if (!matchCat) return false
        }
        if (search.query.isNotBlank()) {
            val q = search.query.lowercase()
            val text = "${opp.title} ${opp.description} ${opp.city} ${opp.lots.joinToString(" ")}".lowercase()
            if (!text.contains(q)) return false
        }
        if (search.minScore > 0L) {
            val s = score(opp, company).totalScore
            if (s < search.minScore) return false
        }
        return true
    }

    fun buildAlertDedupKey(searchId: String, opportunityId: String, alertType: String): String =
        "${searchId.trim()}:${opportunityId.trim()}:${alertType.trim().uppercase()}"

    fun buildOpportunityDedupSignature(opp: Opportunity): String =
        "${opp.country.lowercase()}|${opp.postalCode.lowercase()}|${opp.title.lowercase().replace(Regex("\\s+"), " ").trim()}"

    fun formatEur(amount: Long?): String {
        if (amount == null) return "Inconnu"
        val nf = NumberFormat.getNumberInstance(Locale.FRANCE)
        return "${nf.format(amount)} €"
    }

    fun formatCompactEur(amount: Long?): String {
        if (amount == null) return "Inconnu"
        return when {
            amount >= 1_000_000L -> String.format(Locale.FRANCE, "%.1f M€", amount / 1_000_000.0)
            amount >= 1_000L -> "${amount / 1_000L} k€"
            else -> "$amount €"
        }
    }
}

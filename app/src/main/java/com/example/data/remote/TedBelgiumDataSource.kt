package com.example.data.remote

import com.example.core.TextSanitizer
import com.example.data.model.AwardedContractor
import com.example.data.model.Opportunity
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Real-time client for the official EU TED (Tenders Electronic Daily) Search API v3.
 * Free, public, requires no API key, and returns live Belgian public construction tenders
 * (CPV 45*) with direct links to publicprocurement.be documents / plans / CSC.
 *
 * Honesty rules:
 * - Never invents budgets, dates, or contacts.
 * - Leaves lotBudgetEur/totalBudgetEur null when unpublished (displayed as "Inconnu").
 * - Tags records as OFFICIAL_PORTAL with demoRecord = false.
 */
class TedBelgiumDataSource {

    companion object {
        private const val ENDPOINT = "https://api.ted.europa.eu/v3/notices/search"
        private const val TIMEOUT_MS = 12_000
        private const val MAX_BODY_CHARS = 1_500_000

        private val FIELDS = listOf(
            "publication-number",
            "notice-title",
            "buyer-name",
            "buyer-city",
            "buyer-post-code",
            "buyer-email",
            "classification-cpv",
            "publication-date",
            "deadline-receipt-request",
            "BT-27-Procedure",
            "BT-27-Lot",
            "BT-5131-Lot",
            "BT-5121-Lot",
            "BT-5071-Lot",
            "BT-15-Lot",
            "description-proc",
            "links",
        )
    }

    suspend fun fetchLiveBelgianTenders(
        todayDate: Date = Date(),
        limitAll: Int = 60,
        limitWithBudget: Int = 25,
        preferredTedLang: String = "fra",
    ): Result<List<Opportunity>> = withContext(Dispatchers.IO) {
        try {
            val todayCompact = SimpleDateFormat("yyyyMMdd", Locale.US).format(todayDate)
            val queryAll = "buyer-country IN (BEL) AND classification-cpv=45* AND deadline-receipt-request >= $todayCompact"
            val queryBudgeted = "$queryAll AND BT-27-Procedure >= 1"

            val primaryList = runCatching {
                parseNoticesJson(executePost(buildPayload(queryAll, limitAll)), todayDate, preferredTedLang)
            }.getOrThrow()

            val budgetedList = runCatching {
                parseNoticesJson(executePost(buildPayload(queryBudgeted, limitWithBudget)), todayDate, preferredTedLang)
            }.getOrDefault(emptyList())

            val merged = LinkedHashMap<String, Opportunity>()
            (budgetedList + primaryList).forEach { opp ->
                if (!merged.containsKey(opp.referenceCode)) {
                    merged[opp.referenceCode] = opp
                }
            }

            val sorted = merged.values.sortedWith(
                compareBy<Opportunity>(
                    { if (it.lotBudgetEur != null || it.totalBudgetEur != null) 0 else 1 },
                    { it.deadlineIso.ifBlank { "9999-12-31" } },
                )
            )
            Result.success(sorted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches real Belgian companies that recently won public construction tenders (CPV 45*).
     * These are active general contractors / specialists most likely to need subcontractors.
     */
    suspend fun fetchRecentBelgianAwardedContractors(
        todayDate: Date = Date(),
        limit: Int = 40,
        preferredTedLang: String = "fra",
    ): Result<List<AwardedContractor>> = withContext(Dispatchers.IO) {
        try {
            val cal = java.util.Calendar.getInstance().apply {
                time = todayDate
                add(java.util.Calendar.DAY_OF_YEAR, -120)
            }
            val sinceCompact = SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
            val fields = listOf(
                "publication-number",
                "notice-title",
                "buyer-name",
                "classification-cpv",
                "publication-date",
                "winner-name",
                "winner-city",
                "winner-internet-address",
                "winner-touchpoint-email",
                "total-value",
                "BT-5071-Lot",
                "links",
            )
            val fieldsArr = JSONArray().apply { fields.forEach { put(it) } }
            val query = "buyer-country IN (BEL) AND classification-cpv=45* AND notice-type IN (can-standard, can-social) AND publication-date >= $sinceCompact"
            val payload = JSONObject()
                .put("query", query)
                .put("fields", fieldsArr)
                .put("limit", limit)
                .put("page", 1)
                .toString()

            Result.success(parseAwardedContractorsJson(executePost(payload), preferredTedLang))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseAwardedContractorsJson(
        rawJson: String,
        preferredTedLang: String = "fra",
    ): List<AwardedContractor> {
        val root = JSONObject(rawJson)
        val notices = root.optJSONArray("notices") ?: return emptyList()
        val seen = LinkedHashMap<String, AwardedContractor>()
        val langOrder = buildLangPreference(preferredTedLang)

        for (i in 0 until notices.length()) {
            val n = notices.optJSONObject(i) ?: continue
            val pubNum = n.optString("publication-number").trim()
            if (pubNum.isBlank()) continue

            val winnerNames = pickLocalizedList(n.opt("winner-name"), langOrder)
            if (winnerNames.isEmpty()) continue

            val winnerCities = jsonArrayToStrings(n.optJSONArray("winner-city")).map(TextSanitizer::clean)
            val winnerWebs = jsonArrayToStrings(n.optJSONArray("winner-internet-address"))
            val winnerEmails = jsonArrayToStrings(n.optJSONArray("winner-touchpoint-email"))
            val nutsList = jsonArrayToStrings(n.optJSONArray("BT-5071-Lot"))
            val cpvList = jsonArrayToStrings(n.optJSONArray("classification-cpv"))

            val rawTitle = TextSanitizer.clean(pickLocalizedText(n.opt("notice-title"), langOrder))
                .ifBlank { "Marché attribué $pubNum" }
                .replace(Regex("^Belgique\\s*[–-]\\s*[^–-]+\\s*[–-]\\s*"), "")
                .trim()
                .take(180)
            val buyerName = TextSanitizer.clean(pickLocalizedText(n.opt("buyer-name"), langOrder)).take(160)
            val pubDate = n.optString("publication-date").take(10)
            val totalValue = parsePositiveEuro(n.opt("total-value"))
            val (categoryGroup, _) = mapCpvToCategoryAndLots(cpvList, rawTitle)

            val htmlLinks = n.optJSONObject("links")?.optJSONObject("html")
            val tedUrl = pickTedHtmlUrl(htmlLinks, preferredTedLang, pubNum)

            winnerNames.forEachIndexed { idx, name ->
                val cleanName = TextSanitizer.clean(name)
                if (cleanName.length < 2) return@forEachIndexed
                val city = winnerCities.getOrElse(idx) { winnerCities.firstOrNull().orEmpty() }
                    .ifBlank { "Belgique" }
                val key = "${cleanName.lowercase(Locale.US)}|$pubNum"
                if (seen.containsKey(key)) return@forEachIndexed

                val region = mapRegionFromNutsOrPostal(nutsList.firstOrNull().orEmpty(), "", city)
                val web = winnerWebs.getOrElse(idx) { "" }.takeIf { it.startsWith("http") }.orEmpty()
                val email = winnerEmails.getOrElse(idx) { "" }.takeIf { isUsableEmail(it) }.orEmpty()

                seen[key] = AwardedContractor(
                    id = "awd_${pubNum.replace("-", "_")}_$idx",
                    companyName = cleanName.take(140),
                    city = city.take(80),
                    region = region,
                    projectTitle = rawTitle,
                    buyerName = buyerName.ifBlank { "Pouvoir adjudicateur belge" },
                    publicationNumber = pubNum,
                    publicationDateIso = pubDate,
                    contractValueEur = totalValue,
                    categoryGroup = categoryGroup,
                    officialUrl = tedUrl,
                    websiteUrl = web,
                    publicEmail = email,
                )
            }
        }
        return seen.values.sortedWith(
            compareByDescending<AwardedContractor> { it.contractValueEur ?: -1L }
                .thenByDescending { it.publicationDateIso }
        )
    }

    private fun buildLangPreference(preferredTedLang: String): List<String> {
        val normalized = preferredTedLang.lowercase(Locale.US)
        return (listOf(normalized) + listOf("fra", "nld", "eng", "deu", "ron", "pol", "por", "spa", "mul")).distinct()
    }

    private fun pickTedHtmlUrl(htmlLinks: JSONObject?, preferredTedLang: String, pubNum: String): String {
        val keyOrder = (listOf(preferredTedLang.uppercase(Locale.US)) + listOf("FRA", "NLD", "ENG", "DEU", "RON", "POL", "POR", "SPA")).distinct()
        if (htmlLinks != null) {
            for (k in keyOrder) {
                val url = htmlLinks.optString(k)
                if (url.startsWith("http")) return url
            }
        }
        val portalLang = when (preferredTedLang.lowercase(Locale.US)) {
            "nld" -> "nl"
            "eng" -> "en"
            "deu" -> "de"
            "ron" -> "ro"
            "pol" -> "pl"
            "por" -> "pt"
            "spa" -> "es"
            else -> "fr"
        }
        return "https://ted.europa.eu/$portalLang/notice/-/detail/$pubNum"
    }

    private fun pickLocalizedList(raw: Any?, preferred: List<String> = listOf("fra", "nld", "eng", "deu", "mul")): List<String> = when (raw) {
        is JSONArray -> jsonArrayToStrings(raw).map(TextSanitizer::clean).filter { it.isNotBlank() }
        is String -> listOf(TextSanitizer.clean(raw)).filter { it.isNotBlank() }
        is JSONObject -> {
            for (lang in preferred) {
                val res = pickLocalizedList(raw.opt(lang), preferred)
                if (res.isNotEmpty()) return res
            }
            val keys = raw.keys()
            while (keys.hasNext()) {
                val res = pickLocalizedList(raw.opt(keys.next()), preferred)
                if (res.isNotEmpty()) return res
            }
            emptyList()
        }
        else -> emptyList()
    }

    private fun buildPayload(query: String, limit: Int): String {
        val fieldsArr = JSONArray()
        FIELDS.forEach { fieldsArr.put(it) }
        return JSONObject()
            .put("query", query)
            .put("fields", fieldsArr)
            .put("limit", limit)
            .put("page", 1)
            .toString()
    }

    private fun executePost(jsonBody: String): String {
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ChantierRadarBE/1.0")
        }
        return try {
            conn.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }?.take(MAX_BODY_CHARS).orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("TED API HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Pure JSON parser exposed for deterministic JVM unit testing.
     */
    fun parseNoticesJson(
        rawJson: String,
        now: Date = Date(),
        preferredTedLang: String = "fra",
    ): List<Opportunity> {
        val root = JSONObject(rawJson)
        val notices = root.optJSONArray("notices") ?: return emptyList()
        val results = mutableListOf<Opportunity>()
        val nowTs = Timestamp.now()
        val langOrder = buildLangPreference(preferredTedLang)

        for (i in 0 until notices.length()) {
            val n = notices.optJSONObject(i) ?: continue
            val pubNum = n.optString("publication-number").trim()
            if (pubNum.isBlank()) continue

            val safeDocId = "ted_" + pubNum.lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "_")

            val rawTitle = TextSanitizer.clean(pickLocalizedText(n.opt("notice-title"), langOrder))
                .ifBlank { "Marché de travaux $pubNum" }
                .replace(Regex("^Belgique\\s*[–-]\\s*[^–-]+\\s*[–-]\\s*"), "")
                .trim()
                .take(180)

            val description = TextSanitizer.clean(pickLocalizedText(n.opt("description-proc"), langOrder)).take(3800)
            val buyerName = TextSanitizer.clean(pickLocalizedText(n.opt("buyer-name"), langOrder)).take(160)

            val cpvList = jsonArrayToStrings(n.optJSONArray("classification-cpv")).distinct()
            val (categoryGroup, lots) = mapCpvToCategoryAndLots(cpvList, "$rawTitle $description")

            val nutsList = jsonArrayToStrings(n.optJSONArray("BT-5071-Lot"))
            val lotCity = TextSanitizer.clean(pickLocalizedText(n.opt("BT-5131-Lot"), langOrder))
            val buyerCity = TextSanitizer.clean(pickLocalizedText(n.opt("buyer-city"), langOrder))
            val city = lotCity.ifBlank { buyerCity }.ifBlank { "Belgique" }.take(80)

            val rawPostal = firstString(n.opt("BT-5121-Lot"))
                .ifBlank { firstString(n.opt("buyer-post-code")) }
                .replace(Regex("^B-"), "")
                .trim()
                .take(20)

            val region = mapRegionFromNutsOrPostal(nutsList.firstOrNull().orEmpty(), rawPostal, city)

            val procBudget = parsePositiveEuro(n.opt("BT-27-Procedure"))
            val lotBudget = parseFirstPositiveEuroFromAny(n.opt("BT-27-Lot"))
            val budgetStatus = if (procBudget != null || lotBudget != null) "ESTIMATED" else "UNKNOWN"

            val deadlineIso = firstString(n.opt("deadline-receipt-request")).take(10)
            val pubDateIso = n.optString("publication-date").take(10)
            val urgency = computeUrgency(deadlineIso, now)

            val docUrls = jsonArrayToStrings(n.optJSONArray("BT-15-Lot"))
                .filter { it.startsWith("https://") || it.startsWith("http://") }
            val linksObj = n.optJSONObject("links")?.optJSONObject("html")
            val tedUrl = pickTedHtmlUrl(linksObj, preferredTedLang, pubNum)

            val primaryDocUrl = docUrls.firstOrNull() ?: tedUrl
            val hasPublicProcDocs = docUrls.any { it.contains("publicprocurement.be", ignoreCase = true) }

            val rawEmail = firstString(n.opt("buyer-email")).trim()
            val validEmail = rawEmail.takeIf { isUsableEmail(it) }.orEmpty()

            val docNames = buildList {
                if (hasPublicProcDocs) add("Dossier & CSC officiel (publicprocurement.be)")
                add("Avis officiel TED ($pubNum)")
            }

            results += Opportunity(
                id = safeDocId,
                ownerId = "ted_official_be",
                referenceCode = pubNum,
                title = rawTitle,
                description = buildString {
                    if (description.isNotBlank()) append(description)
                    else append("Avis officiel publié sur TED Europa (Belgique). Consultez le lien officiel pour les plans et le cahier spécial des charges.")
                    if (pubDateIso.isNotBlank()) append("\n\nPublié le $pubDateIso.")
                    if (cpvList.isNotEmpty()) append(" Codes CPV : ${cpvList.take(4).joinToString(", ")}.")
                }.take(3950),
                clientName = buyerName.ifBlank { "Pouvoir adjudicateur belge" },
                country = "Belgique",
                region = region,
                province = region,
                city = city,
                postalCode = rawPostal,
                buildingType = inferBuildingType("$rawTitle $description"),
                projectNature = inferProjectNature("$rawTitle $description"),
                contractType = "PUBLIC",
                categoryGroup = categoryGroup,
                lots = lots,
                totalBudgetEur = procBudget,
                lotBudgetEur = lotBudget,
                currency = "EUR",
                budgetStatus = budgetStatus,
                deadlineIso = deadlineIso,
                urgency = urgency,
                status = "OPEN",
                visibility = "PUBLIC",
                hasTechnicalDossier = hasPublicProcDocs || docUrls.isNotEmpty(),
                hasPlans = hasPublicProcDocs,
                hasSpecifications = hasPublicProcDocs,
                documentNames = docNames,
                contactName = buyerName.ifBlank { "Service marchés publics" },
                contactRole = "Pouvoir adjudicateur",
                contactEmail = validEmail,
                showContactPublicly = validEmail.isNotBlank(),
                sourceName = "TED Europa · e-Procurement (BE)",
                sourceUrl = primaryDocUrl,
                sourceConfidence = "OFFICIAL_PORTAL",
                verificationStatus = "UNVERIFIED",
                demoRecord = false,
                createdAt = nowTs,
                updatedAt = nowTs,
            )
        }
        return results
    }

    private fun pickLocalizedText(raw: Any?, preferred: List<String> = listOf("fra", "nld", "eng", "deu", "mul")): String = when (raw) {
        is String -> raw.trim()
        is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { idx ->
            raw.optString(idx).trim().takeIf { it.isNotBlank() }
        }.orEmpty()
        is JSONObject -> {
            for (lang in preferred) {
                val v = raw.opt(lang)
                val text = pickLocalizedText(v, preferred)
                if (text.isNotBlank()) return text
            }
            val keys = raw.keys()
            while (keys.hasNext()) {
                val text = pickLocalizedText(raw.opt(keys.next()), preferred)
                if (text.isNotBlank()) return text
            }
            ""
        }
        else -> ""
    }

    private fun firstString(raw: Any?): String = when (raw) {
        is String -> raw.trim()
        is JSONArray -> if (raw.length() > 0) raw.optString(0).trim() else ""
        else -> ""
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }
    }

    private fun parsePositiveEuro(raw: Any?): Long? {
        if (raw == null || raw == JSONObject.NULL) return null
        val dbl = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.replace(",", ".").replace(" ", "").toDoubleOrNull()
            else -> null
        } ?: return null
        return if (dbl > 0 && dbl <= 500_000_000.0) dbl.toLong() else null
    }

    private fun parseFirstPositiveEuroFromAny(raw: Any?): Long? = when (raw) {
        is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { parsePositiveEuro(raw.opt(it)) }
        else -> parsePositiveEuro(raw)
    }

    private fun isUsableEmail(email: String): Boolean {
        val lower = email.lowercase(Locale.US)
        if (!lower.contains("@") || !lower.contains(".")) return false
        val blocked = listOf("wrong.email", "noreply", "no-reply", "example.", "test@")
        return blocked.none { lower.contains(it) }
    }

    private fun computeUrgency(deadlineIso: String, now: Date): String {
        if (deadlineIso.length < 10) return "NORMAL"
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dl = sdf.parse(deadlineIso) ?: return "NORMAL"
            val days = TimeUnit.MILLISECONDS.toDays(dl.time - now.time)
            when {
                days <= 7 -> "CRITICAL"
                days <= 21 -> "HIGH"
                days <= 45 -> "NORMAL"
                else -> "LOW"
            }
        }.getOrDefault("NORMAL")
    }

    private fun mapRegionFromNutsOrPostal(nuts: String, postalCode: String, city: String): String {
        val n = nuts.uppercase(Locale.US)
        when {
            n.startsWith("BE1") -> return "Bruxelles-Capitale"
            n.startsWith("BE21") -> return "Anvers"
            n.startsWith("BE22") -> return "Limbourg"
            n.startsWith("BE23") -> return "Flandre-Orientale"
            n.startsWith("BE24") -> return "Brabant flamand"
            n.startsWith("BE25") -> return "Flandre-Occidentale"
            n.startsWith("BE31") -> return "Brabant wallon"
            n.startsWith("BE32") -> return "Hainaut"
            n.startsWith("BE33") -> return "Liège"
            n.startsWith("BE34") -> return "Luxembourg (BE)"
            n.startsWith("BE35") -> return "Namur"
        }
        val cp = postalCode.take(4).toIntOrNull()
        if (cp != null) {
            return when (cp) {
                in 1000..1299 -> "Bruxelles-Capitale"
                in 1300..1499 -> "Brabant wallon"
                in 1500..1999, in 3000..3499 -> "Brabant flamand"
                in 2000..2999 -> "Anvers"
                in 3500..3999 -> "Limbourg"
                in 4000..4999 -> "Liège"
                in 5000..5999 -> "Namur"
                in 6000..6599, in 7000..7999 -> "Hainaut"
                in 6600..6999 -> "Luxembourg (BE)"
                in 8000..8999 -> "Flandre-Occidentale"
                in 9000..9999 -> "Flandre-Orientale"
                else -> "Bruxelles-Capitale"
            }
        }
        val c = city.lowercase(Locale.FRENCH)
        return when {
            c.contains("brussel") || c.contains("bruxell") || c.contains("uccle") || c.contains("ukkel") -> "Bruxelles-Capitale"
            c.contains("antwerp") || c.contains("anvers") || c.contains("geel") -> "Anvers"
            c.contains("liège") || c.contains("liege") -> "Liège"
            c.contains("gent") || c.contains("gand") -> "Flandre-Orientale"
            c.contains("namur") || c.contains("namen") -> "Namur"
            c.contains("mons") || c.contains("charleroi") -> "Hainaut"
            else -> "Bruxelles-Capitale"
        }
    }

    private fun mapCpvToCategoryAndLots(cpvs: List<String>, text: String): Pair<String, List<String>> {
        val primary = cpvs.firstOrNull().orEmpty()
        val lower = text.lowercase(Locale.FRENCH)
        val lots = linkedSetOf<String>()

        if (lower.contains("hvac") || lower.contains("chauffage") || lower.contains("verwarming")) lots += "HVAC"
        if (lower.contains("électric") || lower.contains("electric") || lower.contains("elektr")) lots += "Électricité"
        if (lower.contains("sanitair") || lower.contains("plomb") || lower.contains("loodgiet")) lots += "Plomberie"
        if (lower.contains("toitur") || lower.contains("dak")) lots += "Toiture"
        if (lower.contains("façad") || lower.contains("facad") || lower.contains("gevel")) lots += "Façade"
        if (lower.contains("isol")) lots += "Isolation"
        if (lower.contains("menuiser") || lower.contains("châssis") || lower.contains("ramen") || lower.contains("schrijn")) lots += "Menuiserie extérieure"
        if (lower.contains("peintur") || lower.contains("schilder")) lots += "Peinture"
        if (lower.contains("démolit") || lower.contains("demolit") || lower.contains("sloop")) lots += "Démolition"
        if (lower.contains("béton") || lower.contains("beton")) lots += "Béton"

        val group = when {
            primary.startsWith("451") -> {
                lots.addAll(listOf("Terrassement", "Démolition").take(if (lots.isEmpty()) 2 else 1))
                "Gros œuvre"
            }
            primary.startsWith("45261") -> {
                lots += "Toiture"; lots += "Étanchéité"
                "Enveloppe du bâtiment"
            }
            primary.startsWith("4531") -> {
                lots += "Électricité"
                "Techniques spéciales"
            }
            primary.startsWith("4532") -> {
                lots += "Isolation"
                "Enveloppe du bâtiment"
            }
            primary.startsWith("4533") -> {
                lots += "HVAC"; lots += "Plomberie"
                "Techniques spéciales"
            }
            primary.startsWith("453") -> {
                if (lots.isEmpty()) lots += "Électricité"
                "Techniques spéciales"
            }
            primary.startsWith("4542") -> {
                lots += "Menuiserie intérieure"
                "Finitions"
            }
            primary.startsWith("4543") || primary.startsWith("4544") -> {
                if (lots.isEmpty()) lots += "Peinture"
                "Finitions"
            }
            primary.startsWith("454") -> {
                lots += "Parachèvement"
                "Finitions"
            }
            else -> {
                if (lots.isEmpty()) lots += "Gros œuvre"
                "Gros œuvre"
            }
        }
        return group to lots.toList().take(5)
    }

    private fun inferBuildingType(text: String): String {
        val l = text.lowercase(Locale.FRENCH)
        return when {
            l.contains("hôpital") || l.contains("hopital") || l.contains("chu ") || l.contains("ziekenhuis") || l.contains("clinique") -> "Hôpitaux"
            l.contains("école") || l.contains("ecole") || l.contains("school") || l.contains("université") || l.contains("universiteit") -> "Écoles"
            l.contains("logement") || l.contains("appartement") || l.contains("woning") || l.contains("résidence") -> "Immeubles résidentiels"
            l.contains("bureau") || l.contains("kantoor") -> "Bureaux"
            l.contains("entrepôt") || l.contains("magazijn") || l.contains("loods") -> "Entrepôts"
            l.contains("parking") -> "Parking"
            l.contains("zwembad") || l.contains("piscine") || l.contains("route") || l.contains("weg") || l.contains("pont") || l.contains("brug") -> "Infrastructures"
            else -> "Bâtiments publics"
        }
    }

    private fun inferProjectNature(text: String): String {
        val l = text.lowercase(Locale.FRENCH)
        return when {
            l.contains("rénovation") || l.contains("renovation") || l.contains("renovatie") || l.contains("transformation") -> "RENOVATION"
            l.contains("extension") || l.contains("uitbreiding") -> "EXTENSION"
            l.contains("infrastructure") || l.contains("voirie") || l.contains("weg") || l.contains("spoor") -> "INFRASTRUCTURE"
            else -> "NEW_BUILD"
        }
    }
}

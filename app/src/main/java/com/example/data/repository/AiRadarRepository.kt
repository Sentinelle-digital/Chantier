package com.example.data.repository

import android.util.Log
import com.example.data.model.AiDossierAnalysis
import com.example.data.model.CompanyProfile
import com.example.data.model.Opportunity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRadarRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ExtractedTenderDraft(
    val title: String,
    val description: String,
    val clientName: String,
    val city: String,
    val region: String,
    val country: String,
    val categoryGroup: String,
    val lots: List<String>,
    val lotBudgetEur: Long?,
    val totalBudgetEur: Long?,
    val budgetStatus: String,
    val contractType: String,
    val deadlineIso: String,
    val startDateIso: String,
    val missingDataNotes: List<String>,
)

/**
 * Cloud Gemini integration via Firebase AI Logic with explicit ThinkingConfig,
 * structured JSON schemas, streaming, and split-timeout failover.
 * Never returns mocked/hardcoded AI answers.
 */
class AiRadarRepository {

    private val systemPrompt = content("system") {
        text(
            "Tu es l'analyste technique B2B de Chantier Radar Pro (secteur construction Belgique/Europe). " +
                "Règles absolues : n'invente JAMAIS un budget, une date ou un contact absent des données. " +
                "Si une information manque, indique-la explicitement comme inconnue ou manquante. " +
                "Ne garantis jamais l'attribution d'un marché. Réponds de façon concise, opérationnelle et structurée en français."
        )
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Synthèse exécutive claire en 2-3 phrases."),
            "keyRequirements" to Schema.array(Schema.string(), "Exigences techniques ou agréments clés."),
            "detectedLots" to Schema.array(Schema.string(), "Lots de travaux identifiés."),
            "deadlines" to Schema.array(Schema.string(), "Échéances et dates connues (ou 'Inconnue')."),
            "missingDocuments" to Schema.array(Schema.string(), "Pièces ou informations manquantes."),
            "risks" to Schema.array(Schema.string(), "Points de vigilance contractuels ou techniques."),
            "checklist" to Schema.array(Schema.string(), "Checklist opérationnelle de candidature."),
            "sourceNote" to Schema.string("Trace de la source analysée et avertissement de vérification humaine."),
        )
    )

    private val extractionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Titre professionnel du chantier ou lot."),
            "description" to Schema.string("Description fidèle au texte source sans invention."),
            "clientName" to Schema.string("Donneur d'ordre si mentionné, sinon chaîne vide."),
            "city" to Schema.string("Ville si mentionnée, sinon chaîne vide."),
            "region" to Schema.string("Région belge/européenne si identifiable, sinon Bruxelles-Capitale."),
            "country" to Schema.string("Pays (défaut Belgique si indice BE)."),
            "categoryGroup" to Schema.string("Un parmi: Gros œuvre, Techniques spéciales, Enveloppe du bâtiment, Finitions."),
            "lots" to Schema.array(Schema.string(), "Lots cités."),
            "lotBudgetEur" to Schema.integer("Budget du lot en EUR si explicitement mentionné, sinon 0.", nullable = true),
            "totalBudgetEur" to Schema.integer("Budget global en EUR si explicitement mentionné, sinon 0.", nullable = true),
            "budgetStatus" to Schema.enumeration(listOf("CONFIRMED", "ESTIMATED", "UNKNOWN")),
            "contractType" to Schema.enumeration(listOf("PUBLIC", "PRIVATE")),
            "deadlineIso" to Schema.string("Date limite YYYY-MM-DD si mentionnée, sinon vide."),
            "startDateIso" to Schema.string("Date démarrage YYYY-MM-DD si mentionnée, sinon vide."),
            "missingDataNotes" to Schema.array(Schema.string(), "Données manquantes à vérifier manuellement."),
        ),
        optionalProperties = listOf("lotBudgetEur", "totalBudgetEur")
    )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryAnalysisModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, analysisSchema) }
    private val fallbackAnalysisModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, analysisSchema) }

    private val primaryExtractModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, extractionSchema) }
    private val fallbackExtractModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, extractionSchema) }

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String, onDelta: (String) -> Unit): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                onDelta(sb.toString())
            }
        }
        return sb.toString()
    }

    suspend fun analyzeOpportunity(
        opportunity: Opportunity,
        company: CompanyProfile?,
    ): Result<AiDossierAnalysis> = try {
        val prompt = buildString {
            appendLine("Analyse cette fiche chantier par rapport au profil entreprise ci-dessous.")
            appendLine("--- FICHE CHANTIER (Source: ${opportunity.sourceName}, Demo=${opportunity.demoRecord}) ---")
            appendLine("Référence: ${opportunity.referenceCode}")
            appendLine("Titre: ${opportunity.title}")
            appendLine("Description: ${opportunity.description}")
            appendLine("Zone: ${opportunity.city}, ${opportunity.region}, ${opportunity.country}")
            appendLine("Type: ${opportunity.buildingType} | Nature: ${opportunity.projectNature} | Contrat: ${opportunity.contractType}")
            appendLine("Catégorie: ${opportunity.categoryGroup} | Lots: ${opportunity.lots.joinToString()}")
            appendLine("Budget global: ${opportunity.totalBudgetEur?.let { "$it EUR" } ?: "Inconnu"}")
            appendLine("Budget lot: ${opportunity.lotBudgetEur?.let { "$it EUR" } ?: "Inconnu"} (statut: ${opportunity.budgetStatus})")
            appendLine("Démarrage: ${opportunity.startDateIso.ifBlank { "Inconnu" }} | Échéance: ${opportunity.deadlineIso.ifBlank { "Inconnue" }}")
            appendLine("Dossier technique: ${opportunity.hasTechnicalDossier}, Plans: ${opportunity.hasPlans}, CSC: ${opportunity.hasSpecifications}")
            appendLine("Qualification exigée: ${opportunity.qualificationLevel.ifBlank { "Non précisée" }}")
            appendLine("Conditions: ${opportunity.applicationTerms.ifBlank { "Non précisées" }}")
            if (company != null) {
                appendLine("--- PROFIL ENTREPRISE ---")
                appendLine("Nom: ${company.tradeName} | Rôle: ${company.profileRole}")
                appendLine("Spécialités: ${company.specialties.joinToString().ifBlank { "Non renseignées" }}")
                appendLine("Zones: ${company.serviceRegions.joinToString().ifBlank { company.region }}")
                appendLine("Certifications: ${company.certifications.joinToString().ifBlank { "Non renseignées" }}")
            }
        }

        val rawJson = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            streamText(model, prompt) {}
        }
        if (rawJson.isBlank()) return Result.failure(IllegalStateException("Réponse IA vide."))
        val obj = JSONObject(rawJson)
        fun arr(key: String): List<String> {
            val a = obj.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } }
        }
        Result.success(
            AiDossierAnalysis(
                summary = obj.optString("summary"),
                keyRequirements = arr("keyRequirements"),
                detectedLots = arr("detectedLots"),
                deadlines = arr("deadlines"),
                missingDocuments = arr("missingDocuments"),
                risks = arr("risks"),
                checklist = arr("checklist"),
                sourceNote = obj.optString("sourceNote")
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI analysis timed out", e)
        Result.failure(Exception("Analyse IA expirée. Veuillez réessayer."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI analysis failed", e)
        Result.failure(e)
    }

    suspend fun draftRfiMessage(
        opportunity: Opportunity,
        company: CompanyProfile?,
        onStreamUpdate: (String) -> Unit,
    ): Result<String> = try {
        val prompt = """
            Rédige un brouillon professionnel et concis (maximum 180 mots) de demande d'informations (RFI) / manifestation d'intérêt pour :
            - Chantier : ${opportunity.title} (Réf. ${opportunity.referenceCode})
            - Zone : ${opportunity.city}, ${opportunity.region}
            - Lots : ${opportunity.lots.joinToString().ifBlank { opportunity.categoryGroup }}
            - Pièces manquantes connues : ${
                listOfNotNull(
                    if (!opportunity.hasTechnicalDossier) "dossier technique" else null,
                    if (!opportunity.hasPlans) "plans" else null,
                    if (!opportunity.hasSpecifications) "cahier des charges" else null
                ).joinToString().ifBlank { "aucune pièce manquante signalée" }
            }
            - Entreprise candidate : ${company?.tradeName?.ifBlank { "Notre entreprise" } ?: "Notre entreprise"}
            - Spécialités : ${company?.specialties?.joinToString().orEmpty().ifBlank { "à compléter" }}
            Ne pas inventer de chiffres ni de coordonnées personnelles. Termine par des formules de politesse B2B sobrees.
        """.trimIndent()

        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            streamText(model, prompt, onStreamUpdate)
        }
        if (text.isBlank()) Result.failure(IllegalStateException("Réponse IA vide."))
        else Result.success(text)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI RFI draft timed out", e)
        Result.failure(Exception("Génération du brouillon expirée. Veuillez réessayer."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI RFI draft failed", e)
        Result.failure(e)
    }

    suspend fun extractTenderFromNotice(rawNotice: String): Result<ExtractedTenderDraft> = try {
        require(rawNotice.trim().length >= 20) { "Collez au moins 20 caractères d'avis de marché." }
        val prompt = "Extrais fidèlement les champs structurés de cet avis de marché ou email de sous-traitance. Mets budgetStatus=UNKNOWN et null/0 si le budget n'est pas indiqué.\n\n---\n${rawNotice.take(6000)}\n---"
        val rawJson = runWithFallback(primaryExtractModel, fallbackExtractModel) { model ->
            streamText(model, prompt) {}
        }
        if (rawJson.isBlank()) return Result.failure(IllegalStateException("Extraction IA vide."))
        val obj = JSONObject(rawJson)
        val lotsArr = obj.optJSONArray("lots")
        val lots = if (lotsArr != null) (0 until lotsArr.length()).mapNotNull { lotsArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
        val missingArr = obj.optJSONArray("missingDataNotes")
        val missing = if (missingArr != null) (0 until missingArr.length()).mapNotNull { missingArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
        val lotRaw = if (obj.isNull("lotBudgetEur")) null else obj.optLong("lotBudgetEur", 0L).takeIf { it > 0L }
        val totalRaw = if (obj.isNull("totalBudgetEur")) null else obj.optLong("totalBudgetEur", 0L).takeIf { it > 0L }
        Result.success(
            ExtractedTenderDraft(
                title = obj.optString("title"),
                description = obj.optString("description"),
                clientName = obj.optString("clientName"),
                city = obj.optString("city"),
                region = obj.optString("region", "Bruxelles-Capitale"),
                country = obj.optString("country", "Belgique"),
                categoryGroup = obj.optString("categoryGroup", "Techniques spéciales"),
                lots = lots,
                lotBudgetEur = lotRaw,
                totalBudgetEur = totalRaw,
                budgetStatus = obj.optString("budgetStatus", if (lotRaw != null) "ESTIMATED" else "UNKNOWN"),
                contractType = obj.optString("contractType", "PRIVATE"),
                deadlineIso = obj.optString("deadlineIso"),
                startDateIso = obj.optString("startDateIso"),
                missingDataNotes = missing,
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI extraction timed out", e)
        Result.failure(Exception("Extraction IA expirée. Veuillez réessayer."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI extraction failed", e)
        Result.failure(e)
    }
}

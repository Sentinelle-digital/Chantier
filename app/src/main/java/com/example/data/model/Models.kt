package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Enums (Safe matching against Firestore strings) ---

enum class UserRole {
    USER, COMPANY_OWNER, COMPANY_ADMIN, COMPANY_MEMBER, PROJECT_PUBLISHER, MODERATOR, PLATFORM_ADMIN;
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: COMPANY_OWNER }
}

enum class ProfileRole(val labelFr: String, val labelNl: String, val labelEn: String) {
    GENERAL_CONTRACTOR("Entreprise générale", "Hoofdaannemer", "General contractor"),
    SUBCONTRACTOR("Sous-traitant spécialisé", "Onderaannemer", "Subcontractor"),
    COMPANY_OWNER("Patron d'entreprise", "Bedrijfsleider", "Company owner"),
    SITE_MANAGER("Chef de chantier", "Werfleider", "Site manager"),
    CLIENT_PROMOTER("Donneur d'ordre / Promoteur", "Opdrachtgever / Promotor", "Client / Promoter");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: SUBCONTRACTOR }
}

enum class SubscriptionPlan(val label: String, val priceMonthlyEur: String) {
    FREE("FREE", "0 €"),
    PRO("PRO", "79 €"),
    BUSINESS("BUSINESS", "199 €"),
    ENTERPRISE("ENTERPRISE", "Sur devis");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: FREE }
}

enum class VerificationStatus {
    UNVERIFIED, PENDING, VERIFIED, REJECTED, FLAGGED;
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: UNVERIFIED }
}

enum class ProjectNature(val labelFr: String, val labelNl: String, val labelEn: String) {
    NEW_BUILD("Construction neuve", "Nieuwbouw", "New build"),
    RENOVATION("Rénovation", "Renovatie", "Renovation"),
    EXTENSION("Extension", "Uitbreiding", "Extension"),
    INFRASTRUCTURE("Infrastructure", "Infrastructuur", "Infrastructure");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: NEW_BUILD }
}

enum class ContractType(val labelFr: String, val labelNl: String, val labelEn: String) {
    PUBLIC("Marché public", "Overheidsopdracht", "Public tender"),
    PRIVATE("Marché privé", "Privémarkt", "Private contract");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: PRIVATE }
}

enum class BudgetStatus(val labelFr: String, val labelNl: String, val labelEn: String) {
    CONFIRMED("Confirmé", "Bevestigd", "Confirmed"),
    ESTIMATED("Estimé", "Geschat", "Estimated"),
    UNKNOWN("Inconnu", "Onbekend", "Unknown");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: UNKNOWN }
}

enum class UrgencyLevel(val labelFr: String) {
    LOW("Faible"), NORMAL("Standard"), HIGH("Élevée"), CRITICAL("Critique");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: NORMAL }
}

enum class OpportunityStatus(val labelFr: String) {
    OPEN("Ouverte"), IN_PROGRESS("En cours"), CLOSED("Clôturée"), EXPIRED("Expirée"), ARCHIVED("Archivée"), DRAFT("Brouillon");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: OPEN }
}

enum class AlertFrequency(val labelFr: String) {
    IMMEDIATE("Immédiat"),
    MIN_15("15 min"),
    HOUR_1("1 heure"),
    HOUR_6("6 heures"),
    DAILY("Quotidien"),
    WEEKLY("Hebdomadaire"),
    DISABLED("Désactivé");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: DAILY }
}

enum class CrmStage(val labelFr: String, val labelNl: String, val labelEn: String, val defaultProb: Int) {
    DISCOVERED("Découvert", "Ontdekt", "Discovered", 10),
    SAVED("Sauvegardé", "Bewaard", "Saved", 15),
    CONTACT_IDENTIFIED("Contact identifié", "Contact gevonden", "Contact found", 20),
    CONTACTED("Contact effectué", "Gecontacteerd", "Contacted", 30),
    RFI_SENT("Demande d'info", "Info aangevraagd", "RFI sent", 35),
    INVITED_TO_BID("Invité à chiffrer", "Uitgenodigd", "Invited to bid", 50),
    QUOTE_IN_PROGRESS("Devis en cours", "Offerte bezig", "Quote in progress", 60),
    QUOTE_SENT("Devis envoyé", "Offerte verstuurd", "Quote sent", 70),
    NEGOTIATION("Négociation", "Onderhandeling", "Negotiation", 80),
    AWARDED("Offre retenue", "Geselecteerd", "Awarded", 90),
    WON("Chantier gagné", "Gewonnen", "Won", 100),
    REJECTED("Offre refusée", "Geweigerd", "Rejected", 0),
    LOST("Chantier perdu", "Verloren", "Lost", 0),
    EXPIRED("Expiré", "Verlopen", "Expired", 0);
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: DISCOVERED }
}

enum class ApplicationType(val labelFr: String) {
    RFI("Demande d'informations"),
    INTEREST("Manifestation d'intérêt"),
    QUOTE_REQUEST("Invitation à remettre devis"),
    FULL_APPLICATION("Candidature complète");
    companion object { fun safe(raw: String?) = entries.firstOrNull { it.name == raw } ?: INTEREST }
}

// --- Firestore Data Models (@Keep, @IgnoreExtraProperties, defaults, no `is`-prefixed Booleans) ---

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "COMPANY_OWNER",
    val preferredLanguage: String = "FR",
    val plan: String = "FREE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CompanyProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tradeName: String = "",
    val legalName: String = "",
    val bceNumber: String = "",
    val vatNumber: String = "",
    val address: String = "",
    val country: String = "Belgique",
    val region: String = "Bruxelles-Capitale",
    val website: String = "",
    val phone: String = "",
    val email: String = "",
    val managerName: String = "",
    val companySize: String = "10-49",
    val employeeCount: Long = 0L,
    val profileRole: String = "SUBCONTRACTOR",
    val specialties: List<String> = emptyList(),
    val serviceRegions: List<String> = listOf("Bruxelles-Capitale"),
    val certifications: List<String> = emptyList(),
    val qualifications: String = "",
    val references: String = "",
    val productionCapacity: String = "",
    val availableTeams: Long = 0L,
    val insuranceInfo: String = "",
    val languages: List<String> = listOf("FR"),
    val verificationStatus: String = "UNVERIFIED",
    val badges: List<String> = emptyList(),
    val documentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Opportunity(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val referenceCode: String = "",
    val title: String = "",
    val description: String = "",
    val clientName: String = "",
    val generalContractor: String = "",
    val promoter: String = "",
    val country: String = "Belgique",
    val region: String = "Bruxelles-Capitale",
    val province: String = "",
    val city: String = "",
    val postalCode: String = "",
    val buildingType: String = "Bureaux",
    val projectNature: String = "NEW_BUILD",
    val contractType: String = "PRIVATE",
    val categoryGroup: String = "Techniques spéciales",
    val lots: List<String> = emptyList(),
    val totalBudgetEur: Long? = null,
    val lotBudgetEur: Long? = null,
    val currency: String = "EUR",
    val budgetStatus: String = "UNKNOWN",
    val startDateIso: String = "",
    val durationMonths: Long? = null,
    val deadlineIso: String = "",
    val urgency: String = "NORMAL",
    val status: String = "OPEN",
    val visibility: String = "PUBLIC",
    val qualificationLevel: String = "",
    val companiesNeeded: Long? = null,
    val applicationTerms: String = "",
    val hasTechnicalDossier: Boolean = false,
    val hasPlans: Boolean = false,
    val hasSpecifications: Boolean = false,
    val documentNames: List<String> = emptyList(),
    val contactName: String = "",
    val contactRole: String = "",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val showContactPublicly: Boolean = false,
    val sourceName: String = "Publication directe",
    val sourceUrl: String = "",
    val sourceConfidence: String = "VERIFIED_DIRECT",
    val verificationStatus: String = "UNVERIFIED",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedOpportunity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opportunityId: String = "",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedSearch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val query: String = "",
    val country: String = "",
    val region: String = "",
    val categories: List<String> = emptyList(),
    val minLotBudgetEur: Long? = null,
    val maxLotBudgetEur: Long? = null,
    val contractType: String = "",
    val minScore: Long = 0L,
    val verifiedOnly: Boolean = false,
    val frequency: String = "DAILY",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AlertItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dedupKey: String = "",
    val searchId: String = "",
    val opportunityId: String = "",
    val title: String = "",
    val message: String = "",
    val alertType: String = "NEW_MATCH",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CrmEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opportunityId: String = "",
    val title: String = "",
    val clientName: String = "",
    val region: String = "",
    val stage: String = "DISCOVERED",
    val contactName: String = "",
    val internalOwner: String = "",
    val estimatedAmountEur: Long? = null,
    val probabilityPct: Long = 20L,
    val nextAction: String = "",
    val reminderDateIso: String = "",
    val decisionDateIso: String = "",
    val lossReason: String = "",
    val notes: String = "",
    val activityLog: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ApplicationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opportunityId: String = "",
    val opportunityTitle: String = "",
    val publisherUid: String = "",
    val applicationType: String = "INTEREST",
    val message: String = "",
    val references: String = "",
    val attachedDocs: List<String> = emptyList(),
    val status: String = "SENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val opportunityId: String = "",
    val opportunityTitle: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val group: String = "",
    val nameFr: String = "",
    val nameNl: String = "",
    val nameEn: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "OPPORTUNITY",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// --- Domain Value Types (Non-Firestore) ---

data class ScoreBreakdown(
    val totalScore: Int,
    val label: String,
    val explanation: String,
    val factors: List<ScoreFactor>,
)

data class ScoreFactor(
    val name: String,
    val points: Int,
    val maxPoints: Int,
    val detail: String,
)

data class AiDossierAnalysis(
    val summary: String,
    val keyRequirements: List<String>,
    val detectedLots: List<String>,
    val deadlines: List<String>,
    val missingDocuments: List<String>,
    val risks: List<String>,
    val checklist: List<String>,
    val sourceNote: String,
)

data class RadarFilterState(
    val query: String = "",
    val quickFilter: QuickFilter = QuickFilter.ALL,
    val country: String = "",
    val region: String = "",
    val categoryGroup: String = "",
    val buildingType: String = "",
    val contractType: String = "",
    val projectNature: String = "",
    val minLotBudgetEur: Long? = null,
    val maxLotBudgetEur: Long? = null,
    val requireTechnicalDossier: Boolean = false,
    val requirePlans: Boolean = false,
    val requireSpecs: Boolean = false,
    val verifiedOnly: Boolean = false,
    val hideDemo: Boolean = false,
    val radiusKm: Int = 100,
    val budgetTier: BudgetTier = BudgetTier.ALL,
    val sortOption: RadarSort = RadarSort.SCORE_DESC,
)

enum class BudgetTier(val labelFr: String) {
    ALL("Tous prix"),
    UNDER_100K("< 100 k€"),
    FROM_100K_TO_500K("100–500 k€"),
    FROM_500K_TO_2M("500 k€–2 M€"),
    OVER_2M("> 2 M€"),
    UNKNOWN("Budget inconnu"),
}

data class AwardedContractor(
    val id: String,
    val companyName: String,
    val city: String,
    val region: String,
    val projectTitle: String,
    val buyerName: String,
    val publicationNumber: String,
    val publicationDateIso: String,
    val contractValueEur: Long?,
    val categoryGroup: String,
    val officialUrl: String,
    val websiteUrl: String,
    val publicEmail: String,
)

enum class QuickFilter {
    ALL, NEW, BIG_BUDGET, MY_REGION, STARTING_SOON, MY_TRADES, COMPLETE_DOSSIER, OPEN, VERIFIED
}

enum class RadarSort(val labelFr: String) {
    SCORE_DESC("Score IA"),
    LOT_BUDGET_DESC("Budget lot"),
    DEADLINE_ASC("Échéance"),
    RECENT("Plus récents"),
}

package com.example.data.repository

import com.example.data.model.AlertItem
import com.example.data.model.ApplicationItem
import com.example.data.model.CatalogData
import com.example.data.model.ChatMessage
import com.example.data.model.CompanyProfile
import com.example.data.model.Conversation
import com.example.data.model.CrmEntry
import com.example.data.model.Opportunity
import com.example.data.model.SavedOpportunity
import com.example.data.model.SavedSearch
import com.example.data.model.UserAccount
import com.example.domain.OpportunityScoringEngine
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory workspace backing "Libre accès" mode so users can explore and test
 * the full app without signing in, without touching Firestore or weakening rules.
 * All demo catalog items remain explicitly tagged (`demoRecord = true`).
 */
class GuestWorkspaceState(val guestUid: String = "local_guest") {

    private val initialDemos: List<Opportunity> =
        CatalogData.buildDemoOpportunities(guestUid).map { opp ->
            opp.copy(
                id = opp.referenceCode.lowercase().replace(Regex("[^a-z0-9_-]"), "_"),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            )
        }

    val account = MutableStateFlow<UserAccount?>(
        UserAccount(
            id = guestUid,
            userId = guestUid,
            displayName = "Libre accès",
            email = "",
            role = "COMPANY_OWNER",
            preferredLanguage = "FR",
            plan = "FREE",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
    )

    val company = MutableStateFlow<CompanyProfile?>(
        CompanyProfile(
            id = guestUid,
            userId = guestUid,
            tradeName = "Espace Libre Accès",
            country = "Belgique",
            region = "Bruxelles-Capitale",
            profileRole = "SUBCONTRACTOR",
            specialties = listOf("Électricité", "HVAC", "Domotique"),
            serviceRegions = listOf("Bruxelles-Capitale", "Brabant wallon"),
            verificationStatus = "UNVERIFIED",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
    )

    val publicOpportunities = MutableStateFlow<List<Opportunity>>(emptyList())
    val myPublications = MutableStateFlow<List<Opportunity>>(emptyList())
    val savedOpportunities = MutableStateFlow<List<SavedOpportunity>>(emptyList())
    val savedSearches = MutableStateFlow<List<SavedSearch>>(
        listOf(
            SavedSearch(
                id = "guest_search_1",
                userId = guestUid,
                name = "Techniques spéciales · Belgique",
                country = "Belgique",
                categories = listOf("Techniques spéciales"),
                minScore = 50L,
                frequency = "DAILY",
                active = true,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            )
        )
    )
    val alerts = MutableStateFlow<List<AlertItem>>(emptyList())
    val crmEntries = MutableStateFlow<List<CrmEntry>>(emptyList())
    val applications = MutableStateFlow<List<ApplicationItem>>(emptyList())
    val conversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val messagesByConv = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messagesByConv.map { it[conversationId].orEmpty() }

    fun loadDemoCatalog(): Int {
        val currentIds = publicOpportunities.value.map { it.id }.toSet()
        val missing = initialDemos.filter { it.id !in currentIds }
        if (missing.isNotEmpty()) {
            publicOpportunities.value = missing + publicOpportunities.value
        }
        return initialDemos.size
    }

    fun toggleSave(opp: Opportunity, currentlySaved: Boolean): Boolean {
        return if (currentlySaved) {
            savedOpportunities.value = savedOpportunities.value.filterNot { it.opportunityId == opp.id }
            false
        } else {
            val item = SavedOpportunity(
                id = opp.id,
                userId = guestUid,
                opportunityId = opp.id,
                title = opp.title,
                createdAt = Timestamp.now(),
            )
            savedOpportunities.value = listOf(item) + savedOpportunities.value.filterNot { it.opportunityId == opp.id }
            true
        }
    }

    fun saveCrm(entry: CrmEntry) {
        val now = Timestamp.now()
        if (entry.id.isBlank()) {
            val created = entry.copy(
                id = "crm_${UUID.randomUUID().toString().take(8)}",
                userId = guestUid,
                activityLog = entry.activityLog.ifEmpty { listOf("Opportunité ajoutée au pipeline CRM (local)") },
                createdAt = now,
                updatedAt = now,
            )
            crmEntries.value = listOf(created) + crmEntries.value
        } else {
            crmEntries.value = crmEntries.value.map {
                if (it.id == entry.id) entry.copy(userId = guestUid, updatedAt = now) else it
            }
        }
    }

    fun deleteCrm(entryId: String) {
        crmEntries.value = crmEntries.value.filterNot { it.id == entryId }
    }

    fun publish(opp: Opportunity, asDraft: Boolean): String {
        val id = "local_pub_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val created = opp.copy(
            id = id,
            ownerId = guestUid,
            referenceCode = opp.referenceCode.ifBlank { "LOC-${UUID.randomUUID().toString().take(5).uppercase()}" },
            status = if (asDraft) "DRAFT" else "OPEN",
            visibility = if (asDraft) "DRAFT" else "PUBLIC",
            verificationStatus = "UNVERIFIED",
            demoRecord = false,
            createdAt = now,
            updatedAt = now,
        )
        myPublications.value = listOf(created) + myPublications.value
        if (!asDraft) {
            publicOpportunities.value = listOf(created) + publicOpportunities.value
        }
        return id
    }

    fun updateStatus(oppId: String, status: String, visibility: String) {
        val now = Timestamp.now()
        val updater: (Opportunity) -> Opportunity = { o ->
            if (o.id == oppId) o.copy(status = status, visibility = visibility, updatedAt = now) else o
        }
        myPublications.value = myPublications.value.map(updater)
        val updatedPub = myPublications.value.firstOrNull { it.id == oppId }
        publicOpportunities.value = when {
            visibility == "PUBLIC" && updatedPub != null && publicOpportunities.value.none { it.id == oppId } ->
                listOf(updatedPub) + publicOpportunities.value
            visibility != "PUBLIC" -> publicOpportunities.value.filterNot { it.id == oppId }
            else -> publicOpportunities.value.map(updater)
        }
    }

    fun saveCompany(profile: CompanyProfile, requestVerification: Boolean) {
        val current = company.value
        val curVerif = current?.verificationStatus ?: "UNVERIFIED"
        val nextVerif = if (requestVerification && curVerif == "UNVERIFIED") "PENDING" else curVerif
        company.value = profile.copy(
            id = guestUid,
            userId = guestUid,
            verificationStatus = nextVerif,
            createdAt = current?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
    }

    fun saveSearch(search: SavedSearch) {
        val now = Timestamp.now()
        if (search.id.isBlank()) {
            val created = search.copy(
                id = "srch_${UUID.randomUUID().toString().take(8)}",
                userId = guestUid,
                createdAt = now,
                updatedAt = now,
            )
            savedSearches.value = listOf(created) + savedSearches.value
        } else {
            savedSearches.value = savedSearches.value.map {
                if (it.id == search.id) search.copy(userId = guestUid, updatedAt = now) else it
            }
        }
    }

    fun deleteSearch(searchId: String) {
        savedSearches.value = savedSearches.value.filterNot { it.id == searchId }
    }

    fun runAlertCheck(externalOpportunities: List<Opportunity>? = null): Int {
        val pool = externalOpportunities ?: publicOpportunities.value
        val existingKeys = alerts.value.map { it.dedupKey }.toSet()
        val created = mutableListOf<AlertItem>()
        savedSearches.value.filter { it.active && it.frequency != "DISABLED" }.forEach { search ->
            pool.forEach { opp ->
                if (OpportunityScoringEngine.matchesSavedSearch(opp, search, company.value)) {
                    val key = OpportunityScoringEngine.buildAlertDedupKey(search.id, opp.id, "NEW_MATCH")
                    if (key !in existingKeys) {
                        val s = OpportunityScoringEngine.score(opp, company.value).totalScore
                        created += AlertItem(
                            id = "alert_${UUID.randomUUID().toString().take(8)}",
                            userId = guestUid,
                            dedupKey = key,
                            searchId = search.id,
                            opportunityId = opp.id,
                            title = "${search.name} · Score $s/100",
                            message = "${opp.title} (${opp.city}, ${opp.region})",
                            alertType = "NEW_MATCH",
                            read = false,
                            createdAt = Timestamp.now(),
                        )
                    }
                }
            }
        }
        if (created.isNotEmpty()) {
            alerts.value = created.take(25) + alerts.value
        }
        return created.size.coerceAtMost(25)
    }

    fun markAlertRead(alertId: String, read: Boolean) {
        alerts.value = alerts.value.map { if (it.id == alertId) it.copy(read = read) else it }
    }

    fun markAllAlertsRead() {
        alerts.value = alerts.value.map { it.copy(read = true) }
    }

    fun submitApplication(opp: Opportunity, type: String, message: String, references: String) {
        val now = Timestamp.now()
        val item = ApplicationItem(
            id = "app_${UUID.randomUUID().toString().take(8)}",
            userId = guestUid,
            opportunityId = opp.id,
            opportunityTitle = opp.title,
            publisherUid = opp.ownerId,
            applicationType = type,
            message = message.trim(),
            references = references.trim(),
            status = "SENT",
            createdAt = now,
            updatedAt = now,
        )
        applications.value = listOf(item) + applications.value
    }

    fun withdrawApplication(appId: String) {
        applications.value = applications.value.map {
            if (it.id == appId) it.copy(status = "WITHDRAWN", updatedAt = Timestamp.now()) else it
        }
    }

    fun startConversation(opp: Opportunity, body: String, senderName: String): String {
        val id = "conv_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val conv = Conversation(
            id = id,
            opportunityId = opp.id,
            opportunityTitle = opp.title,
            participantUids = listOf(guestUid),
            lastMessage = body.trim(),
            createdAt = now,
            updatedAt = now,
        )
        conversations.value = listOf(conv) + conversations.value
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            senderUid = guestUid,
            senderName = senderName,
            participantUids = listOf(guestUid),
            body = body.trim(),
            createdAt = now,
        )
        messagesByConv.value = messagesByConv.value + (id to listOf(msg))
        return id
    }

    fun sendMessage(conversation: Conversation, body: String, senderName: String) {
        val now = Timestamp.now()
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            senderUid = guestUid,
            senderName = senderName,
            participantUids = conversation.participantUids,
            body = body.trim(),
            createdAt = now,
        )
        val existing = messagesByConv.value[conversation.id].orEmpty()
        messagesByConv.value = messagesByConv.value + (conversation.id to (existing + msg))
        conversations.value = conversations.value.map {
            if (it.id == conversation.id) it.copy(lastMessage = body.trim(), updatedAt = now) else it
        }
    }
}

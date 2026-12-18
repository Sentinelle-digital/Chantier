package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AbuseReport
import com.example.data.model.AlertItem
import com.example.data.model.ApplicationItem
import com.example.data.model.AuditLog
import com.example.data.model.CatalogData
import com.example.data.model.CategoryItem
import com.example.data.model.ChatMessage
import com.example.data.model.CompanyProfile
import com.example.data.model.Conversation
import com.example.data.model.CrmEntry
import com.example.data.model.Opportunity
import com.example.data.model.SavedOpportunity
import com.example.data.model.SavedSearch
import com.example.data.model.UserAccount
import com.example.domain.OpportunityScoringEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChantierRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Session Google requise.")

    private fun cleanMap(pairs: Map<String, Any?>): Map<String, Any> =
        pairs.filterValues { it != null }.mapValues { it.value as Any }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError ?: error, op, path)
            }
            throw error
        }

    // --- User Account ---

    suspend fun ensureUserAccount(preferredLanguage: String = "FR"): Result<UserAccount> = try {
        val user = auth.currentUser ?: error("Not signed in")
        val docRef = db.collection("users").document(user.uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Professionnel").take(120)
            val payload = cleanMap(
                mapOf(
                    "userId" to user.uid,
                    "displayName" to displayName,
                    "email" to user.email?.take(200),
                    "role" to "COMPANY_OWNER",
                    "preferredLanguage" to preferredLanguage,
                    "plan" to "FREE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            docRef.set(payload).await()
            Result.success(UserAccount(id = user.uid, userId = user.uid, displayName = displayName, email = user.email.orEmpty(), preferredLanguage = preferredLanguage))
        } else {
            val account = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserAccount(id = user.uid, userId = user.uid)
            Result.success(account)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    // --- Company Profile ---

    fun observeCompany(uid: String): Flow<CompanyProfile?> =
        db.collection("companies").document(uid)
            .snapshots()
            .map { it.toObject(CompanyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "companies/$uid", uid)

    suspend fun saveCompany(profile: CompanyProfile, requestVerification: Boolean = false): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Non connecté"))
        val path = "companies/$uid"
        return try {
            require(profile.tradeName.trim().isNotEmpty()) { "Le nom commercial est obligatoire." }
            val docRef = db.collection("companies").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = cleanMap(
                    mapOf(
                        "userId" to uid,
                        "tradeName" to profile.tradeName.trim().take(140),
                        "legalName" to profile.legalName.trim().take(160),
                        "bceNumber" to profile.bceNumber.trim().take(40),
                        "vatNumber" to profile.vatNumber.trim().take(40),
                        "address" to profile.address.trim().take(240),
                        "country" to profile.country.ifBlank { "Belgique" }.take(60),
                        "region" to profile.region.ifBlank { "Bruxelles-Capitale" }.take(80),
                        "website" to profile.website.trim().take(200),
                        "phone" to profile.phone.trim().take(40),
                        "email" to profile.email.trim().take(160),
                        "managerName" to profile.managerName.trim().take(120),
                        "companySize" to profile.companySize.take(60),
                        "employeeCount" to profile.employeeCount.coerceIn(0, 100000),
                        "profileRole" to profile.profileRole,
                        "specialties" to profile.specialties.take(30),
                        "serviceRegions" to profile.serviceRegions.take(25),
                        "certifications" to profile.certifications.take(20),
                        "qualifications" to profile.qualifications.take(400),
                        "references" to profile.references.take(2000),
                        "productionCapacity" to profile.productionCapacity.take(240),
                        "availableTeams" to profile.availableTeams.coerceIn(0, 1000),
                        "insuranceInfo" to profile.insuranceInfo.take(300),
                        "languages" to profile.languages.take(10),
                        "verificationStatus" to "UNVERIFIED",
                        "badges" to emptyList<String>(),
                        "documentsCount" to profile.documentsCount.coerceIn(0, 500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                docRef.set(payload).await()
            } else {
                val curVerif = existing.getString("verificationStatus") ?: "UNVERIFIED"
                val nextVerif = if (requestVerification && curVerif == "UNVERIFIED") "PENDING" else curVerif
                val updates = cleanMap(
                    mapOf(
                        "tradeName" to profile.tradeName.trim().take(140),
                        "legalName" to profile.legalName.trim().take(160),
                        "bceNumber" to profile.bceNumber.trim().take(40),
                        "vatNumber" to profile.vatNumber.trim().take(40),
                        "address" to profile.address.trim().take(240),
                        "country" to profile.country.ifBlank { "Belgique" }.take(60),
                        "region" to profile.region.ifBlank { "Bruxelles-Capitale" }.take(80),
                        "website" to profile.website.trim().take(200),
                        "phone" to profile.phone.trim().take(40),
                        "email" to profile.email.trim().take(160),
                        "managerName" to profile.managerName.trim().take(120),
                        "companySize" to profile.companySize.take(60),
                        "employeeCount" to profile.employeeCount.coerceIn(0, 100000),
                        "profileRole" to profile.profileRole,
                        "specialties" to profile.specialties.take(30),
                        "serviceRegions" to profile.serviceRegions.take(25),
                        "certifications" to profile.certifications.take(20),
                        "qualifications" to profile.qualifications.take(400),
                        "references" to profile.references.take(2000),
                        "productionCapacity" to profile.productionCapacity.take(240),
                        "availableTeams" to profile.availableTeams.coerceIn(0, 1000),
                        "insuranceInfo" to profile.insuranceInfo.take(300),
                        "languages" to profile.languages.take(10),
                        "verificationStatus" to nextVerif,
                        "documentsCount" to profile.documentsCount.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Opportunities (Radar) ---

    /** Aligned with firestore.rules: MUST include .whereEqualTo("visibility", "PUBLIC") */
    fun observePublicOpportunities(uid: String): Flow<List<Opportunity>> =
        db.collection("opportunities")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap -> snap.toObjects(Opportunity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "opportunities", uid)

    /** Aligned with firestore.rules: MUST include .whereEqualTo("ownerId", uid) */
    fun observeMyPublications(uid: String): Flow<List<Opportunity>> =
        db.collection("opportunities")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(Opportunity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "opportunities", uid)

    suspend fun loadDemoCatalog(): Result<Int> = try {
        val uid = requireUserId()
        val demos = CatalogData.buildDemoOpportunities(uid)
        val batch = db.batch()
        demos.forEach { opp ->
            val docId = opp.referenceCode.lowercase().replace(Regex("[^a-z0-9_-]"), "_") + "_" + uid.take(8)
            val ref = db.collection("opportunities").document(docId)
            batch.set(ref, opportunityCreateMap(opp.copy(ownerId = uid), uid))
        }
        batch.commit().await()
        Result.success(demos.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "opportunities")
        Result.failure(e)
    }

    private fun opportunityCreateMap(opp: Opportunity, uid: String): Map<String, Any> = cleanMap(
        mapOf(
            "ownerId" to uid,
            "referenceCode" to opp.referenceCode.ifBlank { "CRP-${UUID.randomUUID().toString().take(6).uppercase()}" }.take(48),
            "title" to opp.title.trim().take(180),
            "description" to opp.description.trim().take(4000),
            "clientName" to opp.clientName.trim().take(160),
            "generalContractor" to opp.generalContractor.trim().take(160),
            "promoter" to opp.promoter.trim().take(160),
            "country" to opp.country.ifBlank { "Belgique" }.take(60),
            "region" to opp.region.ifBlank { "Bruxelles-Capitale" }.take(80),
            "province" to opp.province.trim().take(80),
            "city" to opp.city.ifBlank { "Bruxelles" }.trim().take(80),
            "postalCode" to opp.postalCode.trim().take(20),
            "buildingType" to opp.buildingType.ifBlank { "Bureaux" }.take(80),
            "projectNature" to opp.projectNature,
            "contractType" to opp.contractType,
            "categoryGroup" to opp.categoryGroup.ifBlank { "Techniques spéciales" }.take(80),
            "lots" to opp.lots.take(30),
            "totalBudgetEur" to opp.totalBudgetEur?.coerceIn(0, 500_000_000L),
            "lotBudgetEur" to opp.lotBudgetEur?.coerceIn(0, 500_000_000L),
            "currency" to opp.currency.ifBlank { "EUR" }.take(6),
            "budgetStatus" to opp.budgetStatus,
            "startDateIso" to opp.startDateIso.take(20),
            "durationMonths" to opp.durationMonths?.coerceIn(0, 240L),
            "deadlineIso" to opp.deadlineIso.take(20),
            "urgency" to opp.urgency,
            "status" to opp.status,
            "visibility" to opp.visibility,
            "qualificationLevel" to opp.qualificationLevel.take(80),
            "companiesNeeded" to opp.companiesNeeded?.coerceIn(1, 100L),
            "applicationTerms" to opp.applicationTerms.take(1000),
            "hasTechnicalDossier" to opp.hasTechnicalDossier,
            "hasPlans" to opp.hasPlans,
            "hasSpecifications" to opp.hasSpecifications,
            "documentNames" to opp.documentNames.take(30),
            "contactName" to opp.contactName.take(120),
            "contactRole" to opp.contactRole.take(100),
            "contactEmail" to opp.contactEmail.take(160),
            "contactPhone" to opp.contactPhone.take(40),
            "showContactPublicly" to opp.showContactPublicly,
            "sourceName" to opp.sourceName.ifBlank { "Publication directe" }.take(140),
            "sourceUrl" to opp.sourceUrl.take(500),
            "sourceConfidence" to opp.sourceConfidence,
            "verificationStatus" to "UNVERIFIED",
            "demoRecord" to opp.demoRecord,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    )

    suspend fun publishOpportunity(opp: Opportunity, asDraft: Boolean): Result<String> = try {
        val uid = requireUserId()
        require(opp.title.trim().length >= 3) { "Le titre doit contenir au moins 3 caractères." }
        val docRef = db.collection("opportunities").document()
        val prepared = opp.copy(
            ownerId = uid,
            status = if (asDraft) "DRAFT" else "OPEN",
            visibility = if (asDraft) "DRAFT" else "PUBLIC",
            demoRecord = false,
            verificationStatus = "UNVERIFIED",
        )
        docRef.set(opportunityCreateMap(prepared, uid)).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "opportunities")
        Result.failure(e)
    }

    suspend fun updateOpportunityStatus(oppId: String, status: String, visibility: String): Result<Unit> = try {
        requireUserId()
        db.collection("opportunities").document(oppId).update(
            mapOf(
                "status" to status,
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "opportunities/$oppId")
        Result.failure(e)
    }

    // --- Saved Opportunities ---

    fun observeSavedOpportunities(uid: String): Flow<List<SavedOpportunity>> =
        db.collection("users").document(uid).collection("savedOpportunities")
            .snapshots()
            .map { snap -> snap.toObjects(SavedOpportunity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/savedOpportunities", uid)

    suspend fun toggleSaveOpportunity(opp: Opportunity, currentlySaved: Boolean): Result<Boolean> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("savedOpportunities").document(opp.id)
        if (currentlySaved) {
            ref.delete().await()
            Result.success(false)
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "opportunityId" to opp.id,
                    "title" to opp.title.take(180),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/savedOpportunities/${opp.id}")
        Result.failure(e)
    }

    // --- Saved Searches & Deduplicated Alerts ---

    fun observeSavedSearches(uid: String): Flow<List<SavedSearch>> =
        db.collection("users").document(uid).collection("savedSearches")
            .snapshots()
            .map { snap -> snap.toObjects(SavedSearch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/savedSearches", uid)

    suspend fun saveSearch(search: SavedSearch): Result<Unit> = try {
        val uid = requireUserId()
        require(search.name.trim().isNotEmpty()) { "Nom de recherche requis." }
        val col = db.collection("users").document(uid).collection("savedSearches")
        val ref = if (search.id.isNotBlank()) col.document(search.id) else col.document()
        if (search.id.isNotBlank()) {
            ref.update(
                cleanMap(
                    mapOf(
                        "name" to search.name.trim().take(100),
                        "query" to search.query.trim().take(160),
                        "country" to search.country.take(60),
                        "region" to search.region.take(80),
                        "categories" to search.categories.take(20),
                        "minLotBudgetEur" to search.minLotBudgetEur,
                        "maxLotBudgetEur" to search.maxLotBudgetEur,
                        "contractType" to search.contractType.take(20),
                        "minScore" to search.minScore.coerceIn(0, 100),
                        "verifiedOnly" to search.verifiedOnly,
                        "frequency" to search.frequency,
                        "active" to search.active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            ).await()
        } else {
            ref.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to search.name.trim().take(100),
                        "query" to search.query.trim().take(160),
                        "country" to search.country.take(60),
                        "region" to search.region.take(80),
                        "categories" to search.categories.take(20),
                        "minLotBudgetEur" to search.minLotBudgetEur,
                        "maxLotBudgetEur" to search.maxLotBudgetEur,
                        "contractType" to search.contractType.take(20),
                        "minScore" to search.minScore.coerceIn(0, 100),
                        "verifiedOnly" to search.verifiedOnly,
                        "frequency" to search.frequency,
                        "active" to search.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/savedSearches")
        Result.failure(e)
    }

    suspend fun deleteSavedSearch(searchId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("savedSearches").document(searchId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/savedSearches/$searchId")
        Result.failure(e)
    }

    fun observeAlerts(uid: String): Flow<List<AlertItem>> =
        db.collection("users").document(uid).collection("alerts")
            .snapshots()
            .map { snap -> snap.toObjects(AlertItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/alerts", uid)

    suspend fun runAlertMatching(
        searches: List<SavedSearch>,
        opportunities: List<Opportunity>,
        existingAlerts: List<AlertItem>,
        company: CompanyProfile?,
    ): Result<Int> = try {
        val uid = requireUserId()
        val existingKeys = existingAlerts.map { it.dedupKey }.toSet()
        val newAlerts = mutableListOf<Map<String, Any>>()
        searches.filter { it.active && it.frequency != "DISABLED" }.forEach { search ->
            opportunities.forEach { opp ->
                if (OpportunityScoringEngine.matchesSavedSearch(opp, search, company)) {
                    val key = OpportunityScoringEngine.buildAlertDedupKey(search.id, opp.id, "NEW_MATCH")
                    if (key !in existingKeys) {
                        val s = OpportunityScoringEngine.score(opp, company).totalScore
                        newAlerts += mapOf(
                            "userId" to uid,
                            "dedupKey" to key,
                            "searchId" to search.id,
                            "opportunityId" to opp.id,
                            "title" to "${search.name} · Score $s/100".take(180),
                            "message" to "${opp.title} (${opp.city}, ${opp.region})".take(500),
                            "alertType" to "NEW_MATCH",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    }
                }
            }
        }
        if (newAlerts.isNotEmpty()) {
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("alerts")
            newAlerts.take(25).forEach { batch.set(col.document(), it) }
            batch.commit().await()
        }
        Result.success(newAlerts.size.coerceAtMost(25))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/alerts")
        Result.failure(e)
    }

    suspend fun markAlertRead(alertId: String, read: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("alerts").document(alertId)
            .update(mapOf("read" to read)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/alerts/$alertId")
        Result.failure(e)
    }

    suspend fun markAllAlertsRead(alerts: List<AlertItem>): Result<Unit> = try {
        val uid = requireUserId()
        val unread = alerts.filter { !it.read && it.id.isNotBlank() }
        if (unread.isNotEmpty()) {
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("alerts")
            unread.forEach { batch.update(col.document(it.id), mapOf("read" to true)) }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/alerts")
        Result.failure(e)
    }

    // --- CRM Pipeline ---

    fun observeCrmEntries(uid: String): Flow<List<CrmEntry>> =
        db.collection("users").document(uid).collection("crmEntries")
            .snapshots()
            .map { snap -> snap.toObjects(CrmEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/crmEntries", uid)

    suspend fun saveCrmEntry(entry: CrmEntry): Result<Unit> = try {
        val uid = requireUserId()
        require(entry.title.trim().isNotEmpty()) { "Titre requis." }
        val col = db.collection("users").document(uid).collection("crmEntries")
        val ref = if (entry.id.isNotBlank()) col.document(entry.id) else col.document()
        if (entry.id.isNotBlank()) {
            ref.update(
                cleanMap(
                    mapOf(
                        "title" to entry.title.trim().take(180),
                        "clientName" to entry.clientName.trim().take(160),
                        "region" to entry.region.take(80),
                        "stage" to entry.stage,
                        "contactName" to entry.contactName.trim().take(120),
                        "internalOwner" to entry.internalOwner.trim().take(120),
                        "estimatedAmountEur" to entry.estimatedAmountEur?.coerceIn(0, 500_000_000L),
                        "probabilityPct" to entry.probabilityPct.coerceIn(0, 100),
                        "nextAction" to entry.nextAction.trim().take(240),
                        "reminderDateIso" to entry.reminderDateIso.take(20),
                        "decisionDateIso" to entry.decisionDateIso.take(20),
                        "lossReason" to entry.lossReason.take(240),
                        "notes" to entry.notes.take(4000),
                        "activityLog" to entry.activityLog.take(50),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            ).await()
        } else {
            ref.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "opportunityId" to entry.opportunityId.take(128),
                        "title" to entry.title.trim().take(180),
                        "clientName" to entry.clientName.trim().take(160),
                        "region" to entry.region.take(80),
                        "stage" to entry.stage,
                        "contactName" to entry.contactName.trim().take(120),
                        "internalOwner" to entry.internalOwner.trim().take(120),
                        "estimatedAmountEur" to entry.estimatedAmountEur?.coerceIn(0, 500_000_000L),
                        "probabilityPct" to entry.probabilityPct.coerceIn(0, 100),
                        "nextAction" to entry.nextAction.trim().take(240),
                        "reminderDateIso" to entry.reminderDateIso.take(20),
                        "decisionDateIso" to entry.decisionDateIso.take(20),
                        "lossReason" to entry.lossReason.take(240),
                        "notes" to entry.notes.take(4000),
                        "activityLog" to entry.activityLog.ifEmpty { listOf("Opportunité ajoutée au pipeline CRM") }.take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/crmEntries")
        Result.failure(e)
    }

    suspend fun deleteCrmEntry(entryId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("crmEntries").document(entryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/crmEntries/$entryId")
        Result.failure(e)
    }

    // --- Applications ---

    fun observeApplications(uid: String): Flow<List<ApplicationItem>> =
        db.collection("users").document(uid).collection("applications")
            .snapshots()
            .map { snap -> snap.toObjects(ApplicationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/applications", uid)

    suspend fun submitApplication(
        opp: Opportunity,
        applicationType: String,
        message: String,
        references: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(message.trim().length >= 5) { "Message trop court." }
        val ref = db.collection("users").document(uid).collection("applications").document()
        ref.set(
            cleanMap(
                mapOf(
                    "userId" to uid,
                    "opportunityId" to opp.id,
                    "opportunityTitle" to opp.title.take(180),
                    "publisherUid" to opp.ownerId.take(128),
                    "applicationType" to applicationType,
                    "message" to message.trim().take(3000),
                    "references" to references.trim().take(1500),
                    "attachedDocs" to emptyList<String>(),
                    "status" to "SENT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/applications")
        Result.failure(e)
    }

    suspend fun withdrawApplication(appId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("applications").document(appId)
            .update(mapOf("status" to "WITHDRAWN", "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/applications/$appId")
        Result.failure(e)
    }

    // --- Conversations & Messages ---

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "conversations", uid)

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations/$conversationId/messages", uid)

    suspend fun startOrSendConversation(
        opp: Opportunity,
        body: String,
        senderName: String,
    ): Result<String> = try {
        val uid = requireUserId()
        val participants = listOf(uid, opp.ownerId).distinct().filter { it.isNotBlank() }
        val convRef = db.collection("conversations").document()
        convRef.set(
            mapOf(
                "opportunityId" to opp.id,
                "opportunityTitle" to opp.title.take(180),
                "participantUids" to participants,
                "lastMessage" to body.trim().take(500),
                "flagged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        convRef.collection("messages").document().set(
            mapOf(
                "senderUid" to uid,
                "senderName" to senderName.ifBlank { "Professionnel" }.take(120),
                "participantUids" to participants,
                "body" to body.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(convRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conversations")
        Result.failure(e)
    }

    suspend fun sendMessage(
        conversation: Conversation,
        body: String,
        senderName: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(body.trim().isNotEmpty()) { "Message vide." }
        val convRef = db.collection("conversations").document(conversation.id)
        convRef.collection("messages").document().set(
            mapOf(
                "senderUid" to uid,
                "senderName" to senderName.ifBlank { "Professionnel" }.take(120),
                "participantUids" to conversation.participantUids,
                "body" to body.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        convRef.update(
            mapOf(
                "lastMessage" to body.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conversations/${conversation.id}/messages")
        Result.failure(e)
    }

    // --- Reports & Admin ---

    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> = try {
        val uid = requireUserId()
        require(reason.trim().length >= 3) { "Motif requis." }
        db.collection("reports").document().set(
            mapOf(
                "reporterUid" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "reason" to reason.trim().take(1000),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "reports")
        Result.failure(e)
    }

    fun observeCategories(uid: String): Flow<List<CategoryItem>> =
        db.collection("categories")
            .snapshots()
            .map { snap -> snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "categories", uid)

    fun observeAllReportsForAdmin(uid: String): Flow<List<AbuseReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap -> snap.toObjects(AbuseReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "reports", uid)

    fun observeAllCompaniesForAdmin(uid: String): Flow<List<CompanyProfile>> =
        db.collection("companies")
            .snapshots()
            .map { snap -> snap.toObjects(CompanyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "companies", uid)

    fun observeAuditLogsForAdmin(uid: String): Flow<List<AuditLog>> =
        db.collection("auditLogs")
            .snapshots()
            .map { snap -> snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "auditLogs", uid)

    suspend fun adminVerifyCompany(companyUserId: String, approve: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val status = if (approve) "VERIFIED" else "REJECTED"
        val badges = if (approve) listOf("Entreprise vérifiée", "Partenaire actif") else emptyList()
        db.collection("companies").document(companyUserId).update(
            mapOf(
                "verificationStatus" to status,
                "badges" to badges,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("auditLogs").document().set(
            mapOf(
                "actorUid" to uid,
                "action" to if (approve) "VERIFY_COMPANY" else "REJECT_COMPANY",
                "targetType" to "COMPANY",
                "targetId" to companyUserId,
                "details" to "Statut mis à jour vers $status",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "companies/$companyUserId")
        Result.failure(e)
    }

    suspend fun adminVerifyOpportunity(oppId: String, verificationStatus: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("opportunities").document(oppId).update(
            mapOf(
                "verificationStatus" to verificationStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("auditLogs").document().set(
            mapOf(
                "actorUid" to uid,
                "action" to "MODERATE_OPPORTUNITY",
                "targetType" to "OPPORTUNITY",
                "targetId" to oppId,
                "details" to "Vérification -> $verificationStatus",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "opportunities/$oppId")
        Result.failure(e)
    }

    suspend fun adminAddCategory(group: String, nameFr: String, nameNl: String, nameEn: String): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("categories").document()
        ref.set(
            mapOf(
                "group" to group.trim().take(80),
                "nameFr" to nameFr.trim().take(80),
                "nameNl" to nameNl.trim().take(80),
                "nameEn" to nameEn.trim().take(80),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("auditLogs").document().set(
            mapOf(
                "actorUid" to uid,
                "action" to "ADD_CATEGORY",
                "targetType" to "CATEGORY",
                "targetId" to ref.id,
                "details" to "$group / $nameFr",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "categories")
        Result.failure(e)
    }
}

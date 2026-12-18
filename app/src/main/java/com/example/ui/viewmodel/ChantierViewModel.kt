package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.UiState
import com.example.data.model.AbuseReport
import com.example.data.model.AiDossierAnalysis
import com.example.data.model.AlertItem
import com.example.data.model.ApplicationItem
import com.example.data.model.AuditLog
import com.example.data.model.AwardedContractor
import com.example.data.model.CategoryItem
import com.example.data.model.ChatMessage
import com.example.data.model.CompanyProfile
import com.example.data.model.Conversation
import com.example.data.model.CrmEntry
import com.example.data.model.Opportunity
import com.example.data.model.RadarFilterState
import com.example.data.model.SavedOpportunity
import com.example.data.model.SavedSearch
import com.example.data.model.ScoreBreakdown
import com.example.data.model.UserAccount
import com.example.data.remote.TedBelgiumDataSource
import com.example.data.repository.AiRadarRepository
import com.example.data.repository.ChantierRepository
import com.example.data.repository.ExtractedTenderDraft
import com.example.data.repository.GuestWorkspaceState
import com.example.domain.OpportunityScoringEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ChantierVM"
private const val STOP_MS = 5000L

class ChantierViewModel(
    private val repository: ChantierRepository?,
    private val aiRepository: AiRadarRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val isCurrentUserEmailVerified: Boolean,
    val isGuestMode: Boolean = repository == null,
    private val tedSource: TedBelgiumDataSource = TedBelgiumDataSource(),
) : ViewModel() {

    private val guest: GuestWorkspaceState? = if (isGuestMode) GuestWorkspaceState(currentUserId) else null

    val isAdminUser: Boolean
        get() = !isGuestMode && isCurrentUserEmailVerified && currentUserEmail.equals("Bouklil.Nordine1@gmail.com", ignoreCase = true)

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Stream error", root)
                emit(UiState.Error(root.message ?: "Erreur de synchronisation Firestore."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), initial)

    private fun <T> localOrRemote(
        local: StateFlow<T>?,
        remote: () -> Flow<T>,
    ): StateFlow<UiState<T>> =
        if (local != null) {
            local.map<T, UiState<T>> { UiState.Success(it) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Success(local.value))
        } else {
            remote().toUiStateFlow()
        }

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        localOrRemote(guest?.account) { checkNotNull(repository).observeUserAccount(currentUserId) }

    val companyState: StateFlow<UiState<CompanyProfile?>> =
        localOrRemote(guest?.company) { checkNotNull(repository).observeCompany(currentUserId) }

    private val _liveTendersState = MutableStateFlow<UiState<List<Opportunity>>>(UiState.Loading)
    val liveTendersState: StateFlow<UiState<List<Opportunity>>> = _liveTendersState.asStateFlow()

    private val _awardedContractorsState = MutableStateFlow<UiState<List<AwardedContractor>>>(UiState.Loading)
    val awardedContractorsState: StateFlow<UiState<List<AwardedContractor>>> = _awardedContractorsState.asStateFlow()

    private val ownOrFirestoreOpportunitiesState: StateFlow<UiState<List<Opportunity>>> =
        localOrRemote(guest?.publicOpportunities) { checkNotNull(repository).observePublicOpportunities(currentUserId) }

    val publicOpportunitiesState: StateFlow<UiState<List<Opportunity>>> =
        combine(ownOrFirestoreOpportunitiesState, _liveTendersState) { baseUi, liveUi ->
            val baseList = (baseUi as? UiState.Success)?.data.orEmpty()
            val liveList = (liveUi as? UiState.Success)?.data.orEmpty()
            val merged = LinkedHashMap<String, Opportunity>()
            (baseList + liveList).forEach { opp ->
                val key = opp.referenceCode.ifBlank { opp.id }
                if (!merged.containsKey(key)) merged[key] = opp
            }
            when {
                merged.isNotEmpty() -> UiState.Success(merged.values.toList())
                liveUi is UiState.Loading -> UiState.Loading
                liveUi is UiState.Error && baseUi is UiState.Success -> liveUi
                baseUi is UiState.Error -> baseUi
                else -> UiState.Success(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val myPublicationsState: StateFlow<UiState<List<Opportunity>>> =
        localOrRemote(guest?.myPublications) { checkNotNull(repository).observeMyPublications(currentUserId) }

    val savedOpportunitiesState: StateFlow<UiState<List<SavedOpportunity>>> =
        localOrRemote(guest?.savedOpportunities) { checkNotNull(repository).observeSavedOpportunities(currentUserId) }

    val savedSearchesState: StateFlow<UiState<List<SavedSearch>>> =
        localOrRemote(guest?.savedSearches) { checkNotNull(repository).observeSavedSearches(currentUserId) }

    val alertsState: StateFlow<UiState<List<AlertItem>>> =
        localOrRemote(guest?.alerts) { checkNotNull(repository).observeAlerts(currentUserId) }

    val crmState: StateFlow<UiState<List<CrmEntry>>> =
        localOrRemote(guest?.crmEntries) { checkNotNull(repository).observeCrmEntries(currentUserId) }

    val applicationsState: StateFlow<UiState<List<ApplicationItem>>> =
        localOrRemote(guest?.applications) { checkNotNull(repository).observeApplications(currentUserId) }

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        localOrRemote(guest?.conversations) { checkNotNull(repository).observeConversations(currentUserId) }

    val categoriesState: StateFlow<UiState<List<CategoryItem>>> =
        if (repository != null && !isGuestMode) repository.observeCategories(currentUserId).toUiStateFlow()
        else MutableStateFlow(UiState.Success(emptyList()))

    // Admin streams (instantiated safely only when verified admin)
    val adminReportsState: StateFlow<UiState<List<AbuseReport>>> =
        if (isAdminUser && repository != null) repository.observeAllReportsForAdmin(currentUserId).toUiStateFlow()
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminCompaniesState: StateFlow<UiState<List<CompanyProfile>>> =
        if (isAdminUser && repository != null) repository.observeAllCompaniesForAdmin(currentUserId).toUiStateFlow()
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminAuditLogsState: StateFlow<UiState<List<AuditLog>>> =
        if (isAdminUser && repository != null) repository.observeAuditLogsForAdmin(currentUserId).toUiStateFlow()
        else MutableStateFlow(UiState.Success(emptyList()))

    // Radar filter state & reactive scored list
    private val _radarFilter = MutableStateFlow(RadarFilterState())
    val radarFilter: StateFlow<RadarFilterState> = _radarFilter.asStateFlow()

    val filteredScoredOpportunities: StateFlow<List<Pair<Opportunity, ScoreBreakdown>>> =
        combine(publicOpportunitiesState, _radarFilter, companyState) { oppsUi, filter, companyUi ->
            val opps = (oppsUi as? UiState.Success)?.data.orEmpty()
            val company = (companyUi as? UiState.Success)?.data
            OpportunityScoringEngine.filterAndSort(opps, filter, company)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    // Transient UI feedback message (Snackbar)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // AI states (transparent real errors, no fake fallback!)
    private val _aiAnalysisState = MutableStateFlow<UiState<AiDossierAnalysis>>(UiState.Idle)
    val aiAnalysisState: StateFlow<UiState<AiDossierAnalysis>> = _aiAnalysisState.asStateFlow()

    private val _aiRfiDraft = MutableStateFlow<String>("")
    val aiRfiDraft: StateFlow<String> = _aiRfiDraft.asStateFlow()

    private val _aiRfiState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val aiRfiState: StateFlow<UiState<String>> = _aiRfiState.asStateFlow()

    private val _aiExtractionState = MutableStateFlow<UiState<ExtractedTenderDraft>>(UiState.Idle)
    val aiExtractionState: StateFlow<UiState<ExtractedTenderDraft>> = _aiExtractionState.asStateFlow()

    private val _pendingPrefillDraft = MutableStateFlow<Opportunity?>(null)
    val pendingPrefillDraft: StateFlow<Opportunity?> = _pendingPrefillDraft.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private var preferredTedLang: String = AppLanguage.FR.tedCode

    init {
        if (!isGuestMode && repository != null) {
            viewModelScope.launch {
                repository.ensureUserAccount()
                    .onFailure { Log.w(TAG, "ensureUserAccount failed: ${it.message}") }
            }
        }
        refreshLiveBelgianTenders(silentIfOk = true)
        refreshAwardedContractors(silentIfOk = true)
    }

    fun syncPreferredLanguage(language: AppLanguage) {
        if (preferredTedLang == language.tedCode) return
        preferredTedLang = language.tedCode
        refreshLiveBelgianTenders(silentIfOk = true)
        refreshAwardedContractors(silentIfOk = true)
    }

    fun refreshAwardedContractors(silentIfOk: Boolean = false) {
        viewModelScope.launch {
            if ((_awardedContractorsState.value as? UiState.Success)?.data.isNullOrEmpty()) {
                _awardedContractorsState.value = UiState.Loading
            }
            tedSource.fetchRecentBelgianAwardedContractors(preferredTedLang = preferredTedLang)
                .onSuccess { list ->
                    _awardedContractorsState.value = UiState.Success(list)
                    if (!silentIfOk) showMessage("${list.size} entreprises belges adjudicataires actualisées.")
                }
                .onFailure { err ->
                    Log.w(TAG, "TED awarded contractors fetch failed", err)
                    if ((_awardedContractorsState.value as? UiState.Success)?.data.isNullOrEmpty()) {
                        _awardedContractorsState.value = UiState.Error(
                            "Impossible de charger les adjudicataires belges : ${err.localizedMessage ?: "réseau indisponible"}"
                        )
                    }
                    if (!silentIfOk) showMessage("Actualisation acteurs BE échouée.")
                }
        }
    }

    fun addContractorToCrm(actor: AwardedContractor) {
        val entry = CrmEntry(
            title = "Prospection EG · ${actor.companyName}",
            clientName = actor.companyName,
            region = actor.region,
            stage = "CONTACT_IDENTIFIED",
            estimatedAmountEur = actor.contractValueEur,
            probabilityPct = 20L,
            nextAction = "Contacter pour proposer vos lots (${actor.categoryGroup})",
            notes = "Marché attribué : ${actor.projectTitle} (${actor.publicationNumber}). Avis officiel : ${actor.officialUrl}",
            activityLog = listOf("Importé depuis Acteurs BE TED (${actor.publicationNumber})"),
        )
        saveCrmEntry(entry)
    }

    fun refreshLiveBelgianTenders(silentIfOk: Boolean = false) {
        viewModelScope.launch {
            _busyAction.value = true
            if ((_liveTendersState.value as? UiState.Success)?.data.isNullOrEmpty()) {
                _liveTendersState.value = UiState.Loading
            }
            tedSource.fetchLiveBelgianTenders(preferredTedLang = preferredTedLang)
                .onSuccess { list ->
                    _liveTendersState.value = UiState.Success(list)
                    if (!silentIfOk) {
                        val withBudget = list.count { it.lotBudgetEur != null || it.totalBudgetEur != null }
                        showMessage("${list.size} marchés publics réels BE chargés ($withBudget avec budget publié).")
                    }
                }
                .onFailure { err ->
                    Log.w(TAG, "TED live fetch failed", err)
                    val cur = (_liveTendersState.value as? UiState.Success)?.data
                    if (cur.isNullOrEmpty()) {
                        _liveTendersState.value = UiState.Error(
                            "Connexion aux marchés officiels BE impossible : ${err.localizedMessage ?: "réseau indisponible"}"
                        )
                    }
                    if (!silentIfOk) {
                        showMessage("Actualisation BE impossible : ${err.localizedMessage ?: "vérifiez la connexion"}")
                    }
                }
            _busyAction.value = false
        }
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }

    fun updateRadarFilter(transform: (RadarFilterState) -> RadarFilterState) {
        _radarFilter.value = transform(_radarFilter.value)
    }

    fun resetRadarFilter() {
        _radarFilter.value = RadarFilterState()
    }

    fun scoreFor(opp: Opportunity): ScoreBreakdown {
        val company = (companyState.value as? UiState.Success)?.data
        return OpportunityScoringEngine.score(opp, company)
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        guest?.observeMessages(conversationId)
            ?: checkNotNull(repository).observeMessages(conversationId, currentUserId)

    // --- Actions ---

    fun loadDemoCatalog() {
        val g = guest
        if (g != null) {
            val count = g.loadDemoCatalog()
            showMessage("$count fiches DÉMO disponibles (mode libre accès local).")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _busyAction.value = true
            repo.loadDemoCatalog()
                .onSuccess { count -> showMessage("$count fiches DÉMO chargées (marquées clairement).") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
            _busyAction.value = false
        }
    }

    fun toggleSaveOpportunity(opp: Opportunity, currentlySaved: Boolean) {
        val g = guest
        if (g != null) {
            val saved = g.toggleSave(opp, currentlySaved)
            showMessage(if (saved) "Opportunité sauvegardée (local)." else "Retirée des favoris.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.toggleSaveOpportunity(opp, currentlySaved)
                .onSuccess { saved -> showMessage(if (saved) "Opportunité sauvegardée." else "Retirée des favoris.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun addOpportunityToCrm(opp: Opportunity) {
        val entry = CrmEntry(
            opportunityId = opp.id,
            title = opp.title,
            clientName = opp.clientName.ifBlank { opp.generalContractor },
            region = opp.region,
            stage = "SAVED",
            contactName = opp.contactName,
            estimatedAmountEur = opp.lotBudgetEur ?: opp.totalBudgetEur,
            probabilityPct = 20L,
            nextAction = "Analyser le dossier et qualifier le contact",
            activityLog = listOf("Importé depuis Chantier Radar (${opp.referenceCode})"),
        )
        val g = guest
        if (g != null) {
            g.saveCrm(entry)
            showMessage("Ajouté au pipeline CRM (local).")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.saveCrmEntry(entry)
                .onSuccess { showMessage("Ajouté au pipeline CRM.") }
                .onFailure { showMessage("Erreur CRM: ${it.localizedMessage}") }
        }
    }

    fun saveCrmEntry(entry: CrmEntry, onSuccess: () -> Unit = {}) {
        val g = guest
        if (g != null) {
            if (entry.title.trim().isEmpty()) {
                showMessage("Erreur CRM: Titre requis.")
                return
            }
            g.saveCrm(entry)
            showMessage("CRM mis à jour (local).")
            onSuccess()
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.saveCrmEntry(entry)
                .onSuccess { showMessage("CRM mis à jour."); onSuccess() }
                .onFailure { showMessage("Erreur CRM: ${it.localizedMessage}") }
        }
    }

    fun deleteCrmEntry(entryId: String) {
        val g = guest
        if (g != null) {
            g.deleteCrm(entryId)
            showMessage("Entrée CRM supprimée.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteCrmEntry(entryId)
                .onSuccess { showMessage("Entrée CRM supprimée.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun publishOpportunity(opp: Opportunity, asDraft: Boolean, onSuccess: (String) -> Unit = {}) {
        val g = guest
        if (g != null) {
            if (opp.title.trim().length < 3) {
                showMessage("Publication échouée: Le titre doit contenir au moins 3 caractères.")
                return
            }
            val id = g.publish(opp, asDraft)
            _pendingPrefillDraft.value = null
            showMessage(if (asDraft) "Brouillon enregistré en local." else "Chantier publié sur le Radar (local).")
            onSuccess(id)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _busyAction.value = true
            repo.publishOpportunity(opp, asDraft)
                .onSuccess { id ->
                    _pendingPrefillDraft.value = null
                    showMessage(if (asDraft) "Brouillon enregistré dans Firestore." else "Chantier publié sur le Radar.")
                    onSuccess(id)
                }
                .onFailure { showMessage("Publication échouée: ${it.localizedMessage}") }
            _busyAction.value = false
        }
    }

    fun updateOpportunityStatus(oppId: String, status: String, visibility: String) {
        val g = guest
        if (g != null) {
            g.updateStatus(oppId, status, visibility)
            showMessage("Statut mis à jour (local).")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateOpportunityStatus(oppId, status, visibility)
                .onSuccess { showMessage("Statut mis à jour.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun saveCompanyProfile(profile: CompanyProfile, requestVerification: Boolean = false, onSuccess: () -> Unit = {}) {
        val g = guest
        if (g != null) {
            if (profile.tradeName.trim().isEmpty()) {
                showMessage("Erreur profil: Le nom commercial est obligatoire.")
                return
            }
            g.saveCompany(profile, requestVerification)
            showMessage(if (requestVerification) "Demande de vérification enregistrée (connectez Google pour soumettre)." else "Profil entreprise sauvegardé (local).")
            onSuccess()
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _busyAction.value = true
            repo.saveCompany(profile, requestVerification)
                .onSuccess {
                    showMessage(if (requestVerification) "Demande de vérification envoyée." else "Profil entreprise sauvegardé.")
                    onSuccess()
                }
                .onFailure { showMessage("Erreur profil: ${it.localizedMessage}") }
            _busyAction.value = false
        }
    }

    fun saveSearch(search: SavedSearch, onSuccess: () -> Unit = {}) {
        val g = guest
        if (g != null) {
            if (search.name.trim().isEmpty()) {
                showMessage("Erreur: Nom de recherche requis.")
                return
            }
            g.saveSearch(search)
            showMessage("Recherche sauvegardée (local).")
            onSuccess()
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.saveSearch(search)
                .onSuccess { showMessage("Recherche sauvegardée."); onSuccess() }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun deleteSavedSearch(searchId: String) {
        val g = guest
        if (g != null) {
            g.deleteSearch(searchId)
            showMessage("Recherche supprimée.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteSavedSearch(searchId)
                .onSuccess { showMessage("Recherche supprimée.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun runRadarAlertCheck() {
        val g = guest
        if (g != null) {
            val combined = (publicOpportunitiesState.value as? UiState.Success)?.data.orEmpty()
            val n = g.runAlertCheck(combined)
            showMessage(if (n > 0) "$n nouvelle(s) alerte(s) générée(s) sans doublon (local)." else "Aucune nouvelle correspondance.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            val searches = (savedSearchesState.value as? UiState.Success)?.data.orEmpty()
            val opps = (publicOpportunitiesState.value as? UiState.Success)?.data.orEmpty()
            val alerts = (alertsState.value as? UiState.Success)?.data.orEmpty()
            val company = (companyState.value as? UiState.Success)?.data
            repo.runAlertMatching(searches, opps, alerts, company)
                .onSuccess { n -> showMessage(if (n > 0) "$n nouvelle(s) alerte(s) générée(s) sans doublon." else "Aucune nouvelle correspondance.") }
                .onFailure { showMessage("Erreur alertes: ${it.localizedMessage}") }
        }
    }

    fun markAlertRead(alertId: String, read: Boolean) {
        val g = guest
        if (g != null) {
            g.markAlertRead(alertId, read)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.markAlertRead(alertId, read)
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun markAllAlertsRead() {
        val g = guest
        if (g != null) {
            g.markAllAlertsRead()
            showMessage("Toutes les alertes sont marquées comme lues.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            val alerts = (alertsState.value as? UiState.Success)?.data.orEmpty()
            repo.markAllAlertsRead(alerts)
                .onSuccess { showMessage("Toutes les alertes sont marquées comme lues.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun submitApplication(opp: Opportunity, type: String, message: String, references: String, onSuccess: () -> Unit = {}) {
        val g = guest
        if (g != null) {
            if (message.trim().length < 5) {
                showMessage("Erreur: Message trop court.")
                return
            }
            g.submitApplication(opp, type, message, references)
            showMessage("Candidature / RFI enregistré (mode local).")
            onSuccess()
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _busyAction.value = true
            repo.submitApplication(opp, type, message, references)
                .onSuccess { showMessage("Candidature / RFI envoyé."); onSuccess() }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
            _busyAction.value = false
        }
    }

    fun withdrawApplication(appId: String) {
        val g = guest
        if (g != null) {
            g.withdrawApplication(appId)
            showMessage("Candidature retirée.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.withdrawApplication(appId)
                .onSuccess { showMessage("Candidature retirée.") }
                .onFailure { showMessage("Erreur: ${it.localizedMessage}") }
        }
    }

    fun startConversation(opp: Opportunity, body: String, onCreated: (String) -> Unit = {}) {
        val companyName = (companyState.value as? UiState.Success)?.data?.tradeName
            ?.ifBlank { currentUserEmail?.substringBefore("@") ?: "Libre accès" }
            ?: "Libre accès"
        val g = guest
        if (g != null) {
            val id = g.startConversation(opp, body, companyName)
            showMessage("Conversation ouverte (mode local).")
            onCreated(id)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.startOrSendConversation(opp, body, companyName)
                .onSuccess { id -> showMessage("Conversation ouverte."); onCreated(id) }
                .onFailure { showMessage("Erreur messagerie: ${it.localizedMessage}") }
        }
    }

    fun sendMessage(conversation: Conversation, body: String) {
        val senderName = (companyState.value as? UiState.Success)?.data?.tradeName
            ?.ifBlank { currentUserEmail?.substringBefore("@") ?: "Libre accès" }
            ?: "Libre accès"
        val g = guest
        if (g != null) {
            if (body.trim().isNotEmpty()) g.sendMessage(conversation, body, senderName)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.sendMessage(conversation, body, senderName)
                .onFailure { showMessage("Erreur envoi: ${it.localizedMessage}") }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, onSuccess: () -> Unit = {}) {
        if (isGuestMode) {
            showMessage("Connexion Google requise pour transmettre un signalement à la modération.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.submitReport(targetType, targetId, reason)
                .onSuccess { showMessage("Signalement transmis à la modération."); onSuccess() }
                .onFailure { showMessage("Erreur signalement: ${it.localizedMessage}") }
        }
    }

    // --- Admin Actions ---

    fun adminVerifyCompany(companyUserId: String, approve: Boolean) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.adminVerifyCompany(companyUserId, approve)
                .onSuccess { showMessage(if (approve) "Entreprise vérifiée." else "Vérification refusée.") }
                .onFailure { showMessage("Action admin refusée: ${it.localizedMessage}") }
        }
    }

    fun adminVerifyOpportunity(oppId: String, status: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.adminVerifyOpportunity(oppId, status)
                .onSuccess { showMessage("Statut de vérification mis à jour.") }
                .onFailure { showMessage("Action admin refusée: ${it.localizedMessage}") }
        }
    }

    fun adminAddCategory(group: String, nameFr: String, nameNl: String, nameEn: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.adminAddCategory(group, nameFr, nameNl, nameEn)
                .onSuccess { showMessage("Catégorie ajoutée.") }
                .onFailure { showMessage("Action admin refusée: ${it.localizedMessage}") }
        }
    }

    // --- AI Radar Features (Real Gemini via Firebase AI Logic) ---

    fun resetAiDossierState() {
        _aiAnalysisState.value = UiState.Idle
        _aiRfiState.value = UiState.Idle
        _aiRfiDraft.value = ""
    }

    fun analyzeOpportunityWithAi(opp: Opportunity) {
        viewModelScope.launch {
            _aiAnalysisState.value = UiState.Loading
            val company = (companyState.value as? UiState.Success)?.data
            aiRepository.analyzeOpportunity(opp, company)
                .onSuccess { _aiAnalysisState.value = UiState.Success(it) }
                .onFailure { _aiAnalysisState.value = UiState.Error(it.localizedMessage ?: "Échec de l'analyse IA.") }
        }
    }

    fun draftRfiWithAi(opp: Opportunity) {
        viewModelScope.launch {
            _aiRfiState.value = UiState.Loading
            _aiRfiDraft.value = ""
            val company = (companyState.value as? UiState.Success)?.data
            aiRepository.draftRfiMessage(opp, company) { streamed ->
                _aiRfiDraft.value = streamed
            }.onSuccess { full ->
                _aiRfiDraft.value = full
                _aiRfiState.value = UiState.Success(full)
            }.onFailure { err ->
                _aiRfiState.value = UiState.Error(err.localizedMessage ?: "Échec de génération du brouillon.")
            }
        }
    }

    fun extractTenderNotice(rawText: String) {
        viewModelScope.launch {
            _aiExtractionState.value = UiState.Loading
            aiRepository.extractTenderFromNotice(rawText)
                .onSuccess { _aiExtractionState.value = UiState.Success(it) }
                .onFailure { _aiExtractionState.value = UiState.Error(it.localizedMessage ?: "Échec d'extraction IA.") }
        }
    }

    fun preparePublishFromExtraction(draft: ExtractedTenderDraft) {
        _pendingPrefillDraft.value = Opportunity(
            title = draft.title,
            description = draft.description,
            clientName = draft.clientName,
            city = draft.city,
            region = draft.region,
            country = draft.country,
            categoryGroup = draft.categoryGroup,
            lots = draft.lots,
            lotBudgetEur = draft.lotBudgetEur,
            totalBudgetEur = draft.totalBudgetEur,
            budgetStatus = draft.budgetStatus,
            contractType = draft.contractType,
            deadlineIso = draft.deadlineIso,
            startDateIso = draft.startDateIso,
            sourceName = "Import assisté par IA (vérifié humainement)",
            sourceConfidence = "ESTIMATED_EXTERNAL",
        )
    }

    fun clearPendingPrefillDraft() {
        _pendingPrefillDraft.value = null
    }
}

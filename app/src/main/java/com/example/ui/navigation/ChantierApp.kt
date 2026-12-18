package com.example.ui.navigation

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.executiveCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.AppLanguage
import com.example.core.PreferencesManager
import com.example.core.UiState
import com.example.core.UserPrefs
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOut
import com.example.data.repository.AiRadarRepository
import com.example.data.repository.ChantierRepository
import com.example.i18n.stringsFor
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiNoticeScannerScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ApplicationsAndMessagesScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BelgianActorsScreen
import com.example.ui.screens.CompanyProfileScreen
import com.example.ui.screens.CrmScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MyPublicationsScreen
import com.example.ui.screens.OpportunityDetailScreen
import com.example.ui.screens.PublishWizardScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SubscriptionPlansScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.ChantierThemeExtras
import com.example.ui.viewmodel.ChantierViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val RADAR = "radar"
    const val CRM = "crm"
    const val ALERTS = "alerts"
    const val WORKSPACE = "workspace"
    const val OPPORTUNITY_DETAIL = "opportunity/{oppId}"
    const val PUBLISH = "publish"
    const val COMPANY = "company"
    const val PUBLICATIONS = "publications"
    const val MESSAGES = "messages"
    const val AI_SCANNER = "ai_scanner"
    const val BELGIAN_ACTORS = "belgian_actors"
    const val ADMIN = "admin"
    const val PLANS = "plans"

    fun opportunityDetail(id: String) = "opportunity/$id"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val tag: String,
)

@Composable
fun ChantierApp(
    prefs: UserPrefs,
    prefsManager: PreferencesManager,
) {
    val context = LocalContext.current
    val auth = remember(context) {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            runCatching { Firebase.auth }.getOrNull()
        } else null
    }
    val authFlow = remember(auth) { auth?.authStateFlow() ?: flowOf<FirebaseUser?>(null) }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    val scope = rememberCoroutineScope()
    val strings = stringsFor(prefs.language)
    var showAuthScreen by rememberSaveable { mutableStateOf(false) }

    val user = currentUser
    if (user == null && showAuthScreen && auth != null) {
        AuthScreen(
            strings = strings,
            currentLanguage = prefs.language,
            onLanguageChange = { lang -> scope.launch { prefsManager.setLanguage(lang) } },
            onAuthSuccess = { showAuthScreen = false },
            onContinueGuest = { showAuthScreen = false },
        )
    } else {
        val vmKey = user?.uid ?: "local_guest"
        key(vmKey) {
            val vm: ChantierViewModel = viewModel(
                key = vmKey,
                factory = viewModelFactory {
                    initializer {
                        if (user != null) {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            ChantierViewModel(
                                repository = ChantierRepository(db),
                                aiRepository = AiRadarRepository(),
                                currentUserId = user.uid,
                                currentUserEmail = user.email,
                                isCurrentUserEmailVerified = user.isEmailVerified,
                                isGuestMode = false,
                            )
                        } else {
                            ChantierViewModel(
                                repository = null,
                                aiRepository = AiRadarRepository(),
                                currentUserId = "local_guest",
                                currentUserEmail = null,
                                isCurrentUserEmailVerified = false,
                                isGuestMode = true,
                            )
                        }
                    }
                }
            )
            AuthenticatedAppShell(
                vm = vm,
                prefs = prefs,
                prefsManager = prefsManager,
                onSignInRequest = {
                    if (auth != null) {
                        showAuthScreen = true
                    } else {
                        vm.showMessage("Connexion Google indisponible : Firebase non initialisé sur cette version.")
                    }
                },
                onSignOutRequest = { ctx ->
                    val cm = CredentialManager.create(ctx)
                    signOut(cm, scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    vm: ChantierViewModel,
    prefs: UserPrefs,
    prefsManager: PreferencesManager,
    onSignInRequest: () -> Unit,
    onSignOutRequest: (android.content.Context) -> Unit,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = stringsFor(prefs.language)
    val snackbarHostState = remember { SnackbarHostState() }

    val snackMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    LaunchedEffect(snackMsg) {
        snackMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearSnackbar()
        }
    }

    LaunchedEffect(prefs.language) {
        vm.syncPreferredLanguage(prefs.language)
    }

    val accountState by vm.userAccountState.collectAsStateWithLifecycle()
    val companyState by vm.companyState.collectAsStateWithLifecycle()
    val oppsState by vm.publicOpportunitiesState.collectAsStateWithLifecycle()
    val myPubsState by vm.myPublicationsState.collectAsStateWithLifecycle()
    val savedState by vm.savedOpportunitiesState.collectAsStateWithLifecycle()
    val searchesState by vm.savedSearchesState.collectAsStateWithLifecycle()
    val alertsState by vm.alertsState.collectAsStateWithLifecycle()
    val crmState by vm.crmState.collectAsStateWithLifecycle()
    val appsState by vm.applicationsState.collectAsStateWithLifecycle()
    val convsState by vm.conversationsState.collectAsStateWithLifecycle()
    val filteredScored by vm.filteredScoredOpportunities.collectAsStateWithLifecycle()
    val radarFilter by vm.radarFilter.collectAsStateWithLifecycle()
    val busy by vm.busyAction.collectAsStateWithLifecycle()
    val awardedContractorsState by vm.awardedContractorsState.collectAsStateWithLifecycle()
    val categoriesState by vm.categoriesState.collectAsStateWithLifecycle()
    val adminCompaniesState by vm.adminCompaniesState.collectAsStateWithLifecycle()
    val adminReportsState by vm.adminReportsState.collectAsStateWithLifecycle()
    val adminLogsState by vm.adminAuditLogsState.collectAsStateWithLifecycle()
    val aiAnalysisState by vm.aiAnalysisState.collectAsStateWithLifecycle()
    val aiRfiState by vm.aiRfiState.collectAsStateWithLifecycle()
    val aiRfiDraft by vm.aiRfiDraft.collectAsStateWithLifecycle()
    val aiExtractState by vm.aiExtractionState.collectAsStateWithLifecycle()
    val pendingPrefill by vm.pendingPrefillDraft.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data
    val company = (companyState as? UiState.Success)?.data
    val opps = (oppsState as? UiState.Success)?.data.orEmpty()
    val myPubs = (myPubsState as? UiState.Success)?.data.orEmpty()
    val savedList = (savedState as? UiState.Success)?.data.orEmpty()
    val searches = (searchesState as? UiState.Success)?.data.orEmpty()
    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()
    val crmEntries = (crmState as? UiState.Success)?.data.orEmpty()
    val applications = (appsState as? UiState.Success)?.data.orEmpty()
    val conversations = (convsState as? UiState.Success)?.data.orEmpty()
    val unreadAlerts = alerts.count { !it.read }

    val tabs = remember(strings) {
        listOf(
            NavTab(AppRoutes.DASHBOARD, strings.navDashboard, Icons.Outlined.Dashboard, Icons.Rounded.Dashboard, "tab_dashboard"),
            NavTab(AppRoutes.RADAR, strings.navRadar, Icons.Outlined.Radar, Icons.Rounded.Radar, "tab_radar"),
            NavTab(AppRoutes.CRM, strings.navCrm, Icons.Outlined.BusinessCenter, Icons.Rounded.BusinessCenter, "tab_crm"),
            NavTab(AppRoutes.ALERTS, strings.navAlerts, Icons.Outlined.Notifications, Icons.Rounded.Notifications, "tab_alerts"),
            NavTab(AppRoutes.WORKSPACE, strings.navWorkspace, Icons.Outlined.GridView, Icons.Rounded.GridView, "tab_workspace"),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in tabs.map { it.route }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val sem = ChantierThemeExtras.semantic
        Scaffold(
            modifier = Modifier.executiveCanvas(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    Column(modifier = Modifier.background(sem.canvasTop.copy(alpha = 0.94f))) {
                        androidx.compose.material3.HorizontalDivider(
                            thickness = 0.5.dp,
                            color = sem.hairlineTop.copy(alpha = if (sem.isDark) 0.14f else 0.9f)
                        )
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        if (tab.route == AppRoutes.ALERTS && unreadAlerts > 0) {
                                            BadgedBox(badge = { Badge { Text("$unreadAlerts") } }) {
                                                Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showTopLevelNav && useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (vm.isGuestMode && showTopLevelNav) {
                        val sem = ChantierThemeExtras.semantic
                        Surface(
                            color = sem.warningContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = sem.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Mode libre accès · Données locales",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sem.warning,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onSignInRequest,
                                    modifier = Modifier.testTag("guest_banner_signin_btn")
                                ) {
                                    Text(
                                        text = "Connexion",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = sem.warning,
                                    )
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(navController = navController, startDestination = AppRoutes.DASHBOARD) {
                        composable(AppRoutes.DASHBOARD) {
                            DashboardScreen(
                                strings = strings,
                                company = company,
                                opportunitiesState = oppsState,
                                savedOpportunities = savedList,
                                alerts = alerts,
                                crmEntries = crmEntries,
                                busy = busy,
                                onOpenOpportunity = { id ->
                                    vm.resetAiDossierState()
                                    navController.navigate(AppRoutes.opportunityDetail(id))
                                },
                                onToggleSave = { opp, isSaved -> vm.toggleSaveOpportunity(opp, isSaved) },
                                onJumpToRadarFilter = { qf ->
                                    vm.updateRadarFilter { it.copy(quickFilter = qf) }
                                    navigateTab(AppRoutes.RADAR)
                                },
                                onOpenPublish = { navController.navigate(AppRoutes.PUBLISH) },
                                onOpenAiScanner = { navController.navigate(AppRoutes.AI_SCANNER) },
                                onOpenAlerts = { navigateTab(AppRoutes.ALERTS) },
                                onOpenCrm = { navigateTab(AppRoutes.CRM) },
                                onOpenCompany = { navController.navigate(AppRoutes.COMPANY) },
                                onOpenBelgianActors = { navController.navigate(AppRoutes.BELGIAN_ACTORS) },
                                onLoadDemoCatalog = { vm.refreshLiveBelgianTenders(silentIfOk = false) },
                            )
                        }
                        composable(AppRoutes.RADAR) {
                            RadarScreen(
                                strings = strings,
                                items = filteredScored,
                                filter = radarFilter,
                                savedOpportunities = savedList,
                                onUpdateFilter = { vm.updateRadarFilter(it) },
                                onResetFilter = { vm.resetRadarFilter() },
                                onOpenOpportunity = { id ->
                                    vm.resetAiDossierState()
                                    navController.navigate(AppRoutes.opportunityDetail(id))
                                },
                                onToggleSave = { opp, isSaved -> vm.toggleSaveOpportunity(opp, isSaved) },
                                onLoadDemoCatalog = { vm.refreshLiveBelgianTenders(silentIfOk = false) },
                            )
                        }
                        composable(AppRoutes.CRM) {
                            CrmScreen(
                                strings = strings,
                                entries = crmEntries,
                                onSaveEntry = { vm.saveCrmEntry(it) },
                                onDeleteEntry = { vm.deleteCrmEntry(it) },
                                onOpenOpportunity = { id ->
                                    vm.resetAiDossierState()
                                    navController.navigate(AppRoutes.opportunityDetail(id))
                                },
                            )
                        }
                        composable(AppRoutes.ALERTS) {
                            AlertsScreen(
                                strings = strings,
                                alerts = alerts,
                                savedSearches = searches,
                                onMarkRead = { id, read -> vm.markAlertRead(id, read) },
                                onMarkAllRead = { vm.markAllAlertsRead() },
                                onRunAlertCheck = { vm.runRadarAlertCheck() },
                                onSaveSearch = { vm.saveSearch(it) },
                                onDeleteSearch = { vm.deleteSavedSearch(it) },
                                onOpenOpportunity = { id ->
                                    vm.resetAiDossierState()
                                    navController.navigate(AppRoutes.opportunityDetail(id))
                                },
                            )
                        }
                        composable(AppRoutes.WORKSPACE) {
                            WorkspaceScreen(
                                strings = strings,
                                account = account,
                                company = company,
                                userEmail = vm.currentUserEmail,
                                isAdmin = vm.isAdminUser,
                                isGuestMode = vm.isGuestMode,
                                darkTheme = prefs.darkTheme,
                                language = prefs.language,
                                publicationsCount = myPubs.size,
                                messagesCount = conversations.size,
                                onToggleTheme = { dark -> scope.launch { prefsManager.setDarkTheme(dark) } },
                                onLanguageChange = { lang: AppLanguage -> scope.launch { prefsManager.setLanguage(lang) } },
                                onOpenCompany = { navController.navigate(AppRoutes.COMPANY) },
                                onOpenPublications = { navController.navigate(AppRoutes.PUBLICATIONS) },
                                onOpenMessages = { navController.navigate(AppRoutes.MESSAGES) },
                                onOpenAiScanner = { navController.navigate(AppRoutes.AI_SCANNER) },
                                onOpenBelgianActors = { navController.navigate(AppRoutes.BELGIAN_ACTORS) },
                                onOpenAdmin = { navController.navigate(AppRoutes.ADMIN) },
                                onOpenPlans = { navController.navigate(AppRoutes.PLANS) },
                                onSignIn = onSignInRequest,
                                onSignOut = { onSignOutRequest(context) },
                            )
                        }
                        composable(
                            route = AppRoutes.OPPORTUNITY_DETAIL,
                            arguments = listOf(navArgument("oppId") { type = NavType.StringType })
                        ) { backStack ->
                            val oppId = backStack.arguments?.getString("oppId").orEmpty()
                            val opp = opps.firstOrNull { it.id == oppId } ?: myPubs.firstOrNull { it.id == oppId }
                            if (opp != null) {
                                val isSaved = savedList.any { it.opportunityId == opp.id }
                                OpportunityDetailScreen(
                                    opportunity = opp,
                                    scoreBreakdown = vm.scoreFor(opp),
                                    isSaved = isSaved,
                                    strings = strings,
                                    aiAnalysisState = aiAnalysisState,
                                    aiRfiState = aiRfiState,
                                    aiRfiStreamText = aiRfiDraft,
                                    onBack = { navController.popBackStack() },
                                    onToggleSave = { vm.toggleSaveOpportunity(opp, isSaved) },
                                    onAddToCrm = { vm.addOpportunityToCrm(opp) },
                                    onAnalyzeAi = { vm.analyzeOpportunityWithAi(opp) },
                                    onDraftRfiAi = { vm.draftRfiWithAi(opp) },
                                    onSubmitApplication = { type, msg, refs -> vm.submitApplication(opp, type, msg, refs) },
                                    onStartMessage = { body ->
                                        vm.startConversation(opp, body) {
                                            navController.navigate(AppRoutes.MESSAGES)
                                        }
                                    },
                                    onSubmitReport = { reason -> vm.submitReport("OPPORTUNITY", opp.id, reason) },
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                        composable(AppRoutes.PUBLISH) {
                            PublishWizardScreen(
                                strings = strings,
                                prefill = pendingPrefill,
                                savedDraftJson = prefs.publishDraftJson,
                                busy = busy,
                                onAutoSaveDraftJson = { json -> scope.launch { prefsManager.savePublishDraft(json) } },
                                onClearLocalDraft = { scope.launch { prefsManager.clearPublishDraft() } },
                                onSubmit = { opp, asDraft ->
                                    vm.publishOpportunity(opp, asDraft) {
                                        vm.clearPendingPrefillDraft()
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.COMPANY) {
                            CompanyProfileScreen(
                                initial = company,
                                busy = busy,
                                onSave = { profile, reqVerif ->
                                    vm.saveCompanyProfile(profile, reqVerif) { navController.popBackStack() }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.PUBLICATIONS) {
                            MyPublicationsScreen(
                                publications = myPubs,
                                onOpenOpportunity = { id ->
                                    vm.resetAiDossierState()
                                    navController.navigate(AppRoutes.opportunityDetail(id))
                                },
                                onCreateNew = { navController.navigate(AppRoutes.PUBLISH) },
                                onChangeStatus = { id, status, vis -> vm.updateOpportunityStatus(id, status, vis) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.MESSAGES) {
                            ApplicationsAndMessagesScreen(
                                applications = applications,
                                conversations = conversations,
                                currentUserId = vm.currentUserId,
                                observeMessages = { vm.observeMessages(it) },
                                onWithdrawApplication = { vm.withdrawApplication(it) },
                                onSendMessage = { conv, body -> vm.sendMessage(conv, body) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.AI_SCANNER) {
                            AiNoticeScannerScreen(
                                state = aiExtractState,
                                onExtract = { vm.extractTenderNotice(it) },
                                onUseInWizard = { draft ->
                                    vm.preparePublishFromExtraction(draft)
                                    navController.navigate(AppRoutes.PUBLISH)
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.BELGIAN_ACTORS) {
                            BelgianActorsScreen(
                                state = awardedContractorsState,
                                busy = busy,
                                onRefresh = { vm.refreshAwardedContractors(silentIfOk = false) },
                                onAddToCrm = { actor -> vm.addContractorToCrm(actor) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.ADMIN) {
                            AdminConsoleScreen(
                                isAdmin = vm.isAdminUser,
                                companies = (adminCompaniesState as? UiState.Success)?.data.orEmpty(),
                                opportunities = opps,
                                reports = (adminReportsState as? UiState.Success)?.data.orEmpty(),
                                categories = (categoriesState as? UiState.Success)?.data.orEmpty(),
                                auditLogs = (adminLogsState as? UiState.Success)?.data.orEmpty(),
                                onVerifyCompany = { uid, approve -> vm.adminVerifyCompany(uid, approve) },
                                onVerifyOpportunity = { id, status -> vm.adminVerifyOpportunity(id, status) },
                                onAddCategory = { g, fr, nl, en -> vm.adminAddCategory(g, fr, nl, en) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(AppRoutes.PLANS) {
                            SubscriptionPlansScreen(
                                currentPlan = account?.plan ?: "FREE",
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

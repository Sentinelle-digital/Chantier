package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.AbuseReport
import com.example.data.model.ApplicationItem
import com.example.data.model.AuditLog
import com.example.data.model.CatalogData
import com.example.data.model.CategoryItem
import com.example.data.model.ChatMessage
import com.example.data.model.CompanyProfile
import com.example.data.model.Conversation
import com.example.data.model.Opportunity
import com.example.data.model.ProfileRole
import com.example.data.model.SubscriptionPlan
import com.example.data.repository.ExtractedTenderDraft
import com.example.domain.OpportunityScoringEngine
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras
import kotlinx.coroutines.flow.Flow

// 1. Company Profile Screen
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompanyProfileScreen(
    initial: CompanyProfile?,
    busy: Boolean,
    onSave: (CompanyProfile, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val base = initial ?: CompanyProfile()
    var tradeName by remember(initial) { mutableStateOf(base.tradeName) }
    var legalName by remember(initial) { mutableStateOf(base.legalName) }
    var bceNumber by remember(initial) { mutableStateOf(base.bceNumber) }
    var vatNumber by remember(initial) { mutableStateOf(base.vatNumber) }
    var address by remember(initial) { mutableStateOf(base.address) }
    var region by remember(initial) { mutableStateOf(base.region) }
    var phone by remember(initial) { mutableStateOf(base.phone) }
    var email by remember(initial) { mutableStateOf(base.email) }
    var website by remember(initial) { mutableStateOf(base.website) }
    var managerName by remember(initial) { mutableStateOf(base.managerName) }
    var employeeCount by remember(initial) { mutableStateOf(if (base.employeeCount > 0) base.employeeCount.toString() else "") }
    var profileRole by remember(initial) { mutableStateOf(base.profileRole) }
    var specialties by remember(initial) { mutableStateOf(base.specialties.toSet()) }
    var serviceRegions by remember(initial) { mutableStateOf(base.serviceRegions.toSet()) }
    var qualifications by remember(initial) { mutableStateOf(base.qualifications) }
    var references by remember(initial) { mutableStateOf(base.references) }
    var insurance by remember(initial) { mutableStateOf(base.insuranceInfo) }

    fun build() = base.copy(
        tradeName = tradeName.trim(),
        legalName = legalName.trim(),
        bceNumber = bceNumber.trim(),
        vatNumber = vatNumber.trim(),
        address = address.trim(),
        country = "Belgique",
        region = region,
        phone = phone.trim(),
        email = email.trim(),
        website = website.trim(),
        managerName = managerName.trim(),
        employeeCount = employeeCount.toLongOrNull() ?: 0L,
        profileRole = profileRole,
        specialties = specialties.toList(),
        serviceRegions = serviceRegions.toList().ifEmpty { listOf(region) },
        qualifications = qualifications.trim(),
        references = references.trim(),
        insuranceInfo = insurance.trim(),
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Profil entreprise") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = "Statut : ${base.verificationStatus}",
                    containerColor = if (base.verificationStatus == "VERIFIED") sem.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (base.verificationStatus == "VERIFIED") sem.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = if (base.verificationStatus == "VERIFIED") Icons.Outlined.Verified else null
                )
                base.badges.forEach { badge ->
                    StatusPill(badge, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                }
            }
            if (base.verificationStatus == "UNVERIFIED") {
                InfoBanner("Les badges de vérification sont attribués exclusivement après contrôle administrateur (BCE/TVA et assurances).")
            }
            OutlinedTextField(value = tradeName, onValueChange = { tradeName = it }, label = { Text("Nom commercial *") }, modifier = Modifier.fillMaxWidth().testTag("company_name_input"))
            OutlinedTextField(value = legalName, onValueChange = { legalName = it }, label = { Text("Raison sociale") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bceNumber, onValueChange = { bceNumber = it }, label = { Text("N° BCE / KBO") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = vatNumber, onValueChange = { vatNumber = it }, label = { Text("N° TVA") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = managerName, onValueChange = { managerName = it }, label = { Text("Responsable") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = employeeCount, onValueChange = { employeeCount = it.filter(Char::isDigit) }, label = { Text("Effectif") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.6f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone pro") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email pro") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Site web") }, modifier = Modifier.fillMaxWidth())

            Text("Profil métier", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProfileRole.entries.forEach { r ->
                    FilterChip(selected = profileRole == r.name, onClick = { profileRole = r.name }, label = { Text(r.labelFr) })
                }
            }

            Text("Spécialités (${specialties.size})", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CatalogData.allTradeNames.forEach { trade ->
                    val sel = trade in specialties
                    FilterChip(
                        selected = sel,
                        onClick = { specialties = if (sel) specialties - trade else specialties + trade },
                        label = { Text(trade, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("Zones d'intervention (Belgique)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CatalogData.allBelgianRegions.forEach { r ->
                    val sel = r in serviceRegions
                    FilterChip(
                        selected = sel,
                        onClick = {
                            serviceRegions = if (sel) serviceRegions - r else serviceRegions + r
                            if (!sel) region = r
                        },
                        label = { Text(r, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(value = qualifications, onValueChange = { qualifications = it }, label = { Text("Agréations / Classes / Certifications") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = insurance, onValueChange = { insurance = it }, label = { Text("Assurances RC / Décennale") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = references, onValueChange = { references = it }, label = { Text("Références de chantiers") }, minLines = 3, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Button(
                    onClick = { onSave(build(), false) },
                    enabled = !busy && tradeName.isNotBlank(),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("save_company_btn")
                ) { Text(if (busy) "..." else "Enregistrer") }
                if (base.verificationStatus == "UNVERIFIED") {
                    OutlinedButton(
                        onClick = { onSave(build(), true) },
                        enabled = !busy && tradeName.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Demander vérif.", maxLines = 1) }
                }
            }
        }
    }
}

// 2. My Publications Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPublicationsScreen(
    publications: List<Opportunity>,
    onOpenOpportunity: (String) -> Unit,
    onCreateNew: () -> Unit,
    onChangeStatus: (String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Mes publications (${publications.size})") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNew,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Outlined.Add, contentDescription = "Publier") }
        }
    ) { padding ->
        if (publications.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Outlined.PostAdd, "Aucune publication", "Publiez un chantier complet ou un lot de sous-traitance.", "Publier maintenant", onCreateNew)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(publications, key = { it.id }) { opp ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.border),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpenOpportunity(opp.id) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(opp.visibility, sem.infoContainer, sem.info)
                                StatusPill(opp.status, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                if (opp.demoRecord) StatusPill("DÉMO", sem.warningContainer, sem.warning)
                            }
                            Text(opp.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (opp.visibility == "DRAFT") {
                                    TextButton(onClick = { onChangeStatus(opp.id, "OPEN", "PUBLIC") }) { Text("Publier") }
                                } else if (opp.visibility == "PUBLIC") {
                                    TextButton(onClick = { onChangeStatus(opp.id, "ARCHIVED", "ARCHIVED") }) { Text("Archiver") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 3. Applications & Conversations Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationsAndMessagesScreen(
    applications: List<ApplicationItem>,
    conversations: List<Conversation>,
    currentUserId: String,
    observeMessages: (String) -> Flow<List<ChatMessage>>,
    onWithdrawApplication: (String) -> Unit,
    onSendMessage: (Conversation, String) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var tab by remember { mutableIntStateOf(0) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }

    val conv = activeConversation
    if (conv != null) {
        BackHandler { activeConversation = null }
        val messages by remember(conv.id) { observeMessages(conv.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
        var draft by remember { mutableStateOf("") }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(conv.opportunityTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onClick = { activeConversation = null }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val mine = msg.senderUid == currentUserId
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Surface(
                                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Écrire un message...") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(conv, draft)
                            draft = ""
                        }
                    }) { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Envoyer", tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Candidatures & Messages") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Candidatures (${applications.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Messages (${conversations.size})") })
            }
            if (tab == 0) {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(applications, key = { it.id }) { app ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(app.applicationType, sem.infoContainer, sem.info)
                                    StatusPill(app.status, if (app.status == "WITHDRAWN") sem.dangerContainer else sem.successContainer, if (app.status == "WITHDRAWN") sem.danger else sem.success)
                                }
                                Text(app.opportunityTitle, style = MaterialTheme.typography.titleSmall)
                                Text(app.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                                if (app.status != "WITHDRAWN") {
                                    TextButton(onClick = { onWithdrawApplication(app.id) }) { Text("Retirer la candidature") }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(conversations, key = { it.id }) { conv ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, sem.border),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { activeConversation = conv }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(conv.opportunityTitle, style = MaterialTheme.typography.titleSmall)
                                Text(conv.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. AI Tender Notice Scanner
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiNoticeScannerScreen(
    state: UiState<ExtractedTenderDraft>,
    onExtract: (String) -> Unit,
    onUseInWizard: (ExtractedTenderDraft) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var rawText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Scanner un avis avec l'IA") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoBanner("Collez un extrait d'avis e-Procurement, d'email EG ou de cahier des charges. L'IA structure les champs sans inventer de budget ni de date.")
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text("Texte brut de l'avis de marché") },
                minLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("ai_notice_input")
            )
            Button(
                onClick = { onExtract(rawText) },
                enabled = rawText.trim().length >= 20 && state !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_extract_btn")
            ) {
                if (state is UiState.Loading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Extraire les données structurées")
                }
            }

            when (state) {
                is UiState.Error -> InfoBanner("Erreur extraction : ${state.message}", isWarning = true)
                is UiState.Success -> {
                    val d = state.data
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(d.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Zone : ${d.city}, ${d.region} (${d.country})", style = MaterialTheme.typography.bodySmall)
                            Text("Catégorie : ${d.categoryGroup} · Lots : ${d.lots.joinToString().ifBlank { "Non détectés" }}", style = MaterialTheme.typography.bodySmall)
                            Text("Budget lot : ${OpportunityScoringEngine.formatEur(d.lotBudgetEur)} (${d.budgetStatus})", style = MaterialTheme.typography.bodySmall)
                            Text("Budget global : ${OpportunityScoringEngine.formatEur(d.totalBudgetEur)}", style = MaterialTheme.typography.bodySmall)
                            Text("Échéance : ${d.deadlineIso.ifBlank { "Inconnue" }}", style = MaterialTheme.typography.bodySmall)
                            if (d.missingDataNotes.isNotEmpty()) {
                                Text("Données manquantes à vérifier :", style = MaterialTheme.typography.labelLarge, color = sem.warning)
                                d.missingDataNotes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            Spacer(Modifier.height(6.dp))
                            FilledTonalButton(
                                onClick = { onUseInWizard(d) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Pré-remplir le formulaire de publication") }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

// 5. Admin Console
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    companies: List<CompanyProfile>,
    opportunities: List<Opportunity>,
    reports: List<AbuseReport>,
    categories: List<CategoryItem>,
    auditLogs: List<AuditLog>,
    onVerifyCompany: (String, Boolean) -> Unit,
    onVerifyOpportunity: (String, String) -> Unit,
    onAddCategory: (String, String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Console Administrateur") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
            )
        }
    ) { padding ->
        if (!isAdmin) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                InfoBanner("Accès réservé aux administrateurs vérifiés de la plateforme.", isWarning = true)
            }
            return@Scaffold
        }

        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Entreprises") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Chantiers") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Sources") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Logs") })
            }
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(companies, key = { it.userId }) { c ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(c.tradeName, style = MaterialTheme.typography.titleSmall)
                                Text("BCE: ${c.bceNumber.ifBlank { "Non fourni" }} · Statut: ${c.verificationStatus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onVerifyCompany(c.userId, true) }) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = sem.success, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp)); Text("Vérifier")
                                    }
                                    TextButton(onClick = { onVerifyCompany(c.userId, false) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = null, tint = sem.danger, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp)); Text("Refuser")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(opportunities, key = { it.id }) { o ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(o.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                Text("Vérif: ${o.verificationStatus} · Démo: ${o.demoRecord}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onVerifyOpportunity(o.id, "VERIFIED") }) { Text("Valider") }
                                    TextButton(onClick = { onVerifyOpportunity(o.id, "FLAGGED") }) { Text("Signaler") }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    var newCatName by remember { mutableStateOf("") }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("Connecteurs de veille configurés", style = MaterialTheme.typography.titleSmall) }
                        items(CatalogData.sourceConnectors) { sc ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(sc.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${sc.type} · ${sc.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Fraîcheur: ${sc.freshness}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        item {
                            HorizontalDivider()
                            Text("Ajouter une catégorie (${categories.size} personnalisées)", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = newCatName, onValueChange = { newCatName = it }, label = { Text("Nom FR") }, modifier = Modifier.weight(1f))
                                Button(onClick = {
                                    if (newCatName.isNotBlank()) {
                                        onAddCategory("Techniques spéciales", newCatName, newCatName, newCatName)
                                        newCatName = ""
                                    }
                                }) { Text("Ajouter") }
                            }
                        }
                    }
                }
                3 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("Signalements ouverts : ${reports.count { it.status == "OPEN" }}", style = MaterialTheme.typography.titleSmall) }
                    items(auditLogs, key = { it.id }) { log ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, sem.border), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text("${log.action} · ${log.targetType}", style = MaterialTheme.typography.labelLarge)
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 6. Plans & Billing Architecture Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionPlansScreen(
    currentPlan: String,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val plans = listOf(
        Triple(SubscriptionPlan.FREE, "Découverte", listOf("Profil entreprise", "Consultation publique", "Alertes de base")),
        Triple(SubscriptionPlan.PRO, "Commercial actif", listOf("Recherche avancée illimitée", "Alertes dédupliquées", "CRM Kanban complet", "Analyses dossier IA")),
        Triple(SubscriptionPlan.BUSINESS, "Équipe", listOf("Multi-utilisateurs", "Historique & exports", "Collaboration & rappels", "Priorité support")),
        Triple(SubscriptionPlan.ENTERPRISE, "Grands comptes", listOf("Intégrations API / e-Procurement", "Connecteurs dédiés", "Administration centralisée")),
    )
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Plans & Abonnements") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoBanner("La facturation Stripe / abonnements serveur est prête côté architecture. Aucune fonction de sécurité n'est verrouillée par le plan.")
            }
            items(plans) { (plan, tag, features) ->
                val active = currentPlan == plan.name
                Surface(
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else sem.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(plan.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(tag, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${plan.priceMonthlyEur}/mois",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MaterialTheme.typography.labelMedium.fontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        features.forEach { f ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = sem.success)
                                Text(f, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (active) StatusPill("Plan actuel", sem.successContainer, sem.success)
                    }
                }
            }
        }
    }
}

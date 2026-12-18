package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetStatus
import com.example.data.model.CatalogData
import com.example.data.model.ContractType
import com.example.data.model.Opportunity
import com.example.data.model.ProjectNature
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import com.example.ui.components.InfoBanner
import com.example.ui.components.PremiumEyebrow
import com.example.ui.theme.ChantierThemeExtras
import org.json.JSONArray
import org.json.JSONObject

private val StepTitles = listOf(
    "1. Informations générales",
    "2. Localisation",
    "3. Travaux & lots",
    "4. Budget & conditions",
    "5. Calendrier",
    "6. Documents & plans",
    "7. Contact & visibilité",
    "8. Vérification & publication",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishWizardScreen(
    strings: AppStrings,
    prefill: Opportunity?,
    savedDraftJson: String,
    busy: Boolean,
    onAutoSaveDraftJson: (String) -> Unit,
    onClearLocalDraft: () -> Unit,
    onSubmit: (Opportunity, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val initial = remember(prefill, savedDraftJson) {
        prefill ?: parseDraftJson(savedDraftJson) ?: Opportunity(budgetStatus = "UNKNOWN")
    }

    var step by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var generalContractor by remember { mutableStateOf(initial.generalContractor) }
    var buildingType by remember { mutableStateOf(initial.buildingType) }
    var projectNature by remember { mutableStateOf(initial.projectNature) }
    var contractType by remember { mutableStateOf(initial.contractType) }

    var country by remember { mutableStateOf(initial.country.ifBlank { "Belgique" }) }
    var region by remember { mutableStateOf(initial.region.ifBlank { "Bruxelles-Capitale" }) }
    var city by remember { mutableStateOf(initial.city) }
    var postalCode by remember { mutableStateOf(initial.postalCode) }

    var categoryGroup by remember { mutableStateOf(initial.categoryGroup.ifBlank { "Techniques spéciales" }) }
    var selectedLots by remember { mutableStateOf(initial.lots.toSet()) }

    var budgetStatus by remember { mutableStateOf(initial.budgetStatus) }
    var lotBudget by remember { mutableStateOf(initial.lotBudgetEur?.toString().orEmpty()) }
    var totalBudget by remember { mutableStateOf(initial.totalBudgetEur?.toString().orEmpty()) }
    var qualificationLevel by remember { mutableStateOf(initial.qualificationLevel) }
    var companiesNeeded by remember { mutableStateOf(initial.companiesNeeded?.toString().orEmpty()) }
    var applicationTerms by remember { mutableStateOf(initial.applicationTerms) }

    var startDateIso by remember { mutableStateOf(initial.startDateIso) }
    var deadlineIso by remember { mutableStateOf(initial.deadlineIso) }
    var durationMonths by remember { mutableStateOf(initial.durationMonths?.toString().orEmpty()) }
    var urgency by remember { mutableStateOf(initial.urgency) }

    var hasTechDossier by remember { mutableStateOf(initial.hasTechnicalDossier) }
    var hasPlans by remember { mutableStateOf(initial.hasPlans) }
    var hasSpecs by remember { mutableStateOf(initial.hasSpecifications) }
    var docNamesRaw by remember { mutableStateOf(initial.documentNames.joinToString(", ")) }

    var contactName by remember { mutableStateOf(initial.contactName) }
    var contactRole by remember { mutableStateOf(initial.contactRole) }
    var contactEmail by remember { mutableStateOf(initial.contactEmail) }
    var contactPhone by remember { mutableStateOf(initial.contactPhone) }
    var showContactPublicly by remember { mutableStateOf(initial.showContactPublicly) }

    fun buildOpportunity(): Opportunity = Opportunity(
        title = title.trim(),
        description = description.trim(),
        clientName = clientName.trim(),
        generalContractor = generalContractor.trim(),
        country = country,
        region = region,
        city = city.trim().ifBlank { "Bruxelles" },
        postalCode = postalCode.trim(),
        buildingType = buildingType,
        projectNature = projectNature,
        contractType = contractType,
        categoryGroup = categoryGroup,
        lots = selectedLots.toList(),
        totalBudgetEur = if (budgetStatus == "UNKNOWN") null else totalBudget.toLongOrNull(),
        lotBudgetEur = if (budgetStatus == "UNKNOWN") null else lotBudget.toLongOrNull(),
        currency = "EUR",
        budgetStatus = budgetStatus,
        startDateIso = startDateIso.trim(),
        deadlineIso = deadlineIso.trim(),
        durationMonths = durationMonths.toLongOrNull(),
        urgency = urgency,
        qualificationLevel = qualificationLevel.trim(),
        companiesNeeded = companiesNeeded.toLongOrNull(),
        applicationTerms = applicationTerms.trim(),
        hasTechnicalDossier = hasTechDossier,
        hasPlans = hasPlans,
        hasSpecifications = hasSpecs,
        documentNames = docNamesRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        contactName = contactName.trim(),
        contactRole = contactRole.trim(),
        contactEmail = contactEmail.trim(),
        contactPhone = contactPhone.trim(),
        showContactPublicly = showContactPublicly,
        sourceName = "Publication directe",
        sourceConfidence = "VERIFIED_DIRECT",
    )

    // Auto-save draft on any key edit so progress is never lost
    LaunchedEffect(
        title, description, clientName, generalContractor, country, region, city,
        postalCode, categoryGroup, selectedLots, budgetStatus, lotBudget, totalBudget,
        startDateIso, deadlineIso, hasTechDossier, hasPlans, hasSpecs, contactName, contactEmail
    ) {
        if (title.isNotBlank() || description.isNotBlank()) {
            onAutoSaveDraftJson(encodeDraftJson(buildOpportunity()))
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = sem.surfaceTop.copy(alpha = 0.95f)),
                    title = {
                        Column {
                            Text(strings.publishTitle, style = MaterialTheme.typography.titleMedium)
                            PremiumEyebrow("Étape ${step + 1} sur 8")
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.7f))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LinearProgressIndicator(
                progress = { (step + 1) / 8f },
                modifier = Modifier.fillMaxWidth().height(4.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(StepTitles[step], style = MaterialTheme.typography.headlineSmall)
                if (title.isNotBlank() || description.isNotBlank()) {
                    Text(strings.publishDraftSaved, style = MaterialTheme.typography.labelSmall, color = sem.success)
                }

                when (step) {
                    0 -> {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titre du chantier / lot *") }, modifier = Modifier.fillMaxWidth().testTag("publish_title_input"))
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description détaillée") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Donneur d'ordre / Maître d'ouvrage") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = generalContractor, onValueChange = { generalContractor = it }, label = { Text("Entreprise générale (si applicable)") }, modifier = Modifier.fillMaxWidth())
                        Text("Nature du projet", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProjectNature.entries.forEach { n ->
                                FilterChip(selected = projectNature == n.name, onClick = { projectNature = n.name }, label = { Text(n.labelFr) })
                            }
                        }
                        Text("Type de contrat", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ContractType.entries.forEach { c ->
                                FilterChip(selected = contractType == c.name, onClick = { contractType = c.name }, label = { Text(c.labelFr) })
                            }
                        }
                    }
                    1 -> {
                        Text("Pays", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatalogData.countries.forEach { c ->
                                FilterChip(selected = country == c, onClick = { country = c; region = CatalogData.regionsByCountry[c]?.firstOrNull().orEmpty() }, label = { Text(c) })
                            }
                        }
                        Text("Région / Province", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatalogData.regionsByCountry[country].orEmpty().forEach { r ->
                                FilterChip(selected = region == r, onClick = { region = r }, label = { Text(r) })
                            }
                        }
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Ville *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = postalCode, onValueChange = { postalCode = it }, label = { Text("Code postal") }, modifier = Modifier.fillMaxWidth())
                    }
                    2 -> {
                        Text("Type de bâtiment", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatalogData.buildingTypes.forEach { b ->
                                FilterChip(selected = buildingType == b, onClick = { buildingType = b }, label = { Text(b) })
                            }
                        }
                        Text("Catégorie principale", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatalogData.categoryHierarchy.keys.forEach { g ->
                                FilterChip(selected = categoryGroup == g, onClick = { categoryGroup = g }, label = { Text(g) })
                            }
                        }
                        Text("Lots recherchés", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CatalogData.categoryHierarchy[categoryGroup].orEmpty().forEach { lot ->
                                val selected = lot in selectedLots
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedLots = if (selected) selectedLots - lot else selectedLots + lot },
                                    label = { Text(lot, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    3 -> {
                        InfoBanner("Ne jamais inventer un budget. Si le montant n'est pas connu, sélectionnez « Inconnu ».")
                        Text("Statut du budget", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BudgetStatus.entries.forEach { b ->
                                FilterChip(selected = budgetStatus == b.name, onClick = { budgetStatus = b.name }, label = { Text(b.labelFr) })
                            }
                        }
                        if (budgetStatus != "UNKNOWN") {
                            OutlinedTextField(
                                value = lotBudget,
                                onValueChange = { lotBudget = it.filter(Char::isDigit) },
                                label = { Text("Budget du lot sous-traitance (EUR)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = totalBudget,
                                onValueChange = { totalBudget = it.filter(Char::isDigit) },
                                label = { Text("Budget global du projet (EUR)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(value = qualificationLevel, onValueChange = { qualificationLevel = it }, label = { Text("Qualification / Agréation exigée") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = companiesNeeded,
                            onValueChange = { companiesNeeded = it.filter(Char::isDigit) },
                            label = { Text("Nombre d'entreprises recherchées") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = applicationTerms, onValueChange = { applicationTerms = it }, label = { Text("Conditions de candidature") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    4 -> {
                        OutlinedTextField(value = startDateIso, onValueChange = { startDateIso = it }, label = { Text("Date de démarrage (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = deadlineIso, onValueChange = { deadlineIso = it }, label = { Text("Date limite de candidature (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = durationMonths,
                            onValueChange = { durationMonths = it.filter(Char::isDigit) },
                            label = { Text("Durée estimée (mois)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Niveau d'urgence", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("LOW" to "Faible", "NORMAL" to "Normal", "HIGH" to "Élevée", "CRITICAL" to "Critique").forEach { (k, label) ->
                                FilterChip(selected = urgency == k, onClick = { urgency = k }, label = { Text(label) })
                            }
                        }
                    }
                    5 -> {
                        CheckRowSimple("Dossier technique disponible", hasTechDossier) { hasTechDossier = it }
                        CheckRowSimple("Plans disponibles", hasPlans) { hasPlans = it }
                        CheckRowSimple("Cahier spécial des charges disponible", hasSpecs) { hasSpecs = it }
                        OutlinedTextField(
                            value = docNamesRaw,
                            onValueChange = { docNamesRaw = it },
                            label = { Text("Noms des pièces (séparés par virgule)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    6 -> {
                        OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Nom du contact professionnel") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactRole, onValueChange = { contactRole = it }, label = { Text("Fonction") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Email professionnel") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Téléphone professionnel") }, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Afficher publiquement l'email/téléphone", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = showContactPublicly, onCheckedChange = { showContactPublicly = it })
                        }
                    }
                    7 -> {
                        val preview = buildOpportunity()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, sem.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(preview.title.ifBlank { "(Titre manquant)" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${preview.city}, ${preview.region} (${preview.country})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Catégorie : ${preview.categoryGroup} · Lots : ${preview.lots.joinToString().ifBlank { "Aucun" }}", style = MaterialTheme.typography.bodySmall)
                                Text("Budget lot : ${OpportunityScoringEngine.formatEur(preview.lotBudgetEur)} (${preview.budgetStatus})", style = MaterialTheme.typography.bodySmall)
                                Text("Budget global : ${OpportunityScoringEngine.formatEur(preview.totalBudgetEur)}", style = MaterialTheme.typography.bodySmall)
                                Text("Échéance : ${preview.deadlineIso.ifBlank { "Inconnue" }}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (title.trim().length < 3) {
                            InfoBanner("Un titre d'au moins 3 caractères est obligatoire avant publication.", isWarning = true)
                        }
                    }
                }
            }

            // Bottom step navigation bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(strings.previousStep)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (title.trim().length >= 3) {
                                    onClearLocalDraft()
                                    onSubmit(buildOpportunity(), true)
                                }
                            },
                            enabled = !busy && title.trim().length >= 3,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(strings.saveDraft, maxLines = 1)
                        }
                    }
                    if (step < 7) {
                        Button(onClick = { step += 1 }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(strings.nextStep)
                        }
                    } else {
                        Button(
                            onClick = {
                                onClearLocalDraft()
                                onSubmit(buildOpportunity(), false)
                            },
                            enabled = !busy && title.trim().length >= 3,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("publish_submit_btn")
                        ) {
                            Text(if (busy) "..." else strings.publishSubmit, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRowSimple(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.padding(start = 4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun encodeDraftJson(opp: Opportunity): String = runCatching {
    JSONObject().apply {
        put("title", opp.title)
        put("description", opp.description)
        put("clientName", opp.clientName)
        put("generalContractor", opp.generalContractor)
        put("country", opp.country)
        put("region", opp.region)
        put("city", opp.city)
        put("postalCode", opp.postalCode)
        put("categoryGroup", opp.categoryGroup)
        put("lots", JSONArray(opp.lots))
        put("budgetStatus", opp.budgetStatus)
        put("lotBudgetEur", opp.lotBudgetEur ?: -1L)
        put("totalBudgetEur", opp.totalBudgetEur ?: -1L)
        put("startDateIso", opp.startDateIso)
        put("deadlineIso", opp.deadlineIso)
    }.toString()
}.getOrDefault("")

private fun parseDraftJson(raw: String): Opportunity? = runCatching {
    if (raw.isBlank()) return null
    val o = JSONObject(raw)
    val lotsArr = o.optJSONArray("lots")
    val lots = if (lotsArr != null) (0 until lotsArr.length()).map { lotsArr.optString(it) } else emptyList()
    val lot = o.optLong("lotBudgetEur", -1L).takeIf { it >= 0L }
    val tot = o.optLong("totalBudgetEur", -1L).takeIf { it >= 0L }
    Opportunity(
        title = o.optString("title"),
        description = o.optString("description"),
        clientName = o.optString("clientName"),
        generalContractor = o.optString("generalContractor"),
        country = o.optString("country", "Belgique"),
        region = o.optString("region", "Bruxelles-Capitale"),
        city = o.optString("city"),
        postalCode = o.optString("postalCode"),
        categoryGroup = o.optString("categoryGroup", "Techniques spéciales"),
        lots = lots,
        budgetStatus = o.optString("budgetStatus", "UNKNOWN"),
        lotBudgetEur = lot,
        totalBudgetEur = tot,
        startDateIso = o.optString("startDateIso"),
        deadlineIso = o.optString("deadlineIso"),
    )
}.getOrNull()

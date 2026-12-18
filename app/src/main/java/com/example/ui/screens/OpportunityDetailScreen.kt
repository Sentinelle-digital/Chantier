package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.AiDossierAnalysis
import com.example.data.model.ApplicationType
import com.example.data.model.BudgetStatus
import com.example.data.model.Opportunity
import com.example.data.model.ScoreBreakdown
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import com.example.ui.components.InfoBanner
import com.example.ui.components.ScoreBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpportunityDetailScreen(
    opportunity: Opportunity,
    scoreBreakdown: ScoreBreakdown,
    isSaved: Boolean,
    strings: AppStrings,
    aiAnalysisState: UiState<AiDossierAnalysis>,
    aiRfiState: UiState<String>,
    aiRfiStreamText: String,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onAddToCrm: () -> Unit,
    onAnalyzeAi: () -> Unit,
    onDraftRfiAi: () -> Unit,
    onSubmitApplication: (String, String, String) -> Unit,
    onStartMessage: (String) -> Unit,
    onSubmitReport: (String) -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var showApplyDialog by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        opportunity.referenceCode,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleSave, modifier = Modifier.testTag("detail_save_btn")) {
                        Icon(
                            if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = strings.saveOpportunity,
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("detail_report_btn")) {
                        Icon(Icons.Outlined.Flag, contentDescription = strings.reportIssue)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Badges + Title
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (opportunity.demoRecord) {
                            StatusPill(strings.demoBadge, sem.warningContainer, sem.warning, Icons.Rounded.Science)
                        }
                        if (opportunity.verificationStatus == "VERIFIED") {
                            StatusPill(strings.verifiedBadge, sem.successContainer, sem.success, Icons.Outlined.Verified)
                        } else {
                            StatusPill(strings.unverifiedBadge, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = if (opportunity.contractType == "PUBLIC") "MARCHÉ PUBLIC" else "PRIVÉ",
                            containerColor = sem.infoContainer,
                            contentColor = sem.info
                        )
                        StatusPill(opportunity.status, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface)
                    }
                    Text(opportunity.title, style = MaterialTheme.typography.headlineSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "${opportunity.postalCode} ${opportunity.city} · ${opportunity.region}, ${opportunity.country}".trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Primary action strip
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showApplyDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("detail_apply_btn")
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.applyOrRfi, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onAddToCrm,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("detail_crm_btn")
                    ) {
                        Icon(Icons.Outlined.BusinessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addToCrm, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showMessageDialog = true },
                        modifier = Modifier.height(48.dp).testTag("detail_message_btn"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = strings.messagePublisher, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Distinct Global Budget vs Lot Budget Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Budgets distingués (${opportunity.currency})", style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                text = BudgetStatus.safe(opportunity.budgetStatus).labelFr.uppercase(),
                                containerColor = when (opportunity.budgetStatus) {
                                    "CONFIRMED" -> sem.successContainer
                                    "ESTIMATED" -> sem.warningContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = when (opportunity.budgetStatus) {
                                    "CONFIRMED" -> sem.success
                                    "ESTIMATED" -> sem.warning
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(10.dp)
                            ) {
                                Text(strings.budgetLotLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    OpportunityScoringEngine.formatEur(opportunity.lotBudgetEur),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (opportunity.lotBudgetEur != null) MaterialTheme.colorScheme.primary else sem.textTertiary
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(10.dp)
                            ) {
                                Text(strings.budgetGlobalLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    OpportunityScoringEngine.formatEur(opportunity.totalBudgetEur),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Explainable AI Score Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("Score de compatibilité IA", style = MaterialTheme.typography.titleSmall)
                                Text(scoreBreakdown.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            ScoreBadge(score = scoreBreakdown.totalScore)
                        }
                        Text(scoreBreakdown.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        scoreBreakdown.factors.forEach { factor ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(factor.name, style = MaterialTheme.typography.labelMedium)
                                    Text("${factor.points}/${factor.maxPoints}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { factor.points.toFloat() / factor.maxPoints },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                )
                                Text(factor.detail, style = MaterialTheme.typography.bodySmall, color = sem.textTertiary)
                            }
                        }
                        Text(strings.aiScoreDisclaimer, style = MaterialTheme.typography.bodySmall, color = sem.textTertiary)
                    }
                }
            }

            // Live Gemini AI Analysis Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Assistant d'analyse dossier IA", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onAnalyzeAi,
                                enabled = aiAnalysisState !is UiState.Loading,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ai_analyze_btn")
                            ) {
                                Text("Synthèse IA", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onDraftRfiAi,
                                enabled = aiRfiState !is UiState.Loading,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ai_draft_rfi_btn")
                            ) {
                                Text("Brouillon RFI", maxLines = 1)
                            }
                        }

                        when (aiAnalysisState) {
                            is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Analyse Gemini en cours...", style = MaterialTheme.typography.bodySmall)
                            }
                            is UiState.Error -> InfoBanner("Analyse IA indisponible : ${aiAnalysisState.message}", isWarning = true)
                            is UiState.Success -> {
                                val a = aiAnalysisState.data
                                Text(a.summary, style = MaterialTheme.typography.bodyMedium)
                                if (a.risks.isNotEmpty()) {
                                    Text("Points de vigilance", style = MaterialTheme.typography.labelLarge, color = sem.warning)
                                    a.risks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (a.missingDocuments.isNotEmpty()) {
                                    Text("Pièces manquantes", style = MaterialTheme.typography.labelLarge, color = sem.danger)
                                    a.missingDocuments.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (a.checklist.isNotEmpty()) {
                                    Text("Checklist candidature", style = MaterialTheme.typography.labelLarge, color = sem.success)
                                    a.checklist.forEach { Text("☐ $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                Text(a.sourceNote, style = MaterialTheme.typography.bodySmall, color = sem.textTertiary)
                            }
                            else -> Unit
                        }

                        if (aiRfiState is UiState.Loading || aiRfiStreamText.isNotBlank()) {
                            HorizontalDivider(color = sem.border)
                            Text("Brouillon RFI (à relire avant envoi)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                aiRfiStreamText.ifBlank { "Rédaction en cours..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (aiRfiStreamText.isNotBlank() && aiRfiState !is UiState.Loading) {
                                TextButton(onClick = { showMessageDialog = true }) {
                                    Text("Utiliser dans un message")
                                }
                            }
                        }
                        if (aiRfiState is UiState.Error) {
                            InfoBanner("Brouillon IA indisponible : ${aiRfiState.message}", isWarning = true)
                        }
                    }
                }
            }

            // Description, stakeholders, calendar, documents
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Description & contexte", style = MaterialTheme.typography.titleSmall)
                        Text(opportunity.description.ifBlank { "Description non renseignée." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(color = sem.border)
                        DetailRow("Donneur d'ordre", opportunity.clientName.ifBlank { "Inconnu" })
                        DetailRow("Entreprise générale", opportunity.generalContractor.ifBlank { "Inconnue" })
                        DetailRow("Type de bâtiment", opportunity.buildingType)
                        DetailRow("Catégorie / Lots", "${opportunity.categoryGroup} · ${opportunity.lots.joinToString().ifBlank { "Non précisés" }}")
                        DetailRow("Qualification exigée", opportunity.qualificationLevel.ifBlank { "Non précisée" })
                        DetailRow("Entreprises recherchées", opportunity.companiesNeeded?.toString() ?: "Inconnu")
                        DetailRow("Date de démarrage", opportunity.startDateIso.ifBlank { "Inconnue" })
                        DetailRow("Durée estimée", opportunity.durationMonths?.let { "$it mois" } ?: "Inconnue")
                        DetailRow("Date limite offres", opportunity.deadlineIso.ifBlank { "Inconnue" })
                        DetailRow("Source", opportunity.sourceName)
                        if (opportunity.showContactPublicly && opportunity.contactEmail.isNotBlank()) {
                            DetailRow("Contact", "${opportunity.contactName} (${opportunity.contactEmail})")
                        } else {
                            DetailRow("Contact", "Protégé — utilisez la messagerie plateforme")
                        }
                    }
                }
            }

            // Technical documents availability
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Dossier technique & pièces", style = MaterialTheme.typography.titleSmall)
                        DocStatusRow("Dossier technique", opportunity.hasTechnicalDossier)
                        DocStatusRow("Plans", opportunity.hasPlans)
                        DocStatusRow("Cahier spécial des charges", opportunity.hasSpecifications)
                        if (opportunity.documentNames.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            opportunity.documentNames.forEach { name ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        var type by remember { mutableStateOf(ApplicationType.INTEREST) }
        var message by remember { mutableStateOf(aiRfiStreamText) }
        var refs by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Candidature / RFI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ApplicationType.RFI, ApplicationType.INTEREST, ApplicationType.FULL_APPLICATION).forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message professionnel") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = refs,
                        onValueChange = { refs = it },
                        label = { Text("Références / qualifications (optionnel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitApplication(type.name, message.ifBlank { "Manifestation d'intérêt pour ${opportunity.title}" }, refs)
                        showApplyDialog = false
                    }
                ) { Text("Envoyer") }
            },
            dismissButton = { TextButton(onClick = { showApplyDialog = false }) { Text("Annuler") } }
        )
    }

    if (showMessageDialog) {
        var body by remember { mutableStateOf(aiRfiStreamText) }
        AlertDialog(
            onDismissRequest = { showMessageDialog = false },
            title = { Text("Contacter le donneur d'ordre") },
            text = {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Votre message") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (body.isNotBlank()) {
                        onStartMessage(body)
                        showMessageDialog = false
                    }
                }) { Text("Envoyer") }
            },
            dismissButton = { TextButton(onClick = { showMessageDialog = false }) { Text("Annuler") } }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Signaler ce chantier") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motif du signalement") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (reason.trim().length >= 3) {
                        onSubmitReport(reason)
                        showReportDialog = false
                    }
                }) { Text("Signaler") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), modifier = Modifier.weight(0.55f))
    }
}

@Composable
private fun DocStatusRow(label: String, available: Boolean) {
    val sem = ChantierThemeExtras.semantic
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            if (available) Icons.Rounded.CheckCircle else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = if (available) sem.success else sem.textTertiary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$label · ${if (available) "Disponible" else "Non joint"}",
            style = MaterialTheme.typography.bodySmall,
            color = if (available) MaterialTheme.colorScheme.onSurface else sem.textTertiary
        )
    }
}

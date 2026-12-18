package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CrmEntry
import com.example.data.model.CrmStage
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumEyebrow
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

@Composable
fun CrmScreen(
    strings: AppStrings,
    entries: List<CrmEntry>,
    onSaveEntry: (CrmEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var kanbanMode by remember { mutableStateOf(true) }
    var editingEntry by remember { mutableStateOf<CrmEntry?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val openEntries = entries.filter { it.stage !in setOf("LOST", "REJECTED", "EXPIRED") }
    val totalPipeline = openEntries.mapNotNull { it.estimatedAmountEur }.sum()
    val weightedPipeline = openEntries.sumOf { ((it.estimatedAmountEur ?: 0L) * it.probabilityPct) / 100L }

    val kanbanStages = listOf(
        CrmStage.SAVED,
        CrmStage.CONTACT_IDENTIFIED,
        CrmStage.CONTACTED,
        CrmStage.RFI_SENT,
        CrmStage.INVITED_TO_BID,
        CrmStage.QUOTE_IN_PROGRESS,
        CrmStage.QUOTE_SENT,
        CrmStage.NEGOTIATION,
        CrmStage.AWARDED,
        CrmStage.WON,
        CrmStage.LOST,
    )

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(10.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("crm_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Ajouter au CRM")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Summary header
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.crmPipeline, style = MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { kanbanMode = true }) {
                            Icon(
                                Icons.Outlined.ViewKanban,
                                contentDescription = strings.crmKanban,
                                tint = if (kanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { kanbanMode = false }) {
                            Icon(
                                Icons.Outlined.ViewList,
                                contentDescription = strings.crmList,
                                tint = if (!kanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PremiumCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        elevation = if (sem.isDark) 7.dp else 5.dp,
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        PremiumEyebrow(strings.crmTotalPipeline)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            OpportunityScoringEngine.formatCompactEur(totalPipeline),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    PremiumCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        elevation = if (sem.isDark) 7.dp else 5.dp,
                        topColor = MaterialTheme.colorScheme.primaryContainer,
                        bottomColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.58f else 0.85f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        PremiumEyebrow(strings.crmWeighted, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            OpportunityScoringEngine.formatCompactEur(weightedPipeline),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = sem.border.copy(alpha = 0.75f))

            if (entries.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.BusinessCenter,
                        title = "Pipeline CRM vide",
                        body = "Ajoutez une opportunité depuis le Radar ou créez manuellement un suivi commercial.",
                        actionLabel = "Nouveau suivi",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else if (kanbanMode) {
                val kanbanStageNames = remember(kanbanStages) { kanbanStages.map { it.name }.toSet() }
                LazyRow(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(kanbanStages, key = { it.name }) { stage ->
                        val stageItems = entries.filter { entry ->
                            if (stage == CrmStage.SAVED) {
                                entry.stage == stage.name || entry.stage !in kanbanStageNames
                            } else {
                                entry.stage == stage.name
                            }
                        }
                        PremiumCard(
                            modifier = Modifier.width(276.dp),
                            shape = RoundedCornerShape(10.dp),
                            elevation = if (sem.isDark) 6.dp else 4.dp,
                            topColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            bottomColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stage.labelFr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = "${stageItems.size}",
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 64.dp)
                                ) {
                                    items(
                                        items = stageItems,
                                        key = { entry -> entry.id.ifBlank { "${entry.stage}_${entry.title}_${entry.hashCode()}" } }
                                    ) { entry ->
                                        CrmCard(entry = entry, onClick = { editingEntry = entry })
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = entries,
                        key = { entry -> entry.id.ifBlank { "${entry.stage}_${entry.title}_${entry.hashCode()}" } }
                    ) { entry ->
                        CrmCard(entry = entry, onClick = { editingEntry = entry })
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CrmEditDialog(
            initial = CrmEntry(stage = "CONTACT_IDENTIFIED", probabilityPct = 20L),
            isNew = true,
            onDismiss = { showCreateDialog = false },
            onSave = { onSaveEntry(it); showCreateDialog = false },
            onDelete = null,
            onOpenOpp = null,
        )
    }

    editingEntry?.let { current ->
        CrmEditDialog(
            initial = current,
            isNew = false,
            onDismiss = { editingEntry = null },
            onSave = { onSaveEntry(it); editingEntry = null },
            onDelete = { onDeleteEntry(current.id); editingEntry = null },
            onOpenOpp = current.opportunityId.takeIf { it.isNotBlank() }?.let { oppId ->
                { editingEntry = null; onOpenOpportunity(oppId) }
            }
        )
    }
}

@Composable
private fun CrmCard(entry: CrmEntry, onClick: () -> Unit) {
    val sem = ChantierThemeExtras.semantic
    val stage = CrmStage.safe(entry.stage)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, sem.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("crm_card_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (entry.clientName.isNotBlank()) {
                Text(entry.clientName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.estimatedAmountEur?.let { OpportunityScoringEngine.formatCompactEur(it) } ?: "Inconnu",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = "${entry.probabilityPct}%",
                    containerColor = if (stage == CrmStage.WON) sem.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (stage == CrmStage.WON) sem.success else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entry.nextAction.isNotBlank()) {
                Text("→ ${entry.nextAction}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (entry.reminderDateIso.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(13.dp), tint = sem.warning)
                    Text("Rappel: ${entry.reminderDateIso}", style = MaterialTheme.typography.labelSmall, color = sem.warning)
                }
            }
        }
    }
}

@Composable
private fun CrmEditDialog(
    initial: CrmEntry,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (CrmEntry) -> Unit,
    onDelete: (() -> Unit)?,
    onOpenOpp: (() -> Unit)?,
) {
    var title by remember { mutableStateOf(initial.title) }
    var client by remember { mutableStateOf(initial.clientName) }
    var contact by remember { mutableStateOf(initial.contactName) }
    var stage by remember { mutableStateOf(CrmStage.safe(initial.stage)) }
    var amount by remember { mutableStateOf(initial.estimatedAmountEur?.toString().orEmpty()) }
    var prob by remember { mutableStateOf(initial.probabilityPct.toString()) }
    var nextAction by remember { mutableStateOf(initial.nextAction) }
    var reminder by remember { mutableStateOf(initial.reminderDateIso) }
    var lossReason by remember { mutableStateOf(initial.lossReason) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "Nouvelle opportunité CRM" else "Fiche de suivi CRM", modifier = Modifier.weight(1f))
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = ChantierThemeExtras.semantic.danger)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Intitulé *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = client, onValueChange = { client = it }, label = { Text("Donneur d'ordre / Client") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact principal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Statut commercial", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CrmStage.entries.forEach { s ->
                        FilterChip(
                            selected = stage == s,
                            onClick = { stage = s; prob = s.defaultProb.toString() },
                            label = { Text(s.labelFr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter(Char::isDigit) },
                        label = { Text("Montant EUR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prob,
                        onValueChange = { prob = it.filter(Char::isDigit).take(3) },
                        label = { Text("Prob. %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(value = nextAction, onValueChange = { nextAction = it }, label = { Text("Prochaine action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reminder, onValueChange = { reminder = it }, label = { Text("Rappel (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (stage == CrmStage.LOST || stage == CrmStage.REJECTED) {
                    OutlinedTextField(value = lossReason, onValueChange = { lossReason = it }, label = { Text("Motif de perte") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                if (initial.activityLog.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Historique", style = MaterialTheme.typography.labelLarge)
                    initial.activityLog.takeLast(5).forEach { log ->
                        Text("• $log", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (onOpenOpp != null) {
                    TextButton(onClick = onOpenOpp) { Text("Ouvrir la fiche chantier") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val updatedLog = if (!isNew && stage.name != initial.stage) {
                            initial.activityLog + "Statut -> ${stage.labelFr}"
                        } else initial.activityLog
                        onSave(
                            initial.copy(
                                title = title.trim(),
                                clientName = client.trim(),
                                contactName = contact.trim(),
                                stage = stage.name,
                                estimatedAmountEur = amount.toLongOrNull(),
                                probabilityPct = (prob.toLongOrNull() ?: stage.defaultProb.toLong()).coerceIn(0, 100),
                                nextAction = nextAction.trim(),
                                reminderDateIso = reminder.trim(),
                                lossReason = lossReason.trim(),
                                notes = notes.trim(),
                                activityLog = updatedLog,
                            )
                        )
                    }
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

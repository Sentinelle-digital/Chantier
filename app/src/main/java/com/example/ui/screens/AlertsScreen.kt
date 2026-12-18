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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertFrequency
import com.example.data.model.AlertItem
import com.example.data.model.CatalogData
import com.example.data.model.SavedSearch
import com.example.i18n.AppStrings
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PremiumCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

@Composable
fun AlertsScreen(
    strings: AppStrings,
    alerts: List<AlertItem>,
    savedSearches: List<SavedSearch>,
    onMarkRead: (String, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onRunAlertCheck: () -> Unit,
    onSaveSearch: (SavedSearch) -> Unit,
    onDeleteSearch: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    var tabIndex by remember { mutableIntStateOf(0) }
    var showCreateSearch by remember { mutableStateOf(false) }
    val unreadCount = alerts.count { !it.read }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (tabIndex == 1) {
                FloatingActionButton(
                    onClick = { showCreateSearch = true },
                    shape = RoundedCornerShape(10.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_saved_search_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = strings.newSavedSearch)
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("${strings.alertsTab} ($unreadCount)") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("${strings.savedSearchesTab} (${savedSearches.size})") }
                )
            }

            if (tabIndex == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunAlertCheck,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("run_alert_check_btn")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.runRadarCheck, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onMarkAllRead,
                        enabled = unreadCount > 0,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("mark_all_read_btn")
                    ) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.markAllRead, maxLines = 1)
                    }
                }
                HorizontalDivider(color = sem.border)

                if (alerts.isEmpty()) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.NotificationsNone,
                            title = "Aucune alerte générée",
                            body = "Créez une recherche sauvegardée puis lancez « Vérifier » pour détecter automatiquement les nouveaux chantiers sans doublons.",
                            actionLabel = strings.newSavedSearch,
                            onAction = { tabIndex = 1; showCreateSearch = true }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(alerts.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { alert ->
                            PremiumCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                elevation = if (sem.isDark) 6.dp else 4.dp,
                                topColor = if (alert.read) null else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                bottomColor = if (alert.read) null else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                                borderColor = if (alert.read) null else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                onClick = {
                                    if (!alert.read) onMarkRead(alert.id, true)
                                    if (alert.opportunityId.isNotBlank()) onOpenOpportunity(alert.opportunityId)
                                },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!alert.read) {
                                        Icon(
                                            Icons.Rounded.FiberManualRecord,
                                            contentDescription = "Non lu",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 4.dp).size(10.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (alert.read) FontWeight.Medium else FontWeight.Bold)
                                        Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { onMarkRead(alert.id, !alert.read) }) {
                                        Text(if (alert.read) "Non lu" else "Lu", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (savedSearches.isEmpty()) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.BookmarkAdded,
                            title = "Aucune recherche sauvegardée",
                            body = "Configurez vos critères (région, lot, budget min., score IA, fréquence) pour recevoir des alertes dédupliquées.",
                            actionLabel = strings.newSavedSearch,
                            onAction = { showCreateSearch = true }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(savedSearches, key = { it.id }) { s ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, sem.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(s.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = s.active, onCheckedChange = { onSaveSearch(s.copy(active = it)) })
                                        IconButton(onClick = { onDeleteSearch(s.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = sem.danger)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        StatusPill(AlertFrequency.safe(s.frequency).labelFr, sem.infoContainer, sem.info)
                                        if (s.region.isNotBlank()) StatusPill(s.region, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (s.categories.isNotEmpty()) StatusPill(s.categories.joinToString(), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (s.minScore > 0) StatusPill("Score ≥ ${s.minScore}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                    }
                                    if (s.query.isNotBlank()) {
                                        Text("Mot-clé : « ${s.query} »", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSearch) {
        var name by remember { mutableStateOf("") }
        var query by remember { mutableStateOf("") }
        var region by remember { mutableStateOf("Bruxelles-Capitale") }
        var category by remember { mutableStateOf("") }
        var minScore by remember { mutableStateOf("65") }
        var freq by remember { mutableStateOf(AlertFrequency.DAILY) }

        AlertDialog(
            onDismissRequest = { showCreateSearch = false },
            title = { Text(strings.newSavedSearch) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom de la veille *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Mot-clé (optionnel)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Région", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = region.isBlank(), onClick = { region = "" }, label = { Text("Toutes") })
                        CatalogData.allBelgianRegions.take(6).forEach { r ->
                            FilterChip(selected = region == r, onClick = { region = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = category.isBlank(), onClick = { category = "" }, label = { Text("Toutes") })
                        CatalogData.categoryHierarchy.keys.forEach { g ->
                            FilterChip(selected = category == g, onClick = { category = g }, label = { Text(g, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = minScore,
                        onValueChange = { minScore = it.filter(Char::isDigit).take(3) },
                        label = { Text("Score IA minimum (0-100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Fréquence d'alerte", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AlertFrequency.entries.forEach { f ->
                            FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.labelFr, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveSearch(
                            SavedSearch(
                                name = name.trim(),
                                query = query.trim(),
                                country = "Belgique",
                                region = region,
                                categories = if (category.isNotBlank()) listOf(category) else emptyList(),
                                minScore = (minScore.toLongOrNull() ?: 0L).coerceIn(0, 100),
                                frequency = freq.name,
                                active = true,
                            )
                        )
                        showCreateSearch = false
                    }
                }) { Text("Sauvegarder") }
            },
            dismissButton = { TextButton(onClick = { showCreateSearch = false }) { Text("Annuler") } }
        )
    }
}

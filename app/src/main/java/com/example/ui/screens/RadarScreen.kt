package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetTier
import com.example.data.model.CatalogData
import com.example.data.model.Opportunity
import com.example.data.model.QuickFilter
import com.example.data.model.RadarFilterState
import com.example.data.model.RadarSort
import com.example.data.model.SavedOpportunity
import com.example.data.model.ScoreBreakdown
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.OpportunityCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScoreBadge
import com.example.ui.theme.ChantierThemeExtras

private enum class RadarViewMode { CARDS, TABLE, ZONES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(
    strings: AppStrings,
    items: List<Pair<Opportunity, ScoreBreakdown>>,
    filter: RadarFilterState,
    savedOpportunities: List<SavedOpportunity>,
    onUpdateFilter: ((RadarFilterState) -> RadarFilterState) -> Unit,
    onResetFilter: () -> Unit,
    onOpenOpportunity: (String) -> Unit,
    onToggleSave: (Opportunity, Boolean) -> Unit,
    onLoadDemoCatalog: () -> Unit,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(RadarViewMode.CARDS) }
    val savedIds = savedOpportunities.map { it.opportunityId }.toSet()
    val sem = ChantierThemeExtras.semantic

    Column(modifier = Modifier.fillMaxSize()) {
        // Search & controls header — subtle satin gradient with bottom hairline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(sem.surfaceTop, sem.surfaceBottom)))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                    placeholder = { Text(strings.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotBlank()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("radar_search_input")
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (filter.region.isNotBlank() || filter.categoryGroup.isNotBlank() || filter.contractType.isNotBlank() || filter.verifiedOnly) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.75.dp, sem.border),
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(4.dp, RoundedCornerShape(8.dp), ambientColor = sem.shadowAmbient, spotColor = sem.shadowSpot)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showFilterSheet = true }
                        .testTag("radar_filter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = strings.advancedFilters,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quick filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickLabels = listOf(
                    QuickFilter.ALL to strings.filterAll,
                    QuickFilter.NEW to strings.filterNew,
                    QuickFilter.BIG_BUDGET to strings.filterBigBudgets,
                    QuickFilter.MY_REGION to strings.filterMyRegion,
                    QuickFilter.STARTING_SOON to strings.filterStartingSoon,
                    QuickFilter.MY_TRADES to strings.filterMyTrades,
                    QuickFilter.COMPLETE_DOSSIER to strings.filterCompleteDossier,
                    QuickFilter.OPEN to strings.filterOpen,
                    QuickFilter.VERIFIED to strings.filterVerified,
                )
                quickLabels.forEach { (qf, label) ->
                    FilterChip(
                        selected = filter.quickFilter == qf,
                        onClick = { onUpdateFilter { it.copy(quickFilter = qf) } },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("quick_filter_${qf.name.lowercase()}")
                    )
                }
            }

            // Price / Budget tier chips (all budgets + unknown)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BudgetTier.entries.forEach { tier ->
                    FilterChip(
                        selected = filter.budgetTier == tier,
                        onClick = { onUpdateFilter { it.copy(budgetTier = tier) } },
                        label = { Text(tier.labelFr, maxLines = 1) },
                        modifier = Modifier.testTag("budget_tier_${tier.name.lowercase()}")
                    )
                }
            }

            // Count + Sort + View switcher row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${items.size} opportunité(s) · Tri: ${filter.sortOption.labelFr}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val values = RadarSort.entries
                            val next = values[(values.indexOf(filter.sortOption) + 1) % values.size]
                            onUpdateFilter { it.copy(sortOption = next) }
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onLoadDemoCatalog, modifier = Modifier.testTag("radar_refresh_live_btn")) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Actualiser marchés BE",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewMode = RadarViewMode.CARDS }) {
                        Icon(
                            Icons.Outlined.ViewAgenda,
                            contentDescription = "Cartes",
                            tint = if (viewMode == RadarViewMode.CARDS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewMode = RadarViewMode.TABLE }) {
                        Icon(
                            Icons.Outlined.TableRows,
                            contentDescription = "Tableau",
                            tint = if (viewMode == RadarViewMode.TABLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewMode = RadarViewMode.ZONES }) {
                        Icon(
                            Icons.Outlined.Map,
                            contentDescription = "Zones",
                            tint = if (viewMode == RadarViewMode.ZONES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = sem.border.copy(alpha = 0.75f))

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                EmptyStatePanel(
                    icon = Icons.Outlined.Radar,
                    title = "Aucun chantier pour ces filtres",
                    body = "Modifiez vos critères ou actualisez les marchés publics officiels belges en direct (TED / e-Procurement).",
                    actionLabel = "Actualiser (Belgique live)",
                    onAction = onLoadDemoCatalog
                )
            }
        } else when (viewMode) {
            RadarViewMode.CARDS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items, key = { it.first.id }) { (opp, breakdown) ->
                        OpportunityCard(
                            opportunity = opp,
                            scoreBreakdown = breakdown,
                            isSaved = opp.id in savedIds,
                            strings = strings,
                            onOpen = { onOpenOpportunity(opp.id) },
                            onToggleSave = { onToggleSave(opp, opp.id in savedIds) }
                        )
                    }
                }
            }
            RadarViewMode.TABLE -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(items, key = { it.first.id }) { (opp, score) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOpportunity(opp.id) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ScoreBadge(score = score.totalScore)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opp.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${opp.city} · ${opp.categoryGroup} · ${opp.deadlineIso.ifBlank { "Échéance inconnue" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = opp.lotBudgetEur?.let { OpportunityScoringEngine.formatCompactEur(it) } ?: "Inconnu",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (opp.lotBudgetEur != null) MaterialTheme.colorScheme.primary else sem.textTertiary
                                )
                            }
                        }
                        HorizontalDivider(color = sem.border.copy(alpha = 0.6f))
                    }
                }
            }
            RadarViewMode.ZONES -> {
                val byRegion = items.groupBy { it.first.region }.entries.sortedByDescending { it.value.size }
                val maxCount = byRegion.maxOfOrNull { it.value.size }?.coerceAtLeast(1) ?: 1
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(byRegion, key = { it.key }) { (region, entries) ->
                        val knownLots = entries.mapNotNull { it.first.lotBudgetEur }
                        PremiumCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            elevation = if (sem.isDark) 7.dp else 5.dp,
                            onClick = {
                                onUpdateFilter { it.copy(region = region) }
                                viewMode = RadarViewMode.CARDS
                            },
                            contentPadding = PaddingValues(15.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(region, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${entries.size} chantier(s)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { entries.size.toFloat() / maxCount },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                )
                                Text(
                                    text = if (knownLots.isNotEmpty()) {
                                        "Volume lots connus : ${OpportunityScoringEngine.formatEur(knownLots.sum())} (${knownLots.size}/${entries.size} chiffrés)"
                                    } else "Aucun budget de lot communiqué dans cette zone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.advancedFilters, style = MaterialTheme.typography.headlineSmall)

                // Country
                Text("Pays", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter.country.isBlank(), onClick = { onUpdateFilter { it.copy(country = "", region = "") } }, label = { Text("Tous") })
                    CatalogData.countries.forEach { country ->
                        FilterChip(
                            selected = filter.country == country,
                            onClick = { onUpdateFilter { it.copy(country = country, region = "") } },
                            label = { Text(country) }
                        )
                    }
                }

                // Region
                Text("Région / Province", style = MaterialTheme.typography.labelLarge)
                val regions = CatalogData.regionsByCountry[filter.country.ifBlank { "Belgique" }].orEmpty()
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter.region.isBlank(), onClick = { onUpdateFilter { it.copy(region = "") } }, label = { Text("Toutes") })
                    regions.forEach { region ->
                        FilterChip(
                            selected = filter.region == region,
                            onClick = { onUpdateFilter { it.copy(region = region) } },
                            label = { Text(region) }
                        )
                    }
                }

                // Radius km
                Text("Rayon géographique indicatif : ${filter.radiusKm} km", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = filter.radiusKm.toFloat(),
                    onValueChange = { v -> onUpdateFilter { it.copy(radiusKm = v.toInt()) } },
                    valueRange = 15f..300f,
                )

                // Category group
                Text("Catégorie de travaux", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter.categoryGroup.isBlank(), onClick = { onUpdateFilter { it.copy(categoryGroup = "") } }, label = { Text("Toutes") })
                    CatalogData.categoryHierarchy.keys.forEach { group ->
                        FilterChip(
                            selected = filter.categoryGroup == group,
                            onClick = { onUpdateFilter { it.copy(categoryGroup = group) } },
                            label = { Text(group) }
                        )
                    }
                }

                // Contract type
                Text("Type de contrat", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter.contractType.isBlank(), onClick = { onUpdateFilter { it.copy(contractType = "") } }, label = { Text("Tous") })
                    FilterChip(selected = filter.contractType == "PUBLIC", onClick = { onUpdateFilter { it.copy(contractType = "PUBLIC") } }, label = { Text("Public") })
                    FilterChip(selected = filter.contractType == "PRIVATE", onClick = { onUpdateFilter { it.copy(contractType = "PRIVATE") } }, label = { Text("Privé") })
                }

                // Checkboxes
                Column {
                    CheckRow("Dossier technique disponible", filter.requireTechnicalDossier) { c -> onUpdateFilter { it.copy(requireTechnicalDossier = c) } }
                    CheckRow("Plans disponibles", filter.requirePlans) { c -> onUpdateFilter { it.copy(requirePlans = c) } }
                    CheckRow("Cahier des charges (CSC) disponible", filter.requireSpecs) { c -> onUpdateFilter { it.copy(requireSpecs = c) } }
                    CheckRow("Entreprises vérifiées uniquement", filter.verifiedOnly) { c -> onUpdateFilter { it.copy(verifiedOnly = c) } }
                    CheckRow("Masquer les fiches DÉMO", filter.hideDemo) { c -> onUpdateFilter { it.copy(hideDemo = c) } }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                    OutlinedButton(
                        onClick = { onResetFilter(); showFilterSheet = false },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(strings.resetFilters) }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(strings.applyFilters) }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

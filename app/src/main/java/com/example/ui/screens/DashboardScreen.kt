package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AlertItem
import com.example.data.model.CompanyProfile
import com.example.data.model.CrmEntry
import com.example.data.model.Opportunity
import com.example.data.model.QuickFilter
import com.example.data.model.SavedOpportunity
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBanner
import com.example.ui.components.KpiTile
import com.example.ui.components.OpportunityCard
import com.example.ui.components.ScoreBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

@Composable
fun DashboardScreen(
    strings: AppStrings,
    company: CompanyProfile?,
    opportunitiesState: UiState<List<Opportunity>>,
    savedOpportunities: List<SavedOpportunity>,
    alerts: List<AlertItem>,
    crmEntries: List<CrmEntry>,
    busy: Boolean,
    onOpenOpportunity: (String) -> Unit,
    onToggleSave: (Opportunity, Boolean) -> Unit,
    onJumpToRadarFilter: (QuickFilter) -> Unit,
    onOpenPublish: () -> Unit,
    onOpenAiScanner: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenCrm: () -> Unit,
    onOpenCompany: () -> Unit,
    onLoadDemoCatalog: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val opps = (opportunitiesState as? UiState.Success)?.data.orEmpty()
    val savedIds = savedOpportunities.map { it.opportunityId }.toSet()

    val scored = opps.map { it to OpportunityScoringEngine.score(it, company) }
        .sortedByDescending { it.second.totalScore }

    val myRegionCount = opps.count { opp ->
        val regions = company?.serviceRegions.orEmpty().ifEmpty { listOfNotNull(company?.region) }
        regions.any { it.equals(opp.region, ignoreCase = true) }
    }
    val myTradesCount = opps.count { opp ->
        val specs = company?.specialties.orEmpty()
        specs.isNotEmpty() && opp.lots.any { lot ->
            specs.any { s -> lot.contains(s, ignoreCase = true) || s.contains(lot, ignoreCase = true) }
        }
    }
    val unreadAlerts = alerts.count { !it.read }
    val activeQuotes = crmEntries.count { it.stage in setOf("QUOTE_IN_PROGRESS", "QUOTE_SENT", "INVITED_TO_BID") }
    val urgentList = scored.filter { it.first.urgency == "CRITICAL" || it.first.urgency == "HIGH" || !it.first.hasSpecifications }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_radar_1797623059698),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color(0xFF111418).copy(alpha = 0.94f),
                                0.62f to Color(0xFF111418).copy(alpha = 0.78f),
                                1f to Color(0xFF111418).copy(alpha = 0.25f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = company?.tradeName?.ifBlank { strings.dashboardGreeting } ?: strings.dashboardGreeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF5F7FA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.dashboardHeroSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA4AFBC),
                            maxLines = 2,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenPublish,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp).testTag("dashboard_publish_btn")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publier")
                        }
                        FilledTonalButton(
                            onClick = onOpenAiScanner,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp).testTag("dashboard_ai_scan_btn")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan IA")
                        }
                    }
                }
            }
        }

        // Onboarding reminder if company profile missing
        if (company == null || company.specialties.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenCompany)
                        .testTag("complete_profile_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Affinez le scoring IA de vos chantiers",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Renseignez vos spécialités et zones d'intervention (Belgique/EU).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (2 rows x 3 cols)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile(
                        title = strings.kpiAvailable,
                        value = "${opps.size}",
                        icon = Icons.Outlined.Radar,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onJumpToRadarFilter(QuickFilter.ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = strings.kpiNewWeek,
                        value = "${opps.count { it.status == "OPEN" }}",
                        icon = Icons.Outlined.TrendingUp,
                        accent = sem.success,
                        onClick = { onJumpToRadarFilter(QuickFilter.NEW) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = strings.kpiMyRegion,
                        value = "$myRegionCount",
                        icon = Icons.Outlined.LocationOn,
                        accent = sem.info,
                        onClick = { onJumpToRadarFilter(QuickFilter.MY_REGION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile(
                        title = strings.kpiMyTrades,
                        value = "$myTradesCount",
                        icon = Icons.Outlined.WorkOutline,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onJumpToRadarFilter(QuickFilter.MY_TRADES) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = strings.kpiUnreadAlerts,
                        value = "$unreadAlerts",
                        icon = Icons.Outlined.NotificationsActive,
                        accent = if (unreadAlerts > 0) sem.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenAlerts,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = strings.kpiQuotesInProgress,
                        value = "$activeQuotes",
                        icon = Icons.Outlined.BusinessCenter,
                        accent = sem.warning,
                        onClick = onOpenCrm,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Loading / Error / Empty states
        when (opportunitiesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                InfoBanner(opportunitiesState.message, isWarning = true)
            }
            else -> {
                if (opps.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Science,
                            title = "Votre Radar est prêt",
                            body = strings.demoCatalogNotice,
                            actionLabel = if (busy) "Chargement..." else strings.loadDemoCatalog,
                            onAction = { if (!busy) onLoadDemoCatalog() }
                        )
                    }
                } else {
                    if (opps.any { it.demoRecord }) {
                        item {
                            InfoBanner(strings.demoCatalogNotice, isWarning = true)
                        }
                    }

                    // Urgent strip: À ne pas manquer
                    if (urgentList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.sectionDontMiss,
                                actionLabel = "Voir tout",
                                onAction = { onJumpToRadarFilter(QuickFilter.STARTING_SOON) }
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(urgentList, key = { "urgent_${it.first.id}" }) { (opp, score) ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (opp.urgency == "CRITICAL") sem.danger.copy(alpha = 0.5f) else sem.border
                                        ),
                                        modifier = Modifier
                                            .width(248.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenOpportunity(opp.id) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill(
                                                    text = when {
                                                        opp.urgency == "CRITICAL" -> "ÉCHÉANCE PROCHE"
                                                        opp.urgency == "HIGH" -> "DÉMARRAGE RAPIDE"
                                                        else -> "DOSSIER INCOMPLET"
                                                    },
                                                    containerColor = if (opp.urgency == "CRITICAL") sem.dangerContainer else sem.warningContainer,
                                                    contentColor = if (opp.urgency == "CRITICAL") sem.danger else sem.warning,
                                                    icon = Icons.Rounded.WarningAmber
                                                )
                                                ScoreBadge(score = score.totalScore)
                                            }
                                            Text(
                                                text = opp.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${opp.city} · Lot: ${opp.lotBudgetEur?.let { OpportunityScoringEngine.formatCompactEur(it) } ?: strings.budgetUnknown}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recommended opportunities
                    item {
                        SectionHeader(
                            title = strings.sectionRecommended,
                            actionLabel = "Radar",
                            onAction = { onJumpToRadarFilter(QuickFilter.ALL) }
                        )
                    }
                    items(scored.take(5), key = { it.first.id }) { (opp, breakdown) ->
                        OpportunityCard(
                            opportunity = opp,
                            scoreBreakdown = breakdown,
                            isSaved = opp.id in savedIds,
                            strings = strings,
                            onOpen = { onOpenOpportunity(opp.id) },
                            onToggleSave = { onToggleSave(opp, opp.id in savedIds) }
                        )
                    }

                    item {
                        Text(
                            text = strings.aiScoreDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = sem.textTertiary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

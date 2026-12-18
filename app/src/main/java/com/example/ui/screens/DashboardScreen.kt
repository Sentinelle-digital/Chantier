package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.PremiumAccentButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumEyebrow
import com.example.ui.components.PremiumSubtleButton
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
    onOpenBelgianActors: () -> Unit = {},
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Executive Hero Panel — low-radius, layered shadow, refined obsidian gradient scrim
        item {
            val heroShape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp)
                    .shadow(
                        elevation = if (sem.isDark) 14.dp else 10.dp,
                        shape = heroShape,
                        clip = false,
                        ambientColor = sem.shadowAmbient,
                        spotColor = sem.shadowSpot
                    )
                    .clip(heroShape)
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))
                        ),
                        shape = heroShape
                    )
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
                            Brush.linearGradient(
                                0f to Color(0xFF0A0D12).copy(alpha = 0.96f),
                                0.58f to Color(0xFF101620).copy(alpha = 0.84f),
                                1f to Color(0xFF0D1219).copy(alpha = 0.36f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            PremiumEyebrow(
                                text = "BELGIQUE · CHANTIER RADAR PRO",
                                color = Color(0xFFD6DCE5).copy(alpha = 0.82f)
                            )
                        }
                        Text(
                            text = company?.tradeName?.ifBlank { strings.dashboardGreeting } ?: strings.dashboardGreeting,
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp, lineHeight = 30.sp),
                            color = Color(0xFFF5F7FA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.dashboardHeroSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB3BCC8),
                            maxLines = 2,
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PremiumAccentButton(
                            onClick = onOpenPublish,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("dashboard_publish_btn")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Publier", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        }
                        PremiumSubtleButton(
                            onClick = onOpenAiScanner,
                            modifier = Modifier.testTag("dashboard_ai_scan_btn")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Scan IA", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        PremiumSubtleButton(
                            onClick = onOpenBelgianActors,
                            modifier = Modifier.testTag("dashboard_actors_btn")
                        ) {
                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("EG BE", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Onboarding reminder if company profile missing
        if (company == null || company.specialties.isEmpty()) {
            item {
                PremiumCard(
                    modifier = Modifier.fillMaxWidth().testTag("complete_profile_banner"),
                    shape = RoundedCornerShape(10.dp),
                    elevation = if (sem.isDark) 7.dp else 4.dp,
                    topColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.92f else 1f),
                    bottomColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.55f else 0.78f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                    onClick = onOpenCompany,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Affinez le scoring de vos chantiers",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Renseignez vos spécialités et zones (Belgique / EU).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Executive KPI Grid (2 rows x 3 cols)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PremiumEyebrow("Indicateurs clés")
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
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
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            }
            is UiState.Error -> item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoBanner(opportunitiesState.message, isWarning = true)
                    PremiumAccentButton(
                        onClick = onLoadDemoCatalog,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().testTag("retry_live_be_btn")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (busy) "Actualisation..." else "Réessayer (marchés officiels BE)")
                    }
                }
            }
            else -> {
                if (opps.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Public,
                            title = "Chargement des chantiers réels (Belgique)",
                            body = "Récupération en direct des marchés publics belges (CPV 45* — TED Europa & e-Procurement).",
                            actionLabel = if (busy) "Actualisation..." else "Actualiser les chantiers BE",
                            onAction = { if (!busy) onLoadDemoCatalog() }
                        )
                    }
                } else {
                    val liveCount = opps.count { it.sourceConfidence == "OFFICIAL_PORTAL" && !it.demoRecord }
                    if (liveCount > 0) {
                        item {
                            PremiumCard(
                                shape = RoundedCornerShape(10.dp),
                                elevation = if (sem.isDark) 6.dp else 4.dp,
                                topColor = sem.infoContainer,
                                bottomColor = sem.infoContainer.copy(alpha = if (sem.isDark) 0.65f else 0.9f),
                                borderColor = sem.info.copy(alpha = 0.34f),
                                contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Public, contentDescription = null, tint = sem.info, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        PremiumEyebrow("Flux officiel actif", color = sem.info.copy(alpha = 0.85f))
                                        Text(
                                            text = "$liveCount marchés publics réels BE",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { if (!busy) onLoadDemoCatalog() },
                                        enabled = !busy,
                                        modifier = Modifier.testTag("refresh_live_be_btn")
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = "Actualiser", tint = sem.info, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (opps.any { it.demoRecord }) {
                        item {
                            InfoBanner(strings.demoCatalogNotice, isWarning = true)
                        }
                    }

                    // Urgent strip: À ne pas manquer
                    if (urgentList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                eyebrow = "Priorité",
                                title = strings.sectionDontMiss,
                                actionLabel = "Voir tout",
                                onAction = { onJumpToRadarFilter(QuickFilter.STARTING_SOON) }
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(end = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(urgentList, key = { "urgent_${it.first.id}" }) { (opp, score) ->
                                    PremiumCard(
                                        modifier = Modifier.width(256.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        elevation = if (sem.isDark) 8.dp else 5.dp,
                                        borderColor = if (opp.urgency == "CRITICAL") sem.danger.copy(alpha = 0.52f) else null,
                                        onClick = { onOpenOpportunity(opp.id) },
                                        contentPadding = PaddingValues(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                text = when {
                                                    opp.urgency == "CRITICAL" -> "ÉCHÉANCE"
                                                    opp.urgency == "HIGH" -> "RAPIDE"
                                                    else -> "À COMPLÉTER"
                                                },
                                                containerColor = if (opp.urgency == "CRITICAL") sem.dangerContainer else sem.warningContainer,
                                                contentColor = if (opp.urgency == "CRITICAL") sem.danger else sem.warning,
                                                icon = Icons.Rounded.WarningAmber
                                            )
                                            ScoreBadge(score = score.totalScore)
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = opp.title,
                                            style = MaterialTheme.typography.titleSmall.copy(lineHeight = 18.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "${opp.city} · Lot : ${opp.lotBudgetEur?.let { OpportunityScoringEngine.formatCompactEur(it) } ?: strings.budgetUnknown}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recommended opportunities
                    item {
                        SectionHeader(
                            eyebrow = "Sélection",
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

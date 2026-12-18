package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.AwardedContractor
import com.example.data.model.CatalogData
import com.example.domain.OpportunityScoringEngine
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBanner
import com.example.ui.components.PremiumAccentButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumEyebrow
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

/**
 * Live Belgian directory of general contractors & specialists who recently won
 * public construction tenders (official EU TED contract awards, CPV 45*).
 * Directly answers where to find real bosses / EG likely looking for subcontractors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BelgianActorsScreen(
    state: UiState<List<AwardedContractor>>,
    busy: Boolean,
    onRefresh: () -> Unit,
    onAddToCrm: (AwardedContractor) -> Unit,
    onBack: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("") }

    val all = (state as? UiState.Success)?.data.orEmpty()
    val filtered = remember(all, query, selectedRegion) {
        val q = query.trim().lowercase()
        all.filter { c ->
            val okRegion = selectedRegion.isBlank() || c.region.equals(selectedRegion, ignoreCase = true)
            val okQuery = q.isBlank() ||
                c.companyName.lowercase().contains(q) ||
                c.city.lowercase().contains(q) ||
                c.projectTitle.lowercase().contains(q) ||
                c.categoryGroup.lowercase().contains(q)
            okRegion && okQuery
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
                            Text("Acteurs & EG (Belgique)", style = MaterialTheme.typography.titleMedium)
                            PremiumEyebrow("Adjudicataires récents · TED Officiel")
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("actors_back_btn")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
                        }
                    },
                    actions = {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("actors_refresh_btn")) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Actualiser")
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Entreprise, ville, lot...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("actors_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedRegion.isBlank(),
                        onClick = { selectedRegion = "" },
                        label = { Text("Toute la BE") }
                    )
                    CatalogData.allBelgianRegions.forEach { region ->
                        FilterChip(
                            selected = selectedRegion == region,
                            onClick = { selectedRegion = region },
                            label = { Text(region) }
                        )
                    }
                }
            }
            HorizontalDivider(color = sem.border)

            when (state) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoBanner(state.message, isWarning = true)
                    Button(
                        onClick = onRefresh,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Réessayer") }
                }
                else -> {
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                            EmptyStatePanel(
                                icon = Icons.Outlined.Business,
                                title = "Aucune entreprise trouvée",
                                body = "Essayez une autre région belge ou actualisez les attributions officielles TED.",
                                actionLabel = "Actualiser",
                                onAction = onRefresh
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                InfoBanner(
                                    "${filtered.size} entreprise(s) ayant remporté récemment un marché public belge de travaux. Contactez-les pour proposer vos lots en sous-traitance.",
                                    isWarning = false
                                )
                            }
                            items(filtered, key = { it.id }) { actor ->
                                PremiumCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    elevation = if (sem.isDark) 8.dp else 5.dp,
                                    contentPadding = PaddingValues(15.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = actor.companyName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                                                    Text(
                                                        text = "${actor.city} · ${actor.region}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            StatusPill(
                                                text = actor.categoryGroup,
                                                containerColor = sem.infoContainer,
                                                contentColor = sem.info,
                                                icon = Icons.Outlined.Public
                                            )
                                        }

                                        Text(
                                            text = actor.projectTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Marché attribué : ${OpportunityScoringEngine.formatCompactEur(actor.contractValueEur)}",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (actor.contractValueEur != null) sem.success else sem.textTertiary
                                            )
                                            if (actor.publicationDateIso.isNotBlank()) {
                                                Text(
                                                    text = actor.publicationDateIso,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = sem.textTertiary
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PremiumAccentButton(
                                                onClick = { onAddToCrm(actor) },
                                                modifier = Modifier.weight(1f).testTag("actor_crm_${actor.id}")
                                            ) {
                                                Icon(Icons.Outlined.BusinessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text("CRM", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    val kboUrl = "https://kbopub.economie.fgov.be/kbopub/zoeknaamform.html?lang=fr"
                                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(kboUrl))) }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("actor_kbo_${actor.id}")
                                            ) {
                                                Text("BCE / KBO", maxLines = 1)
                                            }
                                            if (actor.websiteUrl.startsWith("http")) {
                                                OutlinedButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(actor.websiteUrl)))
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.height(48.dp).testTag("actor_web_${actor.id}"),
                                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Language, contentDescription = "Site web", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(actor.officialUrl)))
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.height(48.dp).testTag("actor_ted_${actor.id}"),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Outlined.OpenInNew, contentDescription = "Avis TED", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

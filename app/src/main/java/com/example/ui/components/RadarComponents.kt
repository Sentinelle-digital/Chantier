package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Opportunity
import com.example.data.model.ScoreBreakdown
import com.example.domain.OpportunityScoringEngine
import com.example.i18n.AppStrings
import com.example.ui.theme.ChantierThemeExtras

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.22f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(11.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.35.sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ScoreBadge(score: Int, modifier: Modifier = Modifier) {
    val sem = ChantierThemeExtras.semantic
    val (bg, fg) = when {
        score >= 85 -> sem.successContainer to sem.success
        score >= 70 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        score >= 50 -> sem.warningContainer to sem.warning
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(bg.copy(alpha = 0.95f), bg.copy(alpha = 0.72f))))
            .border(0.75.dp, fg.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                ),
                color = fg
            )
            Text(
                text = "/100",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = fg.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun KpiTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val sem = ChantierThemeExtras.semantic
    PremiumCard(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        elevation = if (sem.isDark) 7.dp else 5.dp,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.10f))))
                    .border(0.5.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.55.sp,
                fontSize = 9.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun OpportunityCard(
    opportunity: Opportunity,
    scoreBreakdown: ScoreBreakdown,
    isSaved: Boolean,
    strings: AppStrings,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sem = ChantierThemeExtras.semantic
    val lotBudgetText = opportunity.lotBudgetEur?.let { OpportunityScoringEngine.formatCompactEur(it) }
        ?: strings.budgetUnknown
    val globalBudgetText = opportunity.totalBudgetEur?.let { OpportunityScoringEngine.formatCompactEur(it) }
        ?: strings.budgetUnknown

    PremiumCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("opportunity_card_${opportunity.id}"),
        shape = RoundedCornerShape(10.dp),
        elevation = if (sem.isDark) 9.dp else 6.dp,
        borderColor = if (opportunity.urgency == "CRITICAL") sem.danger.copy(alpha = 0.5f) else null,
        onClick = onOpen,
        contentPadding = PaddingValues(15.dp),
    ) {
        // Eyebrow row: reference code, status badge, score, bookmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = opportunity.referenceCode,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                color = sem.textTertiary,
                maxLines = 1,
            )
            if (opportunity.demoRecord) {
                StatusPill(
                    text = strings.demoBadge,
                    containerColor = sem.warningContainer,
                    contentColor = sem.warning,
                    icon = Icons.Rounded.Science
                )
            } else if (opportunity.sourceConfidence == "OFFICIAL_PORTAL") {
                StatusPill(
                    text = "OFFICIEL BE",
                    containerColor = sem.infoContainer,
                    contentColor = sem.info,
                    icon = Icons.Outlined.Public
                )
            }
            if (opportunity.verificationStatus == "VERIFIED") {
                StatusPill(
                    text = strings.verifiedBadge,
                    containerColor = sem.successContainer,
                    contentColor = sem.success,
                    icon = Icons.Outlined.Verified
                )
            }
            Spacer(Modifier.weight(1f))
            ScoreBadge(score = scoreBreakdown.totalScore)
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.testTag("save_opp_${opportunity.id}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isSaved) strings.savedOpportunity else strings.saveOpportunity,
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else sem.textTertiary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Primary Title (strong hierarchy focal point)
        Text(
            text = opportunity.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(7.dp))

        // Secondary metadata: City · Region + Deadline
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = sem.textTertiary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${opportunity.city} · ${opportunity.region}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (opportunity.deadlineIso.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = if (opportunity.urgency == "CRITICAL") sem.danger else sem.textTertiary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = opportunity.deadlineIso,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (opportunity.urgency == "CRITICAL") sem.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Recessed satin budget strip (clear financial hierarchy: Lot vs Global)
        val stripBg = if (sem.isDark) Color(0xFF0E131A).copy(alpha = 0.72f) else Color(0xFFF1F4F8)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(stripBg)
                .border(0.5.dp, sem.border.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                .padding(horizontal = 11.dp, vertical = 8.5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PremiumEyebrow(strings.budgetLotLabel)
                Text(
                    text = lotBudgetText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (opportunity.lotBudgetEur != null) MaterialTheme.colorScheme.primary else sem.textTertiary,
                )
            }
            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .height(26.dp)
                    .background(sem.border.copy(alpha = 0.75f))
            )
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PremiumEyebrow(strings.budgetGlobalLabel)
                Text(
                    text = globalBudgetText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Footer: contract type, trades, dossier completeness
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = if (opportunity.contractType == "PUBLIC") "PUBLIC" else "PRIVÉ",
                containerColor = sem.infoContainer,
                contentColor = sem.info,
            )
            opportunity.lots.take(2).forEach { lot ->
                StatusPill(
                    text = lot,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.weight(1f))
            val docsCount = listOf(opportunity.hasTechnicalDossier, opportunity.hasPlans, opportunity.hasSpecifications).count { it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (docsCount == 3) Icons.Rounded.CheckCircle else Icons.Outlined.Description,
                    contentDescription = null,
                    tint = if (docsCount == 3) sem.success else sem.textTertiary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "$docsCount/3",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (docsCount == 3) sem.success else sem.textTertiary
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    eyebrow: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!eyebrow.isNullOrBlank()) {
                PremiumEyebrow(eyebrow)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val sem = ChantierThemeExtras.semantic
    PremiumCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        elevation = if (sem.isDark) 8.dp else 5.dp,
        contentPadding = PaddingValues(26.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                PremiumAccentButton(onClick = onAction) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val sem = ChantierThemeExtras.semantic
    val bgTop = if (isWarning) sem.warningContainer else sem.infoContainer
    val bgBottom = bgTop.copy(alpha = if (sem.isDark) 0.72f else 0.90f)
    val fg = if (isWarning) sem.warning else sem.info
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .border(0.75.dp, fg.copy(alpha = 0.26f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Outlined.Description,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = fg,
        )
    }
}

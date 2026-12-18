package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.data.model.CompanyProfile
import com.example.data.model.UserAccount
import com.example.i18n.AppStrings
import com.example.ui.components.PremiumAccentButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumEyebrow
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceScreen(
    strings: AppStrings,
    account: UserAccount?,
    company: CompanyProfile?,
    userEmail: String?,
    isAdmin: Boolean,
    isGuestMode: Boolean = false,
    darkTheme: Boolean,
    language: AppLanguage,
    publicationsCount: Int,
    messagesCount: Int,
    onToggleTheme: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenCompany: () -> Unit,
    onOpenPublications: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenAiScanner: () -> Unit,
    onOpenBelgianActors: () -> Unit = {},
    onOpenAdmin: () -> Unit,
    onOpenPlans: () -> Unit,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = 2.dp)) {
                PremiumEyebrow("Compte & réglages")
                Text(strings.workspaceTitle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Executive identity card
        item {
            PremiumCard(
                shape = RoundedCornerShape(10.dp),
                elevation = if (sem.isDark) 9.dp else 6.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = company?.tradeName?.ifBlank { account?.displayName ?: "Espace Pro" } ?: (account?.displayName ?: "Espace Pro"),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        StatusPill(
                            text = if (isGuestMode) "LIBRE ACCÈS" else (account?.plan ?: "FREE"),
                            containerColor = if (isGuestMode) sem.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isGuestMode) sem.warning else MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = if (isGuestMode) "Mode local · Connexion Google requise pour la synchro cloud" else userEmail.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                        if (company?.verificationStatus == "VERIFIED") {
                            StatusPill(strings.verifiedBadge, sem.successContainer, sem.success, Icons.Outlined.Verified)
                        } else {
                            StatusPill(company?.verificationStatus ?: "UNVERIFIED", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isAdmin) {
                            StatusPill("ADMIN", sem.infoContainer, sem.info, Icons.Outlined.AdminPanelSettings)
                        }
                    }
                }
            }
        }

        // Apple Settings-style grouped modules list
        item {
            PremiumEyebrow("Outils & modules", modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
            PremiumCard(
                shape = RoundedCornerShape(10.dp),
                elevation = if (sem.isDark) 8.dp else 5.dp,
            ) {
                WorkspaceRow(Icons.Outlined.Business, strings.companyProfile, company?.region ?: "À compléter", onOpenCompany, "ws_company")
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                WorkspaceRow(Icons.Outlined.PostAdd, strings.myPublications, "$publicationsCount", onOpenPublications, "ws_publications")
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                WorkspaceRow(Icons.Outlined.ChatBubbleOutline, strings.applicationsAndMessages, "$messagesCount", onOpenMessages, "ws_messages")
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                WorkspaceRow(Icons.Outlined.AutoAwesome, strings.aiNoticeScanner, "Gemini IA", onOpenAiScanner, "ws_ai_scanner")
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                WorkspaceRow(Icons.Outlined.Public, "Acteurs & EG (Belgique)", "TED live", onOpenBelgianActors, "ws_belgian_actors")
                HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                WorkspaceRow(Icons.Outlined.CreditCard, strings.subscriptionPlans, account?.plan ?: "FREE", onOpenPlans, "ws_plans")
                if (isAdmin) {
                    HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f), modifier = Modifier.padding(start = 48.dp))
                    WorkspaceRow(Icons.Outlined.AdminPanelSettings, strings.adminConsole, "Modération", onOpenAdmin, "ws_admin")
                }
            }
        }

        // Preferences card
        item {
            PremiumEyebrow("Préférences", modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
            PremiumCard(
                shape = RoundedCornerShape(10.dp),
                elevation = if (sem.isDark) 8.dp else 5.dp,
                contentPadding = PaddingValues(15.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            Text(strings.appearanceDark, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = darkTheme, onCheckedChange = onToggleTheme, modifier = Modifier.testTag("theme_switch"))
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = sem.border.copy(alpha = 0.65f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onLanguageChange(lang) },
                                shape = RoundedCornerShape(7.dp),
                                label = { Text("${lang.code} · ${lang.label}", maxLines = 1) },
                                modifier = Modifier.testTag("ws_lang_${lang.code.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            if (isGuestMode) {
                PremiumAccentButton(
                    onClick = onSignIn,
                    modifier = Modifier.fillMaxWidth().testTag("ws_sign_in_btn")
                ) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = strings.authSignInGoogle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                Surface(
                    color = sem.dangerContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.75.dp, sem.danger.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSignOut)
                        .testTag("sign_out_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = sem.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceRow(
    icon: ImageVector,
    title: String,
    badge: String,
    onClick: () -> Unit,
    tag: String,
) {
    val sem = ChantierThemeExtras.semantic
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))))
                .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(badge, style = MaterialTheme.typography.labelSmall, color = sem.textTertiary)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = sem.textTertiary, modifier = Modifier.size(18.dp))
    }
}

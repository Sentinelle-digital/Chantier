package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.data.model.CompanyProfile
import com.example.data.model.UserAccount
import com.example.i18n.AppStrings
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChantierThemeExtras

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
    onOpenAdmin: () -> Unit,
    onOpenPlans: () -> Unit,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, sem.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, sem.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    WorkspaceRow(Icons.Outlined.Business, strings.companyProfile, company?.region ?: "À compléter", onOpenCompany, "ws_company")
                    HorizontalDivider(color = sem.border)
                    WorkspaceRow(Icons.Outlined.PostAdd, strings.myPublications, "$publicationsCount", onOpenPublications, "ws_publications")
                    HorizontalDivider(color = sem.border)
                    WorkspaceRow(Icons.Outlined.ChatBubbleOutline, strings.applicationsAndMessages, "$messagesCount", onOpenMessages, "ws_messages")
                    HorizontalDivider(color = sem.border)
                    WorkspaceRow(Icons.Outlined.AutoAwesome, strings.aiNoticeScanner, "Gemini IA", onOpenAiScanner, "ws_ai_scanner")
                    HorizontalDivider(color = sem.border)
                    WorkspaceRow(Icons.Outlined.CreditCard, strings.subscriptionPlans, account?.plan ?: "FREE", onOpenPlans, "ws_plans")
                    if (isAdmin) {
                        HorizontalDivider(color = sem.border)
                        WorkspaceRow(Icons.Outlined.AdminPanelSettings, strings.adminConsole, "Modération", onOpenAdmin, "ws_admin")
                    }
                }
            }
        }

        // Settings card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, sem.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.appearanceDark, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = darkTheme, onCheckedChange = onToggleTheme, modifier = Modifier.testTag("theme_switch"))
                    }
                    HorizontalDivider(color = sem.border)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text("${lang.code} · ${lang.label}") },
                                modifier = Modifier.testTag("ws_lang_${lang.code.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            if (isGuestMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSignIn)
                        .testTag("ws_sign_in_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.authSignInGoogle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Surface(
                    color = sem.dangerContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.danger.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSignOut)
                        .testTag("sign_out_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

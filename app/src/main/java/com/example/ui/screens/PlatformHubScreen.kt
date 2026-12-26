package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.OwnerConfig
import com.example.ui.components.HudCard
import com.example.ui.components.MetricPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

private data class PlatformModule(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String? = null
)

@Composable
fun PlatformHubScreen(
    isVerifiedOwner: Boolean,
    customAiCount: Int,
    pluginsCount: Int,
    skillsCount: Int,
    sitesCount: Int,
    serversCount: Int,
    onOpenRoute: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val modules = listOf(
        PlatformModule(
            route = "custom_ai",
            title = "Custom AI Creator",
            subtitle = "Build personas with instructions, model tier, skills & plugins.",
            icon = Icons.Filled.Psychology,
            accent = ElminmanCyanAccent,
            badge = "$customAiCount saved"
        ),
        PlatformModule(
            route = "plugins_skills",
            title = "Plugins & Skills Registry",
            subtitle = "Connect reusable AI skills and endpoint plugins (also available inside chat).",
            icon = Icons.Filled.Extension,
            accent = StatusVerified,
            badge = "$skillsCount / $pluginsCount"
        ),
        PlatformModule(
            route = "google_maps",
            title = "Google Maps",
            subtitle = "Place search, directions & saved favorites.",
            icon = Icons.Filled.Language,
            accent = StatusVerified,
            badge = "MAPS"
        ),
        PlatformModule(
            route = "quiz_creator",
            title = "Quiz Creator",
            subtitle = "Generate interactive AI quizzes with explanations & scoring.",
            icon = Icons.Filled.AutoFixHigh,
            accent = ElminmanCyanAccent,
            badge = "QUIZ"
        ),
        PlatformModule(
            route = "elminman_youtube",
            title = "ELMINMAN YouTube",
            subtitle = "Publish videos, photos & ads with AI captions.",
            icon = Icons.Filled.Groups,
            accent = StatusWarning,
            badge = "STUDIO"
        ),
        PlatformModule(
            route = "elminman_gmail",
            title = "ELMINMAN Gmail",
            subtitle = "Inbox, sent, drafts, AI email writer & attachments.",
            icon = Icons.Filled.Cloud,
            accent = StatusInfo,
            badge = "MAIL"
        ),
        PlatformModule(
            route = "elminman_calls",
            title = "Calls & Messaging",
            subtitle = "5/7-digit number, call links, media/docs & live AI voice call.",
            icon = Icons.Filled.Devices,
            accent = StatusVerified,
            badge = "VOICE"
        ),
        PlatformModule(
            route = "api_vault",
            title = "Platforms & API Vault",
            subtitle = "Enter your own API keys, tokens & endpoints (Keystore encrypted).",
            icon = Icons.Filled.VerifiedUser,
            accent = StatusWarning,
            badge = "VAULT"
        ),
        PlatformModule(
            route = "google_hub",
            title = "Google Everything Hub",
            subtitle = "Quick launcher for all Google services & integrations.",
            icon = Icons.Filled.Language,
            accent = StatusInfo,
            badge = "GOOGLE"
        ),
        PlatformModule(
            route = "council",
            title = "Multi-AI Council Synthesizer",
            subtitle = "Run parallel Strategist, Engineer & Risk lenses merged into one answer.",
            icon = Icons.Filled.Groups,
            accent = StatusInfo,
            badge = "LIVE AI"
        ),
        PlatformModule(
            route = "auto_improve",
            title = "Auto-Improve Engine",
            subtitle = "Audit clarity, accuracy & safety; approve upgrades into Skills.",
            icon = Icons.Filled.AutoFixHigh,
            accent = StatusWarning,
            badge = "SCORED"
        ),
        PlatformModule(
            route = "web_vault",
            title = "Web Publishing Vault",
            subtitle = "Save & export HTML builds with *.elminman.ai.studio metadata.",
            icon = Icons.Filled.Language,
            accent = ElminmanCyanAccent,
            badge = "$sitesCount sites"
        ),
        PlatformModule(
            route = "cloud_mcp_kit",
            title = "Cloud, Termux MCP & Continue Links",
            subtitle = "Probe HTTPS servers, copy Termux MCP & Codex kit, generate /continue links.",
            icon = Icons.Filled.Cloud,
            accent = StatusInfo,
            badge = "$serversCount nodes"
        ),
        PlatformModule(
            route = "owner_versions",
            title = "Owner Console & App Versions",
            subtitle = if (isVerifiedOwner) "Verified owner (${OwnerConfig.OWNER_EMAIL}) release controls."
            else "View release history. Editing restricted to verified owner Google account.",
            icon = Icons.Filled.VerifiedUser,
            accent = if (isVerifiedOwner) StatusVerified else StatusWarning,
            badge = if (isVerifiedOwner) "OWNER" else "READ ONLY"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Platform Hub",
            subtitle = "Ecosystem modules, AI Council, MCP & releases",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill("Custom AIs", "$customAiCount", ElminmanCyanAccent, Modifier.weight(1f))
                    MetricPill("Skills", "$skillsCount", StatusVerified, Modifier.weight(1f))
                    MetricPill("Nodes", "$serversCount", StatusInfo, Modifier.weight(1f))
                }
            }

            items(modules, key = { it.route }) { item ->
                HudCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenRoute(item.route) }
                        .testTag("platform_tile_${item.route}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(item.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (item.badge != null) {
                                    TagPill(text = item.badge, color = item.accent)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

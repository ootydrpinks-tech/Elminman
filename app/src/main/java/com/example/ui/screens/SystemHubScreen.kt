package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

private data class SystemHubItem(
    val title: String,
    val description: String,
    val route: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun SystemHubScreen(
    onOpenRoute: (String) -> Unit
) {
    val items = remember {
        listOf(
            SystemHubItem("Google Maps", "Search, directions & saved favorite places", "google_maps", "MAPS", Icons.Outlined.Language, StatusVerified),
            SystemHubItem("Quiz Creator", "Generate & score interactive quizzes with AI", "quiz_creator", "QUIZ", Icons.Outlined.ModelTraining, ElminmanCyanAccent),
            SystemHubItem("ELMINMAN YouTube", "Publish videos, photos & ads with AI captions", "elminman_youtube", "STUDIO", Icons.Outlined.Language, StatusWarning),
            SystemHubItem("ELMINMAN Gmail", "Inbox, sent, drafts, attachments & Gmail handoff", "elminman_gmail", "MAIL", Icons.Outlined.FolderCopy, ElminmanBlueBright),
            SystemHubItem("Calls & Messaging", "5/7-digit number, call links, files & AI voice calls", "elminman_calls", "CALLS", Icons.Outlined.Mic, StatusVerified),
            SystemHubItem("Platforms & API Vault", "Encrypted API keys, tokens & custom models", "api_vault", "KEYS", Icons.Outlined.Shield, StatusWarning),
            SystemHubItem("Google Everything Hub", "Maps, YouTube, Gmail, Drive, Docs & Translate", "google_hub", "GOOGLE", Icons.Outlined.Language, ElminmanCyanAccent),
            SystemHubItem("Platform Hub", "Unified launcher for all ecosystem modules", "platform_hub", "HUB", Icons.Outlined.Tune, ElminmanCyanAccent),
            SystemHubItem("Custom AI Creator", "Build personas with skills, plugins & directives", "custom_ai", "BUILD", Icons.Outlined.ModelTraining, ElminmanCyanAccent),
            SystemHubItem("Multi-AI Council", "Parallel Strategist, Engineer & Risk synthesis", "council", "COUNCIL", Icons.Outlined.Hub, ElminmanBlueBright),
            SystemHubItem("Plugins & Skills", "Toggle & manage modular capabilities", "plugins_skills", "EXTEND", Icons.Outlined.Code, StatusVerified),
            SystemHubItem("Auto-Improve Engine", "Score clarity, accuracy & safety with approval", "auto_improve", "AUDIT", Icons.Outlined.Shield, StatusWarning),
            SystemHubItem("Web Publishing Vault", "HTML preview builds (*.elminman.ai.studio)", "web_vault", "WEB", Icons.Outlined.Language, ElminmanCyanAccent),
            SystemHubItem("Cloud, MCP & Continue", "Server probe, Termux script, Codex & /continue links", "cloud_mcp_kit", "MCP KIT", Icons.Outlined.Hub, StatusVerified),
            SystemHubItem("Owner Versions", "Verified owner release manager", "owner_versions", "OWNER", Icons.Outlined.Settings, StatusWarning),
            SystemHubItem("Models & Providers", "Gemini live, OpenAI/Claude/DeepSeek adapters", "models", "MULTI-AI", Icons.Outlined.ModelTraining, ElminmanCyanAccent),
            SystemHubItem("Integrations & MCP", "MCP server URLs, live probe & Google Maps setup", "integrations", "MCP", Icons.Outlined.Hub, ElminmanBlueBright),
            SystemHubItem("Robotics Workbench", "ESP32, ESP8266, Arduino, Raspberry Pi", "robotics", "HARDWARE", Icons.Outlined.PrecisionManufacturing, StatusVerified),
            SystemHubItem("Coding & Web Lab", "Generate Kotlin, Python, JS, HTML, C++", "coding", "DEV", Icons.Outlined.Code, ElminmanCyanAccent),
            SystemHubItem("Voice & Calls", "SpeechRecognizer, TTS & confirmed dialer", "voice_calls", "VOICE", Icons.Outlined.Mic, StatusWarning),
            SystemHubItem("Browser & Maps Bridge", "Zero-permission Maps, URL & Email intents", "browser_device", "DEVICE", Icons.Outlined.Language, ElminmanBlueBright),
            SystemHubItem("Projects & History", "All autonomous missions & verification reports", "projects", "HISTORY", Icons.Outlined.FolderCopy, StatusVerified),
            SystemHubItem("Security & Audit Logs", "Secret guard, injection shield & append-only log", "security", "ZERO-TRUST", Icons.Outlined.Shield, StatusWarning),
            SystemHubItem("Settings & Account", "Defaults, confirmation gate & Google sign-out", "settings", "CONFIG", Icons.Outlined.Settings, ElminmanCyanAccent),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader("Elminman System Modules", Icons.Outlined.Tune, "OS HUB")
        }
        items(items, key = { it.route }) { item ->
            HudCard(
                modifier = Modifier
                    .clickable { onOpenRoute(item.route) }
                    .testTag("hub_${item.route}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElminmanNavyHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            TagPill(item.badge, item.accent)
                        }
                        Text(
                            item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

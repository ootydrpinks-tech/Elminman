package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AgentDefinition
import com.example.data.model.AgentMode
import com.example.data.model.ConnectorRecord
import com.example.data.model.LifecycleStatus
import com.example.data.model.MemoryRecord
import com.example.data.model.Mission
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavySurface
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

private data class HomeModuleLink(
    val title: String,
    val detail: String,
    val route: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun HomeScreen(
    userEmail: String,
    activeMode: AgentMode,
    agentsState: DataState<List<AgentDefinition>>,
    missionsState: DataState<List<Mission>>,
    memoriesState: DataState<List<MemoryRecord>>,
    connectorsState: DataState<List<ConnectorRecord>>,
    onModeSelected: (AgentMode) -> Unit,
    onLaunchGoal: (String) -> Unit,
    onNavigateRoute: (String) -> Unit,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    onCreateContinueLink: () -> Unit = {}
) {
    var goalInput by remember { mutableStateOf("") }
    var appSearchQuery by remember { mutableStateOf("") }

    val activeAgents = (agentsState as? DataState.Success)?.data?.count { it.enabled } ?: 0
    val totalMissions = (missionsState as? DataState.Success)?.data?.size ?: 0
    val totalMemories = (memoriesState as? DataState.Success)?.data?.size ?: 0
    val activeLinks = (connectorsState as? DataState.Success)?.data?.count {
        it.connectionStatus == LifecycleStatus.CONFIRMED.name || it.connectionStatus == LifecycleStatus.TESTED.name
    } ?: 0
    val latestMission = (missionsState as? DataState.Success)?.data?.firstOrNull()

    val links = remember {
        listOf(
            HomeModuleLink("Google Maps", "Search & directions", "google_maps", Icons.Outlined.Language, StatusVerified),
            HomeModuleLink("Quiz Creator", "AI interactive quizzes", "quiz_creator", Icons.Outlined.AutoAwesome, ElminmanCyanAccent),
            HomeModuleLink("ELMINMAN YouTube", "Videos, photos & ads", "elminman_youtube", Icons.Outlined.RocketLaunch, StatusWarning),
            HomeModuleLink("ELMINMAN Gmail", "Inbox, AI writer & files", "elminman_gmail", Icons.Outlined.FolderCopy, ElminmanBlueBright),
            HomeModuleLink("Calls & Chat", "5/7-digit #, media, AI call", "elminman_calls", Icons.Outlined.Mic, StatusVerified),
            HomeModuleLink("AI Creator", "Build custom AIs", "custom_ai", Icons.Outlined.ModelTraining, ElminmanCyanAccent),
            HomeModuleLink("Plugins & Skills", "Connect capabilities", "plugins_skills", Icons.Outlined.Hub, StatusVerified),
            HomeModuleLink("API & Platforms", "Bring keys & models", "api_vault", Icons.Outlined.Shield, StatusWarning),
            HomeModuleLink("Google Hub", "All Google services", "google_hub", Icons.Outlined.Language, ElminmanBlueBright),
            HomeModuleLink("Platform Hub", "Council & releases", "platform_hub", Icons.Outlined.AutoAwesome, ElminmanCyanAccent),
            HomeModuleLink("Cloud & MCP", "Termux, Codex & Links", "cloud_mcp_kit", Icons.Outlined.Hub, StatusVerified),
            HomeModuleLink("Models", "Multi-AI adapters", "models", Icons.Outlined.ModelTraining, ElminmanCyanAccent),
            HomeModuleLink("Integrations", "MCP & endpoints", "integrations", Icons.Outlined.Hub, ElminmanBlueBright),
            HomeModuleLink("Robotics", "ESP32 & Arduino", "robotics", Icons.Outlined.PrecisionManufacturing, StatusVerified),
            HomeModuleLink("Coding Lab", "Code & web apps", "coding", Icons.Outlined.Code, ElminmanCyanAccent),
            HomeModuleLink("Voice & Calls", "Speech & dialer", "voice_calls", Icons.Outlined.Mic, StatusWarning),
            HomeModuleLink("Projects", "Mission history", "projects", Icons.Outlined.FolderCopy, StatusVerified),
            HomeModuleLink("Security", "Audit & shields", "security", Icons.Outlined.Shield, StatusWarning),
            HomeModuleLink("Settings", "System & account", "settings", Icons.Outlined.Settings, ElminmanCyanAccent),
            HomeModuleLink("Tools", "Autonomous hub", "system", Icons.Outlined.Tune, ElminmanBlueBright),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ElminmanNavySurface)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_elminman_core)
                } else null
                AsyncImage(
                    model = R.drawable.img_elminman_core,
                    contentDescription = "Elminman Neural Command Core",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ElminmanNavyVoid.copy(alpha = 0.94f),
                                    ElminmanNavyVoid.copy(alpha = 0.62f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(StatusVerified)
                        )
                        Text(
                            text = "CORE ACTIVE · ${activeMode.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElminmanCyanAccent
                        )
                    }
                    Column {
                        Text(
                            text = "ELMINMAN OS",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Unified multi-agent intelligence & device bridge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isGuestMode) "ELMINMAN · Always Open (Local)" else userEmail.ifBlank { "Authenticated workspace" },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGuestMode) ElminmanCyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isGuestMode) {
                            TextButton(
                                onClick = onRequestSignIn,
                                modifier = Modifier.testTag("home_guest_sign_in_button")
                            ) {
                                Text(
                                    text = "Sign in",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElminmanCyanAccent
                                )
                            }
                        }
                        TextButton(
                            onClick = onCreateContinueLink,
                            modifier = Modifier.testTag("home_continue_link_button")
                        ) {
                            Text(
                                text = "Continue Link",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusVerified
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = appSearchQuery,
                onValueChange = { appSearchQuery = it },
                placeholder = { Text("Search ELMINMAN modules...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, tint = ElminmanCyanAccent) },
                trailingIcon = {
                    if (appSearchQuery.isNotBlank()) {
                        TextButton(
                            onClick = { appSearchQuery = "" },
                            modifier = Modifier.testTag("home_search_clear_button")
                        ) {
                            Text("Clear", color = ElminmanCyanAccent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElminmanCyanAccent,
                    unfocusedBorderColor = ElminmanNavyOutline,
                    focusedContainerColor = ElminmanNavyVoid,
                    unfocusedContainerColor = ElminmanNavyVoid
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_app_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onNavigateRoute("quiz_creator") },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quick_quiz_creator_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Quiz", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { onNavigateRoute("google_maps") },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElminmanNavyHigh),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quick_google_maps_button")
                ) {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = StatusVerified, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google Maps", maxLines = 1, color = StatusVerified, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill("AGENTS", "$activeAgents", ElminmanCyanAccent, Modifier.weight(1f))
                MetricPill("MISSIONS", "$totalMissions", ElminmanBlueBright, Modifier.weight(1f))
                MetricPill("MEMORY", "$totalMemories", StatusVerified, Modifier.weight(1f))
                MetricPill("LINKS", "$activeLinks", StatusWarning, Modifier.weight(1f))
            }
        }

        item {
            HudCard(borderColor = ElminmanBluePrimary.copy(alpha = 0.65f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader("Start Autonomous Mission", Icons.Outlined.RocketLaunch, "PLAN")
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        placeholder = {
                            Text(
                                "Describe an objective to decompose & delegate...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElminmanCyanAccent,
                            unfocusedBorderColor = ElminmanNavyOutline,
                            focusedContainerColor = ElminmanNavyVoid.copy(alpha = 0.65f),
                            unfocusedContainerColor = ElminmanNavyVoid.copy(alpha = 0.65f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_goal_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = goalInput.trim()
                            if (trimmed.isNotEmpty()) {
                                goalInput = ""
                                onLaunchGoal(trimmed)
                            } else {
                                onNavigateRoute("master_ai")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_launch_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (goalInput.trim().isNotEmpty()) "Plan with Master Agent"
                            else "Open Master AI"
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Operating Mode", Icons.Outlined.Tune, "11 MODES")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AgentMode.entries, key = { it.id }) { mode ->
                        val selected = mode == activeMode
                        FilterChip(
                            selected = selected,
                            onClick = { onModeSelected(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElminmanBluePrimary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ElminmanNavySurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ElminmanNavyOutline,
                                selectedBorderColor = ElminmanCyanAccent
                            ),
                            modifier = Modifier.testTag("mode_chip_${mode.id.lowercase()}")
                        )
                    }
                }
                Text(
                    text = activeMode.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = ElminmanCyanAccent
                )
            }
        }

        if (latestMission != null) {
            item {
                HudCard(modifier = Modifier.clickable { onNavigateRoute("projects") }) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("LATEST MISSION", style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                            StatusBadge(LifecycleStatus.fromRaw(latestMission.status))
                        }
                        Text(
                            latestMission.goal,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (latestMission.summary.isNotBlank()) {
                            Text(
                                latestMission.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Ecosystem Modules", Icons.Outlined.Memory)
        }
        val filteredLinks = if (appSearchQuery.isBlank()) links else links.filter {
            it.title.contains(appSearchQuery.trim(), ignoreCase = true) ||
                it.detail.contains(appSearchQuery.trim(), ignoreCase = true)
        }
        items(filteredLinks.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { link ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElminmanNavySurface,
                        border = BorderStroke(1.dp, ElminmanNavyOutline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateRoute(link.route) }
                            .testTag("module_${link.route}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElminmanNavyHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = link.icon,
                                    contentDescription = link.title,
                                    tint = link.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = link.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = link.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

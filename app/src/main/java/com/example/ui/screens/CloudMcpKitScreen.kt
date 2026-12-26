package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.DeviceBridge
import com.example.data.model.CloudServer
import com.example.data.model.HandoffSession
import com.example.data.model.LifecycleStatus
import com.example.data.model.OwnerConfig
import com.example.data.model.PlatformTemplates
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

@Composable
fun CloudMcpKitScreen(
    serversState: DataState<List<CloudServer>>,
    handoffsState: DataState<List<HandoffSession>>,
    probingServerId: String?,
    activeAgentId: String,
    activeSessionId: String,
    activeSkills: List<String>,
    generatedToken: String?,
    latestHandoff: HandoffSession?,
    onAddServer: (name: String, url: String, envHint: String, notes: String) -> Boolean,
    onProbeServer: (CloudServer, ephemeralToken: String?) -> Unit,
    onDeleteServer: (String) -> Unit,
    onGenerateToken: () -> Unit,
    onClearToken: () -> Unit,
    onCreateContinueLink: (title: String) -> Unit,
    onRestoreCode: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Cloud, MCP & Handoff",
            subtitle = "Server probes, Termux kit, Codex prompt & continue links",
            onBack = onBack
        )

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ElminmanNavyDeep,
            contentColor = ElminmanCyanAccent
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Servers") },
                modifier = Modifier.testTag("tab_cloud_servers")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("MCP & Codex") },
                modifier = Modifier.testTag("tab_mcp_kit")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Continue") },
                modifier = Modifier.testTag("tab_continue_links")
            )
        }

        when (selectedTab) {
            0 -> CloudServersTab(
                serversState = serversState,
                probingServerId = probingServerId,
                onAddServer = onAddServer,
                onProbeServer = onProbeServer,
                onDeleteServer = onDeleteServer
            )
            1 -> TermuxCodexKitTab(
                activeAgentId = activeAgentId,
                activeSessionId = activeSessionId,
                activeSkills = activeSkills,
                generatedToken = generatedToken,
                onGenerateToken = onGenerateToken,
                onClearToken = onClearToken,
                onNotify = onNotify
            )
            2 -> ContinueHandoffTab(
                handoffsState = handoffsState,
                latestHandoff = latestHandoff,
                onCreateContinueLink = onCreateContinueLink,
                onRestoreCode = onRestoreCode,
                onNotify = onNotify
            )
        }
    }
}

@Composable
private fun CloudServersTab(
    serversState: DataState<List<CloudServer>>,
    probingServerId: String?,
    onAddServer: (String, String, String, String) -> Boolean,
    onProbeServer: (CloudServer, String?) -> Unit,
    onDeleteServer: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var probeTarget by remember { mutableStateOf<CloudServer?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudCard(borderColor = StatusInfo.copy(alpha = 0.45f)) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Connect your own persistent cloud server (HTTPS or Cloudflare Tunnel). Passwords & Bearer tokens are NEVER saved to Firestore — supply an ephemeral token only when running a live probe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("add_cloud_server_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Cloud Server")
                    }
                }
            }
        }

        when (serversState) {
            DataState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElminmanCyanAccent)
                }
            }
            is DataState.Error -> item {
                Text(serversState.message, color = StatusError)
            }
            is DataState.Success -> {
                if (serversState.data.isEmpty()) {
                    item {
                        Text(
                            "No cloud servers registered yet. Add your VPS or Termux tunnel URL above.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(serversState.data, key = { it.id }) { srv ->
                        val isProbing = probingServerId == srv.id
                        HudCard {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            srv.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            srv.serverUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElminmanCyanAccent
                                        )
                                    }
                                    StatusBadge(LifecycleStatus.fromRaw(srv.status))
                                    IconButton(onClick = { onDeleteServer(srv.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete server", tint = StatusError)
                                    }
                                }
                                if (srv.authEnvHint.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    TagPill("Env var: ${srv.authEnvHint}", StatusWarning)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    srv.lastProbeMessage.ifBlank { "Not probed yet." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (srv.lastLatencyMs > 0L) {
                                    Text(
                                        "Latency: ${srv.lastLatencyMs} ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusVerified
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { probeTarget = srv },
                                        enabled = !isProbing,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isProbing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Probing...")
                                        } else {
                                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Live Probe")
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

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf(OwnerConfig.DEFAULT_MCP_URL) }
        var envHint by remember { mutableStateOf("ELMINMAN_MCP_TOKEN") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Cloud Server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Server name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("HTTPS Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = envHint,
                        onValueChange = { envHint = it },
                        label = { Text("Auth env var name (NOT password)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { if (onAddServer(name, url, envHint, notes)) showAddDialog = false }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    probeTarget?.let { server ->
        var ephemeralToken by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { probeTarget = null },
            title = { Text("Probe ${server.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optional ephemeral Bearer token for this probe only. It stays in memory and is never persisted.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = ephemeralToken,
                        onValueChange = { ephemeralToken = it },
                        label = { Text("Bearer token (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val token = ephemeralToken.ifBlank { null }
                    probeTarget = null
                    onProbeServer(server, token)
                }) { Text("Run Probe") }
            },
            dismissButton = {
                TextButton(onClick = { probeTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TermuxCodexKitTab(
    activeAgentId: String,
    activeSessionId: String,
    activeSkills: List<String>,
    generatedToken: String?,
    onGenerateToken: () -> Unit,
    onClearToken: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val mcpUrl = OwnerConfig.DEFAULT_MCP_URL
    val termuxScript = remember { PlatformTemplates.buildTermuxMcpScript(8787) }
    val codexPrompt = remember(activeAgentId, activeSessionId, activeSkills) {
        PlatformTemplates.buildCodexPrompt(
            agentId = activeAgentId,
            sessionId = activeSessionId,
            mcpUrl = mcpUrl,
            customAiName = "Elminman Master Agent",
            activeSkills = activeSkills
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Session Credentials & IDs", icon = Icons.Filled.Key)
        }
        item {
            HudCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Agent ID: $activeAgentId", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    Text("Session ID: $activeSessionId", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    Text("Target MCP URL: $mcpUrl", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = ElminmanCyanAccent)
                    Spacer(Modifier.height(6.dp))
                    if (generatedToken != null) {
                        Text(
                            "One-time Token (copy to Termux .env now):",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarning
                        )
                        Text(
                            generatedToken,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = StatusVerified
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onNotify(DeviceBridge.copyToClipboard(context, "MCP Token", generatedToken).message)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Token")
                            }
                            TextButton(onClick = onClearToken) { Text("Clear") }
                        }
                    } else {
                        Button(
                            onClick = onGenerateToken,
                            modifier = Modifier.fillMaxWidth().testTag("generate_mcp_token_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate 256-bit MCP Token")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Codex Handoff Prompt", icon = Icons.Filled.Terminal)
        }
        item {
            HudCard {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        codexPrompt,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onNotify(DeviceBridge.copyToClipboard(context, "Codex Prompt", codexPrompt).message)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Codex Prompt")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Termux MCP Server (Python stdlib)", icon = Icons.Filled.Terminal)
        }
        item {
            HudCard {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        termuxScript.take(900) + "\n... (tap Copy for full script)",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onNotify(DeviceBridge.copyToClipboard(context, "Termux MCP Script", termuxScript).message)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Full Script")
                        }
                        OutlinedButton(
                            onClick = {
                                onNotify(DeviceBridge.shareText(context, "elminman_mcp_server.py", termuxScript).message)
                            }
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueHandoffTab(
    handoffsState: DataState<List<HandoffSession>>,
    latestHandoff: HandoffSession?,
    onCreateContinueLink: (String) -> Unit,
    onRestoreCode: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var titleInput by remember { mutableStateOf("Mobile Handoff") }
    var restoreInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Generate a secure continue link for your signed-in Google account on another phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Session label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onCreateContinueLink(titleInput) },
                        modifier = Modifier.fillMaxWidth().testTag("generate_continue_link_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Continue Link")
                    }

                    if (latestHandoff != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Latest: ${latestHandoff.continueUrl}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = StatusVerified
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onNotify(DeviceBridge.copyToClipboard(context, "Continue Link", latestHandoff.continueUrl).message)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Copy Link") }
                            OutlinedButton(
                                onClick = {
                                    onNotify(DeviceBridge.shareText(context, "Continue on Elminman", latestHandoff.continueUrl).message)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Share") }
                        }
                    }
                }
            }
        }

        item {
            HudCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Restore from Code", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(
                        value = restoreInput,
                        onValueChange = { restoreInput = it.uppercase() },
                        label = { Text("8-character code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("restore_code_input")
                    )
                    Button(
                        onClick = { onRestoreCode(restoreInput) },
                        enabled = restoreInput.trim().length >= 4,
                        modifier = Modifier.fillMaxWidth().testTag("restore_session_button")
                    ) { Text("Restore Session Context") }
                }
            }
        }

        item { SectionHeader(title = "Recent Handoffs") }

        when (handoffsState) {
            DataState.Loading -> item { CircularProgressIndicator(color = ElminmanCyanAccent) }
            is DataState.Error -> item { Text(handoffsState.message, color = StatusError) }
            is DataState.Success -> {
                items(handoffsState.data, key = { it.id }) { h ->
                    HudCard {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(h.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(h.continueUrl, style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                            }
                            TextButton(onClick = { onRestoreCode(h.code) }) { Text("Load") }
                        }
                    }
                }
            }
        }
    }
}

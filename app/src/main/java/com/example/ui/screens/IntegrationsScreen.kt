package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectorRecord
import com.example.data.model.ConnectorType
import com.example.data.model.LifecycleStatus
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusVerified

@Composable
fun IntegrationsScreen(
    onlyAiProviders: Boolean,
    connectorsState: DataState<List<ConnectorRecord>>,
    probingConnectorId: String?,
    onBack: () -> Unit,
    onProbeConnector: (ConnectorRecord) -> Unit,
    onAddConnector: (String, ConnectorType, String, String, String) -> Unit,
    onDeleteConnector: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddDialog by remember { mutableStateOf(false) }

    val allConnectors = (connectorsState as? DataState.Success)?.data.orEmpty()
    val shown = remember(allConnectors, onlyAiProviders) {
        if (onlyAiProviders) {
            allConnectors.filter { it.connectorType == ConnectorType.AI_PROVIDER.name }
        } else {
            allConnectors
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenHeader(
                title = if (onlyAiProviders) "Models & Providers" else "Integrations & MCP",
                subtitle = if (onlyAiProviders) {
                    "Modular multi-AI adapters (no fake connections)"
                } else {
                    "Universal connector registry & real HTTP/MCP probes"
                },
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!onlyAiProviders) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StatusInfoBg,
                            border = BorderStroke(1.dp, ElminmanCyanAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Map, contentDescription = null, tint = ElminmanCyanAccent)
                                    Text("Google Maps & MCP Setup", style = MaterialTheme.typography.titleSmall, color = ElminmanCyanAccent)
                                }
                                Text(
                                    "1. Google Maps search & directions already work immediately with zero API key via the Browser & Maps Bridge.\n2. To use a Google Maps MCP server, add its https:// MCP URL with the + button below and run Probe.\n3. For programmatic Maps API calls, create a restricted Maps API key in Google Cloud Console and keep it behind your backend proxy (never paste keys into ordinary memory).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StatusInfoBg,
                            border = BorderStroke(1.dp, ElminmanCyanAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Google Gemini runs live via Firebase AI Logic (App Check, no API key required). OpenAI, Claude, and DeepSeek slots stay honestly marked Awaiting Auth until you connect them through your own secure backend proxy.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                when (connectorsState) {
                    is DataState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElminmanCyanAccent)
                        }
                    }
                    is DataState.Error -> item {
                        Text(connectorsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is DataState.Success -> {
                        items(shown, key = { it.id }) { conn ->
                            val isProbing = probingConnectorId == conn.id
                            HudCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        TagPill(ConnectorType.fromRaw(conn.connectorType).label, ElminmanBlueBright)
                                        StatusBadge(LifecycleStatus.fromRaw(conn.connectionStatus))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            conn.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!conn.id.startsWith("gemini_")) {
                                            IconButton(onClick = { onDeleteConnector(conn.id) }) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Remove connector",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        conn.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (conn.endpointUrl.isNotBlank()) {
                                        Text(
                                            conn.endpointUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElminmanCyanAccent
                                        )
                                    }
                                    if (conn.credentialHint.isNotBlank()) {
                                        Text(
                                            "Auth: ${conn.credentialHint}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (conn.lastProbeMessage.isNotBlank()) {
                                        Text(
                                            "Last probe: ${conn.lastProbeMessage}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusVerified
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onProbeConnector(conn) },
                                        enabled = probingConnectorId == null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("probe_${conn.id}")
                                    ) {
                                        if (isProbing) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Probing live endpoint...")
                                        } else {
                                            Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (conn.id == "gemini_firebase") "Run Live AI Ping" else "Probe Endpoint")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(76.dp)) }
            }
        }

        if (!onlyAiProviders) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElminmanBluePrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_connector_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add MCP or connector URL")
            }
        }
    }

    if (showAddDialog) {
        AddConnectorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, type, url, desc, hint ->
                onAddConnector(name, type, url, desc, hint)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddConnectorDialog(
    onDismiss: () -> Unit,
    onSave: (String, ConnectorType, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var description by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("Backend-managed credential") }
    var type by remember { mutableStateOf(ConnectorType.MCP_SERVER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElminmanNavyHigh,
        title = { Text("Add Connector / MCP URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Connector Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("HTTPS Endpoint / MCP URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Purpose") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Credential Hint (NO raw key)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ConnectorType.entries) { ct ->
                        FilterChip(
                            selected = type == ct,
                            onClick = { type = ct },
                            label = { Text(ct.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, type, url, description, hint) },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary)
            ) {
                Text("Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PluginRecord
import com.example.data.model.SkillRecord
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified

@Composable
fun PluginsSkillsScreen(
    skillsState: DataState<List<SkillRecord>>,
    pluginsState: DataState<List<PluginRecord>>,
    onCreateSkill: (name: String, category: String, instructions: String) -> Boolean,
    onToggleSkill: (SkillRecord, Boolean) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onCreatePlugin: (name: String, desc: String, endpointUrl: String, scope: String) -> Boolean,
    onTogglePlugin: (PluginRecord, Boolean) -> Unit,
    onDeletePlugin: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ElminmanNavyVoid,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ElminmanBluePrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_plugin_or_skill_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (selectedTab == 0) "Add skill" else "Add plugin")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ElminmanNavyVoid)
        ) {
            SubScreenHeader(
                title = "Plugins & Skills",
                subtitle = "Modular capabilities attached to custom AIs",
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
                    text = { Text("Skills") },
                    modifier = Modifier.testTag("tab_skills")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Plugins") },
                    modifier = Modifier.testTag("tab_plugins")
                )
            }

            if (selectedTab == 0) {
                SkillsListPane(skillsState, onToggleSkill, onDeleteSkill)
            } else {
                PluginsListPane(pluginsState, onTogglePlugin, onDeletePlugin)
            }
        }
    }

    if (showCreateDialog) {
        if (selectedTab == 0) {
            CreateSkillDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { name, cat, inst ->
                    if (onCreateSkill(name, cat, inst)) showCreateDialog = false
                }
            )
        } else {
            CreatePluginDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { name, desc, url, scope ->
                    if (onCreatePlugin(name, desc, url, scope)) showCreateDialog = false
                }
            )
        }
    }
}

@Composable
private fun SkillsListPane(
    state: DataState<List<SkillRecord>>,
    onToggle: (SkillRecord, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    when (state) {
        DataState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ElminmanCyanAccent)
        }
        is DataState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = StatusError)
        }
        is DataState.Success -> {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No skills yet. Tap + to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { skill ->
                        HudCard {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            skill.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        TagPill(skill.category, StatusVerified)
                                    }
                                    Switch(
                                        checked = skill.enabled,
                                        onCheckedChange = { onToggle(skill, it) }
                                    )
                                    IconButton(onClick = { onDelete(skill.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete skill", tint = StatusError)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    skill.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginsListPane(
    state: DataState<List<PluginRecord>>,
    onToggle: (PluginRecord, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    when (state) {
        DataState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ElminmanCyanAccent)
        }
        is DataState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = StatusError)
        }
        is DataState.Success -> {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No plugins registered. Tap + to add one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { plugin ->
                        HudCard {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            plugin.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        TagPill(plugin.permissionsScope, ElminmanCyanAccent)
                                    }
                                    Switch(
                                        checked = plugin.enabled,
                                        onCheckedChange = { onToggle(plugin, it) }
                                    )
                                    IconButton(onClick = { onDelete(plugin.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete plugin", tint = StatusError)
                                    }
                                }
                                if (plugin.description.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        plugin.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (plugin.endpointUrl.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        plugin.endpointUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElminmanCyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateSkillDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Workflow") }
    var instructions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Skill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Skill name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, category, instructions) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreatePluginDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var endpointUrl by remember { mutableStateOf("https://") }
    var scope by remember { mutableStateOf("read:metadata") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Plugin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plugin name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endpointUrl,
                    onValueChange = { endpointUrl = it },
                    label = { Text("Endpoint URL (no secrets)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scope,
                    onValueChange = { scope = it },
                    label = { Text("Permission scope") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, description, endpointUrl, scope) }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

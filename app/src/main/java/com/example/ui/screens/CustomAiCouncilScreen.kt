package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.core.DeviceBridge
import com.example.data.model.AgentMode
import com.example.data.model.CouncilResult
import com.example.data.model.CustomAi
import com.example.data.model.PluginRecord
import com.example.data.model.SkillRecord
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusVerified

@Composable
fun CustomAiCreatorScreen(
    customAisState: DataState<List<CustomAi>>,
    skillsState: DataState<List<SkillRecord>>,
    pluginsState: DataState<List<PluginRecord>>,
    onCreateCustomAi: (
        name: String,
        tagline: String,
        prompt: String,
        mode: String,
        modelTier: String,
        skills: List<String>,
        plugins: List<String>
    ) -> Boolean,
    onDeleteCustomAi: (String) -> Unit,
    onLaunchCustomAi: (CustomAi) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showDialog by remember { mutableStateOf(false) }
    val skills = (skillsState as? DataState.Success)?.data.orEmpty()
    val plugins = (pluginsState as? DataState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = ElminmanNavyVoid,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = ElminmanBluePrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_custom_ai_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create Custom AI")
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
                title = "Custom AI Creator",
                subtitle = "Compose specialized AIs with attached Skills & Plugins",
                onBack = onBack
            )

            when (customAisState) {
                DataState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElminmanCyanAccent)
                }
                is DataState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(customAisState.message, color = StatusError)
                }
                is DataState.Success -> {
                    if (customAisState.data.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No custom AIs yet. Tap + to build your own persona and launch it into Master AI chat.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(customAisState.data, key = { it.id }) { ai ->
                                HudCard {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    ai.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (ai.tagline.isNotBlank()) {
                                                    Text(
                                                        ai.tagline,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDeleteCustomAi(ai.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete custom AI", tint = StatusError)
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TagPill(ai.mode.uppercase(), ElminmanCyanAccent)
                                            TagPill(ai.modelTier, StatusInfo)
                                            if (ai.attachedSkills.isNotEmpty()) {
                                                TagPill("${ai.attachedSkills.size} skills", StatusVerified)
                                            }
                                            if (ai.attachedPlugins.isNotEmpty()) {
                                                TagPill("${ai.attachedPlugins.size} plugins", StatusInfo)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            ai.systemPrompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { onLaunchCustomAi(ai) },
                                            modifier = Modifier.fillMaxWidth().testTag("launch_custom_ai_${ai.id}")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Launch in Master AI")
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

    if (showDialog) {
        CreateCustomAiDialog(
            skills = skills,
            plugins = plugins,
            onDismiss = { showDialog = false },
            onSave = { name, tag, prompt, mode, tier, selSkills, selPlugins ->
                if (onCreateCustomAi(name, tag, prompt, mode, tier, selSkills, selPlugins)) {
                    showDialog = false
                }
            }
        )
    }
}

@Composable
private fun CreateCustomAiDialog(
    skills: List<SkillRecord>,
    plugins: List<PluginRecord>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, List<String>, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(AgentMode.JARVIS.id) }
    var selectedSkills by remember { mutableStateOf(setOf<String>()) }
    var selectedPlugins by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom AI") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("AI name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Short tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("System directive") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Base Mode", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(AgentMode.JARVIS, AgentMode.DEVELOPER, AgentMode.RESEARCH, AgentMode.ROBOTICS, AgentMode.EXECUTIVE).forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode.id,
                            onClick = { selectedMode = mode.id },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (skills.isNotEmpty()) {
                    Text("Attach Skills", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        skills.forEach { sk ->
                            val picked = sk.name in selectedSkills
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedSkills = if (picked) selectedSkills - sk.name else selectedSkills + sk.name
                                },
                                label = { Text(sk.name) }
                            )
                        }
                    }
                }
                if (plugins.isNotEmpty()) {
                    Text("Attach Plugins", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        plugins.forEach { pl ->
                            val picked = pl.name in selectedPlugins
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedPlugins = if (picked) selectedPlugins - pl.name else selectedPlugins + pl.name
                                },
                                label = { Text(pl.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name, tagline, prompt, selectedMode, "gemini-4-hydrogen",
                        selectedSkills.toList(), selectedPlugins.toList()
                    )
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CouncilSynthesizerScreen(
    isRunning: Boolean,
    result: CouncilResult?,
    onRunCouncil: (String) -> Unit,
    onSaveToMemory: (title: String, content: String) -> Unit,
    onSendToAutoImprove: (title: String, content: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Multi-AI Council",
            subtitle = "Parallel perspectives merged into one Master Answer",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "Runs 3 independent Gemini specialist lenses (Strategist, Systems Engineer, Risk Reviewer) in parallel, then synthesizes them into one unified verdict. External third-party models only join when connected through Integrations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Ask the Multi-AI Council") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("council_prompt_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onRunCouncil(query) },
                            enabled = !isRunning && query.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth().testTag("run_council_button")
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Convening Council...")
                            } else {
                                Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Synthesize Council Answer")
                            }
                        }
                    }
                }
            }

            if (result != null) {
                item {
                    SectionHeader(
                        title = "Master Consensus",
                        badge = result.consensusModel
                    )
                }
                item {
                    HudCard(borderColor = ElminmanCyanAccent.copy(alpha = 0.6f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                result.masterConsensus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val res = DeviceBridge.copyToClipboard(context, "Council Consensus", result.masterConsensus)
                                        onNotify(res.message)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSaveToMemory(
                                            "Council: ${result.prompt.take(40)}",
                                            result.masterConsensus
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Memory")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSendToAutoImprove(
                                            "Council: ${result.prompt.take(40)}",
                                            result.masterConsensus
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Audit")
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = "Individual Specialist Lenses")
                }

                items(result.perspectives, key = { it.lensName }) { p ->
                    HudCard {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    p.lensName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TagPill(p.focusTag, StatusInfo)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                p.output,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Model: ${p.modelUsed}",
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

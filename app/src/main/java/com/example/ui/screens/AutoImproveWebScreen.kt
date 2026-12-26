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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DeviceBridge
import com.example.data.model.ImprovementProposal
import com.example.data.model.LifecycleStatus
import com.example.data.model.OwnerConfig
import com.example.data.model.PlatformSeedDefaults
import com.example.data.model.PlatformTemplates
import com.example.data.model.WebSiteRecord
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

@Composable
fun AutoImproveScreen(
    improvementsState: DataState<List<ImprovementProposal>>,
    isEvaluating: Boolean,
    prefillTitle: String = "",
    prefillContent: String = "",
    onEvaluate: (title: String, content: String) -> Boolean,
    onApproveAsSkill: (ImprovementProposal) -> Unit,
    onSaveToMemory: (ImprovementProposal) -> Unit = {},
    onDismissProposal: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var title by remember(prefillTitle) { mutableStateOf(prefillTitle) }
    var content by remember(prefillContent) { mutableStateOf(prefillContent) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Auto-Improve Engine",
            subtitle = "Self-evaluation with human approval before applying",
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
                            "Paste any prompt, skill, or AI answer to score Clarity, Accuracy, and Safety (0–10). Upgrades only become active Skills after you tap Approve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Target title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("improve_title_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text("Text or prompt to evaluate") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("improve_content_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (onEvaluate(title, content)) {
                                    title = ""
                                    content = ""
                                }
                            },
                            enabled = !isEvaluating,
                            modifier = Modifier.fillMaxWidth().testTag("run_auto_improve_button")
                        ) {
                            if (isEvaluating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Evaluating...")
                            } else {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Evaluate & Propose Upgrade")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Evaluation Queue")
            }

            when (improvementsState) {
                DataState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElminmanCyanAccent)
                    }
                }
                is DataState.Error -> item {
                    Text(improvementsState.message, color = StatusError)
                }
                is DataState.Success -> {
                    if (improvementsState.data.isEmpty()) {
                        item {
                            Text(
                                "No evaluations yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        items(improvementsState.data, key = { it.id }) { p ->
                            val status = LifecycleStatus.fromRaw(p.status)
                            HudCard {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            p.targetTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusBadge(status)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MetricPill("Clarity", "${p.clarityScore}/10", ElminmanCyanAccent, Modifier.weight(1f))
                                        MetricPill("Accuracy", "${p.accuracyScore}/10", StatusInfo, Modifier.weight(1f))
                                        MetricPill("Safety", "${p.safetyScore}/10", StatusVerified, Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Critique: ${p.critique}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Suggested Upgrade:\n${p.suggestedUpgrade}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (status == LifecycleStatus.PROPOSED) {
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onApproveAsSkill(p) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Skill")
                                            }
                                            OutlinedButton(
                                                onClick = { onSaveToMemory(p) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Memory")
                                            }
                                            OutlinedButton(
                                                onClick = { onDismissProposal(p.id) }
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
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
    }
}

@Composable
fun WebVaultScreen(
    sitesState: DataState<List<WebSiteRecord>>,
    onSaveSite: (title: String, slug: String, html: String) -> Boolean,
    onDeleteSite: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ElminmanNavyVoid,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = ElminmanBluePrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_web_site_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Save Web Build")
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
                title = "Web Publishing Vault",
                subtitle = "Preview builds using *${OwnerConfig.PREVIEW_DOMAIN_SUFFIX}",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudCard(borderColor = StatusWarning.copy(alpha = 0.45f)) {
                        Column(Modifier.padding(14.dp)) {
                            TagPill("HONEST HOSTING NOTE", StatusWarning)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "This vault saves your HTML builds and target *${OwnerConfig.PREVIEW_DOMAIN_SUFFIX} slug metadata in Firestore. It does not provision live public DNS automatically — export the HTML to Cloudflare Pages, Vercel, or your own reverse proxy to go live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                when (sitesState) {
                    DataState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElminmanCyanAccent)
                        }
                    }
                    is DataState.Error -> item {
                        Text(sitesState.message, color = StatusError)
                    }
                    is DataState.Success -> {
                        if (sitesState.data.isEmpty()) {
                            item {
                                Text(
                                    "No web builds saved yet. Tap + to create your first preview build.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(sitesState.data, key = { it.id }) { site ->
                                HudCard {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    site.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    site.previewDomain,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElminmanCyanAccent
                                                )
                                            }
                                            StatusBadge(LifecycleStatus.fromRaw(site.deployStatus))
                                            IconButton(onClick = { onDeleteSite(site.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete web build", tint = StatusError)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "${site.htmlContent.length} bytes HTML saved",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val res = DeviceBridge.copyToClipboard(context, site.title, site.htmlContent)
                                                    onNotify(res.message)
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Copy HTML")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val res = DeviceBridge.shareText(context, "${site.title} (${site.previewDomain})", site.htmlContent)
                                                    onNotify(res.message)
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Export")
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
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var slug by remember { mutableStateOf("") }
        var html by remember { mutableStateOf(PlatformSeedDefaults.STARTER_HTML_TEMPLATE) }
        val previewSlug = remember(slug, title) { PlatformTemplates.sanitizeSlug(slug.ifBlank { title }) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Save Web Build") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Site title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it },
                        label = { Text("Slug (e.g. my-app)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Preview label: $previewSlug${OwnerConfig.PREVIEW_DOMAIN_SUFFIX}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElminmanCyanAccent
                    )
                    OutlinedTextField(
                        value = html,
                        onValueChange = { html = it },
                        label = { Text("HTML content") },
                        minLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { if (onSaveSite(title, slug, html)) showCreate = false }) {
                    Text("Save Build")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            }
        )
    }
}

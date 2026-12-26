package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.SecureVaultCrypto
import com.example.data.ai.CustomApiClient
import com.example.data.model.PlatformCredentialEntry
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.launch

@Composable
fun ApiVaultScreen(
    entries: List<PlatformCredentialEntry>,
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onSaveEntry: (PlatformCredentialEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()

    var editingEntry by remember { mutableStateOf<PlatformCredentialEntry?>(null) }
    var showAddCustom by remember { mutableStateOf(false) }
    var testingId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Platforms & API Vault",
            subtitle = "Bring your own API keys, tokens & model endpoints",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { onCreateContinueLink("API Platforms Vault", "${entries.size} platform slots configured") },
                    modifier = Modifier.testTag("api_vault_continue_button")
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard(borderColor = StatusVerified.copy(alpha = 0.5f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = StatusVerified)
                            Text("On-Device Encrypted Vault", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text(
                            "API keys, tokens, and credential labels are encrypted on this device with Android Keystore (AES-256-GCM) and never uploaded to the cloud. For security, never enter your real Google account password — Google sign-in uses official Credential Manager.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showAddCustom = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_custom_platform_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Custom Platform / API")
                        }
                    }
                }
            }

            item { SectionHeader("All Platforms & Google Services", Icons.Outlined.Key, "${entries.size}") }

            items(entries, key = { it.id }) { entry ->
                val isSelected = selectedModelId == entry.id
                val isTesting = testingId == entry.id
                HudCard(borderColor = if (isSelected) ElminmanCyanAccent else com.example.ui.theme.ElminmanNavyOutline) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.platformName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${entry.category}${if (entry.accountName.isNotBlank()) " · ${entry.accountName}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TagPill(
                                text = when {
                                    entry.isBuiltIn -> "LIVE"
                                    entry.hasKey -> "KEY SAVED"
                                    else -> "ADD KEY"
                                },
                                color = if (entry.isBuiltIn || entry.hasKey) StatusVerified else StatusWarning
                            )
                        }
                        if (entry.modelName.isNotBlank()) {
                            Text("Model: ${entry.modelName}", style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                        }
                        if (!entry.isBuiltIn) {
                            Text("Key: ${entry.maskedKey()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (entry.isBuiltIn || entry.category == "AI Models" || entry.category == "Custom") {
                                OutlinedButton(
                                    onClick = {
                                        onSelectModel(entry.id)
                                        onNotify("Active model set to ${entry.platformName}")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusVerified)
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(if (isSelected) "Active" else "Use Model")
                                }
                            }
                            if (!entry.isBuiltIn) {
                                OutlinedButton(
                                    onClick = { editingEntry = entry },
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (entry.hasKey) "Edit Key" else "Enter API") }
                            }
                            if (!entry.isBuiltIn && entry.hasKey && entry.baseUrl.startsWith("https://")) {
                                IconButton(
                                    onClick = {
                                        testingId = entry.id
                                        scope.launch {
                                            val res = CustomApiClient.chatWithUserApi(entry, "Reply with OK.")
                                            testingId = null
                                            onNotify(
                                                res.fold(
                                                    onSuccess = { "${entry.platformName} live: ${it.take(80)}" },
                                                    onFailure = { "Test failed: ${it.localizedMessage}" }
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isTesting
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.NetworkCheck, contentDescription = "Test API", tint = ElminmanCyanAccent)
                                    }
                                }
                            }
                            if (!entry.isBuiltIn && !entry.id.startsWith("plat_")) {
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        var account by remember(entry.id) { mutableStateOf(entry.accountName) }
        var apiKey by remember(entry.id) { mutableStateOf("") }
        var baseUrl by remember(entry.id) { mutableStateOf(entry.baseUrl) }
        var modelName by remember(entry.id) { mutableStateOf(entry.modelName) }
        var label by remember(entry.id) { mutableStateOf(entry.decryptedLabel()) }

        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("Configure ${entry.platformName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = account,
                        onValueChange = { account = it },
                        label = { Text("Account Name / Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key / Token (leave blank to keep current)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Vault Note / Key Label (NO Google password)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base HTTPS Endpoint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("Model ID (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val encKey = if (apiKey.isNotBlank()) SecureVaultCrypto.encrypt(apiKey.trim()) else entry.encryptedApiKey
                    val encLabel = SecureVaultCrypto.encrypt(label.trim())
                    onSaveEntry(
                        entry.copy(
                            accountName = account.trim(),
                            baseUrl = baseUrl.trim(),
                            modelName = modelName.trim(),
                            encryptedApiKey = encKey,
                            encryptedNoteOrLabel = encLabel
                        )
                    )
                    onNotify("Encrypted & saved ${entry.platformName} on device.")
                    editingEntry = null
                }) { Text("Save Encrypted") }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddCustom) {
        var name by remember { mutableStateOf("") }
        var account by remember { mutableStateOf("") }
        var apiKey by remember { mutableStateOf("") }
        var baseUrl by remember { mutableStateOf("https://") }
        var modelName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCustom = false },
            title = { Text("Add Custom Platform") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Platform Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text("Account Name / Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key / Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("HTTPS Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = modelName, onValueChange = { modelName = it }, label = { Text("Model Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().length >= 2) {
                            onSaveEntry(
                                PlatformCredentialEntry(
                                    platformName = name.trim(),
                                    category = "Custom",
                                    accountName = account.trim(),
                                    baseUrl = baseUrl.trim(),
                                    modelName = modelName.trim(),
                                    encryptedApiKey = SecureVaultCrypto.encrypt(apiKey.trim())
                                )
                            )
                            onNotify("Added custom platform '${name.trim()}'.")
                            showAddCustom = false
                        }
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustom = false }) { Text("Cancel") }
            }
        )
    }
}

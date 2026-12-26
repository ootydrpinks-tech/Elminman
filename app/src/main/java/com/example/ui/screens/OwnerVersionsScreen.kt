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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppVersion
import com.example.data.model.OwnerConfig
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
import com.example.ui.theme.StatusWarning

@Composable
fun OwnerVersionsScreen(
    userEmail: String,
    isVerifiedOwner: Boolean,
    versionsState: DataState<List<AppVersion>>,
    onCreateVersion: (tag: String, changelog: String, status: String) -> Boolean,
    onUpdateStatus: (AppVersion, String) -> Unit,
    onDeleteVersion: (AppVersion) -> Unit,
    onBack: () -> Unit,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var showCreate by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<AppVersion?>(null) }

    Scaffold(
        containerColor = ElminmanNavyVoid,
        floatingActionButton = {
            if (isVerifiedOwner) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = ElminmanBluePrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("create_version_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create app version")
                }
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
                title = "Owner Console & Versions",
                subtitle = "Google Sign-In verified release management",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudCard(
                        borderColor = (if (isVerifiedOwner) StatusVerified else StatusWarning).copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isVerifiedOwner) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isVerifiedOwner) StatusVerified else StatusWarning,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isVerifiedOwner -> "Owner Access Verified"
                                        isGuestMode -> "Guest Session · Cloud Releases Locked"
                                        else -> "Read-Only Release View"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isGuestMode) {
                                        "You have full access to local AI, agent, lab, and MCP features. Sign in with Google to view cloud releases; owner publishing is verified for ${OwnerConfig.OWNER_EMAIL}."
                                    } else {
                                        "Signed in: ${userEmail.ifBlank { "unknown" }}\n" +
                                            "Server security rules allow create/update/delete only for verified Google Sign-In ${OwnerConfig.OWNER_EMAIL}. " +
                                            "Hardcoded passwords are intentionally never embedded in this app."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isGuestMode) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onRequestSignIn,
                                        modifier = Modifier.testTag("owner_versions_sign_in_button")
                                    ) {
                                        Text("Sign in with Google")
                                    }
                                }
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Release History") }

                when (versionsState) {
                    DataState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElminmanCyanAccent)
                        }
                    }
                    is DataState.Error -> item {
                        Text(versionsState.message, color = StatusError)
                    }
                    is DataState.Success -> {
                        if (versionsState.data.isEmpty()) {
                            item {
                                Text(
                                    if (isVerifiedOwner) "No versions published yet. Tap + to create your first release."
                                    else "No versions published yet.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(versionsState.data, key = { it.id }) { ver ->
                                val statusColor = when (ver.releaseStatus) {
                                    "ACTIVE" -> StatusVerified
                                    "ARCHIVED" -> StatusWarning
                                    else -> StatusInfo
                                }
                                HudCard {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                ver.versionTag,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TagPill(ver.releaseStatus, statusColor)
                                            if (isVerifiedOwner) {
                                                IconButton(onClick = { deleteCandidate = ver }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete version", tint = StatusError)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            ver.changelog,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isVerifiedOwner) {
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf("ACTIVE", "DRAFT", "ARCHIVED").forEach { st ->
                                                    OutlinedButton(
                                                        onClick = { onUpdateStatus(ver, st) },
                                                        enabled = ver.releaseStatus != st,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(st, maxLines = 1)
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
    }

    if (showCreate) {
        var tag by remember { mutableStateOf("") }
        var changelog by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("ACTIVE") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Publish New Version") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("Version tag (e.g. v2.0.0)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = changelog,
                        onValueChange = { changelog = it },
                        label = { Text("Changelog notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ACTIVE", "DRAFT", "ARCHIVED").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { if (onCreateVersion(tag, changelog, status)) showCreate = false }) {
                    Text("Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            }
        )
    }

    deleteCandidate?.let { ver ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${ver.versionTag}?") },
            text = { Text("This removes the release entry from Firestore for all users.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteVersion(ver)
                    deleteCandidate = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

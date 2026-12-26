package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.LifecycleStatus
import com.example.data.model.MemoryRecord
import com.example.data.model.MemoryType
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavySurface
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun MemoryScreen(
    memoriesState: DataState<List<MemoryRecord>>,
    onAddMemory: (String, String, MemoryType, LifecycleStatus, String) -> Boolean,
    onDeleteMemory: (String) -> Unit
) {
    var filterType by remember { mutableStateOf<MemoryType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MemoryRecord?>(null) }

    val memories = (memoriesState as? DataState.Success)?.data.orEmpty()
    val filtered = remember(memories, filterType) {
        if (filterType == null) memories else memories.filter { it.memoryType == filterType?.name }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Project Memory & Continuity", Icons.Outlined.Memory, "${memories.size} ITEMS")
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Secret Guard active: API keys, bearer tokens, and private keys are automatically blocked from ordinary memory.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusWarning
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterType == null,
                            onClick = { filterType = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElminmanBluePrimary,
                                containerColor = ElminmanNavySurface
                            )
                        )
                    }
                    items(MemoryType.entries) { mt ->
                        val selected = filterType == mt
                        FilterChip(
                            selected = selected,
                            onClick = { filterType = if (selected) null else mt },
                            label = { Text(mt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElminmanBluePrimary,
                                containerColor = ElminmanNavySurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ElminmanNavyOutline,
                                selectedBorderColor = ElminmanCyanAccent
                            )
                        )
                    }
                }
            }

            when (memoriesState) {
                is DataState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElminmanCyanAccent)
                    }
                }
                is DataState.Error -> item {
                    Text(memoriesState.message, color = StatusError)
                }
                is DataState.Success -> {
                    if (filtered.isEmpty()) {
                        item {
                            HudCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Memory,
                                        contentDescription = null,
                                        tint = ElminmanCyanAccent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text("No memory records yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Tap + to store architecture decisions, robotics configs, or pending tasks.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { rec ->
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TagPill(MemoryType.fromRaw(rec.memoryType).label, ElminmanCyanAccent)
                                            TagPill(rec.area, ElminmanBlueBright)
                                        }
                                        IconButton(onClick = { pendingDelete = rec }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete memory",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        rec.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StatusBadge(LifecycleStatus.fromRaw(rec.status))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = ElminmanBluePrimary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_memory_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add memory record")
        }
    }

    if (showAddDialog) {
        AddMemoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, content, type, status, area ->
                if (onAddMemory(title, content, type, status, area)) {
                    showAddDialog = false
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ElminmanNavyHigh,
            title = { Text("Delete Memory Record?") },
            text = { Text("Remove '${target.title}' permanently from your project memory?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMemory(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, MemoryType, LifecycleStatus, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("Core Brain") }
    var type by remember { mutableStateOf(MemoryType.DECISION) }
    var status by remember { mutableStateOf(LifecycleStatus.CONFIRMED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElminmanNavyHigh,
        title = { Text("Save Project Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Elminman Area") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details (no API secrets)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryType.entries) { mt ->
                        FilterChip(
                            selected = type == mt,
                            onClick = { type = mt },
                            label = { Text(mt.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LifecycleStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, type, status, area) },
                enabled = title.trim().length >= 2 && content.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

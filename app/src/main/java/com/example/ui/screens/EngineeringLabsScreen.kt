package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DeviceBridge
import com.example.data.model.ElminmanCatalog
import com.example.ui.PlaygroundState
import com.example.ui.components.HudCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified

@Composable
fun RoboticsScreen(
    state: PlaygroundState,
    onBack: () -> Unit,
    onGenerate: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedBoard by remember { mutableStateOf(ElminmanCatalog.roboticsBoards.first()) }
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Robotics Workbench",
            subtitle = "ESP32, ESP8266, Arduino & Raspberry Pi",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_robotics_node)
                } else null
                AsyncImage(
                    model = R.drawable.img_robotics_node,
                    contentDescription = "Robotics Microcontroller Board",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ElminmanCatalog.roboticsBoards, key = { it.id }) { board ->
                        FilterChip(
                            selected = selectedBoard.id == board.id,
                            onClick = { selectedBoard = board },
                            label = { Text(board.name) }
                        )
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(selectedBoard.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${selectedBoard.mcu} · ${selectedBoard.voltage} · ${selectedBoard.wireless}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElminmanCyanAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElminmanNavyVoid,
                            border = BorderStroke(1.dp, ElminmanCyanAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                selectedBoard.starterPinout,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Generate Firmware & Wiring Plan", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = { Text("e.g., Ultrasonic obstacle-avoidance rover with Wi-Fi status page") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("robotics_prompt_input")
                        )
                        Button(
                            onClick = { onGenerate(selectedBoard.name, prompt.trim()) },
                            enabled = !state.isGenerating && prompt.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("robotics_generate_button")
                        ) {
                            if (state.isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Generating firmware...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate ${selectedBoard.name} Design")
                            }
                        }
                    }
                }
            }

            if (state.error != null) {
                item { Text(state.error, color = StatusError) }
            }

            if (state.output.isNotBlank()) {
                item {
                    GeneratedOutputCard(
                        title = "${selectedBoard.name} Output",
                        modelUsed = state.modelUsed,
                        content = state.output,
                        onCopy = {
                            onNotify(DeviceBridge.copyToClipboard(context, "Firmware", state.output).message)
                        },
                        onShare = {
                            DeviceBridge.shareText(context, "${selectedBoard.name} Firmware", state.output)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CodingLabScreen(
    state: PlaygroundState,
    onBack: () -> Unit,
    onGenerate: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val languages = remember {
        listOf("Kotlin Compose", "HTML/CSS/JS", "Python", "C++ / Arduino", "MicroPython", "TypeScript")
    }
    var selectedLang by remember { mutableStateOf(languages.first()) }
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Coding & Web Lab",
            subtitle = "Real Gemini software & website builder",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { lang ->
                        FilterChip(
                            selected = selectedLang == lang,
                            onClick = { selectedLang = lang },
                            label = { Text(lang) }
                        )
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Build Code or Web Component", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = { Text("Describe the feature, page, script, or bug to fix...") },
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coding_prompt_input")
                        )
                        Button(
                            onClick = { onGenerate(selectedLang, prompt.trim()) },
                            enabled = !state.isGenerating && prompt.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("coding_generate_button")
                        ) {
                            if (state.isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Coding with Gemini...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate $selectedLang")
                            }
                        }
                    }
                }
            }

            if (state.error != null) {
                item { Text(state.error, color = StatusError) }
            }

            if (state.output.isNotBlank()) {
                item {
                    GeneratedOutputCard(
                        title = selectedLang,
                        modelUsed = state.modelUsed,
                        content = state.output,
                        onCopy = {
                            onNotify(DeviceBridge.copyToClipboard(context, selectedLang, state.output).message)
                        },
                        onShare = {
                            DeviceBridge.shareText(context, "Elminman $selectedLang Output", state.output)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratedOutputCard(
    title: String,
    modelUsed: String,
    content: String,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    HudCard(borderColor = StatusVerified.copy(alpha = 0.45f)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (modelUsed.isNotBlank()) TagPill(modelUsed, StatusVerified)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElminmanNavyVoid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    content,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.padding(12.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.VoiceController
import com.example.data.model.AgentMode
import com.example.data.model.ChatMessage
import com.example.data.model.Mission
import com.example.data.model.MissionStep
import com.example.ui.DataState
import com.example.ui.MissionWorkbenchState
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavySurface
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg

@Composable
fun MasterAiScreen(
    activeMode: AgentMode,
    messages: List<ChatMessage>,
    isChatBusy: Boolean,
    voiceAutoSpeak: Boolean,
    voiceController: VoiceController,
    missionsState: DataState<List<Mission>>,
    stepsState: DataState<List<MissionStep>>,
    workbench: MissionWorkbenchState,
    initialTab: Int = 0,
    activeCustomAiName: String? = null,
    onClearCustomAi: () -> Unit = {},
    onOpenCouncil: () -> Unit = {},
    onOpenPluginsSkills: () -> Unit = {},
    onOpenCustomAi: () -> Unit = {},
    onOpenQuiz: () -> Unit = {},
    onOpenMaps: () -> Unit = {},
    onGenerateContinueLink: () -> Unit = {},
    onSelfEvaluate: (title: String, content: String) -> Unit = { _, _ -> },
    onSendMessage: (String, Bitmap?, ((String) -> Unit)?) -> Unit,
    onPlanMission: (String) -> Unit,
    onApproveMission: (Mission, List<MissionStep>) -> Unit,
    onDenyMission: (Mission) -> Unit,
    onExecuteStep: (Mission, MissionStep) -> Unit,
    onVerifyMission: (Mission, List<MissionStep>) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    attachedBitmap = BitmapFactory.decodeStream(stream)
                    onNotify("Image attached for multimodal analysis.")
                }
            } catch (e: Exception) {
                onNotify("Could not read image: ${e.localizedMessage}")
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        }
    }

    val launchVoice: () -> Unit = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Elminman")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            onNotify("Speech recognition service unavailable on this device.")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoice()
        else onNotify("Microphone permission denied.")
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty() && selectedTab == 0) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ElminmanNavyDeep,
            contentColor = ElminmanCyanAccent
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Command Chat") },
                modifier = Modifier.testTag("tab_command_chat")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Mission Planner") },
                modifier = Modifier.testTag("tab_mission_planner")
            )
        }

        if (selectedTab == 1) {
            MissionPlannerView(
                missionsState = missionsState,
                stepsState = stepsState,
                workbench = workbench,
                onPlanMission = onPlanMission,
                onApproveMission = onApproveMission,
                onDenyMission = onDenyMission,
                onExecuteStep = onExecuteStep,
                onVerifyMission = onVerifyMission
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ElminmanNavyDeep)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!activeCustomAiName.isNullOrBlank()) {
                    AssistChip(
                        onClick = onClearCustomAi,
                        label = { Text("Persona: $activeCustomAiName ×", maxLines = 1) },
                        modifier = Modifier.testTag("clear_custom_ai_chip")
                    )
                }
                AssistChip(
                    onClick = onOpenPluginsSkills,
                    label = { Text("Plugins & Skills", maxLines = 1) },
                    modifier = Modifier.testTag("master_open_plugins_chip")
                )
                AssistChip(
                    onClick = onOpenCustomAi,
                    label = { Text("AI Creator", maxLines = 1) },
                    modifier = Modifier.testTag("master_open_ai_creator_chip")
                )
                AssistChip(
                    onClick = onOpenQuiz,
                    label = { Text("Quiz", maxLines = 1) },
                    modifier = Modifier.testTag("master_open_quiz_chip")
                )
                AssistChip(
                    onClick = onOpenMaps,
                    label = { Text("Maps", maxLines = 1) },
                    modifier = Modifier.testTag("master_open_maps_chip")
                )
                AssistChip(
                    onClick = onOpenCouncil,
                    label = { Text("Council", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("master_open_council_chip")
                )
                AssistChip(
                    onClick = onGenerateContinueLink,
                    label = { Text("Continue Link", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("master_continue_link_chip")
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { voiceController.speak(msg.text) },
                        onStopSpeak = { voiceController.stop() },
                        onSelfEvaluate = {
                            onSelfEvaluate("Reply (${msg.agentName})", msg.text)
                        }
                    )
                }
            }

            Surface(
                color = ElminmanNavyDeep,
                border = BorderStroke(1.dp, ElminmanNavyOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (attachedBitmap != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TagPill("Image attached", ElminmanCyanAccent)
                            IconButton(onClick = { attachedBitmap = null }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove image", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("attach_image_button")
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = "Attach image", tint = ElminmanCyanAccent)
                        }
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchVoice()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.testTag("voice_input_button")
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = "Voice input", tint = ElminmanCyanAccent)
                        }
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    "Ask ${activeMode.label} core...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElminmanCyanAccent,
                                unfocusedBorderColor = ElminmanNavyOutline,
                                focusedContainerColor = ElminmanNavyVoid,
                                unfocusedContainerColor = ElminmanNavyVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )
                        IconButton(
                            onClick = {
                                val text = inputText.trim()
                                val bmp = attachedBitmap
                                if (text.isNotEmpty()) {
                                    inputText = ""
                                    attachedBitmap = null
                                    onSendMessage(
                                        text,
                                        bmp,
                                        if (voiceAutoSpeak) ({ reply -> voiceController.speak(reply) }) else null
                                    )
                                }
                            },
                            enabled = !isChatBusy && inputText.trim().isNotEmpty(),
                            modifier = Modifier.testTag("chat_send_button")
                        ) {
                            if (isChatBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = ElminmanCyanAccent
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send prompt",
                                    tint = if (inputText.trim().isNotEmpty()) ElminmanCyanAccent else ElminmanNavyOutline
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
private fun ChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onSelfEvaluate: () -> Unit
) {
    val bgColor = when {
        message.isError -> StatusErrorBg
        message.isUser -> ElminmanBluePrimary
        else -> ElminmanNavySurface
    }
    val borderColor = when {
        message.isError -> StatusError.copy(alpha = 0.55f)
        message.isUser -> ElminmanCyanAccent.copy(alpha = 0.35f)
        else -> ElminmanNavyOutline
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!message.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = if (message.isError) StatusError else ElminmanCyanAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "${message.agentName} · ${message.modeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.isError) StatusError else ElminmanCyanAccent
                            )
                        }
                    }
                }

                if (message.hasImage) {
                    TagPill("Image attached", ElminmanCyanAccent)
                }

                if (message.isStreaming && message.text.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ElminmanCyanAccent
                        )
                        Text("Reasoning...", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isError) StatusError else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!message.isUser && !message.isStreaming && !message.isError && message.text.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                Icons.Outlined.VolumeUp,
                                contentDescription = "Read reply aloud",
                                tint = ElminmanCyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onStopSpeak) {
                            Icon(
                                Icons.Outlined.Stop,
                                contentDescription = "Stop speaking",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onSelfEvaluate) {
                            Icon(
                                Icons.Outlined.AutoFixHigh,
                                contentDescription = "Self-evaluate reply",
                                tint = ElminmanCyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

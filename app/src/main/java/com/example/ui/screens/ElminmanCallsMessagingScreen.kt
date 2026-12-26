package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.DeviceBridge
import com.example.core.VoiceController
import com.example.data.ai.CustomApiClient
import com.example.data.ai.ElminmanAiEngine
import com.example.data.model.AgentMode
import com.example.data.model.AttachmentKind
import com.example.data.model.ElminmanCallRecord
import com.example.data.model.ElminmanChatMsg
import com.example.data.model.OwnerConfig
import com.example.data.model.PlatformCredentialEntry
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavySurface
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ElminmanCallsMessagingScreen(
    myNumber: String,
    messages: List<ElminmanChatMsg>,
    callHistory: List<ElminmanCallRecord>,
    activeModelEntry: PlatformCredentialEntry?,
    aiEngine: ElminmanAiEngine,
    voiceController: VoiceController,
    initialPeerNumber: String = "",
    onRegenerateNumber: (digits: Int) -> Unit,
    onAddMessage: (ElminmanChatMsg) -> Unit,
    onLogCall: (ElminmanCallRecord) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Messages, 1 = Calls & Links
    var peerNumber by remember(initialPeerNumber) { mutableStateOf(initialPeerNumber.ifBlank { "AI-000" }) }
    var draftText by remember { mutableStateOf("") }
    var pendingKind by remember { mutableStateOf(AttachmentKind.NONE) }
    var pendingName by remember { mutableStateOf("") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var isAiBusy by remember { mutableStateOf(false) }

    // Active Call state
    var inCallWith by remember { mutableStateOf<String?>(null) }
    var isAiCall by remember { mutableStateOf(false) }
    var callSeconds by remember { mutableIntStateOf(0) }
    var lastCallTranscript by remember { mutableStateOf("") }
    var lastAiReply by remember { mutableStateOf("") }

    val callUrl = remember(myNumber) { OwnerConfig.buildCallUrl(myNumber) }

    LaunchedEffect(inCallWith) {
        if (inCallWith != null) {
            callSeconds = 0
            while (inCallWith != null) {
                delay(1000L)
                callSeconds++
            }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            val mime = context.contentResolver.getType(uri).orEmpty()
            pendingKind = if (mime.startsWith("video")) AttachmentKind.VIDEO else AttachmentKind.PHOTO
            pendingName = uri.lastPathSegment?.substringAfterLast('/') ?: pendingKind.label
            onNotify("Attached ${pendingKind.label}: $pendingName")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            val mime = context.contentResolver.getType(uri).orEmpty()
            pendingKind = if (mime.contains("pdf") || mime.contains("document") || mime.startsWith("text")) {
                AttachmentKind.DOCUMENT
            } else AttachmentKind.FILE
            pendingName = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            onNotify("Attached ${pendingKind.label}: $pendingName")
        }
    }

    suspend fun askActiveAi(prompt: String): String {
        val custom = activeModelEntry
        if (custom != null && !custom.isBuiltIn && custom.hasKey) {
            return CustomApiClient.chatWithUserApi(custom, prompt).getOrElse {
                "Custom API error: ${it.localizedMessage}"
            }
        }
        val buf = StringBuilder()
        aiEngine.streamMasterResponse(
            prompt = prompt,
            mode = AgentMode.JARVIS,
            memoryContext = ""
        ).collect {
            buf.setLength(0)
            buf.append(it.accumulatedText)
        }
        return buf.toString().ifBlank { "No reply." }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            lastCallTranscript = spoken
            if (isAiCall) {
                isAiBusy = true
                scope.launch {
                    try {
                        val reply = askActiveAi("You are on a live voice call with the user. Reply briefly and naturally (1-2 sentences): $spoken")
                        lastAiReply = reply
                        voiceController.speak(reply)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastAiReply = e.localizedMessage ?: "AI call failed."
                    } finally {
                        isAiBusy = false
                    }
                }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak on your ELMINMAN call")
                }
                speechLauncher.launch(intent)
            }.onFailure { onNotify("Speech recognizer unavailable.") }
        } else {
            onNotify("Microphone permission denied.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Calls & Messaging",
            subtitle = "5/7-digit number, call links, media & AI voice calls",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { onCreateContinueLink("ELMINMAN Call #$myNumber", "Call link: $callUrl") },
                    modifier = Modifier.testTag("calls_continue_button")
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        // Personal 5/7-digit Number Banner
        Surface(
            color = ElminmanNavyDeep,
            border = BorderStroke(1.dp, ElminmanNavyOutline),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("MY ELMINMAN NUMBER", style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                        Text(
                            myNumber,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        )
                    }
                    Row {
                        IconButton(onClick = { onNotify(DeviceBridge.copyToClipboard(context, "Call Link", callUrl).message) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy call link", tint = ElminmanCyanAccent)
                        }
                        IconButton(onClick = { onNotify(DeviceBridge.shareText(context, "Call me on ELMINMAN", "Call #$myNumber: $callUrl").message) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share call link", tint = StatusVerified)
                        }
                    }
                }
                Text(
                    callUrl,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = myNumber.length == 5,
                        onClick = { onRegenerateNumber(5) },
                        label = { Text("New 5-Digit") },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = myNumber.length == 7,
                        onClick = { onRegenerateNumber(7) },
                        label = { Text("New 7-Digit") },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Active Call Overlay Card
        inCallWith?.let { target ->
            val mins = callSeconds / 60
            val secs = callSeconds % 60
            Surface(
                color = ElminmanBluePrimary.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, StatusVerified),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TagPill(if (isAiCall) "LIVE AI VOICE CALL" else "CALL LINK ACTIVE", StatusVerified)
                    Text("$target · %02d:%02d".format(mins, secs), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (lastCallTranscript.isNotBlank()) {
                        Text("You: $lastCallTranscript", style = MaterialTheme.typography.bodySmall)
                    }
                    if (isAiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElminmanCyanAccent)
                    } else if (lastAiReply.isNotBlank()) {
                        Text("AI: $lastAiReply", style = MaterialTheme.typography.bodySmall, color = ElminmanCyanAccent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (isAiCall) {
                            Button(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        runCatching {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            }
                                            speechLauncher.launch(intent)
                                        }.onFailure { onNotify("Speech recognizer unavailable.") }
                                    } else {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Speak")
                            }
                        }
                        Button(
                            onClick = {
                                voiceController.stop()
                                onLogCall(
                                    ElminmanCallRecord(
                                        targetNumber = target,
                                        targetLabel = if (isAiCall) "AI Voice Call" else "ELMINMAN Call Link",
                                        callUrl = OwnerConfig.buildCallUrl(target.filter { it.isDigit() }.ifBlank { myNumber }),
                                        isAiCall = isAiCall,
                                        durationSec = callSeconds
                                    )
                                )
                                inCallWith = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.CallEnd, contentDescription = "End Call")
                            Spacer(Modifier.width(6.dp))
                            Text("End")
                        }
                    }
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = tabIndex,
            containerColor = ElminmanNavyDeep,
            contentColor = ElminmanCyanAccent
        ) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Messages & Files") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Calls & Links") })
        }

        if (tabIndex == 0) {
            val thread = messages.filter { it.peerNumber == peerNumber || peerNumber.isBlank() }
            Column(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = peerNumber,
                    onValueChange = { peerNumber = it },
                    label = { Text("Recipient 5/7-digit number or AI-000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (thread.isEmpty()) {
                        item {
                            Text(
                                "Send text, photos, videos, files, or documents to any 5/7-digit number — or tap AI Reply to chat with your active model (${activeModelEntry?.platformName ?: "Gemini"}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else {
                        items(thread, key = { it.id }) { m ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (m.isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (m.isOutgoing) ElminmanBluePrimary else ElminmanNavySurface,
                                    border = BorderStroke(1.dp, ElminmanNavyOutline)
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(m.senderLabel, style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                                        if (m.attachmentKind == AttachmentKind.PHOTO && m.attachmentUri.isNotBlank()) {
                                            AsyncImage(
                                                model = m.attachmentUri,
                                                contentDescription = m.attachmentName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(160.dp, 110.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                        } else if (m.attachmentKind != AttachmentKind.NONE) {
                                            TagPill("${m.attachmentKind.label}: ${m.attachmentName}", StatusVerified)
                                        }
                                        if (m.text.isNotBlank()) {
                                            Text(m.text, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (pendingKind != AttachmentKind.NONE) {
                    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TagPill("${pendingKind.label}: $pendingName", ElminmanCyanAccent)
                    }
                }
                LazyRow(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        OutlinedButton(onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo")
                        }
                    }
                    item {
                        OutlinedButton(onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }) {
                            Icon(Icons.Outlined.VideoCall, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video")
                        }
                    }
                    item {
                        OutlinedButton(onClick = {
                            docPicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
                        }) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Doc")
                        }
                    }
                    item {
                        OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("File")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = { Text("Message...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("comm_message_input")
                    )
                    IconButton(
                        onClick = {
                            val txt = draftText.trim()
                            if (txt.isNotEmpty() || pendingKind != AttachmentKind.NONE) {
                                val target = peerNumber.trim().ifBlank { "AI-000" }
                                onAddMessage(
                                    ElminmanChatMsg(
                                        peerNumber = target,
                                        senderLabel = "You (#$myNumber)",
                                        isOutgoing = true,
                                        text = txt,
                                        attachmentKind = pendingKind,
                                        attachmentName = pendingName,
                                        attachmentUri = pendingUri?.toString().orEmpty()
                                    )
                                )
                                draftText = ""
                                pendingKind = AttachmentKind.NONE
                                pendingName = ""
                                pendingUri = null
                                if (target.equals("AI-000", ignoreCase = true) && txt.isNotEmpty()) {
                                    isAiBusy = true
                                    scope.launch {
                                        try {
                                            val reply = askActiveAi(txt)
                                            onAddMessage(
                                                ElminmanChatMsg(
                                                    peerNumber = target,
                                                    senderLabel = activeModelEntry?.platformName ?: "ELMINMAN AI",
                                                    isOutgoing = false,
                                                    text = reply
                                                )
                                            )
                                        } catch (e: CancellationException) {
                                            throw e
                                        } finally {
                                            isAiBusy = false
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("comm_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ElminmanCyanAccent)
                    }
                }
            }
        } else {
            var dialTarget by remember { mutableStateOf("") }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudCard(borderColor = StatusVerified.copy(alpha = 0.5f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader("Call Your AI Agent", Icons.Outlined.SmartToy, "VOICE AI")
                            Text(
                                "Active model: ${activeModelEntry?.platformName ?: "Google Gemini (Built-in)"} · Real-time voice via SpeechRecognizer + TTS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    isAiCall = true
                                    inCallWith = activeModelEntry?.platformName ?: "ELMINMAN AI"
                                    lastCallTranscript = ""
                                    lastAiReply = "Connected. Tap Speak to talk to me."
                                    voiceController.speak("ELMINMAN AI is connected. How can I help?")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_ai_call_button")
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Call AI Now")
                            }
                        }
                    }
                }
                item {
                    HudCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader("Call by 5/7-Digit Number or Link", Icons.Outlined.Call)
                            OutlinedTextField(
                                value = dialTarget,
                                onValueChange = { dialTarget = it },
                                label = { Text("5/7-digit number, phone #, or call link") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val clean = dialTarget.trim()
                                        if (clean.isNotEmpty()) {
                                            isAiCall = false
                                            inCallWith = clean
                                            onNotify("Opening call link session for $clean.")
                                        }
                                    },
                                    enabled = dialTarget.isNotBlank(),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Call Link") }
                                OutlinedButton(
                                    onClick = { onNotify(DeviceBridge.openDialer(context, dialTarget).message) },
                                    enabled = dialTarget.filter { it.isDigit() }.length >= 3,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Phone Dialer") }
                            }
                        }
                    }
                }
                if (callHistory.isNotEmpty()) {
                    item { SectionHeader("Recent Calls", Icons.Outlined.Call, "${callHistory.size}") }
                    items(callHistory, key = { it.id }) { rec ->
                        HudCard {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(ElminmanNavySurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (rec.isAiCall) Icons.Outlined.SmartToy else Icons.Outlined.Call,
                                        contentDescription = null,
                                        tint = if (rec.isAiCall) ElminmanCyanAccent else StatusVerified
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(rec.targetNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${rec.targetLabel} · ${rec.durationSec}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onNotify(DeviceBridge.shareText(context, "Call Link", rec.callUrl).message) }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share call link", tint = ElminmanBlueBright)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

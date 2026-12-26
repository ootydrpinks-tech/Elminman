package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.DeviceBridge
import com.example.core.VoiceController
import com.example.data.model.AuditSeverity
import com.example.ui.components.HudCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

@Composable
fun VoiceCallsScreen(
    voiceController: VoiceController,
    onBack: () -> Unit,
    onSendToMaster: (String) -> Unit,
    onLogAction: (String, String, String, AuditSeverity) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ttsReady by voiceController.ready.collectAsState()
    var transcript by remember { mutableStateOf("") }
    var speakSample by remember { mutableStateOf("Elminman Master Intelligence core is online and standing by.") }
    var dialNumber by remember { mutableStateOf("") }
    var showCallConfirm by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            transcript = spoken
            onLogAction("VOICE_INPUT", "Captured voice transcript (${spoken.length} chars)", "SUCCESS", AuditSeverity.INFO)
        }
    }

    val launchSpeech: () -> Unit = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your command to Elminman")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            onNotify("Speech recognition unavailable on this device.")
        }
    }

    val micPerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSpeech() else onNotify("Microphone permission denied.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Voice & Calls",
            subtitle = "On-device SpeechRecognizer, TTS & confirmed dialer",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagPill(if (ttsReady) "TTS READY" else "TTS INIT", if (ttsReady) StatusVerified else StatusWarning)
                            TagPill("ELEVENLABS OPTIONAL", ElminmanCyanAccent)
                        }
                        Text(
                            "Elminman uses native Android SpeechRecognizer & TextToSpeech directly. ElevenLabs is strictly optional and not required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val ok = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (ok) launchSpeech() else micPerm.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("voice_capture_button")
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Start Voice Command")
                        }
                        if (transcript.isNotBlank()) {
                            Text("Transcript: $transcript", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(
                                onClick = { onSendToMaster(transcript) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Send Transcript to Master AI")
                            }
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
                        Text("Spoken Response (Text-to-Speech)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = speakSample,
                            onValueChange = { speakSample = it },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { voiceController.speak(speakSample) },
                                enabled = ttsReady,
                                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.VolumeUp, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Speak")
                            }
                            OutlinedButton(
                                onClick = { voiceController.stop() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Stop")
                            }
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
                        Text("Confirmed Call Bridge (ACTION_DIAL)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Elminman never dials automatically. It opens your Android dialer only after you confirm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = dialNumber,
                            onValueChange = { dialNumber = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { showCallConfirm = true },
                            enabled = dialNumber.filter { it.isDigit() }.length >= 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_dialer_button")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Request Dialer Confirmation")
                        }
                    }
                }
            }
        }
    }

    if (showCallConfirm) {
        AlertDialog(
            onDismissRequest = { showCallConfirm = false },
            containerColor = ElminmanNavyHigh,
            title = { Text("Confirm Opening Dialer") },
            text = { Text("Open Android Phone Dialer with number '$dialNumber'? You will still confirm placing the call inside the Phone app.") },
            confirmButton = {
                Button(
                    onClick = {
                        val res = DeviceBridge.openDialer(context, dialNumber)
                        onNotify(res.message)
                        onLogAction("DIALER_OPENED", "Opened dialer intent", if (res.success) "CONFIRMED" else "FAILED", AuditSeverity.WARNING)
                        showCallConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary)
                ) { Text("Open Dialer") }
            },
            dismissButton = {
                TextButton(onClick = { showCallConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BrowserDeviceScreen(
    onBack: () -> Unit,
    onLogAction: (String, String, String, AuditSeverity) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var mapsQuery by remember { mutableStateOf("") }
    var browserUrl by remember { mutableStateOf("https://") }
    var emailTo by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Browser & Maps Bridge",
            subtitle = "Zero-permission native Android intents",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Google Maps Launcher", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Works immediately with zero Maps API key or broad location permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = mapsQuery,
                            onValueChange = { mapsQuery = it },
                            label = { Text("Place, address, or lat,lng") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("maps_query_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val r = DeviceBridge.openGoogleMapsSearch(context, mapsQuery)
                                    onNotify(r.message)
                                    onLogAction("MAPS_SEARCH", "Launched Maps search: ${mapsQuery.take(60)}", if (r.success) "CONFIRMED" else "FAILED", AuditSeverity.INFO)
                                },
                                enabled = mapsQuery.trim().isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Search")
                            }
                            OutlinedButton(
                                onClick = {
                                    val r = DeviceBridge.openGoogleMapsDirections(context, mapsQuery)
                                    onNotify(r.message)
                                    onLogAction("MAPS_DIRECTIONS", "Launched directions: ${mapsQuery.take(60)}", if (r.success) "CONFIRMED" else "FAILED", AuditSeverity.INFO)
                                },
                                enabled = mapsQuery.trim().isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Directions")
                            }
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
                        Text("Authorized Browser Agent", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = browserUrl,
                            onValueChange = { browserUrl = it },
                            label = { Text("Website URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val r = DeviceBridge.openBrowserUrl(context, browserUrl)
                                onNotify(r.message)
                                onLogAction("BROWSER_LAUNCH", "Opened URL: ${browserUrl.take(80)}", if (r.success) "CONFIRMED" else "FAILED", AuditSeverity.INFO)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open in System Browser")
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
                        Text("Draft Email (User Sends)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = emailTo,
                            onValueChange = { emailTo = it },
                            label = { Text("Recipient") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = emailSubject,
                            onValueChange = { emailSubject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = emailBody,
                            onValueChange = { emailBody = it },
                            label = { Text("Message Draft") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val r = DeviceBridge.composeEmail(context, emailTo, emailSubject, emailBody)
                                onNotify(r.message)
                                onLogAction("EMAIL_DRAFT", "Opened email draft composer", if (r.success) "CONFIRMED" else "FAILED", AuditSeverity.INFO)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Email Composer")
                        }
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Desktop & Accessibility Status", style = MaterialTheme.typography.titleSmall, color = ElminmanCyanAccent)
                        Text(
                            "Android apps cannot directly operate arbitrary desktop mice, keyboards, or bypass OS sandboxes. Install a dedicated Desktop Companion Agent (registered under Integrations) to grant scoped desktop control.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

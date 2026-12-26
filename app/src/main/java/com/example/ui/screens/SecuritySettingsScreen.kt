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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.SecurityGuard
import com.example.data.model.AgentMode
import com.example.data.model.AuditLog
import com.example.data.model.AuditSeverity
import com.example.data.model.LifecycleStatus
import com.example.data.model.Mission
import com.example.data.model.MissionStep
import com.example.ui.DataState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

@Composable
fun SecurityScreen(
    auditState: DataState<List<AuditLog>>,
    requireApproval: Boolean,
    onToggleRequireApproval: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var testSample by remember { mutableStateOf("") }
    var scanOutput by remember { mutableStateOf<String?>(null) }
    val logs = (auditState as? DataState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Security & Audit Logs",
            subtitle = "Zero-trust policy, secret guard & immutable trail",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Consequential Action Gate", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Require explicit approval before high-risk missions execute.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = requireApproval,
                            onCheckedChange = onToggleRequireApproval,
                            modifier = Modifier.testTag("security_approval_switch")
                        )
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Prompt-Injection & Secret Scanner", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = testSample,
                            onValueChange = { testSample = it },
                            placeholder = { Text("Paste untrusted text to inspect safely...") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val sec = SecurityGuard.scanForSecrets(testSample)
                                val inj = SecurityGuard.scanForPromptInjection(testSample)
                                scanOutput = if (sec.safe && inj.safe) {
                                    "Clean: no known secret or injection patterns detected."
                                } else {
                                    (sec.findings + inj.findings).joinToString("\n")
                                }
                            },
                            enabled = testSample.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Run Local Shield Scan")
                        }
                        scanOutput?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (it.startsWith("Clean")) StatusVerified else StatusWarning
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "IMMUTABLE AUDIT TRAIL (${logs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElminmanCyanAccent
                )
            }

            if (logs.isEmpty()) {
                item {
                    HudCard {
                        Text(
                            "Audit events will appear here automatically as you run missions, probes, and device actions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    val sevColor = when (AuditSeverity.fromRaw(log.severity)) {
                        AuditSeverity.CRITICAL -> StatusError
                        AuditSeverity.WARNING -> StatusWarning
                        AuditSeverity.INFO -> StatusVerified
                    }
                    HudCard {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TagPill(log.eventType, sevColor)
                                TagPill(log.outcome, ElminmanCyanAccent)
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Actor: ${log.actor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectsHistoryScreen(
    missionsState: DataState<List<Mission>>,
    stepsState: DataState<List<MissionStep>>,
    onBack: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    BackHandler(onBack = onBack)
    val missions = (missionsState as? DataState.Success)?.data.orEmpty()
    val steps = (stepsState as? DataState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Projects & Missions",
            subtitle = "Continuity history & verification ledger",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (missions.isEmpty()) {
                item {
                    HudCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No recorded missions yet", style = MaterialTheme.typography.titleMedium)
                            Button(
                                onClick = onOpenPlanner,
                                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary)
                            ) { Text("Plan First Mission") }
                        }
                    }
                }
            } else {
                items(missions, key = { it.id }) { m ->
                    val count = steps.count { it.missionId == m.id }
                    val done = steps.count { it.missionId == m.id && it.status == LifecycleStatus.TESTED.name }
                    HudCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TagPill("${m.mode} · $done/$count steps", ElminmanCyanAccent)
                                StatusBadge(LifecycleStatus.fromRaw(m.status))
                            }
                            Text(m.goal, style = MaterialTheme.typography.titleSmall)
                            if (m.summary.isNotBlank()) {
                                Text(
                                    m.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (m.verificationReport.isNotBlank()) {
                                Text(
                                    m.verificationReport,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusVerified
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
fun SettingsScreen(
    userEmail: String,
    activeMode: AgentMode,
    voiceAutoSpeak: Boolean,
    requireApproval: Boolean,
    onToggleVoiceAutoSpeak: (Boolean) -> Unit,
    onToggleRequireApproval: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Settings & Account",
            subtitle = "System preferences & workspace session",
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            if (isGuestMode) "GUEST WORKSPACE (NO ACCOUNT)" else "AUTHENTICATED ACCOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGuestMode) StatusWarning else ElminmanCyanAccent
                        )
                        Text(
                            if (isGuestMode) "Local Session Active" else userEmail.ifBlank { "Google User" },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (isGuestMode) {
                                "All AI, agent, lab, and MCP tools are unlocked locally. Sign in with Google anytime for cloud sync across devices and owner version management."
                            } else {
                                "Active mode: ${activeMode.label} · Primary engine: Gemini (Firebase AI Logic)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Speak Replies", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Play completed Master AI answers using Android TTS.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = voiceAutoSpeak, onCheckedChange = onToggleVoiceAutoSpeak)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require Action Confirmation", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Pause consequential missions for explicit approval.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = requireApproval, onCheckedChange = onToggleRequireApproval)
                        }
                    }
                }
            }

            item {
                HudCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Architecture Notes", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "• Gemini calls run through Firebase AI Logic with App Check — no GEMINI_API_KEY bundled in APK.\n• Third-party providers (OpenAI, Claude, DeepSeek, Vercel, ElevenLabs) require your own backend proxy & credentials.\n• Android OS security boundaries are strictly honored.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                if (isGuestMode) {
                    Button(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("guest_sign_in_button")
                    ) {
                        Text("Sign in with Google")
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = StatusError)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = StatusError)
                    }
                }
            }
        }
    }
}

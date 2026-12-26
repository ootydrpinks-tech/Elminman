package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.LifecycleStatus
import com.example.data.model.Mission
import com.example.data.model.MissionStep
import com.example.data.model.RiskLevel
import com.example.ui.DataState
import com.example.ui.MissionWorkbenchState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun MissionPlannerView(
    missionsState: DataState<List<Mission>>,
    stepsState: DataState<List<MissionStep>>,
    workbench: MissionWorkbenchState,
    onPlanMission: (String) -> Unit,
    onApproveMission: (Mission, List<MissionStep>) -> Unit,
    onDenyMission: (Mission) -> Unit,
    onExecuteStep: (Mission, MissionStep) -> Unit,
    onVerifyMission: (Mission, List<MissionStep>) -> Unit
) {
    var goalText by remember { mutableStateOf("") }
    var pendingApprovalTarget by remember { mutableStateOf<Pair<Mission, List<MissionStep>>?>(null) }

    val missions = (missionsState as? DataState.Success)?.data.orEmpty()
    val allSteps = (stepsState as? DataState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudCard(borderColor = ElminmanBluePrimary.copy(alpha = 0.6f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Autonomous Workflow Engine",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Understand -> Plan -> Delegate -> Execute -> Verify -> Report",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElminmanCyanAccent
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        placeholder = { Text("Enter a multi-step objective...") },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElminmanCyanAccent,
                            unfocusedBorderColor = ElminmanNavyOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mission_goal_input")
                    )
                    Button(
                        onClick = {
                            if (goalText.trim().length >= 3) {
                                onPlanMission(goalText.trim())
                                goalText = ""
                            }
                        },
                        enabled = !workbench.isPlanning && goalText.trim().length >= 3,
                        colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mission_plan_button")
                    ) {
                        if (workbench.isPlanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Planning with Gemini...")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Decompose & Delegate")
                        }
                    }
                    workbench.statusBanner?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = StatusVerified)
                    }
                    workbench.error?.let {
                        Surface(
                            color = StatusErrorBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusError,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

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
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = ElminmanCyanAccent,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("No active missions", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Enter a goal above to generate a specialist-delegated execution plan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(missions, key = { it.id }) { mission ->
                val steps = allSteps.filter { it.missionId == mission.id }
                MissionDetailCard(
                    mission = mission,
                    steps = steps,
                    executingStepId = workbench.executingStepId,
                    verifyingMissionId = workbench.isVerifyingMissionId,
                    onRequestApproval = { pendingApprovalTarget = mission to steps },
                    onExecuteStep = { step -> onExecuteStep(mission, step) },
                    onVerify = { onVerifyMission(mission, steps) }
                )
            }
        }
    }

    pendingApprovalTarget?.let { (mission, steps) ->
        AlertDialog(
            onDismissRequest = { pendingApprovalTarget = null },
            containerColor = ElminmanNavyHigh,
            icon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = StatusWarning) },
            title = { Text("Authorize Consequential Action") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(mission.goal, style = MaterialTheme.typography.titleSmall)
                    Text(
                        mission.approvalReason.ifBlank { "This mission was flagged as requiring explicit approval." },
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApproveMission(mission, steps)
                        pendingApprovalTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary)
                ) {
                    Text("Approve")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDenyMission(mission)
                        pendingApprovalTarget = null
                    }
                ) {
                    Text("Deny", color = StatusError)
                }
            }
        )
    }
}

@Composable
private fun MissionDetailCard(
    mission: Mission,
    steps: List<MissionStep>,
    executingStepId: String?,
    verifyingMissionId: String?,
    onRequestApproval: () -> Unit,
    onExecuteStep: (MissionStep) -> Unit,
    onVerify: () -> Unit
) {
    val riskColor = when (RiskLevel.fromRaw(mission.riskLevel)) {
        RiskLevel.HIGH -> StatusError
        RiskLevel.MEDIUM -> StatusWarning
        RiskLevel.LOW -> StatusVerified
    }
    val awaitingGate = mission.requiresApproval && mission.approvalStatus == ApprovalStatus.PENDING.name

    HudCard(
        borderColor = if (awaitingGate) StatusWarning.copy(alpha = 0.7f) else ElminmanNavyOutline
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill(mission.mode, ElminmanCyanAccent)
                    TagPill("${mission.riskLevel} RISK", riskColor)
                }
                StatusBadge(LifecycleStatus.fromRaw(mission.status))
            }

            Text(
                mission.goal,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (mission.summary.isNotBlank()) {
                Text(
                    mission.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (awaitingGate) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Approval required: ${mission.approvalReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusWarning
                        )
                        Button(
                            onClick = onRequestApproval,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = ElminmanNavyVoid)
                            Spacer(Modifier.width(6.dp))
                            Text("Review & Authorize", color = ElminmanNavyVoid)
                        }
                    }
                }
            }

            steps.forEachIndexed { index, step ->
                val isRunning = executingStepId == step.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElminmanNavyVoid.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ElminmanNavyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${index + 1}. ${step.assignedAgent}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElminmanCyanAccent
                            )
                            StatusBadge(LifecycleStatus.fromRaw(step.status))
                        }
                        Text(step.title, style = MaterialTheme.typography.titleSmall)
                        if (step.requiredTool.isNotBlank()) {
                            Text(
                                "Tool: ${step.requiredTool}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (step.output.isNotBlank()) {
                            Text(
                                step.output,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else if (!awaitingGate) {
                            OutlinedButton(
                                onClick = { onExecuteStep(step) },
                                enabled = executingStepId == null,
                                modifier = Modifier.height(48.dp)
                            ) {
                                if (isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Running specialist...")
                                } else {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Execute Step")
                                }
                            }
                        }
                    }
                }
            }

            if (steps.any { it.output.isNotBlank() }) {
                OutlinedButton(
                    onClick = onVerify,
                    enabled = verifyingMissionId == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (verifyingMissionId == mission.id) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying...")
                    } else {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Run Independent Verification")
                    }
                }
            }

            if (mission.verificationReport.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElminmanNavyHigh,
                    border = BorderStroke(1.dp, StatusVerified.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = StatusVerified, modifier = Modifier.size(16.dp))
                            Text("VERIFICATION REPORT", style = MaterialTheme.typography.labelSmall, color = StatusVerified)
                        }
                        Text(mission.verificationReport, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

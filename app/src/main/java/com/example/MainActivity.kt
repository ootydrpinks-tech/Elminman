package com.example

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontFamily
import com.example.core.DeviceBridge
import com.example.core.VoiceController
import com.example.core.configureAppCheck
import com.example.data.ai.ElminmanAiEngine
import com.example.data.ai.ElminmanPlatformAi
import com.example.data.mcp.McpClient
import com.example.data.model.EcosystemLocalStore
import com.example.data.model.LifecycleStatus
import com.example.data.model.MemoryType
import com.example.data.repository.ElminmanRepository
import com.example.data.repository.PlatformRepository
import com.example.ui.DataState
import com.example.ui.ElminmanViewModel
import com.example.ui.PlatformViewModel
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.ApiVaultScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutoImproveScreen
import com.example.ui.screens.BrowserDeviceScreen
import com.example.ui.screens.CloudMcpKitScreen
import com.example.ui.screens.CodingLabScreen
import com.example.ui.screens.CouncilSynthesizerScreen
import com.example.ui.screens.CustomAiCreatorScreen
import com.example.ui.screens.ElminmanCallsMessagingScreen
import com.example.ui.screens.ElminmanGmailScreen
import com.example.ui.screens.ElminmanYoutubeScreen
import com.example.ui.screens.GoogleHubScreen
import com.example.ui.screens.GoogleMapsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntegrationsScreen
import com.example.ui.screens.MasterAiScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OwnerVersionsScreen
import com.example.ui.screens.PlatformHubScreen
import com.example.ui.screens.PluginsSkillsScreen
import com.example.ui.screens.ProjectsHistoryScreen
import com.example.ui.screens.QuizCreatorScreen
import com.example.ui.screens.RoboticsScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemHubScreen
import com.example.ui.screens.VoiceCallsScreen
import com.example.ui.screens.WebVaultScreen
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.ElminmanTextPrimary
import com.example.ui.theme.ElminmanTextSecondary
import com.example.ui.theme.ElminmanTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    NavTab("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab("master_ai", "Master AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab("agents", "Agents", Icons.Filled.Hub, Icons.Outlined.Hub),
    NavTab("memory", "Memory", Icons.Filled.Memory, Icons.Outlined.Memory),
    NavTab("system", "System", Icons.Filled.Tune, Icons.Outlined.Tune),
)

class MainActivity : ComponentActivity() {
    private var pendingContinueCode by mutableStateOf<String?>(null)
    private var pendingCallNumber by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute before setContent, ViewModels, or Firebase calls to supply App Check debug token.
        configureAppCheck(this, intent)
        handleDeepLink(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ElminmanNavyVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ElminmanNavyDeep.toArgb())
        )

        setContent {
            ElminmanTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ElminmanNavyVoid
                ) {
                    ElminmanRoot(
                        pendingContinueCode = pendingContinueCode,
                        pendingCallNumber = pendingCallNumber,
                        onContinueCodeConsumed = { pendingContinueCode = null },
                        onCallNumberConsumed = { pendingCallNumber = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        val segments = data.pathSegments
        when {
            data.scheme == "elminman" && data.host == "continue" -> {
                data.lastPathSegment?.takeIf { it.length >= 3 }?.let { pendingContinueCode = it }
            }
            data.scheme == "https" && segments.size >= 2 && segments[0] == "continue" -> {
                segments[1].takeIf { it.length >= 3 }?.let { pendingContinueCode = it }
            }
            data.scheme == "https" && segments.size >= 2 && segments[0] == "call" -> {
                segments[1].filter { it.isDigit() }.takeIf { it.length >= 5 }?.let { pendingCallNumber = it }
            }
        }
    }
}

@Composable
private fun ElminmanRoot(
    pendingContinueCode: String?,
    pendingCallNumber: String?,
    onContinueCodeConsumed: () -> Unit,
    onCallNumberConsumed: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showAuthScreen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val next = auth.currentUser
            currentUser = next
            if (next != null) {
                showAuthScreen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        showAuthScreen && user == null -> AuthScreen(
            onAuthSuccess = {
                showAuthScreen = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueWithoutAccount = {
                showAuthScreen = false
            }
        )
        user != null -> key(user.uid) {
            ElminmanWorkspace(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                isEmailVerified = user.isEmailVerified,
                isGuestMode = false,
                onRequestSignIn = { showAuthScreen = true },
                pendingContinueCode = pendingContinueCode,
                pendingCallNumber = pendingCallNumber,
                onContinueCodeConsumed = onContinueCodeConsumed,
                onCallNumberConsumed = onCallNumberConsumed
            )
        }
        else -> key("elminman_always_open") {
            ElminmanWorkspace(
                currentUserId = "guest_local",
                userEmail = "",
                isEmailVerified = false,
                isGuestMode = true,
                onRequestSignIn = { showAuthScreen = true },
                pendingContinueCode = pendingContinueCode,
                pendingCallNumber = pendingCallNumber,
                onContinueCodeConsumed = onContinueCodeConsumed,
                onCallNumberConsumed = onCallNumberConsumed
            )
        }
    }
}

@Composable
private fun ElminmanWorkspace(
    currentUserId: String,
    userEmail: String,
    isEmailVerified: Boolean,
    isGuestMode: Boolean,
    onRequestSignIn: () -> Unit,
    pendingContinueCode: String?,
    pendingCallNumber: String?,
    onContinueCodeConsumed: () -> Unit,
    onCallNumberConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceController = remember(context) { VoiceController(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val ecosystemStore = remember(context) { EcosystemLocalStore(context) }
    var apiCredentials by remember { mutableStateOf(ecosystemStore.loadCredentials()) }
    var selectedModelId by remember { mutableStateOf(ecosystemStore.getSelectedModelId()) }
    var mediaPosts by remember { mutableStateOf(ecosystemStore.loadMediaPosts()) }
    var mailMessages by remember { mutableStateOf(ecosystemStore.loadMail()) }
    var myElminmanNumber by remember { mutableStateOf(ecosystemStore.getOrCreateUserNumber(7)) }
    var commMessages by remember { mutableStateOf(ecosystemStore.loadMessages()) }
    var callHistory by remember { mutableStateOf(ecosystemStore.loadCallHistory()) }
    var savedPlaces by remember { mutableStateOf(ecosystemStore.loadSavedPlaces()) }
    var savedQuizzes by remember { mutableStateOf(ecosystemStore.loadQuizzes()) }
    var showContinueDialogUrl by remember { mutableStateOf<String?>(null) }
    var incomingCallPeer by remember { mutableStateOf("") }
    val sessionAiEngine = remember { ElminmanAiEngine() }

    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val viewModel: ElminmanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = if (isGuestMode) {
                    null
                } else {
                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                }
                ElminmanViewModel(
                    repository = ElminmanRepository(db),
                    aiEngine = ElminmanAiEngine(),
                    mcpClient = McpClient(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val platformViewModel: PlatformViewModel = viewModel(
        key = "platform_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = if (isGuestMode) {
                    null
                } else {
                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                }
                PlatformViewModel(
                    repository = PlatformRepository(db),
                    platformAi = ElminmanPlatformAi(),
                    mcpClient = McpClient(),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    isEmailVerified = isEmailVerified,
                    onAuditLog = viewModel::logDeviceAction
                )
            }
        }
    )

    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val prefsState by viewModel.preferences.collectAsStateWithLifecycle()
    val agentsState by viewModel.agents.collectAsStateWithLifecycle()
    val missionsState by viewModel.missions.collectAsStateWithLifecycle()
    val stepsState by viewModel.missionSteps.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memories.collectAsStateWithLifecycle()
    val connectorsState by viewModel.connectors.collectAsStateWithLifecycle()
    val auditState by viewModel.auditLogs.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isChatBusy by viewModel.isChatBusy.collectAsStateWithLifecycle()
    val workbench by viewModel.missionWorkbench.collectAsStateWithLifecycle()
    val codingState by viewModel.codingState.collectAsStateWithLifecycle()
    val roboticsState by viewModel.roboticsState.collectAsStateWithLifecycle()
    val probingId by viewModel.probingConnectorId.collectAsStateWithLifecycle()
    val activeCustomAiName by viewModel.activeCustomAiName.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val customAisState by platformViewModel.customAis.collectAsStateWithLifecycle()
    val pluginsState by platformViewModel.plugins.collectAsStateWithLifecycle()
    val skillsState by platformViewModel.skills.collectAsStateWithLifecycle()
    val improvementsState by platformViewModel.improvements.collectAsStateWithLifecycle()
    val webSitesState by platformViewModel.webSites.collectAsStateWithLifecycle()
    val cloudServersState by platformViewModel.cloudServers.collectAsStateWithLifecycle()
    val handoffsState by platformViewModel.handoffSessions.collectAsStateWithLifecycle()
    val appVersionsState by platformViewModel.appVersions.collectAsStateWithLifecycle()
    val isCouncilRunning by platformViewModel.isCouncilRunning.collectAsStateWithLifecycle()
    val councilResult by platformViewModel.councilResult.collectAsStateWithLifecycle()
    val isEvaluating by platformViewModel.isEvaluating.collectAsStateWithLifecycle()
    val probingServerId by platformViewModel.probingServerId.collectAsStateWithLifecycle()
    val activeAgentId by platformViewModel.activeAgentId.collectAsStateWithLifecycle()
    val activeSessionId by platformViewModel.activeSessionId.collectAsStateWithLifecycle()
    val generatedToken by platformViewModel.generatedToken.collectAsStateWithLifecycle()
    val latestHandoff by platformViewModel.latestHandoff.collectAsStateWithLifecycle()
    val platformToast by platformViewModel.toastMessage.collectAsStateWithLifecycle()

    val prefs = (prefsState as? DataState.Success)?.data
    val voiceAutoSpeak = prefs?.voiceAutoSpeak ?: false
    val requireApproval = prefs?.requireApprovalForActions ?: true

    var currentRoute by remember { mutableStateOf("home") }
    var masterAiInitialTab by remember { mutableIntStateOf(0) }
    var improvePrefillTitle by remember { mutableStateOf("") }
    var improvePrefillContent by remember { mutableStateOf("") }
    val isTopLevel = remember(currentRoute) { primaryTabs.any { it.route == currentRoute } }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(platformToast) {
        val msg = platformToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            platformViewModel.clearToast()
        }
    }

    LaunchedEffect(pendingContinueCode) {
        if (!pendingContinueCode.isNullOrBlank()) {
            platformViewModel.restoreHandoffByCode(pendingContinueCode) { restored ->
                viewModel.restoreHandoffContext(
                    title = restored.title,
                    modeId = restored.mode,
                    goal = restored.goalSnapshot,
                    summary = restored.transcriptSummary
                )
                masterAiInitialTab = 0
                currentRoute = "master_ai"
            }
            onContinueCodeConsumed()
        }
    }

    LaunchedEffect(pendingCallNumber) {
        if (!pendingCallNumber.isNullOrBlank()) {
            incomingCallPeer = pendingCallNumber
            currentRoute = "elminman_calls"
            onCallNumberConsumed()
        }
    }

    LaunchedEffect(latestHandoff?.code) {
        val url = latestHandoff?.continueUrl
        if (!url.isNullOrBlank()) {
            showContinueDialogUrl = url
        }
    }

    val createGlobalContinueLink: (title: String, summary: String) -> Unit = { title, summary ->
        val latestGoal = (missionsState as? DataState.Success)?.data?.firstOrNull()?.goal.orEmpty()
        platformViewModel.createContinueLink(title, activeMode, latestGoal, summary)
    }

    val signOutAction: () -> Unit = {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                }
            }
        }
    }

    val navigateTo: (String) -> Unit = { target ->
        if (target == "master_ai") masterAiInitialTab = 0
        currentRoute = target
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = ElminmanNavyVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        containerColor = ElminmanNavyDeep,
                        contentColor = ElminmanTextPrimary
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElminmanCyanAccent,
                                    selectedTextColor = ElminmanCyanAccent,
                                    indicatorColor = ElminmanBluePrimary.copy(alpha = 0.28f),
                                    unselectedIconColor = ElminmanTextSecondary,
                                    unselectedTextColor = ElminmanTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = ElminmanNavyDeep,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElminmanCyanAccent,
                                    selectedTextColor = ElminmanCyanAccent,
                                    indicatorColor = ElminmanBluePrimary.copy(alpha = 0.28f),
                                    unselectedIconColor = ElminmanTextSecondary,
                                    unselectedTextColor = ElminmanTextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentRoute) {
                        "home" -> HomeScreen(
                            userEmail = userEmail,
                            activeMode = activeMode,
                            agentsState = agentsState,
                            missionsState = missionsState,
                            memoriesState = memoriesState,
                            connectorsState = connectorsState,
                            onModeSelected = viewModel::setMode,
                            onLaunchGoal = { goal ->
                                masterAiInitialTab = 1
                                currentRoute = "master_ai"
                                viewModel.planAndCreateMission(goal)
                            },
                            onNavigateRoute = navigateTo,
                            isGuestMode = isGuestMode,
                            onRequestSignIn = onRequestSignIn,
                            onCreateContinueLink = {
                                val transcript = messages.takeLast(4).joinToString("\n") {
                                    "${if (it.isUser) "User" else it.agentName}: ${it.text.take(200)}"
                                }
                                createGlobalContinueLink("ELMINMAN Workspace", transcript)
                            }
                        )
                        "master_ai" -> MasterAiScreen(
                            activeMode = activeMode,
                            messages = messages,
                            isChatBusy = isChatBusy,
                            voiceAutoSpeak = voiceAutoSpeak,
                            voiceController = voiceController,
                            missionsState = missionsState,
                            stepsState = stepsState,
                            workbench = workbench,
                            initialTab = masterAiInitialTab,
                            activeCustomAiName = activeCustomAiName,
                            onClearCustomAi = {
                                viewModel.clearCustomAi()
                                platformViewModel.setActiveAgentId("elminman-master")
                            },
                            onOpenCouncil = { currentRoute = "council" },
                            onOpenPluginsSkills = { currentRoute = "plugins_skills" },
                            onOpenCustomAi = { currentRoute = "custom_ai" },
                            onOpenQuiz = { currentRoute = "quiz_creator" },
                            onOpenMaps = { currentRoute = "google_maps" },
                            onGenerateContinueLink = {
                                val transcript = messages.takeLast(6).joinToString("\n") {
                                    "${if (it.isUser) "User" else it.agentName}: ${it.text.take(280)}"
                                }
                                createGlobalContinueLink("Chat Handoff", transcript)
                            },
                            onSelfEvaluate = { title, content ->
                                improvePrefillTitle = title
                                improvePrefillContent = content
                                currentRoute = "auto_improve"
                            },
                            onSendMessage = viewModel::sendMasterMessage,
                            onPlanMission = viewModel::planAndCreateMission,
                            onApproveMission = viewModel::approveMission,
                            onDenyMission = viewModel::denyMission,
                            onExecuteStep = viewModel::executeMissionStep,
                            onVerifyMission = viewModel::verifyMission,
                            onNotify = viewModel::notifyMessage
                        )
                        "agents" -> AgentsScreen(
                            agentsState = agentsState,
                            onToggleAgent = viewModel::toggleAgent,
                            onCreateAgent = viewModel::addCustomAgent
                        )
                        "memory" -> MemoryScreen(
                            memoriesState = memoriesState,
                            onAddMemory = viewModel::addMemory,
                            onDeleteMemory = viewModel::deleteMemory
                        )
                        "system" -> SystemHubScreen(onOpenRoute = navigateTo)
                        "models" -> IntegrationsScreen(
                            onlyAiProviders = true,
                            connectorsState = connectorsState,
                            probingConnectorId = probingId,
                            onBack = { currentRoute = "system" },
                            onProbeConnector = viewModel::probeConnector,
                            onAddConnector = viewModel::addConnector,
                            onDeleteConnector = viewModel::deleteConnector
                        )
                        "integrations" -> IntegrationsScreen(
                            onlyAiProviders = false,
                            connectorsState = connectorsState,
                            probingConnectorId = probingId,
                            onBack = { currentRoute = "system" },
                            onProbeConnector = viewModel::probeConnector,
                            onAddConnector = viewModel::addConnector,
                            onDeleteConnector = viewModel::deleteConnector
                        )
                        "robotics" -> RoboticsScreen(
                            state = roboticsState,
                            onBack = { currentRoute = "system" },
                            onGenerate = viewModel::generateRobotics,
                            onNotify = viewModel::notifyMessage
                        )
                        "coding" -> CodingLabScreen(
                            state = codingState,
                            onBack = { currentRoute = "system" },
                            onGenerate = viewModel::generateCode,
                            onNotify = viewModel::notifyMessage
                        )
                        "voice_calls" -> VoiceCallsScreen(
                            voiceController = voiceController,
                            onBack = { currentRoute = "system" },
                            onSendToMaster = { spoken ->
                                masterAiInitialTab = 0
                                currentRoute = "master_ai"
                                viewModel.sendMasterMessage(
                                    spoken,
                                    null,
                                    if (voiceAutoSpeak) ({ r -> voiceController.speak(r) }) else null
                                )
                            },
                            onLogAction = viewModel::logDeviceAction,
                            onNotify = viewModel::notifyMessage
                        )
                        "browser_device" -> BrowserDeviceScreen(
                            onBack = { currentRoute = "system" },
                            onLogAction = viewModel::logDeviceAction,
                            onNotify = viewModel::notifyMessage
                        )
                        "projects" -> ProjectsHistoryScreen(
                            missionsState = missionsState,
                            stepsState = stepsState,
                            onBack = { currentRoute = "system" },
                            onOpenPlanner = {
                                masterAiInitialTab = 1
                                currentRoute = "master_ai"
                            }
                        )
                        "security" -> SecurityScreen(
                            auditState = auditState,
                            requireApproval = requireApproval,
                            onToggleRequireApproval = viewModel::toggleRequireApproval,
                            onBack = { currentRoute = "system" }
                        )
                        "settings" -> SettingsScreen(
                            userEmail = userEmail,
                            activeMode = activeMode,
                            voiceAutoSpeak = voiceAutoSpeak,
                            requireApproval = requireApproval,
                            onToggleVoiceAutoSpeak = viewModel::toggleVoiceAutoSpeak,
                            onToggleRequireApproval = viewModel::toggleRequireApproval,
                            onSignOut = signOutAction,
                            onBack = { currentRoute = "system" },
                            isGuestMode = isGuestMode,
                            onRequestSignIn = onRequestSignIn
                        )
                        "platform_hub" -> PlatformHubScreen(
                            isVerifiedOwner = platformViewModel.isVerifiedOwner,
                            customAiCount = (customAisState as? DataState.Success)?.data?.size ?: 0,
                            pluginsCount = (pluginsState as? DataState.Success)?.data?.size ?: 0,
                            skillsCount = (skillsState as? DataState.Success)?.data?.size ?: 0,
                            sitesCount = (webSitesState as? DataState.Success)?.data?.size ?: 0,
                            serversCount = (cloudServersState as? DataState.Success)?.data?.size ?: 0,
                            onOpenRoute = navigateTo,
                            onBack = { currentRoute = "home" }
                        )
                        "plugins_skills" -> PluginsSkillsScreen(
                            skillsState = skillsState,
                            pluginsState = pluginsState,
                            onCreateSkill = platformViewModel::createSkill,
                            onToggleSkill = platformViewModel::toggleSkill,
                            onDeleteSkill = platformViewModel::deleteSkill,
                            onCreatePlugin = platformViewModel::createPlugin,
                            onTogglePlugin = platformViewModel::togglePlugin,
                            onDeletePlugin = platformViewModel::deletePlugin,
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "custom_ai" -> CustomAiCreatorScreen(
                            customAisState = customAisState,
                            skillsState = skillsState,
                            pluginsState = pluginsState,
                            onCreateCustomAi = platformViewModel::createCustomAi,
                            onDeleteCustomAi = platformViewModel::deleteCustomAi,
                            onLaunchCustomAi = { ai ->
                                val skillsList = (skillsState as? DataState.Success)?.data.orEmpty()
                                val skillRules = skillsList
                                    .filter { it.enabled && it.name in ai.attachedSkills }
                                    .joinToString("\n") { "- ${it.name}: ${it.instructions}" }
                                val directive = buildString {
                                    appendLine("You are ${ai.name}. ${ai.tagline}")
                                    appendLine(ai.systemPrompt)
                                    if (skillRules.isNotBlank()) {
                                        appendLine("\nAttached Skills:\n$skillRules")
                                    }
                                    if (ai.attachedPlugins.isNotEmpty()) {
                                        appendLine("\nAttached Plugin references (do not fake unavailable calls): ${ai.attachedPlugins.joinToString()}")
                                    }
                                }.trim()
                                platformViewModel.setActiveAgentId(ai.id)
                                viewModel.activateCustomAi(ai.name, directive, ai.mode)
                                masterAiInitialTab = 0
                                currentRoute = "master_ai"
                            },
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "council" -> CouncilSynthesizerScreen(
                            isRunning = isCouncilRunning,
                            result = councilResult,
                            onRunCouncil = { query ->
                                val memContext = (memoriesState as? DataState.Success)?.data.orEmpty()
                                    .take(5).joinToString("\n") { "- ${it.title}: ${it.content.take(150)}" }
                                platformViewModel.runCouncil(query, activeMode, memContext)
                            },
                            onSaveToMemory = { title, content ->
                                viewModel.addMemory(title, content, MemoryType.DECISION, LifecycleStatus.TESTED, "Council")
                            },
                            onSendToAutoImprove = { title, content ->
                                improvePrefillTitle = title
                                improvePrefillContent = content
                                currentRoute = "auto_improve"
                            },
                            onNotify = platformViewModel::notify,
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "auto_improve" -> AutoImproveScreen(
                            improvementsState = improvementsState,
                            isEvaluating = isEvaluating,
                            prefillTitle = improvePrefillTitle,
                            prefillContent = improvePrefillContent,
                            onEvaluate = platformViewModel::evaluateAndSaveImprovement,
                            onApproveAsSkill = platformViewModel::approveImprovementAsSkill,
                            onSaveToMemory = { proposal ->
                                val saved = viewModel.addMemory(
                                    title = proposal.targetTitle,
                                    content = proposal.suggestedUpgrade,
                                    type = MemoryType.DECISION,
                                    status = LifecycleStatus.CONFIRMED,
                                    area = "Auto-Improve"
                                )
                                if (saved) {
                                    platformViewModel.markImprovementConfirmed(proposal.id)
                                }
                            },
                            onDismissProposal = platformViewModel::dismissImprovement,
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "web_vault" -> WebVaultScreen(
                            sitesState = webSitesState,
                            onSaveSite = platformViewModel::saveWebSite,
                            onDeleteSite = platformViewModel::deleteWebSite,
                            onNotify = platformViewModel::notify,
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "cloud_mcp_kit" -> CloudMcpKitScreen(
                            serversState = cloudServersState,
                            handoffsState = handoffsState,
                            probingServerId = probingServerId,
                            activeAgentId = activeAgentId,
                            activeSessionId = activeSessionId,
                            activeSkills = (skillsState as? DataState.Success)?.data.orEmpty()
                                .filter { it.enabled }.map { it.name },
                            generatedToken = generatedToken,
                            latestHandoff = latestHandoff,
                            onAddServer = platformViewModel::addCloudServer,
                            onProbeServer = platformViewModel::probeCloudServer,
                            onDeleteServer = platformViewModel::deleteCloudServer,
                            onGenerateToken = platformViewModel::generateEphemeralToken,
                            onClearToken = platformViewModel::clearEphemeralToken,
                            onCreateContinueLink = { title ->
                                val latestGoal = (missionsState as? DataState.Success)?.data?.firstOrNull()?.goal.orEmpty()
                                val transcript = messages.takeLast(6).joinToString("\n") {
                                    "${if (it.isUser) "User" else it.agentName}: ${it.text.take(280)}"
                                }
                                platformViewModel.createContinueLink(title, activeMode, latestGoal, transcript)
                            },
                            onRestoreCode = { code ->
                                platformViewModel.restoreHandoffByCode(code) { restored ->
                                    viewModel.restoreHandoffContext(
                                        title = restored.title,
                                        modeId = restored.mode,
                                        goal = restored.goalSnapshot,
                                        summary = restored.transcriptSummary
                                    )
                                    masterAiInitialTab = 0
                                    currentRoute = "master_ai"
                                }
                            },
                            onNotify = platformViewModel::notify,
                            onBack = { currentRoute = "platform_hub" }
                        )
                        "owner_versions" -> OwnerVersionsScreen(
                            userEmail = userEmail,
                            isVerifiedOwner = platformViewModel.isVerifiedOwner,
                            versionsState = appVersionsState,
                            onCreateVersion = platformViewModel::createAppVersion,
                            onUpdateStatus = platformViewModel::updateAppVersionStatus,
                            onDeleteVersion = platformViewModel::deleteAppVersion,
                            onBack = { currentRoute = "platform_hub" },
                            isGuestMode = isGuestMode,
                            onRequestSignIn = onRequestSignIn
                        )
                        "google_maps" -> GoogleMapsScreen(
                            savedPlaces = savedPlaces,
                            onAddPlace = { label, query ->
                                val next = listOf(com.example.data.model.SavedMapPlace(label = label, query = query)) + savedPlaces
                                savedPlaces = next
                                ecosystemStore.saveSavedPlaces(next)
                            },
                            onDeletePlace = { id ->
                                val next = savedPlaces.filterNot { it.id == id }
                                savedPlaces = next
                                ecosystemStore.saveSavedPlaces(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "google_hub" -> GoogleHubScreen(
                            onOpenRoute = navigateTo,
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "quiz_creator" -> QuizCreatorScreen(
                            savedQuizzes = savedQuizzes,
                            aiEngine = sessionAiEngine,
                            onSaveQuiz = { quiz ->
                                val next = listOf(quiz) + savedQuizzes
                                savedQuizzes = next
                                ecosystemStore.saveQuizzes(next)
                            },
                            onDeleteQuiz = { id ->
                                val next = savedQuizzes.filterNot { it.id == id }
                                savedQuizzes = next
                                ecosystemStore.saveQuizzes(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "elminman_youtube" -> ElminmanYoutubeScreen(
                            posts = mediaPosts,
                            aiEngine = sessionAiEngine,
                            onPublishPost = { post ->
                                val next = listOf(post) + mediaPosts
                                mediaPosts = next
                                ecosystemStore.saveMediaPosts(next)
                            },
                            onLikePost = { id ->
                                val next = mediaPosts.map { if (it.id == id) it.copy(likes = it.likes + 1) else it }
                                mediaPosts = next
                                ecosystemStore.saveMediaPosts(next)
                            },
                            onDeletePost = { id ->
                                val next = mediaPosts.filterNot { it.id == id }
                                mediaPosts = next
                                ecosystemStore.saveMediaPosts(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "elminman_gmail" -> ElminmanGmailScreen(
                            messages = mailMessages,
                            userEmail = userEmail,
                            aiEngine = sessionAiEngine,
                            onSaveMail = { mail ->
                                val next = listOf(mail) + mailMessages
                                mailMessages = next
                                ecosystemStore.saveMail(next)
                            },
                            onDeleteMail = { id ->
                                val next = mailMessages.filterNot { it.id == id }
                                mailMessages = next
                                ecosystemStore.saveMail(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "elminman_calls" -> ElminmanCallsMessagingScreen(
                            myNumber = myElminmanNumber,
                            messages = commMessages,
                            callHistory = callHistory,
                            activeModelEntry = apiCredentials.firstOrNull { it.id == selectedModelId },
                            aiEngine = sessionAiEngine,
                            voiceController = voiceController,
                            initialPeerNumber = incomingCallPeer,
                            onRegenerateNumber = { digits ->
                                myElminmanNumber = ecosystemStore.regenerateUserNumber(digits)
                                viewModel.notifyMessage("Generated new $digits-digit ELMINMAN number: $myElminmanNumber")
                            },
                            onAddMessage = { msg ->
                                val next = commMessages + msg
                                commMessages = next
                                ecosystemStore.saveMessages(next)
                            },
                            onLogCall = { rec ->
                                val next = listOf(rec) + callHistory
                                callHistory = next
                                ecosystemStore.saveCallHistory(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                        "api_vault" -> ApiVaultScreen(
                            entries = apiCredentials,
                            selectedModelId = selectedModelId,
                            onSelectModel = { id ->
                                selectedModelId = id
                                ecosystemStore.setSelectedModelId(id)
                            },
                            onSaveEntry = { entry ->
                                val exists = apiCredentials.any { it.id == entry.id }
                                val next = if (exists) apiCredentials.map { if (it.id == entry.id) entry else it }
                                else apiCredentials + entry
                                apiCredentials = next
                                ecosystemStore.saveCredentials(next)
                            },
                            onDeleteEntry = { id ->
                                val next = apiCredentials.filterNot { it.id == id }
                                apiCredentials = next
                                ecosystemStore.saveCredentials(next)
                            },
                            onCreateContinueLink = createGlobalContinueLink,
                            onNotify = viewModel::notifyMessage,
                            onBack = { currentRoute = "home" }
                        )
                    }
                }
            }
        }

        showContinueDialogUrl?.let { url ->
            AlertDialog(
                onDismissRequest = { showContinueDialogUrl = null },
                title = { Text("Fresh Continue Link Ready") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            url,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = ElminmanCyanAccent
                        )
                        Text(
                            "Every tap generates a brand-new /continue/ code linked to your preview URL. Open in any browser or restore inside ELMINMAN.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.notifyMessage(DeviceBridge.copyToClipboard(context, "Continue Link", url).message) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Copy") }
                            OutlinedButton(
                                onClick = { viewModel.notifyMessage(DeviceBridge.shareText(context, "Continue on ELMINMAN", url).message) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Share") }
                        }
                        Button(
                            onClick = { viewModel.notifyMessage(DeviceBridge.openBrowserUrl(context, url).message) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open in Browser") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showContinueDialogUrl = null }) { Text("Done") }
                }
            )
        }
    }
}

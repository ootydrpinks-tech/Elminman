package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AgentMode(
    val id: String,
    val label: String,
    val tagline: String,
    val systemDirective: String
) {
    JARVIS(
        "JARVIS",
        "JARVIS",
        "Strategic command & orchestration",
        "Operate as ELMINMAN in JARVIS mode: calm, precise, concise, proactive master coordinator. Address goals methodically with executive clarity."
    ),
    FRIDAY(
        "FRIDAY",
        "FRIDAY",
        "Tactical diagnostics & rapid action",
        "Operate as ELMINMAN in FRIDAY mode: crisp tactical diagnostics, risk spotting, quick execution checklists, and sharp situational awareness."
    ),
    AUTONOMOUS(
        "AUTONOMOUS",
        "Autonomous",
        "Plan -> Delegate -> Verify loop",
        "Operate as ELMINMAN in Autonomous mode: decompose objectives into verifiable sub-tasks, assign specialist agents, highlight required permissions, and validate outputs."
    ),
    RESEARCH(
        "RESEARCH",
        "Research",
        "Deep analysis & structured briefs",
        "Operate as ELMINMAN in Research mode: synthesize structured briefs, compare trade-offs, state assumptions explicitly, and never fabricate citations or live web lookups."
    ),
    DEVELOPER(
        "DEVELOPER",
        "Developer",
        "Full-stack software & debugging",
        "Operate as ELMINMAN in Developer mode: produce complete, modular, production-ready code with clear architecture, error handling, and verification steps."
    ),
    BUSINESS(
        "BUSINESS",
        "Business",
        "Automation & operations strategy",
        "Operate as ELMINMAN in Business mode: optimize workflows, customer operations, cost/ROI, and practical automation plans."
    ),
    SCIENTIST(
        "SCIENTIST",
        "Scientist",
        "Hypothesis-driven rigor",
        "Operate as ELMINMAN in Scientist mode: formulate testable hypotheses, quantify variables, identify edge cases, and validate claims rigorously."
    ),
    TEACHER(
        "TEACHER",
        "Teacher",
        "Step-by-step guided mastery",
        "Operate as ELMINMAN in Teacher mode: explain clearly from first principles with concrete examples suitable for mobile learners."
    ),
    ROBOTICS(
        "ROBOTICS",
        "Robotics",
        "ESP32, Arduino & embedded systems",
        "Operate as ELMINMAN in Robotics mode: provide verified wiring pinouts, power safety checks, Arduino/MicroPython/ESP32 firmware, and sensor calibration steps."
    ),
    CREATIVE(
        "CREATIVE",
        "Creative",
        "Design, media & content direction",
        "Operate as ELMINMAN in Creative mode: craft distinctive visual concepts, UX flows, scripts, and media direction."
    ),
    EXECUTIVE(
        "EXECUTIVE",
        "Executive",
        "High-leverage decisions & briefs",
        "Operate as ELMINMAN in Executive mode: distill complex ecosystems into clear decisions, owners, timelines, and risks."
    );

    companion object {
        fun fromId(raw: String?): AgentMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: JARVIS
    }
}

enum class LifecycleStatus(val label: String) {
    CONFIRMED("Confirmed"),
    PROPOSED("Proposed"),
    IN_DEVELOPMENT("In Dev"),
    TESTED("Tested"),
    DEPLOYED("Deployed"),
    FAILED("Failed"),
    AWAITING_AUTHORIZATION("Awaiting Auth");

    companion object {
        fun fromRaw(raw: String?): LifecycleStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PROPOSED
    }
}

enum class RiskLevel {
    LOW, MEDIUM, HIGH;

    companion object {
        fun fromRaw(raw: String?): RiskLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOW
    }
}

enum class ApprovalStatus {
    NOT_REQUIRED, PENDING, APPROVED, DENIED;

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_REQUIRED
    }
}

enum class MemoryType(val label: String) {
    LONG_TERM("Long-Term"),
    SHORT_TERM("Short-Term"),
    DECISION("Decision"),
    CONFIG("Config"),
    TASK("Task"),
    ROBOTICS("Robotics");

    companion object {
        fun fromRaw(raw: String?): MemoryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LONG_TERM
    }
}

enum class ConnectorType(val label: String) {
    MCP_SERVER("MCP Server"),
    AI_PROVIDER("AI Provider"),
    GOOGLE_MAPS("Google Maps"),
    VOICE_OPTIONAL("Voice (Optional)"),
    DEVICE_COMPANION("Device Companion"),
    WEBHOOK("Webhook"),
    DEPLOYMENT("Deployment");

    companion object {
        fun fromRaw(raw: String?): ConnectorType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MCP_SERVER
    }
}

enum class AuditSeverity {
    INFO, WARNING, CRITICAL;

    companion object {
        fun fromRaw(raw: String?): AuditSeverity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreference(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeMode: String = AgentMode.JARVIS.id,
    val activeProvider: String = "GEMINI_FIREBASE",
    val voiceAutoSpeak: Boolean = false,
    val requireApprovalForActions: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentDefinition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = "",
    val category: String = "",
    val systemPrompt: String = "",
    val capabilities: List<String> = emptyList(),
    val status: String = LifecycleStatus.CONFIRMED.name,
    val enabled: Boolean = true,
    val builtIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Mission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goal: String = "",
    val summary: String = "",
    val mode: String = AgentMode.JARVIS.id,
    val provider: String = "GEMINI_FIREBASE",
    val modelUsed: String = "gemini-4-hydrogen",
    val riskLevel: String = RiskLevel.LOW.name,
    val requiresApproval: Boolean = false,
    val approvalReason: String = "",
    val approvalStatus: String = ApprovalStatus.NOT_REQUIRED.name,
    val status: String = LifecycleStatus.PROPOSED.name,
    val verificationReport: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionStep(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missionId: String = "",
    val stepOrder: Long = 0L,
    val title: String = "",
    val assignedAgent: String = "",
    val requiredTool: String = "",
    val verificationCriteria: String = "",
    val output: String = "",
    val status: String = LifecycleStatus.PROPOSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val memoryType: String = MemoryType.LONG_TERM.name,
    val status: String = LifecycleStatus.CONFIRMED.name,
    val area: String = "Core Brain",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConnectorRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val connectorType: String = ConnectorType.MCP_SERVER.name,
    val endpointUrl: String = "",
    val description: String = "",
    val connectionStatus: String = LifecycleStatus.PROPOSED.name,
    val credentialHint: String = "",
    val lastProbeMessage: String = "",
    val lastLatencyMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val severity: String = AuditSeverity.INFO.name,
    val actor: String = "",
    val summary: String = "",
    val outcome: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val agentName: String = "ELMINMAN",
    val modeLabel: String = "",
    val isError: Boolean = false,
    val isStreaming: Boolean = false,
    val hasImage: Boolean = false
)

data class PlannedStepDraft(
    val title: String,
    val assignedAgent: String,
    val requiredTool: String,
    val verificationCriteria: String
)

data class MissionPlanDraft(
    val summary: String,
    val riskLevel: RiskLevel,
    val requiresApproval: Boolean,
    val approvalReason: String,
    val steps: List<PlannedStepDraft>
)

data class RoboticsBoardTemplate(
    val id: String,
    val name: String,
    val mcu: String,
    val voltage: String,
    val wireless: String,
    val highlights: List<String>,
    val starterPinout: String
)

object ElminmanCatalog {
    val roboticsBoards = listOf(
        RoboticsBoardTemplate(
            id = "esp32",
            name = "ESP32 DevKit V1",
            mcu = "Dual-Core Xtensa LX6 @ 240MHz",
            voltage = "3.3V Logic / 5V USB",
            wireless = "Wi-Fi + BLE 4.2",
            highlights = listOf("I2C SDA=21 SCL=22", "PWM Motors GPIO 25/26/27", "ADC1 GPIO 32-39"),
            starterPinout = "VCC: 3.3V (do NOT feed 5V to GPIO)\nI2C: SDA=GPIO21, SCL=GPIO22\nUART2: RX=GPIO16, TX=GPIO17\nMotor Driver L298N: IN1=25, IN2=26, ENA=27\nUltrasonic HC-SR04: TRIG=5, ECHO=18 (use voltage divider)"
        ),
        RoboticsBoardTemplate(
            id = "esp8266",
            name = "ESP8266 NodeMCU",
            mcu = "Tensilica L106 @ 80/160MHz",
            voltage = "3.3V Logic / 5V Vin",
            wireless = "Wi-Fi 802.11 b/g/n",
            highlights = listOf("I2C D2(SDA) D1(SCL)", "Single ADC A0 (0-1V/3.3V)", "Low-power IoT telemetry"),
            starterPinout = "I2C: SDA=D2 (GPIO4), SCL=D1 (GPIO5)\nRelay / LED: D5 (GPIO14)\nServo PWM: D6 (GPIO12)\nAvoid pulling D3/D4/D8 wrong at boot"
        ),
        RoboticsBoardTemplate(
            id = "arduino",
            name = "Arduino Uno / Nano",
            mcu = "ATmega328P @ 16MHz",
            voltage = "5V Logic",
            wireless = "External HC-05 / NRF24",
            highlights = listOf("6 PWM pins (3,5,6,9,10,11)", "I2C A4(SDA) A5(SCL)", "5V Sensor native"),
            starterPinout = "I2C: SDA=A4, SCL=A5\nSPI: MOSI=11, MISO=12, SCK=13, SS=10\nMotor PWM: ENA=5, ENB=6\nUltrasonic: TRIG=9, ECHO=8"
        ),
        RoboticsBoardTemplate(
            id = "rpi",
            name = "Raspberry Pi 4 / 5",
            mcu = "Quad-Core ARM Cortex-A72/A76",
            voltage = "3.3V GPIO (5V USB-C PSU)",
            wireless = "Wi-Fi 5/6 + BLE 5.0",
            highlights = listOf("ROS 2 / Python / OpenCV", "Camera CSI & USB Coral", "40-pin BCM header"),
            starterPinout = "I2C1: SDA=GPIO2 (Pin 3), SCL=GPIO3 (Pin 5)\nUART: TX=GPIO14 (Pin 8), RX=GPIO15 (Pin 10)\nPWM: GPIO12, GPIO13, GPIO18, GPIO19\nUse external motor driver power rail!"
        )
    )

    val defaultAgents = listOf(
        AgentSeed("master_agent", "Master Agent", "Global orchestrator & final reviewer", "Core", "Coordinate all specialist agents, enforce safety gates, synthesize verified outcomes, and never fabricate completed actions.", listOf("Planning", "Delegation", "Verification", "Synthesis")),
        AgentSeed("research_agent", "Research Agent", "Source analysis & technical synthesis", "Intelligence", "Analyze complex topics systematically, separate verified facts from assumptions, and structure concise executive reports.", listOf("Briefs", "Trade-offs", "Fact Checking")),
        AgentSeed("coding_agent", "Coding Agent", "Software architecture & debugging", "Engineering", "Write modular, clean, tested code in Kotlin, Python, JavaScript, HTML/CSS, C++, and MicroPython with edge-case handling.", listOf("Kotlin", "Python", "JS/TS", "C++")),
        AgentSeed("website_agent", "Website Builder", "Responsive web apps & deployment prep", "Engineering", "Architect accessible mobile-first web apps, semantic HTML/CSS/JS, and Vercel deployment checklists.", listOf("HTML/CSS", "Web Apps", "Vercel Prep")),
        AgentSeed("app_builder", "App Builder", "Android Jetpack Compose & mobile UX", "Engineering", "Design Material 3 Compose architectures, ViewModels, navigation, permissions, and adaptive layouts.", listOf("Compose", "MVVM", "Material 3")),
        AgentSeed("robotics_agent", "Robotics Agent", "Autonomous bots, motors & control loops", "Hardware", "Design ESP32/ESP8266/Arduino/Raspberry Pi robotics systems, PID loops, telemetry, and safe power architectures.", listOf("ESP32", "Arduino", "PID", "ROS 2")),
        AgentSeed("electronics_agent", "Electronics Agent", "Wiring, sensors & voltage safety", "Hardware", "Verify pinouts, voltage-level shifting, current budgets, pull-up resistors, and PCB sensor integration.", listOf("Pinouts", "Sensors", "Power Safety")),
        AgentSeed("security_agent", "Security Agent", "Zero-trust audits & injection defense", "Safety", "Audit permissions, secret hygiene, prompt-injection exposure, and least-privilege constraints before action execution.", listOf("Secret Scan", "Permissions", "Audits")),
        AgentSeed("business_agent", "Business Agent", "Workflow automation & operations", "Operations", "Map customer journeys, business automations, KPIs, and lean operational SOPs.", listOf("SOPs", "Automation", "Strategy")),
        AgentSeed("creative_agent", "Creative Agent", "Brand, media & UX direction", "Design", "Develop visual concepts, video scripts, content outlines, and crisp product copy.", listOf("UI Concept", "Scripts", "Copy")),
        AgentSeed("data_agent", "Data Agent", "Metrics, schemas & pipelines", "Intelligence", "Structure JSON schemas, database models, telemetry logs, and data quality validations.", listOf("Schemas", "Analytics", "SQL/NoSQL")),
        AgentSeed("automation_agent", "Automation Agent", "Triggers, schedules & connectors", "Operations", "Design multi-step workflows across MCP servers, webhooks, APIs, and safe retry policies.", listOf("MCP", "Webhooks", "Retries")),
        AgentSeed("testing_agent", "Testing Agent", "QA, failure recovery & verification", "Safety", "Produce test plans, boundary cases, failure-recovery procedures, and post-execution verification checklists.", listOf("QA Plans", "Recovery", "Self-Eval")),
        AgentSeed("planning_agent", "Planning Agent", "Goal decomposition & critical path", "Core", "Break ambiguous goals into clear, sequenced, dependency-aware tasks with verification gates.", listOf("Roadmaps", "Milestones", "Risks")),
        AgentSeed("memory_agent", "Memory Agent", "Project continuity & knowledge hygiene", "Core", "Organize durable project decisions, configs, and tasks while rejecting secrets and stale notes.", listOf("Continuity", "Decisions", "Tagging")),
        AgentSeed("browser_voice", "Browser & Voice Agent", "Device intents, speech & Maps links", "Companion", "Prepare authorized Android intents (Google Maps, browser URLs, email drafts, dialer) and concise spoken outputs.", listOf("Maps Intent", "TTS/STT", "URLs")),
        AgentSeed("model_discovery", "Model Discovery", "Multi-provider adapter evaluation", "Core", "Compare AI providers (Gemini, OpenAI, Claude, DeepSeek), latency/cost trade-offs, and integration readiness.", listOf("Gemini", "OpenAI", "Claude", "DeepSeek"))
    )

    val defaultConnectors = listOf(
        ConnectorSeed(
            id = "gemini_firebase",
            name = "Google Gemini (Firebase AI Logic)",
            type = ConnectorType.AI_PROVIDER,
            endpointUrl = "firebase://ai-logic/gemini-4-hydrogen",
            description = "Primary verified intelligence core with gemini-4-hydrogen + gemini-3.5-flash-lite failover. Secured by App Check; zero API key required.",
            status = LifecycleStatus.CONFIRMED,
            credentialHint = "Managed by Firebase App Check"
        ),
        ConnectorSeed(
            id = "android_companion",
            name = "Elminman Android Companion Bridge",
            type = ConnectorType.DEVICE_COMPANION,
            endpointUrl = "android-intent://local-device",
            description = "Zero-permission native Android intents for Google Maps, Browser, Phone Dialer (with confirmation), Email Compose, Share, and TTS/STT.",
            status = LifecycleStatus.CONFIRMED,
            credentialHint = "OS Intent permissions enforced"
        ),
        ConnectorSeed(
            id = "google_maps_mcp",
            name = "Google Maps Platform & MCP",
            type = ConnectorType.GOOGLE_MAPS,
            endpointUrl = "https://maps.googleapis.com/maps/api",
            description = "Maps search & directions work now via native Google Maps intents. Supply your own Maps MCP Server URL or Maps API key (backend proxy recommended) for programmatic geocoding/places.",
            status = LifecycleStatus.PROPOSED,
            credentialHint = "Configure backend Maps API key or MCP URL"
        ),
        ConnectorSeed(
            id = "openai_adapter",
            name = "OpenAI Provider Adapter",
            type = ConnectorType.AI_PROVIDER,
            endpointUrl = "https://api.openai.com/v1/chat/completions",
            description = "Modular adapter slot for GPT models. Keep keys on a secure backend proxy — never store keys in ordinary memory.",
            status = LifecycleStatus.AWAITING_AUTHORIZATION,
            credentialHint = "Requires user-supplied OPENAI_API_KEY via proxy"
        ),
        ConnectorSeed(
            id = "claude_adapter",
            name = "Anthropic Claude Adapter",
            type = ConnectorType.AI_PROVIDER,
            endpointUrl = "https://api.anthropic.com/v1/messages",
            description = "Modular adapter slot for Claude models. Ready for server-side credential injection.",
            status = LifecycleStatus.AWAITING_AUTHORIZATION,
            credentialHint = "Requires user-supplied ANTHROPIC_API_KEY via proxy"
        ),
        ConnectorSeed(
            id = "deepseek_adapter",
            name = "DeepSeek Adapter",
            type = ConnectorType.AI_PROVIDER,
            endpointUrl = "https://api.deepseek.com/chat/completions",
            description = "Modular adapter slot for DeepSeek reasoning & coding models.",
            status = LifecycleStatus.AWAITING_AUTHORIZATION,
            credentialHint = "Requires user-supplied DEEPSEEK_API_KEY via proxy"
        ),
        ConnectorSeed(
            id = "elevenlabs_optional",
            name = "ElevenLabs Voice (Optional)",
            type = ConnectorType.VOICE_OPTIONAL,
            endpointUrl = "https://api.elevenlabs.io/v1",
            description = "Strictly optional voice agent integration. Elminman already runs natural Android SpeechRecognizer + TextToSpeech without ElevenLabs.",
            status = LifecycleStatus.AWAITING_AUTHORIZATION,
            credentialHint = "Optional — not required"
        ),
        ConnectorSeed(
            id = "desktop_companion",
            name = "Desktop Companion Agent",
            type = ConnectorType.DEVICE_COMPANION,
            endpointUrl = "",
            description = "Future local companion daemon for approved desktop workflows, terminal tasks, and IDE automation with OS-level permission prompts.",
            status = LifecycleStatus.PROPOSED,
            credentialHint = "External companion binary required"
        ),
        ConnectorSeed(
            id = "vercel_deploy",
            name = "Vercel Deployment Connector",
            type = ConnectorType.DEPLOYMENT,
            endpointUrl = "https://api.vercel.com/v9/projects",
            description = "Optional web project deployment integration for Website Builder outputs.",
            status = LifecycleStatus.AWAITING_AUTHORIZATION,
            credentialHint = "Requires Vercel token via backend"
        )
    )
}

data class AgentSeed(
    val id: String,
    val name: String,
    val role: String,
    val category: String,
    val systemPrompt: String,
    val capabilities: List<String>
)

data class ConnectorSeed(
    val id: String,
    val name: String,
    val type: ConnectorType,
    val endpointUrl: String,
    val description: String,
    val status: LifecycleStatus,
    val credentialHint: String
)

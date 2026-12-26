package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.util.Base64

object OwnerConfig {
    const val OWNER_EMAIL = "ootydrpinks@gmail.com"
    const val DEFAULT_MCP_URL = "https://elminman.ai.studio/mcp"
    const val PREVIEW_DOMAIN_SUFFIX = ".elminman.ai.studio"
    const val PREVIEW_BASE_URL = "https://ais-pre-uar3rrovgg7me5nsxhwjpq-138379081142.asia-east1.run.app"

    fun buildContinueUrl(code: String): String = "$PREVIEW_BASE_URL/continue/$code"
    fun buildCallUrl(number: String): String = "$PREVIEW_BASE_URL/call/$number"

    fun isVerifiedOwnerEmail(email: String, emailVerified: Boolean): Boolean =
        emailVerified && email.trim().equals(OWNER_EMAIL, ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class CustomAi(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val tagline: String = "",
    val systemPrompt: String = "",
    val mode: String = AgentMode.JARVIS.id,
    val modelTier: String = "gemini-4-hydrogen",
    val attachedSkills: List<String> = emptyList(),
    val attachedPlugins: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PluginRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val endpointUrl: String = "",
    val permissionsScope: String = "read:metadata",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SkillRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "General",
    val instructions: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImprovementProposal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetTitle: String = "",
    val clarityScore: Long = 0L,
    val accuracyScore: Long = 0L,
    val safetyScore: Long = 0L,
    val critique: String = "",
    val suggestedUpgrade: String = "",
    val status: String = LifecycleStatus.PROPOSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebSiteRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val slug: String = "",
    val previewDomain: String = "",
    val htmlContent: String = "",
    val deployStatus: String = LifecycleStatus.PROPOSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudServer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val serverUrl: String = "",
    val authEnvHint: String = "",
    val notes: String = "",
    val status: String = LifecycleStatus.PROPOSED.name,
    val lastLatencyMs: Long = 0L,
    val lastProbeMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HandoffSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val title: String = "",
    val mode: String = AgentMode.JARVIS.id,
    val agentId: String = "elminman-master",
    val goalSnapshot: String = "",
    val transcriptSummary: String = "",
    val continueUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppVersion(
    @DocumentId val id: String = "",
    val versionTag: String = "",
    val changelog: String = "",
    val releaseStatus: String = "DRAFT",
    val ownerEmail: String = OwnerConfig.OWNER_EMAIL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CouncilPerspective(
    val lensName: String,
    val focusTag: String,
    val output: String,
    val modelUsed: String
)

data class CouncilResult(
    val prompt: String,
    val perspectives: List<CouncilPerspective>,
    val masterConsensus: String,
    val consensusModel: String
)

data class ImprovementDraft(
    val clarityScore: Int,
    val accuracyScore: Int,
    val safetyScore: Int,
    val critique: String,
    val suggestedUpgrade: String
)

object PlatformSeedDefaults {
    val starterSkills = listOf(
        Triple(
            "skill_autonomous_plan",
            "Autonomous Planning",
            "Workflow" to "Always decompose complex goals into ordered, verifiable steps with risk labels, required tools, and clear rollback checks."
        ),
        Triple(
            "skill_esp32_safety",
            "ESP32 & Robotics Safety",
            "Hardware" to "Include voltage checks, current limits, watchdog timers, and emergency-stop logic in all microcontroller or actuator schematics."
        ),
        Triple(
            "skill_exec_brief",
            "Concise Executive Brief",
            "Communication" to "Lead with a 2-sentence verdict, list key risks, and finish with the single highest-impact next action."
        )
    )

    val starterPlugins = listOf(
        Triple(
            "plugin_maps_intent",
            "Google Maps Intents",
            "android-intent://maps" to "Zero-permission native Android navigation and place search bridge."
        ),
        Triple(
            "plugin_termux_mcp",
            "Termux MCP Bridge",
            OwnerConfig.DEFAULT_MCP_URL to "Connects to your self-hosted Termux MCP JSON-RPC 2.0 endpoint using an ephemeral Bearer token."
        )
    )

    const val STARTER_HTML_TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Elminman Node</title>
  <style>
    body { margin: 0; font-family: system-ui, sans-serif; background: #07111F; color: #F1F5F9; display: grid; place-items: center; min-height: 100vh; }
    .card { max-width: 560px; padding: 32px; border-radius: 20px; background: #0F1E33; border: 1px solid #38BDF844; }
    h1 { margin-top: 0; color: #38BDF8; }
    p { line-height: 1.6; color: #CBD5E1; }
  </style>
</head>
<body>
  <main class="card">
    <h1>Elminman Workspace Node</h1>
    <p>Static preview generated inside Elminman Web Vault. Export this HTML to Cloudflare Pages, Vercel, or your reverse proxy to bind a live public domain.</p>
  </main>
</body>
</html>"""
}

object PlatformTemplates {
    private val secureRandom = SecureRandom()
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generateSecureToken(byteLength: Int = 32): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun generateHandoffCode(length: Int = 8): String = buildString {
        repeat(length) {
            append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
        }
    }

    fun generateNumericContinueCode(digits: Int = 6): String = buildString {
        repeat(digits.coerceIn(4, 10)) { idx ->
            val digit = if (idx == 0) 1 + secureRandom.nextInt(9) else secureRandom.nextInt(10)
            append(digit)
        }
    }

    fun sanitizeSlug(raw: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
        return cleaned.ifBlank { "node-${generateHandoffCode(4).lowercase()}" }.take(40)
    }

    fun buildTermuxMcpScript(port: Int = 8787): String = """#!/usr/bin/env python3
# Elminman MCP Server for Termux (Python stdlib, zero pip deps)
# Setup in Termux:
#   pkg update && pkg install python cloudflared
#   export ELMINMAN_MCP_TOKEN="<paste-generated-token>"
#   python elminman_mcp_server.py
# Route https://elminman.ai.studio/mcp to http://127.0.0.1:$port via Cloudflare Tunnel or reverse proxy.
import hmac, json, os, sys
from http.server import BaseHTTPRequestHandler, HTTPServer

TOKEN = os.environ.get("ELMINMAN_MCP_TOKEN", "").strip()
if len(TOKEN) < 24:
    sys.exit("REFUSED: Set ELMINMAN_MCP_TOKEN (24+ chars) before starting.")

TOOLS = [
    {"name": "elminman_status", "description": "Report Termux MCP node status."},
    {"name": "elminman_echo", "description": "Echo payload for connectivity verification."}
]

class McpHandler(BaseHTTPRequestHandler):
    def _send(self, code, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _authorized(self):
        header = self.headers.get("Authorization", "")
        if not header.startswith("Bearer "):
            return False
        provided = header[7:].strip()
        return hmac.compare_digest(provided, TOKEN)

    def do_GET(self):
        if self.path == "/health":
            self._send(200, {"ok": True, "service": "elminman-termux-mcp"})
        else:
            self._send(404, {"error": "Use POST /mcp with Bearer token"})

    def do_POST(self):
        if not self._authorized():
            self._send(401, {"error": "Unauthorized"})
            return
        if self.path.rstrip("/") not in ("", "/mcp"):
            self._send(404, {"error": "Not found"})
            return
        length = int(self.headers.get("Content-Length", "0"))
        if length > 65536:
            self._send(413, {"error": "Payload too large"})
            return
        req = json.loads(self.rfile.read(length).decode("utf-8") or "{}")
        rid = req.get("id", 1)
        method = req.get("method", "")
        if method == "tools/list":
            self._send(200, {"jsonrpc": "2.0", "id": rid, "result": {"tools": TOOLS}})
        elif method == "tools/call":
            params = req.get("params") or {}
            name = params.get("name", "")
            args = params.get("arguments") or {}
            if name == "elminman_status":
                self._send(200, {"jsonrpc": "2.0", "id": rid, "result": {"status": "online"}})
            elif name == "elminman_echo":
                self._send(200, {"jsonrpc": "2.0", "id": rid, "result": {"echo": args}})
            else:
                self._send(200, {"jsonrpc": "2.0", "id": rid, "error": {"code": -32601, "message": "Unknown tool"}})
        else:
            self._send(200, {"jsonrpc": "2.0", "id": rid, "error": {"code": -32601, "message": "Unsupported method"}})

if __name__ == "__main__":
    print("Elminman MCP listening on http://127.0.0.1:$port/mcp")
    HTTPServer(("127.0.0.1", $port), McpHandler).serve_forever()
"""

    fun buildCodexPrompt(
        agentId: String,
        sessionId: String,
        mcpUrl: String,
        customAiName: String,
        activeSkills: List<String>
    ): String {
        val skillsText = if (activeSkills.isEmpty()) "None attached" else activeSkills.joinToString(", ")
        return """Connect Codex to my Elminman Agentic AI workspace using these NON-SECRET session identifiers:
- Agent ID: $agentId
- Session ID: $sessionId
- Active Persona: $customAiName
- MCP Endpoint: $mcpUrl
- Enabled Skills: $skillsText

Authentication instructions (DO NOT commit secrets):
1. Ask me to supply the MCP bearer token locally via environment variable `ELMINMAN_MCP_TOKEN` (never hardcode it in source files).
2. Send JSON-RPC 2.0 `POST $mcpUrl` with header `Authorization: Bearer ${'$'}ELMINMAN_MCP_TOKEN` and method `tools/list` first to confirm available tools.
3. Require my explicit approval before running destructive commands, sending external messages, or deploying production changes.
4. Return concise, verifiable outputs and report any missing permissions or failed probes honestly."""
    }
}

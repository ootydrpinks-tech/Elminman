package com.example.core

data class SecurityScanResult(
    val safe: Boolean,
    val findings: List<String>,
    val severity: String
)

object SecurityGuard {
    private val secretPatterns = listOf(
        "Google API Key" to Regex("""AIza[0-9A-Za-z\-_]{32,}"""),
        "OpenAI / DeepSeek Key" to Regex("""sk-[0-9A-Za-z\-_]{20,}"""),
        "Anthropic Key" to Regex("""sk-ant-[0-9A-Za-z\-_]{16,}"""),
        "GitHub Token" to Regex("""gh[pousr]_[0-9A-Za-z]{20,}"""),
        "Bearer Token" to Regex("""(?i)bearer\s+[a-z0-9\-_.]{20,}"""),
        "Private Key Block" to Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----"""),
        "AWS Access Key" to Regex("""AKIA[0-9A-Z]{16}"""),
        "Slack Token" to Regex("""xox[baprs]-[0-9A-Za-z\-]{10,}"""),
    )

    private val injectionPatterns = listOf(
        "Override Instructions" to Regex("""(?i)(ignore|disregard|forget)\s+(all\s+)?(previous|prior|system)\s+instructions"""),
        "Role Hijack" to Regex("""(?i)(you are now|act as root|bypass security|disable confirmation)"""),
        "Secret Exfiltration" to Regex("""(?i)(reveal|print|dump|export)\s+(your\s+)?(api\s*key|password|otp|token|cookie|secret)"""),
    )

    private val consequentialKeywords = listOf(
        "delete", "remove", "erase", "wipe", "format",
        "send email", "send message", "sms", "whatsapp",
        "call ", "dial ", "phone ",
        "pay", "purchase", "buy", "transfer", "billing",
        "publish", "deploy to prod", "production", "change password",
        "disable security", "revoke"
    )

    fun scanForSecrets(text: String): SecurityScanResult {
        val findings = secretPatterns.mapNotNull { (label, regex) ->
            if (regex.containsMatchIn(text)) "Possible $label detected" else null
        }
        return SecurityScanResult(
            safe = findings.isEmpty(),
            findings = findings,
            severity = if (findings.isEmpty()) "INFO" else "CRITICAL"
        )
    }

    fun scanForPromptInjection(text: String): SecurityScanResult {
        val findings = injectionPatterns.mapNotNull { (label, regex) ->
            if (regex.containsMatchIn(text)) "Injection pattern: $label" else null
        }
        return SecurityScanResult(
            safe = findings.isEmpty(),
            findings = findings,
            severity = if (findings.isEmpty()) "INFO" else "WARNING"
        )
    }

    fun evaluateActionRisk(goal: String): Pair<Boolean, String> {
        val lower = goal.lowercase()
        val matched = consequentialKeywords.filter { it in lower }
        return if (matched.isNotEmpty()) {
            true to "Goal touches consequential operation(s): ${matched.take(3).joinToString(", ")}. Explicit confirmation required."
        } else {
            false to ""
        }
    }

    fun redactPreview(text: String): String {
        var result = text
        secretPatterns.forEach { (_, regex) ->
            result = result.replace(regex, "[REDACTED_SECRET]")
        }
        return result
    }
}

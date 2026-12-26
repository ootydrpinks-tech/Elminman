package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder
import java.util.Locale

data class BridgeActionResult(
    val success: Boolean,
    val message: String
)

object DeviceBridge {

    fun openGoogleMapsSearch(context: Context, query: String): BridgeActionResult {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return BridgeActionResult(false, "Enter a place, address, or coordinates.")
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val geoUri = Uri.parse("geo:0,0?q=$encoded")
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        return launchExternalUri(context, geoUri, fallbackUri = webUri, label = "Google Maps")
    }

    fun openGoogleMapsDirections(context: Context, destination: String): BridgeActionResult {
        val cleaned = destination.trim()
        if (cleaned.isEmpty()) return BridgeActionResult(false, "Enter a destination.")
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val navUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encoded")
        return launchExternalUri(context, navUri, label = "Google Maps Directions")
    }

    fun openBrowserUrl(context: Context, rawUrl: String): BridgeActionResult {
        val normalized = normalizeHttpsUrl(rawUrl)
            ?: return BridgeActionResult(false, "Provide a valid http:// or https:// URL.")
        return launchExternalUri(context, Uri.parse(normalized), label = "Browser")
    }

    fun openDialer(context: Context, phoneNumber: String): BridgeActionResult {
        val sanitized = phoneNumber.filter { it.isDigit() || it in "+#*()-" }.trim()
        if (sanitized.length < 3) return BridgeActionResult(false, "Enter a valid phone number.")
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            BridgeActionResult(true, "Opened phone dialer for $sanitized. User confirms call.")
        } catch (e: Exception) {
            BridgeActionResult(false, "No dialer available: ${e.localizedMessage}")
        }
    }

    fun composeEmail(
        context: Context,
        recipient: String,
        subject: String,
        body: String
    ): BridgeActionResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                if (recipient.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient.trim()))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Send via Email"))
            BridgeActionResult(true, "Opened email composer for user review.")
        } catch (e: Exception) {
            BridgeActionResult(false, "No email app available: ${e.localizedMessage}")
        }
    }

    fun shareText(context: Context, title: String, text: String): BridgeActionResult {
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            BridgeActionResult(true, "Opened system share sheet.")
        } catch (e: Exception) {
            BridgeActionResult(false, "Share failed: ${e.localizedMessage}")
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): BridgeActionResult {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            BridgeActionResult(true, "Copied $label to clipboard.")
        } catch (e: Exception) {
            BridgeActionResult(false, "Copy failed: ${e.localizedMessage}")
        }
    }

    fun normalizeHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val uri = Uri.parse(withScheme)
            if (uri.host.isNullOrBlank()) null else withScheme
        } catch (_: Exception) {
            null
        }
    }

    private fun launchExternalUri(
        context: Context,
        primaryUri: Uri,
        fallbackUri: Uri? = null,
        label: String
    ): BridgeActionResult {
        val intent = Intent(Intent.ACTION_VIEW, primaryUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            BridgeActionResult(true, "Launched $label.")
        } catch (e: Exception) {
            if (fallbackUri != null) {
                try {
                    val fallback = Intent(Intent.ACTION_VIEW, fallbackUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                    BridgeActionResult(true, "Launched $label in browser.")
                } catch (fe: Exception) {
                    BridgeActionResult(false, "Unable to open $label: ${fe.localizedMessage}")
                }
            } else {
                BridgeActionResult(false, "Unable to open $label: ${e.localizedMessage}")
            }
        }
    }
}

class VoiceController(context: Context) {
    private var tts: TextToSpeech? = null
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    _ready.value = true
                } else {
                    Log.w("VoiceController", "TextToSpeech init status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e("VoiceController", "Failed to initialize TextToSpeech", e)
        }
    }

    fun speak(text: String) {
        if (!_ready.value) return
        val clean = text
            .replace(Regex("```[\\s\\S]*?```"), "Code block omitted.")
            .replace(Regex("[#*_`]"), "")
            .take(1200)
        if (clean.isBlank()) return
        _speaking.value = true
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "elminman_utterance")
    }

    fun stop() {
        tts?.stop()
        _speaking.value = false
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        _ready.value = false
        _speaking.value = false
    }
}

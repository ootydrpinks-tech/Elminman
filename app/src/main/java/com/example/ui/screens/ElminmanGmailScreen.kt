package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DeviceBridge
import com.example.data.ai.ElminmanAiEngine
import com.example.data.model.AgentMode
import com.example.data.model.ElminmanMailMessage
import com.example.data.model.MailFolder
import com.example.ui.components.HudCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyDeep
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ElminmanGmailScreen(
    messages: List<ElminmanMailMessage>,
    userEmail: String,
    aiEngine: ElminmanAiEngine,
    onSaveMail: (ElminmanMailMessage) -> Unit,
    onDeleteMail: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tabIndex by remember { mutableIntStateOf(0) } // 0=Inbox, 1=Sent, 2=Drafts, 3=Compose
    var toField by remember { mutableStateOf("") }
    var subjectField by remember { mutableStateOf("") }
    var bodyField by remember { mutableStateOf("") }
    var attachmentUri by remember { mutableStateOf<Uri?>(null) }
    var attachmentName by remember { mutableStateOf("") }
    var isWritingAi by remember { mutableStateOf(false) }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachmentUri = uri
            attachmentName = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
            onNotify("Attached file: $attachmentName")
        }
    }

    fun writeWithAi() {
        val hint = subjectField.ifBlank { bodyField }.trim()
        if (hint.isBlank()) {
            onNotify("Enter a subject or short note first so AI knows what to write.")
            return
        }
        isWritingAi = true
        scope.launch {
            try {
                val buf = StringBuilder()
                aiEngine.streamMasterResponse(
                    prompt = "Draft a polite, clear email body for subject: '$subjectField'. Context: $bodyField",
                    mode = AgentMode.BUSINESS,
                    memoryContext = ""
                ).collect {
                    buf.setLength(0)
                    buf.append(it.accumulatedText)
                }
                bodyField = buf.toString().trim()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onNotify("AI email writer failed: ${e.localizedMessage}")
            } finally {
                isWritingAi = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "ELMINMAN Gmail",
            subtitle = "AI mail hub, attachments & real Gmail handoff",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { onCreateContinueLink("ELMINMAN Gmail: ${subjectField.ifBlank { "Inbox" }}", bodyField.take(240)) },
                    modifier = Modifier.testTag("gmail_continue_button")
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        PrimaryTabRow(
            selectedTabIndex = tabIndex,
            containerColor = ElminmanNavyDeep,
            contentColor = ElminmanCyanAccent
        ) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Inbox") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Sent") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Drafts") })
            Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Compose") })
        }

        if (tabIndex == 3) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = toField,
                        onValueChange = { toField = it },
                        label = { Text("To (email address)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("gmail_to_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = subjectField,
                        onValueChange = { subjectField = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("gmail_subject_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = bodyField,
                        onValueChange = { bodyField = it },
                        label = { Text("Message body") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (attachmentName.isNotBlank()) {
                    item { TagPill("Attached: $attachmentName", ElminmanCyanAccent) }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { docPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Attach File")
                        }
                        OutlinedButton(
                            onClick = ::writeWithAi,
                            enabled = !isWritingAi,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            if (isWritingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Write")
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSaveMail(
                                    ElminmanMailMessage(
                                        folder = MailFolder.DRAFTS,
                                        from = userEmail.ifBlank { "you@elminman.local" },
                                        to = toField.trim(),
                                        subject = subjectField.trim().ifBlank { "(No Subject)" },
                                        body = bodyField.trim(),
                                        attachmentName = attachmentName,
                                        attachmentUri = attachmentUri?.toString().orEmpty()
                                    )
                                )
                                onNotify("Saved to ELMINMAN Drafts.")
                                tabIndex = 2
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Save Draft") }
                        Button(
                            onClick = {
                                val msg = ElminmanMailMessage(
                                    folder = MailFolder.SENT,
                                    from = userEmail.ifBlank { "you@elminman.local" },
                                    to = toField.trim(),
                                    subject = subjectField.trim().ifBlank { "(No Subject)" },
                                    body = bodyField.trim(),
                                    attachmentName = attachmentName,
                                    attachmentUri = attachmentUri?.toString().orEmpty()
                                )
                                onSaveMail(msg)
                                val r = DeviceBridge.composeEmail(context, msg.to, msg.subject, msg.body)
                                onNotify(if (r.success) "Saved in Sent & opened Gmail composer." else "Saved in ELMINMAN Sent.")
                                toField = ""
                                subjectField = ""
                                bodyField = ""
                                attachmentUri = null
                                attachmentName = ""
                                tabIndex = 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("gmail_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Send / Gmail")
                        }
                    }
                }
            }
        } else {
            val folder = when (tabIndex) {
                0 -> MailFolder.INBOX
                1 -> MailFolder.SENT
                else -> MailFolder.DRAFTS
            }
            val list = messages.filter { it.folder == folder }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (list.isEmpty()) {
                    item {
                        HudCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Email, contentDescription = null, tint = ElminmanCyanAccent)
                                Text("No messages in ${folder.label}.", style = MaterialTheme.typography.bodyMedium)
                                OutlinedButton(onClick = { tabIndex = 3 }) { Text("Compose Email") }
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id }) { m ->
                        HudCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(m.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteMail(m.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = StatusError)
                                    }
                                }
                                Text(
                                    if (folder == MailFolder.INBOX) "From: ${m.from}" else "To: ${m.to.ifBlank { "(Unset)" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElminmanCyanAccent
                                )
                                Text(m.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (m.attachmentName.isNotBlank()) {
                                    TagPill("File: ${m.attachmentName}", StatusVerified)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        onNotify(DeviceBridge.composeEmail(context, m.to, m.subject, m.body).message)
                                    }) { Text("Open in Gmail") }
                                    OutlinedButton(onClick = {
                                        onCreateContinueLink("Email: ${m.subject}", "To: ${m.to}\n${m.body}")
                                    }) { Text("Continue Link") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

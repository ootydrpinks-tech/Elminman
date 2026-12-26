package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DeviceBridge
import com.example.data.ai.ElminmanAiEngine
import com.example.data.model.AgentMode
import com.example.data.model.ElminmanMediaPost
import com.example.data.model.MediaPostType
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ElminmanYoutubeScreen(
    posts: List<ElminmanMediaPost>,
    aiEngine: ElminmanAiEngine,
    onPublishPost: (ElminmanMediaPost) -> Unit,
    onLikePost: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postType by remember { mutableStateOf(MediaPostType.VIDEO) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var ctaUrl by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var isWritingAi by remember { mutableStateOf(false) }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            onNotify("Media selected via zero-permission Android picker.")
        }
    }

    fun generateAiCopy() {
        val seed = title.trim().ifBlank { "My ${postType.label.lowercase()} on ELMINMAN" }
        isWritingAi = true
        scope.launch {
            try {
                val buf = StringBuilder()
                aiEngine.streamMasterResponse(
                    prompt = "Write a punchy YouTube-style ${postType.label.lowercase()} description (2-3 lines) and 4 hashtags for: $seed",
                    mode = AgentMode.CREATIVE,
                    memoryContext = ""
                ).collect {
                    buf.setLength(0)
                    buf.append(it.accumulatedText)
                }
                description = buf.toString().trim()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onNotify("AI writer failed: ${e.localizedMessage}")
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
            title = "ELMINMAN YouTube",
            subtitle = "Publish videos, photos & ads",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { onCreateContinueLink("ELMINMAN YouTube", "Published ${posts.size} posts") },
                    modifier = Modifier.testTag("youtube_continue_button")
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard(borderColor = StatusError.copy(alpha = 0.45f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Publish to ELMINMAN YouTube", Icons.Outlined.PlayCircle, "STUDIO")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaPostType.entries.forEach { t ->
                                FilterChip(
                                    selected = postType == t,
                                    onClick = { postType = t },
                                    label = { Text(t.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("${postType.label} title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("yt_title_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description / ad copy") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            label = { Text("Tags (e.g. #tech #ai #demo)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (postType == MediaPostType.AD) {
                            OutlinedTextField(
                                value = ctaUrl,
                                onValueChange = { ctaUrl = it },
                                label = { Text("Ad destination URL (https://...)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val reqType = when (postType) {
                                        MediaPostType.VIDEO -> ActivityResultContracts.PickVisualMedia.VideoOnly
                                        MediaPostType.PHOTO -> ActivityResultContracts.PickVisualMedia.ImageOnly
                                        MediaPostType.AD -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                    }
                                    mediaPicker.launch(PickVisualMediaRequest(reqType))
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(
                                    if (postType == MediaPostType.VIDEO) Icons.Outlined.VideoCall else Icons.Outlined.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (pickedUri != null) "Media Ready" else "Pick ${postType.label}")
                            }
                            OutlinedButton(
                                onClick = ::generateAiCopy,
                                enabled = !isWritingAi,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                if (isWritingAi) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Caption")
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (title.trim().length < 2) {
                                    onNotify("Enter a title to publish.")
                                    return@Button
                                }
                                onPublishPost(
                                    ElminmanMediaPost(
                                        type = postType,
                                        title = title.trim(),
                                        description = description.trim(),
                                        tags = tags.trim(),
                                        mediaUri = pickedUri?.toString().orEmpty(),
                                        ctaUrl = ctaUrl.trim()
                                    )
                                )
                                title = ""
                                description = ""
                                tags = ""
                                ctaUrl = ""
                                pickedUri = null
                                onNotify("Published to ELMINMAN YouTube feed!")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("yt_publish_button")
                        ) {
                            Icon(
                                if (postType == MediaPostType.AD) Icons.Outlined.Campaign else Icons.Outlined.PlayCircle,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Publish ${postType.label}")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader("Channel Feed", Icons.Outlined.PlayCircle, "${posts.size} POSTS")
                    OutlinedButton(onClick = { onNotify(DeviceBridge.openBrowserUrl(context, "https://www.youtube.com/upload").message) }) {
                        Text("Real YouTube")
                    }
                }
            }

            if (posts.isEmpty()) {
                item {
                    HudCard {
                        Text(
                            "No videos, photos, or ads published yet. Use the studio card above to publish your first post.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(posts, key = { it.id }) { post ->
                    val badgeColor = when (post.type) {
                        MediaPostType.VIDEO -> StatusError
                        MediaPostType.PHOTO -> ElminmanCyanAccent
                        MediaPostType.AD -> StatusWarning
                    }
                    HudCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (post.mediaUri.isNotBlank() && post.type != MediaPostType.VIDEO) {
                                AsyncImage(
                                    model = post.mediaUri,
                                    contentDescription = post.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else if (post.type == MediaPostType.VIDEO) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ElminmanNavyHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = StatusError, modifier = Modifier.size(34.dp))
                                        Text(if (post.mediaUri.isNotBlank()) "Video attached" else "Video post", style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TagPill(post.type.label.uppercase(), badgeColor)
                                Text("${post.views} views · ${post.likes} likes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(post.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (post.description.isNotBlank()) {
                                Text(post.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (post.tags.isNotBlank()) {
                                Text(post.tags, style = MaterialTheme.typography.labelSmall, color = ElminmanCyanAccent)
                            }
                            if (post.ctaUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onNotify(DeviceBridge.openBrowserUrl(context, post.ctaUrl).message) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Open Ad Link") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { onLikePost(post.id) }) {
                                    Icon(Icons.Outlined.ThumbUp, contentDescription = "Like", tint = StatusVerified)
                                }
                                IconButton(onClick = {
                                    onNotify(DeviceBridge.shareText(context, post.title, "${post.title}\n${post.description}\n${post.tags}").message)
                                }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = ElminmanCyanAccent)
                                }
                                IconButton(onClick = { onCreateContinueLink("YouTube: ${post.title}", post.description) }) {
                                    Icon(Icons.Outlined.Link, contentDescription = "Continue Link", tint = ElminmanCyanAccent)
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDeletePost(post.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

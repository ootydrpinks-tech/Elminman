package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DeviceBridge
import com.example.data.model.SavedMapPlace
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBlueBright
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyHigh
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning

@Composable
fun GoogleMapsScreen(
    savedPlaces: List<SavedMapPlace>,
    onAddPlace: (label: String, query: String) -> Unit,
    onDeletePlace: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var saveLabel by remember { mutableStateOf("") }
    val presets = listOf("Restaurants near me", "Gas stations", "Hospitals", "Coffee", "Schools", "EV charging")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Google Maps",
            subtitle = "Search, directions & saved places",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        onCreateContinueLink(
                            "Google Maps: ${query.ifBlank { "Saved Places" }}",
                            "Map search query: ${query.ifBlank { savedPlaces.joinToString { it.label } }}"
                        )
                    },
                    modifier = Modifier.testTag("maps_continue_button")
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
                HudCard(borderColor = ElminmanCyanAccent.copy(alpha = 0.5f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Find Any Place", Icons.Outlined.Map, "ZERO KEY")
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search address, city, place, or lat,lng") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_maps_search_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNotify(DeviceBridge.openGoogleMapsSearch(context, query).message) },
                                enabled = query.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("google_maps_launch_search")
                            ) {
                                Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Map")
                            }
                            OutlinedButton(
                                onClick = { onNotify(DeviceBridge.openGoogleMapsDirections(context, query).message) },
                                enabled = query.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("google_maps_launch_directions")
                            ) {
                                Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Directions")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { p ->
                                FilterChip(
                                    selected = query == p,
                                    onClick = {
                                        query = p
                                        onNotify(DeviceBridge.openGoogleMapsSearch(context, p).message)
                                    },
                                    label = { Text(p) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                HudCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Save Favorite Place", Icons.Outlined.AddLocationAlt)
                        OutlinedTextField(
                            value = saveLabel,
                            onValueChange = { saveLabel = it },
                            label = { Text("Label (e.g. Home, Office, School)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (saveLabel.isNotBlank() && query.isNotBlank()) {
                                    onAddPlace(saveLabel.trim(), query.trim())
                                    saveLabel = ""
                                }
                            },
                            enabled = saveLabel.isNotBlank() && query.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Save Current Search")
                        }
                    }
                }
            }

            item { SectionHeader("Saved Places", Icons.Outlined.Map, "${savedPlaces.size}") }

            items(savedPlaces, key = { it.id }) { place ->
                HudCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(place.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(place.query, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onNotify(DeviceBridge.openGoogleMapsSearch(context, place.query).message) }) {
                            Icon(Icons.Outlined.Map, contentDescription = "Open in Maps", tint = ElminmanCyanAccent)
                        }
                        IconButton(onClick = { onNotify(DeviceBridge.openGoogleMapsDirections(context, place.query).message) }) {
                            Icon(Icons.Outlined.Directions, contentDescription = "Directions", tint = StatusVerified)
                        }
                        IconButton(onClick = { onDeletePlace(place.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete place", tint = StatusError)
                        }
                    }
                }
            }
        }
    }
}

private data class GoogleServiceItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: String? = null,
    val url: String? = null
)

@Composable
fun GoogleHubScreen(
    onOpenRoute: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val services = remember {
        listOf(
            GoogleServiceItem("Google Maps", "In-app search, directions & saved places", Icons.Outlined.Map, StatusVerified, route = "google_maps"),
            GoogleServiceItem("ELMINMAN YouTube", "Publish videos, photos & ads", Icons.Outlined.PlayCircle, StatusError, route = "elminman_youtube"),
            GoogleServiceItem("ELMINMAN Gmail", "AI inbox, drafts & real Gmail handoff", Icons.Outlined.Email, ElminmanCyanAccent, route = "elminman_gmail"),
            GoogleServiceItem("Google Search", "Open live Google Search", Icons.Outlined.Search, ElminmanBlueBright, url = "https://www.google.com"),
            GoogleServiceItem("YouTube (Web/App)", "Open official YouTube", Icons.Outlined.PlayCircle, StatusError, url = "https://www.youtube.com"),
            GoogleServiceItem("Google Drive", "Open official Google Drive", Icons.Outlined.Cloud, StatusVerified, url = "https://drive.google.com"),
            GoogleServiceItem("Google Docs", "Open official Google Docs", Icons.Outlined.Description, ElminmanBlueBright, url = "https://docs.google.com"),
            GoogleServiceItem("Google Calendar", "Open official Google Calendar", Icons.Outlined.CalendarMonth, StatusWarning, url = "https://calendar.google.com"),
            GoogleServiceItem("Google Translate", "Open official Google Translate", Icons.Outlined.Translate, ElminmanCyanAccent, url = "https://translate.google.com"),
            GoogleServiceItem("Google Photos", "Open official Google Photos", Icons.Outlined.PhotoLibrary, StatusWarning, url = "https://photos.google.com"),
            GoogleServiceItem("Google APIs & Keys", "Configure Maps, YouTube, Gmail & Drive keys", Icons.Outlined.Apps, ElminmanCyanAccent, route = "api_vault")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "Google Everything Hub",
            subtitle = "Maps, YouTube, Gmail, Drive, Docs, Translate & APIs",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { onCreateContinueLink("Google Hub", "Google Services Launcher") }) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                HudCard(borderColor = StatusVerified.copy(alpha = 0.45f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TagPill("OFFICIAL INTEGRATIONS", StatusVerified)
                        Text(
                            "Google Gemini runs live inside ELMINMAN via Firebase AI Logic. For your security, ELMINMAN never asks for your Google password — external Google apps open via official sign-in or encrypted API keys.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(services, key = { it.title }) { item ->
                HudCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            when {
                                item.route != null -> onOpenRoute(item.route)
                                item.url != null -> onNotify(DeviceBridge.openBrowserUrl(context, item.url).message)
                            }
                        }
                        .testTag("google_hub_${item.title.lowercase().replace(" ", "_")}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElminmanNavyHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = item.tint)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TagPill(if (item.route != null) "IN-APP" else "OPEN", item.tint)
                    }
                }
            }
        }
    }
}

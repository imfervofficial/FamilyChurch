package com.familychurch.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familychurch.app.data.YouTubeRepository
import com.familychurch.app.data.YouTubeVideo
import com.familychurch.app.data.ChannelHelper
import kotlinx.coroutines.launch
import android.content.Intent
import android.net.Uri

@Composable
fun SongCard(song: Song, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    
                    Spacer(Modifier.height(4.dp))
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (song.key.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    song.key,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                song.category,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                
                Icon(
                    Icons.Default.ChevronRight,
                    "View Details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptySearchResult(hasFilters: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "No songs found",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (hasFilters) "Try adjusting your filters" else "Try a different search term",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongDialog(onDismiss: () -> Unit, onSongAdded: (Song) -> Unit) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var lyrics by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var tempo by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Worship") }
    val focusManager = LocalFocusManager.current
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Song") },
        text = {
            Box(
                modifier = Modifier.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    focusManager.clearFocus()
                }
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Song Title *") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    item {
                        OutlinedTextField(
                            value = artist,
                            onValueChange = { artist = it },
                            label = { Text("Artist *") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    item {
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text("Key (optional)") },
                            placeholder = { Text("e.g., C, G, Am") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    item {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("Category") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                listOf("Praise", "Worship", "Hymn", "Contemporary").forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            category = cat
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    item {
                        OutlinedTextField(
                            value = tempo,
                            onValueChange = { tempo = it },
                            label = { Text("Tempo (optional)") },
                            placeholder = { Text("e.g., 120 BPM, Moderate") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    item {
                        OutlinedTextField(
                            value = lyrics,
                            onValueChange = { lyrics = it },
                            label = { Text("Lyrics *") },
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            maxLines = 6
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotEmpty() && artist.isNotEmpty() && lyrics.isNotEmpty()) {
                        onSongAdded(
                            Song(
                                title = title,
                                artist = artist,
                                lyrics = lyrics,
                                key = key,
                                tempo = tempo,
                                category = category,
                                language = "English",
                                dateAdded = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                        )
                    }
                },
                enabled = title.isNotEmpty() && artist.isNotEmpty() && lyrics.isNotEmpty()
            ) {
                Text("Add Song")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun getSampleSongs(): List<Song> {
    return listOf(
        Song(
            id = "1",
            title = "Amazing Grace",
            artist = "John Newton",
            lyrics = "Amazing grace, how sweet the sound\nThat saved a wretch like me\nI once was lost, but now am found\nWas blind, but now I see",
            key = "G",
            tempo = "Slow",
            category = "Hymn",
            language = "English",
            dateAdded = "Jan 15, 2024"
        ),
        Song(
            id = "2",
            title = "How Great Thou Art",
            artist = "Carl Boberg",
            lyrics = "O Lord my God, when I in awesome wonder\nConsider all the worlds thy hands have made",
            key = "C",
            tempo = "Moderate",
            category = "Worship",
            language = "English",
            dateAdded = "Jan 10, 2024"
        ),
        Song(
            id = "3",
            title = "Blessed Be Your Name",
            artist = "Matt Redman",
            lyrics = "Blessed be your name\nIn the land that is plentiful",
            key = "D",
            tempo = "120 BPM",
            category = "Praise",
            language = "English",
            dateAdded = "Jan 05, 2024"
        )
    )
}

@Composable
fun ChordsScreen() {
    val commonChords = listOf(
        ChordInfo("C", "C - E - G", "Major"),
        ChordInfo("G", "G - B - D", "Major"),
        ChordInfo("Am", "A - C - E", "Minor"),
        ChordInfo("F", "F - A - C", "Major"),
        ChordInfo("D", "D - F# - A", "Major"),
        ChordInfo("Em", "E - G - B", "Minor"),
        ChordInfo("Dm", "D - F - A", "Minor"),
        ChordInfo("A", "A - C# - E", "Major"),
        ChordInfo("E", "E - G# - B", "Major"),
        ChordInfo("Bm", "B - D - F#", "Minor")
    )
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Common Guitar Chords",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(commonChords) { chord ->
                ChordCard(chord = chord)
            }
        }
    }
}

@Composable
fun ChordCard(chord: ChordInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Chord name
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .padding(end = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            chord.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Notes: ${chord.notes}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Type: ${chord.type}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Icon(
                Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

data class ChordInfo(
    val name: String,
    val notes: String,
    val type: String
)

@Composable
fun SettingsScreen(themeManager: ThemeManager) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text("Theme", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = themeManager.themeMode == mode,
                    onClick = { themeManager.setTheme(mode) }
                )
                Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
            }
        }
    }
}

@Composable
fun YouTubeVideosScreen() {
    val repository = remember { YouTubeRepository() }
    var videos by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    LaunchedEffect(Unit) {
        scope.launch {
            val apiKey = "AIzaSyDTTLrzSI6XS0XKKuopm7Qaq2gEF43AFmM"
            val channelHelper = ChannelHelper()
            val channelId = channelHelper.getChannelId("familychurchacts1631", apiKey)
            if (channelId != null) {
                videos = repository.getChannelVideos(channelId, apiKey)
            }
            isLoading = false
        }
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(videos) { video ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com/watch?v=${video.id}"))
                        context.startActivity(intent)
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = video.thumbnail,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(200.dp)
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                video.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                            Text(
                                video.publishedAt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
package com.familychurch.app

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
fun SongDetailScreen(
    songId: String,
    setlistId: String? = null,
    onBackClick: () -> Unit,
    onNavigateToSong: (String) -> Unit = {},
    viewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    setlistViewModel: SetlistViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    textSizeMultiplier: Float,
    onTextSizeChange: (Float) -> Unit
) {
    val songs by viewModel.songs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val setlists by setlistViewModel.setlists.collectAsState()
    
    LaunchedEffect(Unit) {
        viewModel.loadSongs()
        if (setlistId != null) {
            setlistViewModel.loadSetlists()
        }
    }
    
    val setlistSongIds = setlistId?.let { id ->
        setlists.find { it.id == id }?.songIds
    } ?: emptyList()
    
    val currentIndex = setlistSongIds.indexOf(songId)
    val hasPrevious = currentIndex > 0
    val hasNext = currentIndex >= 0 && currentIndex < setlistSongIds.size - 1
    
    // CWE-943: Sanitize songId to prevent NoSQL injection
    val sanitizedSongId = songId.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val song = songs.find { it.id == sanitizedSongId }
    
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    
    if (song == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Song not found", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBackClick) {
                Text("Go Back")
            }
        }
        return
    }
    
    var dragOffset by remember { mutableStateOf(0f) }
    val threshold = 150f // Increased threshold to prevent accidental swipes
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (setlistId != null && (hasPrevious || hasNext)) {
                    Modifier.pointerInput(songId, setlistId) { // Add keys to prevent rebuilding
                        detectHorizontalDragGestures(
                            onDragStart = { dragOffset = 0f },
                            onDragEnd = {
                                if (abs(dragOffset) > threshold) {
                                    if (dragOffset > 0 && hasPrevious) {
                                        onNavigateToSong(setlistSongIds[currentIndex - 1])
                                    } else if (dragOffset < 0 && hasNext) {
                                        onNavigateToSong(setlistSongIds[currentIndex + 1])
                                    }
                                }
                                dragOffset = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                // Only register horizontal drags that are significantly horizontal
                                if (abs(dragAmount) > 5f) {
                                    dragOffset += dragAmount
                                }
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Lyrics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        
                        // Parse and format lyrics with bold section headers
                        val lines = song.lyrics.split("\n")
                        val sectionHeaders = listOf("Verse 1", "Verse 2", "Verse 3", "Verse 4", "Chorus", "Bridge", "Pre-Chorus", "Intro", "Outro")
                        
                        lines.forEach { line ->
                            val trimmedLine = line.trim()
                            if (sectionHeaders.any { trimmedLine.equals(it, ignoreCase = true) }) {
                                // Section header - make it bold
                                Text(
                                    trimmedLine,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * textSizeMultiplier),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (trimmedLine.isNotEmpty()) {
                                // Regular lyrics line
                                Text(
                                    trimmedLine,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * textSizeMultiplier),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                // Empty line for spacing
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
        
        // Floating zoom buttons
        Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { 
                            if (textSizeMultiplier > 0.7f) {
                                onTextSizeChange(textSizeMultiplier - 0.1f)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Zoom Out",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    IconButton(
                        onClick = { 
                            if (textSizeMultiplier < 2.0f) {
                                onTextSizeChange(textSizeMultiplier + 0.1f)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Zoom In",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
    }
}
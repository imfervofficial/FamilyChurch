package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AddSongsToSetlistScreen(
    setlistId: String,
    onNavigateBack: () -> Unit,
    viewModel: SetlistViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    songsViewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val setlists by viewModel.setlists.collectAsState()
    val setlist = setlists.find { it.id == setlistId }
    val allSongs by songsViewModel.songs.collectAsState()
    val isLoading by songsViewModel.isLoading.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedSongIds by remember { mutableStateOf(setOf<String>()) }
    
    LaunchedEffect(Unit) {
        viewModel.loadSetlists()
        songsViewModel.loadSongs()
    }
    
    LaunchedEffect(setlist) {
        setlist?.let {
            selectedSongIds = it.songIds.toSet()
        }
    }
    
    val filteredSongs = remember(searchQuery, allSongs) {
        if (searchQuery.isEmpty()) {
            allSongs
        } else {
            allSongs.filter { song ->
                song.title.contains(searchQuery, ignoreCase = true) ||
                song.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }
    
    if (setlist == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search songs...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, null)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            singleLine = true
        )
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSongs, key = { it.id }) { song ->
                    SelectableSongCard(
                        song = song,
                        isSelected = selectedSongIds.contains(song.id),
                        onToggle = {
                            selectedSongIds = if (selectedSongIds.contains(song.id)) {
                                selectedSongIds - song.id
                            } else {
                                selectedSongIds + song.id
                            }
                        }
                    )
                }
                
                if (filteredSongs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No songs found",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            
            // Save button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    
                    Button(
                        onClick = {
                            viewModel.updateSetlist(
                                setlist.copy(songIds = selectedSongIds.toList()),
                                onSuccess = { onNavigateBack() },
                                onError = { error ->
                                    android.util.Log.e("AddSongsToSetlist", "Error: $error")
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save (${selectedSongIds.size})")
                    }
                }
            }
        }
    }
}

@Composable
fun SelectableSongCard(
    song: Song,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )
            
            Spacer(Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (song.key.isNotEmpty() || song.category.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        buildString {
                            if (song.key.isNotEmpty()) append("Key: ${song.key}")
                            if (song.key.isNotEmpty() && song.category.isNotEmpty()) append(" • ")
                            if (song.category.isNotEmpty()) append(song.category)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

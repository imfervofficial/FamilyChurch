package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongScreen(
    onNavigateBack: () -> Unit,
    onSongAdded: (Song) -> Unit,
    viewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var lyrics by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var tempo by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Worship") }
    var language by remember { mutableStateOf("English") }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    
    val categories by viewModel.categories.collectAsState()
    
    fun formatLyrics(rawLyrics: String): String {
        return rawLyrics
            .replace("[v1]", "Verse 1")
            .replace("[v2]", "Verse 2")
            .replace("[v3]", "Verse 3")
            .replace("[v4]", "Verse 4")
            .replace("[c]", "Chorus")
            .replace("[b]", "Bridge")
            .replace("[pc]", "Pre-Chorus")
            .replace("[i]", "Intro")
            .replace("[o]", "Outro")
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Song Title *", style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        
        OutlinedTextField(
            value = artist,
            onValueChange = { artist = it },
            label = { Text("Artist *", style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = key,
                onValueChange = { key = it.uppercase() },
                label = { Text("Key", style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("C, G", style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Category", style = MaterialTheme.typography.bodySmall) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                expanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { 
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(20.dp))
                                Text("Add New Category")
                            }
                        },
                        onClick = {
                            expanded = false
                            showAddCategoryDialog = true
                        }
                    )
                }
            }
            
            var languageExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = languageExpanded,
                onExpandedChange = { languageExpanded = !languageExpanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = language,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Language", style = MaterialTheme.typography.bodySmall) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageExpanded)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
                ExposedDropdownMenu(
                    expanded = languageExpanded,
                    onDismissRequest = { languageExpanded = false }
                ) {
                    listOf("English", "Tagalog").forEach { lang ->
                        DropdownMenuItem(
                            text = { Text(lang) },
                            onClick = {
                                language = lang
                                languageExpanded = false
                            }
                        )
                    }
                }
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                "Lyrics *",
                style = MaterialTheme.typography.bodySmall
            )
            
            var showTooltip by remember { mutableStateOf(false) }
            
            IconButton(
                onClick = { showTooltip = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = "Formatting help",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            if (showTooltip) {
                AlertDialog(
                    onDismissRequest = { showTooltip = false },
                    title = { Text("Lyrics Formatting Codes", style = MaterialTheme.typography.titleMedium) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("[v1] → Verse 1", style = MaterialTheme.typography.bodySmall)
                            Text("[v2] → Verse 2", style = MaterialTheme.typography.bodySmall)
                            Text("[v3] → Verse 3", style = MaterialTheme.typography.bodySmall)
                            Text("[c] → Chorus", style = MaterialTheme.typography.bodySmall)
                            Text("[b] → Bridge", style = MaterialTheme.typography.bodySmall)
                            Text("[pc] → Pre-Chorus", style = MaterialTheme.typography.bodySmall)
                            Text("[i] → Intro", style = MaterialTheme.typography.bodySmall)
                            Text("[o] → Outro", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showTooltip = false }) {
                            Text("Got it")
                        }
                    }
                )
            }
        }
        
        OutlinedTextField(
            value = lyrics,
            onValueChange = { lyrics = it },
            modifier = Modifier.fillMaxWidth().height(300.dp),
            maxLines = 20,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        
        if (errorMessage != null) {
            Text(
                errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        
        Spacer(Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    if (title.isNotEmpty() && artist.isNotEmpty() && lyrics.isNotEmpty()) {
                        isSaving = true
                        val formattedLyrics = formatLyrics(lyrics)
                        val newSong = Song(
                            title = title,
                            artist = artist,
                            lyrics = formattedLyrics,
                            key = key,
                            tempo = tempo,
                            category = category,
                            language = language,
                            dateAdded = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                        )
                        android.util.Log.d("AddSongScreen", "Attempting to save song: ${newSong.title}")
                        viewModel.addSong(
                            song = newSong,
                            onSuccess = {
                                android.util.Log.d("AddSongScreen", "Song saved successfully!")
                                isSaving = false
                                onSongAdded(newSong)
                                onNavigateBack()
                            },
                            onError = { error ->
                                android.util.Log.e("AddSongScreen", "Error saving song: $error")
                                errorMessage = error
                                isSaving = false
                            }
                        )
                    }
                },
                enabled = title.isNotEmpty() && artist.isNotEmpty() && lyrics.isNotEmpty() && !isSaving,
                modifier = Modifier.weight(1f)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save Song")
                }
            }
        }
    }
    
    if (showAddCategoryDialog) {
        var newCategoryName by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add New Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCategoryName.isNotEmpty()) {
                            viewModel.addCategory(
                                categoryName = newCategoryName,
                                onSuccess = {
                                    category = newCategoryName
                                    showAddCategoryDialog = false
                                },
                                onError = { error ->
                                    errorMessage = error
                                    showAddCategoryDialog = false
                                }
                            )
                        }
                    },
                    enabled = newCategoryName.isNotEmpty()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

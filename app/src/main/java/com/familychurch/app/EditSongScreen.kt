package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSongScreen(
    songId: String,
    onNavigateBack: () -> Unit,
    viewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val songs by viewModel.songs.collectAsState()
    val song = songs.find { it.id == songId }
    val categories by viewModel.categories.collectAsState()
    
    var editTitle by remember { mutableStateOf("") }
    var editArtist by remember { mutableStateOf("") }
    var editKey by remember { mutableStateOf("") }
    var editTempo by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("") }
    var editLanguage by remember { mutableStateOf("") }
    var editLyrics by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(song) {
        song?.let {
            editTitle = it.title
            editArtist = it.artist
            editKey = it.key
            editTempo = it.tempo
            editCategory = it.category
            editLanguage = it.language
            editLyrics = it.lyrics
        }
    }
    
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
    
    if (song == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = editTitle,
            onValueChange = { editTitle = it },
            label = { Text("Song Title *", style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        
        OutlinedTextField(
            value = editArtist,
            onValueChange = { editArtist = it },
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
                value = editKey,
                onValueChange = { editKey = it.uppercase() },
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
                    value = editCategory,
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
                                editCategory = cat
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
                    value = editLanguage,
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
                                editLanguage = lang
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
            value = editLyrics,
            onValueChange = { editLyrics = it },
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
                modifier = Modifier.weight(1f),
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
            
            Button(
                onClick = {
                    isSaving = true
                    val formattedLyrics = formatLyrics(editLyrics)
                    viewModel.updateSong(
                        song.copy(
                            title = editTitle,
                            artist = editArtist,
                            key = editKey,
                            tempo = editTempo,
                            category = editCategory,
                            language = editLanguage,
                            lyrics = formattedLyrics
                        ),
                        onSuccess = {
                            isSaving = false
                            onNavigateBack()
                        },
                        onError = { error ->
                            isSaving = false
                            errorMessage = error
                        }
                    )
                },
                modifier = Modifier.weight(1f),
                enabled = !isSaving && editTitle.isNotBlank() && editArtist.isNotBlank() && editLyrics.isNotBlank()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save")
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
                                    editCategory = newCategoryName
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

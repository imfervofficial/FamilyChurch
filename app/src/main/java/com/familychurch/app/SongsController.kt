package com.familychurch.app

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class Song(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val lyrics: String = "",
    val key: String = "",
    val tempo: String = "",
    val category: String = "Worship",
    val language: String = "English",
    val dateAdded: String = "",
    val timestamp: com.google.firebase.Timestamp = com.google.firebase.Timestamp.now()
)

object SongsScreenState {
    private var _searchQuery = mutableStateOf("")
    val searchQuery: String get() = _searchQuery.value
    
    private var _selectedKey = mutableStateOf("All")
    val selectedKey: String get() = _selectedKey.value
    
    private var _selectedCategory = mutableStateOf("All")
    val selectedCategory: String get() = _selectedCategory.value
    
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    fun updateFilters(key: String, category: String) {
        _selectedKey.value = key
        _selectedCategory.value = category
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsTopBar(onMenuClick: () -> Unit, onEditSongsClick: () -> Unit = {}, onSetlistsClick: () -> Unit = {}) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFilterModal by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    
    // Check user role for 3-dots menu access
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUser = authController.currentUser
    val hasMenuAccess = com.familychurch.app.data.RoleManager.hasAnySubRole(currentUser, "Leaders", "Servant")
    
    TopAppBar(
        title = {
            AnimatedVisibility(
                visible = !isSearchExpanded,
                enter = fadeIn(animationSpec = tween(100)) + slideInHorizontally(),
                exit = fadeOut(animationSpec = tween(80)) + slideOutHorizontally()
            ) {
                Text("Songs", fontWeight = FontWeight.Bold)
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, null)
            }
        },
        actions = {
            AnimatedVisibility(
                visible = isSearchExpanded,
                enter = fadeIn(animationSpec = tween(100)) + expandHorizontally(),
                exit = fadeOut(animationSpec = tween(80)) + shrinkHorizontally()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { 
                        searchQuery = it
                        SongsScreenState.updateSearchQuery(it)
                    },
                    placeholder = { Text("Search songs...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.7f).padding(end = 8.dp),
                    trailingIcon = {
                        IconButton(onClick = { 
                            searchQuery = ""
                            SongsScreenState.updateSearchQuery("")
                            isSearchExpanded = false
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Default.Close, null)
                        }
                    }
                )
            }
            
            if (!isSearchExpanded) {
                IconButton(onClick = { isSearchExpanded = true }) {
                    Icon(Icons.Default.Search, null)
                }
                IconButton(onClick = { showFilterModal = true }) {
                    Icon(Icons.Default.FilterList, null)
                }
                
                // Only show 3-dots menu if user has access
                if (hasMenuAccess) {
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, null)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Setlists") },
                                onClick = {
                                    showMoreMenu = false
                                    onSetlistsClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.QueueMusic, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Songs") },
                                onClick = {
                                    showMoreMenu = false
                                    onEditSongsClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
    )
    
    if (showFilterModal) {
        SongsFilterModal(onDismiss = { showFilterModal = false })
    }
}

@Composable
fun SongsScreen(onSongClick: (String) -> Unit = {}, onNavigateToAddSong: () -> Unit = {}, viewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val songs by viewModel.songs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val focusManager = LocalFocusManager.current
    
    // Check user role for create button access
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUser = authController.currentUser
    val hasCreateAccess = com.familychurch.app.data.RoleManager.hasAnySubRole(currentUser, "Leaders", "Servant")
    
    val filteredSongs = remember(SongsScreenState.searchQuery, SongsScreenState.selectedKey, SongsScreenState.selectedCategory, songs) {
        songs.filter { song ->
            val matchesSearch = song.title.contains(SongsScreenState.searchQuery, ignoreCase = true) ||
                               song.artist.contains(SongsScreenState.searchQuery, ignoreCase = true) ||
                               song.lyrics.contains(SongsScreenState.searchQuery, ignoreCase = true)
            
            val matchesKey = SongsScreenState.selectedKey == "All" || song.key == SongsScreenState.selectedKey
            val matchesCategory = SongsScreenState.selectedCategory == "All" || song.category == SongsScreenState.selectedCategory
            
            matchesSearch && matchesKey && matchesCategory
        }
    }
    
    Box(modifier = Modifier
        .fillMaxSize()
        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
            focusManager.clearFocus()
        }
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSongs, key = { it.id }) { song ->
                    SongCard(song = song, onClick = { onSongClick(song.id) })
                }
                
                if (filteredSongs.isEmpty()) {
                    item {
                        EmptySearchResult(hasFilters = SongsScreenState.selectedKey != "All" || SongsScreenState.selectedCategory != "All")
                    }
                }
            }
        }
        
        // Only show create button if user has access
        if (hasCreateAccess) {
            FloatingActionButton(
                onClick = onNavigateToAddSong,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, "Add Song")
            }
        }
    }
}

@Composable
fun SongsFilterModal(onDismiss: () -> Unit, viewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val songs by viewModel.songs.collectAsState()
    val availableKeys = songs.map { it.key }.filter { it.isNotEmpty() }.distinct().sorted()
    val categories by viewModel.categories.collectAsState()
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Songs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Key", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            onClick = { SongsScreenState.updateFilters("All", SongsScreenState.selectedCategory) },
                            label = { Text("All") },
                            selected = SongsScreenState.selectedKey == "All"
                        )
                    }
                    items(availableKeys) { key ->
                        FilterChip(
                            onClick = { SongsScreenState.updateFilters(key, SongsScreenState.selectedCategory) },
                            label = { Text(key) },
                            selected = SongsScreenState.selectedKey == key
                        )
                    }
                }
                
                Text("Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            onClick = { SongsScreenState.updateFilters(SongsScreenState.selectedKey, "All") },
                            label = { Text("All") },
                            selected = SongsScreenState.selectedCategory == "All"
                        )
                    }
                    items(categories) { category ->
                        FilterChip(
                            onClick = { SongsScreenState.updateFilters(SongsScreenState.selectedKey, category) },
                            label = { Text(category) },
                            selected = SongsScreenState.selectedCategory == category
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                SongsScreenState.updateFilters("All", "All")
            }) {
                Text("Clear All")
            }
        }
    )
}
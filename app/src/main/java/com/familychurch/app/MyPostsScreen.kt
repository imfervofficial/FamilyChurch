package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familychurch.app.data.FirebasePost
import kotlinx.coroutines.tasks.await

@Composable
fun MyPostsScreen(
    onBackClick: () -> Unit,
    onNavigateToPostDetail: (String) -> Unit,
    onMenuClick: () -> Unit,
    postsViewModel: PostsViewModel = viewModel(),
    initialTab: Int = 0  // 0 = My Posts, 1 = Saved
) {
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUser = authController.currentUser
    
    // For SavedPostsRoute (initialTab = 1), only show saved posts without tabs
    val showOnlySaved = initialTab == 1
    
    // Get all posts and filter by current user
    val allPosts by postsViewModel.posts.collectAsState()
    val myPosts = remember(allPosts, currentUser?.id) {
        allPosts.filter { post -> post.authorId == currentUser?.id }
            .sortedByDescending { it.timestamp.toDate() }
    }
    
    // Load saved posts directly from Firestore
    var savedPosts by remember { mutableStateOf<List<FirebasePost>>(emptyList()) }
    var isLoadingSaved by remember { mutableStateOf(false) }
    
    val isLoading by postsViewModel.isLoading.collectAsState()
    
    // Load posts when screen opens (only if not showing only saved)
    LaunchedEffect(Unit) {
        if (!showOnlySaved) {
            postsViewModel.refreshPosts()
        }
    }
    
    // Load saved posts from Firestore
    LaunchedEffect(currentUser?.id) {
        if (currentUser?.id != null) {
            isLoadingSaved = true
            try {
                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val snapshot = db.collection("posts")
                    .whereArrayContains("savedBy", currentUser.id)
                    .get().await()
                savedPosts = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.timestamp.toDate() }
                android.util.Log.d("MyPostsScreen", "Loaded ${savedPosts.size} saved posts")
            } catch (e: Exception) {
                android.util.Log.e("MyPostsScreen", "Error loading saved posts: ${e.message}")
            } finally {
                isLoadingSaved = false
            }
        }
    }
    
    // Content
    if (currentUser == null) {
        // Not logged in
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Login,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Login Required",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Please login to view your posts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else if (isLoadingSaved && savedPosts.isEmpty()) {
        // Loading state
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        // Posts list or empty state
        val postsToShow = savedPosts
        
        Column(modifier = Modifier.fillMaxSize()) {
            
            if (postsToShow.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "No Saved Posts",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "You haven't saved any posts yet. Save posts by tapping the bookmark icon.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Posts list
                LazyColumn(
                    state = rememberLazyListState(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    items(
                        items = postsToShow,
                        key = { post -> post.id },
                        contentType = { post -> post.type }
                    ) { post ->
                        SavedPostItem(
                            post = post,
                            onViewPostClick = { 
                                // Ensure post is in ViewModel before navigating
                                postsViewModel.ensurePostLoaded(post)
                                onNavigateToPostDetail(post.id) 
                            },
                            onUnsaveClick = { 
                                postsViewModel.toggleSave(post.id)
                                // Remove from local list immediately
                                savedPosts = savedPosts.filter { it.id != post.id }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SavedPostItem(
    post: FirebasePost,
    onViewPostClick: () -> Unit,
    onUnsaveClick: () -> Unit
) {
    var showUnsaveDialog by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Post type, author, and date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PostTypeChip(post.type)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "by ${post.authorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatTimestamp(post.timestamp.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Unsave button
                IconButton(
                    onClick = { showUnsaveDialog = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.BookmarkRemove,
                        contentDescription = "Unsave post",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            // Post content preview with HTML parsing
            val htmlContent = remember(post.content) {
                val spanned = androidx.core.text.HtmlCompat.fromHtml(post.content, androidx.core.text.HtmlCompat.FROM_HTML_MODE_COMPACT)
                androidx.compose.ui.text.buildAnnotatedString {
                    append(spanned.toString())
                    
                    if (spanned is android.text.Spanned) {
                        spanned.getSpans(0, spanned.length, Any::class.java).forEach { span ->
                            val start = spanned.getSpanStart(span)
                            val end = spanned.getSpanEnd(span)
                            
                            when (span) {
                                is android.text.style.StyleSpan -> {
                                    when (span.style) {
                                        android.graphics.Typeface.BOLD -> {
                                            addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold), start, end)
                                        }
                                        android.graphics.Typeface.ITALIC -> {
                                            addStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), start, end)
                                        }
                                    }
                                }
                                is android.text.style.UnderlineSpan -> {
                                    addStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), start, end)
                                }
                            }
                        }
                    }
                }
            }
            
            Text(
                htmlContent,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(16.dp))
            
            // Stats and actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stats
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            post.likes.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Comment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            post.comments.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // View button
                Button(
                    onClick = onViewPostClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("View Post")
                }
            }
        }
    }
    
    // Unsave confirmation dialog
    if (showUnsaveDialog) {
        AlertDialog(
            onDismissRequest = { showUnsaveDialog = false },
            title = { Text("Unsave Post") },
            text = { Text("Remove this post from your saved posts?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsaveDialog = false
                        onUnsaveClick()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Unsave")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnsaveDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MyPostItem(
    post: FirebasePost,
    onViewPostClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showDropdownMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Post type, date, and 3-dot menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PostTypeChip(post.type)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatTimestamp(post.timestamp.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // 3-dot menu
                Box {
                    IconButton(
                        onClick = { showDropdownMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "More options",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showDropdownMenu,
                        onDismissRequest = { showDropdownMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                showDropdownMenu = false
                                onEditClick()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                showDropdownMenu = false
                                showDeleteDialog = true
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null)
                            }
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            // Post content preview
            Text(
                post.content,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(16.dp))
            
            // Stats and actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stats
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            post.likes.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Comment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            post.comments.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // View button
                Button(
                    onClick = onViewPostClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("View Post")
                }
            }
        }
    }
    
    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Post") },
            text = { Text("Are you sure you want to delete this post? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteClick()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
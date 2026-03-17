package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import coil.compose.AsyncImage
import androidx.compose.material3.LocalContentColor
import com.familychurch.app.data.FirebasePost
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.text.HtmlCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: String,
    onBackClick: () -> Unit,
    postsViewModel: PostsViewModel,
    scrollToComments: Boolean = false
) {
    android.util.Log.d("PostDetailScreen", "Loading post with ID: $postId")
    
    // CWE-943: Sanitize postId to prevent NoSQL injection
    val sanitizedPostId = postId.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    
    val posts by postsViewModel.posts.collectAsState()
    val post = posts.find { it.id == sanitizedPostId }
    val context = androidx.compose.ui.platform.LocalContext.current
    val authController = remember { AuthControllerSingleton.getInstance() }
    
    var commentText by remember { mutableStateOf("") }
    var showLoginDialog by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    
    // Error handling state
    LaunchedEffect(sanitizedPostId) {
        try {
            android.util.Log.d("PostDetailScreen", "Post ID: $sanitizedPostId")
        } catch (e: Exception) {
            android.util.Log.e("PostDetailScreen", "Error: ${e.message}", e)
            hasError = true
        }
    }
    
    val currentUserId = authController.currentUser?.id ?: run {
        val prefs = context.getSharedPreferences("device_prefs", android.content.Context.MODE_PRIVATE)
        var deviceId = prefs.getString("device_id", null)
        if (deviceId == null) {
            deviceId = "device_${java.util.UUID.randomUUID().toString().take(8)}"
            prefs.edit {
                putString("device_id", deviceId)
            }
        }
        deviceId
    }
    
    android.util.Log.d("PostDetailScreen", "Post found: ${post != null}, Posts count: ${posts.size}")
    
    // Error state
    if (hasError) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Error,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Something went wrong",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Unable to load the post. Please try again.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBackClick) {
                Text("Go Back")
            }
        }
        return
    }
    
    if (post == null) {
        // Post not found - show loading or error state
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (posts.isEmpty()) {
                // Still loading posts
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text(
                    "Loading post...",
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                // Post not found
                Icon(
                    Icons.Default.Error,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Post not found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "The post you're looking for might have been deleted or doesn't exist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBackClick) {
                    Text("Go Back")
                }
            }
        }
        return
    }
    
    val isLiked = post.likes.contains(currentUserId)
    val likeCount = post.likes.size
    val commentCount = post.comments.size
    
    // Auto-scroll to comments if requested
    LaunchedEffect(scrollToComments, post) {
        if (scrollToComments) {
            kotlinx.coroutines.delay(300)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Post Image (if exists) - NO badge overlay
        post.imageUrl?.let { imageUrl ->
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                contentScale = ContentScale.FillWidth
            )
        }
        
        // Post Content
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Author Info with Badge on the right
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = if (!post.authorImage.isNullOrEmpty() && post.authorImage.startsWith("http")) {
                        post.authorImage
                    } else {
                        "https://ui-avatars.com/api/?name=${post.authorName.replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        post.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        formatTimestamp(post.timestamp.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Badge always on the right side
                PostTypeBadgeOverlay(post.type)
            }
            
            Spacer(Modifier.height(16.dp))
            
            // Full Post Content
            val htmlContent = remember(post.content) {
                val spanned = HtmlCompat.fromHtml(post.content, HtmlCompat.FROM_HTML_MODE_COMPACT)
                buildAnnotatedString {
                    append(spanned.toString())
                    
                    // Apply spans from HTML
                    if (spanned is Spanned) {
                        spanned.getSpans(0, spanned.length, Any::class.java).forEach { span ->
                            val start = spanned.getSpanStart(span)
                            val end = spanned.getSpanEnd(span)
                            
                            when (span) {
                                is StyleSpan -> {
                                    when (span.style) {
                                        android.graphics.Typeface.BOLD -> {
                                            addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                                        }
                                        android.graphics.Typeface.ITALIC -> {
                                            addStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), start, end)
                                        }
                                        android.graphics.Typeface.BOLD_ITALIC -> {
                                            addStyle(SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                            ), start, end)
                                        }
                                    }
                                }
                                is UnderlineSpan -> {
                                    addStyle(SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), start, end)
                                }
                            }
                        }
                    }
                }
            }
            
            Text(
                htmlContent,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
            )
            
            Spacer(Modifier.height(24.dp))
            
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
            
            Spacer(Modifier.height(16.dp))
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DevotionalActionButton(
                        icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        text = if (likeCount > 0) "$likeCount" else "Like",
                        tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { postsViewModel.toggleLike(post.id) }
                    )
                    
                    DevotionalActionButton(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        text = "Comment",
                        onClick = {
                            scope.launch {
                                scrollState.animateScrollTo(scrollState.maxValue)
                            }
                        }
                    )
                }
                
                Text(
                    "${post.comments.size} comments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(Modifier.height(24.dp))
            
            // Comments Section
            if (post.comments.isNotEmpty()) {
                post.comments.forEach { comment ->
                    CommentItem(comment = comment)
                    Spacer(Modifier.height(12.dp))
                }
            } else {
                Text(
                    "No comments yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
            }
            
            // Add Comment Section
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
            
            Spacer(Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                AsyncImage(
                    model = if (authController.isLoggedIn && authController.currentUser?.profileImageUri != null) {
                        authController.currentUser?.profileImageUri
                    } else {
                        "https://ui-avatars.com/api/?name=${authController.currentUser?.name?.replace(" ", "+") ?: "Guest"}&background=4CAF50&color=fff&size=128"
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Write a comment...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2,
                        maxLines = 5
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (authController.isLoggedIn) {
                                    if (commentText.isNotBlank()) {
                                        postsViewModel.addComment(post.id, commentText)
                                        commentText = ""
                                    }
                                } else {
                                    showLoginDialog = true
                                }
                            },
                            enabled = commentText.isNotBlank()
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Post")
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(24.dp))
        }
    }
    
    if (showLoginDialog) {
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            title = { Text("Login Required") },
            text = { Text("Please login to comment on posts.") },
            confirmButton = {
                TextButton(onClick = { showLoginDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun CommentItem(comment: com.familychurch.app.data.FirebaseComment) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        AsyncImage(
            model = if (!comment.authorImage.isNullOrEmpty()) {
                comment.authorImage
            } else {
                "https://ui-avatars.com/api/?name=${comment.authorName.replace(" ", "+")}&background=9C27B0&color=fff&size=128"
            },
            contentDescription = null,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        comment.authorName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        comment.content,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            
            Text(
                formatTimestamp(comment.timestamp.toDate()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun PostTypeBadgeOverlay(type: String) {
    val (text, color, icon) = when (type.uppercase()) {
        "ANNOUNCEMENT" -> Triple("Announcement", Color(0xFF2196F3), Icons.Default.Campaign)
        "DEVOTION" -> Triple("Devotion", Color(0xFF4CAF50), Icons.Default.MenuBook)
        "THOUGHTS" -> Triple("Thoughts", Color(0xFF00BCD4), Icons.Default.Lightbulb)
        "PRAYER_REQUEST", "PRAYER" -> Triple("Prayer Request", Color(0xFF9C27B0), Icons.Default.Favorite)
        "VERSE" -> Triple("Bible Verse", Color(0xFFFF9800), Icons.Default.AutoStories)
        "EVENT" -> Triple("Event", Color(0xFFF44336), Icons.Default.Event)
        "TESTIMONY" -> Triple("Testimony", Color(0xFFFF9800), Icons.Default.Lightbulb)
        else -> Triple("Post", MaterialTheme.colorScheme.primary, Icons.Default.Article)
    }
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
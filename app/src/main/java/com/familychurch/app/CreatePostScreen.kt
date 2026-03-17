package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.net.Uri
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditorDefaults
import com.familychurch.app.data.DraftPost
import com.familychurch.app.data.DraftManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    onNavigateBack: () -> Unit,
    postsViewModel: PostsViewModel = viewModel(),
    onUpdateTopBar: ((Boolean, () -> Unit) -> Unit)? = null,
    onOpenDrawer: () -> Unit = {},
    draftId: String? = null
) {
    val richTextState = rememberRichTextState()
    var selectedType by remember { mutableStateOf("DEVOTION") }
    var showTypeSelector by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingImage by remember { mutableStateOf(false) }
    
    val isLoading by postsViewModel.isLoading.collectAsState()
    val isCreatingPost by postsViewModel.isCreatingPost.collectAsState()
    val error by postsViewModel.error.collectAsState()
    val postCreated by postsViewModel.postCreated.collectAsState()
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val draftManager = remember { DraftManager(context) }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        selectedImageUri = uri
    }
    
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUser = authController.currentUser
    
    // Auto-save functionality
    LaunchedEffect(richTextState.annotatedString.text, selectedType, selectedImageUri) {
        // Only auto-save if there's actual content and user is logged in
        if (richTextState.annotatedString.text.isNotBlank() && currentUser != null) {
            kotlinx.coroutines.delay(2000) // Wait 2 seconds after user stops typing
            
            val draft = DraftPost(
                id = "auto_draft_${currentUser.id}", // Single auto-draft per user
                content = richTextState.toHtml(),
                type = selectedType,
                imageUri = selectedImageUri?.toString(),
                authorId = currentUser.id,
                authorName = currentUser.name,
                authorImage = currentUser.profileImageUri ?: ""
            )
            draftManager.saveDraft(draft)
            android.util.Log.d("CreatePostScreen", "Auto-saved draft")
        }
    }
    
    // Load draft when screen opens
    LaunchedEffect(currentUser, draftId) {
        if (currentUser != null) {
            val draftToLoad = if (draftId != null) {
                // Load specific draft
                android.util.Log.d("CreatePostScreen", "Loading specific draft: $draftId")
                draftManager.getDraft(draftId)
            } else {
                // Load auto-draft
                android.util.Log.d("CreatePostScreen", "Loading auto-draft for user: ${currentUser.id}")
                draftManager.getDraft("auto_draft_${currentUser.id}")
            }
            
            if (draftToLoad != null && draftToLoad.content.isNotBlank()) {
                richTextState.setHtml(draftToLoad.content)
                selectedType = draftToLoad.type
                draftToLoad.imageUri?.let { uri ->
                    selectedImageUri = Uri.parse(uri)
                }
                android.util.Log.d("CreatePostScreen", "Draft loaded successfully: ${draftToLoad.id}")
                android.util.Log.d("CreatePostScreen", "Draft content: ${draftToLoad.content.take(100)}...")
            } else {
                android.util.Log.d("CreatePostScreen", "No draft found or draft is empty")
            }
        }
    }
    
    // Function to check if there's unsaved content
    val hasUnsavedContent = {
        richTextState.annotatedString.text.isNotBlank() || selectedImageUri != null
    }
    
    // Clear auto-draft on cancel and navigate back
    val handleNavigateBack = {
        // Clear auto-draft when user cancels (only if not editing a specific draft)
        if (currentUser != null && draftId == null) {
            draftManager.deleteDraft("auto_draft_${currentUser.id}")
            android.util.Log.d("CreatePostScreen", "Auto-draft cleared on cancel")
        }
        onNavigateBack()
    }
    
    // Debug logging
    LaunchedEffect(currentUser) {
        println("DEBUG: Current user: $currentUser")
        println("DEBUG: User name: ${currentUser?.name}")
        println("DEBUG: User id: ${currentUser?.id}")
        println("DEBUG: User profileImageUri: ${currentUser?.profileImageUri}")
        println("DEBUG: AuthController isLoggedIn: ${authController.isLoggedIn}")
    }
    
    // Navigate back when post creation completes successfully
    LaunchedEffect(postCreated) {
        if (postCreated) {
            println("Post creation completed successfully, navigating back")
            // Clear draft when post is successfully created
            if (currentUser != null) {
                if (draftId != null) {
                    // Delete the specific draft that was being edited
                    draftManager.deleteDraft(draftId)
                    android.util.Log.d("CreatePostScreen", "Specific draft cleared after successful post: $draftId")
                } else {
                    // Delete auto-draft
                    draftManager.deleteDraft("auto_draft_${currentUser.id}")
                    android.util.Log.d("CreatePostScreen", "Auto-draft cleared after successful post")
                }
            }
            postsViewModel.clearPostCreated()
            onNavigateBack()
        }
    }
    
    // Post creation function
    val createPost = {
        val content = richTextState.toHtml()
        if (content.isNotBlank()) {
            val profileImageUrl = currentUser?.profileImageUri ?: "https://ui-avatars.com/api/?name=${currentUser?.name?.replace(" ", "+") ?: "User"}&background=4CAF50&color=fff&size=128"
            
            if (selectedImageUri != null) {
                isUploadingImage = true
                val cloudinaryManager = CloudinaryManager()
                
                scope.launch(Dispatchers.IO) {
                    val uploadResult = cloudinaryManager.uploadPostImage(selectedImageUri!!, context)
                    withContext(Dispatchers.Main) {
                        isUploadingImage = false
                        uploadResult.onSuccess { imageUrl ->
                            postsViewModel.createPost(
                                content = content,
                                imageUrl = imageUrl,
                                type = selectedType,
                                authorName = currentUser?.name,
                                authorImage = profileImageUrl
                            )
                        }.onFailure {
                            // Handle upload error
                        }
                    }
                }
            } else {
                postsViewModel.createPost(
                    content = content,
                    imageUrl = null,
                    type = selectedType,
                    authorName = currentUser?.name,
                    authorImage = profileImageUrl
                )
            }
        }
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Custom Top Navigation Bar - Fixed at top
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu")
                }
                
                TextButton(onClick = handleNavigateBack) {
                    Text("Cancel")
                }
                
                Spacer(Modifier.weight(1f))
                
                Text(
                    "Create Post",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(Modifier.weight(1f))
                
                Button(
                    onClick = createPost,
                    enabled = richTextState.annotatedString.text.isNotBlank() && !isCreatingPost && !isUploadingImage,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    if (isCreatingPost || isUploadingImage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Post")
                    }
                }
            }
        }
        
        // Formatting toolbar - Fixed below top bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Bold
                IconButton(
                    onClick = { richTextState.toggleSpanStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.FormatBold,
                        contentDescription = "Bold",
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                // Italic
                IconButton(
                    onClick = { richTextState.toggleSpanStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.FormatItalic,
                        contentDescription = "Italic",
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                // Underline
                IconButton(
                    onClick = { richTextState.toggleSpanStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.FormatUnderlined,
                        contentDescription = "Underline",
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Spacer(Modifier.width(4.dp))
                
                VerticalDivider(
                    modifier = Modifier.height(24.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
                
                Spacer(Modifier.width(4.dp))
                
                // Bullet List
                IconButton(
                    onClick = { richTextState.toggleUnorderedList() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.FormatListBulleted,
                        contentDescription = "Bullet List",
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                // Numbered List
                IconButton(
                    onClick = { richTextState.toggleOrderedList() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.FormatListNumbered,
                        contentDescription = "Numbered List",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        // Scrollable content area
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = currentUser?.profileImageUri ?: "https://ui-avatars.com/api/?name=${currentUser?.name?.replace(" ", "+") ?: "User"}&background=4CAF50&color=fff&size=128",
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
                        currentUser?.name ?: "User",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedButton(
                        onClick = { showTypeSelector = true },
                        modifier = Modifier.padding(top = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            getPostTypeIcon(selectedType),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            getPostTypeLabel(selectedType),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                
                // Action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.upload_img_ic),
                            contentDescription = "Photo",
                            modifier = Modifier.size(20.dp),
                            tint = Color.Unspecified
                        )
                    }
                    
                    IconButton(
                        onClick = { },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Location",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    // Image preview box
                    selectedImageUri?.let { uri ->
                        Card(
                            modifier = Modifier.size(50.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { selectedImageUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove image",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            // Rich Text Editor - Improved visual
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            ) {
                RichTextEditor(
                    state = richTextState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    placeholder = { 
                        Text(
                            getPostPlaceholder(selectedType),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 24.sp
                    ),
                    colors = RichTextEditorDefaults.richTextEditorColors(
                        containerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            
            Spacer(Modifier.height(24.dp))
        }
    }
    
    if (showTypeSelector) {
        AlertDialog(
            onDismissRequest = { showTypeSelector = false },
            title = { Text("Select Post Type") },
            text = {
                Column {
                    val types = listOf(
                        "DEVOTION" to "Devotion",
                        "THOUGHTS" to "Thoughts",
                        "ANNOUNCEMENT" to "Announcement",
                        "PRAYER_REQUEST" to "Prayer Request",
                        "VERSE" to "Bible Verse",
                        "EVENT" to "Event"
                    )
                    
                    types.forEach { (type, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    showTypeSelector = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                getPostTypeIcon(type),
                                contentDescription = null,
                                tint = getPostTypeColor(type)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTypeSelector = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

fun getPostTypeIcon(type: String) = when (type) {
    "ANNOUNCEMENT" -> Icons.Default.Campaign
    "DEVOTION" -> Icons.Default.MenuBook
    "THOUGHTS" -> Icons.Default.Lightbulb
    "PRAYER_REQUEST" -> Icons.Default.Favorite
    "VERSE" -> Icons.Default.AutoStories
    "EVENT" -> Icons.Default.Event
    else -> Icons.Default.MenuBook
}

fun getPostTypeLabel(type: String) = when (type) {
    "ANNOUNCEMENT" -> "Announcement"
    "DEVOTION" -> "Devotion"
    "THOUGHTS" -> "Thoughts"
    "PRAYER_REQUEST" -> "Prayer Request"
    "VERSE" -> "Bible Verse"
    "EVENT" -> "Event"
    else -> "Devotion"
}

fun getPostTypeColor(type: String) = when (type) {
    "ANNOUNCEMENT" -> Color(0xFF2196F3)
    "DEVOTION" -> Color(0xFF4CAF50)
    "THOUGHTS" -> Color(0xFF00BCD4)
    "PRAYER_REQUEST" -> Color(0xFF9C27B0)
    "VERSE" -> Color(0xFFFF9800)
    "EVENT" -> Color(0xFFF44336)
    else -> Color(0xFF4CAF50)
}

fun getPostPlaceholder(type: String) = when (type) {
    "ANNOUNCEMENT" -> "Share an important announcement with the church..."
    "DEVOTION" -> "Share your thoughts, reflections, or devotional message..."
    "THOUGHTS" -> "What's on your mind? Share your thoughts with the community..."
    "PRAYER_REQUEST" -> "Share your prayer request with the community..."
    "VERSE" -> "Share a Bible verse and your thoughts about it..."
    "EVENT" -> "Tell everyone about an upcoming event..."
    else -> "What's on your heart today?"
}
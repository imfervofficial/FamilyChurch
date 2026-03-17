package com.familychurch.app.ui.moderator

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familychurch.app.AuthControllerSingleton
import com.familychurch.app.CloudinaryManager
import com.familychurch.app.data.RoleManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentManagementScreen() {
    val authController = remember { AuthControllerSingleton.getInstance() }
    val scope = rememberCoroutineScope()
    val db = FirebaseFirestore.getInstance()
    
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    
    // Responsive text size and labels based on screen width
    val tabTextStyle = when {
        screenWidth < 360.dp -> MaterialTheme.typography.labelSmall
        screenWidth < 400.dp -> MaterialTheme.typography.labelMedium
        else -> MaterialTheme.typography.bodyMedium
    }
    
    // Use shorter labels for small screens
    val useShortLabels = screenWidth < 380.dp
    
    var selectedTab by remember { mutableIntStateOf(0) }
    
    var announcement by remember { mutableStateOf("") }
    var prayerOfTheDay by remember { mutableStateOf("") }
    var dailyBibleVerse by remember { mutableStateOf("") }
    var faithConfession by remember { mutableStateOf("") }
    
    var isLoading by remember { mutableStateOf(true) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Load existing content
    LaunchedEffect(Unit) {
        try {
            val doc = db.collection("content").document("daily").get().await()
            announcement = doc.getString("announcement") ?: ""
            prayerOfTheDay = doc.getString("prayerOfTheDay") ?: ""
            dailyBibleVerse = doc.getString("dailyBibleVerse") ?: ""
            faithConfession = doc.getString("faithConfession") ?: ""
        } catch (e: Exception) {
            errorMessage = "Failed to load content: ${e.message}"
        } finally {
            isLoading = false
        }
    }
    
    // Check permissions
    if (!RoleManager.canManageContent(authController.currentUser)) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Access Denied", style = MaterialTheme.typography.titleLarge)
        }
        return
    }
    
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Tabs - Scrollable and Responsive
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 8.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { 
                    Text(
                        if (useShortLabels) "Announce" else "Announcement", 
                        style = tabTextStyle
                    ) 
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Prayer", style = tabTextStyle) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { 
                    Text(
                        if (useShortLabels) "Verse" else "Bible Verse", 
                        style = tabTextStyle
                    ) 
                }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Confession", style = tabTextStyle) }
            )
        }
        
        // Tab Content
        when (selectedTab) {
            0 -> AnnouncementTab(
                db = db,
                authController = authController,
                successMessage = successMessage,
                errorMessage = errorMessage,
                onClearMessages = { successMessage = null; errorMessage = null },
                onSuccess = { successMessage = it },
                onError = { errorMessage = it }
            )
            1 -> ContentTab(
                title = "Prayer of the Day",
                value = prayerOfTheDay,
                onValueChange = { prayerOfTheDay = it },
                placeholder = "Enter prayer...",
                onSave = {
                    scope.launch {
                        try {
                            db.collection("content").document("daily")
                                .update(
                                    "prayerOfTheDay", prayerOfTheDay,
                                    "lastUpdatedBy", authController.currentUser?.name,
                                    "lastUpdatedAt", com.google.firebase.Timestamp.now()
                                ).await()
                            successMessage = "Prayer updated successfully!"
                        } catch (e: Exception) {
                            errorMessage = "Failed to save: ${e.message}"
                        }
                    }
                },
                successMessage = successMessage,
                errorMessage = errorMessage,
                onClearMessages = { successMessage = null; errorMessage = null }
            )
            2 -> ContentTab(
                title = "Daily Bible Verse",
                value = dailyBibleVerse,
                onValueChange = { dailyBibleVerse = it },
                placeholder = "Enter Bible verse...",
                onSave = {
                    scope.launch {
                        try {
                            db.collection("content").document("daily")
                                .update(
                                    "dailyBibleVerse", dailyBibleVerse,
                                    "lastUpdatedBy", authController.currentUser?.name,
                                    "lastUpdatedAt", com.google.firebase.Timestamp.now()
                                ).await()
                            successMessage = "Bible verse updated successfully!"
                        } catch (e: Exception) {
                            errorMessage = "Failed to save: ${e.message}"
                        }
                    }
                },
                successMessage = successMessage,
                errorMessage = errorMessage,
                onClearMessages = { successMessage = null; errorMessage = null }
            )
            3 -> ContentTab(
                title = "Faith Confessions",
                value = faithConfession,
                onValueChange = { faithConfession = it },
                placeholder = "Enter confession...",
                onSave = {
                    scope.launch {
                        try {
                            db.collection("content").document("daily")
                                .update(
                                    "faithConfession", faithConfession,
                                    "lastUpdatedBy", authController.currentUser?.name,
                                    "lastUpdatedAt", com.google.firebase.Timestamp.now()
                                ).await()
                            successMessage = "Faith confession updated successfully!"
                        } catch (e: Exception) {
                            errorMessage = "Failed to save: ${e.message}"
                        }
                    }
                },
                successMessage = successMessage,
                errorMessage = errorMessage,
                onClearMessages = { successMessage = null; errorMessage = null }
            )
        }
    }
}

@Composable
private fun ContentTab(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSave: () -> Unit,
    successMessage: String?,
    errorMessage: String?,
    onClearMessages: () -> Unit
) {
    var isSaving by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Success/Error messages
        successMessage?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(3000)
                onClearMessages()
            }
        }
        
        errorMessage?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(3000)
                onClearMessages()
            }
        }
        
        // Content Editor
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 250.dp),
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
            minLines = 10,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        
        Text(
            text = "${value.length} characters",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        // Save Button
        Button(
            onClick = {
                isSaving = true
                onSave()
                isSaving = false
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving && value.isNotBlank()
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(if (isSaving) "Saving..." else "Save")
        }
    }
}

data class AnnouncementData(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val createdAt: com.google.firebase.Timestamp = com.google.firebase.Timestamp.now(),
    val createdBy: String = "",
    val order: Int = 0
)

@Composable
fun AnnouncementTab(
    db: FirebaseFirestore,
    authController: com.familychurch.app.FirebaseAuthController,
    successMessage: String?,
    errorMessage: String?,
    onClearMessages: () -> Unit,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    var announcements by remember { mutableStateOf<List<AnnouncementData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    
    // Load announcements from Firestore
    LaunchedEffect(Unit) {
        try {
            db.collection("announcements")
                .orderBy("order")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        onError("Failed to load: ${error.message}")
                        return@addSnapshotListener
                    }
                    
                    announcements = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            AnnouncementData(
                                id = doc.id,
                                title = doc.getString("title") ?: "",
                                description = doc.getString("description") ?: "",
                                imageUrl = doc.getString("imageUrl") ?: "",
                                createdAt = doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now(),
                                createdBy = doc.getString("createdBy") ?: "",
                                order = doc.getLong("order")?.toInt() ?: 0
                            )
                        } catch (e: Exception) {
                            null
                        }
                    } ?: emptyList()
                    isLoading = false
                }
        } catch (e: Exception) {
            onError("Failed to load: ${e.message}")
            isLoading = false
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Success/Error messages
        successMessage?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(3000)
                onClearMessages()
            }
        }
        
        errorMessage?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(3000)
                onClearMessages()
            }
        }
        
        // Add Button
        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("Add Announcement")
        }
        
        // Loading
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        
        // Announcements List
        if (announcements.isEmpty() && !isLoading) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    "No announcements yet. Add your first one!",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        
        announcements.forEach { announcement ->
            AnnouncementCard(
                announcement = announcement,
                onDelete = {
                    scope.launch {
                        try {
                            db.collection("announcements").document(announcement.id).delete().await()
                            onSuccess("Announcement deleted!")
                        } catch (e: Exception) {
                            onError("Failed to delete: ${e.message}")
                        }
                    }
                }
            )
        }
    }
    
    // Add/Edit Dialog
    if (showAddDialog) {
        AnnouncementDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, description, imageUrl ->
                scope.launch {
                    try {
                        val data = hashMapOf(
                            "title" to title,
                            "description" to description,
                            "imageUrl" to imageUrl,
                            "createdAt" to com.google.firebase.Timestamp.now(),
                            "createdBy" to authController.currentUser?.name,
                            "order" to announcements.size
                        )
                        db.collection("announcements").add(data).await()
                        onSuccess("Announcement added!")
                        showAddDialog = false
                    } catch (e: Exception) {
                        onError("Failed to save: ${e.message}")
                    }
                }
            },
            context = context
        )
    }
}

@Composable
fun AnnouncementCard(
    announcement: AnnouncementData,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column {
            // Image
            if (announcement.imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = announcement.imageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentScale = ContentScale.Crop
                )
            }
            
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            announcement.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            announcement.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
    
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Announcement?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AnnouncementDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    context: android.content.Context
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
        uri?.let {
            isUploading = true
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                val cloudinaryManager = CloudinaryManager()
                val result = cloudinaryManager.uploadPostImage(it, context)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    result.fold(
                        onSuccess = { url ->
                            imageUrl = url
                            isUploading = false
                        },
                        onFailure = { error ->
                            android.util.Log.e("AnnouncementDialog", "Upload failed: ${error.message}")
                            isUploading = false
                        }
                    )
                }
            }
        }
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Announcement") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUploading
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Uploading...")
                    } else {
                        Icon(Icons.Outlined.Image, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageUrl.isEmpty()) "Select Image" else "Change Image")
                    }
                }
                
                if (imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, description, imageUrl) },
                enabled = title.isNotBlank() && description.isNotBlank() && !isUploading
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

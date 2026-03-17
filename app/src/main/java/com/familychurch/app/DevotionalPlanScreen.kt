package com.familychurch.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familychurch.app.data.DevotionalDay
import com.familychurch.app.data.DevotionalPlan
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DevotionalPlanScreen(authController: FirebaseAuthController) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Create Plan", "View All Plans")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> CreateDevotionalPlanTab(authController)
            1 -> ViewAllPlansTab()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateDevotionalPlanTab(authController: FirebaseAuthController) {
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var uploadedImageUrl by remember { mutableStateOf<String?>(null) }
    var days by remember { mutableStateOf(listOf<DevotionalDay>()) }
    var hashtags by remember { mutableStateOf(listOf<String>()) }
    var hashtagInput by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudinaryManager = remember { CloudinaryManager() }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
        uploadedImageUrl = null
    }
    
    fun addDay() {
        days = days + DevotionalDay(dayNumber = days.size + 1, title = "")
    }
    
    fun removeDay(index: Int) {
        days = days.filterIndexed { i, _ -> i != index }
            .mapIndexed { i, day -> day.copy(dayNumber = i + 1) }
    }
    
    fun updateDayTitle(index: Int, newTitle: String) {
        days = days.mapIndexed { i, day ->
            if (i == index) day.copy(title = newTitle) else day
        }
    }
    
    fun addHashtag() {
        val tag = hashtagInput.trim()
        if (tag.isNotEmpty() && !hashtags.contains(tag)) {
            val formattedTag = if (tag.startsWith("#")) tag else "#$tag"
            hashtags = hashtags + formattedTag
            hashtagInput = ""
        }
    }
    
    fun removeHashtag(tag: String) {
        hashtags = hashtags.filter { it != tag }
    }
    
    fun savePlan() {
        scope.launch {
            try {
                isUploading = true
                errorMessage = null
                
                // Upload image if selected
                var finalImageUrl = uploadedImageUrl
                if (imageUri != null && uploadedImageUrl == null) {
                    val result = cloudinaryManager.uploadPostImage(imageUri!!, context)
                    if (result.isSuccess) {
                        finalImageUrl = result.getOrNull()
                    } else {
                        throw result.exceptionOrNull() ?: Exception("Upload failed")
                    }
                }
                
                // Create plan
                val plan = DevotionalPlan(
                    id = "",
                    title = title,
                    details = details,
                    imageUrl = finalImageUrl,
                    createdBy = authController.currentUser?.id ?: "",
                    days = days,
                    hashtags = hashtags
                )
                
                // Save to Firestore
                val db = FirebaseFirestore.getInstance()
                db.collection("devotionalPlans")
                    .add(plan)
                    .await()
                
                // Reset form
                title = ""
                details = ""
                imageUri = null
                uploadedImageUrl = null
                days = emptyList()
                hashtags = emptyList()
                hashtagInput = ""
                showSuccessDialog = true
                
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to create plan"
            } finally {
                isUploading = false
            }
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                Text(
                    "Create Devotional Plan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Image Upload
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clickable { imagePickerLauncher.launch("image/*") },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageUri != null) {
                            AsyncImage(
                                model = imageUri,
                                contentDescription = "Plan Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (uploadedImageUrl != null) {
                            AsyncImage(
                                model = uploadedImageUrl,
                                contentDescription = "Plan Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Tap to upload image",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            
            // Title
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Plan Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            
            // Details
            item {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Plan Details") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )
            }
            
            // Hashtags Section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Hashtags",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    
                    // Hashtag Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hashtagInput,
                            onValueChange = { hashtagInput = it },
                            label = { Text("Add hashtag") },
                            placeholder = { Text("e.g., prayer, faith") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Tag, "Hashtag")
                            },
                            trailingIcon = {
                                if (hashtagInput.isNotEmpty()) {
                                    IconButton(onClick = { hashtagInput = "" }) {
                                        Icon(Icons.Default.Clear, "Clear")
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { addHashtag() },
                            enabled = hashtagInput.trim().isNotEmpty()
                        ) {
                            Icon(Icons.Default.Add, "Add Hashtag")
                        }
                    }
                    
                    // Display Hashtags
                    if (hashtags.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hashtags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.clickable { removeHashtag(tag) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            tag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Days Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Days",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { addDay() }) {
                        Icon(Icons.Default.Add, "Add Day")
                    }
                }
            }
            
            // Days List
            itemsIndexed(days) { index, day ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Day ${day.dayNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(60.dp)
                        )
                        OutlinedTextField(
                            value = day.title,
                            onValueChange = { updateDayTitle(index, it) },
                            placeholder = { Text("Day title") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = { removeDay(index) }) {
                            Icon(
                                Icons.Default.Delete,
                                "Remove",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            
            // Error Message
            if (errorMessage != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            errorMessage!!,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            
            // Create Button
            item {
                Button(
                    onClick = { savePlan() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = title.isNotBlank() && details.isNotBlank() && 
                             days.isNotEmpty() && days.all { it.title.isNotBlank() } && !isUploading
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Creating...")
                    } else {
                        Icon(Icons.Default.Check, "Create")
                        Spacer(Modifier.width(8.dp))
                        Text("Create Plan")
                    }
                }
            }
            
            // Bottom spacing
            item {
                Spacer(Modifier.height(16.dp))
            }
        }
        

        
        
        // Success Dialog
        if (showSuccessDialog) {
            AlertDialog(
                onDismissRequest = { showSuccessDialog = false },
                icon = { Icon(Icons.Default.CheckCircle, null) },
                title = { Text("Success") },
                text = { Text("Devotional plan created successfully!") },
                confirmButton = {
                    TextButton(onClick = { showSuccessDialog = false }) {
                        Text("OK")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViewAllPlansTab() {
    var plans by remember { mutableStateOf<List<DevotionalPlan>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(Unit) {
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = db.collection("devotionalPlans")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()
            
            plans = snapshot.documents.mapNotNull { doc ->
                try {
                    DevotionalPlan(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        details = doc.getString("details") ?: "",
                        imageUrl = doc.getString("imageUrl"),
                        createdBy = doc.getString("createdBy") ?: "",
                        hashtags = (doc.get("hashtags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        days = (doc.get("days") as? List<*>)?.mapNotNull { dayData ->
                            (dayData as? Map<*, *>)?.let {
                                DevotionalDay(
                                    dayNumber = (it["dayNumber"] as? Long)?.toInt() ?: 0,
                                    title = it["title"] as? String ?: ""
                                )
                            }
                        } ?: emptyList()
                    )
                } catch (e: Exception) {
                    null
                }
            }
            isLoading = false
        } catch (e: Exception) {
            errorMessage = e.message
            isLoading = false
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Error loading plans",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMessage ?: "Unknown error",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            plans.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "No plans created yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Create your first devotional plan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(plans.size) { index ->
                        DevotionalPlanCard(plans[index])
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevotionalPlanCard(plan: DevotionalPlan) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Image
            if (plan.imageUrl != null) {
                coil.compose.AsyncImage(
                    model = plan.imageUrl,
                    contentDescription = plan.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            
            // Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    plan.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    plan.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                
                // Hashtags
                if (plan.hashtags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        plan.hashtags.take(5).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    tag,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${plan.days.size} days",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = { /* TODO: Start plan */ },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Start Plan")
                    }
                }
            }
        }
    }
}

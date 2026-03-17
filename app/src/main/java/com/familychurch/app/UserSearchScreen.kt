package com.familychurch.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familychurch.app.data.FirebasePost
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import androidx.core.text.HtmlCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSearchScreen(
    onBackClick: () -> Unit,
    onUserClick: (String) -> Unit,
    onPostClick: ((String) -> Unit)? = null
) {
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUserId = authController.currentUser?.id
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<User>>(emptyList()) }
    var postResults by remember { mutableStateOf<List<FirebasePost>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    
    LaunchedEffect(searchQuery) {
        if (searchQuery.length >= 2) {
            isSearching = true
            try {
                val db = FirebaseFirestore.getInstance()
                val queryLower = searchQuery.lowercase()
                
                // Search users
                val usersSnapshot = db.collection("users").get().await()
                searchResults = usersSnapshot.documents.mapNotNull { doc ->
                    try {
                        val userId = doc.id
                        val email = doc.getString("email") ?: ""
                        val name = doc.getString("name") ?: ""
                        val profileImageUri = doc.getString("profileImageUri")
                        val coverImageUri = doc.getString("coverImageUri")
                        val phoneNumber = doc.getString("phoneNumber")
                        val roleStr = doc.getString("role")
                        val subRole = doc.getString("subRole")
                        val bio = doc.getString("bio")
                        val lifeVerse = doc.getString("lifeVerse")
                        
                        val user = User(
                            id = userId,
                            email = email,
                            name = name,
                            profileImageUri = profileImageUri,
                            coverImageUri = coverImageUri,
                            phoneNumber = phoneNumber,
                            role = com.familychurch.app.data.UserRole.fromString(roleStr),
                            subRole = subRole,
                            bio = bio,
                            lifeVerse = lifeVerse
                        )
                        
                        // Filter by name, email, or bio
                        if (user.name.lowercase().contains(queryLower) ||
                            user.email.lowercase().contains(queryLower) ||
                            (user.bio?.lowercase()?.contains(queryLower) == true)) {
                            user
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("UserSearchScreen", "Error parsing user: ${e.message}")
                        null
                    }
                }
                
                // Search posts
                val postsSnapshot = db.collection("posts").get().await()
                    
                postResults = postsSnapshot.documents.mapNotNull { doc ->
                    try {
                        val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                        if (post != null) {
                            val contentText = HtmlCompat.fromHtml(post.content, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
                            // Search in content, author name, or post type
                            if (contentText.lowercase().contains(queryLower) ||
                                post.authorName.lowercase().contains(queryLower) ||
                                post.type.lowercase().contains(queryLower)) {
                                post
                            } else {
                                null
                            }
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("UserSearchScreen", "Error parsing post: ${e.message}")
                        null
                    }
                }.sortedByDescending { it.timestamp }
                
            } catch (e: Exception) {
                android.util.Log.e("UserSearchScreen", "Search error: ${e.message}", e)
            } finally {
                isSearching = false
            }
        } else {
            searchResults = emptyList()
            postResults = emptyList()
        }
    }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = { Text("Search users, posts, content...") },
            leadingIcon = { Icon(Icons.Default.Search, "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, "Clear")
                    }
                }
            },
            singleLine = true
        )
        
        if (searchQuery.length >= 2) {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Users (${searchResults.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Posts (${postResults.size})") }
                )
            }
        }
        
        when {
            isSearching -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            searchQuery.isEmpty() -> {
                // Show Trending and Popular sections when not searching
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    item {
                        TrendingDevotionalSection()
                    }
                    
                    item {
                        Spacer(Modifier.height(24.dp))
                    }
                    
                    item {
                        PopularDevotionalSection()
                    }
                    
                    item {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
            selectedTab == 0 && searchResults.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.PersonOff,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "No users found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            selectedTab == 1 && postResults.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Article,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "No posts found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            else -> {
                LazyColumn {
                    if (selectedTab == 0) {
                        items(searchResults) { user ->
                            UserSearchItem(
                                user = user,
                                onClick = { 
                                    if (user.id == currentUserId) {
                                        onUserClick("account")
                                    } else {
                                        onUserClick(user.id)
                                    }
                                }
                            )
                        }
                    } else {
                        items(postResults, key = { it.id }) { post ->
                            PostSearchItem(
                                post = post,
                                searchQuery = searchQuery,
                                onClick = { onPostClick?.invoke(post.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserSearchItem(user: User, onClick: () -> Unit) {
    val profileUri = user.profileImageUri
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                .data(
                    if (profileUri != null && profileUri.isNotEmpty()) {
                        profileUri
                    } else {
                        "https://ui-avatars.com/api/?name=${user.name.replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                    }
                )
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        
        Spacer(Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                user.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "@${user.email.substringBefore("@")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PostSearchItem(post: FirebasePost, searchQuery: String, onClick: () -> Unit) {
    val contentText = remember(post.content) {
        HtmlCompat.fromHtml(post.content, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(
                            if (!post.authorImage.isNullOrEmpty() && post.authorImage.startsWith("http")) {
                                post.authorImage
                            } else {
                                "https://ui-avatars.com/api/?name=${post.authorName.replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                            }
                        )
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Spacer(Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        post.authorName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatTimestamp(post.timestamp.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                PostTypeChip(post.type)
            }
            
            Spacer(Modifier.height(12.dp))
            
            Text(
                contentText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(8.dp))
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${post.likes.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Comment,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${post.comments.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}


@Composable
fun TrendingDevotionalSection() {
    var plans by remember { mutableStateOf<List<com.familychurch.app.data.DevotionalPlan>>(emptyList()) }
    var creators by remember { mutableStateOf<Map<String, User>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = db.collection("devotionalPlans")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()
            
            val loadedPlans = snapshot.documents.mapNotNull { doc ->
                try {
                    com.familychurch.app.data.DevotionalPlan(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        details = doc.getString("details") ?: "",
                        imageUrl = doc.getString("imageUrl"),
                        createdBy = doc.getString("createdBy") ?: "",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        hashtags = (doc.get("hashtags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        days = (doc.get("days") as? List<*>)?.mapNotNull { dayData ->
                            (dayData as? Map<*, *>)?.let {
                                com.familychurch.app.data.DevotionalDay(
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
            
            plans = loadedPlans
            
            // Load creator info
            val creatorIds = loadedPlans.map { it.createdBy }.distinct()
            val creatorMap = mutableMapOf<String, User>()
            
            creatorIds.forEach { creatorId ->
                if (creatorId.isNotEmpty()) {
                    try {
                        val userDoc = db.collection("users").document(creatorId).get().await()
                        if (userDoc.exists()) {
                            creatorMap[creatorId] = User(
                                id = creatorId,
                                email = userDoc.getString("email") ?: "",
                                name = userDoc.getString("name") ?: "Unknown",
                                profileImageUri = userDoc.getString("profileImageUri")
                            )
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("TrendingSection", "Error loading creator: ${e.message}")
                    }
                }
            }
            
            creators = creatorMap
            isLoading = false
        } catch (e: Exception) {
            android.util.Log.e("TrendingSection", "Error loading plans: ${e.message}")
            isLoading = false
        }
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Trending",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(Modifier.height(12.dp))
        
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No trending devotionals yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans.size) { index ->
                    DevotionalPlanHorizontalCard(
                        plan = plans[index],
                        creator = creators[plans[index].createdBy]
                    )
                }
            }
        }
    }
}

@Composable
fun PopularDevotionalSection() {
    var plans by remember { mutableStateOf<List<com.familychurch.app.data.DevotionalPlan>>(emptyList()) }
    var creators by remember { mutableStateOf<Map<String, User>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = db.collection("devotionalPlans")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()
            
            val loadedPlans = snapshot.documents.mapNotNull { doc ->
                try {
                    com.familychurch.app.data.DevotionalPlan(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        details = doc.getString("details") ?: "",
                        imageUrl = doc.getString("imageUrl"),
                        createdBy = doc.getString("createdBy") ?: "",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        hashtags = (doc.get("hashtags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        days = (doc.get("days") as? List<*>)?.mapNotNull { dayData ->
                            (dayData as? Map<*, *>)?.let {
                                com.familychurch.app.data.DevotionalDay(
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
            
            plans = loadedPlans
            
            // Load creator info
            val creatorIds = loadedPlans.map { it.createdBy }.distinct()
            val creatorMap = mutableMapOf<String, User>()
            
            creatorIds.forEach { creatorId ->
                if (creatorId.isNotEmpty()) {
                    try {
                        val userDoc = db.collection("users").document(creatorId).get().await()
                        if (userDoc.exists()) {
                            creatorMap[creatorId] = User(
                                id = creatorId,
                                email = userDoc.getString("email") ?: "",
                                name = userDoc.getString("name") ?: "Unknown",
                                profileImageUri = userDoc.getString("profileImageUri")
                            )
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("PopularSection", "Error loading creator: ${e.message}")
                    }
                }
            }
            
            creators = creatorMap
            isLoading = false
        } catch (e: Exception) {
            android.util.Log.e("PopularSection", "Error loading plans: ${e.message}")
            isLoading = false
        }
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Popular Devotional Plans",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(Modifier.height(12.dp))
        
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No popular devotionals yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans.size) { index ->
                    DevotionalPlanHorizontalCard(
                        plan = plans[index],
                        creator = creators[plans[index].createdBy]
                    )
                }
            }
        }
    }
}

@Composable
fun DevotionalPlanHorizontalCard(
    plan: com.familychurch.app.data.DevotionalPlan,
    creator: User?
) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .height(200.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Background Image
            if (plan.imageUrl != null) {
                AsyncImage(
                    model = plan.imageUrl,
                    contentDescription = plan.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.7f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            // Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Days badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        "${plan.days.size} days",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                
                // Title and Creator
                Column {
                    Text(
                        plan.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (plan.imageUrl != null) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    // Creator info
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                .data(
                                    if (creator?.profileImageUri != null && creator.profileImageUri.isNotEmpty()) {
                                        creator.profileImageUri
                                    } else {
                                        "https://ui-avatars.com/api/?name=${(creator?.name ?: "Unknown").replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                                    }
                                )
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        
                        Spacer(Modifier.width(8.dp))
                        
                        Text(
                            creator?.name ?: "Unknown",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (plan.imageUrl != null) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

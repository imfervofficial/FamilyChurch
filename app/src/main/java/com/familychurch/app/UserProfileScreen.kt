package com.familychurch.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    userId: String,
    onBackClick: () -> Unit,
    onNavigateToPostDetail: (String, Boolean) -> Unit,
    postsViewModel: PostsViewModel
) {
    var user by remember { mutableStateOf<User?>(null) }
    var userPosts by remember { mutableStateOf<List<FirebasePost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var stats by remember { mutableStateOf(ProfileStats()) }
    val authController = remember { AuthControllerSingleton.getInstance() }
    val currentUserId = authController.currentUser?.id
    
    LaunchedEffect(userId) {
        isLoading = true
        val db = FirebaseFirestore.getInstance()
        
        // Set up real-time listener for user data
        val userListener = db.collection("users").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("UserProfileScreen", "Error listening to user: ${error.message}")
                    isLoading = false
                    return@addSnapshotListener
                }
                
                if (snapshot != null && snapshot.exists()) {
                    val email = snapshot.getString("email") ?: ""
                    val name = snapshot.getString("name") ?: ""
                    val profileImageUri = snapshot.getString("profileImageUri")
                    val coverImageUri = snapshot.getString("coverImageUri")
                    val phoneNumber = snapshot.getString("phoneNumber")
                    val roleStr = snapshot.getString("role")
                    val subRole = snapshot.getString("subRole")
                    val bio = snapshot.getString("bio")
                    val lifeVerse = snapshot.getString("lifeVerse")
                    
                    user = User(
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
                } else {
                    android.util.Log.e("UserProfileScreen", "User document not found for ID: $userId")
                }
            }
        
        try {
            val postsSnapshot = db.collection("posts")
                .whereEqualTo("authorId", userId)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get().await()
            
            userPosts = postsSnapshot.documents.mapNotNull { doc ->
                try {
                    val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                    if (post?.isActive == true) {
                        android.util.Log.d("UserProfileScreen", "Post loaded: ${post.id}, likes: ${post.likes.size}")
                        post
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    android.util.Log.e("UserProfileScreen", "Error parsing post: ${e.message}")
                    null
                }
            }
            
            android.util.Log.d("UserProfileScreen", "Total posts fetched: ${postsSnapshot.size()}, active posts: ${userPosts.size}")
        } catch (e: Exception) {
            android.util.Log.e("UserProfileScreen", "Error fetching posts: ${e.message}", e)
            try {
                val postsSnapshot = db.collection("posts")
                    .whereEqualTo("authorId", userId)
                    .get().await()
                
                userPosts = postsSnapshot.documents.mapNotNull { doc ->
                    try {
                        val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                        if (post?.isActive == true) post else null
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.timestamp }
                
                android.util.Log.d("UserProfileScreen", "Loaded ${userPosts.size} posts without ordering")
            } catch (e2: Exception) {
                android.util.Log.e("UserProfileScreen", "Failed to load posts: ${e2.message}", e2)
            }
        } finally {
            val totalLikes = userPosts.sumOf { it.likes.size }
            stats = ProfileStats(
                postsCount = userPosts.size,
                likesCount = totalLikes,
                achievementsCount = 0
            )
            
            android.util.Log.d("UserProfileScreen", "Loaded ${userPosts.size} posts, total likes: $totalLikes")
            isLoading = false
        }
    }
    
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else if (user == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("User not found")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "header") {
                UserProfileHeader(user!!, stats)
            }
            
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Posts (${userPosts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
            }
            
            if (userPosts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Article,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "No posts yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                items(userPosts, key = { it.id }) { post ->
                    val allPosts by postsViewModel.posts.collectAsState()
                    val livePost = allPosts.find { it.id == post.id } ?: post
                    
                    SocialMediaPost(
                        post = livePost,
                        currentUserId = currentUserId ?: "",
                        onLikeClick = { postsViewModel.toggleLike(livePost.id) },
                        onCommentClick = { onNavigateToPostDetail(livePost.id, true) },
                        onViewPostClick = { onNavigateToPostDetail(livePost.id, false) },
                        onSaveClick = { postsViewModel.toggleSave(livePost.id) },
                        onUserClick = { }
                    )
                }
            }
        }
    }
}

@Composable
fun UserProfileHeader(user: User, stats: ProfileStats) {
    val coverUri = user.coverImageUri
    val profileUri = user.profileImageUri
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            if (coverUri != null && coverUri.isNotEmpty()) {
                var imageLoaded by remember { mutableStateOf(false) }
                
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(coverUri)
                        .crossfade(false)
                        .memoryCacheKey(coverUri)
                        .diskCacheKey(coverUri)
                        .build(),
                    contentDescription = "Cover Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.familychurch_ic),
                    error = painterResource(R.drawable.familychurch_ic),
                    onSuccess = { 
                        imageLoaded = true
                        android.util.Log.d("UserProfileScreen", "Cover image loaded")
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        )
                )
            }
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            InlineStatItem(icon = R.drawable.heart_like_ic, value = stats.likesCount.toString())
            Spacer(Modifier.width(12.dp))
            InlineStatItem(icon = R.drawable.post_ic, value = stats.postsCount.toString())
            Spacer(Modifier.width(12.dp))
            InlineStatItem(icon = R.drawable.achievement_ic, value = stats.achievementsCount.toString())
        }
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-80).dp)
                .padding(start = 16.dp)
        ) {
            Box(modifier = Modifier.size(120.dp)) {
                val displayImage = if (profileUri != null && profileUri.isNotEmpty()) {
                    profileUri
                } else {
                    "https://ui-avatars.com/api/?name=${user.name.replace(" ", "+")}&background=4CAF50&color=fff&size=256"
                }

                AsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(displayImage)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Profile Picture",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.familychurch_ic),
                    error = painterResource(R.drawable.familychurch_ic)
                )
            }
        }
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-60).dp)
                .padding(start = 16.dp, end = 16.dp)
        ) {
            Text(
                user.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "@${user.email.substringBefore("@")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            user.bio?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

package com.familychurch.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.core.text.HtmlCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import com.familychurch.app.data.FirebasePost
import com.familychurch.app.data.Book
import com.google.accompanist.pager.ExperimentalPagerApi
import com.google.accompanist.pager.HorizontalPager
import com.google.accompanist.pager.rememberPagerState
import com.google.accompanist.pager.HorizontalPagerIndicator
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.input.nestedscroll.nestedScroll
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    onNavigateToCreatePost: () -> Unit = {},
    onNavigateToPostDetail: (String, Boolean) -> Unit = { _, _ -> },
    postsViewModel: PostsViewModel,
    selectedTabIndex: Int = 0,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    onNavigateToUserProfile: ((String) -> Unit)? = null
) {
    val posts by postsViewModel.posts.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val authController = remember { AuthControllerSingleton.getInstance() }
    val isConnected = rememberNetworkState()
    
    android.util.Log.e("HomeScreen", "")
    android.util.Log.e("HomeScreen", "======== HOME SCREEN RECOMPOSITION ========")
    android.util.Log.e("HomeScreen", "📊 Posts in state: ${posts.size}")
    android.util.Log.e("HomeScreen", "📑 Selected tab: $selectedTabIndex")
    posts.forEachIndexed { index, post ->
        android.util.Log.e("HomeScreen", "   ${index + 1}. ${post.id} (${post.comments.size} comments)")
    }
    android.util.Log.e("HomeScreen", "========================================")
    
    // Track previous login state to detect actual logout events
    var previousLoginState by remember { mutableStateOf(authController.isLoggedIn) }
    
    // Only clear posts when user actually logs out (transition from logged-in to logged-out)
    LaunchedEffect(authController.isLoggedIn) {
        if (previousLoginState && !authController.isLoggedIn) {
            // User just logged out
            android.util.Log.d("HomeScreen", "User logged out, clearing posts")
            postsViewModel.clearPosts()
        }
        previousLoginState = authController.isLoggedIn
    }
    
    val currentUserId = authController.currentUser?.id ?: run {
        val prefs = context.getSharedPreferences("device_prefs", android.content.Context.MODE_PRIVATE)
        var deviceId = prefs.getString("device_id", null)
        if (deviceId == null) {
            deviceId = "device_${java.util.UUID.randomUUID().toString().take(8)}"
            prefs.edit().putString("device_id", deviceId).apply()
        }
        deviceId
    }
    
    var showLoginDialog by remember { mutableStateOf(false) }
    
        // Tab Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTabIndex) {
                0 -> TodayTab(
                    posts = posts,
                    currentUserId = currentUserId,
                    onLikeClick = { postId -> postsViewModel.toggleLike(postId) },
                    onViewPostClick = onNavigateToPostDetail,
                    postsViewModel = postsViewModel,
                    onBottomBarVisibilityChange = onBottomBarVisibilityChange,
                    onSeeAllBooksClick = {
                        // TODO: Add navigation to all books screen when route is created
                        // For now, you can show a toast or dialog
                    },
                    isConnected = isConnected
                )
                1 -> WallOfFaithTab(
                    posts = posts,
                    currentUserId = currentUserId,
                    onLikeClick = { postId -> postsViewModel.toggleLike(postId) },
                    onViewPostClick = onNavigateToPostDetail,
                    onNavigateToCreatePost = onNavigateToCreatePost,
                    authController = authController,
                    showLoginDialog = showLoginDialog,
                    onShowLoginDialog = { showLoginDialog = it },
                    postsViewModel = postsViewModel,
                    onBottomBarVisibilityChange = onBottomBarVisibilityChange,
                    isConnected = isConnected,
                    onUserClick = onNavigateToUserProfile
                )
            }
        }
    
    // Login required dialog
    if (showLoginDialog) {
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            title = { Text("Login Required") },
            text = { Text("Please login to share devotions and connect with the church community.") },
            confirmButton = {
                TextButton(onClick = { showLoginDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun TodayTab(
    posts: List<FirebasePost>,
    currentUserId: String,
    onLikeClick: (String) -> Unit,
    onViewPostClick: (String, Boolean) -> Unit,
    postsViewModel: PostsViewModel,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    onSeeAllBooksClick: () -> Unit = {},
    isConnected: Boolean = true
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val authController = remember { AuthControllerSingleton.getInstance() }
    
    if (!isConnected) {
        NoInternetConnectionScreen(
            onRetry = { postsViewModel.refreshPosts() }
        )
        return
    }
    
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { AnnouncementSection() }
        item { PrayerOfTheDaySection() }
        item { DailyBibleVerseSection(onSeeAllClick = onSeeAllBooksClick) }
        item { FaithConfessionsSection() }
    }
}

@Composable
fun WallOfFaithTab(
    posts: List<FirebasePost>,
    currentUserId: String,
    onLikeClick: (String) -> Unit,
    onViewPostClick: (String, Boolean) -> Unit,
    onNavigateToCreatePost: () -> Unit,
    authController: FirebaseAuthController,
    showLoginDialog: Boolean,
    onShowLoginDialog: (Boolean) -> Unit,
    postsViewModel: PostsViewModel,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    isConnected: Boolean = true,
    onUserClick: ((String) -> Unit)? = null
) {
    var isRefreshing by remember { mutableStateOf(false) }
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing)
    
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            postsViewModel.refreshPosts()
            kotlinx.coroutines.delay(1000)
            isRefreshing = false
        }
    }
    // Only refresh if posts are truly empty when WallOfFaithTab becomes visible
    LaunchedEffect(Unit) {
        android.util.Log.e("WallOfFaithTab", "")
        android.util.Log.e("WallOfFaithTab", "========================================")
        android.util.Log.e("WallOfFaithTab", "🏛️ WALL OF FAITH TAB LOADED")
        android.util.Log.e("WallOfFaithTab", "   Posts: ${posts.size}")
        android.util.Log.e("WallOfFaithTab", "   Logged in: ${authController.isLoggedIn}")
        android.util.Log.e("WallOfFaithTab", "========================================")
        
        // REMOVED: Don't call refreshPosts - let the real-time listener handle everything
    }
    
    val communityPosts = posts.filter { post ->
        android.util.Log.d("WallOfFaithTab", "Filtering post: ${post.id}, type=${post.type}, authorId=${post.authorId}, logged in=${authController.isLoggedIn}")
        
        // Show all posts for non-logged-in users, or filter for logged-in users
        if (!authController.isLoggedIn) {
            // Show all posts for guests
            android.util.Log.d("WallOfFaithTab", "Guest user - showing post ${post.id}")
            true
        } else {
            // For logged-in users, show community posts (exclude admin-only content)
            val shouldShow = when (post.type) {
                "PRAYER_REQUEST", "EVENT", "VERSE", "THOUGHTS" -> {
                    android.util.Log.d("WallOfFaithTab", "Community post type ${post.type} - showing post ${post.id}")
                    true
                }
                "DEVOTION" -> {
                    // Show all devotions except those specifically marked as admin-only
                    val isAdminOnly = post.authorId == "admin" || post.authorName.contains("admin", ignoreCase = true)
                    android.util.Log.d("WallOfFaithTab", "Devotion post ${post.id}: authorId=${post.authorId}, authorName=${post.authorName}, isAdminOnly=$isAdminOnly")
                    !isAdminOnly
                }
                "ANNOUNCEMENT" -> {
                    // Show announcements in Wall of Faith too
                    android.util.Log.d("WallOfFaithTab", "Announcement post - showing post ${post.id}")
                    true
                }
                else -> {
                    android.util.Log.d("WallOfFaithTab", "Unknown post type ${post.type} - showing post ${post.id}")
                    true
                }
            }
            shouldShow
        }
    }
    
    android.util.Log.e("WallOfFaithTab", "")
    android.util.Log.e("WallOfFaithTab", "======== WALL OF FAITH FILTERING ========")
    android.util.Log.e("WallOfFaithTab", "📊 Total posts received: ${posts.size}")
    android.util.Log.e("WallOfFaithTab", "📊 Community posts after filter: ${communityPosts.size}")
    android.util.Log.e("WallOfFaithTab", "👤 User logged in: ${authController.isLoggedIn}")
    
    posts.forEachIndexed { index, post ->
        android.util.Log.e("WallOfFaithTab", "   ${index + 1}. ${post.id}: type=${post.type}, author=${post.authorName}, authorId=${post.authorId}")
    }
    
    communityPosts.forEachIndexed { index, post ->
        android.util.Log.e("WallOfFaithTab", "   FILTERED ${index + 1}. ${post.id}: type=${post.type}, author=${post.authorName}")
    }
    android.util.Log.e("WallOfFaithTab", "========================================")
    
    // Show no internet screen if offline - no cached data allowed
    if (!isConnected) {
        NoInternetConnectionScreen(
            onRetry = {
                // Trigger a refresh when user taps retry
                postsViewModel.refreshPosts()
            }
        )
        return
    }
    
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val isLoadingMore by postsViewModel.isLoadingMore.collectAsState()
    val hasMorePosts by postsViewModel.hasMorePosts.collectAsState()
    
    val scope = rememberCoroutineScope()
    
    // Track if user has manually scrolled
    var hasUserScrolled by remember { mutableStateOf(false) }
    
    LaunchedEffect(listState) {
        var previousIndex = listState.firstVisibleItemIndex
        var previousScrollOffset = listState.firstVisibleItemScrollOffset
        var scrollStopJob: kotlinx.coroutines.Job? = null
        var isScrolling = false
        
        snapshotFlow { 
            try {
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset 
            } catch (e: Exception) {
                android.util.Log.e("WallOfFaithTab", "Error getting scroll state: ${e.message}")
                previousIndex to previousScrollOffset
            }
        }.collect { (currentIndex, currentScrollOffset) ->
            try {
                if (currentIndex < 0 || currentScrollOffset < 0) {
                    return@collect
                }
                
                // Cancel previous scroll stop detection
                scrollStopJob?.cancel()
                
                // Detect if scrolling
                val hasScrolled = currentIndex != previousIndex || kotlin.math.abs(currentScrollOffset - previousScrollOffset) > 10
                
                if (hasScrolled) {
                    hasUserScrolled = true
                    isScrolling = true
                    
                    val isScrollingDown = if (currentIndex != previousIndex) {
                        currentIndex > previousIndex
                    } else {
                        currentScrollOffset > previousScrollOffset
                    }
                    
                    // Hide bottom bar when scrolling down, show when scrolling up
                    if (currentIndex > 0 || currentScrollOffset > 50) {
                        onBottomBarVisibilityChange(!isScrollingDown)
                        android.util.Log.d("WallOfFaithTab", "Scrolling ${if (isScrollingDown) "DOWN" else "UP"} - Bottom bar: ${!isScrollingDown}")
                    } else {
                        onBottomBarVisibilityChange(true)
                    }
                    
                    // Check if near bottom and load more posts
                    val layoutInfo = listState.layoutInfo
                    val totalItemsCount = layoutInfo.totalItemsCount
                    val lastVisibleItemIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    
                    // Load more when user is 3 items away from the bottom
                    if (isScrollingDown && totalItemsCount > 0 && lastVisibleItemIndex >= totalItemsCount - 3) {
                        if (hasMorePosts && !isLoadingMore) {
                            android.util.Log.d("WallOfFaithTab", "Near bottom, loading more posts...")
                            postsViewModel.loadMorePosts()
                        }
                    }
                    
                    previousIndex = currentIndex
                    previousScrollOffset = currentScrollOffset
                }
                
                // Start scroll stop detection - show bottom bar after 800ms of no scrolling
                scrollStopJob = scope.launch {
                    kotlinx.coroutines.delay(800)
                    if (isScrolling) {
                        isScrolling = false
                        onBottomBarVisibilityChange(true)
                        android.util.Log.d("WallOfFaithTab", "Scrolling STOPPED - Showing bottom bar")
                    }
                }
                
            } catch (e: Exception) {
                android.util.Log.e("WallOfFaithTab", "Error in scroll listener: ${e.message}", e)
            }
        }
    }
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
    SwipeRefresh(
        state = swipeRefreshState,
        onRefresh = { isRefreshing = true }
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        item { 
            CommunityHeader()
            Spacer(Modifier.height(8.dp))
        }
        
        if (communityPosts.isEmpty()) {
            item {
                CommunityEmptyStateCard()
            }
        } else {
            items(
                items = communityPosts,
                key = { post -> 
                    try {
                        post.id
                    } catch (e: Exception) {
                        android.util.Log.e("WallOfFaithTab", "Error getting post ID: ${e.message}")
                        "error_${System.currentTimeMillis()}"
                    }
                },
                contentType = { post -> 
                    try {
                        post.type
                    } catch (e: Exception) {
                        "UNKNOWN"
                    }
                }
            ) { post ->
                val index = communityPosts.indexOf(post)
                // Safe post rendering with error fallback
                if (post.id.isNotEmpty()) {
                    SocialMediaPost(
                        post = post,
                        currentUserId = currentUserId,
                        onLikeClick = remember { { 
                            try {
                                onLikeClick(post.id)
                            } catch (e: Exception) {
                                android.util.Log.e("WallOfFaithTab", "Error in like click: ${e.message}")
                            }
                        } },
                        onCommentClick = remember { { 
                            try {
                                onViewPostClick(post.id, true)
                            } catch (e: Exception) {
                                android.util.Log.e("WallOfFaithTab", "Error in comment click: ${e.message}")
                            }
                        } },
                        onViewPostClick = remember { { 
                            try {
                                onViewPostClick(post.id, false)
                            } catch (e: Exception) {
                                android.util.Log.e("WallOfFaithTab", "Error in view post click: ${e.message}")
                            }
                        } },
                        onSaveClick = remember { { 
                            try {
                                postsViewModel.toggleSave(post.id)
                            } catch (e: Exception) {
                                android.util.Log.e("WallOfFaithTab", "Error in save click: ${e.message}")
                            }
                        } },
                        listState = listState,
                        itemIndex = index + 1, // +1 because header is item 0
                        scope = scope,
                        onUserClick = onUserClick,
                        onDeleteClick = remember { { 
                            try {
                                postsViewModel.deletePost(post.id)
                            } catch (e: Exception) {
                                android.util.Log.e("WallOfFaithTab", "Error in delete click: ${e.message}")
                            }
                        } }
                    )
                } else {
                    // Show error card for invalid posts
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            "Error loading post",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            
            // Loading more indicator
            if (isLoadingMore) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            
            // End of posts message
            if (!hasMorePosts && communityPosts.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "You've reached the end",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    }
  }
}
@Composable
fun CommunityEmptyStateCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Groups,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "No community posts yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Be the first to share a prayer request, thought, or connect with the community!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun DevotionalPost(
    post: FirebasePost,
    currentUserId: String,
    onLikeClick: () -> Unit,
    onViewPostClick: () -> Unit,
    onSaveClick: () -> Unit = {}
) {
    val isLiked = post.likes.contains(currentUserId)
    val likeCount = post.likes.size
    val authController = remember { 
        try {
            AuthControllerSingleton.getInstance()
        } catch (e: Exception) {
            android.util.Log.e("DevotionalPost", "Error getting auth controller: ${e.message}")
            null
        }
    }
    val isSaved = remember(post.savedBy, currentUserId) { 
        try {
            post.savedBy.contains(currentUserId)
        } catch (e: Exception) {
            false
        }
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            // Post Image (if exists)
            post.imageUrl?.let { imageUrl ->
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(imageUrl)
                        .crossfade(false)
                        .size(coil.size.Size.ORIGINAL)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.familychurch_ic),
                    error = painterResource(R.drawable.familychurch_ic)
                )
            }
            
            // Post Content
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                // Post Type Badge
                PostTypeChip(post.type)
                
                Spacer(Modifier.height(12.dp))
                
                // Post Content (Preview for Today tab)
                Text(
                    post.content,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                    maxLines = 4,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                
                Spacer(Modifier.height(16.dp))
                
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
                
                Spacer(Modifier.height(12.dp))
                
                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Like and Share buttons
                    Row {
                        DevotionalActionButton(
                            icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            text = if (likeCount > 0) "$likeCount" else "Like",
                            tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onLikeClick
                        )
                        
                        Spacer(Modifier.width(16.dp))
                        
                        // Only show save button for logged-in users
                        authController?.let { auth ->
                            if (auth.isLoggedIn) {
                                DevotionalActionButton(
                                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    text = "Save",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = onSaveClick
                                )
                            }
                        }
                    }
                    
                    // Read More Button
                    Button(
                        onClick = onViewPostClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "Read More",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TodayHeader() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.WbSunny,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Today's Devotion ☀️",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "\"This is the day the Lord has made; let us rejoice and be glad in it.\" - Psalm 118:24",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun CommunityHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
    ) {
        // Background Image
        AsyncImage(
            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                .data("https://images.unsplash.com/photo-1438232992991-995b7058bbb3?w=800&q=80")
                .crossfade(false)
                .build(),
            contentDescription = "Wall of Faith",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.familychurch_ic),
            error = painterResource(R.drawable.familychurch_ic)
        )
        
        // Dark gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )
        
        // Text content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Groups,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Color.White
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Wall of Faith 🙏",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Share your thoughts, prayers, and connect with our church family",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SocialMediaPost(
    post: FirebasePost,
    currentUserId: String,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onViewPostClick: () -> Unit,
    onSaveClick: () -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState? = null,
    itemIndex: Int = -1,
    scope: kotlinx.coroutines.CoroutineScope? = null,
    onUserClick: ((String) -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showImageDialog by remember { mutableStateOf(false) }
    val isLiked = remember(post.likes, currentUserId) { 
        try {
            post.likes.contains(currentUserId)
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error checking if liked: ${e.message}")
            false
        }
    }
    val likeCount = remember(post.likes) { 
        try {
            post.likes.size
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error getting like count: ${e.message}")
            0
        }
    }
    val commentCount = remember(post.comments) { 
        try {
            post.comments.size
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error getting comment count: ${e.message}")
            0
        }
    }
    val savedCount = remember(post.savedBy) { 
        try {
            post.savedBy.size
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error getting saved count: ${e.message}")
            0
        }
    }
    val authController = remember { 
        try {
            AuthControllerSingleton.getInstance()
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error getting auth controller: ${e.message}")
            null
        }
    }
    val isSaved = remember(post.savedBy, currentUserId) { 
        try {
            post.savedBy.contains(currentUserId)
        } catch (e: Exception) {
            android.util.Log.e("SocialMediaPost", "Error checking if saved: ${e.message}")
            false
        }
    }
    
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }
    val localScope = rememberCoroutineScope()
    val isOwnPost = authController?.currentUser?.id == post.authorId
    
    // Remove the scroll position handling when collapsing
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(0.dp)
    ) {
        Column {
            // Content with padding
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
            // Author Info (MOVED TO TOP)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = onUserClick != null) {
                    onUserClick?.invoke(post.authorId)
                }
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
                        .crossfade(false)
                        .build(),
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatTimestamp(post.timestamp.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Post Type Badge
                PostTypeChip(post.type)
                
                // Save button - only for logged-in users
                authController?.let { auth ->
                    if (auth.isLoggedIn) {
                        IconButton(onClick = onSaveClick) {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Unsave" else "Save",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                // 3-dot menu
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        // Share option
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = null
                                    )
                                    Text("Share")
                                }
                            },
                            onClick = {
                                val shareIntent = android.content.Intent().apply {
                                    action = android.content.Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Check out this post from Family Church")
                                    putExtra(android.content.Intent.EXTRA_TEXT, 
                                        "${post.authorName} shared: ${android.text.Html.fromHtml(post.content, android.text.Html.FROM_HTML_MODE_COMPACT).toString().take(200)}...")
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share via"))
                                showMenu = false
                            }
                        )
                        
                        // Delete option - only for post owner
                        if (isOwnPost && onDeleteClick != null) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            "Delete",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                onClick = {
                                    showDeleteDialog = true
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            // Post Content with See More
            Column {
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
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = if (isExpanded) Modifier.clickable { 
                        isExpanded = false
                        // Scroll back to this post when collapsing
                        if (listState != null && itemIndex >= 0 && scope != null) {
                            scope.launch {
                                listState.animateScrollToItem(itemIndex)
                            }
                        }
                    } else Modifier
                )
                
                // Show "See more" if content is long and not expanded
                if (htmlContent.text.length > 150 && !isExpanded) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "See more",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { isExpanded = true }
                    )
                }
                
                // Show "See less" if expanded
                if (isExpanded && htmlContent.text.length > 150) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "See less",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { 
                            isExpanded = false
                            // Scroll back to this post when collapsing
                            if (listState != null && itemIndex >= 0 && scope != null) {
                                scope.launch {
                                    listState.animateScrollToItem(itemIndex)
                                }
                            }
                        }
                    )
                }
            }
            }
            
            // Post Image (if exists) - Full width, no padding
            post.imageUrl?.let { imageUrl ->
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(imageUrl)
                        .crossfade(false)
                        .size(coil.size.Size.ORIGINAL)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clickable { showImageDialog = true },
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.familychurch_ic),
                    error = painterResource(R.drawable.familychurch_ic)
                )
            }
            
            // Image viewer dialog
            if (showImageDialog && post.imageUrl != null) {
                ImageViewerDialog(
                    imageUrl = post.imageUrl,
                    onDismiss = { showImageDialog = false }
                )
            }
            
            // Bottom section with padding
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
                
                Spacer(Modifier.height(12.dp))
                
                // Action Buttons Row (Like, Comment, and Saved count)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Like, Comment, and Saved buttons
                    Row {
                        DevotionalActionButton(
                            icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            text = if (likeCount > 0) "$likeCount" else "Like",
                            tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onLikeClick
                        )
                        
                        Spacer(Modifier.width(16.dp))
                        
                        DevotionalActionButton(
                            icon = Icons.Outlined.Comment,
                            text = if (commentCount > 0) "$commentCount" else "Comment",
                            onClick = onCommentClick
                        )
                        
                        Spacer(Modifier.width(16.dp))
                        
                        DevotionalActionButton(
                            icon = Icons.Outlined.BookmarkBorder,
                            text = if (savedCount > 0) "$savedCount" else "0",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { /* Just display count, no action */ }
                        )
                    }
                    
                    // View Post Button
                    Button(
                        onClick = onViewPostClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "View Post",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
    
    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Post?") },
            text = { Text("Are you sure you want to delete this post? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick?.invoke()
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
fun ImageViewerDialog(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .size(coil.size.Size.ORIGINAL)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun PostTypeChip(type: String) {
    val (text, color, icon) = when (type) {
        "ANNOUNCEMENT" -> Triple("Announcement", Color(0xFF2196F3), Icons.Default.Campaign)
        "DEVOTION" -> Triple("Devotion", Color(0xFF4CAF50), Icons.Default.MenuBook)
        "THOUGHTS" -> Triple("Thoughts", Color(0xFF00BCD4), Icons.Default.Lightbulb)
        "PRAYER_REQUEST" -> Triple("Prayer Request", Color(0xFF9C27B0), Icons.Default.Favorite)
        "VERSE" -> Triple("Bible Verse", Color(0xFFFF9800), Icons.Default.AutoStories)
        "EVENT" -> Triple("Event", Color(0xFFF44336), Icons.Default.Event)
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

@Composable
fun DevotionalActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = text,
            modifier = Modifier.size(16.dp),
            tint = tint
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            fontWeight = FontWeight.Medium
        )
    }
}

fun formatTimestamp(date: Date): String {
    val now = Date()
    val diff = now.time - date.time
    
    return when {
        diff < 60000 -> "Just now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        diff < 604800000 -> "${diff / 86400000}d ago"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
    }
}

data class Announcement(
    val title: String,
    val description: String,
    val imageUrl: String
)

fun getSampleAnnouncements(): List<Announcement> = listOf(
    Announcement(
        title = "Sunday Service",
        description = "Join us this Sunday at 9:00 AM for worship and fellowship",
        imageUrl = "https://images.unsplash.com/photo-1438232992991-995b7058bbb3?w=800&q=80"
    ),
    Announcement(
        title = "Prayer Meeting",
        description = "Wednesday night prayer meeting at 7:00 PM. All are welcome!",
        imageUrl = "https://images.unsplash.com/photo-1507692049790-de58290a4334?w=800&q=80"
    ),
    Announcement(
        title = "Youth Camp",
        description = "Youth summer camp registration now open. Sign up today!",
        imageUrl = "https://images.unsplash.com/photo-1504052434569-70ad5836ab65?w=800&q=80"
    )
)

@OptIn(ExperimentalPagerApi::class)
@Composable
fun AnnouncementCarousel(announcements: List<Announcement>) {
    val pagerState = rememberPagerState()
    
    // Auto-scroll effect
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(5000) // Wait 5 seconds
            val nextPage = (pagerState.currentPage + 1) % announcements.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 600,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
        }
    }
    
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalPager(
            count = announcements.size,
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            AnnouncementCard(announcement = announcements[page])
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Page indicator
        if (announcements.size > 1) {
            HorizontalPagerIndicator(
                pagerState = pagerState,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                activeColor = MaterialTheme.colorScheme.primary,
                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                indicatorWidth = 8.dp,
                indicatorHeight = 8.dp,
                spacing = 8.dp
            )
        }
    }
}

@Composable
fun AnnouncementCard(announcement: Announcement) {
    var showDetailsDialog by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
    ) {
        // Background Image
        AsyncImage(
            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                .data(announcement.imageUrl)
                .crossfade(false)
                .build(),
            contentDescription = announcement.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.familychurch_ic),
            error = painterResource(R.drawable.familychurch_ic)
        )
        
        // Dark gradient overlay for better text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.6f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.4f)
                        )
                    )
                )
        )
        
        // "Announcement" badge in top right (commented out for later use)
        /*
        Text(
            text = "Announcement",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        */
        
        // Title in top left
        Text(
            text = announcement.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
        )
        
        // Bottom section with description and button
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = announcement.description,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.95f),
                maxLines = 2
            )
            
            // See full details button
            TextButton(
                onClick = { showDetailsDialog = true },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Text(
                    "See full details",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
    
    // Full details dialog
    if (showDetailsDialog) {
        AnnouncementDetailsDialog(
            announcement = announcement,
            onDismiss = { showDetailsDialog = false }
        )
    }
}

@Composable
fun AnnouncementDetailsDialog(
    announcement: Announcement,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                announcement.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Image
                AsyncImage(
                    model = announcement.imageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                
                // Description
                Text(
                    announcement.description,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun PrayerAndVerseSection(
    books: List<Book>,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Prayer of the day
        Text(
            text = "Prayer of the day",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "\"May today bring us strength, joy, and the wisdom to navigate life's challenges.\"",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Daily Bible Verse header
        Text(
            text = "Daily Bible Verse",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Stay rooted in God's Word",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // List of books
        books.forEachIndexed { index, book ->
            BookItem(book = book)
            if (index < books.lastIndex) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // "See all" link
        Text(
            text = "See all",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clickable { onSeeAllClick() }
                .padding(vertical = 8.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
fun BookItem(book: Book) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Bullet point
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp, top = 2.dp)
        )
        Column {
            Text(
                text = book.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = book.author,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun getSampleBooks(): List<Book> = listOf(
    Book("100 Bible Verses That Changed the World", "William J. Petersen and Randy Petersen"),
    Book("Bible Verses to Live By", "Mike Annesley"),
    Book("Little Daily Wisdom", "Joel Fotinos")
)

@Composable
fun NoInternetConnectionScreen(onRetry: (() -> Unit)? = null) {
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
                    Icons.Default.WifiOff,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "No Internet Connection",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Please check your internet connection and try again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                
                if (onRetry != null) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Try Again")
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "You're offline. Showing cached content.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}


// ========== NEW TODAY SCREEN SECTIONS ==========

@Composable
fun AnnouncementSection() {
    val db = remember { com.google.firebase.firestore.FirebaseFirestore.getInstance() }
    var announcements by remember { mutableStateOf<List<Announcement>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        try {
            db.collection("announcements")
                .orderBy("order")
                .limit(5)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("AnnouncementSection", "Error: ${error.message}")
                        announcements = getSampleAnnouncements()
                        isLoading = false
                        return@addSnapshotListener
                    }
                    
                    val loadedAnnouncements = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            Announcement(
                                title = doc.getString("title") ?: "",
                                description = doc.getString("description") ?: "",
                                imageUrl = doc.getString("imageUrl") ?: ""
                            )
                        } catch (e: Exception) {
                            null
                        }
                    } ?: emptyList()
                    
                    announcements = if (loadedAnnouncements.isEmpty()) {
                        getSampleAnnouncements()
                    } else {
                        loadedAnnouncements
                    }
                    isLoading = false
                }
        } catch (e: Exception) {
            android.util.Log.e("AnnouncementSection", "Error loading: ${e.message}")
            announcements = getSampleAnnouncements()
            isLoading = false
        }
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Announcements",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            AnnouncementCarousel(announcements)
        }
    }
}

@Composable
fun PrayerOfTheDaySection() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Prayer of the Day",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "\"Lord, grant us strength and wisdom today. Guide our steps and fill our hearts with Your peace. Help us to be a light to others and to walk in Your love. Amen.\"",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                lineHeight = 24.sp
            )
        }
    }
}

@Composable
fun DailyBibleVerseSection(onSeeAllClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Daily Bible Verse",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(getSampleBooks()) { book ->
                BibleVerseBookCard(book)
            }
        }
        
        Spacer(Modifier.height(12.dp))
        Text(
            "See all",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clickable { onSeeAllClick() }
                .padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun BibleVerseBookCard(book: Book) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .height(120.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .fillMaxHeight()
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(Modifier.width(12.dp))
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ChurchMembershipSection() {
    var members by remember { mutableStateOf<List<ChurchMember>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        try {
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val snapshot = db.collection("users").get().await()
            members = snapshot.documents.mapNotNull { doc ->
                try {
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val email = doc.getString("email") ?: ""
                    val profileImageUri = doc.getString("profileImageUri")
                    val joinDate = doc.getTimestamp("createdAt")?.toDate() ?: Date()
                    val yearsAsMember = ((Date().time - joinDate.time) / (1000L * 60 * 60 * 24 * 365)).toInt()
                    
                    ChurchMember(
                        name = name,
                        email = email,
                        profileImageUri = profileImageUri,
                        yearsAsMember = if (yearsAsMember < 1) 1 else yearsAsMember
                    )
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ChurchMembership", "Error loading members: ${e.message}")
        } finally {
            isLoading = false
        }
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Church Membership",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${members.size} members",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        Spacer(Modifier.height(12.dp))
        
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (members.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    "No members found",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            members.forEach { member ->
                MembershipCard(member)
            }
        }
    }
}

@Composable
fun MembershipCard(member: ChurchMember) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(
                        if (!member.profileImageUri.isNullOrEmpty()) {
                            member.profileImageUri
                        } else {
                            "https://ui-avatars.com/api/?name=${member.name.replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                        }
                    )
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "@${member.email.substringBefore("@")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${member.yearsAsMember}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    if (member.yearsAsMember == 1) "year" else "years",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun FaithConfessionsSection() {
    val confessions = remember {
        listOf(
            FaithConfession(
                "I am blessed",
                "I am blessed beyond measure and walk in God's favor every day."
            ),
            FaithConfession(
                "I am victorious",
                "Through Christ, I am more than a conqueror in all things."
            ),
            FaithConfession(
                "I am loved",
                "God's love for me is unconditional and everlasting."
            ),
            FaithConfession(
                "I am strong",
                "I can do all things through Christ who strengthens me."
            ),
            FaithConfession(
                "I am forgiven",
                "My sins are washed away, and I am made new in Christ."
            )
        )
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Faith Confessions",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Speak these truths over your life",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(Modifier.height(12.dp))
        
        confessions.forEach { confession ->
            FaithConfessionCard(confession)
        }
    }
}

@Composable
fun FaithConfessionCard(confession: FaithConfession) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    confession.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    confession.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

data class ChurchMember(
    val name: String,
    val email: String,
    val profileImageUri: String?,
    val yearsAsMember: Int
)

data class FaithConfession(
    val title: String,
    val text: String
)

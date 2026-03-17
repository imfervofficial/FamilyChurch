package com.familychurch.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familychurch.app.data.CreatePostRequest
import com.familychurch.app.data.FirebasePost
import com.familychurch.app.data.PostsRepository
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class PostsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PostsRepository(application.applicationContext)
    private val likeTimestamps = mutableMapOf<String, Long>()
    private val LIKE_COOLDOWN_MS = 2000L
    private val guestLikedPosts = mutableSetOf<String>()
    
    private val _postCreated = MutableStateFlow(false)
    val postCreated: StateFlow<Boolean> = _postCreated.asStateFlow()
    
    private val _isCreatingPost = MutableStateFlow(false)
    val isCreatingPost: StateFlow<Boolean> = _isCreatingPost.asStateFlow()
    
    private val _posts = MutableStateFlow<List<FirebasePost>>(emptyList())
    val posts: StateFlow<List<FirebasePost>> = _posts.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()
    
    private val _hasMorePosts = MutableStateFlow(true)
    val hasMorePosts: StateFlow<Boolean> = _hasMorePosts.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()
    
    private var lastDocument: DocumentSnapshot? = null
    private var useRealTimeUpdates = true  // Changed to true for real-time updates
    private var realtimeJob: kotlinx.coroutines.Job? = null
    private var isListenerInitialized = false
    
    init {
        android.util.Log.e("PostsViewModel", "")
        android.util.Log.e("PostsViewModel", "========================================")
        android.util.Log.e("PostsViewModel", "🎉 VIEWMODEL INIT")
        android.util.Log.e("PostsViewModel", "========================================")
        
        // Monitor network state
        viewModelScope.launch {
            if (getApplication<Application>().applicationContext != null) {
                NetworkUtils.observeNetworkState(getApplication<Application>().applicationContext).collect { isConnected ->
                    _isOffline.value = !isConnected
                    android.util.Log.d("PostsViewModel", "Network state changed: ${if (isConnected) "ONLINE" else "OFFLINE"}")
                    
                    if (isConnected && _posts.value.isEmpty()) {
                        // Back online and no cached data, refresh
                        android.util.Log.d("PostsViewModel", "Back online with no data, refreshing...")
                        refreshPosts()
                    }
                }
            }
        }
        
        if (useRealTimeUpdates) {
            startRealTimeUpdates()
        } else {
            loadPosts()
        }
    }
    
    private fun startRealTimeUpdates() {
        // Prevent multiple initializations
        if (isListenerInitialized && realtimeJob?.isActive == true) {
            android.util.Log.e("PostsViewModel", "⛔ Listener already initialized and active - skipping")
            return
        }
        
        isListenerInitialized = true
        
        // Cancel existing job if running
        realtimeJob?.cancel()
        
        realtimeJob = viewModelScope.launch {
            // Don't set loading to true here - this is for posts loading, not post creation
            try {
                android.util.Log.e("PostsViewModel", "")
                android.util.Log.e("PostsViewModel", "========================================")
                android.util.Log.e("PostsViewModel", "🚀 STARTING REAL-TIME UPDATES SUBSCRIPTION")
                android.util.Log.e("PostsViewModel", "========================================")
                
                repository.getPostsFlow().collect { posts ->
                    android.util.Log.e("PostsViewModel", "")
                    android.util.Log.e("PostsViewModel", "======== VIEWMODEL RECEIVED UPDATE ========")
                    android.util.Log.e("PostsViewModel", "📥 Received: ${posts.size} posts")
                    android.util.Log.e("PostsViewModel", "📊 Current state: ${_posts.value.size} posts")
                    
                    // Log each post's comment count
                    android.util.Log.e("PostsViewModel", "📝 Post details:")
                    posts.forEachIndexed { index, post ->
                        android.util.Log.e("PostsViewModel", "   ${index + 1}. ${post.id}: ${post.comments.size} comments, type=${post.type}")
                    }
                    
                    // Add safety check for post transitions
                    try {
                        // Only update if we actually have posts or if this is the first load
                        if (posts.isNotEmpty() || _posts.value.isEmpty()) {
                            android.util.Log.e("PostsViewModel", "✅ UPDATING posts state: ${_posts.value.size} -> ${posts.size}")
                            
                            // For critical transitions (like 1->2 posts), add extra safety
                            if (_posts.value.size == 1 && posts.size == 2) {
                                android.util.Log.e("PostsViewModel", "⚠️ CRITICAL TRANSITION: 1 -> 2 posts detected")
                                // Small delay to ensure UI is ready
                                kotlinx.coroutines.delay(50)
                            }
                            
                            _posts.value = posts
                        } else {
                            android.util.Log.e("PostsViewModel", "⛔ IGNORING empty update! Current state has ${_posts.value.size} posts")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("PostsViewModel", "❌ Error updating posts state: ${e.message}", e)
                        // Don't crash, just log the error
                    }
                    
                    // Don't set loading to false here - this is for posts loading, not post creation
                    android.util.Log.e("PostsViewModel", "========================================")
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    _error.value = "Failed to load posts: ${e.message}"
                    android.util.Log.e("PostsViewModel", "❌ Real-time updates FAILED: ${e.message}", e)
                }
            }
        }
    }
    
    private fun loadPosts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = repository.getPostsPaginated(null)
                result.onSuccess { (posts, lastDoc) ->
                    _posts.value = posts
                    lastDocument = lastDoc
                    _hasMorePosts.value = posts.size >= PostsRepository.PAGE_SIZE
                }.onFailure { e ->
                    _error.value = "Failed to load posts: ${e.message}"
                }
            } catch (e: Exception) {
                _error.value = "Failed to load posts: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadMorePosts() {
        // Don't load more if using real-time updates (they handle everything automatically)
        if (useRealTimeUpdates) {
            android.util.Log.d("PostsViewModel", "Skipping loadMorePosts - using real-time updates")
            return
        }
        
        if (_isLoadingMore.value || !_hasMorePosts.value || _isOffline.value) {
            android.util.Log.d("PostsViewModel", "Skipping loadMorePosts - already loading, no more posts, or offline")
            return
        }
        
        viewModelScope.launch {
            try {
                _isLoadingMore.value = true
                android.util.Log.d("PostsViewModel", "Loading more posts... Current count: ${_posts.value.size}")
                
                val result = repository.getPostsPaginated(lastDocument)
                result.onSuccess { (newPosts, lastDoc) ->
                    val currentPosts = _posts.value
                    _posts.value = currentPosts + newPosts
                    lastDocument = lastDoc
                    _hasMorePosts.value = newPosts.size >= PostsRepository.PAGE_SIZE
                    
                    android.util.Log.d("PostsViewModel", "Loaded ${newPosts.size} more posts. Total: ${_posts.value.size}, Has more: ${_hasMorePosts.value}")
                }.onFailure { e ->
                    _error.value = "Failed to load more posts: ${e.message}"
                    android.util.Log.e("PostsViewModel", "Load more failed: ${e.message}")
                }
            } catch (e: Exception) {
                _error.value = "Failed to load more posts: ${e.message}"
                android.util.Log.e("PostsViewModel", "Load more exception: ${e.message}", e)
            } finally {
                _isLoadingMore.value = false
            }
        }
    }
    
    fun refreshPosts() {
        android.util.Log.e("PostsViewModel", "")
        android.util.Log.e("PostsViewModel", "========================================")
        android.util.Log.e("PostsViewModel", "🔄 REFRESH POSTS CALLED")
        android.util.Log.e("PostsViewModel", "   Current posts: ${_posts.value.size}")
        android.util.Log.e("PostsViewModel", "   Listener active: ${realtimeJob?.isActive}")
        android.util.Log.e("PostsViewModel", "   Listener initialized: $isListenerInitialized")
        android.util.Log.e("PostsViewModel", "========================================")
        
        if (useRealTimeUpdates) {
            // NEVER restart the listener - it should stay active
            if (realtimeJob?.isActive == true) {
                android.util.Log.e("PostsViewModel", "✅ Listener is active - no action needed")
            } else {
                android.util.Log.e("PostsViewModel", "⚠️ Listener is NOT active - restarting")
                isListenerInitialized = false
                startRealTimeUpdates()
            }
        } else {
            lastDocument = null
            _hasMorePosts.value = true
            loadPosts()
        }
    }
    
    fun createPost(content: String, imageUrl: String? = null, type: String = "DEVOTION", authorName: String? = null, authorImage: String? = null) {
        // Check if offline
        if (_isOffline.value) {
            _error.value = "Cannot create posts while offline. Please check your connection."
            android.util.Log.d("PostsViewModel", "Post creation blocked: Offline")
            return
        }
        
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Main) {
                    _isCreatingPost.value = true
                    _error.value = null
                }
                
                val request = CreatePostRequest(content, imageUrl, type, authorName, authorImage)
                
                val result = withContext(Dispatchers.IO) {
                    repository.createPost(request)
                }
                
                withContext(Dispatchers.Main) {
                    result.onSuccess {
                        // Post created successfully - trigger success state
                        _postCreated.value = true
                        // Refresh posts to show the new post immediately
                        if (!useRealTimeUpdates) {
                            refreshPosts()
                        }
                    }.onFailure { exception ->
                        _error.value = exception.message
                    }
                }
            
                
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _error.value = e.message
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isCreatingPost.value = false
                }
            }
        }
    }
    
    fun toggleLike(postId: String) {
        val authController = AuthControllerSingleton.getInstance()
        
        // Require login for liking posts
        if (!authController.isLoggedIn || authController.currentUser == null) {
            _error.value = "Please log in to like posts"
            android.util.Log.d("PostsViewModel", "Like attempt blocked: User not logged in")
            return
        }
        
        // Check if offline
        if (_isOffline.value) {
            _error.value = "Cannot like posts while offline. Please check your connection."
            android.util.Log.d("PostsViewModel", "Like attempt blocked: Offline")
            return
        }
        
        val userId = authController.currentUser!!.id
        
        android.util.Log.d("PostsViewModel", "=== LIKE ACTION ===")
        android.util.Log.d("PostsViewModel", "User ID: $userId")
        android.util.Log.d("PostsViewModel", "User Email: ${authController.currentUser!!.email}")
        android.util.Log.d("PostsViewModel", "Post ID: $postId")
        
        val currentTime = System.currentTimeMillis()
        val lastLikeTime = likeTimestamps[postId] ?: 0
        
        if (currentTime - lastLikeTime < LIKE_COOLDOWN_MS) {
            android.util.Log.d("PostsViewModel", "Like cooldown active, ignoring")
            return // Ignore rapid clicks
        }
        
        likeTimestamps[postId] = currentTime
        
        // Optimistic UI update for immediate feedback
        val currentPosts = _posts.value.toMutableList()
        val postIndex = currentPosts.indexOfFirst { it.id == postId }
        if (postIndex != -1) {
            val post = currentPosts[postIndex]
            val currentLikes = post.likes.toMutableList()
            val wasLiked = currentLikes.contains(userId)
            
            if (wasLiked) {
                currentLikes.remove(userId)
            } else {
                currentLikes.add(userId)
            }
            
            currentPosts[postIndex] = post.copy(likes = currentLikes)
            _posts.value = currentPosts
            
            android.util.Log.d("PostsViewModel", "Optimistic UI update: Post $postId ${if (wasLiked) "unliked" else "liked"}")
        }
        
        viewModelScope.launch {
            repository.toggleLike(postId)
                .onSuccess {
                    android.util.Log.d("PostsViewModel", "Like toggle successful for post $postId")
                }
                .onFailure { exception ->
                    // Revert optimistic update on failure
                    val revertPosts = _posts.value.toMutableList()
                    val revertIndex = revertPosts.indexOfFirst { it.id == postId }
                    if (revertIndex != -1) {
                        val revertPost = revertPosts[revertIndex]
                        val revertLikes = revertPost.likes.toMutableList()
                        if (revertLikes.contains(userId)) {
                            revertLikes.remove(userId)
                        } else {
                            revertLikes.add(userId)
                        }
                        revertPosts[revertIndex] = revertPost.copy(likes = revertLikes)
                        _posts.value = revertPosts
                    }
                    _error.value = exception.message
                    android.util.Log.e("PostsViewModel", "Like toggle failed: ${exception.message}")
                }
        }
    }
    
    private fun getDeviceId(): String {
        return "device_${UUID.randomUUID().toString().take(8)}"
    }
    
    fun addComment(postId: String, content: String) {
        val authController = AuthControllerSingleton.getInstance()
        val currentUser = authController.currentUser
        
        if (currentUser == null) {
            _error.value = "Please log in to comment"
            return
        }
        
        // Check if offline
        if (_isOffline.value) {
            _error.value = "Cannot add comments while offline. Please check your connection."
            android.util.Log.d("PostsViewModel", "Comment attempt blocked: Offline")
            return
        }
        
        // Create optimistic comment
        val optimisticComment = com.familychurch.app.data.FirebaseComment(
            id = System.currentTimeMillis().toString(),
            authorId = currentUser.id,
            authorName = currentUser.name,
            authorImage = currentUser.profileImageUri ?: "",
            content = content
        )
        
        // Optimistic UI update
        val currentPosts = _posts.value.toMutableList()
        val postIndex = currentPosts.indexOfFirst { it.id == postId }
        if (postIndex != -1) {
            val post = currentPosts[postIndex]
            val updatedComments = post.comments + optimisticComment
            currentPosts[postIndex] = post.copy(comments = updatedComments)
            _posts.value = currentPosts
            
            android.util.Log.d("PostsViewModel", "Optimistic comment added to post $postId")
        }
        
        viewModelScope.launch {
            repository.addComment(postId, content)
                .onSuccess {
                    android.util.Log.d("PostsViewModel", "Comment added successfully to post $postId")
                }
                .onFailure { exception ->
                    // Revert optimistic update on failure
                    val revertPosts = _posts.value.toMutableList()
                    val revertIndex = revertPosts.indexOfFirst { it.id == postId }
                    if (revertIndex != -1) {
                        val revertPost = revertPosts[revertIndex]
                        val revertComments = revertPost.comments.filter { it.id != optimisticComment.id }
                        revertPosts[revertIndex] = revertPost.copy(comments = revertComments)
                        _posts.value = revertPosts
                    }
                    _error.value = exception.message
                    android.util.Log.e("PostsViewModel", "Comment failed: ${exception.message}")
                }
        }
    }
    
    fun clearPostCreated() {
        _postCreated.value = false
    }
    
    fun clearError() {
        _error.value = null
    }
    
    fun clearPosts() {
        _posts.value = emptyList()
        _error.value = null
        _isLoading.value = false
        _isLoadingMore.value = false
        _hasMorePosts.value = true
        lastDocument = null
        android.util.Log.d("PostsViewModel", "Posts cleared")
    }
    
    fun toggleSave(postId: String) {
        val authController = AuthControllerSingleton.getInstance()
        val userId = authController.currentUser?.id ?: getDeviceId()
        
        // Optimistic UI update for immediate feedback
        val currentPosts = _posts.value.toMutableList()
        val postIndex = currentPosts.indexOfFirst { it.id == postId }
        if (postIndex != -1) {
            val post = currentPosts[postIndex]
            val currentSavedBy = post.savedBy.toMutableList()
            val wasSaved = currentSavedBy.contains(userId)
            
            if (wasSaved) {
                currentSavedBy.remove(userId)
            } else {
                currentSavedBy.add(userId)
            }
            
            currentPosts[postIndex] = post.copy(savedBy = currentSavedBy)
            _posts.value = currentPosts
            
            android.util.Log.d("PostsViewModel", "Optimistic UI update: Post $postId ${if (wasSaved) "unsaved" else "saved"}")
        }
        
        viewModelScope.launch {
            repository.toggleSave(postId)
                .onSuccess {
                    android.util.Log.d("PostsViewModel", "Save toggle successful for post $postId")
                }
                .onFailure { exception ->
                    // Revert optimistic update on failure
                    val revertPosts = _posts.value.toMutableList()
                    val revertIndex = revertPosts.indexOfFirst { it.id == postId }
                    if (revertIndex != -1) {
                        val revertPost = revertPosts[revertIndex]
                        val revertSavedBy = revertPost.savedBy.toMutableList()
                        if (revertSavedBy.contains(userId)) {
                            revertSavedBy.remove(userId)
                        } else {
                            revertSavedBy.add(userId)
                        }
                        revertPosts[revertIndex] = revertPost.copy(savedBy = revertSavedBy)
                        _posts.value = revertPosts
                    }
                    _error.value = exception.message
                    android.util.Log.e("PostsViewModel", "Save toggle failed: ${exception.message}")
                }
        }
    }
    
    fun deletePost(postId: String) {
        viewModelScope.launch {
            try {
                repository.deletePost(postId)
                    .onSuccess {
                        // Remove post from local state
                        _posts.value = _posts.value.filter { it.id != postId }
                        android.util.Log.d("PostsViewModel", "Post $postId deleted successfully")
                    }
                    .onFailure { exception ->
                        _error.value = "Failed to delete post: ${exception.message}"
                        android.util.Log.e("PostsViewModel", "Delete failed: ${exception.message}")
                    }
            } catch (e: Exception) {
                _error.value = "Failed to delete post: ${e.message}"
            }
        }
    }
    
    fun ensurePostLoaded(post: FirebasePost) {
        val currentPosts = _posts.value
        if (!currentPosts.any { it.id == post.id }) {
            _posts.value = currentPosts + post
            android.util.Log.d("PostsViewModel", "Post ${post.id} added to ViewModel for navigation")
        }
    }
}
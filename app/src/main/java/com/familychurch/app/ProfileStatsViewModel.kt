package com.familychurch.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileStats(
    val likesCount: Int = 0,
    val postsCount: Int = 0,
    val achievementsCount: Int = 0
)

class ProfileStatsViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    
    private val _stats = MutableStateFlow(ProfileStats())
    val stats: StateFlow<ProfileStats> = _stats.asStateFlow()
    
    private var postsListener: ListenerRegistration? = null
    private var likesListener: ListenerRegistration? = null
    
    fun loadUserStats(userId: String) {
        android.util.Log.d("ProfileStats", "=== LOADING STATS FOR USER: $userId ===")
        
        // Also check Firebase Auth current user for comparison
        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        android.util.Log.d("ProfileStats", "Firebase Auth UID: ${firebaseUser?.uid}")
        android.util.Log.d("ProfileStats", "Firebase Auth Email: ${firebaseUser?.email}")
        
        // Debug: Check what posts exist in the database
        debugAllPosts()
        
        loadPostsCount(userId)
        loadLikesCount(userId)
        loadAchievementsCount(userId)
    }
    
    private fun debugAllPosts() {
        firestore.collection("posts")
            .limit(10)
            .get()
            .addOnSuccessListener { snapshot ->
                android.util.Log.d("ProfileStats", "=== ALL POSTS DEBUG ===")
                android.util.Log.d("ProfileStats", "Total posts in database: ${snapshot.size()}")
                snapshot.documents.forEach { doc ->
                    val authorId = doc.getString("authorId")
                    val authorName = doc.getString("authorName")
                    val isActive = doc.getBoolean("isActive")
                    val likes = doc.get("likes") as? List<*> ?: emptyList<Any>()
                    android.util.Log.d("ProfileStats", "Post ${doc.id}: authorId='$authorId', authorName='$authorName', isActive=$isActive, likes=${likes.size}")
                }
                android.util.Log.d("ProfileStats", "=== END ALL POSTS DEBUG ===")
            }
            .addOnFailureListener { error ->
                android.util.Log.e("ProfileStats", "Error debugging all posts: ${error.message}")
            }
    }
    
    private fun loadPostsCount(userId: String) {
        android.util.Log.d("ProfileStats", "Loading posts count for user: $userId")
        postsListener?.remove()
        
        // Get Firebase Auth UID for comparison
        val firebaseAuthUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        
        // Query for posts by this user (don't filter by isActive since it can be null)
        postsListener = firestore.collection("posts")
            .whereEqualTo("authorId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("ProfileStats", "Error loading posts count: ${error.message}")
                    return@addSnapshotListener
                }
                
                // Filter active posts manually (isActive == true OR isActive == null)
                val activePosts = snapshot?.documents?.filter { doc ->
                    val isActive = doc.getBoolean("isActive")
                    isActive == true || isActive == null
                } ?: emptyList()
                
                val postsCount = activePosts.size
                android.util.Log.d("ProfileStats", "=== POSTS COUNT RESULT ===")
                android.util.Log.d("ProfileStats", "User ID: $userId")
                android.util.Log.d("ProfileStats", "Posts found: $postsCount")
                android.util.Log.d("ProfileStats", "Documents in snapshot: ${snapshot?.documents?.size ?: 0}")
                android.util.Log.d("ProfileStats", "Active posts after filtering: ${activePosts.size}")
                
                // Log each post's authorId for debugging
                activePosts.forEach { doc ->
                    val authorId = doc.getString("authorId")
                    val isActive = doc.getBoolean("isActive")
                    android.util.Log.d("ProfileStats", "Active Post ${doc.id}: authorId='$authorId', isActive=$isActive")
                }
                
                _stats.value = _stats.value.copy(postsCount = postsCount)
                android.util.Log.d("ProfileStats", "Posts count updated: $postsCount")
            }
    }

    
    private fun loadLikesCount(userId: String) {
        android.util.Log.d("ProfileStats", "Loading likes count for user: $userId")
        likesListener?.remove()
        
        // Listen to user's posts to count total likes received (don't filter by isActive)
        likesListener = firestore.collection("posts")
            .whereEqualTo("authorId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("ProfileStats", "Error loading likes count: ${error.message}")
                    return@addSnapshotListener
                }
                
                // Filter active posts and count likes
                val totalLikes = snapshot?.documents?.filter { doc ->
                    val isActive = doc.getBoolean("isActive")
                    isActive == true || isActive == null
                }?.sumOf { doc ->
                    val likes = doc.get("likes") as? List<*> ?: emptyList<Any>()
                    android.util.Log.d("ProfileStats", "Post ${doc.id}: ${likes.size} likes")
                    likes.size
                } ?: 0
                
                android.util.Log.d("ProfileStats", "=== LIKES COUNT RESULT ===")
                android.util.Log.d("ProfileStats", "User ID: $userId")
                android.util.Log.d("ProfileStats", "Total likes received: $totalLikes")
                android.util.Log.d("ProfileStats", "Posts checked: ${snapshot?.documents?.size ?: 0}")
                
                _stats.value = _stats.value.copy(likesCount = totalLikes)
                android.util.Log.d("ProfileStats", "Likes count updated: $totalLikes for user: $userId")
            }
    }

    
    private fun loadAchievementsCount(userId: String) {
        // Calculate achievements based on current stats
        viewModelScope.launch {
            // Wait a bit for posts and likes to load first
            kotlinx.coroutines.delay(500)
            val currentStats = _stats.value
            val achievements = calculateAchievements(currentStats.postsCount, currentStats.likesCount)
            _stats.value = _stats.value.copy(achievementsCount = achievements)
            android.util.Log.d("ProfileStats", "Achievements count updated: $achievements")
        }
    }
    
    private fun calculateAchievements(postsCount: Int, likesCount: Int): Int {
        var achievements = 0
        
        // Post achievements
        if (postsCount >= 1) achievements++ // First post
        if (postsCount >= 5) achievements++ // 5 posts
        if (postsCount >= 10) achievements++ // 10 posts
        if (postsCount >= 25) achievements++ // 25 posts
        
        // Like achievements
        if (likesCount >= 1) achievements++ // First like
        if (likesCount >= 10) achievements++ // 10 likes
        if (likesCount >= 50) achievements++ // 50 likes
        if (likesCount >= 100) achievements++ // 100 likes
        
        return achievements
    }
    
    fun clearStats() {
        postsListener?.remove()
        likesListener?.remove()
        _stats.value = ProfileStats()
    }
    
    override fun onCleared() {
        super.onCleared()
        postsListener?.remove()
        likesListener?.remove()
    }
}

// Extension function to await Firestore tasks
suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T {
    return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (task.exception != null) {
                cont.resumeWith(Result.failure(task.exception!!))
            } else {
                cont.resumeWith(Result.success(task.result))
            }
        }
    }
}
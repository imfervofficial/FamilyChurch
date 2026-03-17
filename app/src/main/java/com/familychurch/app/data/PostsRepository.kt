package com.familychurch.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import android.provider.Settings
import android.content.Context
import java.util.UUID

class PostsRepository(private val context: Context? = null) {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val postsCollection = firestore.collection("posts")
    private val notificationsRepository = NotificationsRepository(context)
    
    companion object {
        const val PAGE_SIZE = 5  // Load 5 posts at a time for better performance
    }
    
    // Enable offline persistence for Firestore
    init {
        try {
            firestore.enableNetwork()
            android.util.Log.d("PostsRepository", "Firestore network enabled")
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error enabling Firestore network: ${e.message}")
        }
    }
    
    private fun getDeviceId(): String {
        return "device_${UUID.randomUUID().toString().take(8)}"
    }
    
    // Real-time posts flow for live updates
    fun getPostsFlow(): Flow<List<FirebasePost>> = callbackFlow {
        android.util.Log.e("PostsRepository", "========================================")
        android.util.Log.e("PostsRepository", "STARTING REAL-TIME POSTS LISTENER")
        android.util.Log.e("PostsRepository", "========================================")
        
        var hasReceivedServerUpdate = false
        var updateCount = 0
        
        val listener = postsCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                updateCount++
                android.util.Log.e("PostsRepository", "")
                android.util.Log.e("PostsRepository", "======== UPDATE #$updateCount ========")
                
                if (error != null) {
                    android.util.Log.e("PostsRepository", "❌ ERROR: ${error.message}")
                    android.util.Log.e("PostsRepository", "Error details: ", error)
                    return@addSnapshotListener
                }
                
                if (snapshot == null) {
                    android.util.Log.e("PostsRepository", "❌ SNAPSHOT IS NULL")
                    return@addSnapshotListener
                }
                
                if (snapshot.isEmpty) {
                    android.util.Log.e("PostsRepository", "❌ SNAPSHOT IS EMPTY")
                    return@addSnapshotListener
                }
                
                val isFromCache = snapshot.metadata.isFromCache
                val hasPendingWrites = snapshot.metadata.hasPendingWrites()
                val docCount = snapshot.documents.size
                
                android.util.Log.e("PostsRepository", "📊 Documents: $docCount")
                android.util.Log.e("PostsRepository", "📦 From Cache: $isFromCache")
                android.util.Log.e("PostsRepository", "✍️  Pending Writes: $hasPendingWrites")
                android.util.Log.e("PostsRepository", "🔄 Has Server Update: $hasReceivedServerUpdate")
                
                // Accept first update (even if cached) OR server updates OR pending writes
                // Ignore subsequent cached updates after we've received server data
                if (isFromCache && !hasPendingWrites && hasReceivedServerUpdate) {
                    android.util.Log.e("PostsRepository", "⛔ IGNORING: Already have server data")
                    android.util.Log.e("PostsRepository", "========================================")
                    return@addSnapshotListener
                }
                
                // Mark that we've received server update
                if (!isFromCache) {
                    hasReceivedServerUpdate = true
                    android.util.Log.e("PostsRepository", "✅ SERVER UPDATE RECEIVED - Will ignore future cached updates")
                }
                
                android.util.Log.e("PostsRepository", "🔄 Processing ${snapshot.documents.size} documents...")
                
                val posts = snapshot.documents.mapNotNull { doc ->
                    try {
                        val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                        
                        if (post == null) {
                            android.util.Log.e("PostsRepository", "❌ Failed to deserialize: ${doc.id}")
                            android.util.Log.e("PostsRepository", "   Data: ${doc.data}")
                            return@mapNotNull null
                        }
                        
                        android.util.Log.d("PostsRepository", "   ✓ Post ${doc.id}: comments=${post.comments.size}, active=${post.isActive}")
                        
                        if (post.isActive) post else null
                    } catch (e: Exception) {
                        android.util.Log.e("PostsRepository", "❌ Exception mapping ${doc.id}: ${e.message}", e)
                        null
                    }
                }
                
                android.util.Log.e("PostsRepository", "")
                android.util.Log.e("PostsRepository", "📤 SENDING ${posts.size} posts to flow")
                android.util.Log.e("PostsRepository", "   Source: ${if (isFromCache) "CACHE" else "SERVER"}")
                
                // Log each post ID and comment count
                posts.forEachIndexed { index, post ->
                    android.util.Log.e("PostsRepository", "   ${index + 1}. ${post.id} (${post.comments.size} comments)")
                }
                
                android.util.Log.e("PostsRepository", "========================================")
                
                trySend(posts)
            }
        
        awaitClose { 
            android.util.Log.e("PostsRepository", "")
            android.util.Log.e("PostsRepository", "========================================")
            android.util.Log.e("PostsRepository", "🛑 CLOSING REAL-TIME LISTENER")
            android.util.Log.e("PostsRepository", "   Total updates received: $updateCount")
            android.util.Log.e("PostsRepository", "========================================")
            listener.remove() 
        }
    }
    
    suspend fun getPostsPaginated(lastDocument: DocumentSnapshot? = null): Result<Pair<List<FirebasePost>, DocumentSnapshot?>> {
        return try {
            var query = postsCollection
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(PAGE_SIZE.toLong())
            
            if (lastDocument != null) {
                query = query.startAfter(lastDocument)
            }
            
            val snapshot = query.get().await()
            val posts = snapshot.documents.mapNotNull { doc ->
                try {
                    android.util.Log.d("PostsRepository", "Paginated processing document: ${doc.id}")
                    val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                    
                    if (post == null) {
                        android.util.Log.e("PostsRepository", "Failed to deserialize paginated post ${doc.id}")
                        android.util.Log.e("PostsRepository", "Document data: ${doc.data}")
                        return@mapNotNull null
                    }
                    
                    android.util.Log.d("PostsRepository", "Paginated post ${post.id}: active=${post.isActive}, comments=${post.comments.size}")
                    
                    if (post.isActive) post else null
                } catch (e: Exception) {
                    android.util.Log.e("PostsRepository", "Error mapping paginated document ${doc.id}: ${e.message}", e)
                    android.util.Log.e("PostsRepository", "Document data: ${doc.data}")
                    null
                }
            }
            
            val lastDoc = if (snapshot.documents.isNotEmpty()) snapshot.documents.last() else null
            android.util.Log.d("PostsRepository", "Paginated query returned ${posts.size} posts")
            Result.success(Pair(posts, lastDoc))
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error loading posts: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun createPost(request: CreatePostRequest): Result<String> {
        return try {
            val currentUser = auth.currentUser ?: return Result.failure(Exception("User not authenticated"))
            
            val post = FirebasePost(
                authorId = currentUser.uid,
                authorName = request.authorName ?: "Anonymous",
                authorImage = request.authorImage ?: "",
                content = request.content,
                imageUrl = request.imageUrl,
                type = request.type
            )
            
            val docRef = postsCollection.add(post).await()
            val postId = docRef.id
            
            android.util.Log.d("PostsRepository", "=== NEW POST CREATED ===")
            android.util.Log.d("PostsRepository", "Post ID: $postId")
            android.util.Log.d("PostsRepository", "Author: ${currentUser.displayName} (${currentUser.uid})")
            android.util.Log.d("PostsRepository", "Type: ${request.type}")
            
            // Notify all users about the new post (except the author)
            notifyAllUsersAboutNewPost(
                postId = postId,
                authorId = currentUser.uid,
                authorName = request.authorName ?: currentUser.displayName ?: "Someone",
                authorImage = request.authorImage ?: "",
                postType = request.type
            )
            
            Result.success(postId)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error creating post: ${e.message}")
            Result.failure(e)
        }
    }
    
    private suspend fun notifyAllUsersAboutNewPost(
        postId: String,
        authorId: String,
        authorName: String,
        authorImage: String,
        postType: String
    ) {
        try {
            android.util.Log.d("PostsRepository", "=== NOTIFYING ALL USERS ABOUT NEW POST ===")
            
            // Get all users from Firestore
            val usersSnapshot = firestore.collection("users")
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val postTypeDisplay = when (postType.uppercase()) {
                "DEVOTION" -> "Devotion"
                "ANNOUNCEMENT" -> "Announcement"
                "PRAYER" -> "Prayer Request"
                "TESTIMONY" -> "Testimony"
                "EVENT" -> "Event"
                else -> "Post"
            }
            
            var notificationCount = 0
            
            usersSnapshot.documents.forEach { userDoc ->
                val userId = userDoc.id
                
                // Don't notify the post author
                if (userId != authorId) {
                    notificationsRepository.createNotification(
                        userId = userId,
                        type = "NEW_POST",
                        title = "New $postTypeDisplay",
                        message = "$authorName shared a new $postTypeDisplay",
                        postId = postId,
                        actorId = authorId,
                        userName = authorName,
                        userImage = authorImage
                    )
                    notificationCount++
                }
            }
            
            android.util.Log.d("PostsRepository", "✅ Sent $notificationCount notifications for new post")
            
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "❌ Error notifying users about new post: ${e.message}", e)
            // Don't fail the post creation if notifications fail
        }
    }
    
    suspend fun toggleLike(postId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                android.util.Log.e("PostsRepository", "❌ No authenticated user found")
                return Result.failure(Exception("User not authenticated"))
            }
            
            val userId = currentUser.uid
            android.util.Log.d("PostsRepository", "=== TOGGLE LIKE START ===")
            android.util.Log.d("PostsRepository", "Authenticated user ID: $userId")
            android.util.Log.d("PostsRepository", "Authenticated user email: ${currentUser.email}")
            android.util.Log.d("PostsRepository", "Post ID: $postId")
            
            val postRef = postsCollection.document(postId)
            
            var wasLiked = false
            var postAuthorId = ""
            
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val post = snapshot.toObject(FirebasePost::class.java) ?: throw Exception("Post not found")
                
                postAuthorId = post.authorId
                android.util.Log.d("PostsRepository", "Post author ID: $postAuthorId")
                
                val currentLikes = post.likes.toMutableList()
                
                if (currentLikes.contains(userId)) {
                    currentLikes.remove(userId)
                    wasLiked = false
                    android.util.Log.d("PostsRepository", "Action: UNLIKE")
                } else {
                    currentLikes.add(userId)
                    wasLiked = true
                    android.util.Log.d("PostsRepository", "Action: LIKE")
                }
                
                transaction.update(postRef, "likes", currentLikes)
            }.await()
            
            // Create notification if liked and not the post author
            if (wasLiked && userId != postAuthorId) {
                android.util.Log.d("PostsRepository", "=== CREATING LIKE NOTIFICATION ===")
                android.util.Log.d("PostsRepository", "Notification will be sent TO: $postAuthorId (post author)")
                android.util.Log.d("PostsRepository", "Notification is FROM: $userId (current user who liked)")
                android.util.Log.d("PostsRepository", "User display name: ${currentUser.displayName}")
                
                // Get user's Cloudinary profile image
                val cloudinaryManager = com.familychurch.app.CloudinaryManager()
                val userImage = cloudinaryManager.getProfileImageUrl(userId)
                
                notificationsRepository.createNotification(
                    userId = postAuthorId,  // Recipient: post author
                    type = "LIKE",
                    title = "New Like",
                    message = "${currentUser.displayName ?: "Someone"} liked your post",
                    postId = postId,
                    actorId = userId,  // Actor: person who liked
                    userName = currentUser.displayName,
                    userImage = userImage
                )
                android.util.Log.d("PostsRepository", "✅ Notification created successfully")
            } else if (wasLiked && userId == postAuthorId) {
                android.util.Log.d("PostsRepository", "⏭️ Skipping notification: User liked their own post")
            } else {
                android.util.Log.d("PostsRepository", "⏭️ Skipping notification: Post was unliked")
            }
            
            android.util.Log.d("PostsRepository", "=== TOGGLE LIKE END ===")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "❌ Error in toggleLike: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    suspend fun addComment(postId: String, content: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: return Result.failure(Exception("User not authenticated"))
            
            // Get user's Cloudinary profile image
            val cloudinaryManager = com.familychurch.app.CloudinaryManager()
            val userImage = cloudinaryManager.getProfileImageUrl(currentUser.uid)
            
            val comment = FirebaseComment(
                id = System.currentTimeMillis().toString(),
                authorId = currentUser.uid,
                authorName = currentUser.displayName ?: "Anonymous",
                authorImage = userImage,
                content = content
            )
            
            val postRef = postsCollection.document(postId)
            var postAuthorId = ""
            var existingCommenters = mutableSetOf<String>()
            
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val post = snapshot.toObject(FirebasePost::class.java) ?: throw Exception("Post not found")
                
                postAuthorId = post.authorId
                // Collect all unique commenters (excluding current user)
                existingCommenters = post.comments
                    .map { it.authorId }
                    .filter { it != currentUser.uid }
                    .toMutableSet()
                
                val updatedComments = post.comments + comment
                transaction.update(postRef, "comments", updatedComments)
            }.await()
            
            android.util.Log.d("PostsRepository", "=== COMMENT NOTIFICATION DEBUG ===")
            android.util.Log.d("PostsRepository", "Current user (who commented): ${currentUser.uid}")
            android.util.Log.d("PostsRepository", "Post author: $postAuthorId")
            android.util.Log.d("PostsRepository", "Previous commenters: $existingCommenters")
            
            // Notify post author if they're not the commenter
            if (currentUser.uid != postAuthorId) {
                notificationsRepository.createNotification(
                    userId = postAuthorId,
                    type = "COMMENT",
                    title = "New Comment",
                    message = "${currentUser.displayName ?: "Someone"} commented on your post",
                    postId = postId,
                    actorId = currentUser.uid,
                    userName = currentUser.displayName,
                    userImage = userImage
                )
                android.util.Log.d("PostsRepository", "✅ Notification sent to post author: $postAuthorId")
            }
            
            // Notify all previous commenters (excluding post author to avoid duplicate)
            existingCommenters.remove(postAuthorId)
            existingCommenters.forEach { commenterId ->
                notificationsRepository.createNotification(
                    userId = commenterId,
                    type = "COMMENT",
                    title = "New Reply",
                    message = "${currentUser.displayName ?: "Someone"} also commented on a post",
                    postId = postId,
                    actorId = currentUser.uid,
                    userName = currentUser.displayName,
                    userImage = userImage
                )
                android.util.Log.d("PostsRepository", "✅ Notification sent to commenter: $commenterId")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error in addComment: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun updateUserProfileInPosts(userId: String, newName: String, newImageUrl: String): Result<Unit> {
        return try {
            android.util.Log.d("PostsRepository", "Updating profile in posts for user: $userId")
            
            // Get all posts by this user
            val userPosts = postsCollection
                .whereEqualTo("authorId", userId)
                .get()
                .await()
            
            android.util.Log.d("PostsRepository", "Found ${userPosts.documents.size} posts to update")
            
            // Update each post in a batch
            val batch = firestore.batch()
            
            userPosts.documents.forEach { doc ->
                batch.update(doc.reference, mapOf(
                    "authorName" to newName,
                    "authorImage" to newImageUrl
                ))
            }
            
            // Also update comments by this user in all posts
            val allPosts = postsCollection.get().await()
            
            allPosts.documents.forEach { postDoc ->
                val post = postDoc.toObject(FirebasePost::class.java)
                if (post != null && post.comments.any { it.authorId == userId }) {
                    val updatedComments = post.comments.map { comment ->
                        if (comment.authorId == userId) {
                            comment.copy(authorName = newName, authorImage = newImageUrl)
                        } else {
                            comment
                        }
                    }
                    batch.update(postDoc.reference, "comments", updatedComments)
                }
            }
            
            batch.commit().await()
            android.util.Log.d("PostsRepository", "Successfully updated user profile in all posts and comments")
            
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error updating user profile in posts: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun toggleSave(postId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            val userId = currentUser?.uid ?: getDeviceId()
            val postRef = postsCollection.document(postId)
            
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val post = snapshot.toObject(FirebasePost::class.java) ?: throw Exception("Post not found")
                
                val currentSavedBy = post.savedBy.toMutableList()
                
                if (currentSavedBy.contains(userId)) {
                    currentSavedBy.remove(userId)
                } else {
                    currentSavedBy.add(userId)
                }
                
                transaction.update(postRef, "savedBy", currentSavedBy)
            }.await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error in toggleSave: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: return Result.failure(Exception("User not authenticated"))
            val postRef = postsCollection.document(postId)
            
            // Verify user owns the post
            val postSnapshot = postRef.get().await()
            val post = postSnapshot.toObject(FirebasePost::class.java)
            
            if (post == null) {
                return Result.failure(Exception("Post not found"))
            }
            
            if (post.authorId != currentUser.uid) {
                return Result.failure(Exception("You can only delete your own posts"))
            }
            
            // Delete the post
            postRef.delete().await()
            android.util.Log.d("PostsRepository", "Post $postId deleted successfully")
            
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("PostsRepository", "Error deleting post: ${e.message}")
            Result.failure(e)
        }
    }
}
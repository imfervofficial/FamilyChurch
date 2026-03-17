package com.familychurch.app.data

import android.content.Context
import com.familychurch.app.NotificationHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Suppress("unused")
class FirebaseNotification() {
    var id: String = ""
    var userId: String = ""
    var type: String = ""
    var title: String = ""
    var message: String = ""
    var timestamp: Timestamp = Timestamp.now()
    var isRead: Boolean = false
        get() = field
        set(value) { field = value }
    var userImage: String? = null
    var userName: String? = null
    var postId: String? = null
    var actorId: String? = null
    
    fun copy(
        id: String = this.id,
        userId: String = this.userId,
        type: String = this.type,
        title: String = this.title,
        message: String = this.message,
        timestamp: Timestamp = this.timestamp,
        isRead: Boolean = this.isRead,
        userImage: String? = this.userImage,
        userName: String? = this.userName,
        postId: String? = this.postId,
        actorId: String? = this.actorId
    ) = FirebaseNotification().apply {
        this.id = id
        this.userId = userId
        this.type = type
        this.title = title
        this.message = message
        this.timestamp = timestamp
        this.isRead = isRead
        this.userImage = userImage
        this.userName = userName
        this.postId = postId
        this.actorId = actorId
    }
}

class NotificationsRepository(private val context: Context? = null) {
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val notificationsCollection by lazy { db.collection("notifications") }
    private val notificationHelper by lazy { context?.let { NotificationHelper(it) } }
    private val shownNotificationIds = mutableSetOf<String>()
    
    fun getUserNotifications(userId: String): Flow<List<FirebaseNotification>> = callbackFlow {
        try {
            if (userId.isEmpty()) {
                trySend(emptyList())
                awaitClose {}
                return@callbackFlow
            }
            
            android.util.Log.d("NotificationsRepository", "Setting up listener for userId: $userId")
            
            var isFirstLoad = true
            
            // Use MetadataChanges.INCLUDE to get real-time updates including pending writes
            val listener = notificationsCollection
                .whereEqualTo("userId", userId)
                .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("NotificationsRepository", "Listener error: ${error.message}")
                        error.printStackTrace()
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    android.util.Log.d("NotificationsRepository", "Snapshot received: ${snapshot?.documents?.size} documents, hasPendingWrites: ${snapshot?.metadata?.hasPendingWrites()}")
                    
                    val notifications = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            // Log raw document data
                            android.util.Log.d("NotificationsRepository", "Raw document ${doc.id}: ${doc.data}")
                            
                            // Manual mapping to avoid Firestore deserialization issues
                            val notification = FirebaseNotification()
                            notification.id = doc.id
                            notification.userId = doc.getString("userId") ?: ""
                            notification.type = doc.getString("type") ?: ""
                            notification.title = doc.getString("title") ?: ""
                            notification.message = doc.getString("message") ?: ""
                            notification.timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now()
                            notification.isRead = doc.getBoolean("isRead") ?: false
                            notification.userImage = doc.getString("userImage")
                            notification.userName = doc.getString("userName")
                            notification.postId = doc.getString("postId")
                            notification.actorId = doc.getString("actorId")
                            
                            android.util.Log.d("NotificationsRepository", "Mapped notification: id=${notification.id}, isRead=${notification.isRead}, hasPendingWrites=${doc.metadata.hasPendingWrites()}")
                            
                            // Show push notification for new unread notifications (skip first load and already shown)
                            // IMPORTANT: Only show notification if it's for the CURRENT logged-in user
                            val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                            if (!isFirstLoad && 
                                !notification.isRead && 
                                !doc.metadata.hasPendingWrites() && 
                                !shownNotificationIds.contains(notification.id) &&
                                currentUserId == notification.userId) {  // Only show if notification is for current user
                                android.util.Log.d("NotificationsRepository", "Showing push notification for: ${notification.title}")
                                notificationHelper?.showNotification(
                                    notification.title, 
                                    notification.message, 
                                    notification.postId,
                                    notification.type
                                )
                                shownNotificationIds.add(notification.id)
                            } else if (currentUserId != notification.userId) {
                                android.util.Log.d("NotificationsRepository", "Skipping notification: Not for current user (current=$currentUserId, notification=${notification.userId})")
                            }
                            
                            notification
                        } catch (e: Exception) {
                            android.util.Log.e("NotificationsRepository", "Error mapping document: ${e.message}")
                            null
                        }
                    }?.sortedByDescending { it.timestamp.toDate() }?.take(50) ?: emptyList()
                    
                    isFirstLoad = false
                    
                    android.util.Log.d("NotificationsRepository", "Sending ${notifications.size} notifications to flow")
                    trySend(notifications)
                }
            
            awaitClose { 
                android.util.Log.d("NotificationsRepository", "Removing listener for userId: $userId")
                listener.remove() 
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationsRepository", "Error setting up listener: ${e.message}")
            e.printStackTrace()
            trySend(emptyList())
            awaitClose {}
        }
    }
    
    suspend fun markAsRead(notificationId: String) {
        try {
            android.util.Log.d("NotificationsRepository", "Marking notification as read: $notificationId")
            
            val docRef = notificationsCollection.document(notificationId)
            
            // Check if document exists first
            val doc = docRef.get().await()
            if (!doc.exists()) {
                android.util.Log.e("NotificationsRepository", "Document does not exist: $notificationId")
                return
            }
            
            android.util.Log.d("NotificationsRepository", "Document exists, updating isRead field")
            docRef.update("isRead", true).await()
            android.util.Log.d("NotificationsRepository", "Notification marked as read successfully")
        } catch (e: Exception) {
            android.util.Log.e("NotificationsRepository", "Error marking as read: ${e.message}")
            e.printStackTrace()
        }
    }
    
    suspend fun markAllAsRead(userId: String) {
        try {
            val unreadNotifications = notificationsCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isRead", false)
                .get()
                .await()
            
            val batch = db.batch()
            unreadNotifications.documents.forEach { doc ->
                batch.update(doc.reference, "isRead", true)
            }
            batch.commit().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    suspend fun createNotification(
        userId: String,
        type: String,
        title: String,
        message: String,
        postId: String? = null,
        actorId: String? = null,
        userName: String? = null,
        userImage: String? = null
    ) {
        try {
            android.util.Log.d("NotificationsRepository", "Creating notification: userId=$userId, type=$type, title=$title")
            
            val notification = hashMapOf(
                "userId" to userId,
                "type" to type,
                "title" to title,
                "message" to message,
                "timestamp" to Timestamp.now(),
                "isRead" to false,
                "postId" to postId,
                "actorId" to actorId,
                "userName" to userName,
                "userImage" to userImage
            )
            
            val docRef = notificationsCollection.add(notification).await()
            android.util.Log.d("NotificationsRepository", "Notification created with ID: ${docRef.id}")
        } catch (e: Exception) {
            android.util.Log.e("NotificationsRepository", "Error creating notification: ${e.message}")
            e.printStackTrace()
        }
    }
    
    suspend fun deleteNotification(notificationId: String) {
        try {
            notificationsCollection.document(notificationId).delete().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    suspend fun clearAllNotifications(userId: String) {
        try {
            val allNotifications = notificationsCollection
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            val batch = db.batch()
            allNotifications.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

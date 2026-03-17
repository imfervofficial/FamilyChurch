package com.familychurch.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familychurch.app.data.FirebaseNotification
import com.familychurch.app.data.NotificationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotificationsRepository(application.applicationContext)
    
    private val _notifications = MutableStateFlow<List<FirebaseNotification>>(emptyList())
    val notifications: StateFlow<List<FirebaseNotification>> = _notifications.asStateFlow()
    
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()
    
    private var currentListenerJob: kotlinx.coroutines.Job? = null
    private var currentUserId: String? = null
    
    fun loadNotifications(userId: String) {
        if (userId.isEmpty()) {
            android.util.Log.w("NotificationsViewModel", "Cannot load notifications: userId is empty")
            return
        }
        
        // If same user, don't restart listener
        if (userId == currentUserId && currentListenerJob?.isActive == true) {
            android.util.Log.d("NotificationsViewModel", "Listener already active for user: $userId")
            return
        }
        
        // Cancel previous listener if exists
        currentListenerJob?.cancel()
        currentUserId = userId
        
        android.util.Log.d("NotificationsViewModel", "Starting new listener for userId: $userId")
        
        currentListenerJob = viewModelScope.launch {
            try {
                repository.getUserNotifications(userId).collect { notificationsList ->
                    android.util.Log.d("NotificationsViewModel", "Received ${notificationsList.size} notifications for user: $userId")
                    notificationsList.forEachIndexed { index, notification ->
                        android.util.Log.d("NotificationsViewModel", "  [$index] id=${notification.id}, isRead=${notification.isRead}, userId=${notification.userId}")
                    }
                    _notifications.value = notificationsList
                    val unread = notificationsList.count { !it.isRead }
                    _unreadCount.value = unread
                    android.util.Log.d("NotificationsViewModel", "Unread count updated: $unread")
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    android.util.Log.e("NotificationsViewModel", "Error loading notifications: ${e.message}")
                }
                _notifications.value = emptyList()
                _unreadCount.value = 0
            }
        }
    }
    
    fun markAsRead(notificationId: String) {
        android.util.Log.d("NotificationsViewModel", "markAsRead called for: $notificationId")
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.markAsRead(notificationId)
        }
    }
    
    fun markAllAsRead(userId: String) {
        viewModelScope.launch {
            repository.markAllAsRead(userId)
        }
    }
    
    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            repository.deleteNotification(notificationId)
        }
    }
    
    fun clearAllNotifications(userId: String) {
        viewModelScope.launch {
            repository.clearAllNotifications(userId)
        }
    }
}

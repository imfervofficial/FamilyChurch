package com.familychurch.app

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.familychurch.app.data.FirebaseNotification
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

enum class NotificationType {
    NEW_POST,
    ANNOUNCEMENT,
    DEVOTIONAL,
    LIKE,
    COMMENT,
    PRAYER_REQUEST,
    EVENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit,
    onNotificationClick: (String?) -> Unit = {},
    onScheduleNotificationClick: (String) -> Unit = {},
    onMenuClick: () -> Unit = {},
    viewModel: NotificationsViewModel = viewModel()
) {
    val firebaseAuth = remember { com.google.firebase.auth.FirebaseAuth.getInstance() }
    val currentUserId = firebaseAuth.currentUser?.uid
    
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    
    LaunchedEffect(currentUserId) {
        if (currentUserId != null) {
            android.util.Log.d("NotificationsScreen", "Loading notifications for Firebase user: $currentUserId")
            viewModel.loadNotifications(currentUserId)
        }
    }
    
    var showUnreadOnly by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    
    val filteredNotifications = if (showUnreadOnly) {
        notifications.filter { !it.isRead }
    } else {
        notifications
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Notifications",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, "Menu")
                    }
                },
                actions = {
                    IconButton(onClick = { 
                        currentUserId?.let { viewModel.markAllAsRead(it) }
                    }) {
                        Icon(Icons.Default.DoneAll, "Mark all as read")
                    }
                    
                    IconButton(onClick = { showClearAllDialog = true }) {
                        Icon(Icons.Default.DeleteSweep, "Clear all")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showUnreadOnly,
                onClick = { showUnreadOnly = false },
                label = { Text("All") }
            )
            FilterChip(
                selected = showUnreadOnly,
                onClick = { showUnreadOnly = true },
                label = { 
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unread")
                        val unreadFilterCount = notifications.count { !it.isRead }
                        if (unreadFilterCount > 0) {
                            Badge {
                                Text(unreadFilterCount.toString())
                            }
                        }
                    }
                }
            )
        }
        
        if (filteredNotifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "No notifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (showUnreadOnly) "You're all caught up!" else "Check back later for updates",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(filteredNotifications, key = { it.id }) { notification ->
                    SwipeToDeleteNotificationItem(
                        notification = notification,
                        onClick = {
                            android.util.Log.d("NotificationsScreen", "Notification clicked: id=${notification.id}, type=${notification.type}, isRead=${notification.isRead}")
                            viewModel.markAsRead(notification.id)
                            val postId = notification.postId
                            if (notification.type == "schedule" && postId != null) {
                                onScheduleNotificationClick(postId)
                            } else {
                                onNotificationClick(postId)
                            }
                        },
                        onDelete = {
                            viewModel.deleteNotification(notification.id)
                        }
                    )
                }
            }
        }
        }
    }
    
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear All Notifications") },
            text = { Text("Are you sure you want to delete all notifications? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        currentUserId?.let { viewModel.clearAllNotifications(it) }
                        showClearAllDialog = false
                    }
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SwipeToDeleteNotificationItem(
    notification: FirebaseNotification,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val dismissThreshold = -200f
    
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Red)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX < dismissThreshold) {
                                onDelete()
                            }
                            offsetX = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val newOffset = offsetX + dragAmount
                            offsetX = if (newOffset < 0) newOffset else 0f
                        }
                    )
                }
        ) {
            NotificationItem(
                notification = notification,
                onClick = onClick
            )
        }
    }
}

@Composable
fun NotificationItem(
    notification: FirebaseNotification,
    onClick: () -> Unit
) {
    android.util.Log.d("NotificationItem", "Rendering notification: id=${notification.id}, isRead=${notification.isRead}")
    
    val notificationType = try {
        NotificationType.valueOf(notification.type)
    } catch (e: Exception) {
        NotificationType.NEW_POST
    }
    
    val backgroundColor = if (notification.isRead) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
    }
    
    val cloudinaryManager = remember { CloudinaryManager() }
    val profileImageUrl = remember(notification.actorId) {
        notification.actorId?.let { cloudinaryManager.getProfileImageUrl(it) }
    }
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                android.util.Log.d("NotificationItem", "Surface clicked: ${notification.id}")
                onClick()
            },
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(getNotificationColor(notificationType).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                if (profileImageUrl != null) {
                    AsyncImage(
                        model = profileImageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    val userName = notification.userName
                    if (userName != null) {
                        AsyncImage(
                            model = "https://ui-avatars.com/api/?name=${userName.replace(" ", "+")}&background=4CAF50&color=fff&size=128",
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            getNotificationIcon(notificationType),
                            contentDescription = null,
                            tint = getNotificationColor(notificationType),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    if (!notification.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                
                Text(
                    notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                
                Text(
                    try {
                        formatNotificationTime(notification.timestamp.toDate())
                    } catch (e: Exception) {
                        "Recently"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun getNotificationIcon(type: NotificationType) = when (type) {
    NotificationType.NEW_POST -> Icons.Default.Article
    NotificationType.ANNOUNCEMENT -> Icons.Default.Campaign
    NotificationType.DEVOTIONAL -> Icons.Default.MenuBook
    NotificationType.LIKE -> Icons.Default.Favorite
    NotificationType.COMMENT -> Icons.Default.Comment
    NotificationType.PRAYER_REQUEST -> Icons.Default.Favorite
    NotificationType.EVENT -> Icons.Default.Event
}

fun getNotificationColor(type: NotificationType) = when (type) {
    NotificationType.NEW_POST -> Color(0xFF2196F3)
    NotificationType.ANNOUNCEMENT -> Color(0xFFFF9800)
    NotificationType.DEVOTIONAL -> Color(0xFF4CAF50)
    NotificationType.LIKE -> Color(0xFFE91E63)
    NotificationType.COMMENT -> Color(0xFF9C27B0)
    NotificationType.PRAYER_REQUEST -> Color(0xFF9C27B0)
    NotificationType.EVENT -> Color(0xFFF44336)
}

fun formatNotificationTime(date: Date): String {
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

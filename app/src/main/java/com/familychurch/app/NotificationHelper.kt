package com.familychurch.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class NotificationHelper(private val context: Context) {
    
    companion object {
        const val CHANNEL_ID = "family_church_notifications"
        const val CHANNEL_NAME = "Family Church"
        const val CHANNEL_DESCRIPTION = "Notifications for likes, comments, and updates"
    }
    
    init {
        createNotificationChannel()
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
            }
            
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    fun showNotification(
        title: String,
        message: String,
        postId: String? = null,
        notificationType: String = "post"
    ) {
        try {
            android.util.Log.d("NotificationHelper", "showNotification called with postId: $postId, type: $notificationType")
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    android.util.Log.w("NotificationHelper", "Notification permission not granted")
                    return
                }
            }
            
            // Generate unique notification ID based on timestamp and postId
            val notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
            
            // Simple intent that just opens the app
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (!postId.isNullOrEmpty()) {
                    putExtra("postId", postId)
                    putExtra("notificationType", notificationType)
                    action = "NOTIFICATION_CLICK"
                }
            }
            
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.familychurch_ic)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setGroup("family_church_group")
                .build()
            
            android.util.Log.d("NotificationHelper", "Showing notification with ID: $notificationId")
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "Error showing notification: ${e.message}", e)
        }
    }
}

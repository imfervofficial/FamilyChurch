package com.familychurch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    // Modern, balanced colors - not too bright, not too dark
    
    // Schedule Status Colors
    val ScheduleDone = Color(0xFF5E8B7E) // Muted sage green
    val SchedulePending = Color(0xFF9B8B6E) // Warm taupe
    val ScheduleConfirmed = Color(0xFF6B8CAE) // Soft blue
    val ScheduleDeclined = Color(0xFFB07C7C) // Muted rose
    
    // Role Colors
    val LeaderColor = Color(0xFF8B7BA8) // Soft purple
    val ServantColor = Color(0xFF7A9B9E) // Muted teal
    
    // Event Type Colors
    val SundayServiceColor = Color(0xFF7B8BA8) // Slate blue
    val PrayerMeetingColor = Color(0xFF7A9B8B) // Sage
    val YouthServiceColor = Color(0xFFB08B7A) // Terracotta
    val SpecialEventColor = Color(0xFFA87B8B) // Dusty rose
    
    // Assignment Colors
    val AssignedToMeColor = Color(0xFF8B7BA8) // Soft lavender
    val CompletedColor = Color(0xFF5E8B7E) // Muted green
    
    // General UI Colors
    val InfoColor = Color(0xFF6B8CAE) // Soft blue
    val WarningColor = Color(0xFF9B8B6E) // Warm neutral
    val SuccessColor = Color(0xFF5E8B7E) // Balanced green
    val ErrorColor = Color(0xFFB07C7C) // Soft red
    
    // Container colors (lighter versions)
    val ScheduleDoneContainer = Color(0xFFE8F0ED) // Very light sage
    val SchedulePendingContainer = Color(0xFFF0EDE8) // Very light taupe
    val ScheduleConfirmedContainer = Color(0xFFE8EDF3) // Very light blue
    val ScheduleDeclinedContainer = Color(0xFFF3E8E8) // Very light rose
}

// Extension functions for easy access in Composables
@Composable
fun getScheduleStatusColor(status: String?): Color {
    return when (status) {
        "done" -> AppColors.ScheduleDone
        "confirmed" -> AppColors.ScheduleConfirmed
        "declined" -> AppColors.ScheduleDeclined
        "pending" -> AppColors.SchedulePending
        else -> AppColors.SchedulePending
    }
}

@Composable
fun getScheduleStatusContainerColor(status: String?): Color {
    return when (status) {
        "done" -> AppColors.ScheduleDoneContainer
        "confirmed" -> AppColors.ScheduleConfirmedContainer
        "declined" -> AppColors.ScheduleDeclinedContainer
        "pending" -> AppColors.SchedulePendingContainer
        else -> AppColors.SchedulePendingContainer
    }
}

@Composable
fun getScheduleStatusOnColor(status: String?): Color {
    return Color.White // White text on colored backgrounds
}

@Composable
fun getScheduleStatusOnContainerColor(status: String?): Color {
    return when (status) {
        "done" -> Color(0xFF2C4A42) // Dark sage for text
        "confirmed" -> Color(0xFF3A4A5C) // Dark blue for text
        "declined" -> Color(0xFF5C3A3A) // Dark rose for text
        "pending" -> Color(0xFF4A4538) // Dark taupe for text
        else -> Color(0xFF4A4538)
    }
}

@Composable
fun getRoleColor(role: String?): Color {
    return when (role) {
        "Leaders" -> AppColors.LeaderColor
        "Servant", "Activity" -> AppColors.ServantColor
        else -> Color(0xFF6B6B6B) // Neutral gray
    }
}

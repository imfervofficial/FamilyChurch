package com.familychurch.app.data

enum class UserRole(val displayName: String) {
    USER("User"),
    SUPERUSER("Super Admin");
    
    companion object {
        fun fromString(value: String?): UserRole {
            return when (value?.uppercase()) {
                "SUPERUSER", "SUPER_ADMIN", "ADMIN" -> SUPERUSER
                "MODERATOR", "USER" -> USER
                else -> USER
            }
        }
    }
}
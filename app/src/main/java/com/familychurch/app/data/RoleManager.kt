package com.familychurch.app.data

import androidx.compose.runtime.Composable
import com.familychurch.app.AuthControllerSingleton
import com.familychurch.app.User

object RoleManager {
    
    fun hasRole(user: User?, role: UserRole): Boolean {
        if (user == null) return false
        // Check primary role
        if (user.role == role) return true
        // Check roles list if available
        return user.roles.any { it == role.name }
    }
    
    fun hasAnyRole(user: User?, vararg roles: UserRole): Boolean {
        return roles.any { hasRole(user, it) }
    }
    
    fun hasSubRole(user: User?, subRole: String): Boolean {
        if (user == null) return false
        // Normalize the subRole to check both singular and plural forms
        val normalizedSubRole = subRole.trim()
        val alternateForm = if (normalizedSubRole.endsWith("s")) {
            normalizedSubRole.dropLast(1) // Leaders -> Leader
        } else {
            normalizedSubRole + "s" // Leader -> Leaders
        }
        
        // Check single subRole field
        val subRoleParts = user.subRole?.split(",")?.map { it.trim() } ?: emptyList()
        if (subRoleParts.any { it.equals(normalizedSubRole, ignoreCase = true) || it.equals(alternateForm, ignoreCase = true) }) {
            return true
        }
        
        // Check subRoles list if available
        return user.subRoles.any { it.equals(normalizedSubRole, ignoreCase = true) || it.equals(alternateForm, ignoreCase = true) }
    }
    
    fun hasAnySubRole(user: User?, vararg subRoles: String): Boolean {
        return subRoles.any { hasSubRole(user, it) }
    }
    
    fun isAdmin(user: User?): Boolean {
        return hasRole(user, UserRole.SUPERUSER)
    }
    
    fun canManageUsers(user: User?): Boolean {
        return isAdmin(user)
    }
    
    fun canModerateContent(user: User?): Boolean {
        return isAdmin(user) || hasAnySubRole(user, "Moderator", "Leaders")
    }
    
    fun canConfigureSystem(user: User?): Boolean {
        return isAdmin(user)
    }
    
    fun canCreatePosts(user: User?): Boolean {
        return user != null // All logged-in users can create posts
    }
    
    fun canDeleteAnyPost(user: User?): Boolean {
        return isAdmin(user)
    }
    
    fun canManageContent(user: User?): Boolean {
        return isAdmin(user) || hasAnySubRole(user, "Moderator", "Leaders")
    }
}

@Composable
fun RequireRole(
    requiredRole: UserRole,
    content: @Composable () -> Unit
) {
    val authController = AuthControllerSingleton.getInstance()
    val currentUser = authController.currentUser
    
    if (RoleManager.hasRole(currentUser, requiredRole) || 
        (requiredRole == UserRole.USER && currentUser != null)) {
        content()
    }
}

@Composable
fun RequireAdmin(
    content: @Composable () -> Unit
) {
    RequireRole(UserRole.SUPERUSER, content)
}
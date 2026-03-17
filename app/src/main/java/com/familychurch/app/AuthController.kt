package com.familychurch.app

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import com.familychurch.app.data.UserRole
import com.google.firebase.firestore.PropertyName

data class User(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val profileImageUri: String? = null,
    val coverImageUri: String? = null,
    val phoneNumber: String? = null,
    val role: UserRole = UserRole.USER,
    val roles: List<String> = emptyList(),
    val subRole: String? = null,
    val subRoles: List<String> = emptyList(),
    val bio: String? = null,
    val lifeVerse: String? = null
)

class AuthController(context: Context) {
    private val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    
    var isLoggedIn by mutableStateOf(prefs.getBoolean("is_logged_in", false))
        private set
    
    var currentUser by mutableStateOf<User?>(
        if (isLoggedIn) {
            User(
                id = prefs.getString("user_id", "") ?: "",
                email = prefs.getString("user_email", "") ?: "",
                name = prefs.getString("user_name", "") ?: "",
                role = UserRole.fromString(prefs.getString("user_role", null))
            )
        } else null
    )
        private set
    
    fun login(email: String, password: String, name: String): Boolean {
        // Simple validation - in real app, this would connect to backend
        if (email.isNotEmpty() && password.isNotEmpty()) {
            val userId = email.substringBefore("@").replace(".", "_")
            
            // Determine role based on email (for demo purposes)
            val role = if (email.contains("admin") || email.contains("superuser")) {
                UserRole.SUPERUSER
            } else {
                UserRole.USER
            }
            
            isLoggedIn = true
            currentUser = User(
                id = userId,
                email = email, 
                name = name.ifEmpty { email.substringBefore("@") },
                role = role
            )
            
            prefs.edit()
                .putBoolean("is_logged_in", true)
                .putString("user_id", userId)
                .putString("user_email", email)
                .putString("user_name", currentUser?.name ?: "")
                .putString("user_role", role.name)
                .apply()
            
            return true
        }
        return false
    }
    
    fun register(email: String, password: String, name: String): Boolean {
        // Simple registration - in real app, this would connect to backend
        if (email.isNotEmpty() && password.isNotEmpty() && name.isNotEmpty()) {
            return login(email, password, name)
        }
        return false
    }
    
    fun logout() {
        isLoggedIn = false
        currentUser = null
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("user_id")
            .remove("user_email")
            .remove("user_name")
            .remove("user_role")
            .apply()
    }
}

@Composable
fun rememberAuthController(): AuthController {
    val context = LocalContext.current
    return remember { AuthController(context) }
}
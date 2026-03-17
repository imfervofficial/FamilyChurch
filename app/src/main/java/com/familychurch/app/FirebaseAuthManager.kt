package com.familychurch.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await
import android.util.Log

class FirebaseAuthManager {
    private val auth = FirebaseAuth.getInstance()
    
    val currentUser: FirebaseUser? get() = auth.currentUser
    val isLoggedIn: Boolean get() = currentUser != null
    
    suspend fun login(email: String, password: String): Result<FirebaseUser> {
        return try {
            Log.d("FirebaseAuth", "Attempting login for: $email")
            val result = auth.signInWithEmailAndPassword(email, password).await()
            Log.d("FirebaseAuth", "Login successful for: $email")
            Result.success(result.user!!)
        } catch (e: Exception) {
            Log.e("FirebaseAuth", "Login failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    suspend fun register(email: String, password: String, displayName: String? = null): Result<FirebaseUser> {
        return try {
            Log.d("FirebaseAuth", "Attempting registration for: $email")
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            
            // Update display name if provided
            displayName?.let { name ->
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                result.user?.updateProfile(profileUpdates)?.await()
                Log.d("FirebaseAuth", "Display name updated to: $name")
            }
            
            // Send email verification
            result.user?.sendEmailVerification()?.await()
            Log.d("FirebaseAuth", "Email verification sent to: $email")
            
            Log.d("FirebaseAuth", "Registration successful for: $email")
            Result.success(result.user!!)
        } catch (e: Exception) {
            Log.e("FirebaseAuth", "Registration failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    fun logout() {
        Log.d("FirebaseAuth", "User logged out")
        auth.signOut()
    }
}
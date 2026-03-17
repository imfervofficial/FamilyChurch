package com.familychurch.app

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Secure storage utility using EncryptedSharedPreferences
 * CWE-311: Missing Encryption of Sensitive Data - FIXED
 */
object SecureStorage {
    
    private const val PREFS_NAME = "family_church_secure_prefs"
    
    /**
     * Gets encrypted SharedPreferences instance
     */
    fun getEncryptedPreferences(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        
        return EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    /**
     * Saves user data securely
     */
    fun saveUser(context: Context, user: User) {
        android.util.Log.d("SecureStorage", "Saving user - Profile Image URI: ${user.profileImageUri}, Cover Image URI: ${user.coverImageUri}, SubRole: ${user.subRole}, Bio: ${user.bio}, Life Verse: ${user.lifeVerse}")
        getEncryptedPreferences(context).edit {
            putString("user_id", user.id)
            putString("user_email", user.email)
            putString("user_name", user.name)
            putString("user_profile_image", user.profileImageUri)
            putString("user_cover_image", user.coverImageUri)
            putString("user_phone_number", user.phoneNumber)
            putString("user_role", user.role.name)
            putString("user_sub_role", user.subRole)
            putString("user_bio", user.bio)
            putString("user_life_verse", user.lifeVerse)
            putLong("profile_updated_time", System.currentTimeMillis())
        }
        android.util.Log.d("SecureStorage", "User saved successfully")
    }
    
    /**
     * Loads user data securely
     */
    fun loadUser(context: Context): User? {
        val prefs = getEncryptedPreferences(context)
        val userId = prefs.getString("user_id", null)
        val email = prefs.getString("user_email", null)
        val name = prefs.getString("user_name", null)
        val profileImage = prefs.getString("user_profile_image", null)
        val coverImage = prefs.getString("user_cover_image", null)
        val phoneNumber = prefs.getString("user_phone_number", null)
        val roleString = prefs.getString("user_role", null)
        val subRole = prefs.getString("user_sub_role", null)
        val bio = prefs.getString("user_bio", null)
        val lifeVerse = prefs.getString("user_life_verse", null)
        
        android.util.Log.d("SecureStorage", "Loading user - Profile Image URI: $profileImage, Cover Image URI: $coverImage, SubRole: $subRole, Bio: $bio, Life Verse: $lifeVerse")
        
        return if (userId != null && email != null && name != null) {
            val user = User(
                id = userId,
                email = email,
                name = name,
                profileImageUri = profileImage,
                coverImageUri = coverImage,
                phoneNumber = phoneNumber,
                role = com.familychurch.app.data.UserRole.fromString(roleString),
                subRole = subRole,
                bio = bio,
                lifeVerse = lifeVerse
            )
            android.util.Log.d("SecureStorage", "User loaded successfully with profile image: ${user.profileImageUri}, cover image: ${user.coverImageUri}, subRole: ${user.subRole}, bio: ${user.bio}, lifeVerse: ${user.lifeVerse}")
            user
        } else {
            android.util.Log.d("SecureStorage", "No user data found")
            null
        }
    }
    
    /**
     * Clears all user data
     */
    fun clearUser(context: Context) {
        getEncryptedPreferences(context).edit {
            clear()
        }
    }
    
    /**
     * Saves theme preference
     */
    fun saveThemeMode(context: Context, themeMode: String) {
        getEncryptedPreferences(context).edit {
            putString("theme_mode", themeMode)
        }
    }
    
    /**
     * Loads theme preference
     */
    fun loadThemeMode(context: Context): String? {
        val prefs = getEncryptedPreferences(context)
        return prefs.getString("theme_mode", null)
    }
}

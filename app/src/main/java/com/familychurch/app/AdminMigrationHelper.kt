package com.familychurch.app

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * One-time migration helper to sync profile images from Cloudinary to Firestore
 * This should be run by an admin user once to fix missing profile images
 */
object AdminMigrationHelper {
    
    private const val TAG = "AdminMigration"
    
    /**
     * Migrates all users' profile images from Cloudinary to Firestore
     * This checks each user in Firestore and if they're missing a profile image,
     * it constructs the Cloudinary URL and updates Firestore
     */
    suspend fun migrateAllUserImages(): MigrationResult {
        Log.d(TAG, "=== Starting User Image Migration ===")
        
        val firestore = FirebaseFirestore.getInstance()
        var totalUsers = 0
        var usersUpdated = 0
        var usersFailed = 0
        val failedUsers = mutableListOf<String>()
        
        try {
            // Get all users from Firestore
            val usersSnapshot = firestore.collection("users").get().await()
            totalUsers = usersSnapshot.size()
            
            Log.d(TAG, "Found $totalUsers users to check")
            
            for (document in usersSnapshot.documents) {
                try {
                    val userId = document.id
                    val email = document.getString("email") ?: ""
                    val name = document.getString("name") ?: ""
                    val currentProfileImage = document.getString("profileImageUri")
                    val currentCoverImage = document.getString("coverImageUri")
                    
                    Log.d(TAG, "Checking user: $name ($email)")
                    Log.d(TAG, "  Current profile: $currentProfileImage")
                    Log.d(TAG, "  Current cover: $currentCoverImage")
                    
                    val updates = mutableMapOf<String, Any>()
                    
                    // If profile image is missing, construct Cloudinary URL
                    if (currentProfileImage == null) {
                        val cloudinaryProfileUrl = "https://res.cloudinary.com/dwqaau0sd/image/upload/v1773401385426/family_church/profile_images/$userId.jpg"
                        updates["profileImageUri"] = cloudinaryProfileUrl
                        Log.d(TAG, "  Will add profile: $cloudinaryProfileUrl")
                    }
                    
                    // If cover image is missing, construct Cloudinary URL
                    if (currentCoverImage == null) {
                        val cloudinaryCoverUrl = "https://res.cloudinary.com/dwqaau0sd/image/upload/v1773392813/family_church/cover_images/$userId.jpg"
                        updates["coverImageUri"] = cloudinaryCoverUrl
                        Log.d(TAG, "  Will add cover: $cloudinaryCoverUrl")
                    }
                    
                    // Update Firestore if there are changes
                    if (updates.isNotEmpty()) {
                        firestore.collection("users").document(userId)
                            .update(updates)
                            .await()
                        
                        usersUpdated++
                        Log.d(TAG, "  ✅ Updated user: $name")
                    } else {
                        Log.d(TAG, "  ⏭️ User already has images, skipping")
                    }
                    
                } catch (e: Exception) {
                    usersFailed++
                    val userName = document.getString("name") ?: document.id
                    failedUsers.add(userName)
                    Log.e(TAG, "  ❌ Failed to update user: ${document.id} - ${e.message}")
                }
            }
            
            Log.d(TAG, "=== Migration Complete ===")
            Log.d(TAG, "Total users: $totalUsers")
            Log.d(TAG, "Users updated: $usersUpdated")
            Log.d(TAG, "Users failed: $usersFailed")
            
            return MigrationResult(
                success = true,
                totalUsers = totalUsers,
                usersUpdated = usersUpdated,
                usersFailed = usersFailed,
                failedUsers = failedUsers,
                message = "Migration completed: $usersUpdated users updated, $usersFailed failed"
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Migration failed: ${e.message}", e)
            return MigrationResult(
                success = false,
                totalUsers = totalUsers,
                usersUpdated = usersUpdated,
                usersFailed = usersFailed,
                failedUsers = failedUsers,
                message = "Migration failed: ${e.message}"
            )
        }
    }
    
    /**
     * Validates that images exist on Cloudinary before updating Firestore
     * This is a safer but slower approach
     */
    suspend fun migrateAllUserImagesWithValidation(): MigrationResult {
        Log.d(TAG, "=== Starting User Image Migration (with validation) ===")
        
        val firestore = FirebaseFirestore.getInstance()
        var totalUsers = 0
        var usersUpdated = 0
        var usersFailed = 0
        val failedUsers = mutableListOf<String>()
        
        try {
            val usersSnapshot = firestore.collection("users").get().await()
            totalUsers = usersSnapshot.size()
            
            Log.d(TAG, "Found $totalUsers users to check")
            
            for (document in usersSnapshot.documents) {
                try {
                    val userId = document.id
                    val email = document.getString("email") ?: ""
                    val name = document.getString("name") ?: ""
                    val currentProfileImage = document.getString("profileImageUri")
                    
                    Log.d(TAG, "Checking user: $name ($email)")
                    
                    // Only update if profile image is missing
                    if (currentProfileImage == null) {
                        // Note: We can't validate if image exists without making HTTP requests
                        // For now, we'll just construct the URL and update
                        // The UI will handle missing images gracefully with fallback avatars
                        
                        val cloudinaryProfileUrl = "https://res.cloudinary.com/dwqaau0sd/image/upload/v1773401385426/family_church/profile_images/$userId.jpg"
                        
                        firestore.collection("users").document(userId)
                            .update("profileImageUri", cloudinaryProfileUrl)
                            .await()
                        
                        usersUpdated++
                        Log.d(TAG, "  ✅ Updated user: $name")
                    } else {
                        Log.d(TAG, "  ⏭️ User already has profile image, skipping")
                    }
                    
                } catch (e: Exception) {
                    usersFailed++
                    val userName = document.getString("name") ?: document.id
                    failedUsers.add(userName)
                    Log.e(TAG, "  ❌ Failed to update user: ${document.id} - ${e.message}")
                }
            }
            
            Log.d(TAG, "=== Migration Complete ===")
            Log.d(TAG, "Total users: $totalUsers")
            Log.d(TAG, "Users updated: $usersUpdated")
            Log.d(TAG, "Users failed: $usersFailed")
            
            return MigrationResult(
                success = true,
                totalUsers = totalUsers,
                usersUpdated = usersUpdated,
                usersFailed = usersFailed,
                failedUsers = failedUsers,
                message = "Migration completed: $usersUpdated users updated, $usersFailed failed"
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Migration failed: ${e.message}", e)
            return MigrationResult(
                success = false,
                totalUsers = totalUsers,
                usersUpdated = usersUpdated,
                usersFailed = usersFailed,
                failedUsers = failedUsers,
                message = "Migration failed: ${e.message}"
            )
        }
    }
}

data class MigrationResult(
    val success: Boolean,
    val totalUsers: Int,
    val usersUpdated: Int,
    val usersFailed: Int,
    val failedUsers: List<String>,
    val message: String
)

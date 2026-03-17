package com.familychurch.app

import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.familychurch.app.data.PostsRepository
import com.familychurch.app.data.UserRole

class FirebaseAuthController : ViewModel() {
    private val authManager = FirebaseAuthManager()
    private val cloudinaryManager = CloudinaryManager()
    private val postsRepository = PostsRepository()
    
    internal var _currentUser = mutableStateOf<User?>(null)
    val currentUser: User? by _currentUser
    
    private var _successMessage = mutableStateOf<String?>(null)
    val successMessage: String? by _successMessage
    
    private var _isLoading = mutableStateOf(false)
    val isLoading: Boolean by _isLoading
    
    private var _isCoverPhotoUploading = mutableStateOf(false)
    val isCoverPhotoUploading: Boolean by _isCoverPhotoUploading
    
    private var _isProfilePhotoUploading = mutableStateOf(false)
    val isProfilePhotoUploading: Boolean by _isProfilePhotoUploading
    
    private var _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: String? by _errorMessage
    
    val isLoggedIn: Boolean get() = currentUser != null
    
    init {
        try {
            // First, try to load user from local storage
            val storedUser = AuthControllerSingleton.loadUserFromPrefsDirectly()
            if (storedUser != null) {
                android.util.Log.d("FirebaseAuthController", "Loading user from local storage: ${storedUser.profileImageUri}")
                _currentUser.value = storedUser
                
                // Sync local images to Firestore if they exist but Firestore doesn't have them
                if (storedUser.profileImageUri != null || storedUser.coverImageUri != null) {
                    android.util.Log.d("FirebaseAuthController", "Triggering image sync for user: ${storedUser.email}")
                    syncLocalImageToFirestore(storedUser)
                } else {
                    android.util.Log.d("FirebaseAuthController", "No local images to sync for user: ${storedUser.email}")
                }
            }
            
            // Then check if user is logged in with Firebase Auth
            authManager.currentUser?.let { firebaseUser ->
                // Check if user still exists in Firestore (not deleted by admin)
                checkUserExistsInFirestore(firebaseUser.uid) { userExists ->
                    if (!userExists) {
                        // User was deleted by admin, sign them out
                        authManager.logout()
                        clearUserFromPrefs()
                        _currentUser.value = null
                        return@checkUserExistsInFirestore
                    }
                    
                    // Only update from Firestore if we don't have local data or if it's different
                    if (storedUser == null || storedUser.id != firebaseUser.uid) {
                        // Load fresh user data from Firestore first, then fallback to local storage
                        loadUserFromFirestore(firebaseUser.uid) { firestoreUser ->
                            val role = determineUserRole(firebaseUser.email ?: "")
                            
                            // Use Firestore data if available, otherwise create fallback user
                            val user = firestoreUser ?: User(
                                id = firebaseUser.uid,
                                email = firebaseUser.email ?: "",
                                name = firebaseUser.displayName ?: generateBetterNameFromEmail(firebaseUser.email ?: ""),
                                profileImageUri = null, // Don't set default image, let it load from storage
                                role = role
                            )
                            
                            // Only update if the user data is different from stored data
                            if (storedUser == null || user != storedUser) {
                                _currentUser.value = user
                                // Save/update user profile in Firestore for admin dashboard
                                saveUserProfileToFirestore(user)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseAuthController", "Error in init: ${e.message}", e)
            // Set a safe default state
            _currentUser.value = null
        }
    }
    
    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Email and password are required"
            return
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _errorMessage.value = "Please enter a valid email address"
            return
        }
        
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            authManager.login(email, password)
                .onSuccess { firebaseUser ->
                    // Check if user exists in Firestore (not deleted by admin)
                    checkUserExistsInFirestore(firebaseUser.uid) { userExists ->
                        if (!userExists) {
                            // User was deleted by admin, sign them out and show error
                            authManager.logout()
                            _currentUser.value = null
                            clearUserFromPrefs()
                            _errorMessage.value = "Your account has been deactivated. Please contact an administrator."
                            _isLoading.value = false
                            return@checkUserExistsInFirestore
                        }
                        
                        // User exists, proceed with normal login
                        val role = determineUserRole(email)
                        
                        // Load fresh user data from Firestore with proper waiting
                        viewModelScope.launch {
                            try {
                                // Use coroutine to wait for Firestore data
                                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                val document = firestore.collection("users").document(firebaseUser.uid).get().await()
                                
                                val firestoreUser = if (document.exists()) {
                                    try {
                                        val userEmail = document.getString("email") ?: ""
                                        val userName = document.getString("name") ?: generateBetterNameFromEmail(email)
                                        val profileImageUri = document.getString("profileImageUri")
                                        val coverImageUri = document.getString("coverImageUri")
                                        val userPhoneNumber = document.getString("phoneNumber")
                                        val userRole = UserRole.fromString(document.getString("role"))
                                        val userSubRole = document.getString("subRole")
                                        val userBio = document.getString("bio")
                                        val userLifeVerse = document.getString("lifeVerse")
                                        
                                        android.util.Log.d("FirebaseAuthController", "=== LOGIN: Loaded from Firestore ===")
                                        android.util.Log.d("FirebaseAuthController", "Profile Image: $profileImageUri")
                                        android.util.Log.d("FirebaseAuthController", "Cover Image: $coverImageUri")
                                        android.util.Log.d("FirebaseAuthController", "SubRole: $userSubRole")
                                        android.util.Log.d("FirebaseAuthController", "Name: $userName")
                                        android.util.Log.d("FirebaseAuthController", "Bio: $userBio")
                                        android.util.Log.d("FirebaseAuthController", "Life Verse: $userLifeVerse")
                                        
                                        User(
                                            id = firebaseUser.uid,
                                            email = userEmail,
                                            name = userName,
                                            profileImageUri = profileImageUri,
                                            coverImageUri = coverImageUri,
                                            phoneNumber = userPhoneNumber,
                                            role = userRole,
                                            subRole = userSubRole,
                                            bio = userBio,
                                            lifeVerse = userLifeVerse
                                        )
                                    } catch (e: Exception) {
                                        android.util.Log.e("FirebaseAuthController", "Error parsing Firestore data: ${e.message}")
                                        null
                                    }
                                } else {
                                    null
                                }
                                
                                val displayName = firestoreUser?.name
                                    ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                                    ?: generateBetterNameFromEmail(email)
                                
                                // Use Firestore profile image if available, otherwise try Cloudinary
                                val profileImage = firestoreUser?.profileImageUri
                                    ?: cloudinaryManager.getProfileImageUrl(firebaseUser.uid)
                                
                                val finalUser = firestoreUser?.copy(
                                    name = displayName,
                                    profileImageUri = profileImage
                                ) ?: User(
                                    id = firebaseUser.uid,
                                    email = firebaseUser.email ?: "",
                                    name = displayName,
                                    profileImageUri = profileImage,
                                    role = role
                                )
                                
                                android.util.Log.d("FirebaseAuthController", "=== LOGIN: Final user ===")
                                android.util.Log.d("FirebaseAuthController", "Profile image: ${finalUser.profileImageUri}")
                                android.util.Log.d("FirebaseAuthController", "Name: ${finalUser.name}")
                                android.util.Log.d("FirebaseAuthController", "SubRole: ${finalUser.subRole}")
                                
                                _currentUser.value = finalUser
                                
                                // Save/update user profile in Firestore for admin dashboard
                                saveUserProfileToFirestore(finalUser)
                                
                                // Save user to preferences for persistence
                                saveUserToPrefs(finalUser)
                                
                                val message = "Welcome to Family Church"
                                _successMessage.value = message
                                android.util.Log.d("FirebaseAuthController", "Success message set: $message")
                                
                            } catch (e: Exception) {
                                android.util.Log.e("FirebaseAuthController", "Error loading user data: ${e.message}")
                                _errorMessage.value = "Failed to load user data: ${e.message}"
                            } finally {
                                _isLoading.value = false
                            }
                        }
                    }
                }
                .onFailure { exception ->
                    _errorMessage.value = exception.message
                    android.util.Log.e("FirebaseAuthController", "Login failed: ${exception.message}")
                    _isLoading.value = false
                }
        }
    }
    
    fun register(email: String, password: String, fullName: String, phoneNumber: String = "") {
        if (email.isBlank() || password.isBlank() || fullName.isBlank()) {
            _errorMessage.value = "All fields are required"
            return
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _errorMessage.value = "Please enter a valid email address"
            return
        }
        
        if (password.length < 6) {
            _errorMessage.value = "Password must be at least 6 characters"
            return
        }
        
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            authManager.register(email, password, fullName)
                .onSuccess { firebaseUser ->
                    val cloudinaryImageUrl = cloudinaryManager.getProfileImageUrl(firebaseUser.uid)
                    val role = determineUserRole(email)
                    // Use the fullName provided during registration, or fallback to generated name
                    val displayName = fullName.takeIf { it.isNotBlank() }
                        ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                        ?: generateBetterNameFromEmail(email)
                    val user = User(
                        id = firebaseUser.uid,
                        email = firebaseUser.email ?: "",
                        name = displayName,
                        profileImageUri = cloudinaryImageUrl,
                        phoneNumber = phoneNumber.takeIf { it.isNotBlank() },
                        role = role
                    )
                    _currentUser.value = user
                    
                    // Save user profile to Firestore for admin dashboard
                    saveUserProfileToFirestore(user)
                    
                    // Save user to preferences for persistence
                    saveUserToPrefs(user)
                    
                    val message = "Account created successfully! Please check your email for verification."
                    _successMessage.value = message
                    android.util.Log.d("FirebaseAuthController", "Success message set: $message")
                }
                .onFailure { exception ->
                    _errorMessage.value = exception.message
                    android.util.Log.e("FirebaseAuthController", "Registration failed: ${exception.message}")
                }
            
            _isLoading.value = false
        }
    }
    
    fun logout() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Show loading for better UX
                kotlinx.coroutines.delay(800)
                
                // Clear Firebase auth
                authManager.logout()
                
                // Clear current user
                _currentUser.value = null
                
                // Clear SharedPreferences
                clearUserFromPrefs()
                
                _successMessage.value = "Logged out successfully"
                
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "Logout error: ${e.message}")
                _errorMessage.value = "Failed to logout: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    fun clearSuccess() {
        _successMessage.value = null
    }
    
    fun changePassword(currentPassword: String, newPassword: String) {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            _errorMessage.value = "Both current and new passwords are required"
            return
        }
        
        if (newPassword.length < 6) {
            _errorMessage.value = "New password must be at least 6 characters"
            return
        }
        
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            try {
                val user = authManager.currentUser
                if (user == null) {
                    _errorMessage.value = "User not authenticated"
                    _isLoading.value = false
                    return@launch
                }
                
                // Re-authenticate user with current password
                val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(user.email!!, currentPassword)
                user.reauthenticate(credential).await()
                
                // Update password
                user.updatePassword(newPassword).await()
                
                _successMessage.value = "Password changed successfully!"
                android.util.Log.d("FirebaseAuthController", "Password changed successfully")
                
            } catch (e: Exception) {
                val errorMessage = when {
                    e.message?.contains("wrong-password") == true -> "Current password is incorrect"
                    e.message?.contains("weak-password") == true -> "New password is too weak"
                    e.message?.contains("requires-recent-login") == true -> "Please log out and log in again to change password"
                    else -> "Failed to change password: ${e.message}"
                }
                _errorMessage.value = errorMessage
                android.util.Log.e("FirebaseAuthController", "Password change failed: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateProfile(name: String, profileImageUri: String?, phoneNumber: String?, bio: String?, lifeVerse: String?, context: android.content.Context) {
        android.util.Log.d("FirebaseAuthController", "updateProfile called: name=$name, profileImageUri=$profileImageUri, bio=$bio, lifeVerse=$lifeVerse")
        android.util.Log.d("FirebaseAuthController", "Current user profile image: ${_currentUser.value?.profileImageUri}")
        viewModelScope.launch {
            _errorMessage.value = null
            
            try {
                // Preserve existing profile image if no new image is provided
                var finalImageUrl = profileImageUri ?: _currentUser.value?.profileImageUri
                
                // If profileImageUri is a local URI (content://), upload to Cloudinary
                if (profileImageUri != null && profileImageUri.startsWith("content://")) {
                    _isProfilePhotoUploading.value = true
                    val userId = authManager.currentUser?.uid ?: throw Exception("User not authenticated")
                    android.util.Log.d("FirebaseAuthController", "Uploading image to Cloudinary: $profileImageUri")
                    val uploadResult = cloudinaryManager.uploadProfileImage(Uri.parse(profileImageUri), userId, context)
                    uploadResult.onSuccess { downloadUrl ->
                        finalImageUrl = downloadUrl
                        android.util.Log.d("FirebaseAuthController", "Image uploaded successfully: $downloadUrl")
                    }.onFailure { exception ->
                        android.util.Log.e("FirebaseAuthController", "Image upload failed: ${exception.message}")
                        _errorMessage.value = "${exception.message}"
                        _isProfilePhotoUploading.value = false
                        return@launch
                    }
                    _isProfilePhotoUploading.value = false
                } else {
                    _isLoading.value = true
                }
                
                android.util.Log.d("FirebaseAuthController", "Final image URL to save: $finalImageUrl")
                
                _currentUser.value = _currentUser.value?.copy(
                    name = name,
                    profileImageUri = finalImageUrl,
                    phoneNumber = phoneNumber,
                    bio = bio,
                    lifeVerse = lifeVerse
                )
                
                // Save to Firebase user profile (name only)
                authManager.currentUser?.let { firebaseUser ->
                    val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    firebaseUser.updateProfile(profileUpdates).await()
                }
                
                // Save to SharedPreferences for persistence
                saveUserToPrefs(_currentUser.value!!)
                
                // Update Firestore profile as well
                saveUserProfileToFirestore(_currentUser.value!!)
                
                // Update all existing posts with new profile data
                val userId = authManager.currentUser?.uid
                if (userId != null && finalImageUrl != null) {
                    android.util.Log.d("FirebaseAuthController", "Updating posts with new profile data")
                    postsRepository.updateUserProfileInPosts(userId, name, finalImageUrl)
                        .onFailure { exception ->
                            android.util.Log.e("FirebaseAuthController", "Failed to update posts: ${exception.message}")
                        }
                }
                
                _successMessage.value = "Profile updated successfully!"
                android.util.Log.d("FirebaseAuthController", "Profile updated: name=$name, imageUrl=$finalImageUrl, bio=$bio, lifeVerse=$lifeVerse")
                
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "Profile update failed: ${e.message}", e)
                _errorMessage.value = "Failed to update profile: ${e.message}"
            } finally {
                _isLoading.value = false
                _isProfilePhotoUploading.value = false
            }
        }
    }
    
    fun updateCoverPhoto(coverImageUri: String, context: android.content.Context) {
        android.util.Log.d("FirebaseAuthController", "updateCoverPhoto called: coverImageUri=$coverImageUri")
        viewModelScope.launch {
            _isCoverPhotoUploading.value = true
            _errorMessage.value = null
            
            try {
                var finalCoverUrl: String? = null
                
                // If coverImageUri is a local URI (content://), upload to Cloudinary
                if (coverImageUri.startsWith("content://")) {
                    val userId = authManager.currentUser?.uid ?: throw Exception("User not authenticated")
                    android.util.Log.d("FirebaseAuthController", "Uploading cover image to Cloudinary: $coverImageUri")
                    val uploadResult = cloudinaryManager.uploadCoverImage(Uri.parse(coverImageUri), userId, context)
                    uploadResult.onSuccess { downloadUrl ->
                        finalCoverUrl = downloadUrl
                        android.util.Log.d("FirebaseAuthController", "Cover image uploaded successfully: $downloadUrl")
                    }.onFailure { exception ->
                        android.util.Log.e("FirebaseAuthController", "Cover image upload failed: ${exception.message}")
                        _errorMessage.value = "Failed to upload cover image: ${exception.message}"
                        _isCoverPhotoUploading.value = false
                        return@launch
                    }
                } else {
                    finalCoverUrl = coverImageUri
                }
                
                android.util.Log.d("FirebaseAuthController", "Final cover URL to save: $finalCoverUrl")
                
                // Update current user state immediately for UI responsiveness
                val updatedUser = _currentUser.value?.copy(
                    coverImageUri = finalCoverUrl
                )
                _currentUser.value = updatedUser
                
                // Save to SharedPreferences for persistence
                if (updatedUser != null) {
                    saveUserToPrefs(updatedUser)
                    android.util.Log.d("FirebaseAuthController", "Cover photo saved to local storage: $finalCoverUrl")
                }
                
                // Update Firestore profile as well
                if (updatedUser != null) {
                    saveUserProfileToFirestore(updatedUser)
                    android.util.Log.d("FirebaseAuthController", "Cover photo saved to Firestore: $finalCoverUrl")
                }
                
                _successMessage.value = "Cover photo updated successfully!"
                android.util.Log.d("FirebaseAuthController", "Cover photo updated: coverUrl=$finalCoverUrl")
                
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "Cover photo update failed: ${e.message}", e)
                _errorMessage.value = "Failed to update cover photo: ${e.message}"
            } finally {
                _isCoverPhotoUploading.value = false
            }
        }
    }
    
    private fun saveUserToPrefs(user: User) {
        // Delegate to singleton
        AuthControllerSingleton.saveUserToPrefs(user)
    }
    
    private fun clearUserFromPrefs() {
        // Delegate to singleton
        AuthControllerSingleton.clearUserFromPrefs()
    }
    
    private fun determineUserRole(email: String): UserRole {
        return when {
            email.contains("superuser", ignoreCase = true) || email.contains("admin", ignoreCase = true) -> UserRole.SUPERUSER
            else -> UserRole.USER
        }
    }
    
    private fun saveUserProfileToFirestore(user: User) {
        viewModelScope.launch {
            try {
                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                
                // Get the actual display name from Firebase Auth if available
                val actualName = authManager.currentUser?.displayName?.takeIf { it.isNotBlank() } 
                    ?: user.name.takeIf { it.isNotBlank() && !it.contains("[Actual Name]") }
                    ?: generateBetterNameFromEmail(user.email)
                
                // Build update map - only include non-null values to avoid overwriting existing data
                val userData = mutableMapOf<String, Any?>(
                    "email" to user.email,
                    "name" to actualName,
                    "role" to user.role.name,
                    "lastLoginAt" to com.google.firebase.Timestamp.now(),
                    "isActive" to true
                )
                
                // Only update these fields if they have values
                user.profileImageUri?.let { userData["profileImageUri"] = it }
                user.coverImageUri?.let { userData["coverImageUri"] = it }
                user.phoneNumber?.let { userData["phoneNumber"] = it }
                user.subRole?.let { userData["subRole"] = it }
                user.bio?.let { userData["bio"] = it }
                user.lifeVerse?.let { userData["lifeVerse"] = it }
                
                android.util.Log.d("FirebaseAuthController", "=== Saving to Firestore ===")
                android.util.Log.d("FirebaseAuthController", "Profile Image URI: ${user.profileImageUri}")
                android.util.Log.d("FirebaseAuthController", "SubRole: ${user.subRole}")
                android.util.Log.d("FirebaseAuthController", "Bio: ${user.bio}")
                android.util.Log.d("FirebaseAuthController", "Life Verse: ${user.lifeVerse}")
                
                firestore.collection("users").document(user.id)
                    .set(userData, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener {
                        android.util.Log.d("FirebaseAuthController", "✅ User profile saved to Firestore: ${user.email} -> $actualName (Phone: ${user.phoneNumber}, Image: ${user.profileImageUri}, SubRole: ${user.subRole}, Bio: ${user.bio}, Life Verse: ${user.lifeVerse})")
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("FirebaseAuthController", "❌ Failed to save user profile: ${e.message}")
                    }
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "❌ Error saving user profile: ${e.message}")
            }
        }
    }
    
    private fun checkUserExistsInFirestore(userId: String, callback: (Boolean) -> Unit) {
        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                callback(document.exists())
            }
            .addOnFailureListener {
                // If we can't check, assume user exists to avoid blocking legitimate users
                callback(true)
            }
    }
    
    private fun loadUserFromFirestore(userId: String, callback: (User?) -> Unit) {
        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    try {
                        val email = document.getString("email") ?: ""
                        val name = document.getString("name") ?: generateBetterNameFromEmail(email)
                        val profileImageUri = document.getString("profileImageUri")
                        val coverImageUri = document.getString("coverImageUri")
                        val phoneNumber = document.getString("phoneNumber")
                        val role = UserRole.fromString(document.getString("role"))
                        val subRole = document.getString("subRole")
                        val bio = document.getString("bio")
                        val lifeVerse = document.getString("lifeVerse")
                        
                        val user = User(
                            id = userId,
                            email = email,
                            name = name,
                            profileImageUri = profileImageUri,
                            coverImageUri = coverImageUri,
                            phoneNumber = phoneNumber,
                            role = role,
                            subRole = subRole,
                            bio = bio,
                            lifeVerse = lifeVerse
                        )
                        android.util.Log.d("FirebaseAuthController", "Loaded user from Firestore - Profile Image URI: $profileImageUri, SubRole: $subRole, Bio: $bio, Life Verse: $lifeVerse")
                        callback(user)
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseAuthController", "Error parsing user data: ${e.message}")
                        callback(null)
                    }
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("FirebaseAuthController", "Error loading user from Firestore: ${e.message}")
                callback(null)
            }
    }
    
    fun refreshUserData() {
        viewModelScope.launch {
            try {
                val userId = authManager.currentUser?.uid ?: return@launch
                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val document = firestore.collection("users").document(userId).get().await()
                
                if (document.exists()) {
                    val subRole = document.getString("subRole")
                    _currentUser.value = _currentUser.value?.copy(subRole = subRole)
                    saveUserToPrefs(_currentUser.value!!)
                    android.util.Log.d("FirebaseAuthController", "User data refreshed - SubRole: $subRole")
                }
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "Error refreshing user data: ${e.message}")
            }
        }
    }
    
    private fun syncLocalImageToFirestore(user: User) {
        android.util.Log.d("FirebaseAuthController", "=== syncLocalImageToFirestore CALLED ===")
        android.util.Log.d("FirebaseAuthController", "User: ${user.email}, Profile: ${user.profileImageUri}, Cover: ${user.coverImageUri}")
        
        viewModelScope.launch {
            try {
                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val document = firestore.collection("users").document(user.id).get().await()
                
                if (document.exists()) {
                    val firestoreProfileImage = document.getString("profileImageUri")
                    val firestoreCoverImage = document.getString("coverImageUri")
                    
                    // Only sync if Firestore doesn't have the image but local storage does
                    val needsSync = (user.profileImageUri != null && firestoreProfileImage == null) ||
                                   (user.coverImageUri != null && firestoreCoverImage == null)
                    
                    if (needsSync) {
                        android.util.Log.d("FirebaseAuthController", "Syncing local images to Firestore for user: ${user.email}")
                        android.util.Log.d("FirebaseAuthController", "Local profile: ${user.profileImageUri}, Firestore profile: $firestoreProfileImage")
                        android.util.Log.d("FirebaseAuthController", "Local cover: ${user.coverImageUri}, Firestore cover: $firestoreCoverImage")
                        
                        val updates = mutableMapOf<String, Any?>()
                        if (user.profileImageUri != null && firestoreProfileImage == null) {
                            updates["profileImageUri"] = user.profileImageUri
                        }
                        if (user.coverImageUri != null && firestoreCoverImage == null) {
                            updates["coverImageUri"] = user.coverImageUri
                        }
                        
                        if (updates.isNotEmpty()) {
                            firestore.collection("users").document(user.id)
                                .update(updates)
                                .await()
                            android.util.Log.d("FirebaseAuthController", "✅ Successfully synced images to Firestore")
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("FirebaseAuthController", "Error syncing images to Firestore: ${e.message}")
            }
        }
    }
    
    private fun generateBetterNameFromEmail(email: String): String {
        val username = email.substringBefore("@")
        
        return when {
            email.contains("admin", ignoreCase = true) -> "Admin User"
            email.contains("etomak", ignoreCase = true) -> "Ferv Gutang"
            username.contains("kamote", ignoreCase = true) -> "Kamote"
            username.contains("khiltuzad", ignoreCase = true) -> "Khiltuzad"
            username.contains("khisnm", ignoreCase = true) -> "Khisnm"
            username.contains("jajahahdha", ignoreCase = true) -> "Jajahahdha"
            else -> {
                // Convert username to a more readable format
                username.split("[0-9]".toRegex())[0]
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    .ifEmpty { username.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
            }
        }
    }
}
package com.familychurch.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.familychurch.app.User
import com.familychurch.app.data.UserRole
import com.familychurch.app.data.FirebasePost
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.auth.FirebaseAuth
import android.util.Log

data class AdminStats(
    val totalUsers: Int = 0,
    val totalPosts: Int = 0,
    val totalComments: Int = 0,
    val activeUsers: Int = 0,
    val pendingPosts: Int = 0
)

class AdminViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    
    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()
    
    private val _posts = MutableStateFlow<List<FirebasePost>>(emptyList())
    val posts: StateFlow<List<FirebasePost>> = _posts.asStateFlow()
    
    private val _stats = MutableStateFlow(AdminStats())
    val stats: StateFlow<AdminStats> = _stats.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private var usersListener: ListenerRegistration? = null
    private var postsListener: ListenerRegistration? = null
    
    init {
        startRealTimeListeners()
        loadFirebaseAuthUsers()
    }
    
    private fun startRealTimeListeners() {
        // Listen to posts collection
        postsListener = firestore.collection("posts")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("AdminViewModel", "Error loading posts: ${error.message}")
                    _errorMessage.value = "Error loading posts: ${error.message}"
                    return@addSnapshotListener
                }
                
                val postsList = snapshot?.toObjects(FirebasePost::class.java) ?: emptyList()
                _posts.value = postsList
                updateStats()
            }
        
        // Listen to users collection (for additional user data)
        usersListener = firestore.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("AdminViewModel", "Error loading user profiles: ${error.message}")
                    _errorMessage.value = "Error loading users: ${error.message}"
                    return@addSnapshotListener
                }
                
                val usersList = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val email = doc.getString("email") ?: ""
                        val name = doc.getString("name") ?: ""
                        
                        // Generate a better display name if current name is empty or generic
                        val displayName = if (name.isBlank() || name.contains("[Actual Name]") || 
                                            name.endsWith(" User") && !name.equals("Admin User", ignoreCase = true)) {
                            generateBetterName(email)
                        } else {
                            name
                        }
                        
                        User(
                            id = doc.id,
                            email = email,
                            name = displayName,
                            profileImageUri = doc.getString("profileImageUri"),
                            phoneNumber = doc.getString("phoneNumber"),
                            role = UserRole.fromString(doc.getString("role")),
                            subRole = doc.getString("subRole")
                        )
                    } catch (e: Exception) {
                        Log.e("AdminViewModel", "Error parsing user document: ${e.message}")
                        null
                    }
                } ?: emptyList()
                
                _users.value = usersList
                updateStats()
                Log.d("AdminViewModel", "Loaded ${usersList.size} users from Firestore")
            }
    }
    
    private fun loadFirebaseAuthUsers() {
        viewModelScope.launch {
            try {
                // Get current authenticated user and sync to Firestore if not exists
                val currentUser = auth.currentUser
                currentUser?.let { user ->
                    val role = determineUserRole(user.email ?: "")
                    val userData = hashMapOf(
                        "email" to (user.email ?: ""),
                        "name" to (user.displayName ?: user.email?.substringBefore("@") ?: "Unknown"),
                        "role" to role.name,
                        "profileImageUri" to user.photoUrl?.toString(),
                        "lastLoginAt" to com.google.firebase.Timestamp.now(),
                        "isActive" to true
                    )
                    
                    // Save current user to Firestore (merge to avoid overwriting)
                    firestore.collection("users").document(user.uid)
                        .set(userData, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener {
                            Log.d("AdminViewModel", "Current user synced to Firestore: ${user.email}")
                        }
                        .addOnFailureListener { e ->
                            Log.e("AdminViewModel", "Failed to sync current user: ${e.message}")
                        }
                }
                
                // Load users from Firestore (real-time listener will handle updates)
                // The usersListener will automatically update the _users StateFlow
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error loading users: ${e.message}")
                _errorMessage.value = "Error loading users: ${e.message}"
            }
        }
    }
    
    private fun determineUserRole(email: String): UserRole {
        return when {
            email.contains("superuser", ignoreCase = true) || email.contains("admin", ignoreCase = true) -> UserRole.SUPERUSER
            else -> UserRole.USER
        }
    }
    
    private fun updateStats() {
        val totalUsers = _users.value.size
        val totalPosts = _posts.value.size
        val totalComments = _posts.value.sumOf { it.comments.size }
        val activeUsers = _users.value.count { it.role != UserRole.USER }
        val pendingPosts = _posts.value.count { !it.isActive }
        
        _stats.value = AdminStats(
            totalUsers = totalUsers,
            totalPosts = totalPosts,
            totalComments = totalComments,
            activeUsers = activeUsers,
            pendingPosts = pendingPosts
        )
    }
    
    fun createUser(email: String, password: String, name: String, phoneNumber: String, role: UserRole, subRole: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Create user in Firebase Auth
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val userId = result.user?.uid ?: throw Exception("Failed to get user ID")
                
                // Update display name
                val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                result.user?.updateProfile(profileUpdates)?.await()
                
                // Create user document in Firestore
                val userData = hashMapOf(
                    "email" to email,
                    "name" to name,
                    "phoneNumber" to phoneNumber.takeIf { it.isNotBlank() },
                    "role" to role.name,
                    "subRole" to subRole,
                    "profileImageUri" to null,
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "isActive" to true
                )
                
                firestore.collection("users").document(userId)
                    .set(userData).await()
                
                // Refresh users list
                loadFirebaseAuthUsers()
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error creating user: ${e.message}")
                _errorMessage.value = "Failed to create user: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun updateUserRole(userId: String, newRole: UserRole, newSubRole: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Update role and sub-role in Firestore
                val updates = hashMapOf<String, Any?>(
                    "role" to newRole.name,
                    "subRole" to newSubRole
                )
                
                firestore.collection("users").document(userId)
                    .update(updates).await()
                
                // Update local state
                val updatedUsers = _users.value.map { user ->
                    if (user.id == userId) {
                        user.copy(role = newRole, subRole = newSubRole)
                    } else user
                }
                _users.value = updatedUsers
                updateStats()
                
                _isLoading.value = false
                Log.d("AdminViewModel", "User role updated: userId=$userId, role=${newRole.name}, subRole=$newSubRole")
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating user role: ${e.message}")
                _errorMessage.value = "Failed to update user role: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun updateUserInfo(userId: String, newName: String, newPhoneNumber: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Update name and phone number in Firestore
                val updates = hashMapOf<String, Any?>(
                    "name" to newName,
                    "phoneNumber" to newPhoneNumber
                )
                
                firestore.collection("users").document(userId)
                    .update(updates).await()
                
                // Update local state
                val updatedUsers = _users.value.map { user ->
                    if (user.id == userId) {
                        user.copy(name = newName, phoneNumber = newPhoneNumber)
                    } else user
                }
                _users.value = updatedUsers
                
                _isLoading.value = false
                Log.d("AdminViewModel", "User info updated successfully: $newName, phone: $newPhoneNumber")
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating user info: ${e.message}")
                _errorMessage.value = "Failed to update user info: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun deleteUser(userId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // First, mark user as deleted/inactive in Firestore
                firestore.collection("users").document(userId)
                    .update(mapOf(
                        "isActive" to false,
                        "deletedAt" to com.google.firebase.Timestamp.now(),
                        "deletedBy" to auth.currentUser?.email
                    )).await()
                
                // Then delete the user document
                firestore.collection("users").document(userId)
                    .delete().await()
                
                // Note: We cannot delete users from Firebase Auth from client side
                // This would need to be done from admin SDK on server side
                // The user will be blocked from logging in by the existence check
                
                // Update local state
                val updatedUsers = _users.value.filter { it.id != userId }
                _users.value = updatedUsers
                updateStats()
                
                _isLoading.value = false
                Log.d("AdminViewModel", "User deleted from Firestore: $userId")
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error deleting user: ${e.message}")
                _errorMessage.value = "Failed to delete user: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun suspendUser(userId: String, suspend: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("users").document(userId)
                    .update("isActive", !suspend).await()
                
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating user status: ${e.message}")
                _errorMessage.value = "Failed to ${if (suspend) "suspend" else "activate"} user: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun deletePost(postId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("posts").document(postId)
                    .delete().await()
                
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error deleting post: ${e.message}")
                _errorMessage.value = "Failed to delete post: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun approvePost(postId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("posts").document(postId)
                    .update("isActive", true).await()
                
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error approving post: ${e.message}")
                _errorMessage.value = "Failed to approve post: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun migrateExistingUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // List of existing user emails from Firebase Auth console
                val existingUsers = listOf(
                    "admin@fc.com" to "Admin User",
                    "kamote1118@gmail.com" to "Kamote User", 
                    "khiltuzad02@gmail.com" to "Khiltuzad User",
                    "etomak1118@gmail.com" to "Etomak User",
                    "khisnm12@gmail.com" to "Khisnm User",
                    "khiltuzad01@gmail.com" to "Khiltuzad User",
                    "jajahahdha@gmail.com" to "Jajahahdha User"
                )
                
                existingUsers.forEach { (email, name) ->
                    val role = determineUserRole(email)
                    val userId = email.replace("@", "_").replace(".", "_") // Generate consistent ID
                    
                    val userData = hashMapOf(
                        "email" to email,
                        "name" to name,
                        "role" to role.name,
                        "profileImageUri" to null,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                        "isActive" to true,
                        "migrated" to true
                    )
                    
                    firestore.collection("users").document(userId)
                        .set(userData, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener {
                            Log.d("AdminViewModel", "Migrated user: $email")
                        }
                        .addOnFailureListener { e ->
                            Log.e("AdminViewModel", "Failed to migrate user $email: ${e.message}")
                        }
                }
                
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error migrating users: ${e.message}")
                _errorMessage.value = "Failed to migrate users: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun updateSpecificUserNames() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Get all Firebase Auth users and sync their display names to Firestore
                val authUsers = mutableListOf<com.google.firebase.auth.FirebaseUser>()
                
                // Since we can't directly list all Firebase Auth users from client side,
                // we'll update the current user and create a more comprehensive sync
                auth.currentUser?.let { currentUser ->
                    val role = determineUserRole(currentUser.email ?: "")
                    val actualName = currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "Unknown User"
                    
                    val userData = hashMapOf(
                        "email" to (currentUser.email ?: ""),
                        "name" to actualName,
                        "role" to role.name,
                        "profileImageUri" to currentUser.photoUrl?.toString(),
                        "lastLoginAt" to com.google.firebase.Timestamp.now(),
                        "isActive" to true
                    )
                    
                    firestore.collection("users").document(currentUser.uid)
                        .set(userData, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener {
                            Log.d("AdminViewModel", "Updated current user: ${currentUser.email} -> $actualName")
                        }
                        .addOnFailureListener { e ->
                            Log.e("AdminViewModel", "Failed to update current user: ${e.message}")
                        }
                }
                
                // For other users, we'll use a more intelligent approach
                // Check existing Firestore users and update names based on email patterns
                firestore.collection("users").get()
                    .addOnSuccessListener { snapshot ->
                        snapshot.documents.forEach { doc ->
                            val email = doc.getString("email") ?: ""
                            val currentName = doc.getString("name") ?: ""
                            
                            // Only update if current name looks like a placeholder or generic name
                            if (currentName.contains("User") || currentName.contains("[Actual Name]") || 
                                currentName.isEmpty() || currentName == email.substringBefore("@")) {
                                
                                val betterName = generateBetterName(email)
                                
                                doc.reference.update("name", betterName)
                                    .addOnSuccessListener {
                                        Log.d("AdminViewModel", "Updated user name: $email -> $betterName")
                                    }
                                    .addOnFailureListener { e ->
                                        Log.e("AdminViewModel", "Failed to update $email: ${e.message}")
                                    }
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("AdminViewModel", "Failed to fetch users: ${e.message}")
                        _errorMessage.value = "Failed to update user names: ${e.message}"
                    }
                
                _isLoading.value = false
                
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating user names: ${e.message}")
                _errorMessage.value = "Failed to update user names: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    private fun generateBetterName(email: String): String {
        // Generate a better display name from email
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
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    override fun onCleared() {
        super.onCleared()
        usersListener?.remove()
        postsListener?.remove()
    }
}
package com.familychurch.app

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import com.familychurch.app.data.DraftManager
import kotlinx.coroutines.tasks.await
import com.familychurch.app.data.FirebasePost

object AuthControllerSingleton {
    private var _instance: FirebaseAuthController? = null
    private var _context: android.content.Context? = null
    private val cloudinaryManager = CloudinaryManager()
    
    fun initialize(context: android.content.Context) {
        _context = context
        // Initialize Cloudinary
        cloudinaryManager.initialize(context)
    }
    
    fun getInstance(): FirebaseAuthController {
        return try {
            if (_instance == null) {
                _instance = FirebaseAuthController()
                loadUserFromPrefs()
            }
            _instance ?: throw IllegalStateException("FirebaseAuthController initialization failed")
        } catch (e: Exception) {
            android.util.Log.e("AuthSingleton", "Error getting instance: ${e.message}", e)
            // Return a new instance as fallback
            _instance = FirebaseAuthController()
            _instance!!
        }
    }
    
    fun saveUserToPrefs(user: User) {
        _context?.let { context ->
            // CWE-311: Use encrypted storage for sensitive data
            SecureStorage.saveUser(context, user)
            // CWE-117: Don't log sensitive user data
            android.util.Log.d("AuthSingleton", "User saved securely")
        }
    }
    
    fun clearUserFromPrefs() {
        _context?.let { context ->
            // CWE-311: Clear encrypted storage
            SecureStorage.clearUser(context)
            android.util.Log.d("AuthSingleton", "User data cleared securely")
        }
    }
    
    private fun loadUserFromPrefs() {
        _context?.let { context ->
            // CWE-311: Load from encrypted storage
            val user = SecureStorage.loadUser(context)
            if (user != null) {
                // Use the stored profile image URL directly - don't override with Cloudinary URL
                // The stored URL should already be the Cloudinary URL from when it was saved
                _instance?._currentUser?.value = user
                android.util.Log.d("AuthSingleton", "User loaded securely with profile image: ${user.profileImageUri}")
            } else {
                // Ensure user is cleared if no data found
                _instance?._currentUser?.value = null
                android.util.Log.d("AuthSingleton", "No user data found, user cleared")
            }
        }
    }
    
    fun loadUserFromPrefsDirectly(): User? {
        return try {
            _context?.let { context ->
                SecureStorage.loadUser(context)
            }
        } catch (e: Exception) {
            android.util.Log.e("AuthSingleton", "Error loading user from prefs: ${e.message}", e)
            null
        }
    }
}

@Composable
fun AccountScreen(navController: NavController) {
    val authController = remember { AuthControllerSingleton.getInstance() }
    val focusManager = LocalFocusManager.current
    
    if (authController.isLoggedIn) {
        LoggedInAccount(authController, focusManager, navController)
    } else {
        AuthenticationScreen(authController, focusManager)
    }
}

@Composable
fun LoggedInAccount(authController: FirebaseAuthController, focusManager: FocusManager, navController: NavController) {
    val currentUser = authController.currentUser
    val context = LocalContext.current
    val isConnected = rememberNetworkState()
    val postsViewModel: PostsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    
    // Show offline screen if no internet
    if (!isConnected) {
        OfflineAccountScreen()
        return
    }
    
    // Profile stats ViewModel for real-time counting
    val profileStatsViewModel: ProfileStatsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profileStats by profileStatsViewModel.stats.collectAsState()
    
    // Load user posts
    var userPosts by remember { mutableStateOf<List<FirebasePost>>(emptyList()) }
    var isLoadingPosts by remember { mutableStateOf(true) }
    
    LaunchedEffect(currentUser?.id) {
        currentUser?.id?.let { userId ->
            android.util.Log.d("AccountController", "Loading posts for user: $userId")
            isLoadingPosts = true
            try {
                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val postsSnapshot = db.collection("posts")
                    .whereEqualTo("authorId", userId)
                    .get().await()
                
                android.util.Log.d("AccountController", "Posts snapshot size: ${postsSnapshot.size()}")
                
                userPosts = postsSnapshot.documents.mapNotNull { doc ->
                    try {
                        val post = doc.toObject(FirebasePost::class.java)?.copy(id = doc.id)
                        android.util.Log.d("AccountController", "Post: ${post?.id}, isActive: ${post?.isActive}")
                        if (post?.isActive == true) post else null
                    } catch (e: Exception) {
                        android.util.Log.e("AccountController", "Error parsing post: ${e.message}")
                        null
                    }
                }.sortedByDescending { it.timestamp.toDate() }
                
                android.util.Log.d("AccountController", "Loaded ${userPosts.size} active posts")
            } catch (e: Exception) {
                android.util.Log.e("AccountController", "Error loading posts: ${e.message}", e)
            } finally {
                isLoadingPosts = false
            }
        } ?: run {
            android.util.Log.w("AccountController", "No user ID available")
        }
    }
    
    // Load stats when user changes
    LaunchedEffect(currentUser?.id) {
        currentUser?.id?.let { userId ->
            android.util.Log.d("AccountController", "=== LOADING PROFILE STATS ===")
            android.util.Log.d("AccountController", "Current User ID: $userId")
            android.util.Log.d("AccountController", "Current User Email: ${currentUser.email}")
            android.util.Log.d("AccountController", "Current User Name: ${currentUser.name}")
            profileStatsViewModel.loadUserStats(userId)
        } ?: run {
            android.util.Log.w("AccountController", "No user ID available for loading stats")
        }
    }
    
    val profilePicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            authController.updateProfile(
                currentUser?.name ?: "",
                it.toString(),
                currentUser?.phoneNumber,
                currentUser?.bio,
                currentUser?.lifeVerse,
                context
            )
        }
    }
    
    val coverPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            authController.updateCoverPhoto(it.toString(), context)
        }
    }
    
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        item { 
            ProfileHeader(
                currentUser, 
                profileStats,
                isCoverPhotoUploading = authController.isCoverPhotoUploading,
                isProfilePhotoUploading = authController.isProfilePhotoUploading,
                onEditProfilePicClick = { profilePicLauncher.launch("image/*") },
                onEditCoverClick = { coverPhotoLauncher.launch("image/*") }
            ) 
        }
        
        item {
            Spacer(androidx.compose.ui.Modifier.height(16.dp))
            androidx.compose.material3.Text(
                "My Posts (${userPosts.size})",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp)
            )
            Spacer(androidx.compose.ui.Modifier.height(8.dp))
        }
        
        if (isLoadingPosts) {
            item {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }
        } else if (userPosts.isEmpty()) {
            item {
                androidx.compose.material3.Card(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = androidx.compose.ui.Modifier.padding(32.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.Default.Article,
                            contentDescription = null,
                            modifier = androidx.compose.ui.Modifier.size(48.dp),
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(androidx.compose.ui.Modifier.height(16.dp))
                        androidx.compose.material3.Text(
                            "No posts yet",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            items(userPosts) { post ->
                SocialMediaPost(
                    post = post,
                    currentUserId = currentUser?.id ?: "",
                    onLikeClick = { postsViewModel.toggleLike(post.id) },
                    onCommentClick = { },
                    onViewPostClick = { navController.navigate(PostDetailRoute(post.id)) },
                    onSaveClick = { postsViewModel.toggleSave(post.id) },
                    onUserClick = { },
                    onDeleteClick = { postsViewModel.deletePost(post.id) }
                )
            }
        }
    }
}

@Composable
fun ProfileHeader(user: User?, profileStats: ProfileStats, isCoverPhotoUploading: Boolean, isProfilePhotoUploading: Boolean, onEditProfilePicClick: () -> Unit, onEditCoverClick: () -> Unit) {
    val isConnected = rememberNetworkState()
    
    Column(modifier = Modifier.fillMaxWidth()) {
        // Cover Photo with reduced height
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            // Cover Image or Background gradient - only show when online
            if (isConnected && user?.coverImageUri != null) {
                AsyncImage(
                    model = user.coverImageUri,
                    contentDescription = "Cover Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.familychurch_ic)
                )
            } else {
                // Default gradient background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        )
                )
            }
            
            // Upload progress overlay
            if (isCoverPhotoUploading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Uploading...",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            
            // Edit Cover Photo Button - bottom right corner - only when online
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(start = 0.dp, end = 14.dp, top = 0.dp, bottom = 14.dp)
                ) {
                    IconButton(
                        onClick = onEditCoverClick,
                        modifier = Modifier.size(40.dp),
                        enabled = !isCoverPhotoUploading
                    ) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = "Change Cover",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        
        // Profile Stats - positioned directly below the background image
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InlineStatItem(icon = R.drawable.heart_like_ic, value = profileStats.likesCount.toString())
            Spacer(Modifier.width(12.dp))
            InlineStatItem(icon = R.drawable.post_ic, value = profileStats.postsCount.toString())
            Spacer(Modifier.width(12.dp))
            InlineStatItem(icon = R.drawable.achievement_ic, value = profileStats.achievementsCount.toString())
        }
        
        // Profile Picture - overlapping the background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-80).dp)
                .padding(start = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clickable(enabled = !isProfilePhotoUploading && isConnected) { 
                        if (isConnected) onEditProfilePicClick() 
                    }
            ) {
                // Only show profile image when online
                if (isConnected && user?.profileImageUri != null) {
                    AsyncImage(
                        model = user.profileImageUri,
                        contentDescription = "Profile Picture",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentScale = ContentScale.Crop,
                        error = painterResource(R.drawable.familychurch_ic)
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.familychurch_ic),
                        contentDescription = "Profile Picture",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                
                // Upload progress overlay for profile picture
                if (isProfilePhotoUploading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Uploading...",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp)
                            )
                        }
                    }
                }
            }
        }
        
        // User Info - positioned below the profile picture
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-60).dp)
                .padding(start = 16.dp, end = 16.dp)
        ) {
            Text(
                user?.name ?: if (isConnected) "User" else "Offline Mode",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                if (isConnected) {
                    "@${user?.email?.substringBefore("@") ?: "user"}"
                } else {
                    "No internet connection"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            if (isConnected) {
                user?.bio?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun InlineStatItem(icon: Int, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = Color.Unspecified
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
fun AuthenticationScreen(authController: FirebaseAuthController, focusManager: FocusManager) {
    var isLoginMode by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    
    // Clear messages when switching modes
    LaunchedEffect(isLoginMode) {
        authController.clearError()
        authController.clearSuccess()
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    focusManager.clearFocus()
                },
            verticalArrangement = Arrangement.Center
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(id = R.drawable.familychurch_ic),
                contentDescription = "Family Church",
                modifier = Modifier.size(80.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (isLoginMode) "Welcome Back" else "Join Us",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Login first to view account settings, add songs etc..",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        
        Spacer(Modifier.height(32.dp))
        
        // Full Name field (only for registration)
        if (!isLoginMode) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { 
                    fullName = it
                },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Default.Person, "Name") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !authController.isLoading,
                isError = fullName.isBlank() && authController.errorMessage?.contains("required") == true
            )
            Spacer(Modifier.height(16.dp))
        }
        
        OutlinedTextField(
            value = email,
            onValueChange = { 
                email = it
                authController.clearError()
            },
            label = { Text("Email") },
            leadingIcon = { Icon(Icons.Default.Email, "Email") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !authController.isLoading,
            isError = authController.errorMessage?.contains("email", ignoreCase = true) == true
        )
        
        Spacer(Modifier.height(16.dp))
        
        // Phone Number field (only for registration)
        if (!isLoginMode) {
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { 
                    phoneNumber = it
                },
                label = { Text("Phone Number (optional)") },
                leadingIcon = { Icon(Icons.Default.Phone, "Phone") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !authController.isLoading,
                placeholder = { Text("+1 234 567 8900") }
            )
            Spacer(Modifier.height(16.dp))
        }
        
        OutlinedTextField(
            value = password,
            onValueChange = { 
                password = it
                authController.clearError()
            },
            label = { Text("Password (min 6 characters)") },
            leadingIcon = { Icon(Icons.Default.Lock, "Password") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (showPassword) "Hide password" else "Show password"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !authController.isLoading,
            isError = authController.errorMessage?.contains("password", ignoreCase = true) == true
        )
        
        Spacer(Modifier.height(16.dp))
        
        // Error Message with auto-dismiss
        authController.errorMessage?.let { error ->
            LaunchedEffect(error) {
                delay(3000)
                authController.clearError()
            }
            
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        getReadableErrorMessage(error),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        
        Button(
            onClick = {
                if (isLoginMode) {
                    authController.login(email, password)
                } else {
                    authController.register(email, password, fullName)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank() && password.isNotBlank() && 
                     (isLoginMode || fullName.isNotBlank()) && !authController.isLoading
        ) {
            if (authController.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isLoginMode) "Logging in..." else "Registering...")
            } else {
                Text(if (isLoginMode) "Login" else "Register")
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        TextButton(
            onClick = { 
                isLoginMode = !isLoginMode
                authController.clearError()
                authController.clearSuccess()
                // Clear registration fields when switching to login
                if (isLoginMode) {
                    fullName = ""
                    phoneNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isLoginMode) "Don't have an account? Register" else "Already have an account? Login"
            )
        }
    }
    
    // Success notification overlay
    authController.successMessage?.let { message ->
        var alpha by remember { mutableFloatStateOf(0f) }
        
        LaunchedEffect(message) {
            // Fade in
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(300)
            ) { value, _ -> alpha = value }
            
            // Stay visible
            delay(2000)
            
            // Fade out
            animate(
                initialValue = 1f,
                targetValue = 0f,
                animationSpec = tween(300)
            ) { value, _ -> alpha = value }
            
            authController.clearSuccess()
        }
        
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .padding(24.dp)
                    .graphicsLayer { this.alpha = alpha },
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.9f),
                shadowElevation = 0.dp
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
  }
}

@Composable
fun OfflineAccountScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Account Offline",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your account information is not available while offline. Please connect to the internet to view your profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

fun getReadableErrorMessage(error: String): String {
    return when {
        error.contains("invalid-email") -> "Please enter a valid email address"
        error.contains("user-disabled") -> "This account has been disabled"
        error.contains("user-not-found") -> "No account found with this email address"
        error.contains("wrong-password") -> "Incorrect password. Please try again"
        error.contains("email-already-in-use") -> "An account with this email already exists"
        error.contains("weak-password") -> "Password should be at least 6 characters"
        error.contains("invalid-credential") -> "Invalid email or password. Please check your credentials"
        error.contains("INVALID_LOGIN_CREDENTIALS") -> "Invalid email or password. Please check your credentials"
        error.contains("too-many-requests") -> "Too many failed attempts. Please try again later"
        error.contains("network-request-failed") -> "Network error. Please check your internet connection"
        error.contains("operation-not-allowed") -> "Email/password accounts are not enabled"
        error.contains("requires-recent-login") -> "Please log out and log in again to perform this action"
        error.contains("All fields are required") -> "Please fill in all required fields"
        error.contains("Password must be at least 6 characters") -> "Password must be at least 6 characters long"
        error.contains("Please enter a valid email address") -> "Please enter a valid email address"
        error.contains("The supplied auth credential is incorrect") -> "Invalid email or password. Please check your credentials"
        else -> "Invalid email or password. Please try again"
    }
}

@Composable
fun EditAccountScreen(navController: NavController) {
    val authController = remember { AuthControllerSingleton.getInstance() }
    val context = LocalContext.current
    var name by remember { mutableStateOf(authController.currentUser?.name ?: "") }
    var phoneNumber by remember { mutableStateOf(authController.currentUser?.phoneNumber ?: "") }
    var bio by remember { mutableStateOf(authController.currentUser?.bio ?: "") }
    var lifeVerse by remember { mutableStateOf(authController.currentUser?.lifeVerse ?: "") }
    var profileImageUri by remember { mutableStateOf<String?>(authController.currentUser?.profileImageUri) }
    var hasChanges by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    
    // Clear success message when entering this screen
    LaunchedEffect(Unit) {
        authController.clearSuccess()
    }
    
    // Track changes
    LaunchedEffect(name, phoneNumber, bio, lifeVerse, profileImageUri) {
        hasChanges = name != authController.currentUser?.name || 
                     phoneNumber != authController.currentUser?.phoneNumber ||
                     bio != authController.currentUser?.bio ||
                     lifeVerse != authController.currentUser?.lifeVerse ||
                     profileImageUri != authController.currentUser?.profileImageUri
    }
    
    // Navigate back when profile is updated
    LaunchedEffect(authController.successMessage) {
        if (authController.successMessage?.contains("Profile updated") == true) {
            delay(2500)
            authController.clearSuccess()
            navController.popBackStack()
        }
    }
    
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            profileImageUri = it.toString()
            android.util.Log.d("EditAccountScreen", "Image selected: $it")
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Picture Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profileImageUri != null) {
                                AsyncImage(
                                    model = coil.request.ImageRequest.Builder(context)
                                        .data(profileImageUri)
                                        .crossfade(false)
                                        .build(),
                                    contentDescription = "Profile Picture",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                    error = painterResource(R.drawable.familychurch_ic)
                                )
                            } else {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "Default Profile",
                                    modifier = Modifier.size(60.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(12.dp))
                        
                        OutlinedButton(
                            onClick = { launcher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !authController.isLoading && !authController.isProfilePhotoUploading
                        ) {
                            if (authController.isProfilePhotoUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Uploading...")
                            } else {
                                Icon(Icons.Default.PhotoCamera, "Upload", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Change Photo")
                            }
                        }
                    }
                }
            }
            
            // Name Field
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, "Name", modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authController.isLoading,
                    singleLine = true
                )
            }
            
            // Email Field (Read-only)
            item {
                OutlinedTextField(
                    value = authController.currentUser?.email ?: "",
                    onValueChange = { },
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Default.Email, "Email", modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    singleLine = true
                )
            }
            
            // Phone Number Field
            item {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number") },
                    leadingIcon = { Icon(Icons.Default.Phone, "Phone", modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authController.isLoading,
                    placeholder = { Text("+1 234 567 8900") },
                    singleLine = true
                )
            }
            
            // Bio Field
            item {
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    leadingIcon = { Icon(Icons.Default.Info, "Bio", modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authController.isLoading,
                    placeholder = { Text("Tell us about yourself...") },
                    minLines = 2,
                    maxLines = 3
                )
            }
            
            // Life Verse Field
            item {
                OutlinedTextField(
                    value = lifeVerse,
                    onValueChange = { lifeVerse = it },
                    label = { Text("Life Verse") },
                    leadingIcon = { Icon(Icons.Default.AutoStories, "Life Verse", modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authController.isLoading,
                    placeholder = { Text("Your favorite Bible verse...") },
                    minLines = 2,
                    maxLines = 3
                )
            }
            
            // Change Password Button
            item {
                OutlinedButton(
                    onClick = { showChangePassword = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authController.isLoading
                ) {
                    Icon(Icons.Default.Lock, "Password", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Change Password")
                }
            }
            
            // Error Message
            authController.errorMessage?.let { error ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
            
            // Save Button
            item {
                Button(
                    onClick = {
                        android.util.Log.d("EditAccountScreen", "Save button clicked")
                        authController.updateProfile(
                            name, 
                            profileImageUri, 
                            phoneNumber.takeIf { it.isNotBlank() },
                            bio.takeIf { it.isNotBlank() },
                            lifeVerse.takeIf { it.isNotBlank() },
                            context
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && hasChanges && !authController.isLoading && !authController.isProfilePhotoUploading
                ) {
                    if (authController.isLoading || authController.isProfilePhotoUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (authController.isProfilePhotoUploading) "Uploading..." else "Saving...")
                    } else {
                        Icon(Icons.Default.Save, "Save", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Changes")
                    }
                }
            }
            
            // Bottom spacing
            item {
                Spacer(Modifier.height(16.dp))
            }
        }
        
        // Change Password Dialog
        if (showChangePassword) {
            ChangePasswordDialog(
                onDismiss = { showChangePassword = false },
                onChangePassword = { currentPassword, newPassword ->
                    authController.changePassword(currentPassword, newPassword)
                    showChangePassword = false
                },
                isLoading = authController.isLoading
            )
        }
        
        // Success notification overlay
        authController.successMessage?.let { message ->
            var alpha by remember { mutableFloatStateOf(0f) }
            
            LaunchedEffect(message) {
                animate(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = tween(300)
                ) { value, _ -> alpha = value }
                
                delay(2000)
                
                animate(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = tween(300)
                ) { value, _ -> alpha = value }
            }
            
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .padding(24.dp)
                        .graphicsLayer { this.alpha = alpha },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.9f),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onChangePassword: (String, String) -> Unit,
    isLoading: Boolean
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrentPassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Change Password",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                // Current Password
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { 
                        currentPassword = it
                        errorMessage = null
                    },
                    label = { Text("Current Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, "Current Password") },
                    visualTransformation = if (showCurrentPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showCurrentPassword = !showCurrentPassword }) {
                            Icon(
                                if (showCurrentPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (showCurrentPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                )
                
                Spacer(Modifier.height(16.dp))
                
                // New Password
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { 
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text("New Password") },
                    leadingIcon = { Icon(Icons.Default.VpnKey, "New Password") },
                    visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNewPassword = !showNewPassword }) {
                            Icon(
                                if (showNewPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (showNewPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    supportingText = { Text("At least 6 characters") }
                )
                
                Spacer(Modifier.height(16.dp))
                
                // Confirm Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { 
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = { Icon(Icons.Default.VpnKey, "Confirm Password") },
                    visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                            Icon(
                                if (showConfirmPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (showConfirmPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    isError = confirmPassword.isNotBlank() && newPassword != confirmPassword
                )
                
                // Error message
                errorMessage?.let { error ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPassword.isBlank() -> errorMessage = "Current password is required"
                        newPassword.isBlank() -> errorMessage = "New password is required"
                        newPassword.length < 6 -> errorMessage = "New password must be at least 6 characters"
                        newPassword != confirmPassword -> errorMessage = "Passwords do not match"
                        else -> onChangePassword(currentPassword, newPassword)
                    }
                },
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Changing...")
                } else {
                    Text("Change Password")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel")
            }
        }
    )
}
package com.familychurch.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.tween
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.familychurch.app.ui.admin.AdminDashboardScreen
import com.familychurch.app.ui.admin.UserManagementScreen
import com.familychurch.app.ui.admin.SystemConfigScreen
import com.familychurch.app.ui.admin.ContentModerationScreen
import com.familychurch.app.ui.admin.AdminViewModel
import com.familychurch.app.data.UserRole
import com.familychurch.app.ui.theme.FamilyChurchTheme
import android.os.Handler
import android.os.Looper

class MainActivity : ComponentActivity() {
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            android.util.Log.d("MainActivity", "Notification permission granted")
        }
    }
    
    // State for handling notification intents
    private val _notificationIntent = mutableStateOf<android.content.Intent?>(null)
    val notificationIntent: State<android.content.Intent?> = _notificationIntent
    
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            android.util.Log.d("MainActivity", "onCreate called")
            
            // Install splash screen before super.onCreate()
            val splashScreen = installSplashScreen()
            
            super.onCreate(savedInstanceState)
            
            // Initialize optimized image loader
            coil.Coil.setImageLoader(ImageLoadingConfig.createOptimizedImageLoader(this))
            
            // Keep splash screen visible for 2 seconds
            var keepSplashOnScreen = true
            splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
            
            // Hide splash after delay
            Handler(Looper.getMainLooper()).postDelayed({
                keepSplashOnScreen = false
            }, 2000)
            
            // Initialize AuthControllerSingleton with context
            AuthControllerSingleton.initialize(this)
            
            // Handle initial notification intent
            android.util.Log.d("MainActivity", "Initial intent: ${intent?.action}, postId: ${intent?.getStringExtra("postId")}")
            _notificationIntent.value = intent
            
            // Request notification permission for Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            
            // Initialize notification helper
            NotificationHelper(this)
            
            enableEdgeToEdge()
            
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
            
            setContent {
                val themeManager = rememberThemeManager()
                val darkTheme = when (themeManager.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
                
                SideEffect {
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    if (darkTheme) {
                        window.statusBarColor = android.graphics.Color.BLACK
                        insetsController.isAppearanceLightStatusBars = false
                    } else {
                        window.statusBarColor = android.graphics.Color.WHITE
                        insetsController.isAppearanceLightStatusBars = true
                    }
                }
                
                FamilyChurchTheme(darkTheme = darkTheme) {
                    MainScreen(themeManager, darkTheme, this@MainActivity)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error in onCreate: ${e.message}", e)
            throw e
        }
    }
    
    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        _notificationIntent.value = intent
        android.util.Log.d("MainActivity", "onNewIntent called with postId: ${intent?.getStringExtra("postId")}")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(themeManager: ThemeManager, darkTheme: Boolean, activity: MainActivity) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Shared ViewModel that persists across navigation
    val sharedPostsViewModel: PostsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val notificationsViewModel: NotificationsViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val adminViewModel: AdminViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val servantSchedulerViewModel: ServantSchedulerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    // Home tab state
    var homeTabIndex by remember { mutableIntStateOf(0) }

    // Bottom navigation visibility state
    var isBottomBarVisible by remember { mutableStateOf(true) }
    
    // Add assignment trigger for Create Schedule screen
    var addAssignmentTrigger by remember { mutableIntStateOf(0) }

    // Auth controller - single declaration
    val authController = remember { AuthControllerSingleton.getInstance() }

    // Watch for login success and redirect to Today screen
    LaunchedEffect(authController.isLoggedIn, authController.successMessage) {
        if (authController.isLoggedIn && authController.successMessage?.contains("Welcome to Family Church") == true) {
            // Redirect to Today screen (Home with tab index 0)
            homeTabIndex = 0
            navController.navigate(HomeRoute) {
                popUpTo(HomeRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Watch for logout and redirect to Today screen
    LaunchedEffect(authController.isLoggedIn) {
        if (!authController.isLoggedIn && !authController.isLoading) {
            // User logged out, redirect to Today screen
            homeTabIndex = 0
            navController.navigate(HomeRoute) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Watch for notification intents
    val notificationIntent by activity.notificationIntent

    // Handle notification navigation
    LaunchedEffect(notificationIntent) {
        try {
            val postId = notificationIntent?.getStringExtra("postId")
            val notificationType = notificationIntent?.getStringExtra("notificationType")
            val action = notificationIntent?.action
            android.util.Log.d("MainScreen", "Intent received - action: $action, postId: $postId, type: $notificationType")

            if (!postId.isNullOrEmpty()) {
                android.util.Log.d("MainScreen", "Attempting to navigate with postId: $postId")

                // Add a small delay to ensure navigation is ready
                kotlinx.coroutines.delay(1000)

                try {
                    if (notificationType == "schedule") {
                        // Navigate to servant scheduler with schedule ID
                        navController.navigate(ServantSchedulerWithIdRoute(postId)) {
                            launchSingleTop = true
                        }
                        android.util.Log.d("MainScreen", "Navigation to schedule $postId completed")
                    } else {
                        // Navigate to the post detail screen
                        navController.navigate(PostDetailRoute(postId)) {
                            launchSingleTop = true
                        }
                        android.util.Log.d("MainScreen", "Navigation to post $postId completed")
                    }
                    
                    // Mark notification as read after navigation
                    // Find the notification ID from the postId
                    val notifications = notificationsViewModel.notifications.value
                    val notification = notifications.find { it.postId == postId }
                    if (notification != null && !notification.isRead) {
                        android.util.Log.d("MainScreen", "Marking notification ${notification.id} as read")
                        notificationsViewModel.markAsRead(notification.id)
                    }
                } catch (navError: Exception) {
                    android.util.Log.e(
                        "MainScreen",
                        "Navigation failed, trying alternative: ${navError.message}"
                    )
                    // Fallback: just navigate to home
                    navController.navigate(HomeRoute) {
                        launchSingleTop = true
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MainScreen", "Error in notification navigation: ${e.message}", e)
        }
    }

    // Load notifications for current user
    val currentUserId = authController.currentUser?.id

    LaunchedEffect(currentUserId) {
        android.util.Log.d("MainActivity", "User changed - currentUserId: $currentUserId")
        if (currentUserId != null) {
            android.util.Log.d("MainActivity", "Loading notifications for user: $currentUserId")
            notificationsViewModel.loadNotifications(currentUserId)
        } else {
            android.util.Log.d("MainActivity", "No user logged in - clearing notifications")
            // Clear notifications when user logs out
        }
    }

    val unreadCount by notificationsViewModel.unreadCount.collectAsState()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(320.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 24.dp, horizontal = 20.dp)
                ) {
                    // --- HEADER ---
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.familychurch_ic),
                            contentDescription = "Logo",
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Family Church",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // --- TABS (MAIN vs ADMIN) ---
                    var selectedTab by remember { mutableIntStateOf(0) }
                    val isConnected = rememberNetworkState()
                    
                    // Check if user has admin access and is online
                    val hasAdminAccess = isConnected && authController.isLoggedIn && 
                        com.familychurch.app.data.RoleManager.isAdmin(authController.currentUser)
                    
                    if (hasAdminAccess) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        color = if (selectedTab == 0) Color(0xFF0D47A1) else Color.Transparent,
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                    .clickable { selectedTab = 0 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "MAIN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        color = if (selectedTab == 1) Color(0xFF0D47A1) else Color.Transparent,
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                    .clickable { selectedTab = 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "ADMIN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                    }

                    // --- DRAWER ITEM HELPER ---
                    @Composable
                    fun CustomDrawerItem(
                        icon: androidx.compose.ui.graphics.vector.ImageVector,
                        label: String,
                        isSelected: Boolean,
                        badgeCount: Int = 0,
                        badgeColor: Color = Color(0xFFA5E075),
                        badgeTextColor: Color = Color.Black,
                        onClick: () -> Unit
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onClick() }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.weight(1f))
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(badgeColor, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        badgeCount.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTextColor
                                    )
                                }
                            }
                        }
                    }

                    // --- MAIN TAB CONTENT ---
                    if (selectedTab == 0 || !hasAdminAccess) {
                        CustomDrawerItem(
                            icon = Icons.Outlined.Home,
                            label = "Today",
                            isSelected = currentRoute == HomeRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                homeTabIndex = 0
                                navController.navigate(HomeRoute) {
                                    popUpTo(HomeRoute) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.MusicNote,
                            label = "Songs",
                            isSelected = currentRoute == SongsRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(SongsRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.Piano,
                            label = "Chords",
                            isSelected = currentRoute == ChordsRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(ChordsRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.VideoLibrary,
                            label = "Videos",
                            isSelected = currentRoute == YouTubeVideosRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(YouTubeVideosRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )

                        // Only show activity section when online and logged in
                        if (isConnected && authController.isLoggedIn) {
                            val subRole = authController.currentUser?.subRole
                            val allSchedules by servantSchedulerViewModel.schedules.collectAsState()
                            val ongoingCount = allSchedules.count { it.status == "ongoing" || it.status.isNullOrEmpty() }
                            
                            // Moderator Section - show if user has Moderator or Leaders sub-role
                            if (com.familychurch.app.data.RoleManager.canManageContent(authController.currentUser)) {
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = "MODERATOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .padding(bottom = 8.dp)
                                )
                                
                                CustomDrawerItem(
                                    icon = Icons.Outlined.Edit,
                                    label = "Content Management",
                                    isSelected = currentRoute == ContentManagementRoute::class.qualifiedName,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate(ContentManagementRoute) {
                                            popUpTo(HomeRoute) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                                
                                CustomDrawerItem(
                                    icon = Icons.Outlined.MenuBook,
                                    label = "Devotional Plan",
                                    isSelected = currentRoute == DevotionalPlanRoute::class.qualifiedName,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate(DevotionalPlanRoute) {
                                            popUpTo(HomeRoute) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                            
                            // Activity Section
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "ACTIVITY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .padding(bottom = 8.dp)
                            )
                            
                            if (com.familychurch.app.data.RoleManager.hasSubRole(authController.currentUser, "Leaders")) {
                                CustomDrawerItem(
                                    icon = Icons.Outlined.CalendarMonth,
                                    label = "Servant Scheduler",
                                    isSelected = currentRoute == ServantSchedulerRoute::class.qualifiedName,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate(ServantSchedulerRoute) {
                                            popUpTo(HomeRoute) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                            
                            CustomDrawerItem(
                                icon = Icons.Outlined.Schedule,
                                label = "Schedule",
                                isSelected = currentRoute == MyScheduleRoute::class.qualifiedName,
                                badgeCount = ongoingCount,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(MyScheduleRoute) {
                                        popUpTo(HomeRoute) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                            
                            if (com.familychurch.app.data.RoleManager.hasSubRole(authController.currentUser, "Leaders")) {
                                val servantRequestViewModel: ServantRequestViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                                val allRequests by servantRequestViewModel.requests.collectAsState()
                                val pendingRequestsCount = allRequests.count { it.status == "pending" }
                                
                                CustomDrawerItem(
                                    icon = Icons.Outlined.PersonAdd,
                                    label = "Servant Requests",
                                    isSelected = currentRoute == ServantRequestsRoute::class.qualifiedName,
                                    badgeCount = pendingRequestsCount,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate(ServantRequestsRoute) {
                                            popUpTo(HomeRoute) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }
                    } else if (hasAdminAccess && selectedTab == 1) {
                        // --- ADMIN TAB CONTENT ---
                        CustomDrawerItem(
                            icon = Icons.Outlined.Dashboard,
                            label = "Admin Dashboard",
                            isSelected = currentRoute == AdminDashboardRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(AdminDashboardRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.People,
                            label = "User Management",
                            isSelected = currentRoute == UserManagementRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(UserManagementRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.Church,
                            label = "Church Management",
                            isSelected = currentRoute == ChurchManagementRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(ChurchManagementRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.Settings,
                            label = "System Config",
                            isSelected = currentRoute == SystemConfigRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(SystemConfigRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.Flag,
                            label = "Content Moderation",
                            isSelected = currentRoute == ContentModerationRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(ContentModerationRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                        CustomDrawerItem(
                            icon = Icons.Outlined.CloudUpload,
                            label = "Image Migration",
                            isSelected = currentRoute == AdminMigrationRoute::class.qualifiedName,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(AdminMigrationRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // --- PROFILE CARD ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(32.dp)
                            )
                            .clickable {
                                scope.launch { drawerState.close() }
                                navController.navigate(AccountRoute) {
                                    popUpTo(HomeRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Only show profile image when online
                            if (isConnected) {
                                val imageUri = authController.currentUser?.profileImageUri
                                if (imageUri != null) {
                                    coil.compose.AsyncImage(
                                        model = imageUri,
                                        contentDescription = "Profile",
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            } else {
                                // Show generic icon when offline
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isConnected) {
                                        authController.currentUser?.name ?: "Guest User"
                                    } else {
                                        "Offline Mode"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isConnected) {
                                        authController.currentUser?.email ?: "Sign in to connect"
                                    } else {
                                        "No internet connection"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "v1.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }

                            Icon(
                                Icons.Default.MoreHoriz,
                                contentDescription = "Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                    
                    // --- LOGOUT BUTTON ---
                    if (authController.isLoggedIn) {
                        Spacer(Modifier.height(12.dp))
                        
                        Button(
                            onClick = { 
                                scope.launch { drawerState.close() }
                                authController.logout()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            enabled = !authController.isLoading
                        ) {
                            if (authController.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onError,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Logging out...")
                            } else {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, "Logout", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Logout")
                            }
                        }
                    }
                    
                    // --- CHECK FOR UPDATES ---
                    Spacer(Modifier.height(8.dp))
                    val updateChecker = remember { UpdateChecker(activity) }
                    var isCheckingUpdate by remember { mutableStateOf(false) }
                    var updateAvailable by remember { mutableStateOf(false) }
                    
                    OutlinedButton(
                        onClick = {
                            isCheckingUpdate = true
                            scope.launch {
                                updateAvailable = updateChecker.checkForUpdate()
                                isCheckingUpdate = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isCheckingUpdate
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Checking...")
                        } else {
                            Icon(Icons.Default.SystemUpdate, "Update", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Check for Updates")
                            if (updateAvailable) {
                                Spacer(Modifier.width(4.dp))
                                Badge {
                                    Text("1")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                when {
                    currentRoute == SongsRoute::class.qualifiedName -> {
                        SongsTopBar(
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onEditSongsClick = { navController.navigate(EditSongsRoute) },
                            onSetlistsClick = { navController.navigate(SetlistsRoute) }
                        )
                    }

                    currentRoute?.contains("SongDetailRoute") == true -> {
                        val songId =
                            navController.currentBackStackEntry?.arguments?.getString("songId")
                                ?: ""
                        val songsViewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        val songs by songsViewModel.songs.collectAsState()
                        val song = songs.find { it.id == songId }
                        var showInfoDialog by remember { mutableStateOf(false) }
                        
                        // Ensure songs are loaded when songId changes
                        LaunchedEffect(songId) {
                            songsViewModel.loadSongs()
                        }
                        
                        TopAppBar(
                            title = {
                                Text(
                                    song?.title ?: "Song Details",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.ArrowBack, "Back")
                                }
                            },
                            actions = {
                                if (song != null) {
                                    IconButton(onClick = { showInfoDialog = true }) {
                                        Icon(Icons.Default.Info, "Song Info")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        
                        if (showInfoDialog && song != null) {
                            AlertDialog(
                                onDismissRequest = { showInfoDialog = false },
                                title = { Text(song.title, fontWeight = FontWeight.Bold) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "by ${song.artist}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        )
                                        
                                        if (song.key.isNotEmpty() || song.tempo.isNotEmpty()) {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            
                                            if (song.key.isNotEmpty()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.MusicNote,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Key: ${song.key}")
                                                }
                                            }
                                            
                                            if (song.tempo.isNotEmpty()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Speed,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Tempo: ${song.tempo}")
                                                }
                                            }
                                        }
                                        
                                        if (song.category.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Category,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Category: ${song.category}")
                                            }
                                        }
                                        
                                        if (song.language.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Language,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Language: ${song.language}")
                                            }
                                        }
                                        
                                        if (song.dateAdded.isNotEmpty()) {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            Text(
                                                "Added: ${song.dateAdded}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showInfoDialog = false }) {
                                        Text("Close")
                                    }
                                }
                            )
                        }
                    }

                    currentRoute?.contains("PostDetailRoute") == true -> {
                        val postId = navController.currentBackStackEntry?.arguments?.getString("postId") ?: ""
                        val posts by sharedPostsViewModel.posts.collectAsState()
                        val post = posts.find { it.id == postId }
                        val currentUserId = authController.currentUser?.id ?: run {
                            val prefs = activity.getSharedPreferences("device_prefs", android.content.Context.MODE_PRIVATE)
                            prefs.getString("device_id", null) ?: "device_${java.util.UUID.randomUUID().toString().take(8)}"
                        }
                        val isSaved = post?.savedBy?.contains(currentUserId) ?: false
                        
                        TopAppBar(
                            title = {
                                Text(
                                    "Post Details",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.ArrowBack, "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {
                                    post?.let {
                                        val shareIntent = android.content.Intent().apply {
                                            action = android.content.Intent.ACTION_SEND
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_SUBJECT, "Check out this post from Family Church")
                                            putExtra(android.content.Intent.EXTRA_TEXT, 
                                                "${it.authorName} shared: ${android.text.Html.fromHtml(it.content, android.text.Html.FROM_HTML_MODE_COMPACT).toString().take(200)}...")
                                        }
                                        activity.startActivity(android.content.Intent.createChooser(shareIntent, "Share via"))
                                    }
                                }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share")
                                }
                                if (post != null) {
                                    IconButton(onClick = { sharedPostsViewModel.toggleSave(post.id) }) {
                                        Icon(
                                            if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Save",
                                            tint = if (isSaved) MaterialTheme.colorScheme.primary else LocalContentColor.current
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    currentRoute == NotificationsRoute::class.qualifiedName -> {
                        // Notifications screen has its own top bar
                    }
                    
                    currentRoute == DevotionalPlanDetailRoute::class.qualifiedName ||
                    currentRoute?.contains("DevotionalPlanDetailRoute") == true -> {
                        // DevotionalPlanDetailScreen has its own top bar - don't show MainActivity top bar
                    }
                    
                    currentRoute?.contains("UserProfileRoute") == true -> {
                        val userId = navController.currentBackStackEntry?.arguments?.getString("userId") ?: ""
                        var userName by remember { mutableStateOf<String?>(null) }
                        
                        LaunchedEffect(userId) {
                            try {
                                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                val userDoc = db.collection("users").document(userId).get().await()
                                userName = userDoc.getString("name")
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Error fetching user name: ${e.message}")
                            }
                        }
                        
                        TopAppBar(
                            title = { 
                                Text(
                                    userName?.let { "$it Profile" } ?: "Profile",
                                    fontWeight = FontWeight.Bold
                                ) 
                            },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.ArrowBack, "Back")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    
                    currentRoute == UserSearchRoute::class.qualifiedName -> {
                        TopAppBar(
                            title = { Text("Search", fontWeight = FontWeight.Bold) },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.ArrowBack, "Back")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    
                    currentRoute == CreatePostRoute::class.qualifiedName ||
                    currentRoute?.contains("CreatePostWithDraftRoute") == true -> {
                        // CreatePostScreen has its own custom top bar
                    }

                    currentRoute == MyPostsRoute::class.qualifiedName ||
                    currentRoute == SavedPostsRoute::class.qualifiedName ||
                    currentRoute == DraftsRoute::class.qualifiedName -> {
                        val title = when {
                            currentRoute == MyPostsRoute::class.qualifiedName -> "My Posts"
                            currentRoute == SavedPostsRoute::class.qualifiedName -> "Saved Posts"
                            currentRoute == DraftsRoute::class.qualifiedName -> "Drafts"
                            else -> "Posts"
                        }
                        
                        TopAppBar(
                            title = {
                                Text(
                                    title,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                Row {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, "Menu")
                                    }
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(Icons.Default.ArrowBack, "Back")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    // Admin screen top bars
                    currentRoute == AdminDashboardRoute::class.qualifiedName -> {
                        TopAppBar(
                            title = {
                                Text(
                                    "Admin Dashboard",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, "Menu")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    currentRoute == UserManagementRoute::class.qualifiedName ||
                    currentRoute == SystemConfigRoute::class.qualifiedName ||
                    currentRoute == ContentModerationRoute::class.qualifiedName ||
                    currentRoute == AdminMigrationRoute::class.qualifiedName ||
                    currentRoute == ChurchManagementRoute::class.qualifiedName ||
                    currentRoute == ContentManagementRoute::class.qualifiedName ||
                    currentRoute == DevotionalPlanRoute::class.qualifiedName ||
                    currentRoute == ServantSchedulerRoute::class.qualifiedName ||
                    currentRoute == CreateServantScheduleRoute::class.qualifiedName ||
                    currentRoute?.contains("EditServantScheduleRoute") == true ||
                    currentRoute == MyScheduleRoute::class.qualifiedName ||
                    currentRoute == ServantRequestsRoute::class.qualifiedName ||
                    currentRoute == AddSongRoute::class.qualifiedName ||
                    currentRoute == EditSongsRoute::class.qualifiedName ||
                    currentRoute?.contains("EditSongRoute") == true ||
                    currentRoute == SetlistsRoute::class.qualifiedName ||
                    currentRoute == AddSetlistRoute::class.qualifiedName ||
                    currentRoute?.contains("SetlistDetailRoute") == true ||
                    currentRoute?.contains("AddSongsToSetlistRoute") == true -> {
                        val title = when {
                            currentRoute == UserManagementRoute::class.qualifiedName -> "User Management"
                            currentRoute == SystemConfigRoute::class.qualifiedName -> "System Config"
                            currentRoute == ContentModerationRoute::class.qualifiedName -> "Content Moderation"
                            currentRoute == AdminMigrationRoute::class.qualifiedName -> "Image Migration"
                            currentRoute == ChurchManagementRoute::class.qualifiedName -> "Church Management"
                            currentRoute == ContentManagementRoute::class.qualifiedName -> "Content Management"
                            currentRoute == DevotionalPlanRoute::class.qualifiedName -> "Devotional Plan"
                            currentRoute == ServantSchedulerRoute::class.qualifiedName -> "Servant Scheduler"
                            currentRoute == CreateServantScheduleRoute::class.qualifiedName -> "Create Schedule"
                            currentRoute?.contains("EditServantScheduleRoute") == true -> "Edit Schedule"
                            currentRoute == MyScheduleRoute::class.qualifiedName -> "Schedule"
                            currentRoute == ServantRequestsRoute::class.qualifiedName -> "Servant Requests"
                            currentRoute == AddSongRoute::class.qualifiedName -> "Add New Song"
                            currentRoute == EditSongsRoute::class.qualifiedName -> "Edit Songs"
                            currentRoute?.contains("EditSongRoute") == true -> "Edit Song"
                            currentRoute == SetlistsRoute::class.qualifiedName -> "Setlists"
                            currentRoute == AddSetlistRoute::class.qualifiedName -> "Create Setlist"
                            currentRoute?.contains("SetlistDetailRoute") == true -> "Setlist"
                            currentRoute?.contains("AddSongsToSetlistRoute") == true -> "Add Songs"
                            else -> "Admin"
                        }
                        
                        TopAppBar(
                            title = {
                                Text(
                                    title,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                Row {
                                    if (currentRoute == ServantSchedulerRoute::class.qualifiedName || 
                                        currentRoute == MyScheduleRoute::class.qualifiedName ||
                                        currentRoute == CreateServantScheduleRoute::class.qualifiedName ||
                                        currentRoute == ServantRequestsRoute::class.qualifiedName ||
                                        currentRoute == ContentManagementRoute::class.qualifiedName ||
                                        currentRoute == DevotionalPlanRoute::class.qualifiedName) {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Default.Menu, "Menu")
                                        }
                                    }
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(Icons.Default.ArrowBack, "Back")
                                    }
                                }
                            },
                            actions = {
                                // Add create button only for Servant Scheduler
                                if (currentRoute == ServantSchedulerRoute::class.qualifiedName) {
                                    IconButton(onClick = { navController.navigate(CreateServantScheduleRoute) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Create Schedule")
                                    }
                                }
                                // Add create button for Setlists
                                if (currentRoute == SetlistsRoute::class.qualifiedName) {
                                    IconButton(onClick = { navController.navigate(AddSetlistRoute) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Create Setlist")
                                    }
                                }
                                // Add songs button for Setlist Detail
                                if (currentRoute?.contains("SetlistDetailRoute") == true) {
                                    val setlistId = navController.currentBackStackEntry?.arguments?.getString("setlistId") ?: ""
                                    IconButton(onClick = { navController.navigate(AddSongsToSetlistRoute(setlistId)) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add Songs")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    else -> {
                        CenterAlignedTopAppBar(
                            title = {
                                if (currentRoute == HomeRoute::class.qualifiedName) {
                                    // Home tabs in top bar - left aligned with underline style
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        val tabTitles = listOf("Today", "Faith Wall")

                                        tabTitles.forEachIndexed { index, title ->
                                            val isSelected = homeTabIndex == index
                                            var textWidth by remember { mutableStateOf(0.dp) }
                                            val density =
                                                androidx.compose.ui.platform.LocalDensity.current

                                            Column(
                                                modifier = Modifier
                                                    .clickable(
                                                        indication = null,
                                                        interactionSource = remember { MutableInteractionSource() }
                                                    ) { 
                                                        // Only change tab if not already on that tab
                                                        if (homeTabIndex != index) {
                                                            homeTabIndex = index
                                                        }
                                                    }
                                                    .padding(end = 24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected)
                                                        MaterialTheme.colorScheme.primary
                                                    else
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.onGloballyPositioned { coordinates ->
                                                        textWidth =
                                                            with(density) { coordinates.size.width.toDp() }
                                                    }
                                                )

                                                Spacer(Modifier.height(2.dp))

                                                // Animated underline indicator
                                                Box(
                                                    modifier = Modifier
                                                        .width(if (isSelected) textWidth else 0.dp)
                                                        .height(2.dp)
                                                        .background(
                                                            MaterialTheme.colorScheme.primary,
                                                            androidx.compose.foundation.shape.RoundedCornerShape(
                                                                1.dp
                                                            )
                                                        )
                                                        .animateContentSize(
                                                            animationSpec = tween(300)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val titleText = remember(currentRoute) {
                                        when (currentRoute) {
                                            DevotionalRoute::class.qualifiedName -> "Devotional"
                                            ChordsRoute::class.qualifiedName -> "Chords"
                                            YouTubeVideosRoute::class.qualifiedName -> "Videos"
                                            SettingsRoute::class.qualifiedName -> "Settings"
                                            AccountRoute::class.qualifiedName -> "Account"
                                            EditAccountRoute::class.qualifiedName -> "Edit Account"
                                            MyPostsRoute::class.qualifiedName -> "My Posts"
                                            else -> "Family Church"
                                        }
                                    }
                                    Text(
                                        titleText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            navigationIcon = {
                                if (currentRoute == EditAccountRoute::class.qualifiedName) {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(Icons.Default.ArrowBack, "Back")
                                    }
                                } else {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, "Menu")
                                    }
                                }
                            },
                            actions = {
                                if (currentRoute == HomeRoute::class.qualifiedName) {
                                    val authController =
                                        remember { AuthControllerSingleton.getInstance() }
                                    if (authController.isLoggedIn) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // Notification Bell Icon
                                            IconButton(onClick = {
                                                navController.navigate(
                                                    NotificationsRoute
                                                )
                                            }) {
                                                androidx.compose.foundation.layout.Box {
                                                    Icon(
                                                        Icons.Outlined.Notifications,
                                                        contentDescription = "Notifications",
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    // Notification badge
                                                    if (unreadCount > 0) {
                                                        Badge(
                                                            modifier = Modifier.align(Alignment.TopEnd)
                                                        ) {
                                                            Text(
                                                                if (unreadCount > 9) "9+" else unreadCount.toString(),
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Profile Picture - only show when online
                                            val isConnected = rememberNetworkState()
                                            if (isConnected) {
                                                IconButton(onClick = {
                                                    navController.navigate(
                                                        AccountRoute
                                                    )
                                                }) {
                                                    authController.currentUser?.profileImageUri?.let { uri ->
                                                        androidx.compose.foundation.layout.Box(
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            coil.compose.AsyncImage(
                                                                model = uri,
                                                                contentDescription = "Profile",
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .clip(androidx.compose.foundation.shape.CircleShape),
                                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                            )
                                                        }
                                                    } ?: Icon(Icons.Default.Person, "Account")
                                                }
                                            } else {
                                                // Show generic account icon when offline
                                                IconButton(onClick = {
                                                    navController.navigate(
                                                        AccountRoute
                                                    )
                                                }) {
                                                    Icon(Icons.Default.Person, "Account")
                                                }
                                            }
                                        }
                                    }
                                } else if (currentRoute == AccountRoute::class.qualifiedName) {
                                    // Burger Menu for Account screen - only when online and logged in
                                    val isConnected = rememberNetworkState()
                                    if (isConnected && authController.isLoggedIn) {
                                        val context = androidx.compose.ui.platform.LocalContext.current
                                        val draftManager = remember { com.familychurch.app.data.DraftManager(context) }
                                        var draftsCount by remember { mutableIntStateOf(0) }
                                        var savedCount by remember { mutableIntStateOf(0) }
                                        
                                        // Load drafts count
                                        LaunchedEffect(Unit) {
                                            draftsCount = draftManager.getDraftsCount()
                                        }
                                        
                                        // Load saved posts count from Firestore
                                        LaunchedEffect(authController.currentUser?.id) {
                                            authController.currentUser?.id?.let { userId ->
                                                try {
                                                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                    val postsSnapshot = db.collection("posts")
                                                        .whereArrayContains("savedBy", userId)
                                                        .get().await()
                                                    savedCount = postsSnapshot.size()
                                                } catch (e: Exception) {
                                                    android.util.Log.e("MainActivity", "Error loading saved count: ${e.message}")
                                                }
                                            }
                                        }
                                        
                                        // Saved button with counter
                                        IconButton(onClick = {
                                            navController.navigate(SavedPostsRoute)
                                        }) {
                                            androidx.compose.foundation.layout.Box {
                                                Icon(Icons.Outlined.BookmarkBorder, "Saved")
                                                if (savedCount > 0) {
                                                    Badge(
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Text(
                                                            if (savedCount > 9) "9+" else savedCount.toString(),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        
                                        var showMenu by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { showMenu = true }) {
                                                Icon(Icons.Default.MoreVert, "Menu")
                                            }
                                            DropdownMenu(
                                                expanded = showMenu,
                                                onDismissRequest = { showMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Edit Account") },
                                                    onClick = {
                                                        showMenu = false
                                                        navController.navigate(EditAccountRoute)
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Person, contentDescription = null)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { 
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text("Drafts")
                                                            if (draftsCount > 0) {
                                                                Spacer(Modifier.width(8.dp))
                                                                Badge {
                                                                    Text(
                                                                        draftsCount.toString(),
                                                                        style = MaterialTheme.typography.labelSmall
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        showMenu = false
                                                        navController.navigate(DraftsRoute)
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Drafts, contentDescription = null)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Settings") },
                                                    onClick = {
                                                        showMenu = false
                                                        navController.navigate(SettingsRoute)
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Settings, contentDescription = null)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            },
            bottomBar = {
                if (currentRoute != NotificationsRoute::class.qualifiedName &&
                    currentRoute != MyPostsRoute::class.qualifiedName &&
                    currentRoute != DraftsRoute::class.qualifiedName &&
                    currentRoute?.contains("SongDetailRoute") != true &&
                    currentRoute?.contains("Admin") != true
                ) {
                    AnimatedVisibility(
                        visible = isBottomBarVisible,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = tween(200)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(200)
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Show FAB only on Home (Faith Wall tab) and Account screens
                            val showFab = (currentRoute == HomeRoute::class.qualifiedName && homeTabIndex == 1) || 
                                         currentRoute == AccountRoute::class.qualifiedName
                            
                            NavigationBar(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                val navigationItems = remember {
                                    listOf(
                                        Triple(
                                            HomeRoute::class.qualifiedName,
                                            Icons.Filled.Home,
                                            Icons.Outlined.Home
                                        ) to "Home",
                                        Triple(
                                            DevotionalRoute::class.qualifiedName,
                                            Icons.Filled.MenuBook,
                                            Icons.Outlined.MenuBook
                                        ) to "Devotional",
                                        Triple(
                                            UserSearchRoute::class.qualifiedName,
                                            Icons.Filled.Search,
                                            Icons.Outlined.Search
                                        ) to "Search",
                                        Triple(
                                            AccountRoute::class.qualifiedName,
                                            Icons.Filled.Person,
                                            Icons.Outlined.Person
                                        ) to "Account"
                                    )
                                }

                                navigationItems.forEachIndexed { index, (iconTriple, label) ->
                                    val (route, filledIcon, outlinedIcon) = iconTriple
                                    val isSelected = currentRoute == route
                                    
                                    // Add spacer before middle item for FAB only when FAB is visible
                                    if (index == 2 && showFab) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                    
                                    NavigationBarItem(
                                        icon = {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    if (isSelected) filledIcon else outlinedIcon,
                                                    contentDescription = label,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        },
                                        label = null,
                                        selected = isSelected,
                                        onClick = {
                                            when (route) {
                                                HomeRoute::class.qualifiedName -> {
                                                    homeTabIndex = 0
                                                    navController.navigate(HomeRoute) {
                                                        launchSingleTop = true
                                                    }
                                                }

                                                DevotionalRoute::class.qualifiedName -> navController.navigate(
                                                    DevotionalRoute
                                                ) { launchSingleTop = true }

                                                UserSearchRoute::class.qualifiedName -> navController.navigate(
                                                    UserSearchRoute
                                                ) { launchSingleTop = true }

                                                AccountRoute::class.qualifiedName -> navController.navigate(
                                                    AccountRoute
                                                ) { launchSingleTop = true }
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = if (darkTheme) Color.White else Color.Black,
                                            selectedTextColor = if (darkTheme) Color.White else Color.Black,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = Color.Transparent
                                        )
                                    )
                                }
                            }
                            
                            AnimatedVisibility(
                                visible = showFab,
                                enter = fadeIn(animationSpec = tween(200)) + androidx.compose.animation.scaleIn(animationSpec = tween(200)),
                                exit = fadeOut(animationSpec = tween(200)) + androidx.compose.animation.scaleOut(animationSpec = tween(200)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-24).dp)
                            ) {
                                var isFabPressed by remember { mutableStateOf(false) }
                                val fabScale by animateFloatAsState(
                                    targetValue = if (isFabPressed) 0.88f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "fabScale"
                                )
                                
                                val fabRotation by animateFloatAsState(
                                    targetValue = if (isFabPressed) 45f else 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "fabRotation"
                                )
                                
                                FloatingActionButton(
                                    onClick = {
                                        if (authController.isLoggedIn) {
                                            // Navigate directly to create post without switching tabs
                                            navController.navigate(CreatePostRoute) {
                                                launchSingleTop = true
                                            }
                                        } else {
                                            // Show login dialog or navigate to account
                                            navController.navigate(AccountRoute) {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(64.dp)
                                        .graphicsLayer {
                                            scaleX = fabScale
                                            scaleY = fabScale
                                            rotationZ = fabRotation
                                        },
                                    containerColor = if (darkTheme) Color.White else Color.Black,
                                    contentColor = if (darkTheme) Color.Black else Color.White,
                                    shape = CircleShape,
                                    elevation = FloatingActionButtonDefaults.elevation(
                                        defaultElevation = 4.dp,
                                        pressedElevation = 6.dp
                                    ),
                                    interactionSource = remember { MutableInteractionSource() }
                                        .also { interactionSource ->
                                            LaunchedEffect(interactionSource) {
                                                interactionSource.interactions.collect { interaction ->
                                                    when (interaction) {
                                                        is androidx.compose.foundation.interaction.PressInteraction.Press -> {
                                                            isFabPressed = true
                                                        }
                                                        is androidx.compose.foundation.interaction.PressInteraction.Release,
                                                        is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                                                            isFabPressed = false
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Create Post",
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            // Don't apply padding for screens with their own Scaffold
            val shouldApplyPadding = currentRoute != NotificationsRoute::class.qualifiedName &&
                currentRoute != DevotionalPlanDetailRoute::class.qualifiedName &&
                currentRoute?.contains("DevotionalPlanDetailRoute") != true
            
            Box(modifier = if (shouldApplyPadding) Modifier.padding(padding) else Modifier) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(300)
                        )
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(300)
                        )
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300)
                        )
                    }
                ) {
                    composable<HomeRoute>() {
                        // Reset bottom bar visibility when entering HomeRoute OR when tab changes
                        LaunchedEffect(Unit) {
                            isBottomBarVisible = true
                        }
                        
                        // Reset bottom bar visibility when switching to Today tab (index 0)
                        LaunchedEffect(homeTabIndex) {
                            if (homeTabIndex == 0) {
                                isBottomBarVisible = true
                            }
                        }
                        
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeScreen(
                                onNavigateToCreatePost = { navController.navigate(CreatePostRoute) },
                                onNavigateToPostDetail = { postId, scrollToComments ->
                                    navController.navigate(
                                        PostDetailRoute(postId, scrollToComments)
                                    )
                                },
                                postsViewModel = sharedPostsViewModel,
                                selectedTabIndex = homeTabIndex,
                                onBottomBarVisibilityChange = { isVisible ->
                                    isBottomBarVisible = isVisible
                                },
                                onNavigateToUserProfile = { userId ->
                                    // If clicking own profile, navigate to Account screen
                                    if (userId == authController.currentUser?.id) {
                                        navController.navigate(AccountRoute) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(UserProfileRoute(userId))
                                    }
                                }
                            )

                            // Welcome notification - only shows after successful login
                            authController.successMessage?.let { message ->
                                if (message.contains("Welcome to Family Church")) {
                                    var alpha by remember { mutableFloatStateOf(0f) }

                                    LaunchedEffect(message) {
                                        // Fade in
                                        androidx.compose.animation.core.animate(
                                            initialValue = 0f,
                                            targetValue = 1f,
                                            animationSpec = androidx.compose.animation.core.tween(300)
                                        ) { value, _ -> alpha = value }

                                        // Stay visible
                                        kotlinx.coroutines.delay(2000)

                                        // Fade out
                                        androidx.compose.animation.core.animate(
                                            initialValue = 1f,
                                            targetValue = 0f,
                                            animationSpec = androidx.compose.animation.core.tween(300)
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
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                                16.dp
                                            ),
                                            color = Color.Black.copy(alpha = 0.9f),
                                            shadowElevation = 0.dp
                                        ) {
                                            Text(
                                                text = message,
                                                modifier = Modifier.padding(
                                                    horizontal = 24.dp,
                                                    vertical = 16.dp
                                                ),
                                                color = Color.White,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    composable<DevotionalRoute>() {
                        LaunchedEffect(Unit) {
                            isBottomBarVisible = true
                        }
                        DevotionalScreen(
                            onPlanClick = { planId ->
                                navController.navigate(DevotionalPlanDetailRoute(planId))
                            }
                        )
                    }
                    composable<SongsRoute>() {
                        // Reset bottom bar visibility when navigating away from HomeRoute
                        LaunchedEffect(Unit) {
                            isBottomBarVisible = true
                        }
                        
                        SongsScreen(
                            onSongClick = { songId ->
                                navController.navigate(SongDetailRoute(songId))
                            },
                            onNavigateToAddSong = {
                                navController.navigate(AddSongRoute)
                            },
                            viewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        )
                    }
                    composable<SongDetailRoute>() { backStackEntry ->
                        val songId = backStackEntry.arguments?.getString("songId") ?: ""
                        val setlistId = backStackEntry.arguments?.getString("setlistId")
                        val songsViewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        val setlistViewModel: SetlistViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        
                        LaunchedEffect(Unit) {
                            if (navController.currentBackStackEntry?.savedStateHandle?.get<Float>("textSizeMultiplier") == null) {
                                navController.currentBackStackEntry?.savedStateHandle?.set("textSizeMultiplier", 1f)
                            }
                        }
                        
                        val textSizeMultiplier = navController.currentBackStackEntry?.savedStateHandle
                            ?.getStateFlow("textSizeMultiplier", 1f)?.collectAsState()?.value ?: 1f
                        
                        SongDetailScreen(
                            songId = songId,
                            setlistId = setlistId,
                            onBackClick = { navController.popBackStack() },
                            onNavigateToSong = { newSongId ->
                                // Use replace instead of navigate to prevent flickering
                                navController.navigate(SongDetailRoute(newSongId, setlistId)) {
                                    popUpTo(SongDetailRoute(songId, setlistId)) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            },
                            viewModel = songsViewModel,
                            setlistViewModel = setlistViewModel,
                            textSizeMultiplier = textSizeMultiplier,
                            onTextSizeChange = { newSize ->
                                navController.currentBackStackEntry?.savedStateHandle?.set("textSizeMultiplier", newSize)
                            }
                        )
                    }
                    composable<AddSongRoute>() {
                        val songsViewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        AddSongScreen(
                            onNavigateBack = { 
                                navController.navigate(SongsRoute) {
                                    popUpTo(SongsRoute) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onSongAdded = { newSong ->
                                // Song is already saved by ViewModel, just navigate back
                            },
                            viewModel = songsViewModel
                        )
                    }
                    composable<EditSongsRoute>() {
                        EditSongsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onSongEdit = { songId ->
                                navController.navigate(EditSongRoute(songId))
                            }
                        )
                    }
                    composable<EditSongRoute>() { backStackEntry ->
                        val songId = backStackEntry.arguments?.getString("songId") ?: ""
                        val songsViewModel: SongsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        EditSongScreen(
                            songId = songId,
                            onNavigateBack = { navController.popBackStack() },
                            viewModel = songsViewModel
                        )
                    }
                    composable<SetlistsRoute>() {
                        SetlistsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onSetlistClick = { setlistId ->
                                navController.navigate(SetlistDetailRoute(setlistId))
                            },
                            onAddSetlist = {
                                navController.navigate(AddSetlistRoute)
                            }
                        )
                    }
                    composable<AddSetlistRoute>() {
                        AddSetlistScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable<SetlistDetailRoute>() { backStackEntry ->
                        val setlistId = backStackEntry.arguments?.getString("setlistId") ?: ""
                        SetlistDetailScreen(
                            setlistId = setlistId,
                            onNavigateBack = { navController.popBackStack() },
                            onAddSongs = {
                                navController.navigate(AddSongsToSetlistRoute(setlistId))
                            },
                            navController = navController
                        )
                    }
                    composable<AddSongsToSetlistRoute>() { backStackEntry ->
                        val setlistId = backStackEntry.arguments?.getString("setlistId") ?: ""
                        AddSongsToSetlistScreen(
                            setlistId = setlistId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable<EditSongsRoute>() {
                        EditSongsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onSongEdit = { songId ->
                                navController.navigate(EditSongRoute(songId))
                            }
                        )
                    }
                    composable<ChordsRoute>() {
                        // Reset bottom bar visibility when navigating away from HomeRoute
                        LaunchedEffect(Unit) {
                            isBottomBarVisible = true
                        }
                        
                        ChordsScreen()
                    }
                    composable<YouTubeVideosRoute>() { YouTubeVideosScreen() }
                    composable<SettingsRoute>() { SettingsScreen(themeManager) }
                    composable<AccountRoute>() {
                        // Reset bottom bar visibility when navigating away from HomeRoute
                        LaunchedEffect(Unit) {
                            isBottomBarVisible = true
                        }
                        
                        AccountScreen(navController)
                    }
                    composable<EditAccountRoute>() { EditAccountScreen(navController) }
                    composable<CreatePostRoute>() {
                        CreatePostScreen(
                            onNavigateBack = { navController.popBackStack() },
                            postsViewModel = sharedPostsViewModel,
                            onOpenDrawer = { scope.launch { drawerState.open() } }
                        )
                    }
                    
                    composable<CreatePostWithDraftRoute>() { backStackEntry ->
                        val draftId = backStackEntry.arguments?.getString("draftId") ?: ""
                        CreatePostScreen(
                            onNavigateBack = { navController.popBackStack() },
                            postsViewModel = sharedPostsViewModel,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            draftId = draftId
                        )
                    }
                    composable<PostDetailRoute>() { backStackEntry ->
                        val postId = backStackEntry.arguments?.getString("postId") ?: ""
                        val scrollToComments = backStackEntry.arguments?.getBoolean("scrollToComments") ?: false
                        PostDetailScreen(
                            postId = postId,
                            onBackClick = { navController.popBackStack() },
                            postsViewModel = sharedPostsViewModel,
                            scrollToComments = scrollToComments
                        )
                    }
                    composable<NotificationsRoute>() {
                        NotificationsScreen(
                            onBackClick = { navController.popBackStack() },
                            onNotificationClick = { postId ->
                                postId?.let { navController.navigate(PostDetailRoute(it)) }
                            },
                            onScheduleNotificationClick = { scheduleId ->
                                navController.navigate(ServantSchedulerWithIdRoute(scheduleId))
                            },
                            onMenuClick = { scope.launch { drawerState.open() } },
                            viewModel = notificationsViewModel
                        )
                    }
                    composable<MyPostsRoute>() {
                        MyPostsScreen(
                            onBackClick = { navController.popBackStack() },
                            onNavigateToPostDetail = { postId ->
                                navController.navigate(
                                    PostDetailRoute(postId)
                                )
                            },
                            onMenuClick = { /* Handled by MainActivity */ },
                            postsViewModel = sharedPostsViewModel,
                            initialTab = 0
                        )
                    }
                    
                    composable<SavedPostsRoute>() {
                        MyPostsScreen(
                            onBackClick = { navController.popBackStack() },
                            onNavigateToPostDetail = { postId ->
                                navController.navigate(
                                    PostDetailRoute(postId)
                                )
                            },
                            onMenuClick = { /* Handled by MainActivity */ },
                            postsViewModel = sharedPostsViewModel,
                            initialTab = 1
                        )
                    }
                    
                    composable<DraftsRoute>() {
                        DraftsScreen(
                            onBackClick = { navController.popBackStack() },
                            onDraftClick = { draftId ->
                                navController.navigate(CreatePostWithDraftRoute(draftId))
                            },
                            onMenuClick = { scope.launch { drawerState.open() } }
                        )
                    }
                    
                    // Admin routes - only accessible by superusers
                    composable<AdminDashboardRoute>() {
                        AdminDashboardScreen(
                            onNavigateToUserManagement = {
                                navController.navigate(UserManagementRoute)
                            },
                            onNavigateToSystemConfig = {
                                navController.navigate(SystemConfigRoute)
                            },
                            onNavigateToContentModeration = {
                                navController.navigate(ContentModerationRoute)
                            },
                            viewModel = adminViewModel
                        )
                    }
                    
                    composable<UserManagementRoute>() {
                        UserManagementScreen(viewModel = adminViewModel)
                    }
                    
                    composable<SystemConfigRoute>() {
                        SystemConfigScreen()
                    }
                    
                    composable<ContentModerationRoute>() {
                        ContentModerationScreen(viewModel = adminViewModel)
                    }
                    
                    composable<ChurchManagementRoute>() {
                        com.familychurch.app.ui.admin.ChurchManagementScreen()
                    }
                    
                    composable<ContentManagementRoute>() {
                        com.familychurch.app.ui.moderator.ContentManagementScreen()
                    }
                    
                    composable<DevotionalPlanRoute>() {
                        DevotionalPlanScreen(authController = authController)
                    }
                    
                    composable<DevotionalPlanDetailRoute>() { backStackEntry ->
                        val planId = backStackEntry.arguments?.getString("planId") ?: ""
                        DevotionalPlanDetailScreen(
                            planId = planId,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    
                    composable<AdminMigrationRoute>() {
                        AdminMigrationScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    
                    composable<ServantSchedulerRoute>() {
                        ServantSchedulerScreen(
                            authController = authController,
                            showCreateDialog = false,
                            onCreateDialogDismiss = {},
                            scheduleIdToShow = null,
                            navController = navController
                        )
                    }
                    
                    composable<ServantSchedulerWithIdRoute>() { backStackEntry ->
                        val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
                        ServantSchedulerScreen(
                            authController = authController,
                            showCreateDialog = false,
                            onCreateDialogDismiss = {},
                            scheduleIdToShow = scheduleId,
                            navController = navController
                        )
                    }
                    
                    composable<CreateServantScheduleRoute>() {
                        CreateServantScheduleScreen(
                            onNavigateBack = { navController.popBackStack() },
                            authController = authController,
                            addClickTrigger = addAssignmentTrigger
                        )
                    }
                    
                    composable<EditServantScheduleRoute>() { backStackEntry ->
                        val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
                        EditServantScheduleScreen(
                            scheduleId = scheduleId,
                            onNavigateBack = { navController.popBackStack() },
                            authController = authController
                        )
                    }
                    
                    composable<MyScheduleRoute>() {
                        val servantRequestViewModel: ServantRequestViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        MyScheduleScreen(
                            authController = authController,
                            servantRequestViewModel = servantRequestViewModel
                        )
                    }
                    
                    composable<ServantRequestsRoute>() {
                        ServantRequestsScreen(
                            authController = authController
                        )
                    }
                    
                    composable<UserProfileRoute>() { backStackEntry ->
                        val userId = backStackEntry.arguments?.getString("userId") ?: ""
                        UserProfileScreen(
                            userId = userId,
                            onBackClick = { navController.popBackStack() },
                            onNavigateToPostDetail = { postId, scrollToComments ->
                                navController.navigate(PostDetailRoute(postId, scrollToComments))
                            },
                            postsViewModel = sharedPostsViewModel
                        )
                    }
                    
                    composable<UserSearchRoute>() {
                        UserSearchScreen(
                            onBackClick = { navController.popBackStack() },
                            onUserClick = { userId ->
                                if (userId == "account") {
                                    navController.navigate(AccountRoute) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(UserProfileRoute(userId))
                                }
                            },
                            onPostClick = { postId ->
                                navController.navigate(PostDetailRoute(postId, false))
                            }
                        )
                    }
                }
                
                // Global Auth Loading Overlay
                if (authController.isLoading) {
                    // Simple logic: if currently logged in and loading, it's logout. Otherwise, it's login.
                    val isLoggingOut = authController.isLoggedIn
                    
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable(enabled = false) { },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.padding(24.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.9f),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    text = if (isLoggingOut) "Logging out..." else "Logging in...",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

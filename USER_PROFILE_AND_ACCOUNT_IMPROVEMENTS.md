# User Profile and Account Screen Improvements

## Issues Fixed

### 1. User Profile Cover Image Not Loading Properly
**Problem**: Cover images in UserProfileScreen required scrolling down to load and display at full size.

**Root Cause**: AsyncImage was not configured to load the full size image immediately.

**Solution**: Added `size(coil.size.Size.ORIGINAL)` to the ImageRequest builder to force immediate full-size loading.

**Files Modified**:
- `UserProfileScreen.kt` - Updated cover image AsyncImage configuration

### 2. Search Users - Own Profile Navigation
**Problem**: When searching for yourself and clicking your profile, it would navigate to UserProfileScreen instead of AccountScreen.

**Root Cause**: No check to detect if the clicked user is the current logged-in user.

**Solution**: 
- Added check in UserSearchScreen to detect current user ID
- Returns special "account" string when clicking own profile
- MainActivity handles "account" case and navigates to AccountRoute

**Files Modified**:
- `UserSearchScreen.kt` - Added current user check and special handling
- `MainActivity.kt` - Added "account" case handling in navigation

### 3. Account Screen Shows All Posts Directly
**Problem**: Had to click "My Posts" button to see your own posts.

**Root Cause**: AccountScreen only showed menu items, not actual content.

**Solution**:
- Removed ProfileMenu component
- Added direct post loading in LoggedInAccount
- Shows "My Posts (count)" header
- Displays all user posts inline using SocialMediaPost component
- Shows loading indicator while fetching
- Shows empty state if no posts

**Files Modified**:
- `AccountController.kt` - Removed ProfileMenu, added post loading and display

### 4. Drafts Moved to 3-Dot Menu with Counter
**Problem**: Drafts button was always visible in profile menu, taking up space.

**Root Cause**: Drafts was a separate menu item in ProfileMenu.

**Solution**:
- Moved Drafts to 3-dot menu in top bar
- Added counter badge showing number of drafts
- Counter only shows when drafts > 0
- Removed old ProfileMenu component

**Files Modified**:
- `MainActivity.kt` - Added Drafts to dropdown menu with counter
- `AccountController.kt` - Removed ProfileMenu component

### 5. Saved Button with Counter in Top Bar
**Problem**: No quick access to saved posts from Account screen.

**Root Cause**: Saved posts were only accessible through My Posts screen.

**Solution**:
- Added Saved button (bookmark icon) in Account screen top bar
- Shows counter badge with number of saved posts
- Counter only shows when savedCount > 0
- Navigates to MyPostsRoute when clicked

**Files Modified**:
- `MainActivity.kt` - Added Saved button with counter in Account screen actions

## Technical Details

### Cover Image Loading Fix
```kotlin
AsyncImage(
    model = coil.request.ImageRequest.Builder(context)
        .data(coverUri)
        .crossfade(true)
        .size(coil.size.Size.ORIGINAL)  // Force full size load
        .build(),
    // ...
)
```

### Own Profile Detection
```kotlin
// In UserSearchScreen
val currentUserId = authController.currentUser?.id

onClick = { 
    if (user.id == currentUserId) {
        onUserClick("account")  // Special case
    } else {
        onUserClick(user.id)
    }
}

// In MainActivity
onUserClick = { userId ->
    if (userId == "account") {
        navController.navigate(AccountRoute)
    } else {
        navController.navigate(UserProfileRoute(userId))
    }
}
```

### Direct Post Display
```kotlin
// Load posts
LaunchedEffect(currentUser?.id) {
    val postsSnapshot = db.collection("posts")
        .whereEqualTo("authorId", userId)
        .orderBy("timestamp", Query.Direction.DESCENDING)
        .get().await()
    
    userPosts = postsSnapshot.documents.mapNotNull { /* parse */ }
}

// Display posts
items(userPosts.size) { index ->
    SocialMediaPost(post = userPosts[index], /* ... */)
}
```

### Drafts Counter in Menu
```kotlin
val draftManager = remember { DraftManager(context) }
var draftsCount by remember { mutableIntStateOf(0) }

LaunchedEffect(Unit) {
    draftsCount = draftManager.getDraftsCount()
}

DropdownMenuItem(
    text = { 
        Row {
            Text("Drafts")
            if (draftsCount > 0) {
                Badge { Text(draftsCount.toString()) }
            }
        }
    },
    // ...
)
```

### Saved Counter
```kotlin
val posts by sharedPostsViewModel.posts.collectAsState()
val savedCount = posts.count { 
    it.savedBy.contains(authController.currentUser?.id ?: "") 
}

IconButton(onClick = { navController.navigate(MyPostsRoute) }) {
    Box {
        Icon(Icons.Outlined.BookmarkBorder, "Saved")
        if (savedCount > 0) {
            Badge {
                Text(if (savedCount > 9) "9+" else savedCount.toString())
            }
        }
    }
}
```

## UI Changes Summary

### Account Screen Top Bar (when online)
- **Before**: Only 3-dot menu with Edit Account, My Songs, Settings
- **After**: Saved button (with counter) + 3-dot menu with Edit Account, Drafts (with counter), Settings

### Account Screen Content
- **Before**: Profile header + Menu card with "My Posts" and "Drafts" buttons
- **After**: Profile header + "My Posts (count)" + All posts displayed inline

### User Search
- **Before**: Clicking own profile → UserProfileScreen
- **After**: Clicking own profile → AccountScreen

### User Profile Screen
- **Before**: Cover image loads slowly, needs scroll to show full size
- **After**: Cover image loads immediately at full size

## Testing Recommendations

1. **Cover Image**: Open any user profile → cover should load immediately at full size
2. **Own Profile Search**: Search for yourself → click result → should go to Account screen
3. **Account Posts**: Open Account screen → should see all your posts without clicking anything
4. **Drafts Counter**: Create a draft → open Account → 3-dot menu should show "Drafts (1)"
5. **Saved Counter**: Save a post → open Account → should see bookmark icon with counter badge

## Related Files
- `UserProfileScreen.kt` - Cover image loading fix
- `UserSearchScreen.kt` - Own profile detection
- `AccountController.kt` - Direct post display, removed ProfileMenu
- `MainActivity.kt` - Navigation handling, top bar actions

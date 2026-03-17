# Account Screen Posts and Saved Button Fixes

## Issues Fixed

### 1. Account Screen Not Showing Posts
**Problem**: Posts weren't displaying in Account screen even though profile stats showed correct count.

**Root Cause**: Missing import for LazyColumn `items()` function.

**Solution**: 
- Added `import androidx.compose.foundation.lazy.items`
- Fixed `items()` syntax from `items(userPosts.size)` to `items(userPosts)`
- Added detailed logging to debug post loading

**Files Modified**:
- `AccountController.kt` - Added import and fixed items() syntax, added logging

### 2. Saved Button Counter Issue
**Problem**: Saved counter showed correct count initially, but after clicking the Saved button and returning, the counter reset to 0.

**Root Cause**: Counter was reading from cached `postsViewModel.posts` which only contained posts from current view (Faith Wall), not all saved posts from Firestore.

**Solution**: 
- Changed to load saved count directly from Firestore using `whereArrayContains("savedBy", userId)`
- Counter now always shows accurate count regardless of which posts are cached

**Files Modified**:
- `MainActivity.kt` - Changed saved counter to query Firestore directly

### 3. Saved Button Navigation
**Problem**: Saved button navigated to MyPostsRoute which showed "My Posts" tab by default, requiring user to switch to "Saved" tab.

**Solution**:
- Added `SavedPostsRoute` to navigate directly to Saved tab
- Added `initialTab` parameter to `MyPostsScreen` (0 = My Posts, 1 = Saved)
- Saved button now opens directly to Saved tab

**Files Modified**:
- `Screens.kt` - Added `SavedPostsRoute`
- `MyPostsScreen.kt` - Added `initialTab` parameter
- `MainActivity.kt` - Added `SavedPostsRoute` composable, updated Saved button navigation

## Technical Details

### Fixed LazyColumn Items
```kotlin
// Before (WRONG)
items(userPosts.size) { index ->
    val post = userPosts[index]
    SocialMediaPost(post = post, ...)
}

// After (CORRECT)
items(userPosts) { post ->
    SocialMediaPost(post = post, ...)
}
```

### Saved Counter from Firestore
```kotlin
// Before (WRONG - only cached posts)
val posts by sharedPostsViewModel.posts.collectAsState()
val savedCount = posts.count { it.savedBy.contains(userId) }

// After (CORRECT - all saved posts)
var savedCount by remember { mutableIntStateOf(0) }

LaunchedEffect(authController.currentUser?.id) {
    authController.currentUser?.id?.let { userId ->
        val db = FirebaseFirestore.getInstance()
        val postsSnapshot = db.collection("posts")
            .whereArrayContains("savedBy", userId)
            .get().await()
        savedCount = postsSnapshot.size()
    }
}
```

### Direct Saved Tab Navigation
```kotlin
// Screens.kt
@Serializable object SavedPostsRoute

// MyPostsScreen.kt
fun MyPostsScreen(
    initialTab: Int = 0  // 0 = My Posts, 1 = Saved
) {
    var showSavedPosts by remember { mutableStateOf(initialTab == 1) }
    // ...
}

// MainActivity.kt
composable<SavedPostsRoute>() {
    MyPostsScreen(
        initialTab = 1,  // Open to Saved tab
        // ...
    )
}
```

### Logging Added
```kotlin
LaunchedEffect(currentUser?.id) {
    currentUser?.id?.let { userId ->
        android.util.Log.d("AccountController", "Loading posts for user: $userId")
        // ... load posts
        android.util.Log.d("AccountController", "Posts snapshot size: ${postsSnapshot.size()}")
        android.util.Log.d("AccountController", "Loaded ${userPosts.size} active posts")
    }
}
```

## Testing Steps

1. **Account Screen Posts**:
   - Open Account screen
   - Check logcat for: "Loading posts for user: [userId]"
   - Check logcat for: "Loaded X active posts"
   - Verify posts display below profile header

2. **Saved Counter**:
   - Save a post from Faith Wall
   - Go to Account screen
   - Verify Saved button shows counter (e.g., "1")
   - Click Saved button
   - Go back to Account
   - Verify counter still shows correct count

3. **Saved Button Navigation**:
   - Click Saved button in Account screen top bar
   - Should open directly to "Saved" tab (not "My Posts" tab)
   - Should show "Saved Posts" in top bar title

## Files Modified
- `AccountController.kt` - Fixed items() import and syntax, added logging
- `MainActivity.kt` - Fixed saved counter, added SavedPostsRoute, updated navigation
- `Screens.kt` - Added SavedPostsRoute
- `MyPostsScreen.kt` - Added initialTab parameter

## Related Issues
- Account screen posts loading
- Saved counter accuracy
- Direct navigation to Saved tab

# Bottom Navigation and Offline Creation Fixes

## Issues Fixed

### 1. Bottom Navigation Not Showing After Scrolling
**Problem**: When scrolling down in Faith Wall tab (which hides the bottom nav), then quickly navigating to another screen (e.g., Today tab), the bottom navigation bar would remain hidden and not reappear.

**Root Cause**: The bottom bar visibility state was controlled by scroll events in Faith Wall, but when navigating away, the visibility state wasn't being reset.

**Solution**: Added `LaunchedEffect(Unit)` to reset `isBottomBarVisible = true` when entering any bottom navigation destination:
- `HomeRoute` (Today/Faith Wall)
- `SongsRoute`
- `ChordsRoute`
- `AccountRoute`

**Files Modified**:
- `MainActivity.kt` - Added visibility reset in composable routes

### 2. Offline Schedule Creation
**Problem**: Users could still create and edit servant schedules even when offline (WiFi turned off), which would fail silently or cause errors since Firebase operations require internet connection.

**Root Cause**: No network connectivity check before allowing schedule creation/editing operations.

**Solution**: Added network connectivity checks using `rememberNetworkState()` to both create and edit schedule screens. When offline, displays a clear error message with:
- WiFi off icon
- "No Internet Connection" message
- Explanation that internet is required
- "Go Back" button to return

**Files Modified**:
- `CreateServantScheduleScreen.kt` - Added offline check with error UI
- `EditServantScheduleScreen.kt` - Added offline check with error UI

## Technical Details

### Bottom Nav Visibility Reset
```kotlin
composable<HomeRoute>() {
    // Reset bottom bar visibility when entering HomeRoute
    LaunchedEffect(Unit) {
        isBottomBarVisible = true
    }
    // ... rest of composable
}
```

This ensures that whenever a user navigates to a bottom nav destination, the bottom bar is always shown, regardless of previous scroll state.

### Offline Detection
```kotlin
val isConnected = rememberNetworkState()

if (!isConnected) {
    // Show offline error UI
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(/* error card with WiFi off icon and message */)
    }
    return
}
```

This prevents the entire screen from rendering when offline, showing only the error message.

## Testing Recommendations

### Bottom Nav Fix
1. Open app and go to Faith Wall tab
2. Scroll down until bottom nav hides
3. Quickly tap on "Today" or any other bottom nav item
4. ✅ Bottom nav should immediately reappear

### Offline Schedule Creation Fix
1. Connect to WiFi
2. Navigate to Servant Scheduler → Create Schedule
3. Turn off WiFi
4. ✅ Should see "No Internet Connection" error screen
5. Tap "Go Back" to return
6. Try editing an existing schedule while offline
7. ✅ Should see same error screen

## Future Improvements

Consider applying similar network checks to:
- `CreatePostScreen` - Prevent post creation when offline
- `ServantRequestsScreen` - Prevent request actions when offline
- Any other screens that perform Firebase operations

## Related Files
- `MainActivity.kt` - Navigation and bottom bar visibility
- `CreateServantScheduleScreen.kt` - Schedule creation with offline check
- `EditServantScheduleScreen.kt` - Schedule editing with offline check
- `NetworkUtils.kt` - Network state monitoring (if exists)

# User Profile & Search Features

## Overview
Added comprehensive user profile viewing and search functionality to the Family Church app.

## New Features

### 1. User Profile Viewing
- **Click on Profile Pictures**: Users can now click on any profile picture in the Faith Wall to view that user's profile
- **Click on User Names**: User names are also clickable and navigate to their profile
- **Profile Display**: Shows user's cover photo, profile picture, bio, life verse, and statistics
- **User Posts**: Displays all posts created by the user
- **Statistics**: Shows post count, total likes received, and achievements

### 2. User Search
- **Search Icon**: Added search icon beside the notification bell in the top navbar (only visible on Faith Wall tab)
- **Real-time Search**: Search users by full name or email as you type
- **Minimum 2 Characters**: Search activates after typing at least 2 characters
- **Search Results**: Displays matching users with their profile pictures and usernames
- **Click to View**: Tap any search result to view that user's full profile

## Files Created

### 1. UserProfileScreen.kt
- `UserProfileScreen`: Main composable for displaying user profiles
- `UserProfileHeader`: Header component with cover photo, profile picture, and stats
- Fetches user data and posts from Firebase Firestore
- Displays user statistics (posts, likes, achievements)
- Shows all posts created by the user

### 2. UserSearchScreen.kt
- `UserSearchScreen`: Main search interface
- `UserSearchItem`: Individual search result item
- Real-time search with debouncing
- Searches through Firebase users collection
- Filters by name and email (case-insensitive)

## Files Modified

### 1. Screens.kt
- Added `UserProfileRoute(userId: String)` - Route for viewing user profiles
- Added `UserSearchRoute` - Route for user search screen

### 2. HomeScreenComponents.kt
- Updated `HomeScreen` to accept `onNavigateToUserProfile` callback
- Updated `WallOfFaithTab` to accept `onUserClick` callback
- Updated `SocialMediaPost` to accept `onUserClick` callback
- Made author info (profile picture and name) clickable
- Passes user ID when profile picture or name is clicked

### 3. MainActivity.kt
- Added search icon beside notification bell (only shows on Faith Wall tab)
- Added navigation handling for `UserProfileRoute`
- Added navigation handling for `UserSearchRoute`
- Connected HomeScreen with user profile navigation
- Search icon navigates to UserSearchScreen
- User search results navigate to UserProfileScreen

## User Flow

### Viewing a User Profile
1. User is on Faith Wall tab
2. User clicks on any profile picture or name in a post
3. App navigates to UserProfileScreen showing:
   - User's cover photo and profile picture
   - User's name, username, and bio
   - Statistics (posts, likes, achievements)
   - All posts created by that user
4. User can click on any post to view details
5. User can click back to return to Faith Wall

### Searching for Users
1. User is on Faith Wall tab
2. User clicks the search icon (beside notification bell)
3. App navigates to UserSearchScreen
4. User types in search box (minimum 2 characters)
5. Search results appear in real-time
6. User clicks on a search result
7. App navigates to that user's profile

## Technical Details

### Firebase Integration
- Fetches user data from `users` collection
- Fetches user posts from `posts` collection filtered by `authorId`
- Uses Firestore queries with proper error handling
- Implements async/await pattern with coroutines

### Navigation
- Uses type-safe navigation with serializable routes
- Passes userId as route parameter
- Maintains navigation stack for proper back navigation

### UI/UX
- Consistent design with existing app theme
- Loading states with CircularProgressIndicator
- Empty states for no posts/no results
- Clickable profile pictures and names with visual feedback
- Search icon only visible on Faith Wall tab for better UX

### Performance
- Efficient Firestore queries
- Lazy loading of posts
- Debounced search (minimum 2 characters)
- Optimized recomposition with remember and keys

## Future Enhancements
- Add follow/unfollow functionality
- Add user statistics caching
- Implement pagination for user posts
- Add filters to search (by role, sub-role, etc.)
- Add recent searches
- Add user profile editing from profile view
- Add share profile functionality

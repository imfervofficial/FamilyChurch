# Admin Image Migration Tool - Usage Instructions

## Overview
A one-time migration tool has been created to sync all users' profile images from Cloudinary to Firestore.

## Files Created
1. **AdminMigrationHelper.kt** - Contains the migration logic
2. **AdminMigrationScreen.kt** - UI screen for running the migration
3. **ADMIN_MIGRATION_INSTRUCTIONS.md** - This file

## How to Add the Migration Screen to Navigation

### Step 1: Define the Route
Add this route definition where other routes are defined (likely in a Routes.kt file or at the top of MainActivity.kt):

```kotlin
@Serializable
object AdminMigrationRoute
```

### Step 2: Add Navigation Composable
In MainActivity.kt, inside the `NavHost` block, add this composable after the other admin routes:

```kotlin
composable<AdminMigrationRoute>() {
    AdminMigrationScreen(
        onBackClick = { navController.popBackStack() }
    )
}
```

### Step 3: Add Top Bar Handler
In the top bar section of MainActivity.kt, add this condition:

```kotlin
currentRoute == AdminMigrationRoute::class.qualifiedName -> {
    TopAppBar(
        title = { Text("Image Migration", fontWeight = FontWeight.Bold) },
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
```

## How to Use the Migration Tool

### Prerequisites
- You must be logged in as an **ADMIN** or **SUPERUSER**
- You must have internet connection
- The migration screen is already added to the admin drawer menu

### Steps to Run Migration

1. **Open the app** and log in as admin
2. **Open the drawer menu** (hamburger icon)
3. **Switch to ADMIN tab** in the drawer
4. **Click "Image Migration"**
5. **Read the warning** - this is a one-time operation
6. **Click "Run Migration"** button
7. **Confirm** in the dialog
8. **Wait** for the migration to complete
9. **Review the results** showing:
   - Total users checked
   - Users updated
   - Users failed (if any)

### What the Migration Does

The migration tool will:
1. Query all users from Firestore
2. Check each user for missing `profileImageUri` or `coverImageUri`
3. Construct Cloudinary URLs based on user ID
4. Update Firestore with the constructed URLs
5. Show a summary of results

### Important Notes

- **One-time operation**: You only need to run this once
- **Safe to run multiple times**: Running it again won't cause issues
- **Assumes Cloudinary URLs**: The tool constructs URLs assuming images exist on Cloudinary
- **Fallback handling**: If an image doesn't exist on Cloudinary, the app will show a fallback avatar (initials)
- **No validation**: The tool doesn't check if images actually exist on Cloudinary (for performance)

### Expected Results

After running the migration:
- Users with uploaded images will have their Cloudinary URLs in Firestore
- Profile images will display correctly in search results
- Profile images will display correctly on user profile pages
- Users without uploaded images will continue to show fallback avatars

### Troubleshooting

**If migration fails:**
- Check internet connection
- Check Firestore permissions
- Check the logcat for error messages (filter by "AdminMigration")

**If some users still don't show images:**
- They may not have actually uploaded images to Cloudinary
- The Cloudinary URL might be incorrect
- They need to re-upload their profile image

### Alternative: Automatic Sync

The app now also has automatic sync built-in:
- When a user opens the app, their local images are automatically synced to Firestore
- This happens in the background on app startup
- No user action required

So the migration tool is optional - users' images will sync automatically when they next open the app.

## Technical Details

### Cloudinary URL Format
```
Profile: https://res.cloudinary.com/dwqaau0sd/image/upload/v1773401385426/family_church/profile_images/{userId}.jpg
Cover: https://res.cloudinary.com/dwqaau0sd/image/upload/v1773392813/family_church/cover_images/{userId}.jpg
```

### Firestore Fields Updated
- `profileImageUri` - Set to Cloudinary profile image URL
- `coverImageUri` - Set to Cloudinary cover image URL

### Migration Logic
```kotlin
// For each user in Firestore:
if (profileImageUri == null) {
    profileImageUri = "https://res.cloudinary.com/.../profile_images/{userId}.jpg"
}
if (coverImageUri == null) {
    coverImageUri = "https://res.cloudinary.com/.../cover_images/{userId}.jpg"
}
```

## Logs to Monitor

Filter logcat by "AdminMigration" to see:
- Migration start
- Each user being processed
- Success/failure for each user
- Final summary

Example log output:
```
D/AdminMigration: === Starting User Image Migration ===
D/AdminMigration: Found 10 users to check
D/AdminMigration: Checking user: John Doe (john@example.com)
D/AdminMigration:   Current profile: null
D/AdminMigration:   Will add profile: https://res.cloudinary.com/.../userId.jpg
D/AdminMigration:   ✅ Updated user: John Doe
D/AdminMigration: === Migration Complete ===
D/AdminMigration: Total users: 10
D/AdminMigration: Users updated: 7
D/AdminMigration: Users failed: 0
```

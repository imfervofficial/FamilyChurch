# Multi-User Login Guide

## Changes Made

### 1. Sidebar Navigation Reorganization
- **Servant Scheduler** is now positioned after Videos
- Clear separation between regular menu items and role-based sections
- Order: Home → My Posts → Songs → Chords → Videos → **Leaders Section** → **Admin Section**

### 2. Fixed Notification Bug
The issue where likes were being sent to the wrong user has been fixed with:

#### Enhanced Logging
- Added detailed logging in `PostsRepository.toggleLike()` to track:
  - Current authenticated user ID and email
  - Post author ID
  - Notification recipient
  - Action type (like/unlike)

#### Removed Guest Liking
- Users must now be logged in to like posts
- This prevents confusion with device IDs and ensures proper user tracking
- Clear error message: "Please log in to like posts"

#### Better User Validation
- Strict check for authenticated user before allowing likes
- Validates `FirebaseAuth.currentUser` is not null
- Uses actual Firebase Auth UID instead of device IDs

## How to Properly Use Multiple Accounts on One Device

### ⚠️ Important: Firebase Auth Limitation
Firebase Authentication maintains **ONE active session per app instance**. You cannot have multiple users logged in simultaneously on the same device.

### ✅ Correct Way to Switch Users

1. **Log Out Completely**
   ```
   Account → Logout
   ```
   - This clears Firebase Auth session
   - Clears encrypted local storage
   - Resets app state

2. **Log In with New User**
   ```
   Account → Login
   ```
   - Enter new user credentials
   - App loads fresh user data from Firestore
   - New session is established

3. **Verify Current User**
   - Check the profile picture in top-right corner
   - Verify name in Account screen
   - Check logs for current user ID

### 🔍 How to Debug Notification Issues

If you still see wrong notifications, check the logs:

```
=== TOGGLE LIKE START ===
Authenticated user ID: [current_user_id]
Authenticated user email: [current_user_email]
Post ID: [post_id]
Post author ID: [author_id]
Action: LIKE
=== CREATING LIKE NOTIFICATION ===
Notification will be sent TO: [author_id] (post author)
Notification is FROM: [current_user_id] (current user who liked)
✅ Notification created successfully
```

### 📋 Testing Checklist

To test notifications properly:

1. **User A (Post Author)**
   - Log in as User A
   - Create a post
   - Note the post ID from logs
   - Log out

2. **User B (Liker)**
   - Log in as User B
   - Like User A's post
   - Check logs to verify:
     - Current user is User B
     - Notification sent to User A
   - Log out

3. **User A (Verify Notification)**
   - Log in as User A
   - Check notifications
   - Should see notification from User B

### 🚫 Common Mistakes

❌ **Don't**: Switch users without logging out
- Firebase Auth will still use the previous session
- Notifications will be sent to wrong user
- Data will be mixed between users

❌ **Don't**: Use guest mode for testing notifications
- Guest users cannot like posts anymore
- Notifications require authenticated users

❌ **Don't**: Clear app data without logging out first
- May leave orphaned sessions
- Can cause authentication issues

### ✅ Best Practices

✔️ **Always log out** before switching users
✔️ **Verify current user** after login (check profile picture/name)
✔️ **Check logs** to confirm user IDs match expectations
✔️ **Test on separate devices** for true multi-user testing
✔️ **Use Firebase Console** to verify user sessions

## Technical Details

### Authentication Flow
```
Login → Firebase Auth → Load from Firestore → Save to Encrypted Storage
                                                         ↓
                                                   App State Updated
```

### Logout Flow
```
Logout → Clear Firebase Auth → Clear Encrypted Storage → Reset App State
```

### Notification Flow
```
User B likes post → Get Firebase Auth User → Verify User B ID
                                                      ↓
                    Get Post Author ID (User A) ← Load Post
                                                      ↓
                    Create Notification for User A ← Send to Firestore
```

## Troubleshooting

### Issue: Notifications still going to wrong user
**Solution**: 
1. Completely close the app
2. Clear app cache (Settings → Apps → Family Church → Clear Cache)
3. Reopen app
4. Log in fresh
5. Test again

### Issue: Can't see Servant Scheduler after setting sub-role
**Solution**:
1. Log out from the user account
2. Log back in
3. The sub-role will be loaded from Firestore
4. Servant Scheduler will appear in sidebar

### Issue: Profile picture not updating
**Solution**:
1. Check if image was uploaded to Cloudinary
2. Log out and log back in
3. Image URL should be loaded from Firestore

## Summary

The notification system now works correctly by:
1. ✅ Requiring login for likes (no guest mode)
2. ✅ Using Firebase Auth current user (not device IDs)
3. ✅ Sending notifications to post author only
4. ✅ Detailed logging for debugging
5. ✅ Proper user validation before actions

**Remember**: Always log out before switching users!

# Profile Picture Persistence Fix

## Issue
Profile picture disappears after logout and re-login.

## Root Cause
When logging in, the code was not properly prioritizing the profile image from Firestore. It would sometimes overwrite the existing Cloudinary URL with `null` or generate a new Cloudinary URL that doesn't exist yet.

## Fixes Applied

### 1. **Login Flow - Prioritize Firestore Data** ✅
Updated `FirebaseAuthController.login()` to:
- Load profile image from Firestore first
- Only fallback to Cloudinary URL if Firestore has no image
- Preserve the existing profile image URL

```kotlin
// Use Firestore profile image if available, otherwise try Cloudinary
val profileImage = firestoreUser?.profileImageUri
    ?: cloudinaryManager.getProfileImageUrl(firebaseUser.uid)

val finalUser = firestoreUser?.copy(
    name = displayName,
    profileImageUri = profileImage
) ?: User(...)
```

### 2. **Save to Firestore - Don't Overwrite with Null** ✅
Updated `saveUserProfileToFirestore()` to:
- Only update fields that have actual values
- Use `SetOptions.merge()` to preserve existing data
- Never overwrite `profileImageUri` with `null`

```kotlin
// Build update map - only include non-null values
val userData = mutableMapOf<String, Any?>(
    "email" to user.email,
    "name" to actualName,
    "role" to user.role.name,
    "lastLoginAt" to Timestamp.now(),
    "isActive" to true
)

// Only update these fields if they have values
user.profileImageUri?.let { userData["profileImageUri"] = it }
user.phoneNumber?.let { userData["phoneNumber"] = it }
user.subRole?.let { userData["subRole"] = it }
```

### 3. **Enhanced Logging** 🔍
Added detailed logging to track profile image throughout the login process:

```
=== LOGIN: Loaded from Firestore ===
Profile Image: https://res.cloudinary.com/...
SubRole: Leaders
Name: John Doe

=== LOGIN: Final user ===
Profile image: https://res.cloudinary.com/...
Name: John Doe
SubRole: Leaders

=== Saving to Firestore ===
Profile Image URI: https://res.cloudinary.com/...
SubRole: Leaders
✅ User profile saved to Firestore
```

## How Profile Pictures Work

### Upload Flow
1. User selects image in Edit Account
2. Image uploaded to Cloudinary
3. Cloudinary returns URL: `https://res.cloudinary.com/[cloud]/image/upload/[id]`
4. URL saved to Firestore `users/{userId}/profileImageUri`
5. URL saved to encrypted local storage

### Login Flow (Fixed)
1. User logs in with email/password
2. Firebase Auth authenticates user
3. Load user data from Firestore (includes `profileImageUri`)
4. **Use Firestore URL** (don't generate new Cloudinary URL)
5. Save to local storage
6. Update app state

### Logout Flow
1. Clear Firebase Auth session
2. Clear encrypted local storage
3. Reset app state

## Testing Checklist

✅ **Test 1: Profile Picture Persists After Logout/Login**
1. Upload profile picture
2. Verify it appears in app
3. Logout
4. Login again
5. ✅ Profile picture should still be there

✅ **Test 2: Profile Picture Persists After App Restart**
1. Upload profile picture
2. Close app completely
3. Reopen app
4. ✅ Profile picture should still be there (loaded from local storage)

✅ **Test 3: Profile Picture Persists After Rebuild**
1. Upload profile picture
2. Rebuild app (Android Studio → Build → Rebuild Project)
3. Run app
4. Login
5. ✅ Profile picture should still be there (loaded from Firestore)

✅ **Test 4: Multiple Users Keep Their Own Pictures**
1. User A: Upload picture → Logout
2. User B: Upload different picture → Logout
3. User A: Login → ✅ Should see User A's picture
4. Logout
5. User B: Login → ✅ Should see User B's picture

## Troubleshooting

### Issue: Profile picture still disappears
**Check logs for:**
```
=== LOGIN: Loaded from Firestore ===
Profile Image: null  ← Problem: No image in Firestore
```

**Solution:**
1. Go to Firebase Console → Firestore
2. Find your user document: `users/{userId}`
3. Check if `profileImageUri` field exists and has a value
4. If missing, re-upload profile picture in app

### Issue: Profile picture shows wrong image
**Check logs for:**
```
=== LOGIN: Final user ===
Profile image: https://res.cloudinary.com/wrong_id
```

**Solution:**
1. Clear app data (Settings → Apps → Family Church → Clear Data)
2. Login again
3. Re-upload profile picture

### Issue: Profile picture not uploading
**Check logs for:**
```
❌ Image upload failed: [error message]
```

**Common causes:**
- No internet connection
- Cloudinary credentials incorrect
- Image file too large (>10MB)
- Invalid image format

## Summary

The profile picture persistence issue has been fixed by:
1. ✅ Prioritizing Firestore data during login
2. ✅ Never overwriting existing profile images with null
3. ✅ Using merge mode when saving to Firestore
4. ✅ Enhanced logging for debugging

**Result**: Profile pictures now persist correctly across logout/login, app restarts, and rebuilds!

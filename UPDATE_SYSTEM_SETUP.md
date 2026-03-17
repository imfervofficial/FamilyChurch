# App Update System Setup Guide

## Overview
The app now includes an automatic update checker that allows users to check for new versions directly from the sidebar.

## Features
- ✅ Manual update check from sidebar
- ✅ Version comparison
- ✅ Release notes display
- ✅ Force update capability
- ✅ Minimum version enforcement
- ✅ Direct download link

## Firebase Setup

### 1. Create Firestore Collection

In your Firebase Console:

1. Go to **Firestore Database**
2. Create a new collection: `app_config`
3. Create a document with ID: `version`
4. Add the following fields:

```
Document ID: version

Fields:
- versionCode (number): 2
- versionName (string): "1.1.0"
- downloadUrl (string): "https://your-download-link.com/app.apk"
- releaseNotes (string): "• Bug fixes\n• Performance improvements\n• New features"
- forceUpdate (boolean): false
- minSupportedVersion (number): 1
```

### 2. Field Descriptions

| Field | Type | Description |
|-------|------|-------------|
| `versionCode` | number | Integer version code (must be higher than current) |
| `versionName` | string | User-friendly version name (e.g., "1.1.0") |
| `downloadUrl` | string | Direct link to download the APK |
| `releaseNotes` | string | What's new in this version (supports \n for line breaks) |
| `forceUpdate` | boolean | If true, users cannot skip this update |
| `minSupportedVersion` | number | Minimum version code that can still use the app |

### 3. Firestore Security Rules

Add these rules to allow read access:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Allow anyone to read app version info
    match /app_config/version {
      allow read: if true;
      allow write: if request.auth != null && 
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'superuser';
    }
  }
}
```

## How to Release a New Version

### Step 1: Update build.gradle.kts

```kotlin
android {
    defaultConfig {
        versionCode = 2  // Increment this
        versionName = "1.1.0"  // Update version name
    }
}
```

### Step 2: Build Release APK

```bash
# Build release APK
./gradlew assembleRelease

# APK will be at:
# app/build/outputs/apk/release/app-release.apk
```

### Step 3: Upload APK

Upload your APK to one of these options:

**Option A: Firebase Storage**
1. Go to Firebase Console → Storage
2. Create folder: `app_updates`
3. Upload `app-release.apk`
4. Get download URL
5. Make file publicly accessible

**Option B: GitHub Releases**
1. Create a new release on GitHub
2. Upload APK as release asset
3. Copy direct download link

**Option C: Your Own Server**
1. Upload APK to your web server
2. Ensure HTTPS is enabled
3. Get direct download URL

### Step 4: Update Firestore

Update the `app_config/version` document:

```javascript
{
  versionCode: 2,
  versionName: "1.1.0",
  downloadUrl: "https://your-storage-url.com/app-release.apk",
  releaseNotes: "• Fixed bottom navigation issue\n• Added font scaling support\n• Performance improvements",
  forceUpdate: false,
  minSupportedVersion: 1
}
```

## Update Scenarios

### Normal Update (Optional)
```javascript
{
  versionCode: 2,
  forceUpdate: false,
  minSupportedVersion: 1
}
```
- Users can click "Later" to skip
- App continues to work normally

### Force Update (Required)
```javascript
{
  versionCode: 3,
  forceUpdate: true,
  minSupportedVersion: 1
}
```
- Users must update to continue
- "Later" button is hidden
- Dialog cannot be dismissed

### Critical Update (Blocks Old Versions)
```javascript
{
  versionCode: 4,
  forceUpdate: false,
  minSupportedVersion: 3
}
```
- Users with versionCode < 3 are forced to update
- Users with versionCode >= 3 can skip

## Testing

### Test Update Flow

1. **Set current version to 1:**
   ```kotlin
   // In build.gradle.kts
   versionCode = 1
   ```

2. **Set Firestore version to 2:**
   ```javascript
   {
     versionCode: 2,
     versionName: "1.1.0",
     downloadUrl: "https://example.com/test.apk",
     releaseNotes: "Test update",
     forceUpdate: false,
     minSupportedVersion: 1
   }
   ```

3. **Run app and click "Check for Updates"**
   - Should show update dialog
   - Should display release notes
   - Should have "Update Now" and "Later" buttons

4. **Test force update:**
   - Set `forceUpdate: true`
   - "Later" button should disappear
   - Dialog should not be dismissible

## Automatic Update Check (Optional)

To check for updates automatically on app start, add this to MainActivity:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // ... existing code ...
    
    // Check for updates on app start (once per day)
    lifecycleScope.launch {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val lastCheck = prefs.getLong("last_update_check", 0)
        val now = System.currentTimeMillis()
        
        // Check once per day
        if (now - lastCheck > 24 * 60 * 60 * 1000) {
            val updateChecker = UpdateChecker(this@MainActivity)
            updateChecker.checkForUpdate()
            
            prefs.edit().putLong("last_update_check", now).apply()
        }
    }
}
```

## Best Practices

1. **Version Numbering:**
   - Use semantic versioning: MAJOR.MINOR.PATCH
   - Increment versionCode for every release
   - Keep versionName user-friendly

2. **Release Notes:**
   - Keep them concise and clear
   - Use bullet points (• or -)
   - Highlight important changes

3. **Force Updates:**
   - Use sparingly (security fixes, critical bugs)
   - Always provide clear explanation
   - Test thoroughly before forcing

4. **Download URLs:**
   - Use HTTPS only
   - Ensure high availability
   - Consider CDN for faster downloads

5. **Testing:**
   - Test on multiple devices
   - Test both optional and forced updates
   - Verify download links work

## Troubleshooting

### Update not detected
- Check versionCode in Firestore is higher than app
- Verify Firestore rules allow read access
- Check internet connection

### Download fails
- Verify downloadUrl is correct and accessible
- Ensure URL uses HTTPS
- Check file permissions on server

### Dialog doesn't show
- Check Logcat for errors
- Verify Firebase is initialized
- Ensure activity context is valid

## Security Considerations

1. **APK Signing:**
   - Always sign release APKs with same key
   - Store keystore securely
   - Never commit keystore to git

2. **Download Security:**
   - Use HTTPS for download URLs
   - Consider APK signature verification
   - Warn users about installing from unknown sources

3. **Firestore Access:**
   - Only admins should write to version document
   - Public read access is safe for version info
   - Don't store sensitive data in version document

## Alternative: Google Play Store

For production apps, consider publishing to Google Play Store:
- Automatic updates
- Better security
- Wider reach
- No manual APK distribution

However, this manual update system is useful for:
- Beta testing
- Internal distribution
- Apps not on Play Store
- Quick hotfixes

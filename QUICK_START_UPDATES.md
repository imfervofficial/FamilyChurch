# Quick Start: Release New Version

## Current Setup
- Current Version: **1.0** (versionCode: 1)
- Update button added to sidebar ✅
- UpdateChecker class created ✅

## Step-by-Step: Release Your First Update

### 1. Setup Firebase (One-time)

Go to Firebase Console → Firestore Database:

1. Click "Start collection"
2. Collection ID: `app_config`
3. Document ID: `version`
4. Add these fields:

```
versionCode: 2
versionName: "1.1.0"
downloadUrl: "https://your-link-here.com/app.apk"
releaseNotes: "• Fixed bottom navigation on Android 10+
• Added font scaling support
• Added update checker"
forceUpdate: false
minSupportedVersion: 1
```

### 2. Update Firestore Rules

In Firebase Console → Firestore → Rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Existing rules...
    
    // Add this rule for app updates
    match /app_config/version {
      allow read: if true;  // Anyone can check version
      allow write: if request.auth != null && 
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'superuser';
    }
  }
}
```

### 3. Build New Version

When you want to release an update:

**A. Update version in `app/build.gradle.kts`:**
```kotlin
defaultConfig {
    versionCode = 2  // Increment this
    versionName = "1.1.0"  // Update this
}
```

**B. Build release APK:**
```bash
# In Android Studio:
Build → Generate Signed Bundle / APK → APK → release

# Or via command line:
./gradlew assembleRelease
```

**C. Find your APK:**
```
app/build/outputs/apk/release/app-release.apk
```

### 4. Upload APK

**Option A: GitHub Releases (Recommended - 100% FREE)**

1. Go to your GitHub repository
2. Releases → Create new release
3. Tag: v1.1.0
4. Upload APK file
5. Publish release
6. Copy download URL

**See GITHUB_RELEASES_GUIDE.md for detailed steps**

**Option B: Firebase Storage**

1. Firebase Console → Storage
2. Create folder: `app_updates`
3. Upload `app-release.apk`
4. Click on file → Get download URL
5. Make sure file is publicly accessible

### 5. Update Firestore Document

Update `app_config/version` with new values:

```javascript
{
  versionCode: 2,
  versionName: "1.1.0",
  downloadUrl: "YOUR_DOWNLOAD_URL_HERE",
  releaseNotes: "• Bug fixes\n• New features",
  forceUpdate: false,
  minSupportedVersion: 1
}
```

### 6. Test

1. Keep old version (1.0) on your test device
2. Open app → Sidebar → "Check for Updates"
3. Should show update dialog
4. Click "Update Now" → Should download APK

## Example: Force Critical Update

If you need to force users to update (security fix, critical bug):

```javascript
{
  versionCode: 3,
  versionName: "1.2.0",
  downloadUrl: "YOUR_DOWNLOAD_URL",
  releaseNotes: "⚠️ Critical Security Update\n• Fixed security vulnerability\n• Please update immediately",
  forceUpdate: true,  // Users must update
  minSupportedVersion: 3  // Block versions below 3
}
```

## Testing Checklist

Before releasing to users:

- [ ] Version code incremented in build.gradle.kts
- [ ] APK built and tested on device
- [ ] APK uploaded and download URL works
- [ ] Firestore document updated with correct values
- [ ] Tested update flow on old version
- [ ] Release notes are clear and accurate
- [ ] Download link is HTTPS
- [ ] APK is signed with correct keystore

## Common Issues

**"No update available" when there should be:**
- Check versionCode in Firestore is higher than app
- Verify Firestore rules allow read access
- Check internet connection

**Download fails:**
- Ensure download URL is correct
- URL must be HTTPS
- File must be publicly accessible

**Can't install APK:**
- Enable "Install from unknown sources" in Android settings
- Ensure APK is signed with same key as installed version

## Production Keystore (Important!)

For production, create a proper keystore:

```bash
keytool -genkey -v -keystore family-church-release.keystore -alias family-church -keyalg RSA -keysize 2048 -validity 10000
```

Update `app/build.gradle.kts`:
```kotlin
signingConfigs {
    create("release") {
        storeFile = file("../family-church-release.keystore")
        storePassword = "YOUR_STORE_PASSWORD"
        keyAlias = "family-church"
        keyPassword = "YOUR_KEY_PASSWORD"
    }
}
```

**⚠️ NEVER commit keystore to git!**

Add to `.gitignore`:
```
*.keystore
*.jks
keystore.properties
```

## Next Steps

1. Set up Firebase Firestore collection
2. Build and upload your first test APK
3. Test the update flow
4. Create production keystore
5. Document your release process

For detailed information, see `UPDATE_SYSTEM_SETUP.md`

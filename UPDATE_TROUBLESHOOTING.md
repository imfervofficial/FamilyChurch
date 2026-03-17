# Update System Troubleshooting Guide

## Common Issues and Solutions

### 1. "Check for Updates" Button Not Showing

**Symptoms:**
- Button missing from sidebar
- Only see logout button

**Possible Causes:**
- Code not compiled
- App not rebuilt

**Solutions:**
```bash
# Clean and rebuild
./gradlew clean
./gradlew build

# Or in Android Studio:
Build → Clean Project
Build → Rebuild Project
```

---

### 2. "No Update Available" When There Should Be

**Symptoms:**
- Firestore has versionCode 2
- App shows "You're up to date"
- Current app is version 1

**Possible Causes:**

**A. Firestore Rules Block Access**
```javascript
// Check your rules allow read access
match /app_config/version {
  allow read: if true;  // Must be true
}
```

**B. Wrong Collection/Document Name**
```
Correct:
Collection: app_config
Document: version

Check for typos!
```

**C. Field Names Don't Match**
```javascript
// Must be exactly:
versionCode (not version_code or VersionCode)
versionName (not version_name)
downloadUrl (not download_url or downloadURL)
```

**D. versionCode is Not a Number**
```javascript
// Wrong:
versionCode: "2"  // String

// Correct:
versionCode: 2    // Number
```

**Solutions:**
1. Check Firestore Console → Rules
2. Verify collection and document names
3. Check field names (case-sensitive!)
4. Ensure versionCode is a number, not string
5. Check Logcat for errors:
   ```bash
   adb logcat | grep UpdateChecker
   ```

---

### 3. Update Dialog Shows But Download Fails

**Symptoms:**
- Dialog appears correctly
- Click "Update Now"
- Browser opens but download fails

**Possible Causes:**

**A. Invalid URL**
```
Check URL is:
✓ Complete (starts with https://)
✓ Accessible (try in browser)
✓ Points to APK file
✗ Not expired
✗ Not behind authentication
```

**B. File Not Public**
```
Firebase Storage:
1. Click on file
2. Get download URL
3. Make sure "Public" is checked
```

**C. CORS Issues**
```
If hosting on own server, ensure:
- HTTPS enabled
- CORS headers set
- Direct download (not HTML page)
```

**Solutions:**
1. Test URL in browser manually
2. Check file permissions
3. Verify HTTPS (not HTTP)
4. Try different hosting (Firebase Storage recommended)

---

### 4. APK Won't Install

**Symptoms:**
- APK downloads successfully
- Installation fails
- "App not installed" error

**Possible Causes:**

**A. Unknown Sources Disabled**
```
Solution:
Settings → Security → Unknown Sources → Enable

Or on newer Android:
Settings → Apps → Special Access → Install Unknown Apps
→ Select Browser → Allow
```

**B. Signature Mismatch**
```
If app already installed with different signature:
1. Uninstall old version
2. Install new version

Or use same keystore for signing
```

**C. Insufficient Storage**
```
Check device storage:
Settings → Storage
Free up space if needed
```

**D. Corrupted Download**
```
1. Delete downloaded APK
2. Download again
3. Try different browser
```

**Solutions:**
1. Enable unknown sources
2. Use same signing key
3. Free up storage
4. Re-download APK

---

### 5. "Unable to Check for Updates" Error

**Symptoms:**
- Error dialog appears
- Can't check for updates

**Possible Causes:**

**A. No Internet Connection**
```
Check:
- WiFi/Mobile data enabled
- Internet working
- Firewall not blocking
```

**B. Firebase Not Initialized**
```
Check google-services.json exists:
app/google-services.json

Verify in build.gradle.kts:
id("com.google.gms.google-services")
```

**C. Firestore Document Missing**
```
Verify in Firebase Console:
Collection: app_config
Document: version
Fields: All required fields present
```

**Solutions:**
1. Check internet connection
2. Verify Firebase setup
3. Check Logcat for specific error:
   ```bash
   adb logcat | grep -E "UpdateChecker|Firebase"
   ```

---

### 6. Update Check Takes Too Long

**Symptoms:**
- "Checking..." shows for long time
- Eventually times out

**Possible Causes:**
- Slow internet connection
- Firestore query slow
- Large document size

**Solutions:**
1. Check internet speed
2. Optimize Firestore indexes
3. Keep releaseNotes concise
4. Add timeout handling (optional):
   ```kotlin
   withTimeout(10000) { // 10 seconds
       updateChecker.checkForUpdate()
   }
   ```

---

### 7. Force Update Not Working

**Symptoms:**
- forceUpdate set to true
- "Later" button still shows

**Possible Causes:**

**A. Field Value Wrong**
```javascript
// Wrong:
forceUpdate: "true"  // String

// Correct:
forceUpdate: true    // Boolean
```

**B. minSupportedVersion Logic**
```javascript
// Force update triggers if:
forceUpdate: true
OR
currentVersionCode < minSupportedVersion
```

**Solutions:**
1. Verify forceUpdate is boolean true
2. Check minSupportedVersion value
3. Test with fresh install

---

### 8. Version Number Not Incrementing

**Symptoms:**
- Built new APK
- Version still shows old number

**Possible Causes:**

**A. Didn't Update build.gradle.kts**
```kotlin
// Must increment before building:
defaultConfig {
    versionCode = 2  // Increment this!
    versionName = "1.1.0"
}
```

**B. Didn't Rebuild**
```bash
# Must rebuild after changing version:
./gradlew clean
./gradlew assembleRelease
```

**C. Installed Wrong APK**
```
Check you're installing:
app/build/outputs/apk/release/app-release.apk

Not debug version!
```

**Solutions:**
1. Update versionCode in build.gradle.kts
2. Clean and rebuild
3. Verify APK path
4. Check installed version:
   ```bash
   adb shell dumpsys package com.familychurch.app | grep versionCode
   ```

---

### 9. Release Notes Not Showing

**Symptoms:**
- Update dialog appears
- Release notes section empty

**Possible Causes:**

**A. Empty String**
```javascript
// Wrong:
releaseNotes: ""

// Correct:
releaseNotes: "• Bug fixes\n• New features"
```

**B. Field Missing**
```javascript
// Ensure field exists in Firestore
releaseNotes: "Your notes here"
```

**Solutions:**
1. Add releaseNotes field
2. Use \n for line breaks
3. Keep it concise and clear

---

### 10. Multiple Update Dialogs Appearing

**Symptoms:**
- Click once
- Multiple dialogs show

**Possible Causes:**
- Multiple clicks
- State not managed properly

**Solutions:**
1. Disable button while checking
2. Use `isCheckingUpdate` state
3. Already implemented in code ✓

---

## Debugging Tips

### Enable Detailed Logging

Add to UpdateChecker.kt:
```kotlin
companion object {
    private const val TAG = "UpdateChecker"
    private const val DEBUG = true  // Enable debug logs
}

private fun log(message: String) {
    if (DEBUG) {
        Log.d(TAG, message)
    }
}
```

### Check Firestore Data

```bash
# View Firestore data via CLI
firebase firestore:get app_config/version
```

### Monitor Network Requests

```bash
# Watch network traffic
adb logcat | grep -E "Firestore|Network"
```

### Test with Different Versions

```kotlin
// Temporarily override version for testing
private fun getCurrentVersionCode(): Int {
    return 1  // Force to version 1 for testing
}
```

---

## Quick Diagnostic Checklist

When something doesn't work, check:

- [ ] Internet connection working
- [ ] Firebase initialized (google-services.json)
- [ ] Firestore collection exists (app_config)
- [ ] Firestore document exists (version)
- [ ] All fields present and correct type
- [ ] Firestore rules allow read access
- [ ] versionCode is number (not string)
- [ ] versionCode in Firestore > current version
- [ ] downloadUrl is valid HTTPS URL
- [ ] APK file is accessible
- [ ] App rebuilt after code changes
- [ ] Logcat shows no errors

---

## Getting Help

If still stuck:

1. **Check Logcat:**
   ```bash
   adb logcat | grep -E "UpdateChecker|Firebase|Error"
   ```

2. **Verify Firestore:**
   - Open Firebase Console
   - Check app_config/version document
   - Verify all fields

3. **Test Manually:**
   - Try download URL in browser
   - Check if APK downloads
   - Try installing manually

4. **Review Documentation:**
   - QUICK_START_UPDATES.md
   - UPDATE_SYSTEM_SETUP.md
   - UPDATE_FLOW_DIAGRAM.md

---

## Prevention Tips

To avoid issues:

1. **Always test before releasing:**
   - Test on old version
   - Test download link
   - Test installation

2. **Use templates:**
   - Copy from FIRESTORE_VERSION_TEMPLATE.md
   - Reduces typos

3. **Document your process:**
   - Keep release notes
   - Track version history
   - Note any issues

4. **Automate where possible:**
   - Script APK upload
   - Script Firestore update
   - Use CI/CD

---

## Emergency Rollback

If bad update released:

1. **Quick Fix:**
   ```javascript
   // In Firestore, revert to previous version
   {
     versionCode: 1,  // Back to old version
     versionName: "1.0",
     downloadUrl: "old-apk-url",
     releaseNotes: "Reverted to stable version",
     forceUpdate: false,
     minSupportedVersion: 1
   }
   ```

2. **Force Downgrade:**
   ```javascript
   {
     versionCode: 1,
     forceUpdate: true,  // Force users back
     minSupportedVersion: 1
   }
   ```

3. **Notify Users:**
   - Update releaseNotes with explanation
   - Communicate via other channels

---

**Remember:** Test thoroughly before releasing updates to users!

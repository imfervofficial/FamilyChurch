# GitHub Releases Setup Guide for APK Distribution

## Why GitHub Releases?

✅ **100% FREE** - No costs ever
✅ **Unlimited downloads** - No bandwidth limits
✅ **Fast CDN** - GitHub's global infrastructure
✅ **Easy to use** - Simple web interface
✅ **Version control** - Track all releases
✅ **Reliable** - 99.9% uptime
✅ **Professional** - Used by major projects

---

## Prerequisites

- GitHub account (free)
- Your FamilyChurch repository on GitHub
- Built APK file

---

## Step-by-Step Setup

### Step 1: Push Your Code to GitHub (If Not Already)

```bash
# If you haven't pushed to GitHub yet:
cd c:\Users\imfhe\AndroidStudioProjects\FamilyChurch

# Initialize git (if not done)
git init

# Add remote (replace with your GitHub repo URL)
git remote add origin https://github.com/YOUR_USERNAME/FamilyChurch.git

# Add files
git add .

# Commit
git commit -m "Initial commit"

# Push
git push -u origin main
```

### Step 2: Build Your Release APK

```bash
# Build release APK
./gradlew assembleRelease

# APK will be at:
# app/build/outputs/apk/release/app-release.apk
```

### Step 3: Create GitHub Release

#### Option A: Via GitHub Website (Easiest)

1. **Go to your repository on GitHub**
   ```
   https://github.com/YOUR_USERNAME/FamilyChurch
   ```

2. **Click on "Releases"** (right sidebar)
   
3. **Click "Create a new release"** or "Draft a new release"

4. **Fill in the release form:**

   **Choose a tag:**
   ```
   Tag: v1.0.0
   Target: main (or your default branch)
   ```

   **Release title:**
   ```
   Version 1.0.0 - Initial Release
   ```

   **Description:**
   ```markdown
   ## Family Church App v1.0.0
   
   ### What's New
   - Initial release
   - User authentication
   - Posts and comments
   - Songs with chords
   - Dark mode support
   
   ### Installation
   1. Download the APK below
   2. Enable "Install from unknown sources" in Android settings
   3. Install the APK
   4. Enjoy!
   
   ### Requirements
   - Android 10 or higher
   - Internet connection
   
   ### Download
   Download `app-release.apk` below
   ```

5. **Upload APK:**
   - Drag and drop `app-release.apk` into the "Attach binaries" area
   - Or click "Attach binaries by dropping them here or selecting them"
   - Select your APK file

6. **Publish:**
   - Check "Set as the latest release"
   - Click "Publish release"

#### Option B: Via GitHub CLI (Advanced)

```bash
# Install GitHub CLI (if not installed)
# Download from: https://cli.github.com/

# Login
gh auth login

# Create release with APK
gh release create v1.0.0 \
  app/build/outputs/apk/release/app-release.apk \
  --title "Version 1.0.0" \
  --notes "Initial release"
```

### Step 4: Get Download URL

After publishing the release:

1. **Go to the release page**
   ```
   https://github.com/YOUR_USERNAME/FamilyChurch/releases
   ```

2. **Find your APK file** in the "Assets" section

3. **Right-click on the APK** → "Copy link address"

4. **URL format will be:**
   ```
   https://github.com/YOUR_USERNAME/FamilyChurch/releases/download/v1.0.0/app-release.apk
   ```

### Step 5: Update Firestore

In Firebase Console → Firestore → `app_config/version`:

```javascript
{
  versionCode: 1,
  versionName: "1.0.0",
  downloadUrl: "https://github.com/YOUR_USERNAME/FamilyChurch/releases/download/v1.0.0/app-release.apk",
  releaseNotes: "• Initial release\n• User authentication\n• Posts and comments",
  forceUpdate: false,
  minSupportedVersion: 1
}
```

---

## Releasing Updates

### When You Have a New Version:

#### 1. Update Version in Code

**Edit `app/build.gradle.kts`:**
```kotlin
defaultConfig {
    versionCode = 2  // Increment
    versionName = "1.1.0"  // Update
}
```

#### 2. Build New APK

```bash
./gradlew clean
./gradlew assembleRelease
```

#### 3. Create New GitHub Release

1. Go to Releases → "Draft a new release"
2. **Tag:** `v1.1.0`
3. **Title:** `Version 1.1.0 - Bug Fixes`
4. **Description:**
   ```markdown
   ## What's New in v1.1.0
   
   ### 🐛 Bug Fixes
   - Fixed bottom navigation shrinking on Android 10+
   - Fixed font scaling issues
   
   ### ✨ New Features
   - Added in-app update checker
   - Improved performance
   
   ### 📥 Download
   Download `app-release.apk` below
   ```
5. Upload new APK
6. Publish release

#### 4. Update Firestore

```javascript
{
  versionCode: 2,
  versionName: "1.1.0",
  downloadUrl: "https://github.com/YOUR_USERNAME/FamilyChurch/releases/download/v1.1.0/app-release.apk",
  releaseNotes: "• Fixed bottom navigation on Android 10+\n• Added update checker\n• Performance improvements",
  forceUpdate: false,
  minSupportedVersion: 1
}
```

#### 5. Test

1. Keep old version on device
2. Open app → Sidebar → "Check for Updates"
3. Should show update dialog
4. Click "Update Now"
5. Should download from GitHub
6. Install and verify

---

## Best Practices

### 1. Naming Convention

**Tags:**
```
v1.0.0 - Initial release
v1.1.0 - Minor update
v1.1.1 - Patch/hotfix
v2.0.0 - Major update
```

**APK Files:**
```
app-release.apk (simple)
FamilyChurch-v1.1.0.apk (with version)
FamilyChurch-v1.1.0-release.apk (detailed)
```

### 2. Release Notes Template

```markdown
## Family Church App v1.1.0

### 🎉 What's New
- New feature 1
- New feature 2

### 🐛 Bug Fixes
- Fixed issue 1
- Fixed issue 2

### 🚀 Improvements
- Performance improvement 1
- UI improvement 2

### 📥 Installation
1. Download APK below
2. Enable "Install from unknown sources"
3. Install and enjoy!

### ⚠️ Requirements
- Android 10+
- Internet connection

### 📝 Notes
- Backup your data before updating
- Report issues on GitHub
```

### 3. Keep Old Releases

- Don't delete old releases
- Users can downgrade if needed
- Useful for troubleshooting

### 4. Pre-releases for Testing

For beta versions:
1. Create release as usual
2. Check "Set as a pre-release"
3. Share with beta testers
4. When stable, create official release

---

## Example: Complete Release Workflow

### Scenario: Releasing v1.1.0

```bash
# 1. Update version
# Edit app/build.gradle.kts:
# versionCode = 2
# versionName = "1.1.0"

# 2. Build APK
./gradlew clean assembleRelease

# 3. Test APK locally
adb install app/build/outputs/apk/release/app-release.apk

# 4. Commit changes
git add .
git commit -m "Release v1.1.0 - Bug fixes and improvements"
git push

# 5. Create GitHub Release
# Go to GitHub → Releases → New release
# Tag: v1.1.0
# Upload: app-release.apk
# Publish

# 6. Get download URL
# Copy from GitHub release page

# 7. Update Firestore
# Update app_config/version document with new URL

# 8. Test update flow
# Use old version → Check for updates → Verify download

# 9. Announce to users
# Post in church group, social media, etc.
```

---

## Advantages of GitHub Releases

### vs Firebase Storage

| Feature | GitHub Releases | Firebase Storage |
|---------|----------------|------------------|
| Cost | **FREE** | Free tier limited |
| Bandwidth | **Unlimited** | 1 GB/day free |
| Storage | **Unlimited** | 5 GB free |
| Speed | **Fast CDN** | Fast CDN |
| Reliability | **99.9%** | 99.9% |
| Version Control | **Built-in** | Manual |
| Public Access | **Easy** | Requires config |

### vs Own Server

| Feature | GitHub Releases | Own Server |
|---------|----------------|------------|
| Cost | **FREE** | $5-20/month |
| Maintenance | **None** | Required |
| Bandwidth | **Unlimited** | Limited |
| Reliability | **High** | Depends |
| Setup | **Easy** | Complex |
| Scaling | **Automatic** | Manual |

---

## Security Considerations

### 1. APK Signing

**Always sign with same keystore:**
```bash
# Generate keystore (one time)
keytool -genkey -v -keystore family-church.keystore \
  -alias family-church -keyalg RSA -keysize 2048 -validity 10000

# Store securely, NEVER commit to git!
```

### 2. GitHub Repository

**Options:**

**Public Repository (Recommended for open source):**
- ✅ Free unlimited releases
- ✅ Anyone can download
- ✅ Transparent
- ⚠️ Code is visible

**Private Repository:**
- ✅ Code is private
- ✅ Releases can be public
- 💵 May require paid plan for large files

**Recommendation:** Public repo is fine! APK is already compiled.

### 3. Release Assets

- APK is safe to share publicly
- Don't include keystores or secrets
- Don't include google-services.json in releases

---

## Troubleshooting

### Issue: "File too large"

**GitHub limits:**
- Single file: 2 GB
- Release: 2 GB per file

**Solution:**
- APK should be < 100 MB (typical)
- If larger, use ProGuard to reduce size
- Or use Firebase Storage for large files

### Issue: "Download fails"

**Check:**
1. URL is correct
2. Release is published (not draft)
3. File uploaded successfully
4. Internet connection works

**Test URL:**
```bash
# Test download manually
curl -L -o test.apk "YOUR_GITHUB_URL"
```

### Issue: "Release not showing"

**Verify:**
1. Release is published (not draft)
2. Not marked as pre-release (unless intended)
3. Repository is public or you're logged in

---

## Automation (Optional)

### GitHub Actions for Automatic Releases

Create `.github/workflows/release.yml`:

```yaml
name: Build and Release

on:
  push:
    tags:
      - 'v*'

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      
      - name: Set up JDK
        uses: actions/setup-java@v2
        with:
          java-version: '11'
          
      - name: Build APK
        run: ./gradlew assembleRelease
        
      - name: Create Release
        uses: softprops/action-gh-release@v1
        with:
          files: app/build/outputs/apk/release/app-release.apk
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

**Usage:**
```bash
# Create and push tag
git tag v1.1.0
git push origin v1.1.0

# GitHub Actions automatically builds and releases!
```

---

## Quick Reference

### Create Release Checklist

- [ ] Update versionCode in build.gradle.kts
- [ ] Update versionName in build.gradle.kts
- [ ] Build release APK
- [ ] Test APK locally
- [ ] Commit and push code
- [ ] Create GitHub release
- [ ] Upload APK to release
- [ ] Publish release
- [ ] Copy download URL
- [ ] Update Firestore document
- [ ] Test update flow
- [ ] Announce to users

### URLs You'll Need

```
Repository:
https://github.com/YOUR_USERNAME/FamilyChurch

Releases:
https://github.com/YOUR_USERNAME/FamilyChurch/releases

Download URL format:
https://github.com/YOUR_USERNAME/FamilyChurch/releases/download/TAG/FILENAME

Example:
https://github.com/YOUR_USERNAME/FamilyChurch/releases/download/v1.1.0/app-release.apk
```

---

## Summary

**GitHub Releases is PERFECT for your app because:**

1. ✅ **100% Free** - No costs ever
2. ✅ **Unlimited** - No bandwidth or download limits
3. ✅ **Easy** - Simple web interface
4. ✅ **Reliable** - GitHub's infrastructure
5. ✅ **Professional** - Version control built-in

**Next Steps:**
1. Push code to GitHub (if not already)
2. Build your first release APK
3. Create GitHub release
4. Update Firestore with GitHub URL
5. Test the update flow

You're all set! 🚀

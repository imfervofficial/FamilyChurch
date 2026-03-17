# Update System Flow Diagram

## System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Family Church App                       │
│                                                              │
│  ┌────────────────┐                                         │
│  │   Sidebar      │                                         │
│  │   Drawer       │                                         │
│  │                │                                         │
│  │  [Profile]     │                                         │
│  │  [Logout]      │                                         │
│  │  [Check for    │◄────── User clicks                     │
│  │   Updates]     │                                         │
│  └────────┬───────┘                                         │
│           │                                                  │
│           ▼                                                  │
│  ┌────────────────┐                                         │
│  │ UpdateChecker  │                                         │
│  │                │                                         │
│  │ • Get current  │                                         │
│  │   version      │                                         │
│  │ • Fetch latest │                                         │
│  │ • Compare      │                                         │
│  │ • Show dialog  │                                         │
│  └────────┬───────┘                                         │
└───────────┼─────────────────────────────────────────────────┘
            │
            │ Fetch version info
            ▼
┌─────────────────────────────────────────────────────────────┐
│                    Firebase Firestore                        │
│                                                              │
│  Collection: app_config                                      │
│  Document: version                                           │
│  ┌────────────────────────────────────────────────────┐    │
│  │ {                                                   │    │
│  │   versionCode: 2,                                   │    │
│  │   versionName: "1.1.0",                            │    │
│  │   downloadUrl: "https://...",                      │    │
│  │   releaseNotes: "• Bug fixes...",                  │    │
│  │   forceUpdate: false,                              │    │
│  │   minSupportedVersion: 1                           │    │
│  │ }                                                   │    │
│  └────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────┘
            │
            │ Return version data
            ▼
┌─────────────────────────────────────────────────────────────┐
│                      Update Dialog                           │
│                                                              │
│  If update available:                                        │
│  ┌────────────────────────────────────────────────────┐    │
│  │  Update Available                                   │    │
│  │                                                     │    │
│  │  Version 1.1.0 is now available!                   │    │
│  │                                                     │    │
│  │  What's New:                                        │    │
│  │  • Bug fixes                                        │    │
│  │  • New features                                     │    │
│  │                                                     │    │
│  │  [Update Now]  [Later]                             │    │
│  └────────────────────────────────────────────────────┘    │
│                                                              │
│  If force update:                                            │
│  ┌────────────────────────────────────────────────────┐    │
│  │  Update Required                                    │    │
│  │                                                     │    │
│  │  Version 1.1.0 is now available!                   │    │
│  │                                                     │    │
│  │  ⚠️ This update is required to continue            │    │
│  │                                                     │    │
│  │  [Update Now]                                      │    │
│  └────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────┘
            │
            │ User clicks "Update Now"
            ▼
┌─────────────────────────────────────────────────────────────┐
│                    Browser / Download                        │
│                                                              │
│  Opens downloadUrl in browser                                │
│  User downloads APK                                          │
│  User installs APK                                           │
└─────────────────────────────────────────────────────────────┘
```

## Version Comparison Logic

```
┌─────────────────────────────────────────────────────────────┐
│                   Version Comparison                         │
└─────────────────────────────────────────────────────────────┘

Current versionCode: 1
Firestore versionCode: 2
Firestore minSupportedVersion: 1
Firestore forceUpdate: false

                    ┌─────────────────┐
                    │  Start Check    │
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │ Get Current     │
                    │ versionCode = 1 │
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │ Fetch Firestore │
                    │ versionCode = 2 │
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │ Compare:        │
                    │ 2 > 1 ?         │
                    └────────┬────────┘
                             │
                    ┌────────┴────────┐
                    │                 │
                YES │                 │ NO
                    ▼                 ▼
          ┌─────────────────┐  ┌─────────────────┐
          │ Check if Force  │  │ Show "No Update"│
          │ Update Required │  │ Dialog          │
          └────────┬────────┘  └─────────────────┘
                   │
          ┌────────┴────────┐
          │                 │
    Force │                 │ Optional
          ▼                 ▼
┌─────────────────┐  ┌─────────────────┐
│ Show Force      │  │ Show Optional   │
│ Update Dialog   │  │ Update Dialog   │
│ (No Skip)       │  │ (Can Skip)      │
└─────────────────┘  └─────────────────┘
```

## Release Process Flow

```
┌─────────────────────────────────────────────────────────────┐
│                    Developer Workflow                        │
└─────────────────────────────────────────────────────────────┘

Step 1: Code Changes
    │
    ├─ Fix bugs
    ├─ Add features
    └─ Test thoroughly
    │
    ▼
Step 2: Update Version
    │
    ├─ Edit build.gradle.kts
    ├─ versionCode = 2
    └─ versionName = "1.1.0"
    │
    ▼
Step 3: Build APK
    │
    ├─ ./gradlew assembleRelease
    └─ Get app-release.apk
    │
    ▼
Step 4: Upload APK
    │
    ├─ Firebase Storage
    ├─ GitHub Releases
    └─ Own Server
    │
    ▼
Step 5: Get Download URL
    │
    └─ Copy HTTPS URL
    │
    ▼
Step 6: Update Firestore
    │
    ├─ Open Firebase Console
    ├─ Go to app_config/version
    └─ Update fields:
        ├─ versionCode: 2
        ├─ versionName: "1.1.0"
        ├─ downloadUrl: "https://..."
        ├─ releaseNotes: "• Changes..."
        ├─ forceUpdate: false
        └─ minSupportedVersion: 1
    │
    ▼
Step 7: Test
    │
    ├─ Keep old version on device
    ├─ Click "Check for Updates"
    ├─ Verify dialog shows
    ├─ Test download
    └─ Test installation
    │
    ▼
Step 8: Announce
    │
    ├─ Notify users
    └─ Monitor feedback
```

## Data Flow

```
┌─────────────────────────────────────────────────────────────┐
│                      Data Flow                               │
└─────────────────────────────────────────────────────────────┘

1. User Action
   │
   └─► Click "Check for Updates"
       │
       ▼
2. App Reads
   │
   ├─► PackageManager.getPackageInfo()
   │   └─► Current versionCode: 1
   │
   └─► Firestore.collection("app_config").document("version")
       └─► Latest version data
       │
       ▼
3. App Compares
   │
   └─► if (latestVersionCode > currentVersionCode)
       │
       ▼
4. App Shows Dialog
   │
   ├─► Title: "Update Available"
   ├─► Message: versionName + releaseNotes
   └─► Buttons: "Update Now" / "Later"
       │
       ▼
5. User Clicks "Update Now"
   │
   └─► Intent.ACTION_VIEW
       └─► Opens downloadUrl in browser
           │
           ▼
6. Browser Downloads
   │
   └─► Downloads APK file
       │
       ▼
7. User Installs
   │
   └─► Android Package Installer
       └─► Installs new version
```

## Update Scenarios

```
┌─────────────────────────────────────────────────────────────┐
│                   Update Scenarios                           │
└─────────────────────────────────────────────────────────────┘

Scenario A: Optional Update
─────────────────────────────
Current: v1.0 (code: 1)
Latest:  v1.1 (code: 2)
Force:   false
MinVer:  1

Result: ✓ Can skip
        ✓ App works normally
        ✓ "Later" button shown


Scenario B: Force Update
─────────────────────────
Current: v1.0 (code: 1)
Latest:  v1.1 (code: 2)
Force:   true
MinVer:  1

Result: ✗ Cannot skip
        ✗ Must update
        ✗ No "Later" button


Scenario C: Version Too Old
────────────────────────────
Current: v1.0 (code: 1)
Latest:  v2.0 (code: 3)
Force:   false
MinVer:  2

Result: ✗ Cannot skip (code < minVer)
        ✗ Must update
        ✗ No "Later" button


Scenario D: Up to Date
──────────────────────
Current: v1.1 (code: 2)
Latest:  v1.1 (code: 2)
Force:   false
MinVer:  1

Result: ✓ No update needed
        ✓ "You're up to date" message
```

## File Structure

```
FamilyChurch/
├── app/
│   ├── src/main/java/com/familychurch/app/
│   │   ├── MainActivity.kt          (Added update button)
│   │   └── UpdateChecker.kt         (New file)
│   └── build.gradle.kts             (Version info)
│
├── QUICK_START_UPDATES.md           (Quick guide)
├── UPDATE_SYSTEM_SETUP.md           (Detailed guide)
├── FIRESTORE_VERSION_TEMPLATE.md    (Templates)
└── UPDATE_IMPLEMENTATION_SUMMARY.md (This file)
```

## Firebase Structure

```
Firestore Database
└── app_config (collection)
    └── version (document)
        ├── versionCode: 2
        ├── versionName: "1.1.0"
        ├── downloadUrl: "https://..."
        ├── releaseNotes: "• Changes..."
        ├── forceUpdate: false
        └── minSupportedVersion: 1
```

---

**Visual Legend:**
- `┌─┐` = Container/Box
- `│` = Vertical connection
- `─` = Horizontal connection
- `▼` = Flow direction
- `✓` = Success/Allowed
- `✗` = Blocked/Required
- `[Button]` = UI Button

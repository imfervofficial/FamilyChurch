# Firestore Document Template

## Collection: app_config
## Document ID: version

Copy and paste this into Firebase Console when creating the document:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "downloadUrl": "https://your-download-url.com/app-release.apk",
  "releaseNotes": "• Fixed bottom navigation shrinking on Android 10+\n• Added system font size support\n• Added in-app update checker\n• Performance improvements",
  "forceUpdate": false,
  "minSupportedVersion": 1
}
```

## Field Types in Firebase Console

When adding fields manually in Firebase Console:

| Field Name | Type | Example Value |
|------------|------|---------------|
| versionCode | number | 2 |
| versionName | string | "1.1.0" |
| downloadUrl | string | "https://..." |
| releaseNotes | string | "• Bug fixes\n• New features" |
| forceUpdate | boolean | false |
| minSupportedVersion | number | 1 |

## Version History Template

Keep track of your releases:

### Version 1.1.0 (versionCode: 2)
- Release Date: 2024-01-XX
- Changes:
  - Fixed bottom navigation shrinking on Android 10+
  - Added system font size support
  - Added in-app update checker
- Download: [Link]
- Force Update: No

### Version 1.0 (versionCode: 1)
- Release Date: 2024-01-XX
- Initial Release
- Download: [Link]

## Update Scenarios

### Scenario 1: Optional Update
```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "downloadUrl": "https://...",
  "releaseNotes": "• Bug fixes\n• New features",
  "forceUpdate": false,
  "minSupportedVersion": 1
}
```
Result: Users can skip, app works normally

### Scenario 2: Recommended Update
```json
{
  "versionCode": 3,
  "versionName": "1.2.0",
  "downloadUrl": "https://...",
  "releaseNotes": "⭐ Recommended Update\n• Important bug fixes\n• Performance improvements",
  "forceUpdate": false,
  "minSupportedVersion": 1
}
```
Result: Users can skip but encouraged to update

### Scenario 3: Force Update
```json
{
  "versionCode": 4,
  "versionName": "1.3.0",
  "downloadUrl": "https://...",
  "releaseNotes": "⚠️ Required Update\n• Critical security fix\n• Must update to continue",
  "forceUpdate": true,
  "minSupportedVersion": 1
}
```
Result: Users must update, cannot skip

### Scenario 4: Block Old Versions
```json
{
  "versionCode": 5,
  "versionName": "2.0.0",
  "downloadUrl": "https://...",
  "releaseNotes": "🎉 Major Update\n• Complete redesign\n• New features\n• Breaking changes",
  "forceUpdate": false,
  "minSupportedVersion": 4
}
```
Result: Users with versionCode < 4 must update

## Release Notes Best Practices

### Good Examples:

```
"• Fixed crash on Android 10+
• Improved app performance
• Added dark mode support
• Bug fixes and improvements"
```

```
"🎉 What's New:
• New feature: Schedule management
• Fixed: Bottom navigation issue
• Improved: Font scaling
• Updated: UI improvements"
```

```
"⚠️ Critical Security Update
• Fixed security vulnerability
• Please update immediately
• No new features in this release"
```

### Bad Examples:

```
"Bug fixes"  // Too vague
```

```
"Fixed issue #123, #456, #789
Updated dependencies
Refactored code"  // Too technical
```

```
"This is a really long release note that goes on and on explaining every single detail of what was changed in the code and why we made those decisions..."  // Too long
```

## Testing Checklist

Before updating Firestore document:

- [ ] versionCode is higher than current version
- [ ] versionName follows semantic versioning
- [ ] downloadUrl is valid and accessible
- [ ] downloadUrl uses HTTPS
- [ ] releaseNotes are clear and concise
- [ ] forceUpdate is set correctly
- [ ] minSupportedVersion is appropriate
- [ ] Tested download link manually
- [ ] APK is signed correctly
- [ ] Tested on old version of app

# Family Church Android App

A modern Android application for church community management built with Jetpack Compose, Firebase, and Cloudinary.

## 🚀 Quick Setup

### Prerequisites
- Android Studio (latest version)
- JDK 11 or higher
- Firebase account
- Cloudinary account

### Initial Setup

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd FamilyChurch
   ```

2. **Configure Secrets (REQUIRED)**
   ```bash
   # Copy the template
   cp secrets.xml.template app/src/main/res/values/secrets.xml
   ```
   
   Then edit `app/src/main/res/values/secrets.xml` with your actual Cloudinary credentials:
   ```xml
   <string name="cloudinary_cloud_name">your_actual_cloud_name</string>
   <string name="cloudinary_api_key">your_actual_api_key</string>
   <string name="cloudinary_api_secret">your_actual_api_secret</string>
   ```

3. **Add Firebase Configuration**
   - Download `google-services.json` from Firebase Console
   - Place it in `app/` directory
   - **DO NOT** commit this file to version control

4. **Build the project**
   ```bash
   ./gradlew clean build
   ```

5. **Run the app**
   - Open in Android Studio
   - Click Run or use `./gradlew installDebug`

## 📁 Project Structure

```
FamilyChurch/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/familychurch/app/
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── AuthController.kt
│   │   │   │   ├── CloudinaryManager.kt
│   │   │   │   ├── PostsViewModel.kt
│   │   │   │   └── data/
│   │   │   └── res/
│   │   │       └── values/
│   │   │           └── secrets.xml (create this)
│   │   └── test/
│   ├── build.gradle.kts
│   └── google-services.json (add this)
├── secrets.xml.template (template file)
├── QUICK_START.md
├── SECURITY_FIXES.md
└── CODE_FIXES_SUMMARY.md
```

## 🔐 Security

This project implements several security best practices:

- ✅ No hardcoded credentials
- ✅ HTTPS-only network traffic
- ✅ ProGuard enabled for release builds
- ✅ Secrets excluded from version control

**Important**: Never commit these files:
- `app/src/main/res/values/secrets.xml`
- `app/google-services.json`

See [SECURITY_FIXES.md](SECURITY_FIXES.md) for detailed security information.

## 🛠️ Features

- **Authentication**: Firebase Authentication with email/password
- **Posts**: Create, like, and comment on posts
- **Media Upload**: Profile pictures and post images via Cloudinary
- **Notifications**: Real-time notifications for likes and comments
- **Songs**: Browse and view church songs with chords
- **YouTube Integration**: Watch church videos
- **Dark Mode**: System-based theme switching
- **Auto Updates**: In-app update checker for new versions

## 🧪 Testing

```bash
# Run unit tests
./gradlew test

# Run instrumented tests
./gradlew connectedAndroidTest

# Build release APK
./gradlew assembleRelease
```

## 📚 Documentation

- [QUICK_START.md](QUICK_START.md) - Quick setup guide
- [SECURITY_FIXES.md](SECURITY_FIXES.md) - Security improvements
- [CODE_FIXES_SUMMARY.md](CODE_FIXES_SUMMARY.md) - Complete fix list
- [QUICK_START_UPDATES.md](QUICK_START_UPDATES.md) - How to release app updates
- [UPDATE_SYSTEM_SETUP.md](UPDATE_SYSTEM_SETUP.md) - Detailed update system guide

## 🔧 Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose
- **Architecture**: MVVM
- **Backend**: Firebase (Auth, Firestore)
- **Media Storage**: Cloudinary
- **Navigation**: Compose Navigation
- **Networking**: Retrofit, OkHttp
- **Image Loading**: Coil

## 📱 Requirements

- Min SDK: 29 (Android 10)
- Target SDK: 36
- Compile SDK: 36

## 🤝 Contributing

1. Create a feature branch
2. Make your changes
3. Test thoroughly
4. Submit a pull request

**Important**: Never commit secrets or credentials!

## ⚠️ Common Issues

### Build fails with "Resource not found"
**Solution**: Ensure `secrets.xml` exists with all required values

### Cloudinary upload fails
**Solution**: Verify credentials in `secrets.xml`

### Network requests fail
**Solution**: Ensure all URLs use HTTPS

See [QUICK_START.md](QUICK_START.md) for more troubleshooting.

## 📄 License

[Your License Here]

## 👥 Team

[Your Team Information]

---

**Note**: This project has been audited and secured. See [SECURITY_FIXES.md](SECURITY_FIXES.md) for details.

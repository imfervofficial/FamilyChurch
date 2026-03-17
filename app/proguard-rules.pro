# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep all app classes
-keep class com.familychurch.app.** { *; }
-keepclassmembers class com.familychurch.app.** { *; }

# Keep Firebase classes
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-keepattributes *Annotation*

# Keep Cloudinary classes
-keep class com.cloudinary.** { *; }
-dontwarn com.cloudinary.**

# Keep Retrofit classes
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**

# Keep Gson classes for serialization
-keep class com.google.gson.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep data classes for Firebase
-keep class com.familychurch.app.data.** { *; }
-keepclassmembers class com.familychurch.app.data.** { *; }
-keep class com.familychurch.app.User { *; }
-keepclassmembers class com.familychurch.app.User { *; }
-keep class com.familychurch.app.Song { *; }
-keepclassmembers class com.familychurch.app.Song { *; }
-keep class com.familychurch.app.Setlist { *; }
-keepclassmembers class com.familychurch.app.Setlist { *; }

# Keep Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.familychurch.app.**$$serializer { *; }
-keepclassmembers class com.familychurch.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.familychurch.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Compose classes
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**
-keepclassmembers class androidx.compose.** { *; }

# Keep Coil classes
-keep class coil.** { *; }
-dontwarn coil.**

# Keep Accompanist classes
-keep class com.google.accompanist.** { *; }
-dontwarn com.google.accompanist.**

# Keep Navigation classes
-keep class androidx.navigation.** { *; }
-keepclassmembers class androidx.navigation.** { *; }

# Keep ViewModel classes
-keep class androidx.lifecycle.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Keep all enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep MainActivity and other activities
-keep class com.familychurch.app.MainActivity { *; }
-keep class * extends android.app.Activity
-keep class * extends androidx.activity.ComponentActivity

# Keep Application class
-keep class * extends android.app.Application

# Keep all @Composable functions
-keep @androidx.compose.runtime.Composable class * { *; }
-keep class * { @androidx.compose.runtime.Composable *; }

# Keep Rich Text Editor
-keep class com.mohamedrejeb.richeditor.** { *; }
-dontwarn com.mohamedrejeb.richeditor.**

# Security Crypto
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

# Prevent crashes from missing classes
-dontwarn java.lang.invoke.StringConcatFactory
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile
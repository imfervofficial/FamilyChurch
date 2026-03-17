package com.familychurch.app

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.content.Context

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

class ThemeManager(private val context: Context) {
    
    var themeMode by mutableStateOf(
        ThemeMode.valueOf(
            SecureStorage.loadThemeMode(context) ?: ThemeMode.SYSTEM.name
        )
    )
        private set
    
    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        // CWE-311: Use encrypted storage
        SecureStorage.saveThemeMode(context, mode.name)
    }
}

@Composable
fun rememberThemeManager(): ThemeManager {
    val context = LocalContext.current
    return remember { ThemeManager(context) }
}

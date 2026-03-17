package com.familychurch.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Performance optimizations for smooth scrolling like modern social media apps
 */

@Composable
fun rememberDpToPx(dp: Dp): Float {
    val density = LocalDensity.current
    return remember(dp, density) { with(density) { dp.toPx() } }
}

object ScrollOptimizations {
    // Reduce overdraw by limiting visible items
    const val VISIBLE_ITEMS_BUFFER = 3
    
    // Image loading optimizations
    const val IMAGE_CACHE_SIZE_MB = 50
    const val MEMORY_CACHE_PERCENTAGE = 0.25f
    
    // Animation durations for smooth transitions
    const val SCROLL_ANIMATION_DURATION = 150
    const val ITEM_ANIMATION_DURATION = 200
}
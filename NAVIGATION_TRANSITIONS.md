# Navigation Transitions Guide

## Current Implementation

### Smooth Slide Transitions
The app now uses smooth slide animations for all screen transitions using Jetpack Compose's built-in `AnimatedContentTransitionScope`.

### How It Works

**Forward Navigation** (entering new screen):
- New screen slides in from **right to left**
- Current screen slides out to the left
- Duration: 300ms

**Back Navigation** (going back):
- Previous screen slides in from **left to right**
- Current screen slides out to the right
- Duration: 300ms

### Implementation Details

```kotlin
NavHost(
    navController = navController,
    startDestination = HomeRoute,
    enterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = tween(300)
        )
    },
    exitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = tween(300)
        )
    },
    popEnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = tween(300)
        )
    },
    popExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = tween(300)
        )
    }
)
```

## Customization Options

### 1. Change Animation Speed
Adjust the `tween()` duration (in milliseconds):

```kotlin
// Faster (200ms)
animationSpec = tween(200)

// Slower (500ms)
animationSpec = tween(500)

// Default (300ms)
animationSpec = tween(300)
```

### 2. Change Animation Style

**Option A: Fade Transition**
```kotlin
enterTransition = { fadeIn(animationSpec = tween(300)) }
exitTransition = { fadeOut(animationSpec = tween(300)) }
popEnterTransition = { fadeIn(animationSpec = tween(300)) }
popExitTransition = { fadeOut(animationSpec = tween(300)) }
```

**Option B: Vertical Slide**
```kotlin
enterTransition = {
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Up,
        animationSpec = tween(300)
    )
}
exitTransition = {
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Up,
        animationSpec = tween(300)
    )
}
```

**Option C: Scale + Fade**
```kotlin
enterTransition = {
    scaleIn(initialScale = 0.9f) + fadeIn(animationSpec = tween(300))
}
exitTransition = {
    scaleOut(targetScale = 0.9f) + fadeOut(animationSpec = tween(300))
}
```

**Option D: No Animation (Instant)**
```kotlin
enterTransition = { EnterTransition.None }
exitTransition = { ExitTransition.None }
popEnterTransition = { EnterTransition.None }
popExitTransition = { ExitTransition.None }
```

### 3. Custom Easing Curves

```kotlin
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing

// Smooth deceleration
animationSpec = tween(300, easing = FastOutSlowInEasing)

// Material motion
animationSpec = tween(300, easing = LinearOutSlowInEasing)
```

### 4. Per-Screen Custom Transitions

You can override transitions for specific screens:

```kotlin
composable<PostDetailRoute>(
    enterTransition = {
        slideInVertically(
            initialOffsetY = { it },
            animationSpec = tween(400)
        )
    },
    exitTransition = {
        slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(400)
        )
    }
) { backStackEntry ->
    // Screen content
}
```

## Benefits

✅ **Native Performance** - Uses Compose's built-in animations (no external libraries)
✅ **Smooth 60 FPS** - Hardware accelerated
✅ **Customizable** - Easy to adjust speed, direction, and style
✅ **Consistent UX** - Follows Material Design guidelines
✅ **Small APK Size** - No additional dependencies

## No External Frameworks Needed

Jetpack Compose provides everything you need:
- `slideIntoContainer` / `slideOutOfContainer` - Slide animations
- `fadeIn` / `fadeOut` - Fade animations
- `scaleIn` / `scaleOut` - Scale animations
- `slideInVertically` / `slideInHorizontally` - Custom slide
- Combine animations with `+` operator

## Testing

Test the transitions by:
1. Navigate from Home → Songs → Song Detail
2. Press back button to see reverse animation
3. Navigate to Notifications and back
4. Click "View Post" and "Read More" buttons

All transitions should be smooth and consistent!

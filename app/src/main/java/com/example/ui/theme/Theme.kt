package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest
)

val ChromaCreamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
data class ClayPalette(
    val isDark: Boolean,
    val outerShadow: Color,
    val highlight: Color,
    val innerShadow: Color,
    val activeShadow: Color,
    val activeHighlight: Color,
    val activeInnerShadow: Color
)

val LocalClayPalette = staticCompositionLocalOf {
    ClayPalette(
        isDark = false,
        outerShadow = LightClayOuterShadow,
        highlight = LightClayHighlight,
        innerShadow = LightClayInnerShadow,
        activeShadow = LightPillActiveShadow,
        activeHighlight = LightPillActiveHighlight,
        activeInnerShadow = LightPillActiveInnerShadow
    )
}

@Composable
private fun animateColor(target: Color): Color {
    val c by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "theme_color"
    )
    return c
}

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animateColor(target.primary),
        onPrimary = animateColor(target.onPrimary),
        primaryContainer = animateColor(target.primaryContainer),
        onPrimaryContainer = animateColor(target.onPrimaryContainer),
        secondary = animateColor(target.secondary),
        onSecondary = animateColor(target.onSecondary),
        background = animateColor(target.background),
        onBackground = animateColor(target.onBackground),
        surface = animateColor(target.surface),
        onSurface = animateColor(target.onSurface),
        surfaceVariant = animateColor(target.surfaceVariant),
        onSurfaceVariant = animateColor(target.onSurfaceVariant),
        outline = animateColor(target.outline),
        outlineVariant = animateColor(target.outlineVariant),
        surfaceContainerLowest = animateColor(target.surfaceContainerLowest),
        surfaceContainerLow = animateColor(target.surfaceContainerLow),
        surfaceContainer = animateColor(target.surfaceContainer),
        surfaceContainerHigh = animateColor(target.surfaceContainerHigh),
        surfaceContainerHighest = animateColor(target.surfaceContainerHighest),
        inverseSurface = animateColor(target.inverseSurface),
        inverseOnSurface = animateColor(target.inverseOnSurface),
        inversePrimary = animateColor(target.inversePrimary)
    )
}

@Composable
fun ColorifyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = animatedColorScheme(if (darkTheme) DarkColorScheme else LightColorScheme)
    val clayPalette = ClayPalette(
        isDark = darkTheme,
        outerShadow = animateColor(if (darkTheme) DarkClayOuterShadow else LightClayOuterShadow),
        highlight = animateColor(if (darkTheme) DarkClayHighlight else LightClayHighlight),
        innerShadow = animateColor(if (darkTheme) DarkClayInnerShadow else LightClayInnerShadow),
        activeShadow = animateColor(if (darkTheme) DarkPillActiveShadow else LightPillActiveShadow),
        activeHighlight = animateColor(if (darkTheme) DarkPillActiveHighlight else LightPillActiveHighlight),
        activeInnerShadow = animateColor(if (darkTheme) DarkPillActiveInnerShadow else LightPillActiveInnerShadow)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalClayPalette provides clayPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChromaCreamTypography,
            shapes = ChromaCreamShapes,
            content = content
        )
    }
}

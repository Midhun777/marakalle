package com.marakalle.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.marakalle.app.domain.ThemeMode

val LocalMarakalleColors = staticCompositionLocalOf { MarakalleLightColors }

object MarakalleTheme {
    val colors: MarakalleColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMarakalleColors.current
}

@Composable
fun MarakalleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = if (darkTheme) MarakalleDarkColors else MarakalleLightColors

    val materialColors = if (darkTheme) {
        darkColorScheme(
            primary = palette.vermilion,
            onPrimary = palette.onVermilion,
            secondary = palette.marigold,
            onSecondary = palette.onMarigold,
            tertiary = palette.teal,
            onTertiary = palette.onTeal,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.border,
            outlineVariant = palette.divider,
            error = palette.berry,
            onError = palette.onBerry,
        )
    } else {
        lightColorScheme(
            primary = palette.vermilionDeep,
            onPrimary = palette.onVermilion,
            secondary = palette.marigold,
            onSecondary = palette.onMarigold,
            tertiary = palette.teal,
            onTertiary = palette.onTeal,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.border,
            outlineVariant = palette.divider,
            error = palette.berry,
            onError = palette.onBerry,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalMarakalleColors provides palette) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = MarakalleTypography,
            content = content,
        )
    }
}

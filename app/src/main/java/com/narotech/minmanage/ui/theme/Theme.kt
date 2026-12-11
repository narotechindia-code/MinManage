package com.narotech.minmanage.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System Default"),
    LIGHT("light", "Light Mode"),
    DARK("dark", "Dark Mode");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

private val MinManageShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MinManageTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.LOGO_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPreset.primaryDark,
            onPrimary = Color.White,
            primaryContainer = MinManageColors.DarkSurfaceVariant,
            onPrimaryContainer = MinManageColors.DarkTextPrimary,
            secondary = MinManageColors.DarkSecondaryAccent,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF1D2C4D),
            onSecondaryContainer = MinManageColors.DarkTextPrimary,
            tertiary = MinManageColors.VioletBlue,
            background = MinManageColors.DarkBackground,
            onBackground = MinManageColors.DarkTextPrimary,
            surface = MinManageColors.DarkSurface,
            onSurface = MinManageColors.DarkTextPrimary,
            surfaceVariant = MinManageColors.DarkSurfaceVariant,
            onSurfaceVariant = MinManageColors.DarkTextSecondary,
            outline = MinManageColors.DarkBorder,
            outlineVariant = Color(0xFF1E293B),
            error = Color(0xFFEF4444),
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPreset.primaryLight,
            onPrimary = Color.White,
            primaryContainer = MinManageColors.SoftHighlightBlue,
            onPrimaryContainer = MinManageColors.CobaltDeep,
            secondary = accentPreset.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEFF3FF),
            onSecondaryContainer = MinManageColors.RoyalBlue,
            tertiary = MinManageColors.VioletBlue,
            background = MinManageColors.LightBackground,
            onBackground = MinManageColors.LightTextPrimary,
            surface = MinManageColors.LightSurface,
            onSurface = MinManageColors.LightTextPrimary,
            surfaceVariant = MinManageColors.LightSurfaceVariant,
            onSurfaceVariant = MinManageColors.LightTextSecondary,
            outline = MinManageColors.LightBorder,
            outlineVariant = Color(0xFFEEF2FA),
            error = MinManageColors.ErrorRed,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MinManageTypography,
        shapes = MinManageShapes,
        content = content
    )
}

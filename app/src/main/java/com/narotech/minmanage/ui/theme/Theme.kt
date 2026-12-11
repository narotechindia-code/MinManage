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
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    PURE_DARK("pure_dark", "Pure Dark"),
    GRAY_DARK("gray_dark", "Gray Dark");

    companion object {
        fun fromId(id: String): ThemeMode = when (id) {
            "dark" -> PURE_DARK
            else -> entries.firstOrNull { it.id == id } ?: SYSTEM
        }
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
    customAccentHex: Long = 0xFF1045DDL,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) ThemeMode.PURE_DARK else ThemeMode.LIGHT
        else -> themeMode
    }
    val isDark = effectiveMode == ThemeMode.PURE_DARK || effectiveMode == ThemeMode.GRAY_DARK

    val primaryLightColor = if (accentPreset == AccentPreset.CUSTOM) Color(customAccentHex) else accentPreset.primaryLight
    val primaryDarkColor = if (accentPreset == AccentPreset.CUSTOM) Color(customAccentHex) else accentPreset.primaryDark

    val colorScheme = when (effectiveMode) {
        ThemeMode.PURE_DARK -> darkColorScheme(
            primary = primaryDarkColor,
            onPrimary = Color.White,
            primaryContainer = primaryDarkColor.copy(alpha = 0.22f),
            onPrimaryContainer = MinManageColors.DarkTextPrimary,
            secondary = MinManageColors.DarkSecondaryAccent,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF1A1A1A),
            onSecondaryContainer = MinManageColors.DarkTextPrimary,
            tertiary = MinManageColors.VioletBlue,
            background = MinManageColors.PureDarkBackground,
            onBackground = MinManageColors.DarkTextPrimary,
            surface = MinManageColors.PureDarkSurface,
            onSurface = MinManageColors.DarkTextPrimary,
            surfaceVariant = MinManageColors.PureDarkSurfaceVariant,
            onSurfaceVariant = MinManageColors.DarkTextSecondary,
            outline = MinManageColors.PureDarkBorder,
            outlineVariant = Color(0xFF1B1B1B),
            error = Color(0xFFEF4444),
            onError = Color.White
        )
        ThemeMode.GRAY_DARK -> darkColorScheme(
            primary = primaryDarkColor,
            onPrimary = Color.White,
            primaryContainer = primaryDarkColor.copy(alpha = 0.22f),
            onPrimaryContainer = MinManageColors.DarkTextPrimary,
            secondary = MinManageColors.DarkSecondaryAccent,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF262626),
            onSecondaryContainer = MinManageColors.DarkTextPrimary,
            tertiary = MinManageColors.VioletBlue,
            background = MinManageColors.GrayDarkBackground,
            onBackground = MinManageColors.DarkTextPrimary,
            surface = MinManageColors.GrayDarkSurface,
            onSurface = MinManageColors.DarkTextPrimary,
            surfaceVariant = MinManageColors.GrayDarkSurfaceVariant,
            onSurfaceVariant = MinManageColors.DarkTextSecondary,
            outline = MinManageColors.GrayDarkBorder,
            outlineVariant = Color(0xFF2D2D2D),
            error = Color(0xFFEF4444),
            onError = Color.White
        )
        else -> lightColorScheme(
            primary = primaryLightColor,
            onPrimary = Color.White,
            primaryContainer = primaryLightColor.copy(alpha = 0.14f),
            onPrimaryContainer = primaryLightColor,
            secondary = accentPreset.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEFF3FF),
            onSecondaryContainer = primaryLightColor,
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

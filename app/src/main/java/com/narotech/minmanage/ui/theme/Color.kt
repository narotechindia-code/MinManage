package com.narotech.minmanage.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Color tokens programmatically extracted from the official MinManage logo (Assets/logo.png).
 * Deep Cobalt (#0031A7), Royal Blue (#1045DD), Electric Blue (#2A4DEE), Violet-Blue (#6860FF).
 */
object MinManageColors {
    // Extracted Logo Core Palette
    val CobaltDeep = Color(0xFF0031A7)
    val RoyalBlue = Color(0xFF1045DD)
    val ElectricBlue = Color(0xFF2A4DEE)
    val VioletBlue = Color(0xFF6860FF)
    val SoftHighlightBlue = Color(0xFFE8EDFF)
    val FoldedCornerTint = Color(0xFFD8E8F8)

    // Light Surface & Text Tokens
    val LightBackground = Color(0xFFF8FAFF)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFF0F4FF)
    val LightBorder = Color(0xFFE2E8F6)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF64748B)

    // Dark Surface & Text Tokens (Pure Dark AMOLED & Gray Dark)
    val PureDarkBackground = Color(0xFF000000)
    val PureDarkSurface = Color(0xFF0A0A0A)
    val PureDarkSurfaceVariant = Color(0xFF141414)
    val PureDarkBorder = Color(0xFF242424)

    val GrayDarkBackground = Color(0xFF121212)
    val GrayDarkSurface = Color(0xFF1C1C1C)
    val GrayDarkSurfaceVariant = Color(0xFF262626)
    val GrayDarkBorder = Color(0xFF363636)

    val DarkTextPrimary = Color(0xFFF5F5F5)
    val DarkTextSecondary = Color(0xFFA3A3A3)
    val DarkPrimaryAccent = Color(0xFF5C7CFA)
    val DarkSecondaryAccent = Color(0xFF7C8BFF)

    // Semantic / Status Tokens
    val SuccessGreen = Color(0xFF16A34A)
    val WarningAmber = Color(0xFFD97706)
    val ErrorRed = Color(0xFFDC2626)

    // Category Icon Tints (Cohesive with blue-forward brand)
    val CategoryPhoto = Color(0xFF2A4DEE)
    val CategoryVideo = Color(0xFF6860FF)
    val CategoryMusic = Color(0xFF0EA5E9)
    val CategoryDoc = Color(0xFF1045DD)
    val CategoryArchive = Color(0xFF0031A7)
    val CategoryApk = Color(0xFF16A34A)
    val CategoryOther = Color(0xFF64748B)

    val LogoGradientBrush = Brush.linearGradient(
        colors = listOf(VioletBlue, ElectricBlue, RoyalBlue, CobaltDeep)
    )
}

enum class AccentPreset(
    val id: String,
    val label: String,
    val primaryLight: Color,
    val secondaryLight: Color,
    val primaryDark: Color
) {
    LOGO_BLUE(
        id = "logo_blue",
        label = "MinManage Blue (Default)",
        primaryLight = MinManageColors.RoyalBlue,
        secondaryLight = MinManageColors.ElectricBlue,
        primaryDark = MinManageColors.DarkPrimaryAccent
    ),
    COBALT(
        id = "cobalt",
        label = "Deep Cobalt",
        primaryLight = MinManageColors.CobaltDeep,
        secondaryLight = MinManageColors.RoyalBlue,
        primaryDark = Color(0xFF4F74FF)
    ),
    VIOLET_BLUE(
        id = "violet_blue",
        label = "Violet-Blue",
        primaryLight = MinManageColors.VioletBlue,
        secondaryLight = MinManageColors.ElectricBlue,
        primaryDark = Color(0xFF8B84FF)
    ),
    ELECTRIC(
        id = "electric",
        label = "Electric Blue",
        primaryLight = MinManageColors.ElectricBlue,
        secondaryLight = MinManageColors.VioletBlue,
        primaryDark = Color(0xFF6B85FF)
    ),
    CUSTOM(
        id = "custom",
        label = "Custom",
        primaryLight = MinManageColors.RoyalBlue,
        secondaryLight = MinManageColors.ElectricBlue,
        primaryDark = MinManageColors.DarkPrimaryAccent
    );

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: LOGO_BLUE
    }
}

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    DARK("Gelap"),
    LIGHT("Terang"),
    SYSTEM("Sistem")
}

enum class AccentPreset(val label: String, val color: Color) {
    CHAMPAGNE_GOLD("Emas", ChampagneGold),
    IVORY_PEARL("Gading", AccentPearl),
    ROSE_QUARTZ("Mawar", AccentRoseQuartz),
    SAGE_EMERALD("Zamrud", AccentSageEmerald)
}

enum class CornerStyle(val label: String, val radiusDp: Dp) {
    ROUNDED_24("24 dp", 24.dp),
    SOFT_14("14 dp", 14.dp),
    SHARP_4("4 dp", 4.dp)
}

val LocalEditorialCornerDp = compositionLocalOf { 24.dp }

private fun buildDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = CharcoalBlack,
    primaryContainer = accent.copy(alpha = 0.16f),
    onPrimaryContainer = IvoryWhite,
    secondary = accent,
    onSecondary = CharcoalBlack,
    secondaryContainer = CharcoalSurfaceVariant,
    onSecondaryContainer = IvoryWhite,
    tertiary = accent,
    onTertiary = CharcoalBlack,
    tertiaryContainer = CharcoalSurfaceVariant,
    onTertiaryContainer = IvoryWhite,
    background = CharcoalBlack,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = IvoryTextSecondary,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutlineVariant,
    surfaceDim = CharcoalBlack,
    surfaceBright = Color(0xFF2C2C31),
    surfaceContainerLowest = CharcoalBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = Color(0xFF1B1B1E),
    surfaceContainerHigh = CharcoalSurfaceVariant,
    surfaceContainerHighest = Color(0xFF29292D),
    error = DeleteCrimsonDark,
    onError = Color.White,
    errorContainer = DeleteCrimsonDark.copy(alpha = 0.18f),
    onErrorContainer = DeleteCrimsonDark
)

private fun buildLightColorScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = CharcoalBlack,
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = CharcoalText,
    secondary = accent,
    onSecondary = CharcoalBlack,
    secondaryContainer = IvorySurfaceVariant,
    onSecondaryContainer = CharcoalText,
    tertiary = accent,
    onTertiary = CharcoalBlack,
    tertiaryContainer = IvorySurfaceVariant,
    onTertiaryContainer = CharcoalText,
    background = IvoryWhite,
    onBackground = CharcoalText,
    surface = IvoryCardSurface,
    onSurface = CharcoalText,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = CharcoalTextSecondary,
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    surfaceDim = IvorySurfaceVariant,
    surfaceBright = IvoryCardSurface,
    surfaceContainerLowest = IvoryCardSurface,
    surfaceContainerLow = Color(0xFFF7F4EF),
    surfaceContainer = Color(0xFFF3EFE9),
    surfaceContainerHigh = IvorySurfaceVariant,
    surfaceContainerHighest = Color(0xFFE9E4DB),
    error = DeleteCrimson,
    onError = Color.White,
    errorContainer = DeleteCrimson.copy(alpha = 0.14f),
    onErrorContainer = DeleteCrimson
)

@Composable
fun OneGalleryTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = false,
    accentPreset: AccentPreset = AccentPreset.CHAMPAGNE_GOLD,
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_24,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(accentPreset.color)
        else -> buildLightColorScheme(accentPreset.color)
    }

    val cardRadius = cornerStyle.radiusDp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((cardRadius * 0.35f).coerceAtLeast(2.dp)),
        small = RoundedCornerShape((cardRadius * 0.6f).coerceAtLeast(4.dp)),
        medium = RoundedCornerShape(cardRadius),
        large = RoundedCornerShape(cardRadius),
        extraLarge = RoundedCornerShape((cardRadius + 4.dp).coerceAtMost(28.dp))
    )

    CompositionLocalProvider(LocalEditorialCornerDp provides cardRadius) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}

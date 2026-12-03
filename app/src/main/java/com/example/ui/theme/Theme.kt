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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val OneUiDarkColorScheme = darkColorScheme(
    primary = OneUiBlueDark,
    onPrimary = Color(0xFF001C3A),
    primaryContainer = OneUiBlueContainerDark,
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = GalleryCoralDark,
    onSecondary = Color(0xFF440011),
    secondaryContainer = GalleryCoralContainerDark,
    onSecondaryContainer = Color(0xFFFFD9E0),
    tertiary = CloudEmeraldDark,
    onTertiary = Color(0xFF002916),
    tertiaryContainer = CloudEmeraldContainerDark,
    onTertiaryContainer = Color(0xFFB7F7D8),
    background = OneUiDarkBackground,
    onBackground = OneUiDarkOnBackground,
    surface = OneUiDarkSurface,
    onSurface = OneUiDarkOnSurface,
    surfaceVariant = OneUiDarkSurfaceVariant,
    onSurfaceVariant = OneUiDarkOnSurfaceVariant,
    outline = OneUiDarkOutline,
    outlineVariant = OneUiDarkOutlineVariant,
    error = DangerRedDark,
    onError = Color(0xFF3E0003)
)

private val OneUiLightColorScheme = lightColorScheme(
    primary = OneUiBlue,
    onPrimary = Color.White,
    primaryContainer = OneUiBlueContainerLight,
    onPrimaryContainer = Color(0xFF002752),
    secondary = GalleryCoral,
    onSecondary = Color.White,
    secondaryContainer = GalleryCoralContainerLight,
    onSecondaryContainer = Color(0xFF470011),
    tertiary = CloudEmerald,
    onTertiary = Color.White,
    tertiaryContainer = CloudEmeraldContainerLight,
    onTertiaryContainer = Color(0xFF002E18),
    background = OneUiLightBackground,
    onBackground = OneUiLightOnBackground,
    surface = OneUiLightSurface,
    onSurface = OneUiLightOnSurface,
    surfaceVariant = OneUiLightSurfaceVariant,
    onSurfaceVariant = OneUiLightOnSurfaceVariant,
    outline = OneUiLightOutline,
    outlineVariant = OneUiLightOutlineVariant,
    error = DangerRed,
    onError = Color.White
)

val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun OneGalleryTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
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
        darkTheme -> OneUiDarkColorScheme
        else -> OneUiLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = OneUiShapes,
        content = content
    )
}

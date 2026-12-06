package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = SkyPrimaryDark,
    onPrimary = ObsidianBlack,
    primaryContainer = SkySoftDark,
    onPrimaryContainer = SkyPrimaryDark,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = InkWhite,
    tertiary = SkyAccent,
    onTertiary = ObsidianBlack,
    tertiaryContainer = HighCharcoal,
    onTertiaryContainer = SkyPrimaryDark,
    background = ObsidianBlack,
    onBackground = InkWhite,
    surface = CharcoalSurface,
    onSurface = InkWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = Color(0xFF0C111B),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = HighCharcoal,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorRedDark,
    onError = ObsidianBlack
)

private val LightColorScheme = lightColorScheme(
    primary = SkyPrimaryLight,
    onPrimary = PureWhite,
    primaryContainer = SkySoftLight,
    onPrimaryContainer = Color(0xFF075985),
    secondary = InkBlack,
    onSecondary = PureWhite,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = InkBlack,
    tertiary = SkyAccent,
    onTertiary = PureWhite,
    tertiaryContainer = SkySoftLight,
    onTertiaryContainer = Color(0xFF0369A1),
    background = SoftWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftWhite,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = SurfaceVariantLight,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorRedLight,
    onError = PureWhite
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AmrAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

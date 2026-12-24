package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberSecondaryContainer,
    onSecondaryContainer = OnAmberSecondaryContainer,
    tertiary = TerracottaTertiary,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = LightBackground,
    onBackground = InkOnLight,
    surface = LightSurface,
    onSurface = InkOnLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedInkOnLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = TerracottaTertiary,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = SagePrimary,
    onPrimary = OnSagePrimary,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = OnSagePrimaryContainer,
    secondary = HoneySecondary,
    onSecondary = OnHoneySecondary,
    secondaryContainer = HoneySecondaryContainer,
    onSecondaryContainer = OnHoneySecondaryContainer,
    tertiary = CoralTertiary,
    onTertiary = OnCoralTertiary,
    tertiaryContainer = CoralTertiaryContainer,
    onTertiaryContainer = OnCoralTertiaryContainer,
    background = DarkBackground,
    onBackground = InkOnDark,
    surface = DarkSurface,
    onSurface = InkOnDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = MutedInkOnDark,
    surfaceContainerLowest = Color(0xFF090E0C),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = CoralTertiary,
    onError = OnCoralTertiary,
)

private val OledColors = darkColorScheme(
    primary = OledEmeraldPrimary,
    onPrimary = OnSagePrimary,
    primaryContainer = Color(0xFF093B31),
    onPrimaryContainer = OnSagePrimaryContainer,
    secondary = OledAmberSecondary,
    onSecondary = OnHoneySecondary,
    secondaryContainer = Color(0xFF3E2605),
    onSecondaryContainer = OnHoneySecondaryContainer,
    tertiary = OledCoralTertiary,
    onTertiary = OnCoralTertiary,
    tertiaryContainer = Color(0xFF471812),
    onTertiaryContainer = OnCoralTertiaryContainer,
    background = OledBackground,
    onBackground = InkOnDark,
    surface = OledSurface,
    onSurface = InkOnDark,
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = MutedInkOnDark,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = OledSurfaceContainerLow,
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledSurfaceContainerHigh,
    surfaceContainerHighest = OledSurfaceVariant,
    outline = OledOutline,
    outlineVariant = OledOutlineVariant,
    error = OledCoralTertiary,
    onError = OnCoralTertiary,
)

private val OceanColors = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = OceanPrimaryContainer,
    onPrimaryContainer = OnOceanPrimaryContainer,
    secondary = OceanSecondary,
    onSecondary = Color.White,
    secondaryContainer = OceanSecondaryContainer,
    onSecondaryContainer = OnOceanSecondaryContainer,
    tertiary = OceanTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6DFD5),
    onTertiaryContainer = Color(0xFF431E0E),
    background = OceanBackground,
    onBackground = OceanInk,
    surface = OceanSurface,
    onSurface = OceanInk,
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = OceanMutedInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = OceanSurfaceContainerLow,
    surfaceContainer = OceanSurface,
    surfaceContainerHigh = OceanSurfaceContainerHigh,
    surfaceContainerHighest = OceanSurfaceVariant,
    outline = OceanOutline,
    outlineVariant = OceanOutlineVariant,
    error = TerracottaTertiary,
    onError = Color.White,
)

val StudentHubShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class AppThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("ورق دافئ"),
    DARK("داكن"),
    OLED("ليلي OLED"),
    OCEAN("أزرق هادئ"),
}

@Composable
fun StudentHubTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.SYSTEM -> if (isSystemInDarkTheme()) DarkColors else LightColors
        AppThemeMode.LIGHT -> LightColors
        AppThemeMode.DARK -> DarkColors
        AppThemeMode.OLED -> OledColors
        AppThemeMode.OCEAN -> OceanColors
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudentHubTypography,
            shapes = StudentHubShapes,
            content = content,
        )
    }
}

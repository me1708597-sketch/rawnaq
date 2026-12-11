package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RawnaqLightColorScheme = lightColorScheme(
    primary = RosePlumPrimary,
    onPrimary = Color.White,
    primaryContainer = RosePlumLight,
    onPrimaryContainer = RosePlumDark,
    secondary = ChampagneGoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = ChampagneGoldLight,
    onSecondaryContainer = DeepInkText,
    tertiary = BotanicalSageTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BotanicalSageLight,
    onTertiaryContainer = DeepInkText,
    background = SilkIvoryBackground,
    onBackground = DeepInkText,
    surface = SoftPearlSurface,
    onSurface = DeepInkText,
    surfaceVariant = BlushCreamContainer,
    onSurfaceVariant = MutedPlumText,
    surfaceContainerLowest = SoftPearlSurface,
    surfaceContainerLow = SilkIvoryBackground,
    surfaceContainer = BlushCreamContainer,
    surfaceContainerHigh = WarmTaupeVariant,
    outline = SubtleOutline,
    error = ErrorCrimson,
    onError = Color.White
)

private val RawnaqDarkColorScheme = darkColorScheme(
    primary = RosePetalDarkPrimary,
    onPrimary = RosePlumDark,
    primaryContainer = RosePlumPrimary,
    onPrimaryContainer = Color.White,
    secondary = ChampagneGoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A3321),
    onSecondaryContainer = ChampagneGoldLight,
    tertiary = Color(0xFF8CC4B4),
    onTertiary = Color(0xFF10332A),
    tertiaryContainer = BotanicalSageTertiary,
    onTertiaryContainer = Color.White,
    background = VelvetNightBackground,
    onBackground = WarmIvoryText,
    surface = VelvetSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = VelvetContainer,
    onSurfaceVariant = SoftTaupeDarkText,
    surfaceContainerLowest = VelvetNightBackground,
    surfaceContainerLow = VelvetSurface,
    surfaceContainer = VelvetContainer,
    surfaceContainerHigh = Color(0xFF3A2B30),
    outline = Color(0xFF56444A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val RawnaqShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RawnaqTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RawnaqDarkColorScheme else RawnaqLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RawnaqTypography,
        shapes = RawnaqShapes,
        content = content
    )
}

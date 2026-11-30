package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ConsoleObsidian,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = Color(0xFFB8F5FF),
    secondary = SignalEmerald,
    onSecondary = ConsoleObsidian,
    secondaryContainer = DeepEmeraldContainer,
    onSecondaryContainer = Color(0xFFB0FFD4),
    tertiary = AmberVolt,
    onTertiary = ConsoleObsidian,
    tertiaryContainer = DeepAmberContainer,
    onTertiaryContainer = Color(0xFFFFE099),
    error = CrimsonLaser,
    onError = Color.White,
    errorContainer = DeepCrimsonContainer,
    onErrorContainer = Color(0xFFFFB3BD),
    background = ConsoleObsidian,
    onBackground = TextPrimaryDark,
    surface = ConsoleSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = ConsoleSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ConsoleSlate,
    surfaceContainer = ConsoleSurface,
    surfaceContainerHigh = ConsoleSurfaceElevated,
    outline = ConsoleBorder,
    outlineVariant = Color(0xFF1E2D4A)
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlueLight,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = Color(0xFF001F2A),
    secondary = SecondaryTealLight,
    onSecondary = Color.White,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = Color(0xFF002112),
    tertiary = TertiaryAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiaryContainer = Color(0xFF271900),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = StudioIce,
    onBackground = TextPrimaryLight,
    surface = StudioWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = StudioCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = StudioIce,
    surfaceContainer = StudioCard,
    surfaceContainerHigh = Color(0xFFDDE6F2),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UsbCastTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}

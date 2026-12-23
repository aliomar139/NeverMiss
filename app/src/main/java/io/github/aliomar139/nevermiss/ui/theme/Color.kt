package io.github.aliomar139.nevermiss.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal val NeverMissLightColors = lightColorScheme(
    primary = Color(0xFFB71F28),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF560B12),
    inversePrimary = Color(0xFFFFB3AC),
    secondary = Color(0xFF785450),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6DFDB),
    onSecondaryContainer = Color(0xFF411C1A),
    tertiary = Color(0xFF745827),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE6BC),
    onTertiaryContainer = Color(0xFF3C2807),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF241719),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF241719),
    surfaceVariant = Color(0xFFF3E7E6),
    onSurfaceVariant = Color(0xFF624947),
    surfaceTint = Color(0xFFB71F28),
    surfaceDim = Color(0xFFE8D6D4),
    surfaceBright = Color(0xFFFFF8F7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0EE),
    surfaceContainer = Color(0xFFFAEAE8),
    surfaceContainerHigh = Color(0xFFF5E3E0),
    surfaceContainerHighest = Color(0xFFEEDBD9),
    inverseSurface = Color(0xFF362729),
    inverseOnSurface = Color(0xFFFFECE9),
    outline = Color(0xFF896E6B),
    outlineVariant = Color(0xFFE5CAC6),
    error = Color(0xFF9E2639),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFD9DE),
    onErrorContainer = Color(0xFF57091F),
    scrim = Color(0xFF000000)
)

internal val NeverMissDarkColors = darkColorScheme(
    primary = Color(0xFFFFB3AC),
    onPrimary = Color(0xFF5C0C15),
    primaryContainer = Color(0xFF72171F),
    onPrimaryContainer = Color(0xFFFFDAD6),
    inversePrimary = Color(0xFFB71F28),
    secondary = Color(0xFFE9BDB7),
    onSecondary = Color(0xFF462724),
    secondaryContainer = Color(0xFF563333),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFFE8C487),
    onTertiary = Color(0xFF3D290A),
    tertiaryContainer = Color(0xFF573E1D),
    onTertiaryContainer = Color(0xFFFCE6BC),
    background = Color(0xFF200F12),
    onBackground = Color(0xFFFDE9E7),
    surface = Color(0xFF200F12),
    onSurface = Color(0xFFFDE9E7),
    surfaceVariant = Color(0xFF40282B),
    onSurfaceVariant = Color(0xFFE2C1BE),
    surfaceTint = Color(0xFFFFB3AC),
    surfaceDim = Color(0xFF200F12),
    surfaceBright = Color(0xFF513336),
    surfaceContainerLowest = Color(0xFF190B0E),
    surfaceContainerLow = Color(0xFF2A171A),
    surfaceContainer = Color(0xFF311C20),
    surfaceContainerHigh = Color(0xFF3B2327),
    surfaceContainerHighest = Color(0xFF482D31),
    inverseSurface = Color(0xFFF3DCDA),
    inverseOnSurface = Color(0xFF3C282A),
    outline = Color(0xFFA78985),
    outlineVariant = Color(0xFF5E3C3D),
    error = Color(0xFFFFB0BB),
    onError = Color(0xFF5F1029),
    errorContainer = Color(0xFF731E35),
    onErrorContainer = Color(0xFFFFD9DE),
    scrim = Color(0xFF000000)
)

val BrandAccent: Color @Composable get() = MaterialTheme.colorScheme.primary
val BrandAccentContainer: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
val OnBrandAccentContainer: Color @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
val NeutralBorder: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
val NeutralSurfaceVariant: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
val NeutralTextPrimary: Color @Composable get() = MaterialTheme.colorScheme.onSurface
val NeutralTextSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val NeutralTextTertiary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val AlertRed: Color @Composable get() = MaterialTheme.colorScheme.error
val AlertRedContainer: Color @Composable get() = MaterialTheme.colorScheme.errorContainer
val OnAlertRedContainer: Color @Composable get() = MaterialTheme.colorScheme.onErrorContainer
val WarningAmber: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val WarningAmberContainer: Color @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
val OnWarningAmberContainer: Color @Composable get() = MaterialTheme.colorScheme.onTertiaryContainer
val ProgressAccent: Color @Composable get() = MaterialTheme.colorScheme.secondary
val ProgressAccentContainer: Color @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val SuccessGreen: Color @Composable get() = if (isDarkSurface()) Color(0xFFA3D3AB) else Color(0xFF29673E)
val SuccessGreenContainer: Color @Composable get() = if (isDarkSurface()) Color(0xFF203D29) else Color(0xFFE4F1E4)
val OnSuccessGreenContainer: Color @Composable get() = if (isDarkSurface()) Color(0xFFBDE8C2) else Color(0xFF205330)

@Composable
private fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.4f

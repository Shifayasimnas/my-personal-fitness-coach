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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = MintEmeraldDark,
    onPrimary = DeepPineOnPrimary,
    primaryContainer = PineContainerDark,
    onPrimaryContainer = MintInkDark,
    secondary = SageSecondaryDark,
    onSecondary = CharcoalForest,
    secondaryContainer = DarkSageContainer,
    onSecondaryContainer = MistSageContainer,
    tertiary = CoralDark,
    onTertiary = DeepTerracottaInk,
    tertiaryContainer = TerracottaContainerDark,
    onTertiaryContainer = SoftApricotContainer,
    background = DeepCharcoalBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceMid,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DeepCharcoalBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceMid,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
)

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = PureWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = DeepForestInk,
    secondary = WarmSlate,
    onSecondary = PureWhite,
    secondaryContainer = MistSageContainer,
    onSecondaryContainer = CharcoalForest,
    tertiary = TerracottaAccent,
    onTertiary = PureWhite,
    tertiaryContainer = SoftApricotContainer,
    onTertiaryContainer = DeepTerracottaInk,
    background = WarmAlabasterBg,
    onBackground = InkPrimary,
    surface = CrispSurface,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceContainerLight,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = SubtleOutline,
    outlineVariant = SubtleOutlineVariant,
)

val FitnessShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FitnessCoachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FitnessShapes,
        content = content,
    )
}

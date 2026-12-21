package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = OchreTertiary,
    onTertiary = OchreOnTertiary,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OchreOnContainer,
    background = ParchmentBackground,
    onBackground = InkOnBackground,
    surface = CreamSurface,
    onSurface = InkOnBackground,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = SlateOnSurfaceVariant,
    surfaceContainerLowest = CreamSurface,
    surfaceContainerLow = Color(0xFFF7F3EC),
    surfaceContainer = SandSurfaceVariant,
    surfaceContainerHigh = SandSurfaceContainer,
    surfaceContainerHighest = Color(0xFFE5DDD1),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = MutedCrimson,
    onError = Color.White,
    errorContainer = MutedCrimsonContainer,
    onErrorContainer = Color(0xFF5D1212),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkTerracottaSecondary,
    onSecondary = DarkTerracottaOnSecondary,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = DarkTerracottaOnContainer,
    tertiary = DarkOchreTertiary,
    onTertiary = DarkOchreOnTertiary,
    tertiaryContainer = DarkOchreContainer,
    onTertiaryContainer = DarkOchreOnContainer,
    background = DarkEspressoBackground,
    onBackground = IvoryOnDark,
    surface = DarkPineSurface,
    onSurface = IvoryOnDark,
    surfaceVariant = DarkPineSurfaceVariant,
    onSurfaceVariant = WarmMutedOnDark,
    surfaceContainerLowest = Color(0xFF0E1110),
    surfaceContainerLow = DarkPineSurface,
    surfaceContainer = DarkPineSurfaceVariant,
    surfaceContainerHigh = DarkPineSurfaceContainer,
    surfaceContainerHighest = Color(0xFF333A36),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF29B9B),
    onError = Color(0xFF4D1010),
    errorContainer = Color(0xFF5F1D1D),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Immutable
data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
)

private val LightSemanticColors = SemanticColors(
    success = BotanicalSuccess,
    successContainer = BotanicalSuccessContainer,
    onSuccessContainer = Color(0xFF0E442C),
)

private val DarkSemanticColors = SemanticColors(
    success = Color(0xFF7FD9AF),
    successContainer = Color(0xFF133B29),
    onSuccessContainer = Color(0xFFC5F3DC),
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val SavoirShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SavoirTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    androidx.compose.runtime.CompositionLocalProvider(
        LocalSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SavoirShapes,
            content = content,
        )
    }
}

object SavoirExtras {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}

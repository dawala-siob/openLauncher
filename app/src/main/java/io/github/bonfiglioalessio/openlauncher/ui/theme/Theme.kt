package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1C1E),
    onPrimary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF121214),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
)

private val SiobiBwColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0A0A0A),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFD6D6D6),
)

@Composable
fun OpenLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScale: Float = 1f,
    siobiBw: Boolean = false,
    accent: Color = Color(0xFFF2B705),
    cardRadiusDp: Int = 16,
    content: @Composable () -> Unit,
) {
    val base = when {
        siobiBw -> SiobiBwColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    // Accent drives primary/secondary; BW keeps its monochrome primary.
    val colorScheme = if (siobiBw) base.copy(secondary = accent) else base.copy(
        primary = accent,
        secondary = accent,
        tertiary = accent,
    )
    val radius = cardRadiusDp.coerceIn(0, 32).dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(radius / 3),
        small = RoundedCornerShape(radius / 2),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape(radius),
        extraLarge = RoundedCornerShape(radius),
    )

    val typography = remember(fontScale) { scaledTypography(fontScale) }

    CompositionLocalProvider(
        LocalSheetColors provides when {
            siobiBw -> SiobiBwSheetColors
            darkTheme -> DarkSheetColors
            else -> LightSheetColors
        },
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}

/**
 * Gives [content] the app typography at [scale], measured from the base sizes rather than
 * the app text size, so Home and the drawer can have their own size.
 */
@Composable
fun AreaTextScale(
    scale: Float,
    content: @Composable () -> Unit,
) {
    val typography = remember(scale) { scaledTypography(scale) }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = typography,
        content = content,
    )
}

/** [OpenLauncherTypography] with every font size and line height multiplied by [scale]. */
internal fun scaledTypography(scale: Float): Typography {
    if (scale == 1f) return OpenLauncherTypography
    val base = OpenLauncherTypography
    return base.copy(
        displayLarge = base.displayLarge.scaled(scale),
        displayMedium = base.displayMedium.scaled(scale),
        displaySmall = base.displaySmall.scaled(scale),
        headlineLarge = base.headlineLarge.scaled(scale),
        headlineMedium = base.headlineMedium.scaled(scale),
        headlineSmall = base.headlineSmall.scaled(scale),
        titleLarge = base.titleLarge.scaled(scale),
        titleMedium = base.titleMedium.scaled(scale),
        titleSmall = base.titleSmall.scaled(scale),
        bodyLarge = base.bodyLarge.scaled(scale),
        bodyMedium = base.bodyMedium.scaled(scale),
        bodySmall = base.bodySmall.scaled(scale),
        labelLarge = base.labelLarge.scaled(scale),
        labelMedium = base.labelMedium.scaled(scale),
        labelSmall = base.labelSmall.scaled(scale),
    )
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

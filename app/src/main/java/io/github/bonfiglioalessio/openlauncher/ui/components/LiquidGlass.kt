package io.github.bonfiglioalessio.openlauncher.ui.components

import android.os.Build

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText

/**
 * Liquid Glass material levels (Balanced direction): Ultra for the dock and
 * floating controls, Regular for panels/folders/search, Subtle for badges
 * and supporting elements. A launcher cannot blur the system wallpaper
 * behind its window, so the glass is a translucent gradient with a soft
 * highlight border and shadow; the decorative layer itself is blurred with
 * RenderEffect (Modifier.blur, API 31+) unless effects are reduced.
 */
enum class GlassLevel(val fillAlpha: Float, val highlightAlpha: Float, val blurDp: Dp, val elevationDp: Dp) {
    ULTRA(0.44f, 0.55f, 28.dp, 18.dp),
    REGULAR(0.40f, 0.42f, 20.dp, 10.dp),
    SUBTLE(0.16f, 0.30f, 10.dp, 4.dp),
}

@Composable
fun LiquidGlassSurface(
    shape: Shape,
    level: GlassLevel = GlassLevel.REGULAR,
    reduceEffects: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    // Light wallpaper -> dark text -> brighter glass; dark wallpaper -> smoky glass.
    val lightWallpaper = LocalHomeDarkText.current
    val base = if (lightWallpaper) Color.White else Color(0xFF14161C)
    val sheen = if (lightWallpaper) Color.White else Color.White
    val fill = Brush.verticalGradient(
        colors = listOf(
            base.copy(alpha = level.fillAlpha + 0.10f),
            base.copy(alpha = level.fillAlpha),
            base.copy(alpha = level.fillAlpha + 0.05f),
        ),
    )
    val highlight = Brush.verticalGradient(
        colors = listOf(
            sheen.copy(alpha = level.highlightAlpha),
            sheen.copy(alpha = level.highlightAlpha * 0.25f),
            sheen.copy(alpha = level.highlightAlpha * 0.45f),
        ),
    )
    Box(
        modifier = modifier
            .shadow(
                elevation = if (reduceEffects) 2.dp else level.elevationDp,
                shape = shape,
                clip = false,
            )
            .clip(shape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    // RenderEffect blur needs API 31+; older devices keep the
                    // translucent gradient fallback (also lint-vital safe).
                    if (reduceEffects || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        Modifier
                    } else {
                        Modifier.blur(level.blurDp)
                    },
                )
                .background(fill),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 1.dp, brush = highlight, shape = shape),
        )
        content()
    }
}

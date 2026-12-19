package io.github.bonfiglioalessio.openlauncher.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.sin

/** Built-in mrobis Studio wallpaper variants, drawn procedurally (no bundled image). */
enum class MrobisWallpaperVariant { DARK, LIGHT }

/** Resolves the variant to install; [autoFollowTheme] picks by the current dark/light theme. */
fun resolveMrobisWallpaperVariant(
    autoFollowTheme: Boolean,
    darkTheme: Boolean,
    chosen: MrobisWallpaperVariant,
): MrobisWallpaperVariant =
    if (autoFollowTheme) {
        if (darkTheme) MrobisWallpaperVariant.DARK else MrobisWallpaperVariant.LIGHT
    } else {
        chosen
    }

/**
 * Renders the mrobis mountain wallpaper: layered silhouettes with thin fog at the
 * bottom, gradient script wordmark in the upper third, no sun/moon/stars.
 */
fun renderMrobisWallpaper(
    width: Int,
    height: Int,
    variant: MrobisWallpaperVariant,
): Bitmap {
    val w = width.coerceAtLeast(2)
    val h = height.coerceAtLeast(2)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val dark = variant == MrobisWallpaperVariant.DARK

    // Sky
    val sky = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            if (dark) intArrayOf(Color.rgb(16, 22, 48), Color.rgb(7, 10, 24), Color.rgb(4, 6, 14))
            else intArrayOf(Color.rgb(248, 250, 255), Color.rgb(226, 236, 250), Color.rgb(205, 220, 242)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sky)

    // Layered mountains in the bottom quarter, back layer lightest.
    val layers = if (dark) {
        listOf(
            Triple(0.795f, Color.rgb(38, 46, 78), 0.0),
            Triple(0.855f, Color.rgb(22, 28, 52), 1.7),
            Triple(0.925f, Color.rgb(8, 11, 24), 3.4),
        )
    } else {
        listOf(
            Triple(0.795f, Color.rgb(168, 188, 222), 0.0),
            Triple(0.855f, Color.rgb(118, 144, 190), 1.7),
            Triple(0.925f, Color.rgb(70, 96, 140), 3.4),
        )
    }
    layers.forEachIndexed { index, (baseFraction, color, phase) ->
        val baseY = h * baseFraction
        val amplitude = h * (0.028f + index * 0.006f)
        val path = Path().apply {
            moveTo(0f, h.toFloat())
            var x = 0f
            while (x <= w) {
                val t = x / w
                val y = baseY -
                    amplitude * (0.55f + 0.45f * sin(2 * PI * (1.6 * t) + phase).toFloat()) -
                    amplitude * 0.35f * sin(2 * PI * (3.9 * t) + phase * 2.1).toFloat()
                lineTo(x, y)
                x += w / 72f
            }
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        // Thin fog band above each ridge.
        val fog = Paint().apply {
            shader = LinearGradient(
                0f, baseY - h * 0.045f, 0f, baseY + h * 0.01f,
                intArrayOf(Color.TRANSPARENT, Color.argb(if (dark) 34 else 70, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, baseY - h * 0.045f, w.toFloat(), baseY + h * 0.01f, fog)
    }

    // Wordmark: gradient script in the upper third.
    val wordmark = "mrobis Studio"
    val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("cursive", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        textSize = w * 0.16f
        // Fit to 86% of the width whatever the cursive face measures.
        val measured = measureText(wordmark)
        if (measured > 0f) textSize *= (w * 0.86f) / measured
        shader = LinearGradient(
            w * 0.07f, 0f, w * 0.93f, 0f,
            intArrayOf(Color.rgb(77, 124, 254), Color.rgb(139, 92, 246), Color.rgb(217, 70, 239)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        setShadowLayer(w * 0.012f, 0f, 0f, Color.argb(120, 99, 102, 241))
    }
    val wordY = h * 0.30f
    canvas.drawText(wordmark, w / 2f, wordY, wordPaint)

    // Tagline, letter-spaced uppercase.
    val tagline = "DARI NIAT BAIK, JADI KARYA BAIK."
    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        textSize = w * 0.030f
        letterSpacing = 0.32f
        color = if (dark) Color.rgb(226, 232, 248) else Color.rgb(38, 48, 72)
        val measured = measureText(tagline)
        if (measured > w * 0.88f && measured > 0f) textSize *= (w * 0.88f) / measured
    }
    canvas.drawText(tagline, w / 2f, wordY + h * 0.035f, tagPaint)
    return bitmap
}

/** Renders at the device's desired wallpaper size and installs it (home + lock). */
fun applyMrobisWallpaper(context: Context, variant: MrobisWallpaperVariant): Result<Unit> =
    runCatching {
        val manager = WallpaperManager.getInstance(context)
        val metrics = context.resources.displayMetrics
        val width = manager.desiredMinimumWidth.takeIf { it > 0 } ?: metrics.widthPixels
        val height = manager.desiredMinimumHeight.takeIf { it > 0 } ?: metrics.heightPixels
        val bitmap = renderMrobisWallpaper(
            width.coerceIn(720, 2160),
            height.coerceIn(1280, 3840),
            variant,
        )
        try {
            manager.setBitmap(
                bitmap,
                null,
                true,
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
            )
        } finally {
            bitmap.recycle()
        }
    }

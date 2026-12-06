package com.foursets.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.cos
import kotlin.math.sin

/** The geometric FourSets wordmark, ported from the website's wordmark.ts (same as iOS). */
@Composable
fun FourSetsWordmark(modifier: Modifier = Modifier) {
    val ink = Brand.ink
    Canvas(
        modifier
            .aspectRatio(WordmarkGeometry.width / 102f)
            .semantics { contentDescription = "FourSets" },
    ) {
        scale(size.width / WordmarkGeometry.width, size.height / 102f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(WordmarkGeometry.path, ink)
        }
    }
}

object WordmarkGeometry {
    private val letters = "FourSets".toList()
    private val widths = floatArrayOf(66f, 80f, 80f, 62f, 70f, 80f, 70f, 62f)
    private val kerning = floatArrayOf(0f, -3f, 0f, -1f, -2f, 0f, 0f, -3f)

    val width: Float
    val path: Path = Path()

    init {
        var x = 0f
        for (index in letters.indices) {
            if (index > 0) x += 10 + kerning[index]
            glyph(path, letters[index], x, 2f)
            x += widths[index]
        }
        width = x
    }

    private fun glyph(path: Path, letter: Char, ox: Float, oy: Float) {
        fun box(x: Float, y: Float, w: Float, h: Float) = path.addRect(Rect(ox + x, oy + y, ox + x + w, oy + y + h))
        fun shear(x: Float, y: Float, w: Float, h: Float, left: Boolean = false) {
            path.moveTo(ox + x + if (left) h else 0f, oy + y)
            path.lineTo(ox + x + w, oy + y)
            path.lineTo(ox + x + w - if (left) 0f else h, oy + y + h)
            path.lineTo(ox + x, oy + y + h)
            path.close()
        }
        fun ring(start: Float, end: Float, inner: Float = 19f) {
            val cx = ox + 40f; val cy = oy + 60f
            val a = Math.toRadians(start.toDouble()); val b = Math.toRadians(end.toDouble())
            path.moveTo(cx + 40f * cos(a).toFloat(), cy + 40f * sin(a).toFloat())
            path.arcTo(Rect(cx - 40f, cy - 40f, cx + 40f, cy + 40f), start, end - start, false)
            path.lineTo(cx + inner * cos(b).toFloat(), cy + inner * sin(b).toFloat())
            path.arcTo(Rect(cx - inner, cy - inner, cx + inner, cy + inner), end, start - end, false)
            path.close()
        }
        when (letter) {
            'F' -> { box(0f, 0f, 23f, 100f); shear(23f, 0f, 43f, 20f); shear(23f, 40f, 37f, 20f) }
            'o' -> { ring(180f, 270f); ring(270f, 360f); ring(0f, 90f); ring(90f, 180f) }
            'u' -> { box(0f, 20f, 23f, 40f); box(57f, 20f, 23f, 40f); ring(0f, 90f, 17f); ring(90f, 180f, 17f) }
            'r' -> { box(0f, 20f, 23f, 80f); shear(23f, 20f, 39f, 20f) }
            'S' -> {
                shear(0f, 0f, 70f, 20f); box(0f, 0f, 23f, 48f); box(0f, 40f, 70f, 20f)
                box(47f, 52f, 23f, 48f); shear(0f, 80f, 70f, 20f, left = true)
            }
            'e' -> { ring(180f, 270f); ring(270f, 360f); ring(90f, 180f); box(10f, 54f, 67f, 18f); ring(90f, 41f) }
            't' -> {
                box(20f, 2f, 23f, 98f); box(0f, 26f, 63f, 20f)
                path.moveTo(ox + 43f, oy + 80f); path.lineTo(ox + 60f, oy + 80f); path.lineTo(ox + 70f, oy + 90f)
                path.lineTo(ox + 70f, oy + 100f); path.lineTo(ox + 43f, oy + 100f); path.close()
            }
            's' -> {
                shear(0f, 20f, 62f, 18f); box(0f, 20f, 21f, 38f); box(0f, 51f, 62f, 18f)
                box(41f, 62f, 21f, 38f); shear(0f, 82f, 62f, 18f, left = true)
            }
        }
    }
}

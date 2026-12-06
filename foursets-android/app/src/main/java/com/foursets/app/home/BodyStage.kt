package com.foursets.app.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.foursets.app.ui.Brand
import kotlin.math.floor
import kotlin.math.min

/**
 * The studio behind the sculpt: faint, widely spaced grid lines anchored to the floor,
 * which drift slightly as the body turns and fade out toward the edges, plus a soft
 * contact shadow under the feet. [bodyStart]/[bodyEnd] are the body view's side insets.
 */
@Composable
fun BodyStage(yaw: Animatable<Float, *>, radius: Float, bodyStart: Dp, bodyEnd: Dp, modifier: Modifier = Modifier) {
    val ink = Brand.ink
    val dark = Brand.colors.dark
    Canvas(
        modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .clearAndSetSemantics { },
    ) {
        val spacing = 58.dp.toPx()
        val line = (if (dark) 0.145f else 0.115f)
        val stroke = 0.7.dp.toPx()
        val floorY = size.height * 0.96f
        // Vertical lines slide with the turn, like a floor seen from a moving camera.
        val drift = ((yaw.value * 34.dp.toPx()) % spacing + spacing) % spacing
        val centre = size.width / 2
        var x = centre + drift - floor((centre + drift) / spacing) * spacing
        while (x <= size.width) {
            drawLine(ink.copy(alpha = line), Offset(x, 0f), Offset(x, size.height), stroke)
            x += spacing
        }
        var y = floorY
        while (y >= 0f) {
            drawLine(ink.copy(alpha = line), Offset(0f, y), Offset(size.width, y), stroke)
            y -= spacing
        }
        drawLine(ink.copy(alpha = line * 2.0f), Offset(0f, floorY), Offset(size.width, floorY), stroke)

        // Fade the grid out toward every edge so it reads as atmosphere, not a table.
        drawRect(
            Brush.radialGradient(
                0f to Color.Transparent, 0.45f to Color.Transparent, 1f to Color.Black,
                center = Offset(centre, size.height * 0.55f), radius = maxOf(size.width, size.height) * 0.62f,
            ),
            blendMode = BlendMode.DstOut,
        )

        // Contact shadow beneath the feet, centred on the body view.
        val left = bodyStart.toPx(); val right = size.width - bodyEnd.toPx()
        val bodyWidth = right - left
        val modelScale = min(size.height * 0.90f, bodyWidth / (radius * 2 + 0.04f))
        val shadowWidth = modelScale * 0.46f
        val cx = left + bodyWidth / 2
        scale(1f, 0.16f, pivot = Offset(cx, floorY)) {
            drawOval(
                Brush.radialGradient(
                    0f to (if (dark) ink.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.20f)), 1f to Color.Transparent,
                    center = Offset(cx, floorY), radius = shadowWidth / 2,
                ),
                topLeft = Offset(cx - shadowWidth / 2, floorY - shadowWidth / 2),
                size = Size(shadowWidth, shadowWidth),
            )
        }
    }
}

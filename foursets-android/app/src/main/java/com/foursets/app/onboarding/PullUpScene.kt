package com.foursets.app.onboarding

import android.graphics.Matrix
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.foursets.app.ui.Brand
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A controlled repetition with a stationary grip and constant limb lengths (two-bone IK). */
class PullUpPose(time: Float) {
    val drop: Float
    val leftShoulder: Offset
    val rightShoulder: Offset
    val leftElbow: Offset
    val rightElbow: Offset

    init {
        val phase = (time % DURATION) / DURATION
        drop = 80f * (1f - cos(phase * 2f * PI.toFloat())) / 2f
        leftShoulder = Offset(125f, 136f + drop)
        rightShoulder = Offset(235f, 136f + drop)
        leftElbow = elbow(leftShoulder, LEFT_HAND, -1f)
        rightElbow = elbow(rightShoulder, RIGHT_HAND, 1f)
    }

    companion object {
        const val DURATION = 3.6f
        const val UPPER_ARM = 70f
        const val FOREARM = 67f
        val LEFT_HAND = Offset(75f, 92f)
        val RIGHT_HAND = Offset(285f, 92f)

        fun elbow(shoulder: Offset, hand: Offset, side: Float): Offset {
            val dx = hand.x - shoulder.x; val dy = hand.y - shoulder.y
            val distance = hypot(dx, dy)
            val along = (UPPER_ARM * UPPER_ARM - FOREARM * FOREARM + distance * distance) / (2 * distance)
            val height = sqrt(max(0f, UPPER_ARM * UPPER_ARM - along * along))
            return Offset(
                shoulder.x + along * dx / distance - side * dy / distance * height,
                shoulder.y + along * dy / distance + side * dx / distance * height,
            )
        }
    }
}

@Composable
fun PullUpScene(isActive: Boolean, modifier: Modifier = Modifier) {
    val time by rememberMotionTime(isActive)
    val ink = Brand.ink
    val background = Brand.background
    Canvas(modifier.clearAndSetSemantics { }) { drawPullUp(time, ink, background) }
}

/** Kept separate so tests and previews can render any pose without a clock. */
fun DrawScope.drawPullUp(time: Float, ink: Color, background: Color) {
    val stageW = 360f; val stageH = 550f
    val scale = max(0.01f, min(size.width / stageW, size.height / stageH))
    val origin = Offset((size.width - stageW * scale) / 2, (size.height - stageH * scale) / 2)
    val ground = origin.y + 526 * scale
    drawLine(ink, Offset(0f, ground), Offset(size.width, ground), strokeWidth = 1.3f * density)

    val art = PullUpArtwork
    val pose = PullUpPose(time)
    translate(origin.x, origin.y) {
        scale(scale, scale, pivot = Offset.Zero) {
            drawPath(art.dust, ink.copy(alpha = ink.alpha * 0.48f))
            drawPath(art.bar, ink, style = Stroke(2.2f, cap = StrokeCap.Round))

            limb(pose.leftShoulder, pose.leftElbow, 28f, ink)
            limb(pose.rightShoulder, pose.rightElbow, 28f, ink)
            limb(pose.leftElbow, PullUpPose.LEFT_HAND, 20f, ink)
            limb(pose.rightElbow, PullUpPose.RIGHT_HAND, 20f, ink)

            translate(0f, pose.drop) {
                art.particles.draw(this, ink)
                drawPath(art.silhouette, ink.copy(alpha = ink.alpha * 0.95f), style = dashed(1.1f, 0.5f, 2.1f, round = true))
                drawPath(art.anatomy, ink.copy(alpha = ink.alpha * 0.85f), style = dashed(0.85f, 0.4f, 1.8f))
                drawPath(art.hair, ink, style = dashed(0.8f, 1.1f, 1.5f))
            }

            // Grips are drawn last and stay attached to the fixed bar.
            for (hand in listOf(PullUpPose.LEFT_HAND, PullUpPose.RIGHT_HAND)) {
                val fist = Path().apply {
                    addRoundRect(RoundRect(hand.x - 10, hand.y - 9, hand.x + 10, hand.y + 16, CornerRadius(7f)))
                }
                drawPath(fist, background)
                drawPath(fist, ink, style = dashed(1.2f, 0.7f, 1.5f))
                for (finger in 0 until 4) {
                    val x = hand.x - 6 + finger * 4
                    val crease = Path().apply { moveTo(x, hand.y - 6); quadraticTo(x + 3, hand.y, x, hand.y + 8) }
                    drawPath(crease, ink, style = dashed(0.9f, 0.6f, 1.4f))
                }
            }
        }
    }
}

private fun dashed(width: Float, on: Float, off: Float, round: Boolean = true) = Stroke(
    width = width, cap = if (round) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off)),
)

private fun DrawScope.limb(start: Offset, end: Offset, width: Float, ink: Color) {
    val art = PullUpArtwork
    translate(start.x, start.y) {
        rotateRad(atan2(end.y - start.y, end.x - start.x), pivot = Offset.Zero) {
            scale(hypot(end.x - start.x, end.y - start.y) / 66f, width / 28f, pivot = Offset.Zero) {
                art.armParticles.draw(this, ink)
                drawPath(art.arm, ink, style = dashed(1.1f, 0.5f, 1.8f))
                drawPath(art.armDetail, ink.copy(alpha = ink.alpha * 0.85f), style = dashed(0.9f, 0.4f, 1.6f))
            }
        }
    }
}

/** Static back-view athlete artwork, built once. Only transforms change per frame. */
object PullUpArtwork {
    val silhouette = Path().apply {
        moveTo(163f, 87f)
        cubicTo(153f, 78f, 150f, 60f, 153f, 48f)
        cubicTo(147f, 15f, 213f, 15f, 207f, 48f)
        cubicTo(209f, 67f, 207f, 77f, 197f, 87f)
        lineTo(199f, 99f)
        cubicTo(224f, 109f, 240f, 114f, 237f, 134f)
        cubicTo(240f, 148f, 232f, 155f, 224f, 157f)
        cubicTo(223f, 184f, 211f, 197f, 214f, 218f)
        cubicTo(215f, 234f, 221f, 252f, 219f, 270f)
        cubicTo(220f, 292f, 216f, 301f, 207f, 302f)
        cubicTo(213f, 315f, 213f, 326f, 206f, 337f)
        cubicTo(203f, 355f, 187f, 371f, 181f, 386f)
        cubicTo(180f, 397f, 187f, 405f, 182f, 414f)
        cubicTo(179f, 428f, 165f, 430f, 164f, 421f)
        cubicTo(155f, 414f, 158f, 399f, 162f, 389f)
        cubicTo(169f, 366f, 186f, 347f, 184f, 337f)
        lineTo(179f, 295f)
        lineTo(173f, 334f)
        cubicTo(171f, 354f, 189f, 368f, 195f, 384f)
        cubicTo(202f, 389f, 210f, 400f, 204f, 408f)
        cubicTo(204f, 421f, 191f, 426f, 187f, 420f)
        cubicTo(180f, 411f, 180f, 400f, 178f, 390f)
        cubicTo(165f, 371f, 147f, 357f, 149f, 337f)
        cubicTo(144f, 325f, 146f, 315f, 151f, 302f)
        cubicTo(139f, 301f, 139f, 290f, 141f, 270f)
        cubicTo(139f, 251f, 145f, 235f, 146f, 218f)
        cubicTo(149f, 197f, 137f, 184f, 136f, 157f)
        cubicTo(128f, 155f, 120f, 148f, 123f, 134f)
        cubicTo(120f, 114f, 136f, 109f, 161f, 99f)
        close()
    }
    val particles: DotField = stipple(silhouette, 2f)

    val anatomy = Path().apply {
        fun curve(sx: Float, sy: Float, c1x: Float, c1y: Float, c2x: Float, c2y: Float, ex: Float, ey: Float) {
            moveTo(sx, sy); cubicTo(c1x, c1y, c2x, c2y, ex, ey)
        }
        curve(180f, 97f, 177f, 140f, 182f, 178f, 180f, 218f)
        for (side in listOf(-1f, 1f)) {
            fun x(v: Float) = 180f + v * side
            curve(x(13f), 100f, x(22f), 121f, x(53f), 110f, x(60f), 131f)
            curve(x(5f), 120f, x(21f), 129f, x(27f), 137f, x(46f), 126f)
            curve(x(46f), 130f, x(35f), 145f, x(28f), 160f, x(9f), 155f)
            curve(x(49f), 147f, x(49f), 179f, x(23f), 195f, x(13f), 218f)
            curve(x(34f), 172f, x(22f), 192f, x(17f), 204f, x(7f), 218f)
            curve(x(31f), 228f, x(29f), 248f, x(32f), 274f, x(34f), 291f)
            curve(x(3f), 259f, x(18f), 275f, x(18f), 288f, x(30f), 293f)
            curve(x(29f), 305f, x(24f), 317f, x(31f), 329f, x(24f), 337f)
        }
        curve(145f, 220f, 165f, 227f, 197f, 227f, 215f, 220f)
        curve(144f, 226f, 168f, 233f, 194f, 233f, 216f, 226f)
        curve(145f, 293f, 155f, 302f, 168f, 302f, 177f, 290f)
        curve(182f, 290f, 194f, 303f, 206f, 301f, 216f, 293f)
        curve(151f, 340f, 169f, 341f, 163f, 367f, 185f, 386f)
        curve(205f, 340f, 190f, 344f, 191f, 363f, 171f, 386f)
        curve(188f, 394f, 196f, 394f, 202f, 410f, 195f, 416f)
        curve(169f, 395f, 161f, 400f, 165f, 415f, 171f, 418f)
    }

    val hair = Path().apply {
        for (index in 0 until 34) {
            val angle = index / 34.0 * 2 * PI
            val x = (180 + cos(angle) * 23).toFloat(); val y = (53 + sin(angle) * 27).toFloat()
            moveTo(x, y)
            quadraticTo(x + 7, y - 9, x + (cos(angle) * 7).toFloat(), y + (sin(angle) * 7).toFloat())
            if (index % 2 == 0) {
                val strandX = 164f + (index % 9) * 4
                moveTo(strandX, 39f)
                quadraticTo(strandX - 6, 57f, strandX + (sin(index.toDouble()) * 3).toFloat(), 78f)
            }
        }
    }

    val bar = Path().apply { moveTo(24f, 103f); lineTo(66f, 92f); lineTo(294f, 92f); lineTo(336f, 103f) }

    val dust = Path().apply {
        for (index in 0 until 180) {
            val x = ((index * 73 + 19) % 350 + 5).toFloat()
            val y = ((index * 137 + 37) % 480 + 40).toFloat()
            if (abs(x - 180) > 34 && abs(x - 180) < 165 - y * 0.14f) {
                addRect(androidx.compose.ui.geometry.Rect(x, y, x + if (index % 7 == 0) 2f else 1f, y + 1.3f))
            }
        }
        for (index in 0 until 17) {
            val x = (index * 21 + index * 7 % 9).toFloat(); val y = (536 + index * 7 % 11).toFloat()
            addRect(androidx.compose.ui.geometry.Rect(x, y, x + 2.5f, y + 1.4f))
        }
    }

    val arm = Path().apply {
        moveTo(0f, -11f)
        cubicTo(24f, -18f, 40f, -13f, 66f, -7f)
        quadraticTo(76f, 0f, 66f, 7f)
        cubicTo(40f, 16f, 20f, 15f, 0f, 11f)
        quadraticTo(-10f, 0f, 0f, -11f)
    }
    val armParticles: DotField = stipple(arm, 1.8f)
    val armDetail = Path().apply {
        moveTo(9f, -6f); cubicTo(31f, -9f, 39f, 5f, 56f, 0f)
        moveTo(14f, 7f); quadraticTo(29f, 1f, 53f, 5f)
    }

    private fun stipple(shape: Path, spacing: Float): DotField {
        val box = shape.getBounds()
        // Region hit-testing works on integers: rasterise at 8× for sub-point accuracy.
        val upscale = 8f
        val scaled = android.graphics.Path(shape.asAndroidPath()).apply { transform(Matrix().apply { setScale(upscale, upscale) }) }
        val region = Region().apply {
            setPath(scaled, Region(
                (box.left * upscale).toInt() - 2, (box.top * upscale).toInt() - 2,
                (box.right * upscale).toInt() + 2, (box.bottom * upscale).toInt() + 2,
            ))
        }
        val builder = DotField.Builder { bucket -> (bucket + 2) / 9f }
        for (row in 0..ceil(box.height / spacing).toInt()) {
            for (column in 0..ceil(box.width / spacing).toInt()) {
                val seed = (column * 73 + row * 157 + column * row * 13) % 101
                val x = box.left + column * spacing; val y = box.top + row * spacing
                if (!region.contains((x * upscale).toInt(), (y * upscale).toInt())) continue
                val lattice = column % 4 == 0 || row % 4 == 0
                val radius = if (lattice) 0.55f else 0.32f + (seed % 17) / 70f
                builder.add(if (lattice) 6 else seed % 5, x, y, radius)
            }
        }
        return builder.build()
    }
}

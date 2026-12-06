package com.foursets.app.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.foursets.app.ui.Brand
import com.foursets.app.ui.LocalReduceMotion
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Elapsed motion time that pauses when the page is not current, the app is in the
 * background, or animations are removed. Updates are capped at 30 per second.
 */
@Composable
fun rememberMotionTime(isActive: Boolean, start: Float = 0f): State<Float> {
    val time = remember { mutableFloatStateOf(start) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val reduce = LocalReduceMotion.current
    val running = isActive && !reduce && lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        var pending = 0L
        while (true) {
            withFrameNanos { now ->
                pending += now - last
                last = now
                if (pending >= 33_000_000L) {
                    time.floatValue += pending / 1e9f
                    pending = 0L
                }
            }
        }
    }
    return time
}

private const val TILE = 224f

private fun drawTerrain(scope: androidx.compose.ui.graphics.drawscope.DrawScope, ground: Float, time: Float, speed: Float,
                        baseOffset: Float, color: androidx.compose.ui.graphics.Color) = with(scope) {
    val u = density
    drawLine(color, Offset(0f, ground), Offset(size.width, ground), strokeWidth = (1.5f * u))
    val shift = (time * speed) % TILE
    val path = Path()
    val tile = (TILE * u)
    val shiftPx = (shift * u)
    for (segment in -1..ceil(size.width / tile).toInt()) {
        for (index in 0 until 8) {
            val x = segment * tile + (index * 28 + index * 17 % 13) * u - shiftPx
            val y = ground + ((baseOffset + index * 7 % 12) * u)
            path.addRect(Rect(x, y, x + ((if (index % 3 == 0) 3f else 2f) * u), y + (1.4f * u)))
        }
    }
    drawPath(path, color)
}

// ---------------- Runner (screen 1) ----------------

private class RunnerFrames(val animation: ParticleAnimation) {
    val frames: List<DotField> = animation.metadata.durations.indices.map { frame ->
        val builder = DotField.Builder { bucket -> (bucket + 1) / 12f }
        val size = animation.metadata.size
        for (y in 0 until size) for (x in 0 until size) {
            val value = animation.value(frame, x, y)
            if (value == 0) continue
            val energy = value / 255f
            val radius = 0.24f + 0.23f * sqrt(energy)
            val bucket = min(11, (energy * 1.75f * 12).toInt())
            builder.add(bucket, x + 0.5f, y + 0.5f, radius)
        }
        builder.build()
    }
}

@Composable
fun RunnerScene(isActive: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val frames = remember { ParticleAnimation.load(context, "runner")?.let(::RunnerFrames) }
    val time by rememberMotionTime(isActive, start = 0.18f)
    val ink = Brand.ink
    Canvas(modifier.clearAndSetSemantics { }) {
        val u = density
        val ground = max(1f, size.height - (24 * u))
        val figure = max(1f, min(size.width * 0.98f, ground - (35 * u)))
        val left = (size.width - figure) / 2
        val top = ground - figure

        drawTerrain(this, ground, time, 110f, 8f, ink)

        // Pixel cloud drifting slowly to the left.
        val width = (62 * u)
        val span = size.width + width * 2
        val start = size.width * 0.54f + width
        val cx = (((start - time * (5 * u)) % span) + span) % span - width
        val cy = max((4 * u), top - (24 * u))
        val points = floatArrayOf(
            0f, 20f, 3f, 20f, 3f, 17f, 9f, 17f, 9f, 15f, 15f, 15f, 15f, 12f, 19f, 12f, 19f, 8f, 24f, 8f, 24f, 5f, 30f, 5f,
            30f, 2f, 36f, 2f, 36f, 4f, 41f, 4f, 41f, 7f, 45f, 7f, 45f, 11f, 49f, 11f, 49f, 13f, 56f, 13f, 56f, 16f,
            61f, 16f, 61f, 20f, 64f, 20f, 64f, 22f, 6f, 22f,
        )
        val cloud = Path()
        for (i in points.indices step 2) {
            val px = cx + points[i] * width / 64; val py = cy + points[i + 1] * width / 64
            if (i == 0) cloud.moveTo(px, py) else cloud.lineTo(px, py)
        }
        cloud.moveTo(cx - (7 * u), cy + (21 * u)); cloud.lineTo(cx - (4 * u), cy + (21 * u))
        drawPath(cloud, ink, style = Stroke((1.25f * u), join = StrokeJoin.Miter))

        frames?.let { runner ->
            val index = runner.animation.frame(time.toDouble())
            val scale = figure / runner.animation.metadata.size
            translate(left, top) { scale(scale, scale, pivot = Offset.Zero) { runner.frames[index].draw(this, ink) } }
        }
    }
}

// ---------------- Cheetah (screen 2) ----------------

private class CheetahFrames(val animation: ParticleAnimation) {
    val frames: List<DotField> = animation.metadata.durations.indices.map { frame ->
        val builder = DotField.Builder { bucket -> (bucket + 1) / 8f }
        val width = animation.metadata.size
        val height = animation.metadata.pixelHeight
        for (y in 0 until height) for (x in 0 until width) {
            val coverage = animation.value(frame, x, y) / 255f
            if (coverage <= 0f) continue
            // Stable stippling: only the video mask moves, never random noise.
            val grain = ((x * 73 + y * 157 + x * y * 13) % 101) / 100f
            val lattice = x % 4 == 0 || y % 4 == 0
            val intensity = coverage * (if (lattice) 1f else 0.42f + grain * 0.5f)
            val radius = (0.23f + grain * 0.19f) * sqrt(coverage)
            builder.add(min(7, (intensity * 8).toInt()), x + 0.5f, y + 0.5f, radius)
        }
        builder.build()
    }
}

@Composable
fun CheetahScene(isActive: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val frames = remember { ParticleAnimation.load(context, "cheetah")?.let(::CheetahFrames) }
    val time by rememberMotionTime(isActive)
    val ink = Brand.ink
    Canvas(modifier.clipToBounds().clearAndSetSemantics { }) {
        val u = density
        val ground = max(1f, size.height - (24 * u))
        val aspect = 224f / 134f
        val animalWidth = max(1f, min(size.width * 0.98f, max(1f, ground - (8 * u)) * aspect))
        val animalHeight = animalWidth / aspect
        val animal = Rect((size.width - animalWidth) / 2, ground - animalHeight, (size.width + animalWidth) / 2, ground)

        drawTerrain(this, ground, time, 145f, 9f, ink)

        val streaks = Path()
        val span = max(1f, size.width * 0.55f)
        for (index in 0 until 25) {
            val length = ((if (index % 7 == 0) 25f else if (index % 4 == 0) 10f else 2f) * u)
            val period = span + length
            val travel = ((time * (50 + index % 4 * 16)) * u)
            val offset = (index * 37 * u) % period
            val x = (period + offset - travel % period) % period - length
            val y = animal.top + ((index * 19) % 103) / 134f * animal.height
            streaks.addRect(Rect(x, y, x + length, y + (1f * u)))
        }
        drawPath(streaks, ink.copy(alpha = ink.alpha * 0.7f))

        frames?.let { cheetah ->
            val index = cheetah.animation.frame(time.toDouble())
            val scale = animal.width / cheetah.animation.metadata.size
            translate(animal.left, animal.top) { scale(scale, scale, pivot = Offset.Zero) { cheetah.frames[index].draw(this, ink) } }
        }
    }
}


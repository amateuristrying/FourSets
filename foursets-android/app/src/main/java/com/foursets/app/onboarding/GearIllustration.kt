package com.foursets.app.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.foursets.app.ui.Brand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A still life of training gear: two hexagonal dumbbells and a kettlebell, flat-shaded with
 * ink outlines and hard shadows. Built from simple 3D solids and projected once, so it stays
 * sharp at any size. The same construction is in GearIllustrationView.swift.
 */
@Composable
fun GearIllustration(modifier: Modifier = Modifier) {
    val scene = remember { GearScene.build() }
    val dark = Brand.colors.dark
    Canvas(
        modifier
            .clip(RoundedCornerShape(30.dp))
            .semantics { contentDescription = "Illustration of two dumbbells and a kettlebell" },
    ) {
        drawRect(if (dark) Color(0xFF26271F) else Color(0xFFE9E7E2))
        drawGear(scene, dark)
    }
}

// ---------- Geometry ----------

private data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = V3(x * s, y * s, z * s)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun normalized(): V3 { val l = sqrt(this dot this); return V3(x / l, y / l, z / l) }
}

private enum class Tone { Light, Mid, Dark }

/** Everything already projected to 2D, in draw order, in world units. */
private sealed interface Op {
    data class Shadow(val points: List<Offset>) : Op
    data class ShadowLine(val points: List<Offset>, val width: Float) : Op
    data class Face(val points: List<Offset>, val tone: Tone) : Op
    data class Handle(val points: List<Offset>, val width: Float) : Op
    data class Bell(val center: Offset, val radius: Float) : Op
    data class Sparkle(val center: Offset, val size: Float) : Op
}

private class GearScene(val ops: List<Op>, val min: Offset, val max: Offset) {
    companion object {
        // Camera: looking down 36°, straight on. Light for shading comes from the upper left.
        private const val PITCH = 36f
        private val shade = V3(-0.55f, 1f, 0.55f).normalized()
        // Direction the shadow falls: to the right and slightly away from the viewer.
        private val fall = V3(0.9f, -1.25f, -0.55f)

        private fun project(p: V3): Offset {
            val b = PITCH * PI.toFloat() / 180f
            return Offset(p.x, -(p.y * cos(b) - p.z * sin(b)))
        }

        private fun depth(p: V3): Float {
            val b = PITCH * PI.toFloat() / 180f
            return p.z * cos(b) + p.y * sin(b)
        }

        private fun ground(p: V3): V3 = p - fall * (p.y / fall.y)

        private class Solid3(val faces: List<Pair<List<V3>, V3>>, val centre: V3)

        /** A hexagonal prism lying along [axis], resting on a flat side. */
        private fun prism(centre: V3, axis: V3, radius: Float, length: Float): Solid3 {
            val up = V3(0f, 1f, 0f)
            val side = V3(axis.y * up.z - axis.z * up.y, axis.z * up.x - axis.x * up.z, axis.x * up.y - axis.y * up.x).normalized()
            fun ring(c: V3) = (0 until 6).map { k ->
                val a = k * PI.toFloat() / 3f
                c + side * (cos(a) * radius) + up * (sin(a) * radius)
            }
            val a = ring(centre - axis * (length / 2))
            val b = ring(centre + axis * (length / 2))
            val faces = mutableListOf<Pair<List<V3>, V3>>()
            for (k in 0 until 6) {
                val n = (k + 1) % 6
                val mid = (k + 0.5f) * PI.toFloat() / 3f
                faces += listOf(a[k], a[n], b[n], b[k]) to (side * cos(mid) + up * sin(mid))
            }
            faces += a to (axis * -1f)
            faces += b to axis
            return Solid3(faces, centre)
        }

        private fun dumbbell(centre: V3, axis: V3): List<Solid3> {
            val head = 1.0f; val headLength = 0.78f; val bar = 2.1f
            val lift = V3(0f, head * 0.866f, 0f)
            val c = centre + lift
            return listOf(
                prism(c - axis * (bar / 2 + headLength / 2), axis, head, headLength),
                prism(c, axis, 0.34f, bar),
                prism(c + axis * (bar / 2 + headLength / 2), axis, head, headLength),
            )
        }

        fun build(): GearScene {
            val ops = mutableListOf<Op>()
            val angle = 34f * PI.toFloat() / 180f
            val axis = V3(cos(angle), 0f, -sin(angle))
            val across = V3(sin(angle), 0f, cos(angle))
            val back = dumbbell(V3(0.85f, 0f, 0f) - across * 2.75f, axis)
            val front = dumbbell(V3(0f, 0f, 0f), axis)

            // Kettlebell: a sphere with an arched handle facing the camera.
            val bellBase = V3(2.75f, 0f, 1.05f)
            val bellRadius = 1.42f
            val bellCentre = bellBase + V3(0f, bellRadius * 0.92f, 0f)
            val handleAcross = V3(1f, 0f, 0.38f).normalized()
            val handle = handlePath().map { (u, v) -> bellCentre + handleAcross * (u * bellRadius) + V3(0f, v * bellRadius, 0f) }

            // Hard shadows first, all in one ink.
            (back + front).forEach { solid -> solid.faces.forEach { (pts, _) -> ops += Op.Shadow(pts.map { project(ground(it)) }) } }
            val bellShadow = (0 until 40).map { i ->
                val a = i / 40f * 2f * PI.toFloat()
                // The sphere's shadow: its outline seen from the light, laid on the floor.
                project(ground(bellCentre + V3(cos(a) * bellRadius, 0f, sin(a) * bellRadius)))
            }
            ops += Op.Shadow(bellShadow)
            ops += Op.Shadow((0 until 24).map { i ->
                val a = i / 24f * 2f * PI.toFloat()
                project(bellBase + V3(cos(a) * bellRadius * 0.62f, 0f, sin(a) * bellRadius * 0.62f))
            })
            ops += Op.ShadowLine(handle.map { project(ground(it)) }, 0.46f)

            // Solids: far dumbbell, then near; within each, parts far to near; only faces toward the camera.
            val b = PITCH * PI.toFloat() / 180f
            val toCamera = V3(0f, sin(b), cos(b))
            for (dumbbell in listOf(back, front)) {
                for (solid in dumbbell.sortedBy { depth(it.centre) }) {
                    for ((pts, normal) in solid.faces) {
                        if ((normal dot toCamera) <= 0.02f) continue
                        val light = normal.normalized() dot shade
                        val tone = when { light > 0.55f -> Tone.Light; light > -0.05f -> Tone.Mid; else -> Tone.Dark }
                        ops += Op.Face(pts.map(::project), tone)
                    }
                }
            }
            ops += Op.Handle(handle.map(::project), 0.46f)
            ops += Op.Bell(project(bellCentre), bellRadius)

            // A few quiet marks in the air.
            ops += Op.Sparkle(project(V3(-2.3f, 3.6f, -1.2f)), 0.26f)
            ops += Op.Sparkle(project(V3(4.2f, 2.9f, -0.4f)), 0.2f)
            ops += Op.Sparkle(project(V3(0.4f, 0f, 3.6f)), 0.2f)

            val all = ops.flatMap { op ->
                when (op) {
                    is Op.Shadow -> op.points; is Op.ShadowLine -> op.points; is Op.Face -> op.points
                    is Op.Handle -> op.points
                    is Op.Bell -> listOf(op.center - Offset(op.radius, op.radius), op.center + Offset(op.radius, op.radius))
                    // Sparkles float around the gear; they don't move its centre.
                    is Op.Sparkle -> emptyList()
                }
            }
            return GearScene(ops, Offset(all.minOf { it.x }, all.minOf { it.y }), Offset(all.maxOf { it.x }, all.maxOf { it.y }))
        }

        /** The handle's centre line: an arch with rounded shoulders, in bell radii. */
        private fun handlePath(): List<Pair<Float, Float>> {
            val points = mutableListOf<Pair<Float, Float>>()
            fun cubic(p0: Pair<Float, Float>, p1: Pair<Float, Float>, p2: Pair<Float, Float>, p3: Pair<Float, Float>, steps: Int) {
                for (i in 0..steps) {
                    val t = i / steps.toFloat(); val m = 1 - t
                    points += (m * m * m * p0.first + 3 * m * m * t * p1.first + 3 * m * t * t * p2.first + t * t * t * p3.first) to
                        (m * m * m * p0.second + 3 * m * m * t * p1.second + 3 * m * t * t * p2.second + t * t * t * p3.second)
                }
            }
            cubic(-0.70f to 0.30f, -0.95f to 1.10f, -0.98f to 1.86f, -0.38f to 1.90f, 16)
            cubic(-0.38f to 1.90f, -0.12f to 1.92f, 0.12f to 1.92f, 0.38f to 1.90f, 6)
            cubic(0.38f to 1.90f, 0.98f to 1.86f, 0.95f to 1.10f, 0.70f to 0.30f, 16)
            return points
        }
    }
}

// ---------- Drawing ----------

private object Gear {
    val ink = Color(0xFF16130F)
    val coral = mapOf(Tone.Light to Color(0xFFFF8B7A), Tone.Mid to Color(0xFFF0685A), Tone.Dark to Color(0xFFCB4A40))
    val lime = Color(0xFF7FD45A)
    val limeShade = Color(0xFF52AE45)
    val limeLight = Color(0xFF9EE275)
    val steel = Color(0xFFD3CEC3)
    val steelShade = Color(0xFFA9A396)
}

private fun DrawScope.drawGear(scene: GearScene, dark: Boolean) {
    val width = scene.max.x - scene.min.x
    val height = scene.max.y - scene.min.y
    val scale = min(size.width * 0.90f / width, size.height * 0.82f / height)
    val origin = Offset(
        (size.width - width * scale) / 2 - scene.min.x * scale,
        (size.height - height * scale) / 2 - scene.min.y * scale,
    )
    fun map(p: Offset) = origin + p * scale
    fun path(points: List<Offset>, close: Boolean = true) = Path().apply {
        points.forEachIndexed { i, p -> val q = map(p); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }
        if (close) close()
    }
    val outline = max(1.6f, scale * 0.045f)
    val shadow = if (dark) Color(0xFF050505) else Gear.ink

    for (op in scene.ops) when (op) {
        is Op.Shadow -> drawPath(path(op.points), shadow)
        is Op.ShadowLine -> drawPath(path(op.points, close = false), shadow,
            style = Stroke(op.width * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
        is Op.Face -> {
            val p = path(op.points)
            drawPath(p, Gear.coral.getValue(op.tone))
            drawPath(p, Gear.ink, style = Stroke(outline, join = StrokeJoin.Round))
        }
        is Op.Handle -> {
            val p = path(op.points, close = false)
            drawPath(p, Gear.ink, style = Stroke(op.width * scale + outline * 2, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, Gear.steelShade, style = Stroke(op.width * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path(op.points.map { it + Offset(-0.03f, -0.07f) }, close = false), Gear.steel,
                style = Stroke(op.width * scale * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        is Op.Bell -> {
            val c = map(op.center)
            val r = op.radius * scale
            drawCircle(Gear.limeShade, r, c)
            val body = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
            clipPath(body) {
                // Lit side toward the upper left, a soft bounce disc low on the left.
                drawCircle(Gear.lime, r * 0.97f, c + Offset(-r * 0.14f, -r * 0.12f))
                drawCircle(Gear.limeLight, r * 0.42f, c + Offset(-r * 0.30f, r * 0.34f))
            }
            drawCircle(Gear.ink, r, c, style = Stroke(outline))
        }
        is Op.Sparkle -> {
            val c = map(op.center)
            val s = op.size * scale
            val mark = (if (dark) Color.White else Gear.ink).copy(alpha = 0.32f)
            drawLine(mark, c - Offset(s, 0f), c + Offset(s, 0f), outline, StrokeCap.Round)
            drawLine(mark, c - Offset(0f, s), c + Offset(0f, s), outline, StrokeCap.Round)
        }
    }
}

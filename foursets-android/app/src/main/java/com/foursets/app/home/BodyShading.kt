package com.foursets.app.home

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Surface definition for the sculpt, derived once from the mesh at load time.
 *
 * For every vertex we measure how far its neighbours rise above (or fall below) its
 * tangent plane. Neighbours above the plane mean the vertex sits in a groove — the
 * separations between pecs, abs, delts and quads; neighbours below mean a ridge. Two
 * smoothing scales are kept: a fine one for striations and edges, a broad one for whole
 * muscle masses. The shaders darken grooves and lift ridges, which is what makes the
 * figure read as defined anatomy instead of a smooth blob. Identical to the iOS version.
 */
object BodyShading {
    fun curvature(
        px: FloatArray, py: FloatArray, pz: FloatArray,
        nx: FloatArray, ny: FloatArray, nz: FloatArray,
        triangles: IntArray,
    ): FloatArray {
        val n = px.size
        val sum = FloatArray(n)
        val count = FloatArray(n)
        fun edge(i: Int, j: Int) {
            val dx = px[j] - px[i]; val dy = py[j] - py[i]; val dz = pz[j] - pz[i]
            val length = sqrt(dx * dx + dy * dy + dz * dz)
            if (length <= 1e-9f) return
            sum[i] += (dx * nx[i] + dy * ny[i] + dz * nz[i]) / length
            count[i] += 1f
        }
        var t = 0
        while (t < triangles.size) {
            val a = triangles[t]; val b = triangles[t + 1]; val c = triangles[t + 2]
            edge(a, b); edge(b, a); edge(b, c); edge(c, b); edge(c, a); edge(a, c)
            t += 3
        }
        val raw = FloatArray(n) { if (count[it] > 0f) sum[it] / count[it] else 0f }
        val fine = normalize(smooth(raw, triangles, 1))
        val broad = normalize(smooth(raw, triangles, 7))
        return FloatArray(n * 2) { if (it % 2 == 0) fine[it / 2] else broad[it / 2] }
    }

    /** Neighbour averaging over mesh edges; each pass widens the footprint by one ring. */
    private fun smooth(values: FloatArray, triangles: IntArray, passes: Int): FloatArray {
        var current = values
        repeat(passes) {
            val sum = current.copyOf()
            val count = FloatArray(current.size) { 1f }
            var t = 0
            while (t < triangles.size) {
                val a = triangles[t]; val b = triangles[t + 1]; val c = triangles[t + 2]
                sum[a] += current[b] + current[c]; count[a] += 2f
                sum[b] += current[a] + current[c]; count[b] += 2f
                sum[c] += current[a] + current[b]; count[c] += 2f
                t += 3
            }
            current = FloatArray(current.size) { sum[it] / count[it] }
        }
        return current
    }

    /**
     * Grooves and ridges are scaled separately (each side's 92nd-percentile magnitude → 1,
     * clamped to ±1.5). The body is mostly convex, so a shared scale would leave the
     * muscle separations nearly invisible next to the ridges.
     */
    private fun normalize(values: FloatArray): FloatArray {
        fun scaleOf(side: List<Float>): Float {
            if (side.isEmpty()) return 1f
            val sorted = side.sorted()
            return max(1e-6f, sorted[(sorted.size * 0.92f).toInt().coerceAtMost(sorted.lastIndex)])
        }
        val positive = scaleOf(values.filter { it > 0f })
        val negative = scaleOf(values.filter { it < 0f }.map { -it })
        return FloatArray(values.size) { i ->
            val v = values[i]
            (if (v >= 0f) v / positive else v / negative).coerceIn(-1.5f, 1.5f)
        }
    }
}

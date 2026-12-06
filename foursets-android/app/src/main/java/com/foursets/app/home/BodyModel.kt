package com.foursets.app.home

import android.content.Context
import com.foursets.app.data.MuscleRegion
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed, validated geometry baked from the supplied GLB at build time (FSB3 format,
 * the same home-body.bin the iOS app loads). Positions are normalized: y from 0 to 1,
 * horizontal radius below [radius].
 */
class BodyModel(data: ByteBuffer) {
    val vertexCount: Int
    val indexCount: Int
    val radius: Float
    /** Interleaved position/normal float32, 24 bytes per vertex. */
    val vertices: ByteBuffer
    val indices: ByteBuffer
    val px: FloatArray
    val py: FloatArray
    val pz: FloatArray
    val triangles: IntArray
    /** Muscle region index per vertex, or -1. */
    val regions: FloatArray
    /** Per vertex (fine, broad) surface concavity: + in grooves between muscles, − on ridges. */
    val curvature: FloatArray

    class DecodeError : Exception("invalid body model")

    init {
        val buffer = data.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        if (buffer.remaining() < 16) throw DecodeError()
        val magic = ByteArray(4).also { buffer.get(it) }
        if (!magic.contentEquals("FSB3".toByteArray())) throw DecodeError()
        vertexCount = buffer.int
        indexCount = buffer.int
        radius = buffer.float
        if (vertexCount !in 1..300_000 || indexCount !in 1..1_500_000 || indexCount % 3 != 0 ||
            !radius.isFinite() || radius <= 0f || radius >= 1f ||
            buffer.capacity() != 16 + vertexCount * 24 + indexCount * 4
        ) throw DecodeError()

        vertices = ByteBuffer.allocateDirect(vertexCount * 24).order(ByteOrder.nativeOrder())
        indices = ByteBuffer.allocateDirect(indexCount * 4).order(ByteOrder.nativeOrder())
        px = FloatArray(vertexCount); py = FloatArray(vertexCount); pz = FloatArray(vertexCount)
        val nxs = FloatArray(vertexCount); val nys = FloatArray(vertexCount); val nzs = FloatArray(vertexCount)
        regions = FloatArray(vertexCount)
        for (i in 0 until vertexCount) {
            val x = buffer.float; val y = buffer.float; val z = buffer.float
            val nx = buffer.float; val ny = buffer.float; val nz = buffer.float
            val length = sqrt(nx * nx + ny * ny + nz * nz)
            if (!(x.isFinite() && y.isFinite() && z.isFinite() && length.isFinite()) ||
                y < -0.001f || y > 1.001f || hypot(x, z) > radius + 0.0001f || length !in 0.98f..1.02f
            ) throw DecodeError()
            px[i] = x; py[i] = y; pz[i] = z
            nxs[i] = nx / length; nys[i] = ny / length; nzs[i] = nz / length
            vertices.putFloat(x).putFloat(y).putFloat(z).putFloat(nx).putFloat(ny).putFloat(nz)
            regions[i] = MuscleRegion.at(x, y, z)?.ordinal?.toFloat() ?: -1f
        }
        triangles = IntArray(indexCount)
        for (i in 0 until indexCount) {
            val index = buffer.int
            if (index < 0 || index >= vertexCount) throw DecodeError()
            triangles[i] = index
            indices.putInt(index)
        }
        vertices.flip(); indices.flip()
        curvature = BodyShading.curvature(px, py, pz, nxs, nys, nzs, triangles)
    }

    /** Uniform model scale for a viewport, shared by the renderer and hit-testing. */
    fun scale(width: Float, height: Float) = min(height * 0.90f, width / (radius * 2 + 0.04f))

    /** Screen position (pixels, origin top-left) of a model-space point at [yaw]. */
    fun project(x: Float, y: Float, z: Float, yaw: Float, width: Float, height: Float): Pair<Float, Float> {
        val c = cos(yaw); val s = sin(yaw)
        val rx = c * x + s * z
        val scale = scale(width, height)
        return (width / 2 + rx * scale) to (height * 0.96f - y * scale)
    }

    /**
     * The nearest visible surface point under a screen pixel, or null for empty space.
     * Orthographic ray cast over every triangle; the closest hit wins, so a muscle
     * can never be picked through the body. Runs only on a tap, off the main thread.
     */
    fun surfacePoint(screenX: Float, screenY: Float, yaw: Float, width: Float, height: Float): FloatArray? {
        if (width <= 0 || height <= 0 || screenX !in 0f..width || screenY !in 0f..height) return null
        val scale = scale(width, height)
        val tx = (screenX - width / 2) / scale
        val ty = (height * 0.96f - screenY) / scale
        if (ty < -0.01f || ty > 1.01f || abs(tx) > radius + 0.01f) return null
        val c = cos(yaw); val s = sin(yaw)
        var bestZ = Float.NEGATIVE_INFINITY
        var hit: FloatArray? = null
        var t = 0
        while (t < indexCount) {
            val a = triangles[t]; val b = triangles[t + 1]; val d = triangles[t + 2]
            t += 3
            val ay = py[a]; val by = py[b]; val dy = py[d]
            if (ty < min(ay, min(by, dy)) || ty > max(ay, max(by, dy))) continue
            val ax = c * px[a] + s * pz[a]; val bx = c * px[b] + s * pz[b]; val dx = c * px[d] + s * pz[d]
            if (tx < min(ax, min(bx, dx)) || tx > max(ax, max(bx, dx))) continue
            val denominator = (by - dy) * (ax - dx) + (dx - bx) * (ay - dy)
            if (abs(denominator) < 1e-12f) continue
            val w0 = ((by - dy) * (tx - dx) + (dx - bx) * (ty - dy)) / denominator
            val w1 = ((dy - ay) * (tx - dx) + (ax - dx) * (ty - dy)) / denominator
            val w2 = 1f - w0 - w1
            if (w0 < -1e-5f || w1 < -1e-5f || w2 < -1e-5f) continue
            val az = -s * px[a] + c * pz[a]; val bz = -s * px[b] + c * pz[b]; val dz = -s * px[d] + c * pz[d]
            val z = w0 * az + w1 * bz + w2 * dz
            if (z > bestZ) {
                bestZ = z
                hit = floatArrayOf(
                    w0 * px[a] + w1 * px[b] + w2 * px[d],
                    w0 * py[a] + w1 * py[b] + w2 * py[d],
                    w0 * pz[a] + w1 * pz[b] + w2 * pz[d],
                )
            }
        }
        return hit
    }

    companion object {
        @Volatile private var cached: Result<BodyModel>? = null

        fun load(context: Context): Result<BodyModel> = cached ?: synchronized(this) {
            cached ?: runCatching {
                val bytes = context.assets.open("home-body.bin").use { it.readBytes() }
                BodyModel(ByteBuffer.wrap(bytes))
            }.also { cached = it }
        }
    }
}

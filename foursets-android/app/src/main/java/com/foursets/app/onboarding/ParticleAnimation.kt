package com.foursets.app.onboarding

import android.content.Context
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
data class ParticleMetadata(
    val size: Int,
    val height: Int? = null,
    val durations: List<Int>,
    val posterFrame: Int,
) {
    val pixelHeight: Int get() = height ?: size
}

/** The website's zero-run particle mask format, decoded exactly as on iOS. */
class ParticleAnimation(val metadata: ParticleMetadata, packed: ByteArray) {
    val pixels: ByteArray

    class DecodeError(message: String) : Exception(message)

    init {
        if (metadata.size !in 1..512 || metadata.pixelHeight !in 1..512 || metadata.durations.isEmpty() ||
            metadata.durations.size > 240 || metadata.durations.any { it <= 0 } || metadata.posterFrame !in metadata.durations.indices
        ) throw DecodeError("invalid metadata")
        val expected = metadata.size * metadata.pixelHeight * metadata.durations.size
        val output = ByteArray(expected)
        var source = 0
        var destination = 0
        while (source < packed.size) {
            val token = packed[source].toInt() and 0xFF
            source += 1
            val count = if (token < 128) token + 1 else token - 127
            if (destination + count > expected) throw DecodeError("invalid run")
            if (token >= 128) {
                if (source + count > packed.size) throw DecodeError("invalid run")
                System.arraycopy(packed, source, output, destination, count)
                source += count
            }
            destination += count
        }
        if (destination != expected) throw DecodeError("incomplete data")
        pixels = output
    }

    fun value(frame: Int, x: Int, y: Int): Int =
        pixels[frame * metadata.size * metadata.pixelHeight + y * metadata.size + x].toInt() and 0xFF

    val loopMilliseconds: Int get() = metadata.durations.sum()

    fun frame(seconds: Double): Int {
        val loop = loopMilliseconds.toDouble()
        var time = (seconds * 1000) % loop
        if (time < 0) time += loop
        metadata.durations.forEachIndexed { index, duration ->
            if (time < duration) return index
            time -= duration
        }
        return 0
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(metadataJson: String, packed: ByteArray) =
            ParticleAnimation(json.decodeFromString(ParticleMetadata.serializer(), metadataJson), packed)

        fun load(context: Context, resource: String): ParticleAnimation? = try {
            val assets = context.assets
            parse(
                assets.open("$resource.json").use { it.readBytes().decodeToString() },
                assets.open("$resource.bin").use { it.readBytes() },
            )
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Particles grouped by opacity bucket and diameter. Each group is drawn with one
 * hardware drawPoints call using round caps, so thousands of dots cost a handful of
 * draw calls per frame and nothing is allocated while animating.
 */
class DotField(private val groups: List<Group>) {
    class Group(val opacity: Float, val diameter: Float, val points: FloatArray)

    class Builder(private val opacityFor: (Int) -> Float) {
        private val map = HashMap<Long, MutableList<Float>>()
        fun add(bucket: Int, x: Float, y: Float, radius: Float) {
            val diameterKey = (radius * 2 * 20).roundToInt() // 0.05 unit steps
            val key = bucket.toLong() shl 32 or diameterKey.toLong()
            map.getOrPut(key) { ArrayList() }.apply { add(x); add(y) }
        }
        fun build() = DotField(map.map { (key, list) ->
            Group(opacityFor((key shr 32).toInt()), (key and 0xFFFFFFFF).toInt() / 20f, list.toFloatArray())
        }.sortedBy { it.opacity })
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }

    fun draw(scope: DrawScope, color: Color, alpha: Float = 1f) {
        scope.drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            for (group in groups) {
                paint.color = color.copy(alpha = (color.alpha * group.opacity * alpha).coerceIn(0f, 1f)).toArgb()
                paint.strokeWidth = group.diameter
                native.drawPoints(group.points, paint)
            }
        }
    }
}

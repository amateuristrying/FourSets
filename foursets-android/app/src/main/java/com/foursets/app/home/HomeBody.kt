package com.foursets.app.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.viewinterop.AndroidView
import com.foursets.app.data.MuscleRegion
import com.foursets.app.ui.Brand
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.Motion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt

data class MuscleSelection(val muscle: MuscleRegion, val point: FloatArray, val yaw: Float)

/**
 * Drag to turn the sculpt around its vertical axis (with inertia on release), double-tap
 * to face forward, tap a muscle to select it. The body fades and settles in when Home appears.
 */
@Composable
fun HomeBody(
    yaw: Animatable<Float, *>,
    active: Boolean,
    activity: FloatArray?,
    onSelect: (MuscleSelection) -> Unit,
    onChooseMuscle: (MuscleRegion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Loaded (or awaited) on a background thread; the body fades in once it is ready.
    val loaded by produceState<Result<BodyModel>?>(null) {
        value = withContext(Dispatchers.Default) { BodyModel.load(context) }
    }
    val model = loaded?.getOrNull()
    val scope = rememberCoroutineScope()
    val reduce = LocalReduceMotion.current
    val dark = Brand.colors.dark
    val select by rememberUpdatedState(onSelect)
    var view by remember { mutableStateOf<AnatomyView?>(null) }
    val entrance = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(model != null) {
        if (model != null) entrance.animateTo(1f, tween(700, delayMillis = 120, easing = Motion.Emphasized))
    }

    fun faceForward() = scope.launch {
        val turns = (yaw.value / (2 * PI)).roundToInt() * 2 * PI.toFloat()
        if (reduce) yaw.snapTo(turns) else yaw.animateTo(turns, tween(400, easing = Motion.Standard))
    }

    Box(
        modifier.semantics {
            contentDescription = "Rotatable three-dimensional body"
            stateDescription = "${((yaw.value * 180 / PI) % 360).roundToInt()} degrees"
            customActions = listOf(
                CustomAccessibilityAction("Turn left") { scope.launch { yaw.animateTo(yaw.value - PI.toFloat() / 6) }; true },
                CustomAccessibilityAction("Turn right") { scope.launch { yaw.animateTo(yaw.value + PI.toFloat() / 6) }; true },
                CustomAccessibilityAction("Face forward") { faceForward(); true },
            ) + MuscleRegion.entries.map { muscle ->
                CustomAccessibilityAction("Log ${muscle.title}") { onChooseMuscle(muscle); true }
            }
        },
    ) {
        if (model == null) {
            if (loaded != null) {
                Text("The body model could not be loaded.", color = Brand.secondary, modifier = Modifier.align(Alignment.Center))
            }
            return@Box
        }
        AndroidView(
            factory = { AnatomyView(it, model).also { created -> view = created; created.yaw = yaw.value } },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = entrance.value
                val s = 0.94f + 0.06f * entrance.value
                scaleX = s; scaleY = s
                translationY = (1f - entrance.value) * 24 * density
            },
            update = { anatomy ->
                anatomy.dark = dark
                anatomy.activity = activity
            },
            onRelease = { view = null },
        )
        // Keep the GL view's yaw in step with the animated value without recomposing it.
        LaunchedEffect(view) {
            val target = view ?: return@LaunchedEffect
            snapshotFlow { yaw.value }.collect { target.yaw = it }
        }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(active) {
                    if (!active) return@pointerInput
                    val tracker = VelocityTracker()
                    var start = 0f
                    var travelled = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { scope.launch { yaw.stop() }; tracker.resetTracking(); start = yaw.value; travelled = 0f },
                        onHorizontalDrag = { change, amount ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            travelled += amount
                            scope.launch { yaw.snapTo(start + travelled / size.width.coerceAtLeast(1) * 2 * PI.toFloat()) }
                        },
                        onDragEnd = {
                            if (reduce) return@detectHorizontalDragGestures
                            // UIKit-style projection of where the finger would have coasted to.
                            val remaining = tracker.calculateVelocity().x * 0.5f / size.width.coerceAtLeast(1)
                            val extra = (remaining * PI.toFloat()).coerceIn(-1.4f, 1.4f)
                            scope.launch { yaw.animateTo(yaw.value + extra, tween(650, easing = Motion.Emphasized)) }
                        },
                    )
                }
                .pointerInput(active, model) {
                    if (!active) return@pointerInput
                    detectTapGestures(
                        onDoubleTap = { faceForward() },
                        onTap = { offset: Offset ->
                            scope.launch {
                                yaw.stop()
                                val angle = yaw.value
                                val point = withContext(Dispatchers.Default) {
                                    model.surfacePoint(offset.x, offset.y, angle, size.width.toFloat(), size.height.toFloat())
                                } ?: return@launch
                                val muscle = MuscleRegion.at(point[0], point[1], point[2]) ?: return@launch
                                select(MuscleSelection(muscle, point, angle))
                            }
                        },
                    )
                },
        )
    }
}

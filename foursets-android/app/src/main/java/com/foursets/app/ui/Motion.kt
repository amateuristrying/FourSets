package com.foursets.app.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.min

/** One motion language for the whole app: soft fades, short travel, no hard cuts. */
object Motion {
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** Matches SwiftUI's .spring(response: 0.52, dampingFraction: 0.88). */
    fun <T> reveal() = spring<T>(dampingRatio = 0.88f, stiffness = 146f)

    /** Content cross-fade: the old content dissolves quickly, the new one settles in. */
    fun fadeThrough(): ContentTransform =
        (fadeIn(tween(340, delayMillis = 70, easing = Emphasized)) +
            scaleIn(tween(420, delayMillis = 70, easing = Emphasized), initialScale = 0.985f))
            .togetherWith(fadeOut(tween(160, easing = Exit)))

    /** Lateral fade used inside sheets and step-by-step flows. */
    fun <S> AnimatedContentTransitionScope<S>.fadeSlide(forward: Boolean): ContentTransform {
        val distance = { full: Int -> (full * 0.08f).toInt() * if (forward) 1 else -1 }
        return (fadeIn(tween(320, delayMillis = 60, easing = Emphasized)) +
            slideInHorizontally(tween(420, easing = Emphasized)) { distance(it) })
            .togetherWith(fadeOut(tween(150, easing = Exit)) +
                slideOutHorizontally(tween(260, easing = Exit)) { -distance(it) / 2 })
    }

    /** Vertical fade for numbers and short status text. */
    fun <S> AnimatedContentTransitionScope<S>.rise(up: Boolean = true): ContentTransform =
        (fadeIn(tween(260, delayMillis = 40)) + slideInVertically(tween(320, easing = Emphasized)) { if (up) it / 2 else -it / 2 })
            .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.96f))
}

/** Android's "Remove animations" setting is the equivalent of iOS Reduce Motion. */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun systemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Each newly composed card reveals once: it fades in and rises 16dp on a spring,
 * staggered by [order]. Nothing pops into place. With reduced motion it is shown at once.
 * Pass [visible] = false to hold the reveal until a page becomes current.
 */
fun Modifier.reveal(order: Int = 0, visible: Boolean = true): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    val travel = with(LocalDensity.current) { 16.dp.toPx() }
    LaunchedEffect(visible, reduce) {
        if (!visible || progress.value == 1f) return@LaunchedEffect
        if (reduce) { progress.snapTo(1f); return@LaunchedEffect }
        delay(min(order, 7) * 55L + 40L)
        progress.animateTo(1f, Motion.reveal())
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * travel
    }
}

/** Shared press response: a soft dip in scale and opacity, like the iOS BrandButtonStyle. */
fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    label: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduce = LocalReduceMotion.current
    val scale by animateFloatAsState(
        if (pressed && !reduce) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press",
    )
    val alpha by animateFloatAsState(if (pressed) 0.78f else 1f, tween(130), label = "pressAlpha")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
        .clickable(source, indication = null, enabled = enabled, onClickLabel = label, role = role, onClick = onClick)
}

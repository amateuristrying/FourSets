package com.foursets.app.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Step-by-step flows (introduction and setup) never cut or slide whole screens. The
 * outgoing screen's components fade, lift and soften one after another; once they are
 * nearly gone the incoming components rise into place in reading order.
 */
val LocalStepScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

object StepMotion {
    /** Incoming components wait for the outgoing ones to clear. */
    const val ENTER_DELAY = 230
    const val ENTER = 560
    const val EXIT = 210
    const val ENTER_STAGGER = 62
    const val EXIT_STAGGER = 26
}

@Composable
fun <S> StepContent(target: S, modifier: Modifier = Modifier, label: String = "step", content: @Composable (S) -> Unit) {
    AnimatedContent(
        target, modifier,
        // Components animate themselves (stepItem); the containers just wait for them.
        transitionSpec = { (EnterTransition.None togetherWith ExitTransition.None).using(SizeTransform(clip = false)) },
        contentAlignment = Alignment.TopCenter,
        label = label,
    ) { state ->
        CompositionLocalProvider(LocalStepScope provides this) { content(state) }
    }
}

/**
 * One component of a step. Enters after [StepMotion.ENTER_DELAY] plus its [order];
 * leaves quickly, first components first. Outside a step it falls back to [reveal].
 */
fun Modifier.stepItem(order: Int): Modifier = composed {
    val scope = LocalStepScope.current ?: return@composed this.reveal(order)
    val reduce = LocalReduceMotion.current
    val density = LocalDensity.current
    val transition = scope.transition
    val step = order.coerceIn(0, 10)
    val progress by transition.animateFloat(
        transitionSpec = {
            when {
                reduce -> snap()
                targetState == EnterExitState.Visible ->
                    tween(StepMotion.ENTER, StepMotion.ENTER_DELAY + step * StepMotion.ENTER_STAGGER, Motion.Emphasized)
                else -> tween(StepMotion.EXIT, step * StepMotion.EXIT_STAGGER, Motion.Exit)
            }
        },
        label = "stepItem",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val leaving = transition.targetState == EnterExitState.PostExit
    val rise = with(density) { 22.dp.toPx() }
    val lift = with(density) { 12.dp.toPx() }
    val softness = with(density) { 9.dp.toPx() }
    graphicsLayer {
        val hidden = 1f - progress
        alpha = progress
        translationY = if (leaving) -hidden * lift else hidden * rise
        val scale = 1f - hidden * 0.015f
        scaleX = scale; scaleY = scale
        val blur = hidden * softness
        renderEffect = if (Build.VERSION.SDK_INT >= 31 && blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
    }
}

package com.foursets.app.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Avatar
import com.foursets.app.data.AccountInfo
import com.foursets.app.data.Preferences
import com.foursets.app.data.ProfileStore
import com.foursets.app.ui.AppAppearance
import com.foursets.app.ui.AppearanceButton
import com.foursets.app.ui.Brand
import com.foursets.app.ui.FourSetsWordmark
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.Motion
import com.foursets.app.ui.PrimaryButton
import com.foursets.app.ui.StepContent
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.pressable
import com.foursets.app.ui.stepItem
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class IntroPage(
    val lines: List<String>,
    val italicLast: Boolean,
    val copy: String,
    val size: Int,
    val smallSize: Int,
    val tracking: Float,
    val label: String,
)

private val pages = listOf(
    IntroPage(listOf("Every", "body is a", "system", "in motion."), true,
        "FourSets reads movement the\nway an engineer reads a machine —\nas force, timing and repetition.\nNot as a photograph, not as a feeling.",
        44, 39, -1.7f, "Every body is a system in motion."),
    IntroPage(listOf("Build a", "stronger you", "in motion."), true,
        "FourSets turns your movement data\ninto insights — so you can run farther,\nget stronger, and stay consistent.\nNot as a number, but as progress.",
        54, 43, -1.2f, "Build a stronger you in motion."),
)

/** Every screen before Home: two introduction pages, sign-up, then three setup steps. */
enum class Stage {
    Intro0, Intro1, Account, Email, Body, Details, Schedule;

    val introPage: Int? get() = when (this) { Intro0 -> 0; Intro1 -> 1; else -> null }
    val setupIndex: Int? get() = when (this) { Body -> 0; Details -> 1; Schedule -> 2; else -> null }

    companion object { fun intro(page: Int) = if (page <= 0) Intro0 else Intro1 }
}

/**
 * One continuous flow, so every change between screens is the same component-by-component
 * dissolve ([StepContent]). Introduction pages change only when the finger lifts: while
 * dragging, only the page dots and the next button respond.
 */
@Composable
fun OnboardingFlow(preferences: Preferences, profiles: ProfileStore) {
    val startsAtIntro = remember { !preferences.introductionCompleted }
    var stage by rememberSaveable { mutableStateOf(if (startsAtIntro) Stage.Intro0 else Stage.Account) }
    var viaEmail by rememberSaveable { mutableStateOf(false) }
    val draft = remember { SetupDraft(profiles.profile, preferences.preferredName) }
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var drag by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(1f) }

    fun go(next: Stage) { focus.clearFocus(); stage = next }
    fun finishIntro() {
        preferences.updateIntroduction(true)
        // People replaying the introduction already have a profile: the root returns them Home.
        if (!profiles.profile.completed) go(Stage.Account)
    }
    fun nextIntro() { val page = stage.introPage ?: return; if (page == pages.lastIndex) finishIntro() else go(Stage.intro(page + 1)) }
    fun previous(): Stage? = when (stage) {
        Stage.Intro0 -> null
        Stage.Intro1 -> Stage.Intro0
        Stage.Account -> if (startsAtIntro) Stage.Intro1 else null
        Stage.Email -> Stage.Account
        Stage.Body -> if (viaEmail) Stage.Email else Stage.Account
        Stage.Details -> Stage.Body
        Stage.Schedule -> Stage.Details
    }
    fun finishSetup() {
        preferences.updatePreferredName(draft.name.trim())
        // The avatar is drawn once, here; anyone who already has one keeps it.
        draft.avatar = Avatar.assign(draft.avatar, draft.sex)
        profiles.save(draft.toProfile(profiles.profile))
    }
    BackHandler(enabled = previous() != null) { previous()?.let(::go) }

    // How far the current drag leans toward the next (+) or previous (−) page.
    val page = stage.introPage
    val preview = if (page == null) 0f else (-drag / (width * 0.5f)).coerceIn(if (page == 0) 0f else -1f, 1f)

    Column(Modifier.fillMaxSize().background(Brand.background).safeDrawingPadding()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            FlowHeader(
                stage, preferences.appearance, preferences::updateAppearance,
                onSkip = ::finishIntro, onBack = { previous()?.let(::go) },
                modifier = Modifier.widthIn(max = 560.dp),
            )
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(page) {
                    if (page == null) return@pointerInput
                    width = size.width.toFloat()
                    val tracker = VelocityTracker()
                    fun settle() = scope.launch { animate(drag, 0f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)) { v, _ -> drag = v } }
                    detectHorizontalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onDragCancel = { settle() },
                        onDragEnd = {
                            // The screen changes only now, after the finger lifts.
                            val velocity = tracker.calculateVelocity().x
                            val threshold = size.width * 0.16f
                            when {
                                drag < -threshold || velocity < -900f -> nextIntro()
                                (drag > threshold || velocity > 900f) && page > 0 -> go(Stage.intro(page - 1))
                            }
                            settle()
                        },
                        onHorizontalDrag = { change, amount ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            val before = abs(drag) > size.width * 0.16f
                            drag += amount
                            if (before != abs(drag) > size.width * 0.16f) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        },
                    )
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            StepContent(stage, Modifier.fillMaxSize(), label = "onboarding") { current ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                        when (current) {
                            Stage.Intro0, Stage.Intro1 -> IntroPageContent(current.introPage!!)
                            Stage.Account -> AccountStep(
                                onGoogle = { email -> draft.account = AccountInfo(AccountInfo.GOOGLE, email); viaEmail = false; go(Stage.Body) },
                                onEmail = { go(Stage.Email) },
                            )
                            Stage.Email -> EmailStep(draft)
                            Stage.Body -> BodyStep(draft)
                            Stage.Details -> DetailsStep(draft)
                            Stage.Schedule -> ScheduleStep(draft)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val kind = when { stage.introPage != null -> 0; stage == Stage.Account -> 1; else -> 2 }
            AnimatedContent(
                kind,
                transitionSpec = { fadeIn(tween(360, 200)).togetherWith(fadeOut(tween(160))) },
                label = "footer",
            ) { footer ->
                when (footer) {
                    0 -> IntroFooter(
                        page = stage.introPage ?: pages.lastIndex,
                        preview = preview,
                        onContinue = ::nextIntro,
                        onPrevious = { stage.introPage?.takeIf { it > 0 }?.let { go(Stage.intro(it - 1)) } },
                        modifier = Modifier.widthIn(max = 560.dp),
                    )
                    1 -> Spacer(Modifier.height(4.dp))
                    else -> Column(Modifier.widthIn(max = 560.dp).padding(horizontal = 24.dp, vertical = 10.dp)) {
                        StoreError(profiles.error)
                        val enabled = when (stage) {
                            Stage.Email -> draft.emailValid
                            Stage.Body -> draft.bodyValid
                            Stage.Details -> draft.diet != null
                            else -> true
                        }
                        PrimaryButton(
                            if (stage == Stage.Schedule) "Finish setup" else "Continue",
                            icon = if (stage == Stage.Schedule) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.ArrowForward,
                            enabled = enabled,
                        ) {
                            when (stage) {
                                Stage.Email -> { draft.account = AccountInfo(AccountInfo.EMAIL, draft.email.trim()); viaEmail = true; go(Stage.Body) }
                                Stage.Body -> go(Stage.Details)
                                Stage.Details -> go(Stage.Schedule)
                                Stage.Schedule -> finishSetup()
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroPageContent(index: Int) {
    val page = pages[index]
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val artwork: Dp = when (index) {
            // Leave room for the headline and four lines of copy (Android type runs taller).
            0 -> (maxHeight - 330.dp).coerceIn(190.dp, 430.dp)
            else -> (maxHeight - 335.dp).coerceIn(190.dp, 460.dp)
        }
        val narrow = maxWidth < 360.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(artwork).padding(horizontal = 10.dp).stepItem(0)) {
                when (index) {
                    0 -> RunnerScene(true, Modifier.fillMaxSize())
                    else -> CheetahScene(true, Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.height(if (index == 0) 20.dp else 26.dp))
            Column(
                Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val size = (if (narrow) page.smallSize else page.size).sp
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = page.label; heading() },
                    verticalArrangement = Arrangement.spacedBy((-2).dp),
                ) {
                    page.lines.forEachIndexed { line, text ->
                        val italic = page.italicLast && line == page.lines.lastIndex
                        Text(text, style = Brand.headline(size, italic = italic, tracking = page.tracking.sp), color = Brand.ink,
                            modifier = Modifier.stepItem(1 + line))
                    }
                }
                Text(page.copy, style = Brand.body(if (index == 0) 15.sp else 17.sp), color = Brand.secondary,
                    modifier = Modifier.stepItem(page.lines.size + 1))
            }
        }
    }
}

@Composable
private fun FlowHeader(
    stage: Stage,
    appearance: AppAppearance,
    onAppearance: (AppAppearance) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = stage.ordinal >= Stage.Email.ordinal
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 10.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        AnimatedVisibility(form, enter = fadeIn(tween(300, 160)) + scaleIn(initialScale = 0.8f), exit = fadeOut(tween(140))) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Brand.surface).pressable(label = "Back", onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = Brand.ink, modifier = Modifier.size(20.dp)) }
        }
        AnimatedVisibility(!form, enter = fadeIn(tween(300, 160)), exit = fadeOut(tween(140))) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FourSetsWordmark(Modifier.width(130.dp).height(25.dp))
                AppearanceButton(appearance, onAppearance)
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(stage.setupIndex != null, enter = fadeIn(tween(300, 160)), exit = fadeOut(tween(140))) {
            SetupProgress(stage.setupIndex ?: 2, Modifier.width(120.dp))
        }
        AnimatedVisibility(stage.introPage != null, enter = fadeIn(tween(300, 160)), exit = fadeOut(tween(140))) {
            Box(
                Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).pressable(label = "Skip introduction", onClick = onSkip),
                contentAlignment = Alignment.Center,
            ) {
                Text("Skip", style = Brand.body(17.sp), color = if (Brand.colors.dark) Brand.ink else Brand.secondary)
            }
        }
    }
}

/**
 * Page dots and the next button. [preview] is the live drag (−1…1): the active pill
 * stretches toward the page under the finger and the button leans that way, but the
 * page itself only changes on release.
 */
@Composable
private fun IntroFooter(page: Int, preview: Float, onContinue: () -> Unit, onPrevious: () -> Unit, modifier: Modifier = Modifier) {
    val reduce = LocalReduceMotion.current
    val settled by animateFloatAsState(page.toFloat(), if (reduce) tween(0) else tween(420, easing = Motion.Emphasized), label = "dots")
    val position = (settled + preview).coerceIn(0f, pages.lastIndex.toFloat())
    val density = LocalDensity.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.heightIn(min = 44.dp).semantics {
                contentDescription = "Introduction progress"
                stateDescription = "Page ${page + 1} of ${pages.size}"
                customActions = listOf(
                    CustomAccessibilityAction("Previous introduction page") { onPrevious(); true },
                    CustomAccessibilityAction("Next introduction page") { onContinue(); true },
                )
            },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(pages.size) { index ->
                val weight = (1f - abs(index - position)).coerceIn(0f, 1f)
                Box(
                    Modifier.width(10.dp + 14.dp * weight).height(10.dp).clip(CircleShape)
                        .background(lerp(Brand.inactive, Brand.ink, weight)),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        val last = page == pages.lastIndex
        val lean = preview.coerceIn(-1f, 1f)
        Box(
            Modifier
                .graphicsLayer {
                    val s = 1f + 0.07f * abs(lean)
                    scaleX = s; scaleY = s
                }
                .size(62.dp)
                .clip(CircleShape)
                .background(Brand.ink)
                .pressable(label = if (last) "Finish introduction" else "Continue onboarding", onClick = onContinue)
                .semantics { contentDescription = if (last) "Finish introduction" else "Continue onboarding" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                last,
                transitionSpec = {
                    (fadeIn(tween(240, delayMillis = 60)) + scaleIn(tween(320, easing = Motion.Emphasized), initialScale = 0.6f))
                        .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.6f))
                },
                label = "nextIcon",
            ) { isLast ->
                Icon(
                    if (isLast) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null, tint = Brand.onInk,
                    modifier = Modifier.size(25.dp).graphicsLayer { translationX = with(density) { (lean * 7).dp.toPx() } },
                )
            }
        }
    }
}

package com.foursets.app.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.foursets.app.ui.AppAppearance
import com.foursets.app.ui.AppearanceButton
import com.foursets.app.ui.Brand
import com.foursets.app.ui.FourSetsWordmark
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.Motion
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class IntroPage(
    val lines: List<String>,
    val italicLast: Boolean,
    val copy: String?,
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
    IntroPage(listOf("Every", "movement", "counts."), true, null, 54, 43, -1.2f, "Every movement counts."),
)

/**
 * Three introduction pages with native paging. Each page's artwork, headline lines
 * and copy fade up in sequence the first time it becomes current; while swiping,
 * neighbouring pages dissolve and drift with a slight parallax instead of sliding hard.
 */
@Composable
fun OnboardingScreen(appearance: AppAppearance, onAppearance: (AppAppearance) -> Unit, onFinish: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val reduce = LocalReduceMotion.current
    fun go(page: Int) = scope.launch {
        if (reduce) pager.scrollToPage(page)
        else pager.animateScrollToPage(page, animationSpec = tween(620, easing = Motion.Emphasized))
    }

    Column(Modifier.fillMaxSize().background(Brand.background).safeDrawingPadding()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            OnboardingHeader(appearance, onAppearance, onSkip = onFinish, modifier = Modifier.widthIn(max = 560.dp))
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { index ->
            IntroPageContent(index, pager)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            OnboardingFooter(
                page = pager.currentPage,
                onContinue = { if (pager.currentPage == pages.lastIndex) onFinish() else go(pager.currentPage + 1) },
                onPrevious = { if (pager.currentPage > 0) go(pager.currentPage - 1) },
                modifier = Modifier.widthIn(max = 560.dp),
            )
        }
    }
}

@Composable
private fun IntroPageContent(index: Int, pager: PagerState) {
    val page = pages[index]
    val current = pager.currentPage == index
    val settled = pager.settledPage == index && !pager.isScrollInProgress
    val offset = { (pager.currentPage - index + pager.currentPageOffsetFraction) }
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val available = maxHeight
        val width = maxWidth
        val artwork: Dp = when (index) {
            // Leave room for the headline and four lines of copy (Android type runs taller).
            0 -> (available - 330.dp).coerceIn(190.dp, 430.dp)
            1 -> (available - 335.dp).coerceIn(190.dp, 460.dp)
            else -> (available - 195.dp).coerceIn(230.dp, 540.dp)
        }
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    // Dissolve between pages rather than a hard slide.
                    val f = offset().absoluteValue.coerceIn(0f, 1f)
                    alpha = lerp(1f, 0.15f, f)
                },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(artwork)
                    .padding(horizontal = 10.dp)
                    .graphicsLayer {
                        // Artwork trails the swipe for a gentle parallax.
                        translationX = offset() * size.width * 0.35f
                    }
                    .reveal(0, visible = current),
            ) {
                when (index) {
                    0 -> RunnerScene(settled, Modifier.fillMaxSize())
                    1 -> CheetahScene(settled, Modifier.fillMaxSize())
                    else -> PullUpScene(settled, Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.height(if (index == 0) 20.dp else 26.dp))
            Column(
                Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp)
                    .graphicsLayer { translationX = with(density) { (offset() * -24).dp.toPx() } },
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val size = (if (width < 360.dp) page.smallSize else page.size).sp
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = page.label; heading() },
                    verticalArrangement = Arrangement.spacedBy((-2).dp),
                ) {
                    page.lines.forEachIndexed { line, text ->
                        val italic = page.italicLast && line == page.lines.lastIndex
                        Text(
                            text,
                            style = Brand.headline(size, italic = italic, tracking = page.tracking.sp),
                            color = Brand.ink,
                            modifier = Modifier.reveal(1 + line, visible = current),
                        )
                    }
                }
                page.copy?.let {
                    Text(
                        it,
                        style = Brand.body(if (index == 0) 15.sp else 17.sp),
                        color = Brand.secondary,
                        modifier = Modifier.reveal(page.lines.size + 1, visible = current),
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingHeader(appearance: AppAppearance, onAppearance: (AppAppearance) -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 10.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        FourSetsWordmark(Modifier.width(130.dp).height(25.dp))
        AppearanceButton(appearance, onAppearance)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).pressable(label = "Skip introduction", onClick = onSkip),
            contentAlignment = Alignment.Center,
        ) {
            Text("Skip", style = Brand.body(17.sp), color = if (Brand.colors.dark) Brand.ink else Brand.secondary)
        }
    }
}

@Composable
private fun OnboardingFooter(page: Int, onContinue: () -> Unit, onPrevious: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.heightIn(min = 44.dp).semantics {
                contentDescription = "Introduction progress"
                stateDescription = "Page ${page + 1} of 3"
                customActions = listOf(
                    CustomAccessibilityAction("Previous introduction page") { onPrevious(); true },
                    CustomAccessibilityAction("Next introduction page") { onContinue(); true },
                )
            },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                val active = index == page
                val width by animateDpAsState(if (active) 22.dp else 10.dp, tween(380, easing = Motion.Emphasized), label = "dot")
                val color by animateColorAsState(if (active) Brand.ink else Brand.inactive, tween(320), label = "dotColor")
                Box(Modifier.width(width).height(10.dp).clip(CircleShape).background(color))
            }
        }
        Spacer(Modifier.weight(1f))
        val last = page == 2
        Box(
            Modifier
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
                    contentDescription = null, tint = Brand.onInk, modifier = Modifier.size(25.dp),
                )
            }
        }
    }
}

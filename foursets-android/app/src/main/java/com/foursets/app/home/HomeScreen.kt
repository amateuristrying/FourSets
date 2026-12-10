package com.foursets.app.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.HealthStore
import com.foursets.app.data.MuscleRegion
import com.foursets.app.data.PersonalStore
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.Preferences
import com.foursets.app.data.TrainingInsights
import com.foursets.app.data.WorkoutStore
import com.foursets.app.screens.AccountSheet
import com.foursets.app.screens.DashboardScreen
import com.foursets.app.screens.LearnSheet
import com.foursets.app.screens.NutritionScreen
import com.foursets.app.screens.PlannerSheet
import com.foursets.app.screens.SocialsScreen
import com.foursets.app.screens.TimelineScreen
import com.foursets.app.screens.WorkoutJournalSheet
import com.foursets.app.ui.AppearanceButton
import com.foursets.app.ui.Brand
import com.foursets.app.ui.FourSetsWordmark
import com.foursets.app.ui.Motion
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

enum class HomeSection(val title: String, val subtitle: String) {
    Home("Home", "Your body. Your potential."),
    Timeline("Timeline", "Your movement, over time."),
    Dashboard("Dashboard", "A clearer view of your progress."),
    Nutrition("Nutrition", "Fuel for every movement."),
    Socials("Socials", "Stronger, together."),
}

private enum class HomeAction(val title: String, val caption: String, val icon: ImageVector) {
    Register("Register a workout", "Register\na workout", Icons.Outlined.Add),
    Schedule("Schedule a workout", "Schedule\na workout", Icons.Outlined.EditCalendar),
    Learn("Learn", "Learn", Icons.AutoMirrored.Outlined.MenuBook),
}

private data class Selected(val muscle: MuscleRegion, val hit: MuscleSelection?)

@Composable
fun HomeScreen(
    preferences: Preferences,
    workouts: WorkoutStore,
    personal: PersonalStore,
    profiles: ProfileStore,
    health: HealthStore,
    onReplayIntroduction: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(HomeSection.Home) }
    var action by remember { mutableStateOf<HomeAction?>(null) }
    var showingAccount by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Selected?>(null) }
    var bodyOrigin by remember { mutableStateOf(Offset.Zero) }
    var bodySize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val yaw = remember { Animatable(0f) }
    val context = androidx.compose.ui.platform.LocalContext.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.background)
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val narrow = maxWidth < 360.dp
            val railTop = max(90f, maxHeight.value * 0.43f - 120f).dp
            Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                Header(preferences) { showingAccount = true }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        section,
                        transitionSpec = { Motion.fadeThrough() },
                        label = "section",
                        modifier = Modifier.fillMaxSize(),
                    ) { current ->
                        when (current) {
                            HomeSection.Home -> HomeFigure(
                                preferences, workouts, yaw,
                                active = selected == null && action == null && !showingAccount,
                                onSelect = { selected = Selected(it.muscle, it) },
                                onChoose = { selected = Selected(it, null) },
                                onPositioned = { origin, size -> bodyOrigin = origin; bodySize = size },
                            )
                            HomeSection.Timeline -> TimelineScreen(workouts, personal, profiles)
                            HomeSection.Dashboard -> DashboardScreen(workouts, health)
                            HomeSection.Nutrition -> NutritionScreen(personal)
                            HomeSection.Socials -> SocialsScreen(workouts, preferences)
                        }
                    }
                    LineSidebar(
                        selection = section,
                        compact = section != HomeSection.Home,
                        onSelect = { section = it },
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = railTop, end = if (section == HomeSection.Home) 10.dp else 0.dp),
                    )
                }
                AnimatedVisibility(
                    section == HomeSection.Home,
                    enter = fadeIn(tween(320, 80)) + expandVertically(tween(380, easing = Motion.Emphasized)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(320, easing = Motion.Emphasized)),
                ) {
                    Actions(narrow) { action = it }
                }
            }
        }

        // The muscle callout floats over everything and dissolves away on close.
        val current = selected
        AnimatedVisibility(current != null, enter = fadeIn(tween(1)), exit = fadeOut(tween(220))) {
            val shown = remember { current } ?: return@AnimatedVisibility
            val model = remember { BodyModel.load(context).getOrNull() }
            val anchor = shown.hit?.let { hit ->
                if (model == null) return@let null
                val (x, y) = model.project(hit.point[0], hit.point[1], hit.point[2], hit.yaw, bodySize.width, bodySize.height)
                Offset(bodyOrigin.x - rootOrigin.x + x, bodyOrigin.y - rootOrigin.y + y)
            }
            MuscleCallout(shown.muscle, anchor, workouts) { selected = null }
        }
    }

    if (showingAccount) AccountSheet(preferences, profiles, onDismiss = { showingAccount = false }, onReplay = onReplayIntroduction)
    when (action) {
        HomeAction.Register -> WorkoutJournalSheet(workouts) { action = null }
        HomeAction.Schedule -> PlannerSheet(personal, workouts, profiles) { action = null }
        HomeAction.Learn -> LearnSheet(workouts) { action = null }
        null -> Unit
    }
}

@Composable
private fun Header(preferences: Preferences, onAccount: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp).height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        FourSetsWordmark(Modifier.width(130.dp).height(25.dp))
        AppearanceButton(preferences.appearance, preferences::updateAppearance)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Brand.surface)
                .border(0.7.dp, Brand.ink.copy(alpha = 0.18f), CircleShape)
                .pressable(label = "Account", onClick = onAccount)
                .semantics { contentDescription = "Account" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.AccountCircle, null, tint = Brand.ink, modifier = Modifier.size(30.dp)) }
    }
}

@Composable
private fun HomeFigure(
    preferences: Preferences,
    workouts: WorkoutStore,
    yaw: Animatable<Float, *>,
    active: Boolean,
    onSelect: (MuscleSelection) -> Unit,
    onChoose: (MuscleRegion) -> Unit,
    onPositioned: (Offset, androidx.compose.ui.geometry.Size) -> Unit,
) {
    val insights = remember(workouts.entries) { TrainingInsights(workouts.entries) }
    val showActivity = preferences.showsActivity && insights.totalSets > 0
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 26.dp, top = 26.dp).reveal(0), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(Brand.ink))
            Spacer(Modifier.width(8.dp))
            Text("YOUR BODY, IN MOTION", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
                fontSize = 9.sp, letterSpacing = 2.sp, color = Brand.secondary)
        }
        Row(Modifier.padding(start = 26.dp).heightIn(min = 34.dp).reveal(1), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.heightIn(min = 34.dp).pressable(label = "Show activity") { preferences.updateShowsActivity(!preferences.showsActivity) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Outlined.Contrast, null, tint = Brand.ink, modifier = Modifier.size(14.dp))
                AnimatedContent(preferences.showsActivity, label = "activityLabel",
                    transitionSpec = { fadeIn(tween(220, 60)).togetherWith(fadeOut(tween(120))) }) { on ->
                    Text(if (on) "7-day activity" else "Show activity", fontSize = 11.sp, color = Brand.ink)
                }
            }
            AnimatedVisibility(preferences.showsActivity, enter = fadeIn(tween(260)), exit = fadeOut(tween(160))) {
                if (insights.totalSets == 0) {
                    Text("Log sets to colour your map", fontSize = 9.sp, color = Brand.secondary)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFFF453A)))
                        Text("No sets", fontSize = 9.sp, color = Brand.secondary)
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF30D158)))
                        Text("Most sets", fontSize = 9.sp, color = Brand.secondary)
                    }
                }
            }
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        val radius by androidx.compose.runtime.produceState(0.277f) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { BodyModel.load(context).getOrNull()?.radius ?: 0.277f }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
          BodyStage(yaw, radius, bodyStart = 4.dp, bodyEnd = 70.dp, modifier = Modifier.matchParentSize().reveal(1))
          Box(Modifier.fillMaxSize().padding(start = 4.dp, end = 70.dp)) {
            HomeBody(
                yaw, active,
                activity = if (showActivity) insights.trainingMap() else null,
                onSelect = onSelect, onChooseMuscle = onChoose,
                modifier = Modifier.fillMaxSize().onGloballyPositioned {
                    onPositioned(it.positionInRoot(), androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat()))
                },
            )
            Box(Modifier.align(Alignment.BottomStart).padding(start = 22.dp).offset(y = 8.dp).reveal(3)) {
                Row(
                    Modifier.heightIn(min = 32.dp).pressable(label = "Choose a muscle") { menu = true },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.TouchApp, null, tint = Brand.secondary, modifier = Modifier.size(12.dp))
                    Text("TAP A MUSCLE · DRAG TO ROTATE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
                        fontSize = 8.sp, letterSpacing = 0.7.sp, color = Brand.secondary)
                }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    MuscleRegion.entries.forEach { muscle ->
                        DropdownMenuItem({ Text(muscle.title) }, onClick = { menu = false; onChoose(muscle) })
                    }
                }
            }
          }
        }
    }
}

@Composable
private fun Actions(narrow: Boolean, onAction: (HomeAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (narrow) 16.dp else 24.dp).padding(top = 12.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        HomeAction.entries.forEachIndexed { index, item ->
            val primary = item == HomeAction.Register
            Column(
                Modifier.weight(1f).pressable(label = item.title) { onAction(item) }.reveal(2 + index),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(
                    Modifier.size(62.dp).clip(CircleShape).background(if (primary) Brand.ink else Brand.surface)
                        .border(0.8.dp, Brand.ink.copy(alpha = if (primary) 0f else 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item.icon, null, tint = if (primary) Brand.onInk else Brand.ink, modifier = Modifier.size(if (primary) 27.dp else 22.dp))
                }
                Text(item.caption, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = Brand.ink)
            }
        }
    }
}

/**
 * Touch-first line sidebar: tap a row, or slide a finger continuously along the rail
 * to scrub sections. Lines near the finger lengthen smoothly; each change ticks.
 */
@Composable
private fun LineSidebar(selection: HomeSection, compact: Boolean, onSelect: (HomeSection) -> Unit, modifier: Modifier = Modifier) {
    var fingerY by remember { mutableStateOf<Float?>(null) }
    val haptics = LocalHapticFeedback.current
    val rowHeight = 48.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(selection) {
        if (first) first = false else haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    val width by animateDpAsState(if (compact) 44.dp else 104.dp, tween(380, easing = Motion.Emphasized), label = "railWidth")

    fun sectionAt(y: Float) = HomeSection.entries[floor(y / rowPx).toInt().coerceIn(0, HomeSection.entries.lastIndex)]

    Column(
        modifier
            .width(width)
            .semantics { contentDescription = "Main navigation" }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { fingerY = it.y; onSelect(sectionAt(it.y)) },
                    onDragEnd = { fingerY = null },
                    onDragCancel = { fingerY = null },
                    onVerticalDrag = { change, _ -> fingerY = change.position.y; onSelect(sectionAt(change.position.y)) },
                )
            },
    ) {
        HomeSection.entries.forEach { item ->
            val isSelected = item == selection
            val target = if (isSelected) 1f else fingerY?.let { y ->
                val distance = abs(y - (item.ordinal + 0.5f) * rowPx)
                val p = max(0f, 1f - distance / (90f * rowPx / 48f))
                p * p * (3 - 2 * p)
            } ?: 0f
            val effect by animateFloatAsState(target, tween(if (fingerY != null) 100 else 140), label = "influence")
            val textColor by animateColorAsState(if (isSelected) Brand.ink else Brand.secondary, tween(160), label = "railText")
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .pressable(role = Role.Tab, label = item.title) { onSelect(item) }
                    .semantics { selected = isSelected; contentDescription = item.title },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                AnimatedContent(compact && fingerY == null, label = "railLabel",
                    transitionSpec = { fadeIn(tween(200, 40)).togetherWith(fadeOut(tween(100))) }) { numbered ->
                    Text(
                        if (numbered) "%02d".format(item.ordinal + 1) else item.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer { translationX = -effect * 4 * density },
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .width(if (compact) (6 + effect * 7).dp else (12 + effect * 16).dp)
                        .height(if (isSelected) 2.dp else 1.dp)
                        .background(Brand.ink.copy(alpha = 0.25f + effect * 0.75f)),
                )
            }
        }
    }
}

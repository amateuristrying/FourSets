package com.foursets.app.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Exercise
import com.foursets.app.data.MuscleRegion
import com.foursets.app.data.WorkoutEntry
import com.foursets.app.data.WorkoutStore
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandStepper
import com.foursets.app.ui.CircleIconButton
import com.foursets.app.ui.GhostButton
import com.foursets.app.ui.Hairline
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.MonoCaption
import com.foursets.app.ui.Motion
import com.foursets.app.ui.Motion.fadeSlide
import com.foursets.app.ui.PrimaryButton
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private sealed interface PickerStep {
    val depth: Int
    data object Browse : PickerStep { override val depth = 0 }
    data class Edit(val exercise: Exercise) : PickerStep { override val depth = 1 }
    data class Saved(val entry: WorkoutEntry) : PickerStep { override val depth = 2 }
}

/**
 * Browse → log → confirmation, each step dissolving and drifting in the direction of
 * travel. Shared by the body callout, the workout log and Learn.
 */
@Composable
fun ExercisePicker(
    muscle: MuscleRegion,
    store: WorkoutStore,
    onClose: () -> Unit,
    initialExercise: Exercise? = null,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableStateOf<PickerStep>(initialExercise?.let { PickerStep.Edit(it) } ?: PickerStep.Browse) }
    var query by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current

    Column(modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(step != PickerStep.Browse, enter = fadeIn(tween(200)), exit = fadeOut(tween(120))) {
                Box(
                    Modifier.size(width = 36.dp, height = 44.dp).pressable(label = "Back to exercises") { step = PickerStep.Browse },
                    contentAlignment = Alignment.CenterStart,
                ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to exercises", tint = Brand.ink) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(muscle.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Brand.ink, modifier = Modifier.semantics { heading() })
                AnimatedContent(
                    when (step) {
                        is PickerStep.Saved -> "TODAY · SAVED ON THIS DEVICE"
                        is PickerStep.Edit -> "TODAY · LOG YOUR WORK"
                        PickerStep.Browse -> "TODAY · CHOOSE AN EXERCISE"
                    },
                    transitionSpec = { fadeIn(tween(220, 60)).togetherWith(fadeOut(tween(120))) },
                    label = "pickerCaption",
                ) { Text(it, style = MonoCaption.copy(fontSize = 9.sp, letterSpacing = 1.sp), color = Brand.secondary) }
            }
            CircleIconButton(Icons.Outlined.Close, "Close exercises", onClick = onClose)
        }
        Hairline(0.15f)
        AnimatedContent(
            step,
            modifier = Modifier.weight(1f, fill = false),
            transitionSpec = { fadeSlide(forward = targetState.depth >= initialState.depth) },
            contentKey = { it.depth },
            label = "pickerStep",
        ) { current ->
            when (current) {
                PickerStep.Browse -> ExerciseBrowser(muscle, query, { query = it }) { step = PickerStep.Edit(it) }
                is PickerStep.Edit -> ExerciseLogEditor(current.exercise, muscle, store) { entry ->
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    step = PickerStep.Saved(entry)
                }
                is PickerStep.Saved -> Confirmation(current.entry, store,
                    onAnother = { query = ""; step = PickerStep.Browse },
                    onUndo = { if (store.remove(current.entry)) step = PickerStep.Browse })
            }
        }
    }
}

@Composable
private fun ExerciseBrowser(muscle: MuscleRegion, query: String, onQuery: (String) -> Unit, onPick: (Exercise) -> Unit) {
    val focus = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(Brand.surface).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Icon(Icons.Outlined.Search, null, tint = Brand.secondary, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search exercises", color = Brand.secondary, fontSize = 15.sp)
                BasicTextField(
                    query, onQuery, singleLine = true,
                    textStyle = TextStyle(color = Brand.ink, fontSize = 15.sp),
                    cursorBrush = SolidColor(Brand.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Icon(Icons.Outlined.Cancel, "Clear search", tint = Brand.secondary,
                    modifier = Modifier.size(30.dp).padding(4.dp).pressable { onQuery("") })
            }
        }
        val matches = remember(query, muscle) { Exercise.search(query, muscle) }
        LazyColumn(Modifier.fillMaxWidth()) {
            if (matches.isEmpty()) {
                item {
                    Column(Modifier.padding(vertical = 18.dp).reveal(0), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No matching exercises", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Brand.ink)
                        Text("Try another name or equipment, such as dumbbell or cable.", fontSize = 13.sp, color = Brand.secondary)
                        GhostButton("Clear search") { onQuery("") }
                    }
                }
            }
            itemsIndexed(matches, key = { _, item -> item.id }) { index, item ->
                Column(Modifier.animateItem().reveal(index)) {
                    Row(
                        Modifier.fillMaxWidth().pressable(label = item.name) { focus.clearFocus(); onPick(item) }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Brand.ink)
                            Text(item.equipment, fontSize = 12.sp, color = Brand.secondary)
                        }
                        Box(
                            Modifier.size(30.dp).border(0.7.dp, Brand.ink.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.NorthEast, null, tint = Brand.ink, modifier = Modifier.size(13.dp)) }
                    }
                    Hairline(0.10f)
                }
            }
        }
    }
}

@Composable
private fun ExerciseLogEditor(exercise: Exercise, muscle: MuscleRegion, store: WorkoutStore, onSave: (WorkoutEntry) -> Unit) {
    var sets by remember { mutableIntStateOf(3) }
    var reps by remember { mutableIntStateOf(10) }
    var seconds by remember { mutableIntStateOf(30) }
    var weight by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val kilograms = weight.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val validWeight = weight.isBlank() || (kilograms != null && kilograms.isFinite() && kilograms in 0.0..1500.0)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(exercise.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink, modifier = Modifier.reveal(0))
            Text("Enter what you completed. Reps and weight apply to each set in this entry.",
                fontSize = 12.sp, color = Brand.secondary, modifier = Modifier.reveal(1))
            Box(Modifier.reveal(2)) { BrandStepper("Sets", sets, 1..20) { sets = it } }
            Box(Modifier.reveal(3)) {
                if (exercise.timed) BrandStepper("Seconds", seconds, 5..3600, step = 5) { seconds = it }
                else BrandStepper("Reps", reps, 1..100) { reps = it }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.surface).padding(12.dp).reveal(4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Weight", fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
                Box(Modifier.width(110.dp), contentAlignment = Alignment.CenterEnd) {
                    if (weight.isEmpty()) Text("Optional", color = Brand.secondary, fontSize = 15.sp)
                    BasicTextField(
                        weight, { weight = it }, singleLine = true,
                        textStyle = TextStyle(color = Brand.ink, fontSize = 15.sp, textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(Brand.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text("kg", color = Brand.secondary, fontSize = 15.sp)
            }
            AnimatedVisibility(!validWeight) {
                Text("Enter a weight from 0 to 1,500 kg, or leave it blank.", fontSize = 12.sp, color = Brand.ink)
            }
            store.error?.let { Text(it, fontSize = 12.sp, color = Brand.ink) }
        }
        PrimaryButton("Log exercise", Modifier.reveal(5), icon = Icons.Outlined.NorthEast, enabled = validWeight) {
            focus.clearFocus()
            store.log(exercise, muscle, sets, reps, seconds, kilograms)?.let(onSave)
        }
    }
}

@Composable
private fun Confirmation(entry: WorkoutEntry, store: WorkoutStore, onAnother: () -> Unit, onUndo: () -> Unit) {
    val reduce = LocalReduceMotion.current
    val tick = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) { tick.animateTo(1f, tween(520, delayMillis = 120, easing = Motion.Emphasized)) }
    val ink = Brand.ink
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.size(48.dp).border(0.8.dp, Brand.ink.copy(alpha = 0.4f), CircleShape)
                .graphicsLayer { val s = 0.7f + 0.3f * tick.value; scaleX = s; scaleY = s; alpha = tick.value },
            contentAlignment = Alignment.Center,
        ) {
            // The check mark draws itself in.
            Canvas(Modifier.size(22.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.55f)
                    lineTo(size.width * 0.40f, size.height * 0.80f)
                    lineTo(size.width * 0.90f, size.height * 0.22f)
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * tick.value, partial, true)
                drawPath(partial, ink, style = Stroke(1.6f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Text("Movement logged.", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Brand.ink, modifier = Modifier.reveal(1))
        Text(entry.exerciseName, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Brand.ink, modifier = Modifier.reveal(2))
        Text(entry.summary, fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(2))
        GhostButton("Add another exercise", Modifier.reveal(3), icon = Icons.Outlined.Add, onClick = onAnother)
        GhostButton("Undo this entry", Modifier.reveal(4), color = Brand.secondary, onClick = onUndo)
        store.error?.let { Text(it, fontSize = 13.sp, color = Brand.secondary) }
    }
}

/**
 * The floating panel anchored to a tapped muscle: the scrim fades in, a fine connector
 * line draws from the surface point to the panel, and the panel rises into place.
 */
@Composable
fun MuscleCallout(
    muscle: MuscleRegion,
    anchor: Offset?,
    store: WorkoutStore,
    onClose: () -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val appear = remember { Animatable(if (reduce) 1f else 0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        appear.animateTo(1f, tween(380, easing = Motion.Emphasized))
    }
    val ink = Brand.ink
    val background = Brand.background
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val insets = WindowInsets.safeDrawing
        val frame = panelFrame(widthPx, heightPx, anchor, density.density, insets.getTop(density).toFloat(), insets.getBottom(density).toFloat())

        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = appear.value }
                .background(background.copy(alpha = 0.40f))
                .pointerInput(Unit) { detectTapGestures { onClose() } },
        )
        if (anchor != null) {
            Canvas(Modifier.fillMaxSize()) {
                val below = frame.top > anchor.y
                val end = Offset(
                    min(max(anchor.x + 32 * density.density, frame.left + 28 * density.density), frame.right - 28 * density.density),
                    if (below) frame.top else frame.bottom,
                )
                val path = Path().apply {
                    moveTo(anchor.x, anchor.y)
                    lineTo(end.x, anchor.y + (if (below) 18 else -18) * density.density)
                    lineTo(end.x, end.y)
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * appear.value, partial, true)
                drawPath(partial, ink.copy(alpha = 0.8f), style = Stroke(0.8f * density.density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(ink, 2.5f * density.density * appear.value, anchor)
                drawCircle(ink.copy(alpha = 0.5f), 8.5f * density.density, anchor, style = Stroke(0.7f * density.density), alpha = appear.value)
            }
        }
        val shape = RoundedCornerShape(24.dp)
        ExercisePicker(
            muscle, store, onClose,
            modifier = Modifier
                .offset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                .size(with(density) { frame.width.toDp() }, with(density) { frame.height.toDp() })
                .graphicsLayer {
                    alpha = appear.value
                    translationY = (1f - appear.value) * 12 * density.density
                }
                .shadow(24.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
                .clip(shape)
                .background(background)
                .border(0.7.dp, ink.copy(alpha = 0.25f), shape)
                .pointerInput(Unit) { detectTapGestures { } },
        )
    }
}

/** Above or below the tap, whichever has more room; identical rules to iOS. */
private fun panelFrame(
    width: Float, height: Float, anchor: Offset?, density: Float, topInset: Float, bottomInset: Float,
): androidx.compose.ui.geometry.Rect {
    val top = topInset + min(64f * density, height * 0.12f)
    val bottom = bottomInset + 12f * density
    val desired = min(440f * density, height * 0.59f)
    val point = anchor ?: Offset(width / 2, top)
    val above = max(0f, point.y - top - 32 * density)
    val below = max(0f, height - bottom - point.y - 32 * density)
    val useBelow = below >= above
    val available = if (useBelow) below else above
    val panelHeight = min(height - top - bottom, max(min(260f * density, desired), min(desired, available)))
    val y = if (useBelow) height - bottom - panelHeight else top
    val margin = 16f * density
    return androidx.compose.ui.geometry.Rect(margin, y, max(margin, width - margin), y + max(0f, panelHeight))
}

package com.foursets.app.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.foursets.app.data.Format
import com.foursets.app.data.HealthStore
import com.foursets.app.data.MuscleRegion
import com.foursets.app.data.TrainingInsights
import com.foursets.app.data.WorkoutStore
import com.foursets.app.ui.Brand
import com.foursets.app.ui.Dates
import com.foursets.app.ui.Hairline
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.MetricValue
import com.foursets.app.ui.Motion
import com.foursets.app.ui.SectionHeading
import com.foursets.app.ui.SectionPage
import com.foursets.app.ui.SegmentedControl
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.max

@Composable
fun DashboardScreen(workouts: WorkoutStore, health: HealthStore) {
    var period by rememberSaveable { mutableStateOf(7) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    val insights = remember(workouts.entries, period) { TrainingInsights(workouts.entries, period) }
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(health.permissionContract) { granted ->
        scope.launch { health.onPermissionResult(granted) }
    }
    LaunchedEffect(Unit) { health.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { health.refresh() } }

    SectionPage {
        SectionHeading("Dashboard", "The bigger picture", "See the work. Understand your rhythm.")
        SegmentedControl(listOf(7 to "7 days", 30 to "30 days"), period, { period = it; selectedDay = null }, Modifier.reveal(2))

        JournalCard(Modifier.reveal(3)) {
            Row {
                MetricValue("${insights.activeDays}", "training days", Modifier.weight(1f))
                MetricValue("${insights.totalSets}", "sets logged", Modifier.weight(1f))
            }
            Spacer(Modifier.height(22.dp))
            SetsChart(insights, period, selectedDay) { selectedDay = if (selectedDay == it) null else it }
            AnimatedVisibility(selectedDay != null, enter = fadeIn(tween(220)), exit = fadeOut(tween(140))) {
                val day = insights.days.firstOrNull { it.date == selectedDay }
                Text(
                    day?.let { "${Dates.monthDay(it.date)} · ${it.sets} sets" }.orEmpty(),
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink, modifier = Modifier.padding(top = 10.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (insights.totalSets == 0) "Log your first workout on Home to start your chart."
                else "${Format.number(insights.volume, 0)} kg of recorded volume · weight × reps × sets",
                fontSize = 12.sp, color = Brand.secondary,
            )
        }

        JournalCard(Modifier.reveal(4)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.MonitorHeart, null, tint = Brand.ink, modifier = Modifier.size(20.dp))
                Text("From Health Connect", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
            }
            Spacer(Modifier.height(10.dp))
            Text("Bring in readings your watch or health band shares with Health Connect.", fontSize = 15.sp, color = Brand.secondary)
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brand.ink.copy(alpha = 0.08f))
                    .pressable(enabled = !health.loading) {
                        if (health.available) launcher.launch(health.permissions) else health.unavailableMessage()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (health.requested) "Manage connection" else "Connect Health Connect", fontSize = 15.sp, color = Brand.ink,
                    modifier = Modifier.weight(1f))
                AnimatedContent(health.loading, label = "healthLoading",
                    transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(120))) }) { loading ->
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Brand.ink, strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.NorthEast, null, tint = Brand.ink, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            StoreError(health.message)
            HealthRow(health, "Steps", "steps", "steps", Icons.AutoMirrored.Outlined.DirectionsWalk)
            HealthRow(health, "Active energy", "energy", "kcal", Icons.Outlined.LocalFireDepartment)
            HealthRow(health, "Heart rate", "heart", "BPM", Icons.Outlined.FavoriteBorder)
            HealthRow(health, "Blood oxygen", "oxygen", "% SpO₂", Icons.Outlined.WaterDrop, multiplier = 100.0)
            HealthRow(health, "Sleep", "sleep", "hr", Icons.Outlined.Bedtime)
            Spacer(Modifier.height(12.dp))
            Text(
                "Missing readings mean there are no samples available to FourSets, or read access wasn’t shared. " +
                    "Change access in Health Connect → App permissions → FourSets.",
                fontSize = 12.sp, color = Brand.secondary,
            )
        }

        JournalCard(Modifier.reveal(5)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmallLabel("Muscle balance")
                Spacer(Modifier.weight(1f))
                Text("SETS", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Brand.secondary)
            }
            Spacer(Modifier.height(16.dp))
            val maximum = max(1, MuscleRegion.entries.maxOf { insights.sets(it) })
            MuscleRegion.entries.forEachIndexed { index, muscle ->
                val sets = insights.sets(muscle)
                val fraction by animateFloatAsState(sets.toFloat() / maximum, tween(600, delayMillis = index * 30, easing = Motion.Emphasized), label = "balance")
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) { contentDescription = "${muscle.title}, $sets sets" },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(muscle.title, fontSize = 12.sp, color = Brand.ink, modifier = Modifier.width(76.dp))
                    Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50)).background(Brand.ink.copy(alpha = 0.08f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(50)).background(Brand.ink.copy(alpha = 0.8f)))
                    }
                    Text("$sets", fontSize = 12.sp, color = Brand.ink, textAlign = TextAlign.End, modifier = Modifier.width(25.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Sets are attributed to the muscle you selected when logging. This shows activity, not recovery.",
                fontSize = 12.sp, color = Brand.secondary)
        }
    }
}

/** Bars grow in from the baseline and re-flow when the period changes. Tap a bar to inspect it. */
@Composable
private fun SetsChart(insights: TrainingInsights, period: Int, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    val ink = Brand.ink
    val secondary = Brand.secondary
    val reduce = LocalReduceMotion.current
    val grow = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(period) {
        if (!reduce) { grow.snapTo(0f); grow.animateTo(1f, tween(700, easing = Motion.Emphasized)) }
    }
    val top = max(4, insights.days.maxOfOrNull { it.sets } ?: 0)
    val days = insights.days
    Column {
        Canvas(
            Modifier.fillMaxWidth().height(150.dp)
                .semantics { contentDescription = "Sets by day: ${insights.totalSets} sets across ${insights.activeDays} days" }
                .pointerInput(days) {
                    detectTapGestures { offset ->
                        val index = (offset.x / size.width * days.size).toInt().coerceIn(0, days.lastIndex)
                        onSelect(days[index].date)
                    }
                },
        ) {
            val slot = size.width / days.size
            val barWidth = slot * if (period == 7) 0.56f else 0.62f
            for (step in 0..2) {
                val y = size.height * step / 2f
                drawLine(ink.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            days.forEachIndexed { index, day ->
                val stagger = ((grow.value * (1f + days.size * 0.03f)) - index * 0.03f).coerceIn(0f, 1f)
                val height = size.height * day.sets / top * Motion.Emphasized.transform(stagger)
                val x = index * slot + (slot - barWidth) / 2
                if (day.date == selected) {
                    drawLine(secondary.copy(alpha = 0.6f), Offset(x + barWidth / 2, 0f), Offset(x + barWidth / 2, size.height),
                        strokeWidth = 1f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * density, 3 * density)))
                }
                if (height > 0f) {
                    drawRoundRect(
                        Brush.verticalGradient(listOf(ink, ink.copy(alpha = 0.7f)), startY = size.height - height, endY = size.height),
                        topLeft = Offset(x, size.height - height), size = Size(barWidth, height),
                        cornerRadius = CornerRadius(3 * density),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            days.forEachIndexed { index, day ->
                val show = period == 7 || index % 7 == (days.size - 1) % 7
                Text(if (show) "${day.date.dayOfMonth}" else "", fontSize = 10.sp, color = secondary,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HealthRow(health: HealthStore, title: String, key: String, unit: String, icon: ImageVector, multiplier: Double = 1.0) {
    val reading = health.readings[key]
    Column(Modifier.padding(top = 6.dp).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Hairline(0.1f)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Brand.ink, modifier = Modifier.size(18.dp))
            Text(title, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
            AnimatedContent(reading?.let { "${Format.number(it.value * multiplier, if (key == "sleep") 1 else 0)} $unit" } ?: "—",
                transitionSpec = { fadeIn(tween(240)).togetherWith(fadeOut(tween(120))) }, label = "healthValue") { text ->
                Text(text, fontSize = 15.sp, fontWeight = if (reading != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (reading != null) Brand.ink else Brand.secondary)
            }
        }
        Text(
            reading?.let { "${it.source} · ${Dates.dateTime(it.date.toEpochMilli())}" }
                ?: if (health.requested) "No shared reading" else "Connect to see your readings",
            fontSize = 11.sp, color = Brand.secondary,
        )
    }
}

package com.foursets.app.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.MealEntry
import com.foursets.app.data.PersonalStore
import com.foursets.app.data.Profile
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.SplitDay
import com.foursets.app.data.WorkoutEntry
import com.foursets.app.data.WorkoutStore
import com.foursets.app.ui.Brand
import com.foursets.app.ui.CircleIconButton
import com.foursets.app.ui.DateChip
import com.foursets.app.ui.Dates
import com.foursets.app.ui.GhostButton
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.JournalEmpty
import com.foursets.app.ui.MetricValue
import com.foursets.app.ui.Motion
import com.foursets.app.ui.SectionHeading
import com.foursets.app.ui.SectionPage
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private sealed interface JournalEvent {
    val id: String; val date: Long; val title: String; val detail: String
    data class Workout(val entry: WorkoutEntry) : JournalEvent {
        override val id get() = entry.id; override val date get() = entry.date
        override val title get() = entry.exerciseName; override val detail get() = entry.summary
    }
    data class Meal(val meal: MealEntry) : JournalEvent {
        override val id get() = meal.id; override val date get() = meal.date
        override val title get() = meal.name; override val detail get() = "${Math.round(meal.calories)} kcal · estimate"
    }
}

@Composable
fun TimelineScreen(workouts: WorkoutStore, personal: PersonalStore, profiles: ProfileStore) {
    var day by rememberSaveable { mutableStateOf(Dates.today()) }
    var showLog by remember { mutableStateOf(false) }
    var showPlanner by remember { mutableStateOf(false) }
    var entry by remember { mutableStateOf<WorkoutEntry?>(null) }
    var meal by remember { mutableStateOf<MealEntry?>(null) }
    // The current week, Monday to Sunday, so the split reads as a calendar.
    val dates = remember { Dates.today().with(DayOfWeek.MONDAY).let { start -> (0..6).map { start.plusDays(it.toLong()) } } }
    val profile = profiles.profile

    SectionPage {
        SectionHeading("Timeline", "One day at a time", "Small entries. A story of showing up.")
        Row(Modifier.fillMaxWidth().reveal(2), verticalAlignment = Alignment.CenterVertically) {
            DateChip(day, { day = it })
            Spacer(Modifier.weight(1f))
            CircleIconButton(Icons.Outlined.Add, "Log a workout today") { showLog = true }
        }
        Row(Modifier.fillMaxWidth().reveal(3), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            dates.forEach { date ->
                val isSelected = date == day
                val background by animateColorAsState(
                    if (isSelected) Brand.ink.copy(alpha = 0.13f) else Color.Transparent, tween(260), label = "dayPill",
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(background)
                        .pressable { day = date }.padding(vertical = 13.dp)
                        .semantics {
                            contentDescription = Dates.dayLong(date) + if (profile.completed) ", ${profile.split(date.dayOfWeek).summary}" else ""
                            selected = isSelected
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), fontSize = 11.sp, color = Brand.ink)
                    Text("${date.dayOfMonth}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                    if (profile.completed) {
                        val split = profile.split(date.dayOfWeek)
                        Text(split.short, fontSize = 9.sp, maxLines = 1, color = if (split == SplitDay.Rest) Brand.secondary else Brand.ink,
                            fontWeight = if (split == SplitDay.Rest) FontWeight.Normal else FontWeight.SemiBold)
                    }
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (workouts.on(date).isEmpty()) Color.Transparent else Brand.ink))
                }
            }
        }

        // The whole day's journal dissolves to the newly chosen day.
        AnimatedContent(day, transitionSpec = { Motion.fadeThrough() }, label = "timelineDay") { current ->
            DayJournal(current, workouts, personal, profile, onEntry = { entry = it }, onMeal = { meal = it })
        }

        Row(Modifier.fillMaxWidth().reveal(5), verticalAlignment = Alignment.CenterVertically) {
            SmallLabel("Make time for you")
            Spacer(Modifier.weight(1f))
            GhostButton("Plan") { showPlanner = true }
        }
        val next = personal.plans.firstOrNull { !it.completed && it.date >= System.currentTimeMillis() }
        AnimatedContent(next, transitionSpec = { Motion.fadeThrough() }, contentKey = { it?.id }, label = "nextPlan") { plan ->
            if (plan != null) {
                JournalCard(Modifier.pressable { showPlanner = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CalendarMonth, null, tint = Brand.ink, modifier = Modifier.size(18.dp))
                        Text(plan.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(Dates.dateTime(plan.date), fontSize = 15.sp, color = Brand.secondary)
                    Text(plan.muscles.joinToString(" · ") { it.title }, fontSize = 12.sp, color = Brand.secondary)
                }
            } else {
                JournalCard(Modifier.pressable { showPlanner = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.EditCalendar, null, tint = Brand.ink, modifier = Modifier.size(20.dp))
                        Text("Schedule your next workout", fontSize = 15.sp, color = Brand.ink)
                    }
                }
            }
        }
        StoreError(workouts.error ?: personal.error)
    }

    if (showLog) WorkoutJournalSheet(workouts) { showLog = false }
    if (showPlanner) PlannerSheet(personal, workouts, profiles) { showPlanner = false }
    entry?.let { WorkoutDetailSheet(it, workouts) { entry = null } }
    meal?.let { MealEditor(personal, existing = it, initialDate = it.localDate) { meal = null } }
}

@Composable
private fun DayJournal(
    day: LocalDate,
    workouts: WorkoutStore,
    personal: PersonalStore,
    profile: Profile,
    onEntry: (WorkoutEntry) -> Unit,
    onMeal: (MealEntry) -> Unit,
) {
    val dayWorkouts = workouts.on(day)
    val dayMeals = personal.meals.filter { it.localDate == day }
    val events = (dayWorkouts.map { JournalEvent.Workout(it) } + dayMeals.map { JournalEvent.Meal(it) }).sortedByDescending { it.date }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (profile.completed) {
            val split = profile.split(day.dayOfWeek)
            JournalCard(Modifier.reveal(3)) {
                Text("PLANNED · " + day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase(), style = Brand.eyebrow, color = Brand.secondary)
                Spacer(Modifier.size(8.dp))
                Text(if (split == SplitDay.Rest) "Rest day" else "${split.title} day", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                Spacer(Modifier.size(4.dp))
                Text(split.muscles, fontSize = 13.sp, color = Brand.secondary)
            }
        }
        JournalCard(Modifier.reveal(3)) {
            Row {
                MetricValue("${dayWorkouts.sumOf { it.sets }}", "sets logged", Modifier.weight(1f))
                MetricValue("${dayMeals.size}", "meals saved", Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().reveal(4), verticalAlignment = Alignment.CenterVertically) {
            SmallLabel("Your journal")
            Spacer(Modifier.weight(1f))
            Text(Dates.monthDay(day), fontSize = 12.sp, color = Brand.secondary)
        }
        if (events.isEmpty()) {
            JournalEmpty(Icons.Outlined.AutoStories, "A fresh page.",
                "Your workouts and meals will appear here. Use + to log a workout for today, or add a meal in Nutrition.",
                Modifier.reveal(4))
        }
        events.forEachIndexed { index, event ->
            JournalCard(Modifier.reveal(4 + index).pressable {
                when (event) { is JournalEvent.Workout -> onEntry(event.entry); is JournalEvent.Meal -> onMeal(event.meal) }
            }) {
                Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Icon(
                        if (event is JournalEvent.Workout) Icons.Outlined.FitnessCenter else Icons.Outlined.Restaurant,
                        null, tint = Brand.ink, modifier = Modifier.width(28.dp).padding(top = 3.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(event.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                        Text(event.detail, fontSize = 12.sp, color = Brand.secondary)
                        Text(Dates.time(event.date), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Brand.secondary)
                    }
                    Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, null, tint = Brand.ink, modifier = Modifier.size(12.dp).padding(top = 2.dp))
                }
            }
        }
    }
}

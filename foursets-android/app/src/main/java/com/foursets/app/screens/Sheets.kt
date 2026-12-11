package com.foursets.app.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Exercise
import com.foursets.app.data.MuscleRegion
import com.foursets.app.data.PersonalStore
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.PlannedWorkout
import com.foursets.app.data.Preferences
import com.foursets.app.data.WorkoutEntry
import com.foursets.app.data.WorkoutStore
import com.foursets.app.home.ExercisePicker
import com.foursets.app.ui.ProfileAvatar
import com.foursets.app.ui.AppAppearance
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandSheet
import com.foursets.app.ui.BrandTextField
import com.foursets.app.ui.DateTimeRow
import com.foursets.app.ui.Dates
import com.foursets.app.ui.GhostButton
import com.foursets.app.ui.Hairline
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.MonoCaption
import com.foursets.app.ui.Motion.fadeSlide
import com.foursets.app.ui.PrimaryButton
import com.foursets.app.ui.SegmentedControl
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal

private val Danger = Color(0xFFFF5A4E)

@Composable
private fun SheetScroll(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

// ---------- Workout log ----------

@Composable
fun WorkoutJournalSheet(store: WorkoutStore, onDismiss: () -> Unit) {
    var muscle by remember { mutableStateOf<MuscleRegion?>(null) }
    var menu by remember { mutableStateOf(false) }
    BrandSheet("Workout log", onDismiss) {
        AnimatedContent(muscle, transitionSpec = { fadeSlide(forward = targetState != null) }, label = "journalStep") { chosen ->
            if (chosen != null) {
                ExercisePicker(chosen, store, onClose = { muscle = null }, modifier = Modifier.heightIn(min = 420.dp))
            } else {
                SheetScroll {
                    Text("Every set counts.", style = Brand.headline(30.sp), color = Brand.ink, modifier = Modifier.reveal(0))
                    Text("Your workout log is saved on this device.", fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(1))
                    Box(Modifier.reveal(2)) {
                        PrimaryButton("Add an exercise", icon = Icons.Outlined.Add) { menu = true }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            MuscleRegion.entries.forEach { item ->
                                DropdownMenuItem({ Text(item.title) }, onClick = { menu = false; muscle = item })
                            }
                        }
                    }
                    Text("TODAY", style = MonoCaption, color = Brand.ink, modifier = Modifier.reveal(3))
                    val today = store.on(Dates.today())
                    if (today.isEmpty()) {
                        Text("Start with a muscle on your body, or add an exercise here.", fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(3))
                    }
                    today.forEachIndexed { index, entry -> EntryRow(entry, store, Modifier.reveal(3 + index)) }
                    val older = store.entries.filter { it.localDate != Dates.today() }.sortedByDescending { it.date }
                    if (older.isNotEmpty()) {
                        Text("EARLIER", style = MonoCaption, color = Brand.ink, modifier = Modifier.reveal(4))
                        older.forEachIndexed { index, entry -> EntryRow(entry, store, Modifier.reveal(4 + index)) }
                    }
                    StoreError(store.error)
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: WorkoutEntry, store: WorkoutStore, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(entry.exerciseName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
            Text(entry.summary, fontSize = 12.sp, color = Brand.secondary)
            Text("${entry.muscle.title} · ${Dates.dateTime(entry.date)}", fontSize = 11.sp, color = Brand.secondary)
        }
        Icon(Icons.Outlined.RemoveCircleOutline, "Remove ${entry.exerciseName}", tint = Brand.ink,
            modifier = Modifier.size(44.dp).padding(10.dp).pressable { store.remove(entry) })
    }
}

@Composable
fun WorkoutDetailSheet(entry: WorkoutEntry, store: WorkoutStore, onDismiss: () -> Unit) {
    var deleting by remember { mutableStateOf(false) }
    BrandSheet("Workout detail", onDismiss) { close ->
        SheetScroll {
            Text(entry.exerciseName, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Brand.ink, modifier = Modifier.reveal(0))
            JournalCard(Modifier.reveal(1)) {
                Labeled("Logged", Dates.dateTime(entry.date)); Hairline(0.08f)
                Labeled("Muscle", entry.muscle.title); Hairline(0.08f)
                Labeled("Work", entry.summary)
            }
            GhostButton("Delete entry", Modifier.reveal(2), icon = Icons.Outlined.DeleteOutline, color = Danger) { deleting = true }
            StoreError(store.error)
        }
        if (deleting) {
            AlertDialog(
                onDismissRequest = { deleting = false },
                title = { Text("Delete this workout entry?") },
                confirmButton = { TextButton({ deleting = false; if (store.remove(entry)) close() }) { Text("Delete entry", color = Danger) } },
                dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun Labeled(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, color = Brand.ink)
    }
}

// ---------- Planner ----------

@Composable
fun PlannerSheet(store: PersonalStore, workouts: WorkoutStore, profiles: ProfileStore, onDismiss: () -> Unit) {
    var editingSplit by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PlannedWorkout?>(null) }
    var adding by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PlannedWorkout?>(null) }
    BrandSheet("Your plan", onDismiss) {
        SheetScroll {
            Text("Give your next session a place in your day.", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink, modifier = Modifier.reveal(0))
            if (profiles.profile.completed) WeeklySplitCard(profiles.profile, Modifier.reveal(1)) { editingSplit = true }
            GhostButton("Schedule a workout", Modifier.reveal(1), icon = Icons.Outlined.Add) { adding = true }
            if (store.plans.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 24.dp).reveal(2), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, null, tint = Brand.secondary, modifier = Modifier.size(36.dp))
                    Text("Room to move", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                    Text("Pick a day, choose your muscles, and set an intention.", fontSize = 13.sp, color = Brand.secondary)
                }
            }
            store.plans.forEachIndexed { index, plan ->
                JournalCard(Modifier.reveal(2 + index)) {
                    Column(Modifier.fillMaxWidth().pressable { editing = plan }, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink, modifier = Modifier.weight(1f))
                            AnimatedVisibility(plan.completed, enter = fadeIn(), exit = fadeOut()) {
                                Icon(Icons.Outlined.CheckCircle, "Completed", tint = Brand.ink, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(Dates.dateTime(plan.date), fontSize = 15.sp, color = Brand.ink)
                        Text(plan.muscles.joinToString(" · ") { it.title }, fontSize = 12.sp, color = Brand.secondary)
                        if (plan.notes.isNotBlank()) Text(plan.notes, fontSize = 12.sp, color = Brand.secondary)
                        if (!plan.completed && plan.date < System.currentTimeMillis()) Text("Past planned time", fontSize = 12.sp, color = Brand.secondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Hairline(0.08f)
                    if (!plan.completed) {
                        GhostButton("Log completed exercises", icon = Icons.Outlined.FitnessCenter) { showLog = true }
                        GhostButton("Mark session complete", icon = Icons.Outlined.Check) { store.save(plan.copy(completed = true)) }
                    } else {
                        GhostButton("Mark as planned", icon = Icons.AutoMirrored.Outlined.Undo) { store.save(plan.copy(completed = false)) }
                    }
                    GhostButton("Delete", icon = Icons.Outlined.DeleteOutline, color = Danger) { deleting = plan }
                }
            }
            Text("Plans stay in FourSets. Completing a plan doesn’t add sets to your log. Reminders aren’t enabled yet.",
                fontSize = 12.sp, color = Brand.secondary)
            StoreError(store.error)
        }
    }
    if (adding) PlanEditor(store, null) { adding = false }
    if (editingSplit) SplitEditor(profiles) { editingSplit = false }
    editing?.let { PlanEditor(store, it) { editing = null } }
    if (showLog) WorkoutJournalSheet(workouts) { showLog = false }
    deleting?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this plan?") },
            confirmButton = { TextButton({ store.removePlan(plan.id); deleting = null }) { Text("Delete plan", color = Danger) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PlanEditor(store: PersonalStore, existing: PlannedWorkout?, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var date by remember { mutableLongStateOf(existing?.date ?: (System.currentTimeMillis() + 3_600_000)) }
    var muscles by remember { mutableStateOf(existing?.muscles?.toSet() ?: emptySet()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    val valid = title.isNotBlank() && muscles.isNotEmpty()
    BrandSheet(
        if (existing == null) "New workout" else "Edit workout", onDismiss,
        confirmLabel = "Save", confirmEnabled = valid, cancelLabel = "Cancel",
        onConfirm = {
            val plan = PlannedWorkout(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(), title = title.trim(), date = date,
                muscles = MuscleRegion.entries.filter { it in muscles }, notes = notes, completed = existing?.completed ?: false,
            )
            if (store.save(plan)) onDismiss()
        },
    ) {
        SheetScroll {
            SmallLabel("Session", Modifier.reveal(0))
            BrandTextField(title, { title = it }, "e.g. Upper body", Modifier.reveal(0))
            Box(Modifier.reveal(1)) { DateTimeRow("When", date, { date = it }, allowFuture = true) }
            BrandTextField(notes, { notes = it }, "Your intention or exercise list", Modifier.reveal(1), singleLine = false, minLines = 3)
            SmallLabel("Muscles", Modifier.reveal(2))
            Column(Modifier.reveal(2)) {
                MuscleRegion.entries.forEach { muscle ->
                    val on = muscle in muscles
                    val tint by animateColorAsState(if (on) Brand.ink else Brand.secondary, tween(200), label = "muscleCheck")
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            .pressable { muscles = if (on) muscles - muscle else muscles + muscle }
                            .semantics { selected = on },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(muscle.title, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
                        AnimatedContent(on, label = "check", transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(tween(220), 0.6f)) togetherWith fadeOut(tween(100))
                        }) { checked ->
                            Icon(if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = tint)
                        }
                    }
                    Hairline(0.06f)
                }
            }
            StoreError(store.error)
        }
    }
}

// ---------- Learn ----------

private sealed interface LearnPage {
    data object Index : LearnPage
    data class Guide(val title: String, val icon: ImageVector, val text: String) : LearnPage
    data class Detail(val exercise: Exercise) : LearnPage
}

private val guides = listOf(
    LearnPage.Guide("Log what you did", Icons.Outlined.EditNote,
        "Tap the muscle you trained on Home, choose an exercise, and enter sets and reps. Timed exercises use seconds instead. Weight is optional; leave it blank for unweighted movements."),
    LearnPage.Guide("Read your progress", Icons.Outlined.BarChart,
        "Dashboard counts sets and training days from your saved entries. Recorded volume is sets × reps × kilograms for exercises with a weight. Compare the same exercise over time; different exercises aren’t interchangeable."),
    LearnPage.Guide("Understand the body map", Icons.Outlined.Accessibility,
        "The activity map shows sets logged against each selected muscle over the last 7 days. It doesn’t measure fatigue, recovery, muscle growth or readiness. A muscle with no recorded sets may still have worked during a compound exercise."),
)

@Composable
fun LearnSheet(workouts: WorkoutStore, onDismiss: () -> Unit) {
    var page by remember { mutableStateOf<LearnPage>(LearnPage.Index) }
    var query by remember { mutableStateOf("") }
    var logging by remember { mutableStateOf<Exercise?>(null) }
    BrandSheet("Learn", onDismiss) {
        AnimatedContent(page, transitionSpec = { fadeSlide(forward = targetState != LearnPage.Index) }, label = "learnPage") { current ->
            when (current) {
                LearnPage.Index -> SheetScroll {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.surface).padding(horizontal = 12.dp).reveal(0),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = Brand.secondary, modifier = Modifier.size(18.dp))
                        BrandTextField(query, { query = it }, "Exercise, equipment or muscle", Modifier.weight(1f))
                    }
                    AnimatedVisibility(query.isBlank(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SmallLabel("Get to know your journal", Modifier.reveal(1))
                            guides.forEachIndexed { index, guide ->
                                LinkRow(guide.title, null, guide.icon, Modifier.reveal(1 + index)) { page = guide }
                            }
                        }
                    }
                    val exercises = Exercise.library(query)
                    SmallLabel("Exercise library · ${exercises.size}", Modifier.reveal(2))
                    if (exercises.isEmpty()) Text("No results for “$query”.", fontSize = 15.sp, color = Brand.secondary)
                    Column {
                        exercises.forEachIndexed { index, exercise ->
                            LinkRow(exercise.name, exercise.equipment, null, Modifier.reveal(2 + index / 3)) { page = LearnPage.Detail(exercise) }
                        }
                    }
                }
                is LearnPage.Guide -> SheetScroll {
                    BackRow { page = LearnPage.Index }
                    Icon(current.icon, null, tint = Brand.ink, modifier = Modifier.size(42.dp).reveal(0))
                    Text(current.title, style = Brand.headline(32.sp), color = Brand.ink, modifier = Modifier.reveal(1))
                    Text(current.text, fontSize = 17.sp, lineHeight = 25.sp, color = Brand.secondary, modifier = Modifier.reveal(2))
                }
                is LearnPage.Detail -> SheetScroll {
                    val exercise = current.exercise
                    BackRow { page = LearnPage.Index }
                    Icon(Icons.Outlined.FitnessCenter, null, tint = Brand.ink, modifier = Modifier.size(44.dp).reveal(0))
                    Text(exercise.name, style = Brand.headline(30.sp), color = Brand.ink, modifier = Modifier.reveal(1))
                    Row(Modifier.reveal(2)) {
                        Text("Equipment", fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
                        Text(exercise.equipment, fontSize = 15.sp, color = Brand.secondary)
                    }
                    Text(exercise.muscles.joinToString(" · ") { it.title }, fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(2))
                    Text(
                        if (exercise.timed) "Track sets and time held. Add weight only if you used it."
                        else "Track your sets, reps and optional weight. Keep the same units when comparing entries.",
                        fontSize = 15.sp, color = Brand.ink, modifier = Modifier.reveal(3),
                    )
                    PrimaryButton("Log this movement", Modifier.reveal(4), icon = Icons.Outlined.Add) { logging = exercise }
                }
            }
        }
    }
    logging?.let { exercise ->
        BrandSheet(exercise.name, onDismiss = { logging = null }) { close ->
            ExercisePicker(exercise.muscles.first(), workouts, onClose = close, initialExercise = exercise, modifier = Modifier.heightIn(min = 460.dp))
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    Row(Modifier.heightIn(min = 40.dp).pressable(label = "Back", onClick = onBack), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = Brand.ink, modifier = Modifier.size(20.dp))
        Text("Learn", fontSize = 15.sp, color = Brand.ink)
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String?, icon: ImageVector?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).pressable(label = title, onClick = onClick).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) Icon(icon, null, tint = Brand.ink, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontSize = 15.sp, color = Brand.ink)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = Brand.secondary)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, null, tint = Brand.secondary, modifier = Modifier.size(12.dp))
        }
        Hairline(0.06f)
    }
}

// ---------- Account ----------

@Composable
fun AccountSheet(preferences: Preferences, profiles: ProfileStore, onDismiss: () -> Unit, onReplay: () -> Unit) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    val profile = profiles.profile
    var credits by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (credits) 180f else 0f, tween(300), label = "creditsChevron")
    BrandSheet("Account", onDismiss) { close ->
        SheetScroll {
            ProfileAvatar(profile.avatar, 72.dp, Modifier.reveal(0).semantics { contentDescription = "Profile picture" }, placeholderSize = 60.dp)
            Text("Your space.", style = Brand.headline(34.sp), color = Brand.ink, modifier = Modifier.reveal(1))
            Text(
                profile.account?.let { "Signed up with ${it.methodTitle} · ${it.email}" } ?: "You’re exploring as a guest.",
                fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(2),
            )
            Column(Modifier.reveal(3), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your name", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Brand.ink)
                BrandTextField(preferences.preferredName, preferences::updatePreferredName, "Preferred name")
                Text("Your profile is saved on this device.", fontSize = 13.sp, color = Brand.secondary)
            }
            if (profile.completed) ProfileSummary(profile, order = 4) { editing = true }
            SegmentedControl(
                listOf(AppAppearance.System to "Device", AppAppearance.Light to "Light", AppAppearance.Dark to "Dark"),
                preferences.appearance, preferences::updateAppearance, Modifier.reveal(4),
            )
            GhostButton("Replay introduction", Modifier.reveal(5), icon = Icons.Outlined.Replay) {
                close(); onReplay()
            }
            Column(Modifier.reveal(6)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).pressable { credits = !credits }, verticalAlignment = Alignment.CenterVertically) {
                    Text("Model credits", fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.ExpandMore, null, tint = Brand.ink, modifier = Modifier.graphicsLayer { rotationZ = rotation })
                }
                AnimatedVisibility(credits, enter = fadeIn(tween(260)) + expandVertically(), exit = fadeOut(tween(140)) + shrinkVertically()) {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("“Muscular male posed” by codenamexero.", fontSize = 13.sp, color = Brand.ink)
                        Text("Adapted for FourSets: optimized geometry, framing and materials.", fontSize = 13.sp, color = Brand.secondary)
                        Text("Original model", fontSize = 13.sp, color = Brand.ink, modifier = Modifier.pressable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sketchfab.com/3d-models/muscular-male-posed-130857abee1447b8b5f4ecb417fbf23f")))
                        })
                        Text("Creative Commons Attribution 4.0", fontSize = 13.sp, color = Brand.ink, modifier = Modifier.pressable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by/4.0/")))
                        })
                    }
                }
            }
        }
    }
    if (editing) ProfileEditor(preferences, profiles) { editing = false }
}


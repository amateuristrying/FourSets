package com.foursets.app.onboarding

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.SetMeal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.AccountInfo
import com.foursets.app.data.Body
import com.foursets.app.data.Diet
import com.foursets.app.data.MuscleGroup
import com.foursets.app.data.Profile
import com.foursets.app.data.Sex
import com.foursets.app.data.SplitDay
import com.foursets.app.data.SplitPreset
import com.foursets.app.ui.AnimatedNumber
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandTextField
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.Motion
import com.foursets.app.ui.pressable
import com.foursets.app.ui.stepItem
import java.time.DayOfWeek
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Everything typed during setup, held until the last step saves it in one go. */
class SetupDraft(profile: Profile, name: String) {
    var account by mutableStateOf(profile.account)
    var email by mutableStateOf(profile.account?.takeIf { it.method == AccountInfo.EMAIL }?.email.orEmpty())
    var name by mutableStateOf(name)
    var age by mutableStateOf(profile.age?.toString().orEmpty())
    var sex by mutableStateOf(profile.sex)
    var avatar by mutableStateOf(profile.avatar)
    private val savedHeight = profile.heightCm
    private val savedFeetAndInches = savedHeight?.let(Body::feetAndInches)
    var feet by mutableStateOf(savedFeetAndInches?.first?.toString().orEmpty())
    var inches by mutableStateOf(savedFeetAndInches?.second?.toString().orEmpty())
    var weight by mutableStateOf(profile.weightKg?.let(::format).orEmpty())
    var diet by mutableStateOf(profile.diet)
    var ratings by mutableStateOf(MuscleGroup.entries.associateWith { profile.rating(it) })
    var schedule by mutableStateOf(profile.schedule)

    /** Inches typed as 12 or more, which should go into the feet instead. */
    val inchesInvalid: Boolean get() = (inches.toIntOrNull() ?: 0) > 11

    /** Height in centimetres. Blank inches count as 0. An unchanged height keeps its exact saved value. */
    val heightCm: Double? get() {
        val ft = feet.toIntOrNull() ?: return null
        val inch = if (inches.isBlank()) 0 else inches.toIntOrNull() ?: return null
        if (inch > 11) return null
        if (savedHeight != null && savedFeetAndInches == (ft to inch)) return savedHeight
        return Body.cm(ft, inch)
    }

    val bmi: Double? get() = Body.bmi(heightCm, Body.parse(weight))
    val emailValid: Boolean get() = EMAIL.matches(email.trim())
    val ageValue: Int? get() = age.toIntOrNull()?.takeIf { it in Body.ageRange }
    val bodyValid: Boolean get() = name.isNotBlank() && ageValue != null && sex != null && bmi != null

    fun toProfile(base: Profile) = base.copy(
        account = account, age = ageValue, sex = sex, avatar = avatar, heightCm = heightCm, weightKg = Body.parse(weight), diet = diet,
        ratings = ratings, schedule = schedule, completed = true,
    )

    companion object {
        private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")
        private fun format(value: Double) = if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(Locale.US, value)
    }
}

// ---------- Steps ----------

@Composable
fun AccountStep(onGoogle: (String) -> Unit, onEmail: () -> Unit) {
    var notice by remember { mutableStateOf<String?>(null) }
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (result.resultCode == Activity.RESULT_OK && !email.isNullOrBlank()) onGoogle(email)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 12.dp)) {
        GearIllustration(Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp).stepItem(0))
        Spacer(Modifier.height(26.dp))
        Text(
            "Train with\nintention.", style = Brand.headline(44.sp), color = Brand.ink,
            modifier = Modifier.stepItem(1).semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Create your account to keep your profile, your split and every set in one place.",
            style = Brand.body(15.sp), color = Brand.secondary, modifier = Modifier.stepItem(2),
        )
        Spacer(Modifier.height(24.dp))
        AuthButton("Continue with Google", filled = false, modifier = Modifier.stepItem(3), icon = { GoogleMark(Modifier.size(20.dp)) }) {
            notice = null
            val intent = AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)
            runCatching { chooser.launch(intent) }.onFailure { notice = "Google accounts aren’t available on this device. Sign up with email instead." }
        }
        Spacer(Modifier.height(10.dp))
        AuthButton("Sign up with email", filled = true, modifier = Modifier.stepItem(4),
            icon = { Icon(Icons.Outlined.MailOutline, null, tint = Brand.onInk, modifier = Modifier.size(20.dp)) }, onClick = onEmail)
        AnimatedVisibility(notice != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Text(notice.orEmpty(), fontSize = 13.sp, color = Brand.secondary, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
fun EmailStep(draft: SetupDraft) {
    StepScroll {
        StepTitle("What’s your\nemail?", "We’ll use it for your FourSets account.", 0)
        Column(Modifier.stepItem(2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Email")
            BrandTextField(draft.email, { draft.email = it.trim() }, "you@example.com", keyboardType = KeyboardType.Email)
            val showError = draft.email.length > 3 && !draft.emailValid
            AnimatedVisibility(showError, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Text("Check the address, it looks incomplete.", fontSize = 13.sp, color = Brand.secondary)
            }
        }
    }
}

@Composable
fun BodyStep(draft: SetupDraft) {
    StepScroll {
        StepTitle("About you.", "Your name, age, sex, height and weight shape your plan. They stay on this device.", 0)
        BodyFields(draft, order = 2)
    }
}

@Composable
fun DetailsStep(draft: SetupDraft) {
    StepScroll {
        StepTitle("How you eat\nand train.", "Two quick things, then your week.", 0)
        DietPicker(draft.diet, { draft.diet = it }, order = 2)
        MuscleRatings(draft.ratings, { group, value -> draft.ratings = draft.ratings + (group to value) }, order = 3)
    }
}

@Composable
fun ScheduleStep(draft: SetupDraft) {
    StepScroll {
        StepTitle("Your week.", "Pick a split, then tap any day to change it. Sunday is for rest.", 0)
        WeekSchedule(draft.schedule, { draft.schedule = it }, order = 2)
    }
}

// ---------- Reusable sections (setup and the Account sheet) ----------

@Composable
fun BodyFields(draft: SetupDraft, order: Int) {
    Column(Modifier.stepItem(order), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel("Name")
        BrandTextField(draft.name, { draft.name = it.take(40) }, "What should we call you?")
    }
    Row(Modifier.stepItem(order + 1), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Age")
            BrandTextField(draft.age, { draft.age = it.filter(Char::isDigit).take(3) }, "25",
                keyboardType = KeyboardType.Number, suffix = "yrs")
        }
        Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Sex")
            SexPicker(draft.sex) { draft.sex = it }
        }
    }
    val ageTyped = draft.age.length >= 2 && draft.ageValue == null
    AnimatedVisibility(ageTyped, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Text("Age needs to be between ${Body.ageRange.first} and ${Body.ageRange.last}.", fontSize = 13.sp, color = Brand.secondary)
    }
    Row(Modifier.stepItem(order + 2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Height")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrandTextField(draft.feet, { draft.feet = it.filter(Char::isDigit).take(1) }, "5",
                    Modifier.weight(1f), keyboardType = KeyboardType.Number, suffix = "ft")
                BrandTextField(draft.inches, { draft.inches = it.filter(Char::isDigit).take(2) }, "9",
                    Modifier.weight(1f), keyboardType = KeyboardType.Number, suffix = "in")
            }
        }
        Column(Modifier.weight(0.6f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel("Weight")
            BrandTextField(draft.weight, { draft.weight = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) }, "70",
                keyboardType = KeyboardType.Decimal, suffix = "kg")
        }
    }
    AnimatedVisibility(draft.inchesInvalid, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Text("Inches go from 0 to 11.", fontSize = 13.sp, color = Brand.secondary)
    }
    val bmi = draft.bmi
    Box(Modifier.stepItem(order + 3)) {
        AnimatedVisibility(bmi != null, enter = fadeIn(tween(420, 80)) + expandVertically(tween(420, easing = Motion.Emphasized)),
            exit = fadeOut(tween(160)) + shrinkVertically(tween(300))) {
            BmiCard(bmi ?: 0.0)
        }
    }
}

/** Two pills the same height as the text fields beside them. */
@Composable
private fun SexPicker(sex: Sex?, onChange: (Sex) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(Brand.surface).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Sex.entries.forEach { option ->
            val chosen = option == sex
            val background by animateColorAsState(if (chosen) Brand.ink else Color.Transparent, tween(240), label = "sex")
            val content by animateColorAsState(if (chosen) Brand.onInk else Brand.ink, tween(240), label = "sexText")
            Box(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(11.dp)).background(background)
                    .pressable(role = Role.RadioButton, label = option.title) {
                        if (!chosen) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onChange(option)
                    }
                    .semantics { selected = chosen; contentDescription = option.title },
                contentAlignment = Alignment.Center,
            ) { Text(option.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = content) }
        }
    }
}

@Composable
fun BmiCard(bmi: Double) {
    val category = Body.category(bmi)
    val position by animateFloatAsState(((bmi - 15.0) / 25.0).toFloat().coerceIn(0f, 1f), tween(520, easing = Motion.Emphasized), label = "bmiMarker")
    JournalCard(Modifier.semantics(mergeDescendants = true) { contentDescription = "BMI %.1f, %s".format(Locale.US, bmi, category.title) }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("BMI", style = Brand.eyebrow, color = Brand.secondary)
                AnimatedNumber("%.1f".format(Locale.US, bmi), Brand.headline(40.sp))
            }
            AnimatedNumber(category.title, TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(bottom = 6.dp))
        }
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp)) {
            val bands = listOf(3.5f to 0.16f, 6.5f to 0.85f, 5f to 0.38f, 10f to 0.22f)
            Row(Modifier.fillMaxWidth().height(6.dp).align(Alignment.Center).clip(RoundedCornerShape(3.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                bands.forEach { (weight, alpha) -> Box(Modifier.weight(weight).fillMaxSize().background(Brand.ink.copy(alpha = alpha))) }
            }
            Box(
                Modifier.offset(x = maxWidth * position - 9.dp).size(18.dp).clip(CircleShape)
                    .background(Brand.background).border(3.dp, Brand.ink, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            listOf("15", "18.5", "25", "30", "40").forEachIndexed { index, label ->
                if (index > 0) Spacer(Modifier.weight(listOf(3.5f, 6.5f, 5f, 10f)[index - 1]))
                Text(label, fontSize = 10.sp, color = Brand.secondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("BMI is a rough guide. It doesn’t tell muscle from fat.", fontSize = 12.sp, color = Brand.secondary)
    }
}

@Composable
fun DietPicker(diet: Diet?, onChange: (Diet?) -> Unit, order: Int) {
    Column(Modifier.stepItem(order), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FieldLabel("Your diet")
        Text("Eat both? Select both.", fontSize = 13.sp, color = Brand.secondary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Diet.options.forEach { option ->
                val chosen = diet?.includes(option) == true
                val background by animateColorAsState(if (chosen) Brand.ink else Brand.surface, tween(260), label = "diet")
                val content by animateColorAsState(if (chosen) Brand.onInk else Brand.ink, tween(260), label = "dietText")
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(background)
                        .pressable(role = Role.Checkbox, label = option.title) { onChange(Diet.toggle(diet, option)) }
                        .semantics { selected = chosen }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(if (option == Diet.Vegetarian) Icons.Outlined.Eco else Icons.Outlined.SetMeal, null, tint = content, modifier = Modifier.size(24.dp))
                    Text(option.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = content)
                }
            }
        }
    }
}

@Composable
fun MuscleRatings(ratings: Map<MuscleGroup, Int>, onChange: (MuscleGroup, Int) -> Unit, order: Int) {
    Column(Modifier.stepItem(order), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel("Rate your muscle mass")
        Text("1 is barely there, 10 is fully built. Be honest, it decides what we focus on first.",
            fontSize = 13.sp, color = Brand.secondary)
    }
    MuscleGroup.entries.forEachIndexed { index, group ->
        RatingRow(group.title, ratings[group] ?: Profile.DEFAULT_RATING, { onChange(group, it) }, Modifier.stepItem(order + 1 + index / 2))
    }
}

@Composable
private fun RatingRow(title: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
            AnimatedNumber("$value", TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
            Text(" / 10", fontSize = 13.sp, color = Brand.secondary)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(30.dp)
                .semantics {
                    contentDescription = "$title muscle mass"
                    stateDescription = "$value out of 10"
                    progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 1f..10f, steps = 8)
                    setProgress { target -> change(target.roundToInt().coerceIn(1, 10)); true }
                }
                .pointerInput(Unit) {
                    fun pick(x: Float) {
                        val next = ((x / size.width) * 10f).toInt().coerceIn(0, 9) + 1
                        if (next != current) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); change(next) }
                    }
                    detectTapGestures { pick(it.x) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change2, _ ->
                        change2.consume()
                        val next = ((change2.position.x / size.width) * 10f).toInt().coerceIn(0, 9) + 1
                        if (next != current) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); change(next) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..10) {
                    val color by animateColorAsState(if (i <= value) Brand.ink else Brand.inactive.copy(alpha = 0.55f), tween(200, delayMillis = 0), label = "seg")
                    Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(5.dp)).background(color))
                }
            }
        }
    }
}

@Composable
fun WeekSchedule(schedule: List<SplitDay>, onChange: (List<SplitDay>) -> Unit, order: Int) {
    val active = SplitPreset.matching(schedule)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).stepItem(order),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SplitPreset.entries.forEach { preset ->
            Chip(preset.title, preset == active) { onChange(preset.days) }
        }
        Chip("Custom", active == null) {}
    }
    Column(Modifier.stepItem(order + 1)) {
        DayOfWeek.entries.take(6).forEachIndexed { index, day ->
            DayRow(day, schedule.getOrElse(index) { SplitDay.Rest }) { picked ->
                onChange(schedule.toMutableList().also { it[index] = picked })
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(DayOfWeek.SUNDAY.getDisplayName(DayStyle.SHORT, Locale.getDefault()).uppercase(), style = Brand.eyebrow, color = Brand.secondary, modifier = Modifier.width(52.dp))
            Text("Rest", fontSize = 16.sp, color = Brand.secondary)
        }
    }
}

@Composable
private fun DayRow(day: DayOfWeek, split: SplitDay, onPick: (SplitDay) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).pressable(label = "Change ${day.getDisplayName(DayStyle.FULL, Locale.getDefault())}") { open = true }
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(day.getDisplayName(DayStyle.SHORT, Locale.getDefault()).uppercase(), style = Brand.eyebrow, color = Brand.secondary, modifier = Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                AnimatedNumber(split.title, TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                AnimatedNumber(split.muscles, TextStyle(fontSize = 12.sp), color = Brand.secondary)
            }
            Icon(Icons.Outlined.ExpandMore, null, tint = Brand.secondary, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(open, { open = false }, containerColor = Brand.background) {
            SplitDay.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(option.title, fontSize = 15.sp, fontWeight = if (option == split) FontWeight.Bold else FontWeight.Normal, color = Brand.ink)
                            Text(option.muscles, fontSize = 12.sp, color = Brand.secondary)
                        }
                    },
                    onClick = { open = false; if (option != split) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick(option) } },
                )
            }
        }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(0.5.dp).background(Brand.ink.copy(alpha = 0.1f)))
    }
}

@Composable
private fun Chip(title: String, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) Brand.ink else Brand.surface, tween(260), label = "chip")
    val content by animateColorAsState(if (selected) Brand.onInk else Brand.ink, tween(260), label = "chipText")
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp)).background(background)
            .pressable(role = Role.RadioButton, onClick = onClick).semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = content) }
}

// ---------- Small pieces ----------

@Composable
private fun StepScroll(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) { content() }
}

@Composable
private fun StepTitle(title: String, detail: String, order: Int) {
    Text(title, style = Brand.headline(42.sp), color = Brand.ink, modifier = Modifier.stepItem(order).semantics { heading() })
    Text(detail, style = Brand.body(15.sp), color = Brand.secondary, modifier = Modifier.stepItem(order + 1))
}

@Composable
private fun FieldLabel(text: String) = Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Brand.ink)

@Composable
private fun AuthButton(text: String, filled: Boolean, modifier: Modifier, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(16.dp))
            .background(if (filled) Brand.ink else Brand.background)
            .border(1.dp, Brand.ink.copy(alpha = if (filled) 0f else 0.22f), RoundedCornerShape(16.dp))
            .pressable(label = text, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (filled) Brand.onInk else Brand.ink)
    }
}

/** The four-colour G drawn natively for the Google button. */
@Composable
private fun GoogleMark(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.2f
        val inset = stroke / 2
        val arc = Size(size.width - stroke, size.height - stroke)
        val origin = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), 200f, 115f, false, origin, arc, style = Stroke(stroke))
        drawArc(Color(0xFFFBBC05), 140f, 62f, false, origin, arc, style = Stroke(stroke))
        drawArc(Color(0xFF34A853), 40f, 102f, false, origin, arc, style = Stroke(stroke))
        drawArc(Color(0xFF4285F4), -10f, 52f, false, origin, arc, style = Stroke(stroke))
        drawLine(Color(0xFF4285F4), Offset(size.width / 2, size.height / 2), Offset(size.width - inset * 0.4f, size.height / 2), stroke, StrokeCap.Butt)
    }
}

/** Three segments for body, details and schedule. */
@Composable
fun SetupProgress(step: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.widthIn(max = 160.dp).semantics { contentDescription = "Setup progress"; stateDescription = "Step ${step + 1} of 3" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (i in 0 until 3) {
            val fill by animateFloatAsState(if (i <= step) 1f else 0f, tween(480, easing = Motion.Emphasized), label = "progress")
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Brand.inactive.copy(alpha = 0.6f))) {
                Box(Modifier.fillMaxWidth(fill).height(4.dp).background(Brand.ink))
            }
        }
    }
}

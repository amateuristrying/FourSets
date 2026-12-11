package com.foursets.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Body
import com.foursets.app.data.MuscleGroup
import com.foursets.app.data.Preferences
import com.foursets.app.data.Profile
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.SplitDay
import com.foursets.app.onboarding.BodyFields
import com.foursets.app.onboarding.DietPicker
import com.foursets.app.onboarding.MuscleRatings
import com.foursets.app.onboarding.SetupDraft
import com.foursets.app.onboarding.WeekSchedule
import com.foursets.app.ui.AvatarPicker
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandSheet
import com.foursets.app.ui.GhostButton
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.reveal
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Everything from setup, shown in the Account sheet. */
@Composable
fun ProfileSummary(profile: Profile, order: Int, onEdit: () -> Unit) {
    val bmi = profile.bmi
    JournalCard(Modifier.reveal(order)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmallLabel("Body", Modifier.weight(1f))
            GhostButton("Edit", icon = Icons.Outlined.Edit, onClick = onEdit)
        }
        Row {
            Fact("Age", profile.age?.toString() ?: "—", Modifier.weight(1f))
            Fact("Sex", profile.sex?.title ?: "—", Modifier.weight(2f))
        }
        Spacer(Modifier.height(12.dp))
        Row {
            Fact("Height", profile.heightCm?.let { "${Math.round(it)} cm" } ?: "—", Modifier.weight(1f))
            Fact("Weight", profile.weightKg?.let { "%.1f kg".format(Locale.getDefault(), it).replace(".0 ", " ") } ?: "—", Modifier.weight(1f))
            Fact("BMI", bmi?.let { "%.1f".format(Locale.getDefault(), it) } ?: "—", Modifier.weight(1f))
        }
        if (bmi != null) Text(Body.category(bmi).title, fontSize = 12.sp, color = Brand.secondary, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        Fact("Diet", profile.diet?.title ?: "Not set")
    }
    JournalCard(Modifier.reveal(order + 1)) {
        SmallLabel("Muscle mass")
        Spacer(Modifier.height(6.dp))
        Text(
            "Each of your ratings counts one point lower, since most of us rate ourselves a little high. " +
                "Focus first: ${profile.focus.joinToString(", ") { it.title }}.",
            fontSize = 12.sp, color = Brand.secondary,
        )
        Spacer(Modifier.height(10.dp))
        MuscleGroup.entries.forEach { group -> ScoreRow(group, profile) }
    }
    WeeklySplitCard(profile, Modifier.reveal(order + 2), onEdit)
}

@Composable
fun WeeklySplitCard(profile: Profile, modifier: Modifier = Modifier, onEdit: () -> Unit) {
    JournalCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmallLabel("Weekly split", Modifier.weight(1f))
            GhostButton("Edit", icon = Icons.Outlined.Edit, onClick = onEdit)
        }
        DayOfWeek.entries.forEach { day ->
            val split = profile.split(day)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp).semantics(mergeDescendants = true) {
                    contentDescription = "${day.getDisplayName(TextStyle.FULL, Locale.getDefault())}: ${split.summary}"
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(), style = Brand.eyebrow, color = Brand.secondary, modifier = Modifier.width(48.dp))
                Text(split.title, fontSize = 15.sp, fontWeight = if (split == SplitDay.Rest) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (split == SplitDay.Rest) Brand.secondary else Brand.ink, modifier = Modifier.width(96.dp))
                Text(if (split == SplitDay.Rest) "" else split.muscles, fontSize = 12.sp, color = Brand.secondary, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScoreRow(group: MuscleGroup, profile: Profile) {
    val score = profile.score(group)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {
            contentDescription = "${group.title}: rated ${profile.rating(group)}, counted as $score out of 10"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(group.title, fontSize = 14.sp, color = Brand.ink, modifier = Modifier.width(88.dp))
        Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Brand.inactive.copy(alpha = 0.5f))) {
            Box(Modifier.fillMaxWidth(score / 10f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(Brand.ink))
        }
        Text("$score", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink, modifier = Modifier.padding(start = 12.dp).width(22.dp))
    }
}

@Composable
private fun Fact(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 12.sp, color = Brand.secondary)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
    }
}

/** Edit the same fields as setup, saved together. */
@Composable
fun ProfileEditor(preferences: Preferences, profiles: ProfileStore, onDismiss: () -> Unit) {
    val draft = remember { SetupDraft(profiles.profile, preferences.preferredName) }
    BrandSheet(
        "Your profile", onDismiss, confirmLabel = "Save", cancelLabel = "Cancel",
        confirmEnabled = draft.bodyValid,
        onConfirm = {
            preferences.updatePreferredName(draft.name.trim())
            if (profiles.save(draft.toProfile(profiles.profile))) onDismiss()
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(Modifier.reveal(0), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallLabel("Profile picture")
                AvatarPicker(draft.avatar, draft.sex, { draft.avatar = it })
            }
            BodyFields(draft, order = 0)
            DietPicker(draft.diet, { draft.diet = it }, order = 4)
            MuscleRatings(draft.ratings, { group, value -> draft.ratings = draft.ratings + (group to value) }, order = 4)
            SmallLabel("Weekly split", Modifier.reveal(8))
            WeekSchedule(draft.schedule, { draft.schedule = it }, order = 8)
            StoreError(profiles.error)
        }
    }
}

/** Just the weekly split, from the planner. */
@Composable
fun SplitEditor(profiles: ProfileStore, onDismiss: () -> Unit) {
    var schedule by remember { mutableStateOf(profiles.profile.schedule) }
    BrandSheet(
        "Weekly split", onDismiss, confirmLabel = "Save", cancelLabel = "Cancel",
        onConfirm = { if (profiles.save(profiles.profile.copy(schedule = schedule))) onDismiss() },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Pick a split, then tap any day to change it.", fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(0))
            WeekSchedule(schedule, { schedule = it }, order = 1)
            StoreError(profiles.error)
        }
    }
}

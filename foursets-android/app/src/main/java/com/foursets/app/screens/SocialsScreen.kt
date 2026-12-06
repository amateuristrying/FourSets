package com.foursets.app.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Preferences
import com.foursets.app.data.TrainingInsights
import com.foursets.app.data.WorkoutStore
import com.foursets.app.ui.AnimatedNumber
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandStepper
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.MetricValue
import com.foursets.app.ui.Motion
import com.foursets.app.ui.SectionHeading
import com.foursets.app.ui.SectionPage
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal

@Composable
fun SocialsScreen(workouts: WorkoutStore, preferences: Preferences) {
    val insights = remember(workouts.entries) { TrainingInsights(workouts.entries) }
    val context = LocalContext.current
    val goal = preferences.weeklyGoal

    SectionPage {
        SectionHeading("Socials", "Progress worth sharing", "Your own pace. A little encouragement.")
        JournalCard(Modifier.reveal(3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmallLabel("Your weekly recap"); Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.NorthEast, null, tint = Brand.ink, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                if (insights.activeDays == 0) "Your next chapter\nstarts with a set."
                else "You showed up\n${insights.activeDays} ${if (insights.activeDays == 1) "day" else "days"}.",
                style = Brand.headline(30.sp), color = Brand.ink,
            )
            Spacer(Modifier.height(20.dp))
            Row {
                MetricValue("${insights.totalSets}", "sets logged", Modifier.weight(1f))
                MetricValue("${insights.muscleCount}", "muscle groups", Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Text("LAST 7 DAYS", fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp, color = Brand.secondary)
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(Brand.ink)
                    .pressable(label = "Share my recap") {
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, insights.recap) }
                        context.startActivity(Intent.createChooser(send, "Share my recap"))
                    },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Share, null, tint = Brand.onInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share my recap", color = Brand.onInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(20.dp))
            Text("Only this workout summary is shared. Health readings, meal photos and notes stay private.", fontSize = 12.sp, color = Brand.secondary)
        }

        JournalCard(Modifier.reveal(4)) {
            SmallLabel("A promise to yourself")
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedNumber("${insights.activeDays}", TextStyle(fontSize = 46.sp, fontWeight = FontWeight.SemiBold))
                Text(" / $goal days", fontSize = 20.sp, color = Brand.secondary, modifier = Modifier.padding(bottom = 8.dp))
            }
            Spacer(Modifier.height(18.dp))
            val progress by animateFloatAsState(
                (insights.activeDays.toFloat() / goal).coerceIn(0f, 1f), tween(700, easing = Motion.Emphasized), label = "goal",
            )
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Brand.ink.copy(alpha = 0.1f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(50)).background(Brand.ink))
            }
            Spacer(Modifier.height(18.dp))
            BrandStepper("Weekly intention", goal, 1..7, display = { "$it" }) { preferences.updateWeeklyGoal(it) }
            Spacer(Modifier.height(18.dp))
            Text("A personal target for the last 7 days. Adjust it to the time you want to make for training.", fontSize = 12.sp, color = Brand.secondary)
        }

        JournalCard(Modifier.reveal(5)) {
            SmallLabel("Small milestones")
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Milestone("First entry", "One movement, recorded.", workouts.entries.isNotEmpty(), Icons.Outlined.AutoAwesome)
                Milestone("Three training days", "Three days with logged sets in the last week.", insights.activeDays >= 3, Icons.Outlined.EventAvailable)
                Milestone("A hundred sets", "100 sets across your saved journal.", workouts.entries.sumOf { it.sets } >= 100, Icons.Outlined.Flag)
            }
        }
        Text("For now, your circle starts with the people you share with. FourSets has no public profile or social feed.",
            fontSize = 12.sp, color = Brand.secondary, modifier = Modifier.reveal(6))
    }
}

@Composable
private fun Milestone(title: String, detail: String, earned: Boolean, icon: ImageVector) {
    val alpha by animateFloatAsState(if (earned) 1f else 0.65f, tween(400), label = "milestone")
    Row(
        Modifier.graphicsLayer { this.alpha = alpha }.semantics(mergeDescendants = true) { stateDescription = if (earned) "Earned" else "Not yet earned" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(if (earned) icon else Icons.Outlined.RadioButtonUnchecked, null, tint = Brand.ink, modifier = Modifier.width(38.dp).size(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
            Text(detail, fontSize = 12.sp, color = Brand.secondary)
        }
        if (earned) Icon(Icons.Outlined.Check, null, tint = Brand.ink, modifier = Modifier.size(14.dp))
    }
}

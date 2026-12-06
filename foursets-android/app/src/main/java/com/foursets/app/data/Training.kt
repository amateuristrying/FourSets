package com.foursets.app.data

import com.foursets.app.data.MuscleRegion.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Serializable
enum class MuscleRegion {
    @SerialName("chest") Chest,
    @SerialName("back") Back,
    @SerialName("shoulders") Shoulders,
    @SerialName("traps") Traps,
    @SerialName("biceps") Biceps,
    @SerialName("triceps") Triceps,
    @SerialName("forearms") Forearms,
    @SerialName("quads") Quads,
    @SerialName("glutes") Glutes,
    @SerialName("hams") Hams,
    @SerialName("abs") Abs;

    val title: String get() = if (this == Hams) "Hamstrings" else name

    companion object {
        /**
         * Surface zones calibrated to the posed sculpt in its normalized model space.
         * Identical thresholds to iOS MuscleRegion.at: classify the nearest visible
         * mesh point, never a screen rectangle. Returns null for head, hands, calves.
         */
        fun at(px: Float, py: Float, pz: Float): MuscleRegion? {
            val x = abs(px); val y = py; val z = pz
            if (y > 0.855f || y < 0.285f) return null
            if (y >= 0.735f && x > 0.112f) return Shoulders
            if (y >= 0.805f && x > 0.037f && x < 0.112f) return Traps
            if (y >= 0.765f && z < -0.025f && x < 0.083f) return Traps
            if (y > 0.805f) return null
            if (x > 0.125f && y >= 0.635f && y < 0.735f) return if (z > -0.025f) Biceps else Triceps
            if (x > 0.16f && y >= 0.545f && y < 0.635f) return Forearms
            if (x > 0.125f) return null
            if (y >= 0.545f) {
                if (z < -0.012f) return Back
                if (y >= 0.715f) return Chest
                return if (x < 0.103f) Abs else null
            }
            if (y >= 0.455f && z < -0.01f) return Glutes
            if (y >= 0.515f) return if (z > 0.025f && x < 0.085f) Abs else null
            if (x < 0.018f) return null
            val t = max(0f, min(1f, (y - 0.30f) / 0.20f))
            val centreZ = if (px > 0) -0.078f + 0.077f * t else 0.007f + 0.013f * t
            return if (z >= centreZ) Quads else Hams
        }
    }
}

data class Exercise(
    val id: String,
    val name: String,
    val equipment: String,
    val muscles: List<MuscleRegion>,
    val timed: Boolean = false,
) {
    companion object {
        private fun e(id: String, name: String, equipment: String, vararg muscles: MuscleRegion, timed: Boolean = false) =
            Exercise(id, name, equipment, muscles.toList(), timed)

        val catalog: List<Exercise> = run {
            listOf(
                e("bench-press", "Barbell bench press", "Barbell", Chest, Triceps, Shoulders),
                e("dumbbell-bench", "Dumbbell bench press", "Dumbbells", Chest, Triceps),
                e("incline-press", "Incline dumbbell press", "Dumbbells", Chest, Shoulders),
                e("cable-fly", "Cable chest fly", "Cable", Chest),
                e("push-up", "Push-up", "Bodyweight", Chest, Triceps),
                e("pull-up", "Pull-up", "Pull-up bar", Back, Biceps),
                e("lat-pulldown", "Lat pulldown", "Cable", Back, Biceps),
                e("seated-row", "Seated cable row", "Cable", Back, Biceps),
                e("dumbbell-row", "Single-arm dumbbell row", "Dumbbell", Back, Biceps),
                e("overhead-press", "Overhead press", "Barbell", Shoulders, Triceps),
                e("lateral-raise", "Lateral raise", "Dumbbells", Shoulders),
                e("rear-delt-fly", "Rear delt fly", "Dumbbells", Shoulders, Back),
                e("face-pull", "Face pull", "Cable", Shoulders, Traps),
                e("dumbbell-shrug", "Dumbbell shrug", "Dumbbells", Traps),
                e("barbell-shrug", "Barbell shrug", "Barbell", Traps),
                e("farmer-hold", "Farmer hold", "Dumbbells", Traps, Forearms, timed = true),
                e("barbell-curl", "Barbell curl", "Barbell", Biceps),
                e("dumbbell-curl", "Dumbbell curl", "Dumbbells", Biceps),
                e("hammer-curl", "Hammer curl", "Dumbbells", Biceps, Forearms),
                e("preacher-curl", "Preacher curl", "EZ bar", Biceps),
                e("triceps-pushdown", "Triceps pushdown", "Cable", Triceps),
                e("overhead-extension", "Overhead triceps extension", "Dumbbell", Triceps),
                e("skull-crusher", "Skull crusher", "EZ bar", Triceps),
                e("wrist-curl", "Wrist curl", "Dumbbells", Forearms),
                e("reverse-wrist-curl", "Reverse wrist curl", "Dumbbells", Forearms),
                e("reverse-curl", "Reverse curl", "EZ bar", Forearms, Biceps),
                e("back-squat", "Back squat", "Barbell", Quads, Glutes),
                e("goblet-squat", "Goblet squat", "Dumbbell", Quads, Glutes),
                e("leg-press", "Leg press", "Machine", Quads, Glutes),
                e("leg-extension", "Leg extension", "Machine", Quads),
                e("split-squat", "Bulgarian split squat", "Dumbbells", Quads, Glutes),
                e("hip-thrust", "Hip thrust", "Barbell", Glutes),
                e("glute-bridge", "Glute bridge", "Bodyweight", Glutes),
                e("cable-kickback", "Cable glute kickback", "Cable", Glutes),
                e("romanian-deadlift", "Romanian deadlift", "Barbell", Hams, Glutes),
                e("seated-leg-curl", "Seated leg curl", "Machine", Hams),
                e("lying-leg-curl", "Lying leg curl", "Machine", Hams),
                e("nordic-curl", "Nordic curl", "Bodyweight", Hams),
                e("cable-crunch", "Cable crunch", "Cable", Abs),
                e("hanging-knee-raise", "Hanging knee raise", "Pull-up bar", Abs),
                e("dead-bug", "Dead bug", "Bodyweight", Abs),
                e("plank", "Plank", "Bodyweight", Abs, timed = true),
            )
        }

        /** Exercises focused on [muscle] first, then compound movements that also use it. */
        fun search(query: String, muscle: MuscleRegion): List<Exercise> {
            val terms = query.split(Regex("\\s+")).filter { it.isNotBlank() }
            val matches = catalog.filter { exercise ->
                muscle in exercise.muscles && terms.all { "${exercise.name} ${exercise.equipment}".contains(it, ignoreCase = true) }
            }
            return matches.filter { it.muscles.first() == muscle } + matches.filter { it.muscles.first() != muscle }
        }

        fun library(query: String): List<Exercise> = catalog.filter {
            query.isBlank() || "${it.name} ${it.equipment} ${it.muscles.joinToString(" ") { m -> m.title }}".contains(query.trim(), ignoreCase = true)
        }
    }
}

@Serializable
data class WorkoutEntry(
    val id: String,
    val date: Long,
    val exerciseID: String,
    val exerciseName: String,
    val muscle: MuscleRegion,
    val sets: Int,
    val reps: Int,
    val seconds: Int? = null,
    val kilograms: Double? = null,
) {
    val summary: String get() {
        val work = seconds?.let { "$sets × $it sec" } ?: "$sets × $reps reps"
        return if (kilograms == null) work else "$work · ${Format.number(kilograms, 2)} kg"
    }
    val localDate: LocalDate get() = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).toLocalDate()
}

data class TrainingDay(val date: LocalDate, val sets: Int)

/** Relative logged activity, not recovery or readiness. Same rules as iOS TrainingInsights. */
class TrainingInsights(all: List<WorkoutEntry>, days: Int = 7, now: Long = System.currentTimeMillis()) {
    val days: List<TrainingDay>
    val entries: List<WorkoutEntry>

    init {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val dates = (max(1, days) - 1 downTo 0).map { today.minusDays(it.toLong()) }
        val start = dates.first().atStartOfDay(zone).toInstant().toEpochMilli()
        entries = all.filter { it.date in start..now }
        this.days = dates.map { date -> TrainingDay(date, entries.filter { it.localDate == date }.sumOf { it.sets }) }
    }

    val totalSets: Int get() = entries.sumOf { it.sets }
    val activeDays: Int get() = days.count { it.sets > 0 }
    val volume: Double get() = entries.filter { it.seconds == null }.sumOf { it.sets * it.reps * (it.kilograms ?: 0.0) }
    fun sets(muscle: MuscleRegion): Int = entries.filter { it.muscle == muscle }.sumOf { it.sets }
    val muscleCount: Int get() = entries.map { it.muscle }.toSet().size
    val recap: String get() =
        "My last 7 days on FourSets\n$activeDays training days · $totalSets sets logged · $muscleCount muscle groups\nEvery movement counts."

    /** 0…1 per region for the body activity map, relative to the busiest muscle. */
    fun trainingMap(): FloatArray {
        val maximum = max(1, MuscleRegion.entries.maxOf { sets(it) })
        return FloatArray(MuscleRegion.entries.size) { sets(MuscleRegion.entries[it]).toFloat() / maximum }
    }
}

object Format {
    fun number(value: Double, maxFraction: Int): String {
        val format = java.text.NumberFormat.getNumberInstance()
        format.maximumFractionDigits = maxFraction
        format.minimumFractionDigits = 0
        return format.format(value)
    }
}

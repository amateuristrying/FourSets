package com.foursets.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.time.DayOfWeek

@Serializable
enum class Diet(val title: String) {
    @SerialName("vegetarian") Vegetarian("Vegetarian"),
    @SerialName("non-vegetarian") NonVegetarian("Non-vegetarian"),
    /** For people who eat both; picked by selecting both options. */
    @SerialName("both") Both("Vegetarian & non-vegetarian");

    /** Whether this diet includes [option] (Vegetarian or NonVegetarian). */
    fun includes(option: Diet): Boolean = this == option || this == Both

    companion object {
        /** The two options people pick from; choosing both gives [Both]. */
        val options = listOf(Vegetarian, NonVegetarian)

        /** [current] with [option] switched on or off. Nothing left selected gives null. */
        fun toggle(current: Diet?, option: Diet): Diet? {
            val chosen = options.filter { current?.includes(it) == true }.toMutableSet()
            if (!chosen.remove(option)) chosen += option
            return when (chosen.size) { 0 -> null; 1 -> chosen.first(); else -> Both }
        }
    }
}

/** The eight groups people rate during setup, each mapped onto the sculpt's regions. */
@Serializable
enum class MuscleGroup(val title: String, val regions: List<MuscleRegion>) {
    @SerialName("chest") Chest("Chest", listOf(MuscleRegion.Chest)),
    @SerialName("abs") Abs("Abs", listOf(MuscleRegion.Abs)),
    @SerialName("legs") Legs("Legs", listOf(MuscleRegion.Quads, MuscleRegion.Glutes, MuscleRegion.Hams)),
    @SerialName("back") Back("Back", listOf(MuscleRegion.Back, MuscleRegion.Traps)),
    @SerialName("shoulders") Shoulders("Shoulders", listOf(MuscleRegion.Shoulders)),
    @SerialName("biceps") Biceps("Biceps", listOf(MuscleRegion.Biceps)),
    @SerialName("triceps") Triceps("Triceps", listOf(MuscleRegion.Triceps)),
    @SerialName("forearms") Forearms("Forearms", listOf(MuscleRegion.Forearms)),
}

/** What a day of the week is for. Sunday is always a rest day. */
@Serializable
enum class SplitDay(val title: String, val groups: List<MuscleGroup>) {
    @SerialName("rest") Rest("Rest", emptyList()),
    @SerialName("push") Push("Push", listOf(MuscleGroup.Chest, MuscleGroup.Shoulders, MuscleGroup.Triceps)),
    @SerialName("pull") Pull("Pull", listOf(MuscleGroup.Back, MuscleGroup.Biceps, MuscleGroup.Forearms)),
    @SerialName("legs") Legs("Legs", listOf(MuscleGroup.Legs)),
    @SerialName("upper") Upper("Upper body", listOf(MuscleGroup.Chest, MuscleGroup.Back, MuscleGroup.Shoulders, MuscleGroup.Biceps, MuscleGroup.Triceps)),
    @SerialName("lower") Lower("Lower body", listOf(MuscleGroup.Legs, MuscleGroup.Abs)),
    @SerialName("full") FullBody("Full body", MuscleGroup.entries.toList()),
    @SerialName("chest") Chest("Chest", listOf(MuscleGroup.Chest)),
    @SerialName("back") Back("Back", listOf(MuscleGroup.Back)),
    @SerialName("shoulders") Shoulders("Shoulders", listOf(MuscleGroup.Shoulders)),
    @SerialName("arms") Arms("Arms", listOf(MuscleGroup.Biceps, MuscleGroup.Triceps, MuscleGroup.Forearms)),
    @SerialName("abs") Abs("Abs", listOf(MuscleGroup.Abs));

    val muscles: String get() = when {
        groups.isEmpty() -> "Recovery"
        // A single group with several parts (Legs) lists the parts instead of repeating the title.
        groups.size == 1 && groups[0].regions.size > 1 && groups[0] != MuscleGroup.Back -> groups[0].regions.joinToString(" · ") { it.title }
        else -> groups.joinToString(" · ") { it.title }
    }

    /** e.g. "Push · Chest · Shoulders · Triceps", "Chest" or "Rest day". */
    val summary: String get() = when { this == Rest -> "Rest day"; muscles == title -> title; else -> "$title · $muscles" }

    /** Fits under a date in the week strip. */
    val short: String get() = when (this) {
        Upper -> "Upper"; Lower -> "Lower"; FullBody -> "Full"; Shoulders -> "Delts"; else -> title
    }
}

enum class SplitPreset(val title: String, val days: List<SplitDay>) {
    PushPullLegs("Push · Pull · Legs", listOf(SplitDay.Push, SplitDay.Pull, SplitDay.Legs, SplitDay.Push, SplitDay.Pull, SplitDay.Legs)),
    BroSplit("Bro split", listOf(SplitDay.Chest, SplitDay.Back, SplitDay.Shoulders, SplitDay.Legs, SplitDay.Arms, SplitDay.Abs)),
    UpperLower("Upper · Lower", listOf(SplitDay.Upper, SplitDay.Lower, SplitDay.Rest, SplitDay.Upper, SplitDay.Lower, SplitDay.Rest)),
    FullBody("Full body", listOf(SplitDay.FullBody, SplitDay.Rest, SplitDay.FullBody, SplitDay.Rest, SplitDay.FullBody, SplitDay.Rest));

    companion object {
        fun matching(days: List<SplitDay>): SplitPreset? = entries.firstOrNull { it.days == days }
    }
}

@Serializable
enum class Sex(val title: String) {
    @SerialName("male") Male("Male"),
    @SerialName("female") Female("Female"),
}

@Serializable
data class AccountInfo(val method: String, val email: String) {
    val methodTitle: String get() = if (method == GOOGLE) "Google" else "Email"
    companion object { const val GOOGLE = "google"; const val EMAIL = "email" }
}

enum class BmiCategory(val title: String) { Underweight("Underweight"), Healthy("Healthy range"), Overweight("Overweight"), Obese("Obese") }

object Body {
    val heightRange = 100.0..250.0
    val weightRange = 25.0..350.0
    val ageRange = 13..100

    fun bmi(heightCm: Double?, weightKg: Double?): Double? {
        if (heightCm == null || weightKg == null || heightCm !in heightRange || weightKg !in weightRange) return null
        val metres = heightCm / 100.0
        return weightKg / (metres * metres)
    }

    fun category(bmi: Double): BmiCategory = when {
        bmi < 18.5 -> BmiCategory.Underweight
        bmi < 25.0 -> BmiCategory.Healthy
        bmi < 30.0 -> BmiCategory.Overweight
        else -> BmiCategory.Obese
    }

    /** Height from feet and inches, in centimetres (how profiles store it). */
    fun cm(feet: Int, inches: Int): Double = (feet * 12 + inches) * 2.54

    /** Whole feet and inches, rounded to the nearest inch. */
    fun feetAndInches(cm: Double): Pair<Int, Int> {
        val total = Math.round(cm / 2.54).toInt()
        return total / 12 to total % 12
    }

    /** e.g. 5′ 10″ */
    fun formatHeight(cm: Double): String = feetAndInches(cm).let { (feet, inches) -> "$feet′ $inches″" }

    /** Parses a typed number, accepting a comma as the decimal separator. */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

@Serializable
data class Profile(
    val account: AccountInfo? = null,
    val age: Int? = null,
    val sex: Sex? = null,
    /** An [Avatar] id, assigned once when setup finishes. */
    val avatar: String? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val diet: Diet? = null,
    /** The user's own 1–10 rating of each group's muscle mass. */
    val ratings: Map<MuscleGroup, Int> = emptyMap(),
    /** Monday to Saturday. */
    val schedule: List<SplitDay> = SplitPreset.PushPullLegs.days,
    val completed: Boolean = false,
) {
    val bmi: Double? get() = Body.bmi(heightCm, weightKg)

    fun rating(group: MuscleGroup): Int = (ratings[group] ?: DEFAULT_RATING).coerceIn(1, 10)

    /** People tend to rate themselves a little high, so one point comes off every rating. */
    fun score(group: MuscleGroup): Int = rating(group) - 1

    /** The three least developed groups, lowest score first. Ties keep the catalogue order. */
    val focus: List<MuscleGroup> get() = MuscleGroup.entries.sortedBy { score(it) }.take(3)

    fun split(day: DayOfWeek): SplitDay =
        if (day == DayOfWeek.SUNDAY) SplitDay.Rest else schedule.getOrElse(day.value - 1) { SplitDay.Rest }

    companion object { const val DEFAULT_RATING = 5 }
}

/** The profile from setup, kept on the device beside the journal. */
class ProfileStore(directory: File) {
    var profile by mutableStateOf(Profile()); private set
    var error by mutableStateOf<String?>(null); private set
    private val file = JournalFile(File(directory, "foursets-profile.json"))
    private var writable = true

    constructor(context: Context) : this(context.filesDir)

    init {
        try {
            if (file.exists()) profile = journalJson.decodeFromString(file.read())
        } catch (_: Throwable) {
            writable = false
            error = "Your profile could not be opened. Your saved file has been kept. Please reopen FourSets."
        }
    }

    fun save(next: Profile): Boolean {
        if (!writable) return false
        val clean = next.copy(
            schedule = (next.schedule + List(6) { SplitDay.Rest }).take(6),
            ratings = next.ratings.mapValues { it.value.coerceIn(1, 10) },
        )
        return try {
            file.write(journalJson.encodeToString(clean))
            profile = clean; error = null; true
        } catch (_: Throwable) {
            error = "Could not save your profile. Please try again."; false
        }
    }
}

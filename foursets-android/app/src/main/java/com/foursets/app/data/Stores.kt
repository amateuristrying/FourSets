package com.foursets.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal val journalJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/**
 * Writes the whole file atomically. A file that can't be read is never replaced by an
 * empty one: the store becomes read-only and reports the problem instead.
 */
internal class JournalFile(private val file: File) {
    fun exists() = file.exists()
    fun read(): String = file.readText()
    fun write(text: String) {
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, ".${file.name}.tmp")
        try {
            temporary.outputStream().use { stream ->
                stream.write(text.encodeToByteArray())
                stream.fd.sync()
            }
            // rename(2) replaces the destination atomically on the same filesystem.
            if (!temporary.renameTo(file)) throw java.io.IOException("Could not replace ${file.name}")
        } finally {
            temporary.delete()
        }
    }
}

class WorkoutStore(directory: File) {
    var entries by mutableStateOf<List<WorkoutEntry>>(emptyList()); private set
    var error by mutableStateOf<String?>(null); private set
    private val file = JournalFile(File(directory, "foursets-workouts.json"))
    private var canWrite = true

    constructor(context: Context) : this(context.filesDir)

    init {
        try {
            if (file.exists()) entries = journalJson.decodeFromString(file.read())
        } catch (_: Throwable) {
            canWrite = false
            error = "Your saved log could not be opened. Close and reopen the app to try again."
        }
    }

    fun on(date: LocalDate): List<WorkoutEntry> = entries.filter { it.localDate == date }.sortedByDescending { it.date }

    fun log(
        exercise: Exercise, muscle: MuscleRegion, sets: Int, reps: Int, seconds: Int, kilograms: Double?,
        date: Long = System.currentTimeMillis(),
    ): WorkoutEntry? {
        val validWeight = kilograms == null || (kilograms.isFinite() && kilograms in 0.0..1500.0)
        if (muscle !in exercise.muscles || sets !in 1..20 || reps !in 1..100 || seconds !in 5..3600 || !validWeight) {
            error = "Check your sets, reps and weight, then try again."
            return null
        }
        val entry = WorkoutEntry(
            id = UUID.randomUUID().toString(), date = date, exerciseID = exercise.id, exerciseName = exercise.name,
            muscle = muscle, sets = sets, reps = reps, seconds = if (exercise.timed) seconds else null, kilograms = kilograms,
        )
        return if (persist(entries + entry)) entry else null
    }

    fun remove(entry: WorkoutEntry): Boolean = persist(entries.filter { it.id != entry.id })

    private fun persist(updated: List<WorkoutEntry>): Boolean {
        if (!canWrite) return false
        return try {
            file.write(journalJson.encodeToString(updated))
            entries = updated; error = null; true
        } catch (_: Throwable) {
            error = "Your workout could not be saved. Please try again."; false
        }
    }
}

@Serializable
data class MealEntry(
    val id: String = UUID.randomUUID().toString(),
    val date: Long,
    val name: String,
    val notes: String = "",
    val servings: Double = 1.0,
    val caloriesPerServing: Double,
    val proteinPerServing: Double? = null,
    /** JPEG, downsampled to ≤1024 px and re-encoded without metadata. */
    val photo: String? = null,
    val portion: String? = null,
    val preparation: String? = null,
) {
    val calories: Double get() = servings * caloriesPerServing
    val protein: Double? get() = proteinPerServing?.let { it * servings }
    val localDate: LocalDate get() = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).toLocalDate()
    val isValid: Boolean get() = name.isNotBlank() && servings.isFinite() && servings in 0.25..20.0 &&
        caloriesPerServing.isFinite() && caloriesPerServing in 0.0..10000.0 &&
        (proteinPerServing == null || (proteinPerServing.isFinite() && proteinPerServing in 0.0..1000.0))
}

@Serializable
data class PlannedWorkout(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: Long,
    val muscles: List<MuscleRegion>,
    val notes: String = "",
    val completed: Boolean = false,
)

@Serializable
data class PersonalArchive(val meals: List<MealEntry> = emptyList(), val plans: List<PlannedWorkout> = emptyList())

/** Meals and plans live apart from the workout log, as on iOS. */
class PersonalStore(directory: File) {
    var archive by mutableStateOf(PersonalArchive()); private set
    var error by mutableStateOf<String?>(null); private set
    private val file = JournalFile(File(directory, "foursets-personal.json"))
    private var writable = true

    constructor(context: Context) : this(context.filesDir)

    val meals: List<MealEntry> get() = archive.meals.sortedByDescending { it.date }
    val plans: List<PlannedWorkout> get() = archive.plans.sortedBy { it.date }

    init {
        try {
            if (file.exists()) archive = journalJson.decodeFromString(file.read())
        } catch (_: Throwable) {
            writable = false
            error = "Your journal could not be opened. Your saved file has been kept. Please reopen FourSets."
        }
    }

    fun save(meal: MealEntry): Boolean {
        if (!meal.isValid) { error = "Check the meal name, servings and nutrition values."; return false }
        return persist(archive.copy(meals = archive.meals.filter { it.id != meal.id } + meal))
    }

    fun save(plan: PlannedWorkout): Boolean {
        if (plan.title.isBlank() || plan.muscles.isEmpty()) { error = "Add a name and at least one muscle."; return false }
        return persist(archive.copy(plans = archive.plans.filter { it.id != plan.id } + plan))
    }

    fun removeMeal(id: String) = persist(archive.copy(meals = archive.meals.filter { it.id != id }))
    fun removePlan(id: String) = persist(archive.copy(plans = archive.plans.filter { it.id != id }))

    private fun persist(next: PersonalArchive): Boolean {
        if (!writable) return false
        return try {
            file.write(journalJson.encodeToString(next))
            archive = next; error = null; true
        } catch (_: Throwable) {
            error = "Could not save your changes. Please try again."; false
        }
    }
}

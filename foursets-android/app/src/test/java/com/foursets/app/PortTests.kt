package com.foursets.app

import com.foursets.app.data.Avatar
import com.foursets.app.data.Diet
import com.foursets.app.data.Exercise
import com.foursets.app.data.Body
import com.foursets.app.data.BmiCategory
import com.foursets.app.data.HealthStore
import com.foursets.app.data.MuscleGroup
import com.foursets.app.data.Profile
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.Sex
import com.foursets.app.data.SplitDay
import com.foursets.app.data.SplitPreset
import com.foursets.app.data.MuscleRegion
import com.foursets.app.data.PersonalStore
import com.foursets.app.data.PlannedWorkout
import com.foursets.app.data.MealEntry
import com.foursets.app.data.TrainingInsights
import com.foursets.app.data.WorkoutStore
import com.foursets.app.home.BodyModel
import com.foursets.app.onboarding.ParticleAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot

class PortTests {
    companion object {
        private val assets = File("src/main/assets")
        lateinit var model: BodyModel

        @BeforeClass @JvmStatic fun loadModel() {
            model = BodyModel(ByteBuffer.wrap(File(assets, "home-body.bin").readBytes()))
        }
    }

    // ---- Particle assets (same bytes as iOS) ----

    @Test fun runnerDecodesEveryFrame() {
        val runner = ParticleAnimation.parse(File(assets, "runner.json").readText(), File(assets, "runner.bin").readBytes())
        assertEquals(144, runner.metadata.size)
        assertEquals(24, runner.metadata.durations.size)
        assertEquals(720, runner.loopMilliseconds)
        assertEquals(0, runner.frame(0.0))
        assertEquals(1, runner.frame(0.031))
        assertEquals(0, runner.frame(0.72))
        assertTrue((0 until 24).all { frame -> (0 until 144 * 144).any { runner.value(frame, it % 144, it / 144) > 0 } })
    }

    @Test fun cheetahCycleIsExactly1500ms() {
        val cheetah = ParticleAnimation.parse(File(assets, "cheetah.json").readText(), File(assets, "cheetah.bin").readBytes())
        assertEquals(224, cheetah.metadata.size)
        assertEquals(134, cheetah.metadata.pixelHeight)
        assertEquals(1500, cheetah.loopMilliseconds)
    }

    @Test fun truncatedMaskIsRejected() {
        val bytes = File(assets, "runner.bin").readBytes()
        val result = runCatching { ParticleAnimation.parse(File(assets, "runner.json").readText(), bytes.copyOf(bytes.size - 100)) }
        assertTrue(result.isFailure)
    }

    // ---- Body model and picking ----

    @Test fun bodyModelMatchesBakedCounts() {
        assertEquals(90_188, model.vertexCount)
        assertEquals(179_989 * 3, model.indexCount)
        assertTrue(model.radius in 0.2f..0.3f)
    }

    @Test fun curvatureFindsGroovesAndRidges() {
        val c = model.curvature
        assertEquals(model.vertexCount * 2, c.size)
        assertTrue(c.all { it.isFinite() && it in -1.5f..1.5f })
        val broad = (0 until model.vertexCount).map { c[it * 2 + 1] }
        assertTrue("grooves present", broad.count { it > 0.5f } > model.vertexCount / 50)
        assertTrue("ridges present", broad.count { it < -0.5f } > model.vertexCount / 50)
    }

    @Test fun malformedModelIsRejected() {
        val bytes = File(assets, "home-body.bin").readBytes()
        assertTrue(runCatching { BodyModel(ByteBuffer.wrap(bytes.copyOf(bytes.size - 4))) }.isFailure)
        val bad = bytes.copyOf().also { it[0] = 'X'.code.toByte() }
        assertTrue(runCatching { BodyModel(ByteBuffer.wrap(bad)) }.isFailure)
    }

    @Test fun pickingEmptySpaceMisses() {
        assertNull(model.surfacePoint(5f, 5f, 0f, 400f, 800f))
    }

    @Test fun pickingReturnsTheFrontmostSurface() {
        val w = 400f; val h = 800f
        // Chest height on the centre line: front view hits the front of the torso,
        // the back view (yaw = π) hits the back.
        val (x, y) = model.project(0f, 0.74f, 0f, 0f, w, h)
        val front = model.surfacePoint(x, y, 0f, w, h)
        val back = model.surfacePoint(x, y, PI.toFloat(), w, h)
        assertNotNull(front); assertNotNull(back)
        assertTrue("front z ${front!![2]}", front[2] > 0f)
        assertTrue("back z ${back!![2]}", back[2] < 0f)
    }

    @Test fun projectedVerticesPickBackToNearbyPoints() {
        val w = 360f; val h = 720f
        var checked = 0
        for (i in 0 until model.vertexCount step 997) {
            val (sx, sy) = model.project(model.px[i], model.py[i], model.pz[i], 0.6f, w, h)
            val hit = model.surfacePoint(sx, sy, 0.6f, w, h) ?: continue
            // Same screen pixel → same rotated x/y within a pixel's tolerance.
            val (hx, hy) = model.project(hit[0], hit[1], hit[2], 0.6f, w, h)
            assertEquals(sx, hx, 1.5f); assertEquals(sy, hy, 1.5f)
            checked++
        }
        assertTrue(checked > 50)
    }

    @Test fun everyMuscleRegionIsReachableOnTheMesh() {
        val found = (0 until model.vertexCount).mapNotNull { MuscleRegion.at(model.px[it], model.py[it], model.pz[it]) }.toSet()
        assertEquals(MuscleRegion.entries.toSet(), found)
    }

    @Test fun headAndFeetAreNotMuscles() {
        assertNull(MuscleRegion.at(0f, 0.95f, 0f))
        assertNull(MuscleRegion.at(0.05f, 0.1f, 0f))
    }

    // ---- Catalog ----

    @Test fun catalogHas42UniqueExercises() {
        assertEquals(42, Exercise.catalog.size)
        assertEquals(42, Exercise.catalog.map { it.id }.toSet().size)
        assertTrue(MuscleRegion.entries.all { muscle -> Exercise.search("", muscle).isNotEmpty() })
    }

    @Test fun searchPutsFocusedExercisesFirst() {
        val back = Exercise.search("", MuscleRegion.Back)
        assertEquals(MuscleRegion.Back, back.first().muscles.first())
        assertEquals(listOf("lat-pulldown", "seated-row"), Exercise.search("cable", MuscleRegion.Back).map { it.id })
    }

    // ---- Stores ----

    private fun temporaryDirectory(): File = Files.createTempDirectory("foursets").toFile()

    @Test fun workoutsPersistAcrossInstances() {
        val dir = temporaryDirectory()
        val store = WorkoutStore(dir)
        val bench = Exercise.catalog.first { it.id == "bench-press" }
        val entry = store.log(bench, MuscleRegion.Chest, 3, 8, 30, 60.0)
        assertNotNull(entry)
        assertEquals("3 × 8 reps · 60 kg", entry!!.summary)
        assertEquals(1, WorkoutStore(dir).entries.size)
        assertTrue(store.remove(entry))
        assertEquals(0, WorkoutStore(dir).entries.size)
    }

    @Test fun invalidWorkoutIsRejected() {
        val store = WorkoutStore(temporaryDirectory())
        val bench = Exercise.catalog.first { it.id == "bench-press" }
        assertNull(store.log(bench, MuscleRegion.Glutes, 3, 8, 30, null))
        assertNull(store.log(bench, MuscleRegion.Chest, 0, 8, 30, null))
        assertNull(store.log(bench, MuscleRegion.Chest, 3, 8, 30, 2000.0))
        assertNotNull(store.error)
    }

    @Test fun unreadableLogIsNeverOverwritten() {
        val dir = temporaryDirectory()
        File(dir, "foursets-workouts.json").writeText("{ not json")
        val store = WorkoutStore(dir)
        assertNotNull(store.error)
        assertNull(store.log(Exercise.catalog.first(), MuscleRegion.Chest, 3, 8, 30, null))
        assertEquals("{ not json", File(dir, "foursets-workouts.json").readText())
    }

    @Test fun mealsAndPlansPersist() {
        val dir = temporaryDirectory()
        val store = PersonalStore(dir)
        assertTrue(store.save(MealEntry(date = 1_000, name = "Oats", servings = 1.5, caloriesPerServing = 300.0, proteinPerServing = 10.0)))
        assertFalse(store.save(MealEntry(date = 1_000, name = " ", caloriesPerServing = 300.0)))
        assertTrue(store.save(PlannedWorkout(title = "Upper", date = 2_000, muscles = listOf(MuscleRegion.Chest))))
        assertFalse(store.save(PlannedWorkout(title = "Empty", date = 2_000, muscles = emptyList())))
        val reopened = PersonalStore(dir)
        assertEquals(450.0, reopened.meals.single().calories, 0.001)
        assertEquals(15.0, reopened.meals.single().protein!!, 0.001)
        assertEquals("Upper", reopened.plans.single().title)
    }

    // ---- Insights ----

    @Test fun insightsCountRecentSetsAndVolume() {
        val store = WorkoutStore(temporaryDirectory())
        val now = System.currentTimeMillis()
        val bench = Exercise.catalog.first { it.id == "bench-press" }
        val plank = Exercise.catalog.first { it.id == "plank" }
        store.log(bench, MuscleRegion.Chest, 3, 10, 30, 50.0, now)
        store.log(plank, MuscleRegion.Abs, 2, 1, 60, null, now)
        store.log(bench, MuscleRegion.Chest, 5, 5, 30, 80.0, now - 20L * 86_400_000)
        val week = TrainingInsights(store.entries, 7, now)
        assertEquals(5, week.totalSets)
        assertEquals(1, week.activeDays)
        assertEquals(1500.0, week.volume, 0.001)
        assertEquals(2, week.muscleCount)
        val map = week.trainingMap()
        assertEquals(1f, map[MuscleRegion.Chest.ordinal], 0.001f)
        assertEquals(2f / 3f, map[MuscleRegion.Abs.ordinal], 0.001f)
        assertEquals(10, TrainingInsights(store.entries, 30, now).totalSets)
    }

    @Test fun overlappingSleepIsCountedOnce() {
        assertEquals(0L, HealthStore.mergedDuration(emptyList()))
        assertEquals(150L, HealthStore.mergedDuration(listOf(0L to 100L, 50L to 150L)))
        assertEquals(150L, HealthStore.mergedDuration(listOf(0L to 100L, 200L to 250L, 10L to 20L)))
        assertTrue(abs(HealthStore.mergedDuration(listOf(5L to 5L))) == 0L)
    }

    // ---- Profile from setup ----

    @Test fun bmiNeedsBothValuesInRange() {
        assertEquals(23.36, Body.bmi(178.0, 74.0)!!, 0.01)
        assertNull(Body.bmi(178.0, null))
        assertNull(Body.bmi(40.0, 74.0))
        assertEquals(BmiCategory.Underweight, Body.category(18.4))
        assertEquals(BmiCategory.Healthy, Body.category(24.9))
        assertEquals(BmiCategory.Overweight, Body.category(25.0))
        assertEquals(BmiCategory.Obese, Body.category(31.0))
        assertEquals(72.5, Body.parse(" 72,5 ")!!, 0.001)
    }

    @Test fun ratingsCountOnePointLowerAndPickTheWeakestGroups() {
        val profile = Profile(ratings = mapOf(MuscleGroup.Chest to 8, MuscleGroup.Legs to 2, MuscleGroup.Forearms to 1, MuscleGroup.Abs to 3))
        assertEquals(7, profile.score(MuscleGroup.Chest))
        assertEquals(0, profile.score(MuscleGroup.Forearms))
        assertEquals(4, profile.score(MuscleGroup.Back)) // unrated groups default to 5
        assertEquals(listOf(MuscleGroup.Forearms, MuscleGroup.Legs, MuscleGroup.Abs), profile.focus)
    }

    @Test fun splitCoversMondayToSaturdayAndSundayRests() {
        val profile = Profile(schedule = SplitPreset.BroSplit.days)
        assertEquals(SplitDay.Chest, profile.split(java.time.DayOfWeek.MONDAY))
        assertEquals(SplitDay.Abs, profile.split(java.time.DayOfWeek.SATURDAY))
        assertEquals(SplitDay.Rest, profile.split(java.time.DayOfWeek.SUNDAY))
        assertEquals(SplitPreset.BroSplit, SplitPreset.matching(profile.schedule))
        assertNull(SplitPreset.matching(listOf(SplitDay.Push, SplitDay.Rest, SplitDay.Rest, SplitDay.Rest, SplitDay.Rest, SplitDay.Rest)))
        assertEquals("Push · Chest · Shoulders · Triceps", SplitDay.Push.summary)
        assertEquals("Chest", SplitDay.Chest.summary)
    }

    @Test fun profilePersistsAndIsCleanedOnSave() {
        val dir = temporaryDirectory()
        val store = ProfileStore(dir)
        assertFalse(store.profile.completed)
        assertTrue(store.save(Profile(age = 29, sex = Sex.Male, heightCm = 178.0, weightKg = 74.0,
            ratings = mapOf(MuscleGroup.Chest to 14), schedule = listOf(SplitDay.Push), completed = true)))
        val reopened = ProfileStore(dir).profile
        assertTrue(reopened.completed)
        assertEquals(29, reopened.age)
        assertEquals(Sex.Male, reopened.sex)
        assertEquals(10, reopened.rating(MuscleGroup.Chest))
        assertEquals(listOf(SplitDay.Push) + List(5) { SplitDay.Rest }, reopened.schedule)
    }

    @Test fun avatarsAreDrawnOnlyFromTheMatchingSex() {
        val random = kotlin.random.Random(7)
        val male = (1..400).map { Avatar.assign(null, Sex.Male, random)!! }
        val female = (1..400).map { Avatar.assign(null, Sex.Female, random)!! }
        assertTrue(male.all { Avatar.of(it)!!.sex == Sex.Male && it.startsWith("male_") })
        assertTrue(female.all { Avatar.of(it)!!.sex == Sex.Female && it.startsWith("female_") })
        // Different people can get different pictures: every one in each pool turns up.
        assertEquals(8, male.toSet().size)
        assertEquals(4, female.toSet().size)
        // With no sex, nothing is assumed.
        assertNull(Avatar.assign(null, null, random))
    }

    @Test fun anAssignedAvatarIsNeverRedrawn() {
        repeat(50) { seed ->
            assertEquals("male_03", Avatar.assign("male_03", Sex.Male, kotlin.random.Random(seed)))
            // Changing sex later doesn't take the picture away either.
            assertEquals("male_03", Avatar.assign("male_03", Sex.Female, kotlin.random.Random(seed)))
        }
        // An unknown id shows the placeholder, and setup may draw a real one in its place.
        assertNull(Avatar.of("robot_01"))
        assertNull(Avatar.of(null))
        assertTrue(Avatar.assign("robot_01", Sex.Female)!!.startsWith("female_"))
        assertEquals(12, Avatar.entries.map { it.id }.toSet().size)
    }

    @Test fun avatarPersistsAndOlderProfilesLoadWithoutOne() {
        val dir = temporaryDirectory()
        assertTrue(ProfileStore(dir).save(Profile(sex = Sex.Female, avatar = "female_02", completed = true)))
        assertEquals("female_02", ProfileStore(dir).profile.avatar)
        assertEquals("female_02", ProfileStore(dir).profile.avatar)
        // A profile saved before avatars existed keeps the placeholder.
        val older = temporaryDirectory()
        File(older, "foursets-profile.json").writeText("""{"age":30,"sex":"female","heightCm":170.0,"completed":true}""")
        val profile = ProfileStore(older).profile
        assertTrue(profile.completed)
        assertNull(profile.avatar)
    }

    @Test fun heightIsEnteredAndShownInFeetAndInches() {
        assertEquals(177.8, Body.cm(5, 10), 1e-9)
        assertEquals(5 to 10, Body.feetAndInches(177.8))
        assertEquals(5 to 10, Body.feetAndInches(178.0))
        assertEquals(6 to 0, Body.feetAndInches(182.88))
        assertEquals("5′ 10″", Body.formatHeight(178.0))
        val draft = com.foursets.app.onboarding.SetupDraft(Profile(heightCm = 178.0), "")
        assertEquals("5", draft.feet); assertEquals("10", draft.inches)
        // An untouched height keeps its exact saved value; a changed one is converted.
        assertEquals(178.0, draft.heightCm!!, 1e-9)
        draft.inches = "11"; assertEquals(180.34, draft.heightCm!!, 1e-9)
        draft.inches = ""; assertEquals(152.4, draft.heightCm!!, 1e-9)
        draft.inches = "12"; assertNull(draft.heightCm); assertTrue(draft.inchesInvalid)
        draft.feet = ""; assertNull(draft.heightCm)
    }

    @Test fun bothDietsCanBeSelectedAtOnce() {
        assertEquals(Diet.Vegetarian, Diet.toggle(null, Diet.Vegetarian))
        assertEquals(Diet.Both, Diet.toggle(Diet.Vegetarian, Diet.NonVegetarian))
        assertEquals(Diet.NonVegetarian, Diet.toggle(Diet.Both, Diet.Vegetarian))
        assertNull(Diet.toggle(Diet.NonVegetarian, Diet.NonVegetarian))
        assertTrue(Diet.Both.includes(Diet.Vegetarian) && Diet.Both.includes(Diet.NonVegetarian))
        val dir = temporaryDirectory()
        assertTrue(ProfileStore(dir).save(Profile(diet = Diet.Both, completed = true)))
        assertEquals(Diet.Both, ProfileStore(dir).profile.diet)
    }
}

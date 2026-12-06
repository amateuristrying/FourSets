package com.foursets.app

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * End-to-end flows on a device or emulator. Each test starts from a fresh install state
 * (no journal files, no settings). Animations are turned off for the run, which is also
 * how the app's "Remove animations" path is exercised.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FlowTests {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private var previousScale = "1"

    private fun shell(command: String): String =
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command).use { descriptor ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText().trim()
        }

    @Before fun freshInstall() {
        previousScale = shell("settings get global animator_duration_scale").ifBlank { "1" }.let { if (it == "null") "1" else it }
        shell("settings put global animator_duration_scale 0")
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, "foursets-workouts.json").delete()
        File(context.filesDir, "foursets-personal.json").delete()
        context.getSharedPreferences("foursets", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After fun restore() {
        scenario?.close()
        shell("settings put global animator_duration_scale $previousScale")
    }

    private fun launch() { scenario = ActivityScenario.launch(MainActivity::class.java) }
    private fun relaunch() { scenario?.close(); launch() }

    private fun skipToHome() {
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Skip"), 10_000)
        compose.onNodeWithText("Skip").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("TAP A MUSCLE · DRAG TO ROTATE"), 10_000)
    }

    @Test fun firstLaunchIsLightAndIntroductionHandsOffToHome() {
        launch()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Every body is a system in motion."), 10_000)
        compose.onNodeWithContentDescription("Switch to dark mode").assertExists()
        compose.onNodeWithContentDescription("Continue onboarding").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Build a stronger you in motion."), 10_000)
        // The cheetah page is the last one: its button finishes the introduction.
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Finish introduction"), 10_000)
        compose.onNodeWithContentDescription("Finish introduction").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("TAP A MUSCLE · DRAG TO ROTATE"), 10_000)
        relaunch()
        // Completion persists: no introduction on the next launch.
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("TAP A MUSCLE · DRAG TO ROTATE"), 10_000)
    }

    @Test fun themeChoicePersistsAcrossLaunches() {
        launch(); skipToHome()
        compose.onNodeWithContentDescription("Switch to dark mode").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Switch to light mode"), 5_000)
        relaunch()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Switch to light mode"), 10_000)
    }

    @Test fun everySectionOpensFromTheRail() {
        launch(); skipToHome()
        listOf("Timeline" to "ONE DAY AT A TIME", "Dashboard" to "THE BIGGER PICTURE", "Nutrition" to "FUEL YOUR DAY",
            "Socials" to "PROGRESS WORTH SHARING").forEach { (section, eyebrow) ->
            compose.onNodeWithContentDescription(section).performClick()
            compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText(eyebrow), 5_000)
        }
        compose.onNodeWithContentDescription("Home").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("TAP A MUSCLE · DRAG TO ROTATE"), 5_000)
    }

    @Test fun loggedWorkoutIsSavedAndShownOnTimelineAfterRelaunch() {
        launch(); skipToHome()
        compose.onNodeWithText("Register", substring = true).performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Add an exercise"), 5_000)
        compose.onNodeWithText("Add an exercise").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Chest"), 5_000)
        compose.onNodeWithText("Chest").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Barbell bench press"), 5_000)
        compose.onNodeWithText("Barbell bench press").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Log exercise"), 5_000)
        compose.onNodeWithText("Log exercise").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Movement logged."), 5_000)
        relaunch()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Timeline"), 10_000)
        compose.onNodeWithContentDescription("Timeline").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Barbell bench press"), 5_000)
        compose.onNodeWithText("3 × 10 reps").assertExists()
    }

    @Test fun mealIsSavedInNutrition() {
        launch(); skipToHome()
        compose.onNodeWithContentDescription("Nutrition").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("What’s on your plate?"), 5_000)
        compose.onNodeWithText("What’s on your plate?").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("What did you eat?"), 5_000)
        compose.onNodeWithText("What did you eat?").performTextInput("Test lunch")
        compose.onNodeWithText("kcal / serving").performTextInput("520")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Test lunch"), 5_000)
        compose.onNodeWithText("520 kcal · 1 serving(s)").assertExists()
    }
}

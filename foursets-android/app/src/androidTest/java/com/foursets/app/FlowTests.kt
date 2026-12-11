package com.foursets.app

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
        File(context.filesDir, "foursets-profile.json").delete()
        context.getSharedPreferences("foursets", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After fun restore() {
        scenario?.close()
        shell("settings put global animator_duration_scale $previousScale")
    }

    private fun launch() { scenario = ActivityScenario.launch(MainActivity::class.java) }
    private fun relaunch() { scenario?.close(); launch() }

    private fun profileJson(): String =
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "foursets-profile.json").readText()

    /** Tests that start at Home arrive with setup already done. */
    private fun skipToHome() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, "foursets-profile.json").writeText("""{"age":30,"sex":"female","heightCm":170.0,"weightKg":65.0,"diet":"vegetarian","completed":true}""")
        relaunch()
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

        // Sign-up, then the three setup steps.
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Sign up with email"), 10_000)
        compose.onNodeWithText("Sign up with email").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("you@example.com"), 5_000)
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        compose.onNodeWithText("you@example.com").performTextInput("alex@example.com")
        compose.onNodeWithText("Continue").performClick()

        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("What should we call you?"), 5_000)
        compose.onNodeWithText("What should we call you?").performTextInput("Alex")
        compose.onNodeWithText("25").performTextInput("29")
        compose.onNodeWithContentDescription("Male").performClick()
        compose.onNodeWithText("5").performTextInput("5")
        compose.onNodeWithText("9").performTextInput("10")
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        compose.onNodeWithText("70").performTextInput("74")
        // BMI appears as soon as height and weight are both in: 5′10″ = 177.8 cm, 74 / 1.778² = 23.4.
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("BMI 23.4, Healthy range"), 5_000)
        compose.onNodeWithText("Continue").assertIsEnabled().performClick()

        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Vegetarian"), 5_000)
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        compose.onNodeWithText("Vegetarian").performClick()
        // People who eat both select both.
        compose.onNodeWithText("Non-vegetarian").performClick()
        compose.onNodeWithText("Continue").performClick()

        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Bro split"), 5_000)
        compose.onNodeWithText("Bro split").performClick()
        compose.onNodeWithText("Finish setup").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("TAP A MUSCLE · DRAG TO ROTATE"), 10_000)
        // A male avatar was drawn once, at the end of setup.
        val avatar = Regex("\"avatar\":\"(male_0[1-8])\"").find(profileJson())?.groupValues?.get(1)
        org.junit.Assert.assertNotNull(profileJson(), avatar)

        // The split fills the calendar and the profile fills Account.
        compose.onNodeWithContentDescription("Timeline").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Delts"), 5_000)
        relaunch()
        // Completion persists: no introduction or setup on the next launch.
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Timeline"), 10_000)
        val profile = profileJson()
        org.junit.Assert.assertTrue(profile, profile.contains("\"avatar\":\"$avatar\""))
        org.junit.Assert.assertTrue(profile, profile.contains("\"age\":29") && profile.contains("\"diet\":\"both\"") &&
            profile.contains("\"heightCm\":177.8") && profile.contains("\"sex\":\"male\"") &&
            profile.contains("\"email\":\"alex@example.com\"") && profile.contains("\"chest\",\"back\",\"shoulders\""))
    }

    @Test fun existingProfileKeepsThePlaceholderUntilAnAvatarIsPicked() {
        launch(); skipToHome()
        // Profiles from before avatars were added are not given one behind the user's back.
        org.junit.Assert.assertFalse(profileJson().contains("\"avatar\":\""))
        compose.onNodeWithContentDescription("Account").performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText("Your space."), 5_000)
        compose.onAllNodesWithText("Edit")[0].performClick()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Avatar 1 of 4"), 5_000)
        // A female profile is offered the four female avatars only.
        compose.onNodeWithContentDescription("Avatar 5 of 4").assertDoesNotExist()
        compose.onNodeWithContentDescription("Avatar 2 of 4").performClick()
        compose.onNodeWithText("What should we call you?").performTextInput("Sam")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil(5_000) { profileJson().contains("\"avatar\":\"female_02\"") }
        relaunch()
        compose.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasContentDescription("Timeline"), 10_000)
        org.junit.Assert.assertTrue(profileJson().contains("\"avatar\":\"female_02\""))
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

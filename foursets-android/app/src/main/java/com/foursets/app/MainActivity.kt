package com.foursets.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.foursets.app.data.HealthStore
import com.foursets.app.data.PersonalStore
import com.foursets.app.data.ProfileStore
import com.foursets.app.data.Preferences
import com.foursets.app.data.WorkoutStore
import com.foursets.app.home.BodyModel
import com.foursets.app.home.HomeScreen
import com.foursets.app.onboarding.OnboardingFlow
import com.foursets.app.ui.AppAppearance
import com.foursets.app.ui.Brand
import com.foursets.app.ui.FourSetsTheme
import com.foursets.app.ui.LocalReduceMotion
import com.foursets.app.ui.Motion
import com.foursets.app.ui.systemReduceMotion

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Decode the sculpt and derive its curvature off the main thread at launch.
        val appContext = applicationContext
        Thread({ BodyModel.load(appContext) }, "body-model-preload").start()
        enableEdgeToEdge()
        setContent { FourSetsRoot(this) }
    }
}

@Composable
private fun FourSetsRoot(activity: ComponentActivity) {
    val context = LocalContext.current
    val preferences = remember { Preferences(context) }
    val workouts = remember { WorkoutStore(context) }
    val personal = remember { PersonalStore(context) }
    val profiles = remember { ProfileStore(context) }
    val health = remember { HealthStore(context.applicationContext, preferences) }
    val dark = when (preferences.appearance) {
        AppAppearance.System -> isSystemInDarkTheme()
        AppAppearance.Light -> false
        AppAppearance.Dark -> true
    }
    LaunchedEffect(dark) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
    CompositionLocalProvider(LocalReduceMotion provides systemReduceMotion()) {
        FourSetsTheme(dark) {
            Box(Modifier.fillMaxSize().background(Brand.background)) {
                // Introduction ↔ Home: a slow dissolve with a slight zoom, never a cut.
                // Home opens once the introduction has been seen and setup is complete.
                AnimatedContent(
                    preferences.introductionCompleted && profiles.profile.completed,
                    transitionSpec = {
                        (fadeIn(tween(560, delayMillis = 120, easing = Motion.Emphasized)) +
                            scaleIn(tween(700, delayMillis = 120, easing = Motion.Emphasized), initialScale = 0.96f))
                            .togetherWith(fadeOut(tween(260, easing = Motion.Exit)) + scaleOut(tween(320), targetScale = 1.03f))
                    },
                    label = "root",
                ) { ready ->
                    if (ready) {
                        HomeScreen(preferences, workouts, personal, profiles, health, onReplayIntroduction = { preferences.updateIntroduction(false) })
                    } else {
                        OnboardingFlow(preferences, profiles)
                    }
                }
            }
        }
    }
}

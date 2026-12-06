package com.foursets.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.foursets.app.ui.AppAppearance

/** Small device-only settings, mirroring the iOS @AppStorage keys. */
class Preferences(context: Context) {
    private val prefs = context.getSharedPreferences("foursets", Context.MODE_PRIVATE)

    var appearance by mutableStateOf(AppAppearance.from(prefs.getString(KEY_APPEARANCE, null)))
        private set
    var introductionCompleted by mutableStateOf(prefs.getBoolean(KEY_INTRO, false))
        private set
    var showsActivity by mutableStateOf(prefs.getBoolean(KEY_ACTIVITY, false))
        private set
    var preferredName by mutableStateOf(prefs.getString(KEY_NAME, "").orEmpty())
        private set
    var weeklyGoal by mutableIntStateOf(prefs.getInt(KEY_GOAL, 3))
        private set
    var healthRequested by mutableStateOf(prefs.getBoolean(KEY_HEALTH, false))
        private set

    fun updateAppearance(value: AppAppearance) { appearance = value; prefs.edit { putString(KEY_APPEARANCE, value.name) } }
    fun updateIntroduction(done: Boolean) { introductionCompleted = done; prefs.edit { putBoolean(KEY_INTRO, done) } }
    fun updateShowsActivity(value: Boolean) { showsActivity = value; prefs.edit { putBoolean(KEY_ACTIVITY, value) } }
    fun updatePreferredName(value: String) { preferredName = value; prefs.edit { putString(KEY_NAME, value) } }
    fun updateWeeklyGoal(value: Int) { weeklyGoal = value.coerceIn(1, 7); prefs.edit { putInt(KEY_GOAL, weeklyGoal) } }
    fun markHealthRequested() { healthRequested = true; prefs.edit { putBoolean(KEY_HEALTH, true) } }

    private companion object {
        const val KEY_APPEARANCE = "foursets.appearance"
        const val KEY_INTRO = "foursets.introduction.completed"
        const val KEY_ACTIVITY = "foursets.body.activity"
        const val KEY_NAME = "foursets.profile.preferredName"
        const val KEY_GOAL = "foursets.weeklyGoal"
        const val KEY_HEALTH = "foursets.health.requested"
    }
}

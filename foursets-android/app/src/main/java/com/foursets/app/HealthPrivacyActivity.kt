package com.foursets.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.ui.Brand
import com.foursets.app.ui.FourSetsTheme
import com.foursets.app.ui.reveal

/** Shown by Health Connect when someone asks why FourSets requests access. */
class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FourSetsTheme(isSystemInDarkTheme()) {
                Column(
                    Modifier.fillMaxSize().background(Brand.background).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Text("Your health data", style = Brand.headline(34.sp), color = Brand.ink, modifier = Modifier.reveal(0))
                    Text(
                        "FourSets reads today's steps and active energy, your latest heart rate and blood oxygen, and sleep from the last 24 hours " +
                            "to show them on your Dashboard. Readings are only read when you open Dashboard, are kept in memory on this device, " +
                            "and are never written back, shared in your recap, or sent anywhere.",
                        fontSize = 16.sp, color = Brand.secondary, modifier = Modifier.reveal(1),
                    )
                    Text("You can remove access at any time in Health Connect → App permissions → FourSets.",
                        fontSize = 16.sp, color = Brand.secondary, modifier = Modifier.reveal(2))
                }
            }
        }
    }
}

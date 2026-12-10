package com.gymfreak.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gymfreak.app.ui.components.AuroraBackground
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.GymFreakTheme

/** Privacy explanation required by Health Connect. */
class HealthPermissionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GymFreakTheme {
                AuroraBackground {
                    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
                        ScreenHeader("How GymFreak uses your health data", eyebrow = "Privacy", onBack = ::finish)
                        GlassCard(Modifier.padding(horizontal = 18.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                listOf(
                                    "❤️ Heart rate and 🔥 active calories are matched to your GymFreak workouts so you can see effort per session.",
                                    "👟 Steps and resting heart rate show on your Home and Stats screens.",
                                    "⌚ Workouts from your watch appear in your history.",
                                    "🏋️ Finished GymFreak workouts are saved to Health Connect as strength training so other apps can see them.",
                                    "🔒 Your health data stays on this phone. Basic-tier ads are served by Google AdMob, which may receive ad-request and device data; exercise animations are also streamed.",
                                ).forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                                Text("You can revoke access anytime in Health Connect settings.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                            }
                        }
                        GradientButton("Got it", ::finish, Modifier.padding(18.dp).fillMaxWidth())
                    }
                }
            }
        }
    }
}

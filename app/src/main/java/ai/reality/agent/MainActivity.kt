package ai.reality.agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ai.reality.agent.presentation.navigation.RealityNavigation
import ai.reality.agent.presentation.theme.RealityTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as RealityApplication).settingsRepository
        setContent {
            RealityTheme(settings = settings) {
                RealityNavigation(application = application as RealityApplication)
            }
        }
    }
}

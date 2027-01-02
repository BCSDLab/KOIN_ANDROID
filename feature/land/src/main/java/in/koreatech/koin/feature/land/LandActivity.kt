package `in`.koreatech.koin.feature.land

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.designsystem.util.enableEdgeToEdgeWithLightStatusBar
import `in`.koreatech.koin.feature.land.navigation.LandNavType
import `in`.koreatech.koin.feature.land.navigation.koinLandGraph

@AndroidEntryPoint
class LandActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeWithLightStatusBar()
        setContent {
            RebrandKoinTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = LandNavType.LandMain,
                    modifier = Modifier
                ) {
                    koinLandGraph(
                        navController = navController,
                        onBackPressed = ::finish
                    )
                }
            }
        }
    }
}

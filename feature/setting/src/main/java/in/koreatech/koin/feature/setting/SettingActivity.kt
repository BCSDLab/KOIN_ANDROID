package `in`.koreatech.koin.feature.setting

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import `in`.koreatech.koin.core.activity.ActivityBase
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.designsystem.util.enableEdgeToEdgeWithLightStatusBar
import `in`.koreatech.koin.feature.setting.navigation.SettingNavType
import `in`.koreatech.koin.feature.setting.navigation.koinSettingGraph

@AndroidEntryPoint
class SettingActivity : ActivityBase() {
    override val screenTitle: String
        get() = "설정"

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeWithLightStatusBar()
        super.onCreate(savedInstanceState)

        setContent {
            RebrandKoinTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = SettingNavType.Setting
                ) {
                    koinSettingGraph(navController = navController)
                }
            }
        }
    }
}

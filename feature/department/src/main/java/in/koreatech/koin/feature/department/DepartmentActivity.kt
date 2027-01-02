package `in`.koreatech.koin.feature.department

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.designsystem.util.enableEdgeToEdgeWithLightStatusBar
import `in`.koreatech.koin.feature.department.navigation.Routes
import `in`.koreatech.koin.feature.department.navigation.koinDepartmentGraph

@AndroidEntryPoint
class DepartmentActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeWithLightStatusBar()
        setContent {
            RebrandKoinTheme {
                val navController = rememberNavController()

                NavHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(RebrandKoinTheme.colors.neutral0),
                    navController = navController,
                    startDestination = Routes.DepartmentList
                ) {
                    koinDepartmentGraph(
                        navController = navController,
                        onBackPressed = ::finish
                    )
                }
            }
        }
    }
}

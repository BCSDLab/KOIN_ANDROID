package `in`.koreatech.koin.feature.land.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import `in`.koreatech.koin.feature.land.model.LandUiModel
import `in`.koreatech.koin.feature.land.ui.detail.LandDetailScreen
import `in`.koreatech.koin.feature.land.ui.main.LandScreen
import `in`.koreatech.koin.feature.land.ui.search.LandSearchScreen

// Never make internal fun. It will call from root koin module in future
fun NavGraphBuilder.koinLandGraph(
    navController: NavController,
    onBackPressed: () -> Unit
) {
    val navigateToDetail: (LandUiModel) -> Unit = { land ->
        navController.navigate(
            LandNavType.LandDetail(
                landId = land.id,
                isMonthlyAvailable = land.isMonthlyAvailable,
                isCharterAvailable = land.isCharterAvailable
            )
        ) {
            launchSingleTop = true
        }
    }
    composable<LandNavType.LandMain> {
        LandScreen(
            onNavigateToDetail = navigateToDetail,
            onSearchClick = {
                navController.navigate(LandNavType.LandSearch) {
                    launchSingleTop = true
                }
            },
            onNavigateBack = {
                if (!navController.popBackStack()) {
                    onBackPressed()
                }
            }
        )
    }
    composable<LandNavType.LandSearch> {
        LandSearchScreen(
            onNavigateToDetail = navigateToDetail,
            onNavigateBack = { navController.popBackStack() }
        )
    }
    composable<LandNavType.LandDetail> {
        LandDetailScreen(
            onNavigateBack = { navController.popBackStack() }
        )
    }
}

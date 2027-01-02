package `in`.koreatech.koin.feature.department.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import `in`.koreatech.koin.feature.department.screen.detail.DepartmentDetailScreen
import `in`.koreatech.koin.feature.department.screen.list.DepartmentListScreen

// Never make internal fun. It will call from root koin module in future
fun NavGraphBuilder.koinDepartmentGraph(
    navController: NavController,
    onBackPressed: () -> Unit
) {
    composable<Routes.DepartmentList> {
        DepartmentListScreen(
            modifier = Modifier.fillMaxSize(),
            onNavigationIconClick = onBackPressed,
            navigateToDetail = { category ->
                navController.navigate(Routes.DepartmentDetail(category))
            }
        )
    }

    composable<Routes.DepartmentDetail> {
        DepartmentDetailScreen(
            modifier = Modifier.fillMaxSize(),
            onNavigationIconClick = { navController.popBackStack() }
        )
    }
}

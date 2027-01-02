package `in`.koreatech.koin.feature.setting.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import `in`.koreatech.koin.core.BuildConfig
import `in`.koreatech.koin.core.designsystem.component.snackbar.rememberKoinSnackbarHostState
import `in`.koreatech.koin.core.navigation.TermType
import `in`.koreatech.koin.core.navigation.utils.RESULT_PASSWORD_CHANGED
import `in`.koreatech.koin.core.navigation.utils.rememberNavigator
import `in`.koreatech.koin.feature.setting.LanguageSettingScreen
import `in`.koreatech.koin.feature.setting.R
import `in`.koreatech.koin.feature.setting.SettingScreen
import `in`.koreatech.koin.feature.setting.SettingViewModel
import `in`.koreatech.koin.feature.setting.util.popBackStackOrFinish
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState

@Suppress("LongMethod")
fun NavGraphBuilder.koinSettingGraph(
    navController: NavController
) {
    composable<SettingNavType.Setting> {
        val context = LocalContext.current
        val navigator = rememberNavigator()
        val viewModel: SettingViewModel = hiltViewModel()
        val state by viewModel.collectAsState()
        val scope = rememberCoroutineScope()
        val snackbarHostState = rememberKoinSnackbarHostState()
        val passwordChangedMessage = stringResource(R.string.setting_change_password_complete)

        val changePasswordLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_PASSWORD_CHANGED) {
                scope.launch { snackbarHostState.showSnackbar(message = passwordChangedMessage) }
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            viewModel.fetchUserInfo()
        }

        SettingScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onBackClick = { navController.popBackStackOrFinish(context) },
            onProfileClick = { context.startActivity(navigator.navigateToUserInfo(context)) },
            onChangePasswordClick = {
                changePasswordLauncher.launch(navigator.navigateToChangePassword(context))
            },
            onNotificationClick = {
                context.startActivity(navigator.navigateToNotificationSetting(context))
            },
            onLanguageClick = { navController.navigate(SettingNavType.Language) },
            onPrivacyPolicyClick = {
                context.startActivity(navigator.navigateToTerm(context, TermType.PRIVACY_POLICY))
            },
            onKoinTermsClick = {
                context.startActivity(navigator.navigateToTerm(context, TermType.KOIN))
            },
            onMarketingTermsClick = {
                context.startActivity(navigator.navigateToTerm(context, TermType.MARKETING))
            },
            onOpenSourceLicenseClick = {
                context.startActivity(navigator.navigateToOpenSourceLicense(context))
            },
            onAppVersionClick = {
                if (BuildConfig.IS_DEBUG || BuildConfig.IS_QA) {
                    context.startActivity(navigator.navigateToDeveloperSetting(context))
                }
            },
            onContactClick = { context.startActivity(navigator.navigateToContact(context)) },
            onLoginClick = { context.startActivity(navigator.navigateToSignIn(context)) }
        )
    }

    composable<SettingNavType.Language> { backStackEntry ->
        // Share the ViewModel with the setting screen so the selected language is reflected there.
        val settingEntry = remember(backStackEntry) {
            navController.getBackStackEntry<SettingNavType.Setting>()
        }
        val viewModel: SettingViewModel = hiltViewModel(settingEntry)
        val state by viewModel.collectAsState()

        LanguageSettingScreen(
            selectedLanguage = state.language,
            enabled = state.isLanguageSelectable,
            onLanguageSelected = viewModel::onLanguageSelected,
            onBackClick = { navController.popBackStack() }
        )
    }
}

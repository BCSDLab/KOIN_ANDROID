package `in`.koreatech.koin.feature.setting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.analytics.AccountAnalyticsConstant
import `in`.koreatech.koin.core.analytics.AnalyticsConstant
import `in`.koreatech.koin.core.analytics.DiningAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbar
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarDefaults
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarHost
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarResult
import `in`.koreatech.koin.core.designsystem.component.snackbar.rememberKoinSnackbarHostState
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.setting.component.SettingItem
import `in`.koreatech.koin.feature.setting.component.SettingSectionTitle
import `in`.koreatech.koin.feature.setting.component.SettingVersionItem
import `in`.koreatech.koin.feature.setting.model.toNameRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongParameterList", "LongMethod")
fun SettingScreen(
    state: SettingState,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onKoinTermsClick: () -> Unit,
    onMarketingTermsClick: () -> Unit,
    onOpenSourceLicenseClick: () -> Unit,
    onAppVersionClick: () -> Unit,
    onContactClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val currentOnLoginClick by rememberUpdatedState(onLoginClick)
    val snackbarHostState = rememberKoinSnackbarHostState()
    val loginMessage = stringResource(R.string.setting_snackbar_login)
    val loginActionLabel = stringResource(R.string.setting_snackbar_login_action)
    val passwordChangeLogValue = stringResource(R.string.setting_analytics_password_change_attempt)
    val isLoggedIn = remember(state.isLoggedIn) { state.isLoggedIn }
    val snackbarStyle = KoinSnackbarDefaults.koinSnackbarStyle(
        snackbarOutsidePadding = remember { PaddingValues(horizontal = 24.dp, vertical = 12.dp) },
        snackbarInnerPadding = remember { PaddingValues(vertical = 10.dp, horizontal = 20.dp) }
    )

    val loginSnackbarJob = remember { mutableStateOf<Job?>(null) }
    val showLoginSnackbar: () -> Unit = remember(snackbarHostState, loginMessage, loginActionLabel) {
        {
            if (loginSnackbarJob.value?.isActive != true) {
                loginSnackbarJob.value = scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = loginMessage,
                        actionLabel = loginActionLabel
                    )
                    if (result == KoinSnackbarResult.ActionPerformed) {
                        currentOnLoginClick()
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RebrandKoinTheme.colors.neutral0,
        snackbarHost = {
            // Scaffold already lifts the snackbar above the system bars,
            // so mark the insets as consumed to avoid applying them twice.
            KoinSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.consumeWindowInsets(WindowInsets.systemBars),
                snackbar = { snackbarData ->
                    KoinSnackbar(
                        snackbarData = snackbarData,
                        snackbarStyle = snackbarStyle
                    )
                }
            )
        },
        topBar = {
            KoinTopAppBar2(
                title = {
                    Text(
                        text = stringResource(R.string.setting_appbar_title),
                        style = RebrandKoinTheme.typography.medium16
                    )
                },
                onNavigationIconClick = onBackClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                SettingSectionTitle(text = stringResource(R.string.setting_title_normal))
                SettingItem(
                    text = stringResource(R.string.setting_item_profile),
                    showArrow = true,
                    onClick = {
                        EventLogger.logClickEvent(
                            EventAction.DA2,
                            AccountAnalyticsConstant.Label.ProfileEdit.ENTRY_FROM_ACCOUNT_CONFIG,
                            AccountAnalyticsConstant.Value.PROFILE_EDIT_ATTEMPT
                        )
                        if (isLoggedIn) onProfileClick() else showLoginSnackbar()
                    }
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_change_password),
                    showArrow = true,
                    onClick = {
                        EventLogger.logClickEvent(
                            EventAction.USER,
                            AnalyticsConstant.Label.HAMBURGER,
                            passwordChangeLogValue
                        )
                        if (isLoggedIn) onChangePasswordClick() else showLoginSnackbar()
                    }
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_notification),
                    showArrow = true,
                    dividerColor = RebrandKoinTheme.colors.neutral200,
                    onClick = {
                        EventLogger.logClickEvent(
                            EventAction.DA1,
                            DiningAnalyticsConstant.Label.NOTIFICATION_CONFIG_ENTRY,
                            DiningAnalyticsConstant.Value.NOTIFICATION_CONFIG
                        )
                        if (isLoggedIn) onNotificationClick() else showLoginSnackbar()
                    }
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_language),
                    trailingText = state.language?.let { stringResource(it.toNameRes()) },
                    showArrow = true,
                    dividerColor = RebrandKoinTheme.colors.neutral200,
                    onClick = onLanguageClick
                )

                SettingSectionTitle(text = stringResource(R.string.setting_title_service))
                SettingItem(
                    text = stringResource(R.string.setting_item_privacy_policy),
                    onClick = onPrivacyPolicyClick
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_koin_terms),
                    onClick = onKoinTermsClick
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_marketing_terms),
                    onClick = onMarketingTermsClick
                )
                SettingItem(
                    text = stringResource(R.string.setting_item_open_source_license),
                    onClick = onOpenSourceLicenseClick
                )
                SettingVersionItem(
                    versionState = state.versionState,
                    onClick = onAppVersionClick
                )
            }

            SettingItem(
                text = stringResource(R.string.setting_item_contact),
                dividerColor = Color.Transparent,
                onClick = onContactClick
            )
        }
    }
}

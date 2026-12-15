package `in`.koreatech.koin.feature.lostandfound.ui.report

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.analytics.LostAndFoundAnalyticsConstant
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarHost
import `in`.koreatech.koin.core.designsystem.component.snackbar.rememberKoinSnackbarHostState
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.lostandfound.R
import `in`.koreatech.koin.feature.lostandfound.ui.report.component.LostAndFoundReportContent
import `in`.koreatech.koin.feature.lostandfound.ui.report.component.lostAndFoundReportReasonList
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LostAndFoundReport(
    articleId: Int,
    onTopbarBackClick: () -> Unit = {},
    onSuccess: () -> Unit,
    viewModel: LostAndFoundReportViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    val uiState by viewModel.collectAsState()

    val snackbarHostState = rememberKoinSnackbarHostState()
    val scope = rememberCoroutineScope()
    val showSnackbar: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    viewModel.collectSideEffect {
        handleSideEffect(sideEffect = it, context = context, showSnackbar = showSnackbar, onSuccess = onSuccess)
    }

    RebrandKoinTheme {
        Scaffold(
            snackbarHost = { KoinSnackbarHost(hostState = snackbarHostState) },
            topBar = {
                KoinTopAppBar2(
                    title = {
                        Text(
                            text = stringResource(R.string.report_title)
                        )
                    },
                    onNavigationIconClick = onTopbarBackClick
                )
            },
            containerColor = RebrandKoinTheme.colors.neutral0
        ) { contentPadding ->
            LostAndFoundReportContent(
                modifier = Modifier
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
                itemList = lostAndFoundReportReasonList,
                selectedItemIndex = uiState.selectedReason,
                onSelectedItemChange = { index ->
                    viewModel.setReportReason(lostAndFoundReportReasonList[index])
                },
                otherReason = uiState.reportReasonDescription,
                onOtherReasonChange = {
                    viewModel.setReportReasonDescription(it)
                },
                onReport = {
                    EventLogger.logCustomEvent(
                        LostAndFoundAnalyticsConstant.EVENT_NAME,
                        LostAndFoundAnalyticsConstant.Category.SUBMIT,
                        LostAndFoundAnalyticsConstant.Label.REPORT_SUBMIT,
                        LostAndFoundAnalyticsConstant.Value.REPORT
                    )
                    viewModel.reportArticle(articleId)
                }
            )
        }
    }
}

fun handleSideEffect(
    sideEffect: LostAndFoundReportSideEffect,
    context: Context,
    showSnackbar: (String) -> Unit,
    onSuccess: () -> Unit
) {
    when (sideEffect) {
        is LostAndFoundReportSideEffect.ReportSuccess -> {
            onSuccess()
            Toast.makeText(
                context,
                context.getString(R.string.report_success),
                Toast.LENGTH_SHORT
            ).show()
        }

        is LostAndFoundReportSideEffect.ReportFailure -> {
            Timber.d("Failed to report article ${sideEffect.reason}")
            showSnackbar(context.getString(R.string.report_failed))
        }
    }
}

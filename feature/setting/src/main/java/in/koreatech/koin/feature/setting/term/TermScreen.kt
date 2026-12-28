package `in`.koreatech.koin.feature.setting.term

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.toast.ToastUtil
import `in`.koreatech.koin.feature.setting.R
import `in`.koreatech.koin.feature.setting.component.SettingSectionTitle
import `in`.koreatech.koin.feature.setting.component.TermContentItem
import `in`.koreatech.koin.feature.setting.component.TermHeaderItem
import `in`.koreatech.koin.feature.setting.component.TermIndexItem
import `in`.koreatech.koin.feature.setting.component.TermScrollToTopButton
import `in`.koreatech.koin.feature.setting.model.toNameRes
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private const val HEADER_COUNT = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TermViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    viewModel.collectSideEffect { sideEffect ->
        val message = when (sideEffect) {
            TermSideEffect.TypeRequired -> R.string.setting_term_type_required
            TermSideEffect.LoadFailed -> R.string.setting_term_load_failed
        }
        ToastUtil.getInstance().makeShort(message)
    }

    val termName = state.termType?.let { stringResource(it.toNameRes()) }.orEmpty()
    val headerCount = if (state.header != null) HEADER_COUNT else 0
    val contentStartIndex = headerCount + state.articles.size
    val onIndexClick: (Int) -> Unit = remember(contentStartIndex, listState) {
        { index ->
            scope.launch { listState.animateScrollToItem(contentStartIndex + index) }
        }
    }

    val onScrollToTopClick: () -> Unit = remember(listState) {
        { scope.launch { listState.animateScrollToItem(0) } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RebrandKoinTheme.colors.neutral0,
        floatingActionButton = {
            TermScrollToTopButton(onClick = onScrollToTopClick)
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
            SettingSectionTitle(text = termName)

            LazyColumn(state = listState) {
                state.header?.let { header ->
                    item(key = "header") {
                        TermHeaderItem(text = header)
                    }
                }
                itemsIndexed(
                    items = state.articles,
                    key = { index, _ -> "index_$index" }
                ) { index, article ->
                    TermIndexItem(
                        text = article.title,
                        onClick = { onIndexClick(index) }
                    )
                }
                itemsIndexed(
                    items = state.articles,
                    key = { index, _ -> "content_$index" }
                ) { _, article ->
                    TermContentItem(
                        title = article.title,
                        body = article.body
                    )
                }
            }
        }
    }
}

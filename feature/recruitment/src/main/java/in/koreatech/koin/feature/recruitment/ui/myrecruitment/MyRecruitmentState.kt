package `in`.koreatech.koin.feature.recruitment.ui.myrecruitment

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.feature.recruitment.ui.myrecruitment.model.MyRecruitmentPost
import `in`.koreatech.koin.feature.recruitment.ui.myrecruitment.model.RecruitmentFilterState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class MyRecruitmentState(
    val filter: RecruitmentFilterState = RecruitmentFilterState(),
    val loadState: LoadState = LoadState.Loading,
    val isLoadingMore: Boolean = false,
    val showCloseDialog: Boolean = false,
    val closeTargetPostId: Int? = null,
    val showFilterSheet: Boolean = false
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading || content?.isRefreshing == true
    val posts: ImmutableList<MyRecruitmentPost> get() = content?.posts ?: persistentListOf()
    val currentPage: Int get() = content?.currentPage ?: 1
    val totalPage: Int get() = content?.totalPage ?: 1

    internal val content: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    sealed interface LoadState {
        data object Loading : LoadState
        data class Loaded(
            val posts: ImmutableList<MyRecruitmentPost>,
            val currentPage: Int,
            val totalPage: Int,
            val isRefreshing: Boolean = false
        ) : LoadState
        data object Failed : LoadState
    }
}

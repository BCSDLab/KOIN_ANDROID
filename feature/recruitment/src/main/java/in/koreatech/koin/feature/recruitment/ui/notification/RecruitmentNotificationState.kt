package `in`.koreatech.koin.feature.recruitment.ui.notification

import `in`.koreatech.koin.feature.recruitment.ui.notification.model.RecruitmentNotification
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

internal data class RecruitmentNotificationState(
    val loadState: LoadState = LoadState.Init,
    val isLoadingMore: Boolean = false
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading
    val notifications: ImmutableList<RecruitmentNotification> get() = content?.notifications ?: persistentListOf()
    val currentPage: Int get() = content?.currentPage ?: 1
    val totalPage: Int get() = content?.totalPage ?: 1
    val content: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    sealed interface LoadState {
        data object Init : LoadState
        data object Loading : LoadState
        data class Loaded(
            val notifications: ImmutableList<RecruitmentNotification>,
            val unreadCount: Int,
            val currentPage: Int,
            val totalPage: Int
        ) : LoadState
        data object Failed : LoadState
    }
}

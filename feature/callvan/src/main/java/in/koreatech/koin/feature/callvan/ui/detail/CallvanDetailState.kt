package `in`.koreatech.koin.feature.callvan.ui.detail

import `in`.koreatech.koin.feature.callvan.ui.detail.model.CallvanDetailParticipantUiItem
import kotlinx.collections.immutable.ImmutableList

data class CallvanDetailState(
    val hasNewNotification: Boolean = false,
    val loadState: LoadState = LoadState.Init
) {
    val isLoading: Boolean
        get() = loadState == LoadState.Loading || detail?.isRefreshing == true

    internal val detail: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    sealed interface LoadState {
        data object Init : LoadState
        data object Loading : LoadState
        data class Loaded(
            val departure: String,
            val destination: String,
            val dateTime: String,
            val currentParticipants: Int,
            val maxParticipants: Int,
            val participants: ImmutableList<CallvanDetailParticipantUiItem>,
            val isRefreshing: Boolean = false
        ) : LoadState
        data object Failed : LoadState
    }
}

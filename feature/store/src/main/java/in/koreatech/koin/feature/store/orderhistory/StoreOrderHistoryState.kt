package `in`.koreatech.koin.feature.store.orderhistory

import `in`.koreatech.koin.feature.store.model.LocalOrderInProgress
import `in`.koreatech.koin.feature.store.orderhistory.model.OrderHistoryData
import `in`.koreatech.koin.feature.store.orderhistory.model.StoreOrderHistoryFilters

data class StoreOrderHistoryState(
    val loadState: LoadState = LoadState.Init,
    val isLoadingNextPage: Boolean = false,
    val showFilters: Boolean = false,
    val filters: StoreOrderHistoryFilters = StoreOrderHistoryFilters(),
    val isSearching: Boolean = false,
    val searchQuery: String = "",
    val selectedIndex: Int = 0,
    val orderInProgress: List<LocalOrderInProgress> = emptyList(),
    val isLoggedIn: Boolean = false,
    val currentPage: Int = 1,
    val showSignInDialog: Boolean = false,
    val cartItemCount: Int = 0
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isRefreshing == true

    val orderHistories: List<OrderHistoryData>
        get() = (loadState as? LoadState.Loaded)?.orderHistories.orEmpty()

    val totalPage: Int
        get() = (loadState as? LoadState.Loaded)?.totalPage ?: Int.MAX_VALUE

    sealed interface LoadState {
        data object Init : LoadState

        data object Loading : LoadState

        data class Loaded(
            val orderHistories: List<OrderHistoryData>,
            val totalPage: Int,
            val isRefreshing: Boolean = false
        ) : LoadState

        data object Failed : LoadState
    }

    internal fun startLoading(): LoadState = when (val current = loadState) {
        is LoadState.Loaded -> if (current.isRefreshing) current else current.copy(isRefreshing = true)
        else -> LoadState.Loading
    }

    internal fun finishLoading(emptyState: LoadState): LoadState = when (val current = loadState) {
        is LoadState.Loaded -> if (current.isRefreshing) current.copy(isRefreshing = false) else current
        else -> emptyState
    }
}

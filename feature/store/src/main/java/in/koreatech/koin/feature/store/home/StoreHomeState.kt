package `in`.koreatech.koin.feature.store.home

import `in`.koreatech.koin.feature.store.enums.MinimumPriceOption
import `in`.koreatech.koin.feature.store.enums.OrderOption
import `in`.koreatech.koin.feature.store.enums.StoreFilter
import `in`.koreatech.koin.feature.store.model.LocalOrderInProgress
import `in`.koreatech.koin.feature.store.model.LocalShop
import `in`.koreatech.koin.feature.store.model.LocalStoreCategories
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class StoreHomeState(
    val loadState: LoadState = LoadState.Loading,
    val categoryId: Int = -1,
    val storeCategories: ImmutableList<LocalStoreCategories> = persistentListOf(),
    val showOrderOptions: Boolean = false,
    val showMinimumPriceOptions: Boolean = false,
    val selectedOrderOption: OrderOption = OrderOption.NONE,
    val selectedStoreFilter: ImmutableList<StoreFilter> = persistentListOf(StoreFilter.IS_OPEN),
    val selectedMinimumPriceOption: MinimumPriceOption = MinimumPriceOption.ALL,
    val cartItemCount: Int = 0,
    val isLoggedIn: Boolean = false,
    val showSignInDialog: Boolean = false,
    val orderInProgress: LocalOrderInProgress? = null
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isRefreshing == true

    val orderableShops: ImmutableList<LocalShop>
        get() = (loadState as? LoadState.Loaded)?.orderableShops ?: persistentListOf()

    sealed interface LoadState {
        data object Init : LoadState

        data object Loading : LoadState

        data class Loaded(
            val orderableShops: ImmutableList<LocalShop>,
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

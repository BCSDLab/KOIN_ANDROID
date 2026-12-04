package `in`.koreatech.koin.feature.store.origin

import `in`.koreatech.koin.feature.store.model.StoreDescriptionModel

data class ShopOriginState(
    val cartItemCount: Int = 0,
    val isOrderableShop: Boolean = true,
    val loadState: LoadState = LoadState.Loading,
    val isLoggedIn: Boolean = false
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isRefreshing == true

    val shopDescription: StoreDescriptionModel
        get() = (loadState as? LoadState.Loaded)?.shopDescription ?: emptyShopDescription

    sealed interface LoadState {
        data object Init : LoadState

        data object Loading : LoadState

        data class Loaded(
            val shopDescription: StoreDescriptionModel,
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

private val emptyShopDescription = StoreDescriptionModel.empty()

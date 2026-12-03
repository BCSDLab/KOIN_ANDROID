package `in`.koreatech.koin.feature.store.model

import `in`.koreatech.koin.domain.model.cart.CartType
import `in`.koreatech.koin.domain.model.cart.CartValidate
import `in`.koreatech.koin.domain.model.store.Cart
import `in`.koreatech.koin.feature.store.enums.CartValidation

data class CartState(
    val isValidateCart: CartValidate = CartValidate.Empty,
    val cartValidation: CartValidation = CartValidation.NONE,
    val showDeleteDialog: Boolean = false,
    val minimumOrderAmount: Int = 0,
    val loadState: LoadState = LoadState.Init,
    val isLoggedIn: Boolean = false
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isBusy == true

    val cart: Cart
        get() = (loadState as? LoadState.Loaded)?.cart ?: Cart.Empty

    val cartType: CartType
        get() = (loadState as? LoadState.Loaded)?.cartType ?: CartType.DELIVERY

    sealed interface LoadState {
        data object Init : LoadState

        data object Loading : LoadState

        data class Loaded(
            val cart: Cart,
            val cartType: CartType,
            val isBusy: Boolean = false
        ) : LoadState

        data object Failed : LoadState
    }

    internal fun startLoading(): LoadState = when (val current = loadState) {
        is LoadState.Loaded -> if (current.isBusy) current else current.copy(isBusy = true)
        else -> LoadState.Loading
    }

    internal fun finishLoading(emptyState: LoadState): LoadState = when (val current = loadState) {
        is LoadState.Loaded -> if (current.isBusy) current.copy(isBusy = false) else current
        else -> emptyState
    }

    val totalItemCount: Int
        get() = cart.items.sumOf { it.quantity }
}

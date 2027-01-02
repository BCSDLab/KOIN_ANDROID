package `in`.koreatech.koin.feature.store.cartadd

import android.os.Parcelable
import `in`.koreatech.koin.feature.store.enums.CartError
import `in`.koreatech.koin.feature.store.model.LocalAddCartItemOption
import `in`.koreatech.koin.feature.store.model.LocalShopMenuOptionGroup
import `in`.koreatech.koin.feature.store.model.LocalShopPrice
import kotlinx.parcelize.Parcelize

@Parcelize
data class CartAddState(
    val loadState: LoadState = LoadState.Init,
    val orderableShopId: Int = -1,
    val orderableShopMenuId: Int = -1,
    val orderableShopMenuPriceId: Int = -1,
    val orderableShopMenuOptionIds: List<LocalAddCartItemOption> = emptyList(),
    val options: List<LocalShopMenuOptionGroup> = emptyList(),
    val cartItemCount: Int = 0,
    val error: CartError = CartError.NONE,
    val showErrorDialog: Boolean = false,
    val quantity: Int = 1,
    val isLoggedIn: Boolean = false,
    val showSignInDialog: Boolean = false
) : Parcelable {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isBusy == true

    val menuName: String
        get() = (loadState as? LoadState.Loaded)?.menuName.orEmpty()

    val menuDescription: String
        get() = (loadState as? LoadState.Loaded)?.menuDescription.orEmpty()

    val menuImageUrls: List<String>
        get() = (loadState as? LoadState.Loaded)?.menuImageUrls.orEmpty()

    val prices: List<LocalShopPrice>
        get() = (loadState as? LoadState.Loaded)?.prices.orEmpty()

    sealed interface LoadState : Parcelable {
        @Parcelize
        data object Init : LoadState

        @Parcelize
        data object Loading : LoadState

        @Parcelize
        data class Loaded(
            val menuName: String,
            val menuDescription: String,
            val menuImageUrls: List<String>,
            val prices: List<LocalShopPrice>,
            val isBusy: Boolean = false
        ) : LoadState

        @Parcelize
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

    val price: Int
        get() = (
            (prices.firstOrNull { it.id == orderableShopMenuPriceId }?.price ?: 0) + options.sumOf { optionGroup ->
                optionGroup.options.filter { it.optionSelected }.sumOf { it.price }
            }
            ) * quantity

    val isButtonEnabled: Boolean
        get() = options.all { optionGroup ->
            optionGroup.minSelect <= optionGroup.options.count { it.optionSelected } &&
                optionGroup.maxSelect >= optionGroup.options.count { it.optionSelected }
        } &&
            orderableShopMenuPriceId != -1
}

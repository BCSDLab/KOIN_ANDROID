package `in`.koreatech.koin.feature.store.detail

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.domain.model.cart.CartType
import `in`.koreatech.koin.domain.model.store.Cart
import `in`.koreatech.koin.domain.model.store.StoreReview
import `in`.koreatech.koin.feature.store.enums.CartValidation
import `in`.koreatech.koin.feature.store.model.MenuCategoryModel
import `in`.koreatech.koin.feature.store.model.OwnerInfoModel
import `in`.koreatech.koin.feature.store.model.ShopInfoModel
import `in`.koreatech.koin.feature.store.model.StoreDescriptionModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class StoreDetailState(
    val store: ShopInfoModel = ShopInfoModel.empty(),
    val isOrderableShop: Boolean = true,
    val categories: ImmutableList<MenuCategoryModel> = persistentListOf(),
    val storeReview: StoreReview = StoreReview.empty(),
    val selectedCategoryId: Int = 0,
    val isLogin: Boolean = false,
    val loadState: LoadState = LoadState.Loading,
    val storeId: Int = -1,
    val cartItemCount: Int = 0,
    val showSignInDialog: Boolean = false,
    val minimumOrderAmount: Int = 0,
    val cart: Cart = Cart.Empty,
    val cartType: CartType = CartType.DELIVERY,
    val cartValidation: CartValidation = CartValidation.NONE,
    val showCallDialog: Boolean = false,
    val showImageDialog: Boolean = false,
    val noticePreview: String? = null
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isBusy == true

    val shopDescription: StoreDescriptionModel
        get() = (loadState as? LoadState.Loaded)?.shopDescription ?: emptyShopDescription

    sealed interface LoadState {
        data object Init : LoadState

        data object Loading : LoadState

        data class Loaded(
            val shopDescription: StoreDescriptionModel,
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
}

private val emptyShopDescription = StoreDescriptionModel.empty()

fun OwnerInfoModel?.hasAnyInfo(): Boolean {
    return this?.let {
        it.name != null ||
            it.shopName != null ||
            it.address != null ||
            it.companyRegistrationNumber != null
    } ?: false
}

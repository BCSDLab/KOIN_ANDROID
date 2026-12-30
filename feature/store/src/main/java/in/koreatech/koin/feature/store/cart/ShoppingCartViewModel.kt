package `in`.koreatech.koin.feature.store.cart

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.error.store.KoinStoreException
import `in`.koreatech.koin.domain.model.cart.CartType
import `in`.koreatech.koin.domain.model.store.Cart
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.usecase.cart.CartMenuQuantityUseCase
import `in`.koreatech.koin.domain.usecase.cart.DeleteCartMenuItemUseCase
import `in`.koreatech.koin.domain.usecase.cart.ResetCartUseCase
import `in`.koreatech.koin.domain.usecase.store.GetCartItemUseCase
import `in`.koreatech.koin.domain.usecase.store.GetCartSummaryUseCase
import `in`.koreatech.koin.domain.usecase.store.ValidateCartItemsUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.store.enums.CartValidation
import `in`.koreatech.koin.feature.store.model.CartState
import `in`.koreatech.koin.feature.store.model.CartState.LoadState
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.annotation.OrbitExperimental
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.syntax.simple.subIntent
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
@OptIn(OrbitExperimental::class)
class ShoppingCartViewModel @Inject constructor(
    private val getCartItemUseCase: GetCartItemUseCase,
    private val validateCartItemsUseCase: ValidateCartItemsUseCase,
    private val cartMenuQuantityUseCase: CartMenuQuantityUseCase,
    private val getCartSummaryUseCase: GetCartSummaryUseCase,
    private val deleteCartMenuItemUseCase: DeleteCartMenuItemUseCase,
    private val resetCartUseCase: ResetCartUseCase,
    private val getUserStatusUseCase: GetUserStatusUseCase
) : ViewModel(),
    ContainerHost<CartState, Unit> {
    override val container =
        container<CartState, Unit>(CartState())

    init {
        getUserType()
    }

    private fun getUserType() = intent {
        getUserStatusUseCase().collect {
            when (it) {
                is User.Student,
                is User.General -> {
                    fetchCart(CartType.DELIVERY)
                    reduce {
                        state.copy(isLoggedIn = true)
                    }
                }
                is User.Anonymous -> {
                    reduce {
                        state.copy(isLoggedIn = false)
                    }
                }
            }
        }
    }

    fun getCart(type: CartType): Job = intent {
        fetchCart(type)
    }

    private suspend fun fetchCart(type: CartType): Unit = subIntent {
        reduce { state.copy(loadState = state.startLoading()) }
        getCartItemUseCase(type.name).onSuccess {
            reduce { state.copy(loadState = LoadState.Loaded(it, type)) }
        }.onFailure {
            reduce { state.copy(loadState = state.finishLoading(LoadState.Failed)) }
            when (it) {
                is KoinStoreException.ShopNotDeliverableException -> fetchCart(CartType.TAKE_OUT)
                is KoinStoreException.ShopNotTakeoutAvailableException -> fetchCart(CartType.TAKE_OUT)
            }
        }
    }

    fun getCartValidate() = intent {
        validateCart()
    }

    private suspend fun validateCart() = subIntent {
        reduce { state.copy(loadState = state.startLoading()) }
        validateCartItemsUseCase(state.cartType.name).onSuccess {
            reduce {
                state.copy(
                    loadState = state.finishLoading(LoadState.Init),
                    cartValidation = CartValidation.VALID
                )
            }
            fetchCartSummary()
        }.onFailure {
            reduce {
                state.copy(
                    cartValidation = when (it) {
                        is KoinStoreException.OrderAmountBelowMinimumException -> CartValidation.AMOUNT_NOT_ENOUGH
                        is KoinStoreException.CartNotFoundException -> CartValidation.CART_NOT_FOUND
                        is KoinStoreException.ShopClosedException -> CartValidation.NOT_OPERATING
                        else -> CartValidation.NONE
                    },
                    loadState = state.finishLoading(LoadState.Init)
                )
            }
        }
    }

    private suspend fun fetchCartSummary() = subIntent {
        if (state.cart.orderableShopId == null) return@subIntent
        getCartSummaryUseCase(state.cart.orderableShopId!!).onSuccess {
            reduce {
                state.copy(
                    minimumOrderAmount = it.shopMinimumOrderAmount,
                    loadState = state.finishLoading(LoadState.Init)
                )
            }
        }.onFailure {
            reduce {
                state.copy(
                    loadState = state.finishLoading(LoadState.Failed)
                )
            }
        }
    }

    fun resetCartValidation() = blockingIntent {
        reduce {
            state.copy(cartValidation = CartValidation.NONE)
        }
    }

    fun modifyCartMenuQuantity(cartMenuItemId: Int, quantity: Int) = intent {
        reduce {
            state.copy(loadState = state.startLoading())
        }
        cartMenuQuantityUseCase(cartMenuItemId, quantity).catch {
            Timber.e(it)
            reduce { state.copy(loadState = state.finishLoading(LoadState.Init)) }
        }.collect {
            reduce {
                val loaded = state.loadState as? LoadState.Loaded
                    ?: return@reduce state.copy(loadState = LoadState.Init)
                state.copy(
                    loadState = loaded.copy(
                        isBusy = false,
                        cart = loaded.cart.copy(
                            items = loaded.cart.items.map { menuItem ->
                                if (menuItem.cartMenuItemId == cartMenuItemId) {
                                    menuItem.copy(quantity = quantity)
                                } else {
                                    menuItem
                                }
                            }
                        )
                    )
                )
            }
            fetchCart(state.cartType)
        }
    }

    fun deleteCartMenuItem(cartMenuItemId: Int) = intent {
        deleteCartMenuItemUseCase(cartMenuItemId).catch {
            Timber.e(it)
        }.collect {
            reduce {
                state.copy(
                    loadState = state.loadState.updateCart { cart ->
                        cart.copy(items = cart.items.filter { it.cartMenuItemId != cartMenuItemId })
                    }
                )
            }
            fetchCart(state.cartType)
        }
    }

    fun resetCart() = intent {
        resetCartUseCase().catch {
            Timber.e(it)
        }.collect {
            reduce {
                state.copy(
                    loadState = state.loadState.updateCart { cart ->
                        cart.copy(
                            items = emptyList(),
                            itemsAmount = 0,
                            deliveryFee = 0,
                            totalAmount = 0,
                            finalPaymentAmount = 0
                        )
                    }
                )
            }
        }
    }

    fun setShowDeleteDialog(isVisible: Boolean) = blockingIntent {
        reduce { state.copy(showDeleteDialog = isVisible) }
    }

    private inline fun LoadState.updateCart(transform: (Cart) -> Cart): LoadState {
        val loaded = this as? LoadState.Loaded ?: return this
        return loaded.copy(cart = transform(loaded.cart))
    }
}

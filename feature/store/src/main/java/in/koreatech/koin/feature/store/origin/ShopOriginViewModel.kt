package `in`.koreatech.koin.feature.store.origin

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.util.fullNameRes
import `in`.koreatech.koin.core.util.toDayOfWeekOrNull
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.usecase.orderShop.GetOrderShopOriginInfoUseCase
import `in`.koreatech.koin.domain.usecase.store.GetCartItemsCountUseCase
import `in`.koreatech.koin.domain.usecase.store.GetStoreWithMenuV2UseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.store.model.DeliveryTipModel
import `in`.koreatech.koin.feature.store.model.OriginModel
import `in`.koreatech.koin.feature.store.model.OwnerInfoModel
import `in`.koreatech.koin.feature.store.model.StoreDescriptionModel
import `in`.koreatech.koin.feature.store.navigation.IS_ORDERABLE_SHOP
import `in`.koreatech.koin.feature.store.navigation.STORE_ID
import `in`.koreatech.koin.feature.store.origin.ShopOriginState.LoadState
import javax.inject.Inject
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.annotation.OrbitExperimental
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.syntax.simple.subIntent
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
@OptIn(OrbitExperimental::class)
class ShopOriginViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getCartItemsCountUseCase: GetCartItemsCountUseCase,
    private val getOrderShopOriginInfoUseCase: GetOrderShopOriginInfoUseCase,
    private val getUserStatusUseCase: GetUserStatusUseCase,
    private val getStoreWithMenuV2UseCase: GetStoreWithMenuV2UseCase
) : ViewModel(),
    ContainerHost<ShopOriginState, Unit> {
    override val container = container<ShopOriginState, Unit>(ShopOriginState()) {
        val storeId = savedStateHandle.get<Int>(STORE_ID)
        val isOrderableShop = savedStateHandle.get<Boolean>(IS_ORDERABLE_SHOP) ?: true
        checkNotNull(storeId)

        intent {
            reduce {
                state.copy(
                    isOrderableShop = isOrderableShop
                )
            }
            if (isOrderableShop) {
                fetchOrderStoreNotice(storeId)
            } else {
                fetchShopInfo(storeId)
            }
        }
    }

    init {
        getUserType()
    }

    private fun getUserType() = intent {
        getUserStatusUseCase().collect {
            when (it) {
                is User.Student,
                is User.General -> {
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

    fun getCartItemsCount() = intent {
        reduce {
            state.copy(loadState = state.startLoading())
        }
        getCartItemsCountUseCase().onSuccess { count ->
            reduce {
                state.copy(
                    cartItemCount = count.totalQuantity,
                    loadState = state.finishLoading(LoadState.Init)
                )
            }
        }.onFailure {
            reduce {
                state.copy(loadState = state.finishLoading(LoadState.Failed))
            }
        }
    }

    private suspend fun fetchOrderStoreNotice(id: Int) = subIntent {
        getOrderShopOriginInfoUseCase(id).onSuccess { result ->
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(
                        StoreDescriptionModel(
                            id = id,
                            storeName = result.name,
                            address = result.address,
                            description = result.introduction,
                            notice = result.notice,
                            phone = result.phone ?: "",
                            openTime = result.openTime,
                            closeTime = result.closeTime,
                            closedDayResIds = result.closedDays.mapNotNull { it.toDayOfWeekOrNull()?.fullNameRes() },
                            deliveryTips = result.deliveryTips.map { tips ->
                                DeliveryTipModel(
                                    fromAmount = tips.fromAmount,
                                    toAmount = tips.toAmount,
                                    fee = tips.feel
                                )
                            },
                            origins = result.origins.map { origin ->
                                listOf(
                                    OriginModel(
                                        ingredients = origin.ingredient,
                                        origin = origin.origin
                                    )
                                )
                            }.firstOrNull() ?: listOf(OriginModel.empty()),
                            ownerInfo = OwnerInfoModel(
                                result.ownerInfo.name ?: "",
                                result.ownerInfo.shopName ?: "",
                                result.address,
                                result.ownerInfo.companyRegistrationNumber ?: ""
                            )
                        )
                    )
                )
            }
        }.onFailure {
            reduce { state.copy(loadState = state.finishLoading(LoadState.Failed)) }
        }
    }

    private suspend fun fetchShopInfo(id: Int) = subIntent {
        getStoreWithMenuV2UseCase(id).onSuccess { result ->
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(
                        StoreDescriptionModel(
                            id = id,
                            storeName = result.name,
                            address = result.address ?: "",
                            description = result.description,
                            notice = null,
                            phone = result.phone,
                            openTime = result.openTime,
                            closeTime = result.closeTime,
                            closedDayResIds = emptyList(),
                            deliveryTips = DeliveryTipModel(
                                fromAmount = 0,
                                toAmount = null,
                                fee = result.deliveryPrice
                            ).let { listOf(it) },
                            origins = null,
                            ownerInfo = null
                        )
                    )
                )
            }
        }.onFailure {
            reduce { state.copy(loadState = state.finishLoading(LoadState.Failed)) }
        }
    }
}

package `in`.koreatech.koin.feature.store.orderhistory

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.usecase.store.GetCartItemsCountUseCase
import `in`.koreatech.koin.domain.usecase.store.GetHistoryRelatedUseCase
import `in`.koreatech.koin.domain.usecase.store.GetOrderInProgressUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.store.model.toLocalOrderInProgress
import `in`.koreatech.koin.feature.store.orderhistory.StoreOrderHistoryState.LoadState
import `in`.koreatech.koin.feature.store.orderhistory.model.StoreOrderHistoryFilters
import `in`.koreatech.koin.feature.store.orderhistory.model.toOrderHistoryData
import javax.inject.Inject
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class StoreOrderHistoryViewModel @Inject constructor(
    private val getHistoryRelatedUseCase: GetHistoryRelatedUseCase,
    private val getOrderInProgressUseCase: GetOrderInProgressUseCase,
    private val getUserStatusUseCase: GetUserStatusUseCase,
    private val getCartItemsCountUseCase: GetCartItemsCountUseCase
) : ViewModel(),
    ContainerHost<StoreOrderHistoryState, StoreOrderHistorySideEffect> {
    override val container = container<StoreOrderHistoryState, StoreOrderHistorySideEffect>(StoreOrderHistoryState())

    init {
        getUserType()
    }

    fun getUserType() = intent {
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

    fun getOrderHistories() = intent {
        if (state.isLoadingNextPage || state.isLoading) return@intent
        reduce {
            state.copy(loadState = state.startLoading())
        }
        getHistoryRelatedUseCase(
            page = 1,
            period = state.filters.orderHistoryPeriod?.name ?: "NONE",
            status = state.filters.orderStatusFilter?.name ?: "NONE",
            type = state.filters.orderType?.name ?: "NONE",
            query = state.searchQuery
        ).onSuccess {
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(
                        orderHistories = it.orders.map { it.toOrderHistoryData() },
                        totalPage = Int.MAX_VALUE // Reset total page to Int.MAX_VALUE if filters or query change
                    )
                )
            }
        }.onFailure {
            reduce {
                state.copy(loadState = state.finishLoading(LoadState.Failed))
            }
        }
    }

    fun getMoreOrderHistories() = intent {
        if (state.isLoadingNextPage || state.isLoading) return@intent
        reduce {
            state.copy(isLoadingNextPage = true)
        }
        getHistoryRelatedUseCase(
            page = state.currentPage,
            period = state.filters.orderHistoryPeriod?.name ?: "NONE",
            status = state.filters.orderStatusFilter?.name ?: "NONE",
            type = state.filters.orderType?.name ?: "NONE",
            query = state.searchQuery
        ).onSuccess {
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(
                        orderHistories = state.orderHistories + it.orders.map { it.toOrderHistoryData() },
                        totalPage = it.totalPage,
                        isRefreshing = state.isLoading
                    ),
                    currentPage = it.currentPage,
                    isLoadingNextPage = false
                )
            }
        }.onFailure {
            reduce {
                state.copy(isLoadingNextPage = false)
            }
        }
    }

    fun getOrderInProgress() = intent {
        getOrderInProgressUseCase().onSuccess {
            reduce {
                state.copy(
                    orderInProgress = it.map { it.toLocalOrderInProgress() }
                )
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

    fun navigateToCart() = intent {
        if (state.isLoggedIn) {
            postSideEffect(StoreOrderHistorySideEffect.NavigateToCart)
        } else {
            reduce {
                state.copy(showSignInDialog = true)
            }
        }
    }

    fun updateShowFilters(showFilters: Boolean) = intent {
        reduce {
            state.copy(
                showFilters = showFilters
            )
        }
    }

    fun updateFilters(filters: StoreOrderHistoryFilters) = intent {
        reduce {
            state.copy(
                filters = filters
            )
        }
    }

    fun updateIsSearching(isSearching: Boolean) = blockingIntent {
        reduce {
            state.copy(
                isSearching = isSearching
            )
        }
    }

    fun updateSearchQuery(searchQuery: String) = blockingIntent {
        reduce {
            state.copy(
                searchQuery = searchQuery
            )
        }
    }

    fun requestNextPage() = blockingIntent {
        if (state.currentPage >= state.totalPage || state.isLoadingNextPage || state.isLoading) return@blockingIntent
        reduce {
            state.copy(
                currentPage = state.currentPage + 1
            )
        }
    }

    fun updateSelectedTab(selectedIndex: Int) = blockingIntent {
        reduce {
            state.copy(
                selectedIndex = selectedIndex
            )
        }
    }

    fun updateShowSignInDialog(showSignInDialog: Boolean) = blockingIntent {
        reduce {
            state.copy(
                showSignInDialog = showSignInDialog
            )
        }
    }
}

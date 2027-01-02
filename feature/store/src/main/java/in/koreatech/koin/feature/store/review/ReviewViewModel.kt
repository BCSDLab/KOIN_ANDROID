package `in`.koreatech.koin.feature.store.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.usecase.store.DeleteReviewUseCase
import `in`.koreatech.koin.domain.usecase.store.GetStoreReviewUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.store.model.StoreNavigationData
import `in`.koreatech.koin.feature.store.model.StoreNavigationDataType
import `in`.koreatech.koin.feature.store.navigation.StoreReviewNavType
import `in`.koreatech.koin.feature.store.review.ReviewState.LoadState
import `in`.koreatech.koin.feature.store.review.model.ReviewOrderOption
import `in`.koreatech.koin.feature.store.review.model.toLocalReviewContent
import `in`.koreatech.koin.feature.store.review.model.toLocalReviewRatings
import javax.inject.Inject
import kotlin.reflect.typeOf
import kotlinx.collections.immutable.toImmutableList
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.annotation.OrbitExperimental
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.syntax.simple.subIntent
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
@OptIn(OrbitExperimental::class)
class ReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getStoreReviewUseCase: GetStoreReviewUseCase,
    private val deleteReviewUseCase: DeleteReviewUseCase,
    private val getUserStatusUseCase: GetUserStatusUseCase
) : ViewModel(),
    ContainerHost<ReviewState, ReviewSideEffect> {
    override val container = container<ReviewState, ReviewSideEffect>(ReviewState()) {
        val route = savedStateHandle.toRoute<StoreReviewNavType.StoreReviewHome>(
            typeMap = mapOf(typeOf<StoreNavigationData>() to StoreNavigationDataType)
        )

        blockingIntent {
            reduce {
                state.copy(
                    storeNavigationData = route.storeNavigationData,
                    storeName = route.storeName
                )
            }
        }
    }

    init {
        fetchReviews()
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

    fun showReviewOrderOptionChooser() = intent {
        reduce {
            state.copy(
                orderOption = state.orderOption.copy(
                    showOrderOptionChooser = true
                )
            )
        }
    }

    fun hideReviewOrderOptionChooser() = intent {
        reduce {
            state.copy(
                orderOption = state.orderOption.copy(
                    showOrderOptionChooser = false
                )
            )
        }
    }

    fun showSignInDialog() = intent {
        reduce { state.copy(showSignInDialog = true) }
    }

    fun hideSignInDialog() = intent {
        reduce { state.copy(showSignInDialog = false) }
    }

    fun setReviewOrderOption(reviewOrderOption: ReviewOrderOption) = intent {
        reduce {
            state.copy(
                orderOption = ReviewState.OrderOption(
                    showOrderOptionChooser = false,
                    reviewOrderOption = reviewOrderOption
                )
            )
        }
    }

    fun setFilterMyReview(filterMyReview: Boolean) = intent {
        reduce {
            state.copy(
                filterMyReview = filterMyReview
            )
        }
    }

    fun orderReviews(reviewOrderOption: ReviewOrderOption) = intent {
        reduce {
            val loaded = state.loadState as? LoadState.Loaded ?: return@reduce state
            val sorted = loaded.copy(
                reviews = when (reviewOrderOption) {
                    ReviewOrderOption.RECENT -> loaded.reviews.sortedByDescending { it.createdAt }
                    ReviewOrderOption.LEAST_RECENT -> loaded.reviews.sortedBy { it.createdAt }
                    ReviewOrderOption.HIGHER_RATING -> loaded.reviews.sortedByDescending { it.rating }
                    ReviewOrderOption.LOWER_RATING -> loaded.reviews.sortedBy { it.rating }
                }.toImmutableList()
            )
            state.copy(loadState = sorted)
        }
    }

    fun fetchReviews() = intent {
        fetchReviewsInternal()
    }

    private suspend fun fetchReviewsInternal() = subIntent {
        reduce {
            state.copy(loadState = state.startLoading())
        }
        getStoreReviewUseCase(shopId = state.storeNavigationData.shopId).onSuccess { data ->
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(
                        reviewRatings = data.toLocalReviewRatings(),
                        reviews = data.reviews.map { it.toLocalReviewContent() }.toImmutableList()
                    )
                )
            }
        }.onFailure {
            Timber.e(it)
            reduce { state.copy(loadState = state.finishLoading(LoadState.Failed)) }
        }
    }

    fun showDeleteDialog(reviewId: Int) = intent {
        reduce { state.copy(showDeleteDialog = ReviewState.DeleteDialogState.Show(reviewId)) }
    }

    fun hideDeleteDialog() = intent {
        reduce { state.copy(showDeleteDialog = ReviewState.DeleteDialogState.Hide) }
    }

    fun deleteReview(reviewId: Int) = intent {
        reduce { state.copy(loadState = state.startLoading()) }
        reduce { state.copy(showDeleteDialog = ReviewState.DeleteDialogState.Hide) }
        deleteReviewUseCase(reviewId, state.storeNavigationData.shopId).onSuccess {
            fetchReviewsInternal()
            postSideEffect(ReviewSideEffect.ReviewDeleted)
            reduce { state.copy(loadState = state.finishLoading(LoadState.Init)) }
        }.onFailure {
            Timber.e(it)
            reduce { state.copy(loadState = state.finishLoading(LoadState.Init)) }
        }
    }
}

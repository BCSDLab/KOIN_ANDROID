package `in`.koreatech.koin.feature.store.review

import `in`.koreatech.koin.feature.store.model.StoreNavigationData
import `in`.koreatech.koin.feature.store.review.model.LocalReviewContent
import `in`.koreatech.koin.feature.store.review.model.LocalReviewRatings
import `in`.koreatech.koin.feature.store.review.model.ReviewOrderOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
data class ReviewState(
    val loadState: LoadState = LoadState.Init,
    val storeNavigationData: StoreNavigationData = StoreNavigationData(-1, -1, false),
    val storeName: String = "",
    val orderOption: OrderOption = OrderOption(),
    val showDeleteDialog: DeleteDialogState = DeleteDialogState.Hide,
    val filterMyReview: Boolean = false,
    val isLoggedIn: Boolean = false,
    val showSignInDialog: Boolean = false
) {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || (loadState as? LoadState.Loaded)?.isBusy == true

    val reviewRatings: LocalReviewRatings
        get() = (loadState as? LoadState.Loaded)?.reviewRatings ?: emptyReviewRatings

    val reviews: ImmutableList<LocalReviewContent>
        get() = (loadState as? LoadState.Loaded)?.reviews ?: persistentListOf()

    @Serializable
    sealed interface LoadState {
        @Serializable
        data object Init : LoadState

        @Serializable
        data object Loading : LoadState

        @Serializable
        data class Loaded(
            val reviewRatings: LocalReviewRatings,
            val reviews: ImmutableList<LocalReviewContent>,
            val isBusy: Boolean = false
        ) : LoadState

        @Serializable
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

    @Serializable
    data class OrderOption(
        val showOrderOptionChooser: Boolean = false,
        val reviewOrderOption: ReviewOrderOption = ReviewOrderOption.RECENT
    )

    @Serializable
    sealed class DeleteDialogState {
        data object Hide : DeleteDialogState()
        data class Show(val reviewId: Int) : DeleteDialogState()
    }
}

private val emptyReviewRatings = LocalReviewRatings.empty()

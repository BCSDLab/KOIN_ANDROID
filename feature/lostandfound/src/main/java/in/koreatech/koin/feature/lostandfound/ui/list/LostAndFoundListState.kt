package `in`.koreatech.koin.feature.lostandfound.ui.list

import android.os.Parcelable
import `in`.koreatech.koin.feature.lostandfound.enums.LostAndFoundFilterType.AuthorFilterType
import `in`.koreatech.koin.feature.lostandfound.enums.LostAndFoundFilterType.CategoryFilterType
import `in`.koreatech.koin.feature.lostandfound.enums.LostAndFoundFilterType.FoundFilterType
import `in`.koreatech.koin.feature.lostandfound.enums.LostAndFoundFilterType.LostOrFoundFilterType
import `in`.koreatech.koin.feature.lostandfound.model.LostAndFoundItemState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.parcelize.Parcelize

@Parcelize
data class LostAndFoundListState(
    val loadState: LoadState = LoadState.Init,
    val isLoggedIn: Boolean = false,
    val showFilterLoginDialog: Boolean = false,
    val showWriteLoginDialog: Boolean = false,
    val showFilterBottomSheet: Boolean = false,
    val showWriteBottomSheet: Boolean = false,
    val searchQuery: String = "",
    val categoryFilterType: ImmutableList<CategoryFilterType> = persistentListOf(CategoryFilterType.ALL),
    val lostOrFoundFilterType: LostOrFoundFilterType = LostOrFoundFilterType.ALL,
    val foundFilterType: FoundFilterType = FoundFilterType.ALL,
    val authorFilterType: AuthorFilterType = AuthorFilterType.ALL,
    val searchedArticlesCurrentPage: Int = 1,
    val searchedArticlesTotalPage: Int = 1,
    val isLoadingMoreArticles: Boolean = false,
    val hasMoreArticles: Boolean = true,
    val keywords: ImmutableList<String> = persistentListOf(),
    val selectedKeywordIndex: Int = 0
) : Parcelable {
    internal val loaded: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    val isLoading: Boolean get() = loadState is LoadState.Loading || loaded?.isRefreshing == true
    val isFirstPageLoading: Boolean get() = loadState is LoadState.Init || isLoading
    val searchedArticles: ImmutableList<LostAndFoundItemState> get() = loaded?.articles ?: persistentListOf()

    sealed interface LoadState : Parcelable {
        @Parcelize
        object Init : LoadState

        @Parcelize
        object Loading : LoadState

        @Parcelize
        data class Loaded(
            val articles: ImmutableList<LostAndFoundItemState>,
            val isRefreshing: Boolean = false
        ) : LoadState

        @Parcelize
        object Failed : LoadState
    }
}

package `in`.koreatech.koin.feature.club.ui.clublist

import android.os.Parcelable
import `in`.koreatech.koin.feature.club.model.ClubSort
import `in`.koreatech.koin.feature.club.model.ParcelizeClubItem
import kotlinx.parcelize.Parcelize

@Parcelize
data class ClubListState(
    val isInitialized: Boolean = false,
    val loadState: LoadState = LoadState.Init,
    val categoryId: Int? = null,
    val isRecruiting: Boolean = false,
    val sortType: ClubSort = if (isRecruiting) ClubSort.RECRUITMENT_UPDATED_DESC else ClubSort.CREATED_AT_ASC,
    val isDropdownExpanded: Boolean = false,
    val shouldShowClubCreateDialog: Boolean = false,
    val shouldShowLoginDialog: Boolean = false,
    val searchKeyword: String = "",
    val suggestions: List<String> = emptyList(),
    val isAnonymous: Boolean = true,
    val shouldExpandSearchBar: Boolean = false
) : Parcelable {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || loaded?.isBusy == true

    internal val loaded: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    val clubs: List<ParcelizeClubItem> get() = loaded?.clubs.orEmpty()

    sealed interface LoadState : Parcelable {
        @Parcelize
        object Init : LoadState

        @Parcelize
        object Loading : LoadState

        @Parcelize
        data class Loaded(
            val clubs: List<ParcelizeClubItem>,
            val isBusy: Boolean = false
        ) : LoadState

        @Parcelize
        object Failed : LoadState
    }
}

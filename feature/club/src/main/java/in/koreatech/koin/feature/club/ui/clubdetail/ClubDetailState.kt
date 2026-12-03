package `in`.koreatech.koin.feature.club.ui.clubdetail

import android.os.Parcelable
import `in`.koreatech.koin.feature.club.model.ParcelizeClubDetails
import `in`.koreatech.koin.feature.club.model.ParcelizeClubEvent
import `in`.koreatech.koin.feature.club.model.ParcelizeClubQnasInfo
import `in`.koreatech.koin.feature.club.model.ParcelizeClubRecruitment
import `in`.koreatech.koin.feature.club.type.EventSearchType
import kotlinx.parcelize.Parcelize

@Parcelize
data class ClubDetailState(
    val loadState: LoadState = LoadState.Init,
    val userId: Int? = null,
    val userLoginId: String? = null,
    val clubId: Int = -1,
    val showDetailProgressBar: Boolean = false,
    val showQnasProgressBar: Boolean = false,
    val showRecruitProgressBar: Boolean = false,
    val showLoginDialog: Boolean = false,
    val showAddQnaDialog: Boolean = false,
    val showEmpowermentDialog: Boolean = false,
    val showImageDialog: Boolean = false,
    val imageDialogUrl: String = "",
    val textFieldErrorMessageResId: Int? = null,
    val showRecruitDeleteDialog: Boolean = false,
    val isEventsDropdownExpanded: Boolean = false,
    val showEventDeleteDialog: Boolean = false,
    val clubEventSelected: Boolean = false,
    val selectedEventIndex: Int = -1,
    val clubEventSearchType: EventSearchType = EventSearchType.ONGOING,
    val showEventsProgressBar: Boolean = false,
    val showRecruitSubscribeDialog: Boolean = false,
    val showEventSubscribeDialog: Boolean = false,
    val clubEventLoaded: Boolean = false
) : Parcelable {
    val isLoading: Boolean
        get() = loadState is LoadState.Loading || loaded?.isBusy == true

    internal val loaded: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    val clubDetails: ParcelizeClubDetails? get() = loaded?.clubDetails
    val clubQnasInfo: ParcelizeClubQnasInfo? get() = loaded?.clubQnasInfo
    val clubRecruitment: ParcelizeClubRecruitment? get() = loaded?.clubRecruitment
    val clubEvents: List<ParcelizeClubEvent> get() = loaded?.clubEvents.orEmpty()

    sealed interface LoadState : Parcelable {
        @Parcelize
        object Init : LoadState

        @Parcelize
        object Loading : LoadState

        @Parcelize
        data class Loaded(
            val clubDetails: ParcelizeClubDetails? = null,
            val clubQnasInfo: ParcelizeClubQnasInfo? = null,
            val clubRecruitment: ParcelizeClubRecruitment? = null,
            val clubEvents: List<ParcelizeClubEvent> = emptyList(),
            val isBusy: Boolean = false
        ) : LoadState

        @Parcelize
        object Failed : LoadState
    }
}

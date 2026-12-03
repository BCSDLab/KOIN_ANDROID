package `in`.koreatech.koin.feature.club.ui.clubrecruitmodify

import android.os.Parcelable
import java.time.LocalDate
import kotlinx.parcelize.Parcelize

@Parcelize
data class ClubRecruitModifyState(
    val loadState: LoadState = LoadState.Init,
    val isRecruitLoading: Boolean = false,
    val clubId: Int = -1,
    val recruitImageUrl: String = "",
    val showDatePickerDialog: Boolean = false,
    val recruitStartDate: LocalDate = LocalDate.now(),
    val recruitEndDate: LocalDate = recruitStartDate.plusDays(1),
    val recruitAlways: Boolean = false,
    val recruitContent: String = "",
    val showModifyRequestDialog: Boolean = false,
    val showModifyCancelDialog: Boolean = false
) : Parcelable {
    val isLoading: Boolean
        get() = loadState == LoadState.Loading || loadState == LoadState.Working

    sealed interface LoadState : Parcelable {
        @Parcelize
        object Init : LoadState

        @Parcelize
        object Loading : LoadState

        @Parcelize
        object Failed : LoadState

        @Parcelize
        object Working : LoadState
    }
}

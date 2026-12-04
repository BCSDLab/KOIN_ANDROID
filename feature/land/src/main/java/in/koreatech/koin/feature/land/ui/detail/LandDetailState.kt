package `in`.koreatech.koin.feature.land.ui.detail

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.feature.land.model.LandDetailUiModel

@Immutable
internal data class LandDetailState(
    val loadState: LoadState = LoadState.Loading,
    val isMonthlyAvailable: Boolean = false,
    val isCharterAvailable: Boolean = false
) {
    sealed interface LoadState {
        data object Loading : LoadState
        data class Loaded(
            val detail: LandDetailUiModel,
            val canDialPhone: Boolean
        ) : LoadState

        data object Failed : LoadState
    }
}

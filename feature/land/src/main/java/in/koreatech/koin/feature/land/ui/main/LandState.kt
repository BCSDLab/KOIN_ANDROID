package `in`.koreatech.koin.feature.land.ui.main

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.feature.land.model.LandUiModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class LandState(
    val loadState: LoadState = LoadState.Init,
    val filter: LandFilter = LandFilter.ALL,
    val selectedLandId: Int? = null
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading
    val hasLoadError: Boolean get() = loadState == LoadState.Failed
    val lands: ImmutableList<LandUiModel>
        get() = (loadState as? LoadState.Loaded)?.lands ?: persistentListOf()

    sealed interface LoadState {
        data object Init : LoadState
        data object Loading : LoadState
        data class Loaded(val lands: ImmutableList<LandUiModel>) : LoadState
        data object Failed : LoadState
    }
}

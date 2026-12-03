package `in`.koreatech.koin.feature.land.ui.search

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.feature.land.model.LandUiModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class LandSearchState(
    val query: String = "",
    val loadState: LoadState = LoadState.Loading
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading
    val hasLoadError: Boolean get() = loadState == LoadState.Failed
    val allLands: ImmutableList<LandUiModel>
        get() = (loadState as? LoadState.Loaded)?.allLands ?: persistentListOf()

    sealed interface LoadState {
        data object Loading : LoadState
        data class Loaded(val allLands: ImmutableList<LandUiModel>) : LoadState
        data object Failed : LoadState
    }
}

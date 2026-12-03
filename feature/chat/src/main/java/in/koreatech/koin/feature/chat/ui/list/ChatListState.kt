package `in`.koreatech.koin.feature.chat.ui.list

import `in`.koreatech.koin.feature.chat.ui.model.ChatListItemUiModel

data class ChatListState(
    val loadState: LoadState = LoadState.Loading,
    val userId: Int = -1
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading
    val chatList: List<ChatListItemUiModel> get() = (loadState as? LoadState.Loaded)?.chatList.orEmpty()

    sealed interface LoadState {
        data object Loading : LoadState
        data class Loaded(val chatList: List<ChatListItemUiModel>) : LoadState
    }
}

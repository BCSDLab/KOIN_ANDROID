package `in`.koreatech.koin.feature.chat.ui.list

import `in`.koreatech.koin.feature.chat.ui.model.ChatListItemUiModel

data class ChatListState(
    val isLoading: Boolean = true,
    val chatList: List<ChatListItemUiModel> = emptyList(),
    val userId: Int = -1
)

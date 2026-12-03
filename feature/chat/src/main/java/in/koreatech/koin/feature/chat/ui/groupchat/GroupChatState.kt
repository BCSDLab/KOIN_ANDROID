package `in`.koreatech.koin.feature.chat.ui.groupchat

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.domain.model.chat.ChatDomainType
import `in`.koreatech.koin.feature.chat.ui.model.ChatMessage
import `in`.koreatech.koin.feature.chat.ui.model.ChatMessageGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class GroupChatState(
    val loadState: LoadState = LoadState.Loading(),
    val domainType: ChatDomainType = ChatDomainType.CALLVAN,
    val departure: String = "",
    val arrival: String = "",
    val departureTime: String = "",
    val messages: ImmutableList<ChatMessageGroup> = persistentListOf(),
    val chatInputValue: String = "",
    val uploadingImages: ImmutableList<ChatMessage> = persistentListOf()
) {
    val isLoading: Boolean get() = loadState is LoadState.Loading

    internal val room: LoadState.Loaded? get() = loadState as? LoadState.Loaded
    internal val canSend: Boolean get() = room?.canSend != false

    sealed interface LoadState {
        val currentMemberCount: Int
        val maxMemberCount: Int

        data class Loading(
            override val currentMemberCount: Int = 0,
            override val maxMemberCount: Int = 0
        ) : LoadState
        data class Loaded(
            val title: String,
            override val currentMemberCount: Int,
            override val maxMemberCount: Int,
            val canSend: Boolean,
            val readReceiptRoomId: String?
        ) : LoadState
        data class Failed(
            override val currentMemberCount: Int,
            override val maxMemberCount: Int
        ) : LoadState
    }
}

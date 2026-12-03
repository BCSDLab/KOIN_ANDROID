package `in`.koreatech.koin.feature.chat.ui.chat

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.feature.chat.ui.model.ChatMessage
import `in`.koreatech.koin.feature.chat.ui.model.ChatMessageGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class ChatState(
    val loadState: LoadState = LoadState.Loading,
    val messages: ImmutableList<ChatMessageGroup> = persistentListOf(),
    val uploadingImages: ImmutableList<ChatMessage> = persistentListOf(),
    val chatInputValue: String = "",
    val showMenu: Boolean = false,
    val showBlockDialog: Boolean = false
) {
    val isLoading: Boolean get() = loadState == LoadState.Loading

    val isUploadingImage: Boolean get() = uploadingImages.isNotEmpty()

    internal val room: LoadState.Loaded? get() = loadState as? LoadState.Loaded
    internal val canSend: Boolean get() = room?.canSend != false

    sealed interface LoadState {
        data object Loading : LoadState
        data class Loaded(
            val roomId: String,
            val legacyRoomId: Int?,
            val title: String,
            val profileImage: String?,
            val canSend: Boolean,
            val canBlockUser: Boolean,
            val supportsReadReceipts: Boolean
        ) : LoadState
        data object Failed : LoadState
    }
}

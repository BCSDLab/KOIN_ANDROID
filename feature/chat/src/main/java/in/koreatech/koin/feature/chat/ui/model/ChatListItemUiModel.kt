package `in`.koreatech.koin.feature.chat.ui.model

import androidx.compose.runtime.Immutable
import `in`.koreatech.koin.core.navigation.ChatDomain

@Immutable
data class ChatListItemUiModel(
    val roomId: String,
    val domainType: ChatDomain,
    val contextId: Int,
    val isGroupChat: Boolean,
    val title: String,
    val recentMessage: String,
    val imageUrl: String,
    val lastMessageTime: String?,
    val unreadMessageCount: Int
)

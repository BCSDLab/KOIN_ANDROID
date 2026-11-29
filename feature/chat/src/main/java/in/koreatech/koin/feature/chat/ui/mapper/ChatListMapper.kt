package `in`.koreatech.koin.feature.chat.ui.mapper

import `in`.koreatech.koin.domain.model.chat.ChatRoomInfo
import `in`.koreatech.koin.feature.chat.ui.model.ChatListItemUiModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val CHAT_LIST_TIME_FORMATTER = DateTimeFormatter.ofPattern("a hh:mm")

fun List<ChatRoomInfo>.toChatListItems(): List<ChatListItemUiModel> = map { room ->
    ChatListItemUiModel(
        roomId = room.roomId,
        domainType = room.domainType.toChatDomain(),
        contextId = room.contextId,
        isGroupChat = room.roomType == "GROUP",
        title = room.roomName.replace("\n", " "),
        recentMessage = room.lastMessageContent.orEmpty(),
        imageUrl = room.imageUrl.orEmpty(),
        lastMessageTime = room.lastMessageAt?.let { LocalDateTime.parse(it).format(CHAT_LIST_TIME_FORMATTER) },
        unreadMessageCount = room.unreadMessageCount
    )
}

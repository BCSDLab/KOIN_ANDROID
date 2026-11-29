package `in`.koreatech.koin.feature.chat.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import `in`.koreatech.koin.feature.chat.ui.chat.ChatScreen
import `in`.koreatech.koin.feature.chat.ui.groupchat.GroupChatScreen
import `in`.koreatech.koin.feature.chat.ui.list.ChatList

@Composable
internal fun ChatNavHost(startDestination: ChatNavType) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = startDestination) {
        composable<ChatNavType.ChatList> { entry ->
            ChatList(
                navigateToChatRoom = { room ->
                    if (room.isGroupChat) {
                        navController.navigate(
                            ChatNavType.GroupChat(room.domainType.name, room.contextId, commonRoomId = room.roomId)
                        )
                    } else {
                        navController.navigate(
                            ChatNavType.Chat(room.domainType.name, room.contextId, commonRoomId = room.roomId)
                        )
                    }
                },
                showBlockedMessage = entry.toRoute<ChatNavType.ChatList>().showBlockedMessage
            )
        }
        composable<ChatNavType.Chat> {
            ChatScreen(
                navigateToChatList = { isBlocked ->
                    navController.navigate(ChatNavType.ChatList(showBlockedMessage = isBlocked)) {
                        popUpTo(navController.graph.id)
                    }
                }
            )
        }
        composable<ChatNavType.GroupChat> {
            GroupChatScreen()
        }
    }
}

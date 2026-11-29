package `in`.koreatech.koin.feature.chat.ui.mapper

import `in`.koreatech.koin.core.navigation.ChatDomain
import `in`.koreatech.koin.domain.model.chat.ChatDomainType

internal fun ChatDomain.toChatDomainType(): ChatDomainType = when (this) {
    ChatDomain.LOST_ITEM -> ChatDomainType.LOST_ITEM
    ChatDomain.CALLVAN -> ChatDomainType.CALLVAN
    ChatDomain.TEAM_RECRUITMENT -> ChatDomainType.TEAM_RECRUITMENT
}

internal fun ChatDomainType.toChatDomain(): ChatDomain = when (this) {
    ChatDomainType.LOST_ITEM -> ChatDomain.LOST_ITEM
    ChatDomainType.CALLVAN -> ChatDomain.CALLVAN
    ChatDomainType.TEAM_RECRUITMENT -> ChatDomain.TEAM_RECRUITMENT
}

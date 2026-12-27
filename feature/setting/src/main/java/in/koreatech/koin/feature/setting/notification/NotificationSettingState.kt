package `in`.koreatech.koin.feature.setting.notification

import `in`.koreatech.koin.domain.model.notification.SubscribesDetailType
import `in`.koreatech.koin.domain.model.notification.SubscribesType
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf

data class NotificationSettingState(
    val isPermissionGranted: Boolean = false,
    val subscribes: ImmutableSet<SubscribesType> = persistentSetOf(),
    val detailSubscribes: ImmutableSet<SubscribesDetailType> = persistentSetOf()
)

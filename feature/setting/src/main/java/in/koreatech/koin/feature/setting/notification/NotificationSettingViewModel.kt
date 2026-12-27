package `in`.koreatech.koin.feature.setting.notification

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.notification.SubscribesDetailType
import `in`.koreatech.koin.domain.model.notification.SubscribesType
import `in`.koreatech.koin.domain.usecase.notification.DeleteNotificationSubscriptionDetailUseCase
import `in`.koreatech.koin.domain.usecase.notification.DeleteNotificationSubscriptionUseCase
import `in`.koreatech.koin.domain.usecase.notification.GetNotificationPermissionInfoUseCase
import `in`.koreatech.koin.domain.usecase.notification.UpdateNotificationSubscriptionDetailUseCase
import `in`.koreatech.koin.domain.usecase.notification.UpdateNotificationSubscriptionUseCase
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableSet
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
class NotificationSettingViewModel @Inject constructor(
    private val getNotificationPermissionInfoUseCase: GetNotificationPermissionInfoUseCase,
    private val updateNotificationSubscriptionUseCase: UpdateNotificationSubscriptionUseCase,
    private val updateNotificationSubscriptionDetailUseCase: UpdateNotificationSubscriptionDetailUseCase,
    private val deleteNotificationSubscriptionUseCase: DeleteNotificationSubscriptionUseCase,
    private val deleteNotificationSubscriptionDetailUseCase: DeleteNotificationSubscriptionDetailUseCase
) : ViewModel(), ContainerHost<NotificationSettingState, Nothing> {

    override val container = container<NotificationSettingState, Nothing>(NotificationSettingState())

    fun onPermissionChecked(isGranted: Boolean) = intent {
        reduce { state.copy(isPermissionGranted = isGranted) }
        if (isGranted) fetchSubscriptions()
    }

    fun onSubscriptionToggle(type: SubscribesType, enabled: Boolean) = intent {
        reduce {
            state.copy(subscribes = state.subscribes.withToggled(type, enabled))
        }

        val result = if (enabled) {
            updateNotificationSubscriptionUseCase(type)
        } else {
            deleteNotificationSubscriptionUseCase(type)
        }
        result.onFailure {
            Timber.e(it)
            reduce { state.copy(subscribes = state.subscribes.withToggled(type, !enabled)) }
        }
    }

    fun onDetailSubscriptionToggle(type: SubscribesDetailType, enabled: Boolean) = intent {
        reduce {
            state.copy(detailSubscribes = state.detailSubscribes.withToggled(type, enabled))
        }

        val result = if (enabled) {
            updateNotificationSubscriptionDetailUseCase(type)
        } else {
            deleteNotificationSubscriptionDetailUseCase(type)
        }
        result.onFailure {
            Timber.e(it)
            reduce { state.copy(detailSubscribes = state.detailSubscribes.withToggled(type, !enabled)) }
        }
    }

    private fun <T> ImmutableSet<T>.withToggled(item: T, enabled: Boolean): ImmutableSet<T> {
        return (if (enabled) this + item else this - item).toImmutableSet()
    }

    private fun fetchSubscriptions() = intent {
        getNotificationPermissionInfoUseCase()
            .onSuccess { info ->
                reduce {
                    state.copy(
                        subscribes = info.subscribes
                            .filter { it.isPermit }
                            .map { it.type }
                            .toImmutableSet(),
                        detailSubscribes = info.subscribes
                            .flatMap { it.detailSubscribes }
                            .filter { it.isPermit }
                            .map { it.type }
                            .toImmutableSet()
                    )
                }
            }
            .onFailure { Timber.e(it) }
    }
}

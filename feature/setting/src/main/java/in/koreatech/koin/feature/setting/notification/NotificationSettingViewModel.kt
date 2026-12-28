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
import java.util.concurrent.ConcurrentHashMap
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

    private val inFlightSubscribes = ConcurrentHashMap.newKeySet<SubscribesType>()
    private val inFlightDetailSubscribes = ConcurrentHashMap.newKeySet<SubscribesDetailType>()

    fun onPermissionChecked(isGranted: Boolean) = intent {
        reduce { state.copy(isPermissionGranted = isGranted) }
        if (isGranted) {
            // A refetch during a toggle could overwrite the optimistic value with the pre-toggle server value.
            if (inFlightSubscribes.isEmpty() && inFlightDetailSubscribes.isEmpty()) {
                // Show the spinner only before the first successful load, so later resumes do not flicker.
                if (!state.isSubscriptionsLoaded) {
                    reduce { state.copy(isLoading = true) }
                }
                fetchSubscriptions()
            }
        } else {
            reduce { state.copy(isLoading = false) }
        }
    }

    fun onSubscriptionToggle(type: SubscribesType, enabled: Boolean) = intent {
        if (!state.isSubscriptionsLoaded || !inFlightSubscribes.add(type)) return@intent

        try {
            reduce {
                state.copy(
                    subscribes = state.subscribes.withToggled(type, enabled),
                    pendingSubscribes = state.pendingSubscribes.withToggled(type, true)
                )
            }

            val result = if (enabled) {
                updateNotificationSubscriptionUseCase(type)
            } else {
                deleteNotificationSubscriptionUseCase(type)
            }
            result.onFailure { Timber.e(it) }
            reduce {
                state.copy(
                    subscribes = if (result.isFailure) state.subscribes.withToggled(type, !enabled) else state.subscribes,
                    pendingSubscribes = state.pendingSubscribes.withToggled(type, false)
                )
            }
        } finally {
            inFlightSubscribes.remove(type)
        }
    }

    fun onDetailSubscriptionToggle(type: SubscribesDetailType, enabled: Boolean) = intent {
        if (!state.isSubscriptionsLoaded || !inFlightDetailSubscribes.add(type)) return@intent

        try {
            reduce {
                state.copy(
                    detailSubscribes = state.detailSubscribes.withToggled(type, enabled),
                    pendingDetailSubscribes = state.pendingDetailSubscribes.withToggled(type, true)
                )
            }

            val result = if (enabled) {
                updateNotificationSubscriptionDetailUseCase(type)
            } else {
                deleteNotificationSubscriptionDetailUseCase(type)
            }
            result.onFailure { Timber.e(it) }
            reduce {
                state.copy(
                    detailSubscribes = if (result.isFailure) {
                        state.detailSubscribes.withToggled(type, !enabled)
                    } else {
                        state.detailSubscribes
                    },
                    pendingDetailSubscribes = state.pendingDetailSubscribes.withToggled(type, false)
                )
            }
        } finally {
            inFlightDetailSubscribes.remove(type)
        }
    }

    private fun <T> ImmutableSet<T>.withToggled(item: T, enabled: Boolean): ImmutableSet<T> {
        return (if (enabled) this + item else this - item).toImmutableSet()
    }

    private fun fetchSubscriptions() = intent {
        getNotificationPermissionInfoUseCase()
            .onSuccess { info ->
                val serverSubscribes = info.subscribes
                    .filter { it.isPermit }
                    .map { it.type }
                    .toSet()
                val serverDetailSubscribes = info.subscribes
                    .flatMap { it.detailSubscribes }
                    .filter { it.isPermit }
                    .map { it.type }
                    .toSet()
                reduce {
                    // Toggles in progress keep their optimistic value; the response may predate them.
                    state.copy(
                        isLoading = false,
                        isSubscriptionsLoaded = true,
                        subscribes = (
                            serverSubscribes - state.pendingSubscribes +
                                (state.subscribes intersect state.pendingSubscribes)
                            ).toImmutableSet(),
                        detailSubscribes = (
                            serverDetailSubscribes - state.pendingDetailSubscribes +
                                (state.detailSubscribes intersect state.pendingDetailSubscribes)
                            ).toImmutableSet()
                    )
                }
            }
            .onFailure {
                Timber.e(it)
                reduce { state.copy(isLoading = false) }
            }
    }
}

package `in`.koreatech.koin.feature.category

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.analytics.AnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.analytics.HomeEventLabels
import `in`.koreatech.koin.core.analytics.LostAndFoundAnalyticsConstant
import `in`.koreatech.koin.core.analytics.RealEstateAnalyticsConstant
import `in`.koreatech.koin.core.analytics.ShopAnalyticsConstant
import `in`.koreatech.koin.core.analytics.TimetableAnalyticsConstant
import `in`.koreatech.koin.domain.usecase.notification.GetNotificationsFlowUseCase
import `in`.koreatech.koin.domain.usecase.token.IsTokenSavedInDeviceUseCase
import `in`.koreatech.koin.feature.category.component.CategoryMenuId
import javax.inject.Inject
import kotlinx.coroutines.flow.catch
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val isTokenSavedInDeviceUseCase: IsTokenSavedInDeviceUseCase,
    private val getNotificationsFlowUseCase: GetNotificationsFlowUseCase
) : ViewModel(),
    ContainerHost<CategoryState, CategorySideEffect> {
    override val container = container<CategoryState, CategorySideEffect>(CategoryState()) {
        checkLoginStatus()
        observeNotifications()
    }

    private fun checkLoginStatus() = intent {
        val isTokenSaved = isTokenSavedInDeviceUseCase()
        reduce { state.copy(isAnonymous = !isTokenSaved) }
    }

    private fun observeNotifications() = intent {
        getNotificationsFlowUseCase()
            .catch { Timber.e(it) }
            .collect { notifications ->
                reduce { state.copy(isNewNotificationReceived = notifications.any { !it.isRead }) }
            }
    }

    fun onMenuClick(id: CategoryMenuId) = intent {
        logCategoryMenuClick(id)
        postSideEffect(CategorySideEffect.NavigateToMenu(id))
    }

    private fun logCategoryMenuClick(id: CategoryMenuId) {
        when (id) {
            CategoryMenuId.RECRUITMENT -> EventLogger.logClickEvent(EventAction.DA1, AnalyticsConstant.Label.Category.CATEGORY_TEAM_RECRUITMENT, "팀원 모집")
            CategoryMenuId.LOST_AND_FOUND -> EventLogger.logClickEvent(EventAction.DA2, LostAndFoundAnalyticsConstant.Label.CATEGORY_ENTRY, "분실물")
            CategoryMenuId.OPERATING_INFO -> EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.CATEGORY_FACILITY, "교내 시설물 정보")
            CategoryMenuId.DEPARTMENT_INFO -> EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.CATEGORY_DEPARTMENT, "학교 부서 정보")
            CategoryMenuId.DINING -> EventLogger.logClickEvent(EventAction.DA1, AnalyticsConstant.Label.Category.CATEGORY_DINING, "식단")
            CategoryMenuId.STORE -> EventLogger.logClickEvent(EventAction.DA1, ShopAnalyticsConstant.CATEGORY_ENTRY, ShopAnalyticsConstant.VALUE_NEARBY)
            CategoryMenuId.TIMETABLE -> EventLogger.logClickEvent(EventAction.DA1, TimetableAnalyticsConstant.Label.CATEGORY_ENTRY, TimetableAnalyticsConstant.Value.CATEGORY_ENTRY)
            CategoryMenuId.BUS_TIMETABLE -> EventLogger.logClickEvent(EventAction.DA1, AnalyticsConstant.Label.Category.CATEGORY_BUS_TIMETABLE, "버스 시간표")
            CategoryMenuId.TRANSPORT_SEARCH -> EventLogger.logClickEvent(EventAction.DA1, AnalyticsConstant.Label.Category.CATEGORY_TRANSPORTATION, "교통편 조회하기")
            CategoryMenuId.CALLVAN -> EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.CATEGORY_CALLVAN, "콜벤팟 모집")
            CategoryMenuId.CHAT -> EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.CATEGORY_CHAT, "채팅")
            CategoryMenuId.HOUSING -> EventLogger.logClickEvent(EventAction.DA1, RealEstateAnalyticsConstant.CATEGORY_ENTRY, "복덕방")
            CategoryMenuId.KOIN_BUSINESS -> EventLogger.logClickEvent(EventAction.DA1, AnalyticsConstant.Label.Category.CATEGORY_KOIN_FOR_BUSINESS, "코인 for Business")
        }
    }
}

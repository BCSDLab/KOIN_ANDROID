package `in`.koreatech.koin.feature.recruitment.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.usecase.recruitment.DeleteRecruitmentUseCase
import `in`.koreatech.koin.domain.usecase.recruitment.GetRecruitmentDetailUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentCategory
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentLocation
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentRoleModel
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentStatus
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentType
import `in`.koreatech.koin.feature.recruitment.model.toRecruitmentDisplayDate
import `in`.koreatech.koin.feature.recruitment.navigation.RecruitmentNavType
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class RecruitmentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getRecruitmentDetailUseCase: GetRecruitmentDetailUseCase,
    private val deleteRecruitmentUseCase: DeleteRecruitmentUseCase,
    private val getUserStatusUseCase: GetUserStatusUseCase
) : ViewModel(),
    ContainerHost<RecruitmentDetailState, RecruitmentDetailSideEffect> {

    private val postId =
        savedStateHandle.toRoute<RecruitmentNavType.RecruitmentDetail>().postId

    override val container = container<RecruitmentDetailState, RecruitmentDetailSideEffect>(
        RecruitmentDetailState(id = postId)
    ) {
        fetchRecruitmentDetail()
    }

    fun fetchRecruitmentDetail() = intent {
        getRecruitmentDetailUseCase(recruitmentId = postId)
            .onSuccess { detail ->
                reduce {
                    state.copy(
                        id = detail.id,
                        category = RecruitmentCategory.from(detail.category),
                        title = detail.title,
                        location = RecruitmentLocation.from(detail.meetingType),
                        activityStartDate = detail.activityStartDate.toRecruitmentDisplayDate(),
                        activityEndDate = detail.activityEndDate.toRecruitmentDisplayDate(),
                        dDay = detail.dDay,
                        status = RecruitmentStatus.from(detail.status),
                        recruitmentType = RecruitmentType.from(detail.recruitmentType),
                        currentParticipants = detail.currentParticipants,
                        maxParticipants = detail.maxParticipants,
                        roles = detail.roles.map { role ->
                            RecruitmentRoleModel(
                                id = role.id,
                                name = role.name,
                                currentParticipants = role.currentParticipants,
                                maxParticipants = role.maxParticipants,
                                isClosed = role.isClosed
                            )
                        }.toImmutableList(),
                        authorNickname = detail.authorNickname,
                        description = detail.description,
                        qualification = detail.qualification.orEmpty(),
                        createdAt = detail.createdAt.toRecruitmentDisplayDate(),
                        isAuthor = detail.isAuthor,
                        canApply = detail.applyBlockReason == "LOGIN_REQUIRED" || detail.canApply, // Just show the login dialog on client-side. Ignore the server-side block reason
                        hasApplied = detail.application != null
                    )
                }
            }
            .onFailure {
                postSideEffect(RecruitmentDetailSideEffect.ShowLoadError)
            }
    }

    fun deleteRecruitment() = intent {
        reduce { state.copy(isDeleteDialogVisible = false) }
        deleteRecruitmentUseCase(recruitmentId = postId)
            .onSuccess {
                postSideEffect(RecruitmentDetailSideEffect.DeleteSuccess)
            }
            .onFailure {
                postSideEffect(RecruitmentDetailSideEffect.ShowDeleteError)
            }
    }

    fun updateMoreMenuVisible(visible: Boolean) = blockingIntent {
        reduce { state.copy(isMoreMenuVisible = visible) }
    }

    fun updateDeleteDialogVisible(visible: Boolean) = blockingIntent {
        reduce { state.copy(isDeleteDialogVisible = visible, isMoreMenuVisible = false) }
    }

    fun onApplyClick() = intent {
        if (!state.canApply || state.hasApplied) return@intent
        val user = getUserStatusUseCase().first()
        if (user is User.Anonymous) {
            reduce { state.copy(isLoginRequiredDialogVisible = true) }
        } else {
            postSideEffect(RecruitmentDetailSideEffect.NavigateToApply)
        }
    }

    fun dismissLoginRequiredDialog() = blockingIntent {
        reduce { state.copy(isLoginRequiredDialogVisible = false) }
    }

    fun confirmLoginRequiredDialog() = intent {
        reduce { state.copy(isLoginRequiredDialogVisible = false) }
        postSideEffect(RecruitmentDetailSideEffect.NavigateToLogin)
    }
}

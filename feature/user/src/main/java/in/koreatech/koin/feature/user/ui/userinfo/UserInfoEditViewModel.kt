package `in`.koreatech.koin.feature.user.ui.userinfo

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.analytics.AccountAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.util.AccountTimer
import `in`.koreatech.koin.domain.error.user.KoinUserException
import `in`.koreatech.koin.domain.model.user.Gender
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.model.user.UserType
import `in`.koreatech.koin.domain.usecase.dept.GetDeptNamesUseCase
import `in`.koreatech.koin.domain.usecase.signup.CheckNicknameDuplicateUseCase
import `in`.koreatech.koin.domain.usecase.signup.CheckPhoneNumberDuplicateUseCase
import `in`.koreatech.koin.domain.usecase.signup.RequestSmsVerificationUseCase
import `in`.koreatech.koin.domain.usecase.signup.VerifySmsCodeUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserInfoUseCase
import `in`.koreatech.koin.domain.usecase.user.UpdateGeneralUserInfoUseCase
import `in`.koreatech.koin.domain.usecase.user.UpdateStudentUserInfoUseCase
import `in`.koreatech.koin.domain.usecase.user.UserWithdrawUseCase
import `in`.koreatech.koin.feature.user.model.NicknameState
import `in`.koreatech.koin.feature.user.model.VerificationCodeState
import `in`.koreatech.koin.feature.user.model.VerificationMethodState
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class UserInfoEditViewModel @Inject constructor(
    private val checkPhoneNumberDuplicateUseCase: CheckPhoneNumberDuplicateUseCase,
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val requestSmsVerificationUseCase: RequestSmsVerificationUseCase,
    private val verifySmsCodeUseCase: VerifySmsCodeUseCase,
    private val updateStudentUserInfoUseCase: UpdateStudentUserInfoUseCase,
    private val updateGeneralUserInfoUseCase: UpdateGeneralUserInfoUseCase,
    private val checkNicknameDuplicateUseCase: CheckNicknameDuplicateUseCase,
    private val userWithdrawUseCase: UserWithdrawUseCase,
    private val getDeptNamesUseCase: GetDeptNamesUseCase
) : ViewModel(),
    ContainerHost<UserInfoEditState, UserInfoEditSideEffect> {
    override val container =
        container<UserInfoEditState, UserInfoEditSideEffect>(UserInfoEditState())

    init {
        getUserInfo()
        getDeptNames()
    }

    private fun getDeptNames() = intent {
        getDeptNamesUseCase().let {
            reduce {
                state.copy(majorList = it)
            }
        }
    }

    private fun getUserInfo() = intent {
        getUserInfoUseCase()
            .onSuccess { user ->
                when (user) {
                    is User.Anonymous -> {
                        // Anonymous user can't access this screen
                    }

                    is User.Student -> {
                        reduce {
                            state.copy(
                                beforeUserState = UserState(
                                    id = user.id,
                                    loginId = user.loginId,
                                    anonymousNickname = user.anonymousNickname ?: "",
                                    email = user.email ?: "",
                                    gender = user.gender,
                                    name = user.name ?: "",
                                    nickname = user.nickname ?: "",
                                    phoneNumber = user.phoneNumber ?: "",
                                    studentNumber = user.studentNumber ?: "",
                                    major = user.major ?: ""
                                ),
                                userState = UserState(
                                    id = user.id,
                                    loginId = user.loginId,
                                    anonymousNickname = user.anonymousNickname ?: "",
                                    email = user.email ?: "",
                                    gender = user.gender,
                                    name = user.name ?: "",
                                    nickname = user.nickname ?: "",
                                    phoneNumber = user.phoneNumber ?: "",
                                    studentNumber = user.studentNumber ?: "",
                                    major = user.major ?: ""
                                ),
                                userType = UserType.valueOf(user.userType)
                            )
                        }
                    }

                    is User.General -> {
                        reduce {
                            state.copy(
                                beforeUserState = UserState(
                                    loginId = user.loginId,
                                    anonymousNickname = user.anonymousNickname ?: "",
                                    email = user.email ?: "",
                                    gender = user.gender,
                                    name = user.name,
                                    nickname = user.nickname ?: "",
                                    phoneNumber = user.phoneNumber
                                ),
                                userState = UserState(
                                    loginId = user.loginId,
                                    anonymousNickname = user.anonymousNickname ?: "",
                                    email = user.email ?: "",
                                    gender = user.gender,
                                    name = user.name,
                                    nickname = user.nickname ?: "",
                                    phoneNumber = user.phoneNumber
                                ),
                                userType = UserType.valueOf(user.userType)
                            )
                        }
                    }
                }
            }.onFailure {
                intent {
                    reduce {
                        state.copy(isLoading = false)
                    }
                }
            }
    }

    fun updateLoginId(loginId: String) = blockingIntent {
        reduce {
            state.copy(userState = state.userState.copy(loginId = loginId))
        }
    }

    fun updateName(name: String) = blockingIntent {
        reduce {
            state.copy(userState = state.userState.copy(name = name))
        }
    }

    fun updateNickname(nickname: String) = blockingIntent {
        reduce {
            state.copy(
                userState = state.userState.copy(nickname = nickname),
                nicknameState = if (nickname.isEmpty()) {
                    NicknameState.NicknameAvailable
                } else {
                    NicknameState.None
                }
            )
        }
    }

    fun updatePhoneNumber(phoneNumber: String) = blockingIntent {
        if (phoneNumber == state.userState.phoneNumber) return@blockingIntent
        val wasTimerRunning = state.phoneNumberState is VerificationMethodState.Sent &&
            state.verificationTimeLeft > 0 &&
            state.verificationCodeState !is VerificationCodeState.Valid
        reduce {
            state.copy(
                isVerificationRequestInProgress = false,
                userState = state.userState.copy(phoneNumber = phoneNumber),
                phoneNumberState = VerificationMethodState.None,
                verificationCode = "",
                verificationCodeState = VerificationCodeState.None,
                verificationTimeLeft = 180,
                verificationSendId = state.verificationSendId + 1,
                verificationRestrictedUntil = null
            )
        }
        if (wasTimerRunning) postSideEffect(UserInfoEditSideEffect.StopTimer)
    }

    fun updateEmail(email: String) = blockingIntent {
        reduce {
            state.copy(userState = state.userState.copy(email = email))
        }
    }

    fun updateGender(gender: Int) = blockingIntent {
        reduce {
            state.copy(
                userState = state.userState.copy(
                    gender = if (gender == 0) Gender.Man else Gender.Woman
                )
            )
        }
    }

    fun updateStudentNumber(studentNumber: String) = blockingIntent {
        reduce {
            state.copy(
                userState = state.userState.copy(studentNumber = studentNumber)
            )
        }
    }

    fun updateMajor(major: String) = blockingIntent {
        reduce {
            state.copy(
                userState = state.userState.copy(major = major)
            )
        }
    }

    fun updateMajorDropdownExpanded(isExpanded: Boolean) = blockingIntent {
        reduce {
            state.copy(isMajorDropdownExpanded = isExpanded)
        }
    }

    fun updateVerificationCode(verificationCode: String) = blockingIntent {
        reduce {
            state.copy(verificationCode = verificationCode)
        }
    }

    fun updateWithdrawalDialog(show: Boolean) = blockingIntent {
        reduce {
            state.copy(showWithdrawalDialog = show)
        }
    }

    fun checkNicknameDuplicate() = intent {
        if (state.userState.nickname.isBlank()) {
            reduce {
                state.copy(nicknameState = NicknameState.NicknameAvailable)
            }
            return@intent
        }
        checkNicknameDuplicateUseCase(state.userState.nickname).onSuccess {
            reduce {
                state.copy(nicknameState = NicknameState.NicknameAvailable)
            }
        }.onFailure {
            reduce {
                state.copy(
                    nicknameState = when (it) {
                        is KoinUserException.NicknameConflictException -> NicknameState.NicknameDuplicated
                        else -> NicknameState.Failed
                    }
                )
            }
        }
    }

    private fun requestVerificationCode(phoneNumber: String, sendId: Int) = intent {
        requestSmsVerificationUseCase(phoneNumber).onSuccess {
            var isApplied = false
            reduce {
                isApplied = state.verificationSendId == sendId
                if (!isApplied) return@reduce state
                state.copy(
                    isVerificationRequestInProgress = false,
                    phoneNumberState = VerificationMethodState.Sent(
                        remainingCount = it.remainingCount,
                        totalCount = it.totalCount,
                        currentCount = it.currentCount
                    ),
                    verificationCode = "",
                    verificationCodeState = VerificationCodeState.None,
                    verificationTimeLeft = 180,
                    verificationSendId = sendId + 1
                )
            }
            if (isApplied) postSideEffect(UserInfoEditSideEffect.StartTimer)
        }.onFailure {
            reduce {
                if (state.verificationSendId != sendId) return@reduce state
                state.copy(
                    isVerificationRequestInProgress = false,
                    phoneNumberState = when (it) {
                        is KoinUserException.PhoneNumberInvalidException -> VerificationMethodState.WrongFormat
                        is KoinUserException.PhoneNumberNotFoundException -> VerificationMethodState.NotFound
                        is KoinUserException.VerificationCodeRequestCountExceededException -> VerificationMethodState.CountExceeded
                        else -> VerificationMethodState.Failed(it.message ?: "")
                    },
                    verificationRestrictedUntil = if (it is KoinUserException.VerificationCodeRequestCountExceededException) {
                        SystemClock.elapsedRealtime() + 24.hours.inWholeMilliseconds
                    } else {
                        null
                    }
                )
            }
        }
    }

    @Suppress("CyclomaticComplexMethod")
    fun checkVerificationCode() = intent {
        val requestState = state
        if (requestState.verificationCodeState is VerificationCodeState.Valid ||
            requestState.verificationCodeState is VerificationCodeState.Expired ||
            requestState.verificationTimeLeft <= 0
        ) {
            return@intent
        }
        verifySmsCodeUseCase(requestState.userState.phoneNumber, requestState.verificationCode).onSuccess {
            var isApplied = false
            reduce {
                isApplied = state.phoneNumberState is VerificationMethodState.Sent &&
                    state.verificationSendId == requestState.verificationSendId &&
                    state.verificationCode == requestState.verificationCode
                if (!isApplied) return@reduce state
                state.copy(
                    verificationCodeState = VerificationCodeState.Valid
                )
            }
            if (isApplied) postSideEffect(UserInfoEditSideEffect.StopTimer)
        }.onFailure {
            reduce {
                val isStale = state.phoneNumberState !is VerificationMethodState.Sent ||
                    state.verificationSendId != requestState.verificationSendId ||
                    state.verificationCode != requestState.verificationCode
                if (isStale ||
                    state.verificationCodeState is VerificationCodeState.Valid ||
                    state.verificationCodeState is VerificationCodeState.Expired
                ) {
                    return@reduce state
                }
                state.copy(
                    verificationCodeState = when (it) {
                        is KoinUserException.VerificationCodeInvalidException -> VerificationCodeState.NotValid
                        is KoinUserException.VerificationCodeExpiredException -> VerificationCodeState.Expired
                        else -> VerificationCodeState.None
                    }
                )
            }
        }
    }

    fun checkPhoneNumber() = intent {
        var requestState = state
        var isAcquired = false
        reduce {
            requestState = state
            isAcquired = !state.isVerificationRequestInProgress &&
                state.isPhoneNumberChanged &&
                state.verificationCodeState !is VerificationCodeState.Valid &&
                state.phoneNumberState !is VerificationMethodState.CountExceeded &&
                (state.phoneNumberState !is VerificationMethodState.Sent || state.verificationTimeLeft <= 0)
            if (!isAcquired) return@reduce state
            state.copy(
                isVerificationRequestInProgress = true
            )
        }
        if (!isAcquired) return@intent
        checkPhoneNumberDuplicateUseCase(requestState.userState.phoneNumber).onSuccess {
            if (state.verificationSendId == requestState.verificationSendId) {
                requestVerificationCode(requestState.userState.phoneNumber, requestState.verificationSendId)
            }
        }.onFailure {
            reduce {
                if (state.verificationSendId != requestState.verificationSendId) return@reduce state
                state.copy(
                    isVerificationRequestInProgress = false,
                    phoneNumberState = when (it) {
                        is KoinUserException.PhoneNumberInvalidException -> VerificationMethodState.WrongFormat
                        is KoinUserException.PhoneNumberConflictException -> VerificationMethodState.AlreadySignedUp
                        else -> VerificationMethodState.Failed(it.message ?: "")
                    }
                )
            }
        }
    }

    private fun requestGeneralUserInfoEdit() = intent {
        updateGeneralUserInfoUseCase(
            beforeUser = state.beforeUserState.toUser(state.userType),
            email = state.userState.email,
            name = state.userState.name,
            nickname = state.userState.nickname,
            gender = state.userState.gender,
            phoneNumber = state.userState.phoneNumber
        ).onSuccess {
            EventLogger.logClickEvent(
                EventAction.DA2,
                AccountAnalyticsConstant.Label.ProfileEdit.CONFIRM,
                AccountAnalyticsConstant.Value.PROFILE_EDIT_SUCCESS
            )
            reduce {
                state.copy(
                    verificationCodeState = VerificationCodeState.None,
                    phoneNumberState = VerificationMethodState.None,
                    verificationRestrictedUntil = null
                )
            }
            postSideEffect(UserInfoEditSideEffect.UpdateUserInfoSuccess)
        }.onFailure {
            EventLogger.logClickEvent(
                EventAction.DA2,
                AccountAnalyticsConstant.Label.ProfileEdit.CONFIRM,
                AccountAnalyticsConstant.Value.PROFILE_EDIT_FAILURE
            )
            when (it) {
                is KoinUserException.DataInvalidException -> postSideEffect(
                    UserInfoEditSideEffect.InvalidDataError
                )

                is KoinUserException.UnauthorizedException -> postSideEffect(
                    UserInfoEditSideEffect.PhoneNumberValidateRequiredError
                )

                is KoinUserException.UserNotFoundException -> postSideEffect(
                    UserInfoEditSideEffect.UnknownUserError
                )

                is KoinUserException.NicknameOrEmailConflictException -> postSideEffect(
                    UserInfoEditSideEffect.NicknameOrEmailConflictError
                )

                else -> postSideEffect(UserInfoEditSideEffect.UnknownError)
            }
        }
    }

    private fun requestStudentUserInfoEdit() = intent {
        updateStudentUserInfoUseCase(
            beforeUser = state.beforeUserState.toUser(state.userType),
            email = state.userState.email,
            name = state.userState.name,
            nickname = state.userState.nickname,
            gender = state.userState.gender,
            phoneNumber = state.userState.phoneNumber,
            studentNumber = state.userState.studentNumber,
            major = state.userState.major
        ).onSuccess {
            EventLogger.logClickEvent(
                EventAction.DA2,
                AccountAnalyticsConstant.Label.ProfileEdit.CONFIRM,
                AccountAnalyticsConstant.Value.PROFILE_EDIT_SUCCESS
            )
            reduce {
                state.copy(
                    verificationCodeState = VerificationCodeState.None,
                    phoneNumberState = VerificationMethodState.None,
                    verificationRestrictedUntil = null
                )
            }
            postSideEffect(UserInfoEditSideEffect.UpdateUserInfoSuccess)
        }.onFailure {
            EventLogger.logClickEvent(
                EventAction.DA2,
                AccountAnalyticsConstant.Label.ProfileEdit.CONFIRM,
                AccountAnalyticsConstant.Value.PROFILE_EDIT_FAILURE
            )
            when (it) {
                is KoinUserException.DataInvalidException -> postSideEffect(
                    UserInfoEditSideEffect.InvalidDataError
                )

                is KoinUserException.UnauthorizedException -> postSideEffect(
                    UserInfoEditSideEffect.PhoneNumberValidateRequiredError
                )

                is KoinUserException.UserNotFoundException -> postSideEffect(
                    UserInfoEditSideEffect.UnknownUserError
                )

                is KoinUserException.NicknameOrEmailConflictException -> postSideEffect(
                    UserInfoEditSideEffect.NicknameOrEmailConflictError
                )

                else -> postSideEffect(UserInfoEditSideEffect.UnknownError)
            }
        }
    }

    fun requestUserInfoEdit() {
        intent {
            when (state.userType) {
                UserType.STUDENT, UserType.COUNCIL -> requestStudentUserInfoEdit()
                UserType.GENERAL -> requestGeneralUserInfoEdit()
                UserType.ANONYMOUS -> throw IllegalStateException()
            }
        }
    }

    fun withdraw() = intent {
        userWithdrawUseCase().onSuccess {
            postSideEffect(UserInfoEditSideEffect.WithdrawalSuccess)
        }.onFailure {
            postSideEffect(UserInfoEditSideEffect.WithdrawalError)
        }
    }

    fun releaseVerificationRestriction(restrictedUntil: Long) = intent {
        reduce {
            if (state.verificationRestrictedUntil != restrictedUntil ||
                state.phoneNumberState !is VerificationMethodState.CountExceeded ||
                SystemClock.elapsedRealtime() < restrictedUntil
            ) {
                return@reduce state
            }
            state.copy(
                phoneNumberState = VerificationMethodState.None,
                verificationRestrictedUntil = null
            )
        }
    }

    fun startTimer() {
        val currentState = container.stateFlow.value
        if (currentState.phoneNumberState !is VerificationMethodState.Sent ||
            currentState.verificationCodeState is VerificationCodeState.Valid
        ) {
            return
        }
        val sendId = currentState.verificationSendId
        AccountTimer.start { secondsRemaining ->
            if (secondsRemaining <= 0) {
                AccountTimer.cancel()
            }

            intent {
                reduce {
                    if (state.verificationSendId != sendId ||
                        state.phoneNumberState !is VerificationMethodState.Sent ||
                        state.verificationCodeState is VerificationCodeState.Valid
                    ) {
                        return@reduce state
                    }
                    state.copy(
                        verificationTimeLeft = secondsRemaining,
                        verificationCodeState = if (secondsRemaining <= 0) {
                            VerificationCodeState.Expired
                        } else {
                            state.verificationCodeState
                        }
                    )
                }
            }
        }
    }

    fun stopTimer() {
        val currentState = container.stateFlow.value
        if (currentState.phoneNumberState is VerificationMethodState.Sent &&
            currentState.verificationCodeState !is VerificationCodeState.Valid
        ) {
            return
        }
        AccountTimer.cancel()
        intent {
            reduce {
                state.copy(
                    verificationTimeLeft = 180
                )
            }
        }
    }
}

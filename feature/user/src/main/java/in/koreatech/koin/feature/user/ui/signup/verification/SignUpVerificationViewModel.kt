package `in`.koreatech.koin.feature.user.ui.signup.verification

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.analytics.AccountAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventCategory
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.util.AccountTimer
import `in`.koreatech.koin.domain.error.user.KoinUserException
import `in`.koreatech.koin.domain.model.user.Gender
import `in`.koreatech.koin.domain.usecase.signup.CheckPhoneNumberDuplicateUseCase
import `in`.koreatech.koin.domain.usecase.signup.RequestSmsVerificationUseCase
import `in`.koreatech.koin.domain.usecase.signup.VerifySmsCodeUseCase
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
class SignUpVerificationViewModel @Inject constructor(
    private val checkPhoneNumberDuplicateUseCase: CheckPhoneNumberDuplicateUseCase,
    private val requestSmsVerificationUseCase: RequestSmsVerificationUseCase,
    private val verifySmsCodeUseCase: VerifySmsCodeUseCase
) : ViewModel(),
    ContainerHost<SignUpVerificationState, SignUpVerificationSideEffect> {
    override val container =
        container<SignUpVerificationState, SignUpVerificationSideEffect>(SignUpVerificationState())

    fun setName(name: String) {
        blockingIntent {
            reduce {
                state.copy(
                    name = name
                )
            }
        }
    }

    fun setGender(gender: Int) {
        when (gender) {
            0 -> { // Man
                intent {
                    reduce {
                        state.copy(gender = Gender.Man)
                    }
                }
            }

            1 -> { // Woman
                intent {
                    reduce {
                        state.copy(gender = Gender.Woman)
                    }
                }
            }
        }
    }

    fun setPhoneNumber(phoneNumber: String) {
        blockingIntent {
            if (phoneNumber == state.phoneNumber) return@blockingIntent
            reduce {
                state.copy(
                    isVerificationRequestInProgress = false,
                    phoneNumber = phoneNumber,
                    phoneNumberState = VerificationMethodState.None,
                    verificationCode = "",
                    verificationCodeState = VerificationCodeState.None,
                    verificationTimeLeft = 180,
                    verificationSendId = state.verificationSendId + 1,
                    verificationRestrictedUntil = null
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
                state.verificationCodeState !is VerificationCodeState.Valid &&
                state.phoneNumberState !is VerificationMethodState.CountExceeded &&
                (state.phoneNumberState !is VerificationMethodState.Sent || state.verificationTimeLeft <= 0)
            if (!isAcquired) return@reduce state
            state.copy(
                isVerificationRequestInProgress = true
            )
        }
        if (!isAcquired) return@intent
        checkPhoneNumberDuplicateUseCase(requestState.phoneNumber).onSuccess {
            reduce {
                if (state.verificationSendId != requestState.verificationSendId ||
                    state.phoneNumberState is VerificationMethodState.Sent
                ) {
                    return@reduce state
                }
                state.copy(
                    phoneNumberState = VerificationMethodState.Available
                )
            }
            sendVerificationCode(requestState.phoneNumber, requestState.verificationSendId)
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

    private fun sendVerificationCode(phoneNumber: String, sendId: Int) = intent {
        if (state.verificationSendId != sendId) return@intent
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
            if (isApplied) postSideEffect(SignUpVerificationSideEffect.StartTimer)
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

    fun setVerificationCode(verificationCode: String) {
        blockingIntent {
            reduce {
                state.copy(
                    verificationCode = verificationCode
                )
            }
        }
    }

    @Suppress("CyclomaticComplexMethod")
    fun checkVerificationCode(sessionId: String) {
        intent {
            val requestState = state
            if (requestState.verificationCodeState is VerificationCodeState.Valid ||
                requestState.verificationCodeState is VerificationCodeState.Expired ||
                requestState.verificationTimeLeft <= 0
            ) {
                return@intent
            }
            verifySmsCodeUseCase(requestState.phoneNumber, requestState.verificationCode).onSuccess {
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
                if (!isApplied) return@onSuccess
                EventLogger.logSessionEvent(
                    action = EventAction.DA2,
                    category = EventCategory.CLICK,
                    label = AccountAnalyticsConstant.Label.SignUp.CODE_VERIFY_SUCCESS,
                    value = AccountAnalyticsConstant.Value.CODE_VERIFIED,
                    customSessionId = sessionId
                )
                postSideEffect(SignUpVerificationSideEffect.StopTimer)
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

    // startTimer/stopTimer run on the main thread in side-effect order, and every StartTimer/StopTimer
    // is posted after its state was committed. Acting on the current state therefore ignores late side effects.
    fun startTimer() {
        val currentState = container.stateFlow.value
        if (currentState.phoneNumberState !is VerificationMethodState.Sent ||
            currentState.verificationCodeState is VerificationCodeState.Valid
        ) {
            return
        }
        val sendId = currentState.verificationSendId
        AccountTimer.start { secondsRemaining ->
            intent {
                reduce {
                    if (state.verificationSendId != sendId ||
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
        if (container.stateFlow.value.verificationCodeState !is VerificationCodeState.Valid) return
        AccountTimer.cancel()
    }
}

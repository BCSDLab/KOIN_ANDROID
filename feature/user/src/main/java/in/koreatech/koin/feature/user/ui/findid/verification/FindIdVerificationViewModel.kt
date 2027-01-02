package `in`.koreatech.koin.feature.user.ui.findid.verification

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.util.AccountTimer
import `in`.koreatech.koin.domain.error.user.KoinUserException
import `in`.koreatech.koin.domain.usecase.signup.RequestEmailVerificationUseCase
import `in`.koreatech.koin.domain.usecase.signup.RequestSmsVerificationUseCase
import `in`.koreatech.koin.domain.usecase.signup.VerifyEmailCodeUseCase
import `in`.koreatech.koin.domain.usecase.signup.VerifySmsCodeUseCase
import `in`.koreatech.koin.domain.usecase.user.CheckEmailExistsUseCase
import `in`.koreatech.koin.domain.usecase.user.CheckPhoneExistsUseCase
import `in`.koreatech.koin.domain.usecase.user.FindLoginIdByEmail
import `in`.koreatech.koin.domain.usecase.user.FindLoginIdBySms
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
class FindIdVerificationViewModel @Inject constructor(
    private val checkEmailExistsUseCase: CheckEmailExistsUseCase,
    private val checkPhoneExistsUseCase: CheckPhoneExistsUseCase,
    private val requestEmailVerificationUseCase: RequestEmailVerificationUseCase,
    private val requestSmsVerificationUseCase: RequestSmsVerificationUseCase,
    private val verifyEmailCodeUseCase: VerifyEmailCodeUseCase,
    private val verifySmsCodeUseCase: VerifySmsCodeUseCase,
    private val findLoginIdByEmail: FindLoginIdByEmail,
    private val findLoginIdBySms: FindLoginIdBySms
) : ViewModel(),
    ContainerHost<FindIdVerificationState, FindIdVerificationSideEffect> {
    override val container = container<FindIdVerificationState, FindIdVerificationSideEffect>(FindIdVerificationState())

    fun updateVerificationMethod(verificationMethod: String) = blockingIntent {
        if (verificationMethod == state.verificationMethod) return@blockingIntent
        val wasTimerRunning = state.verificationMethodState is VerificationMethodState.Sent &&
            state.verificationTimeLeft > 0 &&
            state.verificationCodeState !is VerificationCodeState.Valid
        reduce {
            state.copy(
                isLoading = false,
                verificationMethod = verificationMethod,
                verificationMethodState = VerificationMethodState.None,
                verificationCode = "",
                verificationCodeState = VerificationCodeState.None,
                verificationTimeLeft = 180,
                verificationSendId = state.verificationSendId + 1,
                verificationRestrictedUntil = null
            )
        }
        if (wasTimerRunning) postSideEffect(FindIdVerificationSideEffect.StopTimer)
    }

    fun updateVerificationCode(verificationCode: String) = blockingIntent {
        if (state.verificationCodeState is VerificationCodeState.Valid ||
            state.verificationCodeState is VerificationCodeState.Expired
        ) {
            return@blockingIntent
        }
        reduce {
            state.copy(
                verificationCode = verificationCode,
                verificationCodeState = VerificationCodeState.None
            )
        }
    }

    fun updateIsSms(isSms: Boolean) = intent {
        if (isSms == state.isSms) return@intent
        val wasTimerRunning = state.verificationMethodState is VerificationMethodState.Sent &&
            state.verificationTimeLeft > 0 &&
            state.verificationCodeState !is VerificationCodeState.Valid
        reduce {
            state.copy(
                isLoading = false,
                isSms = isSms,
                verificationMethodState = VerificationMethodState.None,
                verificationCode = "",
                verificationCodeState = VerificationCodeState.None,
                verificationTimeLeft = 180,
                verificationSendId = state.verificationSendId + 1,
                verificationRestrictedUntil = null
            )
        }
        if (wasTimerRunning) postSideEffect(FindIdVerificationSideEffect.StopTimer)
    }

    fun checkVerificationMethodExists() = intent {
        var requestState = state
        var isAcquired = false
        reduce {
            requestState = state
            isAcquired = !state.isLoading &&
                state.verificationCodeState !is VerificationCodeState.Valid &&
                state.verificationMethodState !is VerificationMethodState.CountExceeded &&
                (state.verificationMethodState !is VerificationMethodState.Sent || state.verificationTimeLeft <= 0)
            if (!isAcquired) return@reduce state
            state.copy(
                isLoading = true
            )
        }
        if (!isAcquired) return@intent
        if (requestState.isSms) {
            checkPhoneExistsUseCase(requestState.verificationMethod)
        } else {
            checkEmailExistsUseCase(requestState.verificationMethod)
        }.onSuccess {
            if (state.verificationSendId == requestState.verificationSendId) {
                requestVerificationCode(
                    verificationMethod = requestState.verificationMethod,
                    isSms = requestState.isSms,
                    sendId = requestState.verificationSendId
                )
            }
        }.onFailure {
            reduce {
                if (state.verificationSendId != requestState.verificationSendId) return@reduce state
                state.copy(
                    isLoading = false,
                    verificationMethodState = when (it) {
                        is KoinUserException.PhoneNumberInvalidException,
                        is KoinUserException.EmailInvalidException -> VerificationMethodState.WrongFormat

                        is KoinUserException.PhoneNumberNotFoundException -> VerificationMethodState.NotFound
                        else -> VerificationMethodState.Failed(it.message ?: "")
                    }
                )
            }
        }
    }

    private fun requestVerificationCode(verificationMethod: String, isSms: Boolean, sendId: Int) = intent {
        if (isSms) {
            requestSmsVerificationUseCase(verificationMethod)
        } else {
            requestEmailVerificationUseCase(verificationMethod)
        }.onSuccess {
            var isApplied = false
            reduce {
                isApplied = state.verificationSendId == sendId
                if (!isApplied) return@reduce state
                state.copy(
                    isLoading = false,
                    verificationMethodState = VerificationMethodState.Sent(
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
            if (isApplied) postSideEffect(FindIdVerificationSideEffect.StartTimer)
        }.onFailure {
            reduce {
                if (state.verificationSendId != sendId) return@reduce state
                state.copy(
                    isLoading = false,
                    verificationMethodState = when (it) {
                        is KoinUserException.PhoneNumberInvalidException,
                        is KoinUserException.EmailInvalidException -> VerificationMethodState.WrongFormat

                        is KoinUserException.PhoneNumberNotFoundException,
                        is KoinUserException.EmailNotFoundException -> VerificationMethodState.NotFound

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
        if (requestState.isSms) {
            verifySmsCodeUseCase(requestState.verificationMethod, requestState.verificationCode)
        } else {
            verifyEmailCodeUseCase(requestState.verificationMethod, requestState.verificationCode)
        }.onSuccess {
            var isApplied = false
            reduce {
                isApplied = state.verificationMethodState is VerificationMethodState.Sent &&
                    state.verificationSendId == requestState.verificationSendId &&
                    state.verificationCode == requestState.verificationCode
                if (!isApplied) return@reduce state
                state.copy(
                    verificationCodeState = VerificationCodeState.Valid
                )
            }
            if (isApplied) postSideEffect(FindIdVerificationSideEffect.StopTimer)
        }.onFailure {
            reduce {
                val isStale = state.verificationMethodState !is VerificationMethodState.Sent ||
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

    fun getLoginId() = intent {
        if (state.isSms) {
            findLoginIdBySms(state.verificationMethod, state.verificationCode)
        } else {
            findLoginIdByEmail(state.verificationMethod, state.verificationCode)
        }.onSuccess {
            postSideEffect(FindIdVerificationSideEffect.NavigateToCompleteScreen(it))
        }
    }

    fun releaseVerificationRestriction(restrictedUntil: Long) = intent {
        reduce {
            if (state.verificationRestrictedUntil != restrictedUntil ||
                state.verificationMethodState !is VerificationMethodState.CountExceeded ||
                SystemClock.elapsedRealtime() < restrictedUntil
            ) {
                return@reduce state
            }
            state.copy(
                verificationMethodState = VerificationMethodState.None,
                verificationRestrictedUntil = null
            )
        }
    }

    fun startTimer() {
        val currentState = container.stateFlow.value
        if (currentState.verificationMethodState !is VerificationMethodState.Sent ||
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
                        state.verificationMethodState !is VerificationMethodState.Sent ||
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
        if (currentState.verificationMethodState is VerificationMethodState.Sent &&
            currentState.verificationCodeState !is VerificationCodeState.Valid
        ) {
            return
        }
        AccountTimer.cancel()
    }
}

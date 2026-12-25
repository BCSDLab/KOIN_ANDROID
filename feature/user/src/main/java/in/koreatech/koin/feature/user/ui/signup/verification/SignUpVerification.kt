package `in`.koreatech.koin.feature.user.ui.signup.verification

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.koreatech.koin.core.analytics.AccountAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventCategory
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.designsystem.component.button.FilledButton
import `in`.koreatech.koin.core.designsystem.noRippleClickable
import `in`.koreatech.koin.core.designsystem.theme.KoinTheme
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.util.KRPhoneNumberVisualTransformation
import `in`.koreatech.koin.core.util.secondToMinute
import `in`.koreatech.koin.domain.constant.CONTACT_URL
import `in`.koreatech.koin.domain.model.user.Gender
import `in`.koreatech.koin.feature.user.PHONE_NUMBER_LENGTH
import `in`.koreatech.koin.feature.user.R
import `in`.koreatech.koin.feature.user.VERIFICATION_CODE_LENGTH
import `in`.koreatech.koin.feature.user.component.KoinUserBasicTextField
import `in`.koreatech.koin.feature.user.component.KoinUserProgressHeader
import `in`.koreatech.koin.feature.user.component.KoinUserProgressIndicator
import `in`.koreatech.koin.feature.user.component.KoinUserSingleChoiceRadioGroup
import `in`.koreatech.koin.feature.user.component.KoinUserTextFieldAlert
import `in`.koreatech.koin.feature.user.component.KoinUserTextFieldAlertState
import `in`.koreatech.koin.feature.user.model.VerificationCodeState
import `in`.koreatech.koin.feature.user.model.VerificationMethodState
import `in`.koreatech.koin.feature.user.rememberGenderList
import `in`.koreatech.koin.feature.user.ui.signin.SignInActivity
import kotlinx.coroutines.delay
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SignUpVerification(
    sessionId: String,
    modifier: Modifier = Modifier,
    viewModel: SignUpVerificationViewModel = hiltViewModel(),
    navigateToNextScreen: (name: String, phoneNumber: String, gender: String) -> Unit = { _, _, _ -> }
) {
    val uiState by viewModel.collectAsState()
    val verificationRestrictedUntil = uiState.verificationRestrictedUntil
    val lifecycleOwner = LocalLifecycleOwner.current

    viewModel.collectSideEffect {
        handleSideEffect(
            sideEffect = it,
            onStartTimer = {
                viewModel.startTimer()
            },
            onStopTimer = {
                viewModel.stopTimer()
            }
        )
    }

    LaunchedEffect(lifecycleOwner, verificationRestrictedUntil) {
        if (verificationRestrictedUntil == null) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (SystemClock.elapsedRealtime() < verificationRestrictedUntil) {
                delay(verificationRestrictedUntil - SystemClock.elapsedRealtime())
            }
            viewModel.releaseVerificationRestriction(verificationRestrictedUntil)
        }
    }

    SignUpVerificationImpl(
        step = uiState.currentStep,
        name = uiState.name,
        isNameValid = uiState.isNameValid,
        gender = uiState.gender,
        phoneNumber = uiState.phoneNumber,
        phoneNumberState = uiState.phoneNumberState,
        verificationCode = uiState.verificationCode,
        verificationCodeState = uiState.verificationCodeState,
        verificationTimeLeft = uiState.verificationTimeLeft,
        isVerificationRequestInProgress = uiState.isVerificationRequestInProgress,
        enabled = uiState.enabled,
        sessionId = sessionId,
        onNameChange = { viewModel.setName(it) },
        onGenderChange = { viewModel.setGender(it) },
        onPhoneNumberChange = { viewModel.setPhoneNumber(it) },
        onVerificationCodeSent = { viewModel.checkPhoneNumber() },
        onVerificationCodeChange = { viewModel.setVerificationCode(it) },
        checkVerificationCode = { viewModel.checkVerificationCode(sessionId) },
        modifier = modifier,
        navigateToNextScreen = { name, phoneNumber, gender ->
            navigateToNextScreen(name, phoneNumber, if (gender is Gender.Man) "0" else "1")
        }
    )
}

@Composable
fun SignUpVerificationImpl(
    step: SignUpVerificationStep,
    name: String,
    isNameValid: Boolean,
    gender: Gender,
    phoneNumber: String,
    phoneNumberState: VerificationMethodState,
    verificationCode: String,
    verificationCodeState: VerificationCodeState,
    verificationTimeLeft: Int,
    enabled: Boolean,
    sessionId: String,
    modifier: Modifier = Modifier,
    isVerificationRequestInProgress: Boolean = false,
    onNameChange: (String) -> Unit = {},
    onGenderChange: (Int) -> Unit = {},
    onPhoneNumberChange: (String) -> Unit = {},
    onVerificationCodeSent: () -> Unit = {},
    onVerificationCodeChange: (String) -> Unit = {},
    checkVerificationCode: () -> Unit = {},
    navigateToNextScreen: (name: String, phoneNumber: String, gender: Gender) -> Unit = { _, _, _ -> }
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 40.dp)
    ) {
        KoinUserProgressHeader(
            text = stringResource(R.string.sign_up_verification),
            currentStep = 2,
            maxStep = 4
        )

        Spacer(modifier = Modifier.height(8.dp))

        KoinUserProgressIndicator(
            currentStep = 2,
            maxStep = 4
        )

        Spacer(modifier = Modifier.height(64.dp))

        SignUpVerificationInitialStep(
            name = name,
            isNameValid = isNameValid,
            gender = gender,
            onNameChange = onNameChange,
            onGenderChange = onGenderChange
        )

        if (step >= SignUpVerificationStep.PHONE_NUMBER) {
            SignUpVerificationPhoneNumberStep(
                phoneNumber = phoneNumber,
                phoneNumberState = phoneNumberState,
                verificationCodeState = verificationCodeState,
                verificationTimeLeft = verificationTimeLeft,
                sessionId = sessionId,
                isVerificationRequestInProgress = isVerificationRequestInProgress,
                onPhoneNumberChange = onPhoneNumberChange,
                onVerificationCodeSent = onVerificationCodeSent
            )
        }

        if (step >= SignUpVerificationStep.VERIFICATION_CODE) {
            SignUpVerificationCodeVerificationStep(
                verificationCode = verificationCode,
                verificationCodeState = verificationCodeState,
                verificationTimeLeft = verificationTimeLeft,
                onVerificationCodeChange = onVerificationCodeChange,
                checkVerificationCode = checkVerificationCode
            )
        }

        Spacer(modifier = Modifier.height(64.dp))

        Spacer(modifier = Modifier.height(16.dp))

        Spacer(modifier = Modifier.weight(1f))

        FilledButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.sign_up_next),
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = RebrandKoinTheme.colors.primary500
            ),
            shape = KoinTheme.shapes.small,
            contentPadding = PaddingValues(12.dp),
            onClick = { navigateToNextScreen(name, phoneNumber, gender) }
        )
    }
}

@Composable
private fun SignUpVerificationInitialStep(
    name: String,
    isNameValid: Boolean,
    gender: Gender,
    modifier: Modifier = Modifier,
    onNameChange: (String) -> Unit = {},
    onGenderChange: (Int) -> Unit = {}
) {
    Column(modifier = modifier.padding(horizontal = 8.dp)) {
        Text(
            text = stringResource(R.string.sign_up_name_gender_title),
            style = KoinTheme.typography.medium16
        )

        Spacer(modifier = Modifier.height(16.dp))

        KoinUserBasicTextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = { onNameChange(it) },
            hint = stringResource(R.string.sign_up_name_field_hint),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            )
        )

        if (!isNameValid && name.isNotBlank()) {
            KoinUserTextFieldAlert(
                text = stringResource(R.string.sign_up_name_invalid),
                state = KoinUserTextFieldAlertState.Warning
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        KoinUserSingleChoiceRadioGroup(
            items = rememberGenderList(),
            selected = when (gender) {
                Gender.Man -> 0
                Gender.Woman -> 1
                Gender.Unknown -> null
            },
            onSelectedItemChange = {
                onGenderChange(it)
            }
        )
    }
}

@Composable
fun SignUpVerificationPhoneNumberStep(
    phoneNumber: String,
    phoneNumberState: VerificationMethodState,
    verificationCodeState: VerificationCodeState,
    verificationTimeLeft: Int,
    sessionId: String,
    modifier: Modifier = Modifier,
    isVerificationRequestInProgress: Boolean = false,
    onPhoneNumberChange: (String) -> Unit = {},
    onVerificationCodeSent: () -> Unit = {}
) {
    Spacer(modifier = Modifier.height(64.dp))

    Text(
        text = stringResource(R.string.sign_up_phone_number_title),
        style = KoinTheme.typography.medium16
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KoinUserBasicTextField(
            modifier = Modifier.weight(1f),
            value = phoneNumber,
            maxLength = PHONE_NUMBER_LENGTH,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            onValueChange = { onPhoneNumberChange(it) },
            hint = stringResource(R.string.sign_up_phone_number_field_hint),
            showTrailingClearButton = verificationCodeState !is VerificationCodeState.Valid,
            visualTransformation = KRPhoneNumberVisualTransformation()
        )

        Spacer(modifier = Modifier.width(16.dp))

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            FilledButton(
                modifier = Modifier.widthIn(min = 86.dp),
                text = if (phoneNumberState is VerificationMethodState.Sent) {
                    stringResource(R.string.sign_up_phone_number_resend_verification)
                } else {
                    stringResource(R.string.sign_up_phone_number_send_verification)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RebrandKoinTheme.colors.primary500
                ),
                shape = KoinTheme.shapes.extraSmall,
                textStyle = KoinTheme.typography.regular10,
                enabled = !isVerificationRequestInProgress &&
                    phoneNumber.isNotBlank() &&
                    phoneNumberState !is VerificationMethodState.CountExceeded &&
                    verificationCodeState !is VerificationCodeState.Valid &&
                    (phoneNumberState !is VerificationMethodState.Sent || verificationTimeLeft <= 0),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp),
                onClick = {
                    EventLogger.logSessionEvent(
                        action = EventAction.DA2,
                        category = EventCategory.CLICK,
                        label = AccountAnalyticsConstant.Label.SignUp.SEND_CODE,
                        value = AccountAnalyticsConstant.Value.SEND_VERIFICATION_CODE,
                        customSessionId = sessionId
                    )
                    onVerificationCodeSent()
                }
            )
        }
    }

    when (phoneNumberState) {
        VerificationMethodState.AlreadySignedUp -> PhoneNumberDuplicateMessage()
        VerificationMethodState.WrongFormat -> PhoneNumberInvalidMessage()
        VerificationMethodState.CountExceeded -> PhoneNumberRequestCountExceeded()
        is VerificationMethodState.Sent -> {
            VerificationCodeSentSuccessMessage(
                remainingCount = phoneNumberState.remainingCount
            )
        }

        else -> {
            // Do nothing
        }
    }
}

@Composable
fun SignUpVerificationCodeVerificationStep(
    verificationCode: String,
    verificationCodeState: VerificationCodeState,
    verificationTimeLeft: Int,
    onVerificationCodeChange: (String) -> Unit = {},
    checkVerificationCode: () -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    val isVerificationEnabled = verificationCodeState !is VerificationCodeState.Valid &&
        verificationCodeState !is VerificationCodeState.Expired &&
        verificationTimeLeft > 0

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Spacer(modifier = Modifier.height(24.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            KoinUserBasicTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                value = verificationCode,
                maxLength = VERIFICATION_CODE_LENGTH,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                onValueChange = { onVerificationCodeChange(it) },
                hint = stringResource(R.string.sign_up_verification_code_field_hint),
                enabled = isVerificationEnabled
            )

            if (verificationCodeState is VerificationCodeState.None || verificationCodeState != VerificationCodeState.Valid) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Text(
                        modifier = Modifier.padding(end = if (verificationCode.isBlank()) 8.dp else 28.dp),
                        text = verificationTimeLeft.secondToMinute(),
                        style = KoinTheme.typography.regular14,
                        color = RebrandKoinTheme.colors.neutral500
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            FilledButton(
                modifier = Modifier.widthIn(min = 86.dp),
                text = stringResource(R.string.sign_up_verification_code_check),
                textStyle = KoinTheme.typography.regular10,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RebrandKoinTheme.colors.primary500
                ),
                shape = KoinTheme.shapes.extraSmall,
                enabled = verificationCode.isNotBlank() && isVerificationEnabled,
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp),
                onClick = {
                    checkVerificationCode()
                }
            )
        }
    }

    if (verificationCodeState != VerificationCodeState.None) {
        KoinUserTextFieldAlert(
            text = when (verificationCodeState) {
                VerificationCodeState.Valid -> stringResource(R.string.sign_up_verification_code_correct)
                VerificationCodeState.NotValid -> stringResource(R.string.sign_up_verification_code_incorrect)
                VerificationCodeState.Expired -> stringResource(R.string.sign_up_verification_code_timeout)
                else -> "" // Not used
            },
            state = if (verificationCodeState is VerificationCodeState.Valid) {
                KoinUserTextFieldAlertState.Success
            } else {
                KoinUserTextFieldAlertState.Warning
            }
        )
    }
}

@Composable
private fun VerificationCodeSentSuccessMessage(
    remainingCount: Int
) {
    Row {
        KoinUserTextFieldAlert(
            text = stringResource(R.string.sign_up_verification_code_sent),
            state = KoinUserTextFieldAlertState.Success
        )

        Text(" ") // Space

        Text(
            text = stringResource(
                R.string.sign_up_verification_code_remaining_count,
                remainingCount
            ),
            color = RebrandKoinTheme.colors.neutral500,
            style = KoinTheme.typography.regular12
        )
    }
}

@Composable
private fun PhoneNumberDuplicateMessage() {
    val context = LocalContext.current

    Spacer(modifier = Modifier.height(8.dp))

    Column {
        Row {
            KoinUserTextFieldAlert(
                text = stringResource(R.string.sign_up_phone_number_duplicated),
                state = KoinUserTextFieldAlertState.Error
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .noRippleClickable {
                        val intent = Intent(context, SignInActivity::class.java)
                        context.startActivity(intent)
                        (context as Activity).finish()
                    },
                text = stringResource(R.string.sign_up_phone_number_already_sign_up),
                color = RebrandKoinTheme.colors.primary500,
                style = KoinTheme.typography.regular12
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.sign_up_phone_number_never_sign_up_before),
                color = RebrandKoinTheme.colors.neutral500,
                style = KoinTheme.typography.regular12
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                modifier = Modifier.noRippleClickable {
                    val intent =
                        Intent(Intent.ACTION_VIEW).apply {
                            data = CONTACT_URL.toUri()
                        }
                    context.startActivity(intent)
                },
                text = stringResource(R.string.sign_up_phone_number_never_sign_up_before_inquiry),
                color = RebrandKoinTheme.colors.primary500,
                style = KoinTheme.typography.regular12
            )
        }
    }
}

@Composable
private fun PhoneNumberInvalidMessage() {
    KoinUserTextFieldAlert(
        text = stringResource(R.string.sign_up_phone_number_invalid),
        state = KoinUserTextFieldAlertState.Warning
    )
}

@Composable
private fun PhoneNumberRequestCountExceeded() {
    KoinUserTextFieldAlert(
        text = stringResource(R.string.sign_up_phone_number_code_request_exceeded),
        state = KoinUserTextFieldAlertState.Error
    )
}

private fun handleSideEffect(
    sideEffect: SignUpVerificationSideEffect,
    onStartTimer: () -> Unit,
    onStopTimer: () -> Unit
) {
    when (sideEffect) {
        SignUpVerificationSideEffect.StartTimer -> onStartTimer()
        SignUpVerificationSideEffect.StopTimer -> onStopTimer()
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpVerificationPreview() {
    SignUpVerificationImpl(
        name = "홍길동",
        isNameValid = true,
        gender = Gender.Man,
        phoneNumber = "01012345678",
        phoneNumberState = VerificationMethodState.None,
        verificationCode = "123456",
        verificationCodeState = VerificationCodeState.None,
        verificationTimeLeft = 180,
        step = SignUpVerificationStep.INITIAL,
        enabled = true,
        sessionId = ""
    )
}

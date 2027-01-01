package `in`.koreatech.koin.feature.user.component

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.component.button.FilledButton
import `in`.koreatech.koin.core.designsystem.theme.KoinTheme
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.util.KRPhoneNumberVisualTransformation
import `in`.koreatech.koin.feature.user.PHONE_NUMBER_LENGTH
import `in`.koreatech.koin.feature.user.model.VerificationCodeState
import `in`.koreatech.koin.feature.user.model.VerificationMethodState

@Composable
internal fun VerificationMethodInput(
    isSms: Boolean,
    verificationMethod: String,
    verificationMethodState: VerificationMethodState,
    verificationCodeState: VerificationCodeState,
    verificationTimeLeft: Int,
    isLoading: Boolean,
    hint: String,
    buttonText: String,
    modifier: Modifier = Modifier,
    onVerificationMethodChange: (String) -> Unit = {},
    onVerificationCodeRequest: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KoinUserBasicTextField(
            modifier = Modifier.weight(1f),
            value = verificationMethod,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isSms) KeyboardType.Number else KeyboardType.Email,
                imeAction = ImeAction.Done
            ),
            hint = hint,
            onValueChange = onVerificationMethodChange,
            maxLength = if (isSms) PHONE_NUMBER_LENGTH else Int.MAX_VALUE,
            visualTransformation = if (isSms) KRPhoneNumberVisualTransformation() else VisualTransformation.None
        )

        Spacer(modifier = Modifier.width(16.dp))

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            FilledButton(
                modifier = Modifier.widthIn(min = 86.dp),
                text = buttonText,
                textStyle = KoinTheme.typography.regular10,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RebrandKoinTheme.colors.primary500
                ),
                shape = KoinTheme.shapes.extraSmall,
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp),
                onClick = onVerificationCodeRequest,
                enabled = !isLoading &&
                    verificationMethod.isNotBlank() &&
                    verificationCodeState !is VerificationCodeState.Valid &&
                    verificationMethodState !is VerificationMethodState.CountExceeded &&
                    (verificationMethodState !is VerificationMethodState.Sent || verificationTimeLeft <= 0)
            )
        }
    }
}

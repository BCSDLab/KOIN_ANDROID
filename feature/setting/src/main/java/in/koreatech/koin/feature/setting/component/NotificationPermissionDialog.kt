package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.setting.R

private const val DIALOG_DIM_AMOUNT = 0.7f
private val DialogShape = RoundedCornerShape(8.dp)

@Composable
fun NotificationPermissionDialog(
    onDismissRequest: () -> Unit,
    onConfirmClick: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { dialogWindow?.setDimAmount(DIALOG_DIM_AMOUNT) }

        Column(
            modifier = Modifier
                .width(270.dp)
                .background(color = RebrandKoinTheme.colors.neutral0, shape = DialogShape)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.setting_notification_permission_dialog_title),
                    style = RebrandKoinTheme.typography.bold16,
                    color = RebrandKoinTheme.colors.neutral700,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.setting_notification_permission_dialog_message),
                    style = RebrandKoinTheme.typography.regular12,
                    color = RebrandKoinTheme.colors.neutral500,
                    textAlign = TextAlign.Center
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogButton(
                    text = stringResource(R.string.setting_notification_permission_dialog_negative),
                    textColor = RebrandKoinTheme.colors.neutral500,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = RebrandKoinTheme.colors.neutral300,
                        shape = DialogShape
                    ),
                    onClick = onDismissRequest
                )
                DialogButton(
                    text = stringResource(R.string.setting_notification_permission_dialog_positive),
                    textColor = RebrandKoinTheme.colors.neutral0,
                    modifier = Modifier.background(
                        color = RebrandKoinTheme.colors.primary500,
                        shape = DialogShape
                    ),
                    onClick = onConfirmClick
                )
            }
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(width = 88.dp, height = 40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = RebrandKoinTheme.typography.medium14,
            color = textColor
        )
    }
}

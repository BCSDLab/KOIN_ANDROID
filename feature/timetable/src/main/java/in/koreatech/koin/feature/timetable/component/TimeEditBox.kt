package `in`.koreatech.koin.feature.timetable.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.component.icon.StableIcon
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.R
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal val timetableTimeInputPadding = 5.5.dp

private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun TimeEditBox(
    localTime: LocalTime,
    content: CustomExtraContentState,
    modifier: Modifier = Modifier,
    onClick: (content: CustomExtraContentState, visible: Boolean) -> Unit = { _, _ -> }
) {
    Row(
        modifier =
        modifier
            .background(Color.White)
            .border(
                width = 0.5.dp,
                color = if (content.isError)RebrandKoinTheme.colors.primary600 else RebrandKoinTheme.colors.neutral300,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(timetableTimeInputPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text =
            if (localTime == LocalTime.of(23, 59)) {
                "24:00"
            } else {
                localTime.format(hourFormatter)
            },
            style = RebrandKoinTheme.typography.bold12,
            color = RebrandKoinTheme.colors.neutral800,
            modifier = Modifier.padding(start = (3.5).dp)
        )

        IconButton(
            onClick = { onClick(content, true) },
            modifier = Modifier.size(20.dp)
        ) {
            StableIcon(
                drawableResId = R.drawable.ic_arrow_up_down
            )
        }
    }
}

@Preview
@Composable
private fun TimeEditBoxPreview() {
    TimeEditBox(
        localTime = LocalTime.of(9, 0),
        content = CustomExtraContentState()
    )
}

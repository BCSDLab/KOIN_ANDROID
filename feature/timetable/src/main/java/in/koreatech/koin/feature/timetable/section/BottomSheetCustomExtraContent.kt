package `in`.koreatech.koin.feature.timetable.section

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.noRippleClickable
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.R
import `in`.koreatech.koin.feature.timetable.component.TimetableInputField
import `in`.koreatech.koin.feature.timetable.component.TimetableTimeContentRow
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState

@Composable
fun BottomSheetCustomExtraContent(
    customContent: CustomExtraContentState,
    modifier: Modifier = Modifier,
    onClickCancel: (id: Int) -> Unit = {},
    onPlaceNameChange: (id: Int, text: String) -> Unit,
    onDayOfWeekChange: (content: CustomExtraContentState) -> Unit = { },
    onClickStartTime: (content: CustomExtraContentState, visible: Boolean) -> Unit = { _, _ -> },
    onClickEndTime: (content: CustomExtraContentState, visible: Boolean) -> Unit = { _, _ -> }
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(
                width = 0.5.dp,
                color = RebrandKoinTheme.colors.neutral300,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Icon(
                modifier = Modifier
                    .size(16.dp)
                    .noRippleClickable(onClick = { onClickCancel(customContent.id) }),
                imageVector = ImageVector.vectorResource(R.drawable.ic_close_round),
                contentDescription = null,
                tint = RebrandKoinTheme.colors.neutral800
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            TimetableTimeContentRow(
                customContent = customContent,
                onDayOfWeekChange = onDayOfWeekChange,
                onClickStartTime = onClickStartTime,
                onClickEndTime = onClickEndTime
            )
            if (customContent.isError) {
                Text(
                    text = stringResource(R.string.timetable_error_input_field_duplication_time),
                    style = RebrandKoinTheme.typography.regular12,
                    color = RebrandKoinTheme.colors.sub500,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            TimetableInputField(
                text = customContent.place,
                isError = customContent.isPlaceError,
                title = stringResource(id = R.string.timetable_input_field_title_place),
                maxLength = 30,
                onValueChange = {
                    onPlaceNameChange(customContent.id, it)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomSheetCustomExtraContentPreview() {
    BottomSheetCustomExtraContent(
        customContent = CustomExtraContentState(),
        modifier = Modifier.padding(10.dp),
        onPlaceNameChange = { _, _ -> }
    )
}

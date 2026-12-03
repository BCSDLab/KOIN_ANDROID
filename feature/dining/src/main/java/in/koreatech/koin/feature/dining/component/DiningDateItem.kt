package `in`.koreatech.koin.feature.dining.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.util.DateFormatUtil
import `in`.koreatech.koin.domain.util.TimeUtil
import java.time.ZoneId
import java.util.Date

@Composable
fun DiningDateItem(
    date: Date,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (Date) -> Unit = {}
) {
    val currentDate = remember { TimeUtil.getCurrentTime() }
    val isToday = remember { TimeUtil.getDateDifferenceInDays(currentDate, date) == 0 }
    val isBeforeDate = remember { date <= currentDate }
    Column(
        modifier = modifier.selectable(
            selected = isSelected,
            role = Role.Tab,
            indication = null,
            interactionSource = remember { MutableInteractionSource() }
        ) { onClick(date) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = DateFormatUtil.getDayOfWeek(date),
            style = RebrandKoinTheme.typography.regular13,
            color = if (isBeforeDate) RebrandKoinTheme.colors.neutral500 else RebrandKoinTheme.colors.neutral800
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = if (isSelected) RebrandKoinTheme.colors.primary500 else RebrandKoinTheme.colors.neutral0,
                    shape = CircleShape
                ).then(
                    if (isToday) {
                        Modifier.border(1.dp, RebrandKoinTheme.colors.primary500, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().dayOfMonth.toString(),
                style = RebrandKoinTheme.typography.medium16,
                color = when {
                    isSelected -> RebrandKoinTheme.colors.neutral0
                    isToday -> RebrandKoinTheme.colors.primary500
                    isBeforeDate -> RebrandKoinTheme.colors.neutral500
                    else -> RebrandKoinTheme.colors.neutral800
                }
            )
        }
        Spacer(Modifier.height(5.dp))
        Spacer(
            Modifier
                .size(12.dp, 2.dp)
                .border(
                    1.dp,
                    color = if (isToday) RebrandKoinTheme.colors.primary500 else RebrandKoinTheme.colors.neutral0,
                    shape = RebrandKoinTheme.shapes.extraLarge
                )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DiningDateItemCurrentPreview() {
    DiningDateItem(
        date = TimeUtil.getCurrentTime(),
        isSelected = false
    )
}

@Preview(showBackground = true)
@Composable
private fun DiningDateItemAfterPreview() {
    DiningDateItem(
        date = TimeUtil.getNextDayDate(TimeUtil.getCurrentTime()),
        isSelected = false
    )
}

@Preview(showBackground = true)
@Composable
private fun DiningDateItemSeletedPreview() {
    DiningDateItem(
        date = TimeUtil.getCurrentTime(),
        isSelected = true
    )
}

package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.model.TimetableColor
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.view.dialog.ScheduleDuplicationDialog
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScheduleDuplicationDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `충돌_안내에_등록된_수업의_이름과_시간과_새_시간을_고르라는_안내가_나온다`() {
        show(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))
        assertNotice("월 9-10")
    }

    @Test
    fun `금요일_마지막_칸의_충돌은_자정까지로_안내한다`() {
        show(DayOfWeek.FRIDAY, LocalTime.of(23, 30), LocalTime.of(23, 59))
        assertNotice("금 23:30-24")
    }

    private fun assertNotice(interval: String) {
        compose.onNodeWithText("일정이 중복돼요.").assertIsDisplayed()
        compose.onNode(hasText("Optics lab", substring = true) and hasText(interval, substring = true) and hasText("다른 시간", substring = true)).assertIsDisplayed()
    }

    private fun show(day: DayOfWeek, start: LocalTime, end: LocalTime) {
        val event = TimetableEvent(id = 501, lectureId = 41, name = "Optics lab", color = TimetableColor(Color.Blue, Color.Cyan), dayOfWeek = day, start = start, end = end)
        compose.setContent { RebrandKoinTheme { ScheduleDuplicationDialog(timetableEvent = event, onConfirm = {}, onDismiss = {}) } }
    }
}

package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.model.TimetableColor
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.section.TimetableContent
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableContentLayoutUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val first = meeting(501, "Ink", DayOfWeek.MONDAY, "10:00", "10:30")
    private val next = meeting(502, "Dye", DayOfWeek.MONDAY, "10:30", "11:00")
    private val long = meeting(503, "Clay", DayOfWeek.FRIDAY, "10:30", "12:30")

    @Test
    fun `강의_블록은_각자_해당하는_요일_머리글_아래_놓인다`() {
        show()
        val monday = block("Ink")
        val friday = block("Clay")
        assertTrue(label("월").center.x in monday.left..monday.right)
        assertTrue(label("금").center.x in friday.left..friday.right)
        assertTrue(monday.right <= friday.left)
    }

    @Test
    fun `열_시_반에_시작하는_강의는_열_시와_열한_시_사이_중간에_놓인다`() {
        show()
        val ten = block("Ink")
        assertTrue(label("10").center.y in ten.top..ten.bottom)
        assertEquals(ten.top + hourHeight() / 2, block("Dye").top, 2f)
    }

    @Test
    fun `앞_강의의_끝과_다음_강의의_시작이_같으면_블록의_경계가_맞닿는다`() {
        show()
        assertEquals(block("Ink").bottom, block("Dye").top, 2f)
    }

    @Test
    fun `두_시간_강의_높이는_시간_눈금_두_칸과_같다`() {
        show()
        assertEquals(hourHeight() * 2, block("Clay").height, 2f)
    }

    @Test
    fun `자정에_끝나는_금요일의_마지막_블록도_반_칸_높이로_표시된다`() {
        show(listOf(meeting(504, "Wax", DayOfWeek.FRIDAY, "23:30", "23:59")), range = 15, rowHeight = 28.dp)
        val late = compose.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        val hour = label("23").top - label("22").top
        assertTrue(label("금").center.x in late.left..late.right)
        assertEquals(hour / 2, late.height, 2f)
    }

    private fun label(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
    private fun hourHeight() = label("11").top - label("10").top
    private fun block(title: String) = compose.onNode(hasClickAction() and (hasText(title) or hasAnyDescendant(hasText(title)))).fetchSemanticsNode().boundsInRoot

    private fun show(events: List<TimetableEvent> = listOf(first, next, long), range: Int = 4, rowHeight: Dp = 64.dp) = compose.setContent {
        RebrandKoinTheme { TimetableContent(range = range, events = events, height = rowHeight) }
    }

    private fun meeting(id: Int, name: String, day: DayOfWeek, start: String, end: String) = TimetableEvent(
        id = id,
        lectureId = id - 400,
        name = name,
        dayOfWeek = day,
        color = TimetableColor(header = Color.Blue, content = Color.Cyan),
        start = LocalTime.parse(start),
        end = LocalTime.parse(end)
    )
}

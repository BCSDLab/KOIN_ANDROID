package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.graphics.Color
import `in`.koreatech.koin.feature.timetable.model.TimetableColor
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.state.CustomContentState
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import `in`.koreatech.koin.feature.timetable.utils.duplicationByTimeTableEvents
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CustomContentStateTest {
    @Test
    fun `월요일의_모든_반시간_구간은_0번부터_순서대로_배정된다`() = assertAllIntervals(DayOfWeek.MONDAY, 0)

    @Test
    fun `화요일의_모든_반시간_구간은_100번부터_순서대로_배정된다`() = assertAllIntervals(DayOfWeek.TUESDAY, 100)

    @Test
    fun `수요일의_모든_반시간_구간은_200번부터_순서대로_배정된다`() = assertAllIntervals(DayOfWeek.WEDNESDAY, 200)

    @Test
    fun `목요일의_모든_반시간_구간은_300번부터_순서대로_배정된다`() = assertAllIntervals(DayOfWeek.THURSDAY, 300)

    @Test
    fun `금요일의_모든_반시간_구간은_400번부터_순서대로_배정된다`() = assertAllIntervals(DayOfWeek.FRIDAY, 400)

    @Test
    fun `반에_시작하는_수업은_종료_시각_직전_칸까지_차지한다`() =
        assertEquals(listOf(101, 102, 103), slots(DayOfWeek.TUESDAY, "09:30", "11:00"))

    @Test
    fun `금요일_자정에_끝나는_마지막_반시간은_429번이다`() = assertEquals(listOf(429), slots(DayOfWeek.FRIDAY, "23:30", "23:59"))

    @Test
    fun `장소마다_그곳에서_진행하는_수업_시간이_연결된다`() {
        val expected = listOf("Design studio" to listOf(302, 303), "Kiln room" to listOf(101, 102, 103))
        assertEquals(expected, twoPlaces().map { it.place to it.classTime.sorted() }.sortedBy { it.first })
    }

    @Test
    fun `각_수업에_입력한_시간표명이_담긴다`() =
        assertEquals(listOf("Ceramic design", "Ceramic design"), twoPlaces().map { it.name })

    @Test
    fun `각_수업에_입력한_교수명이_담긴다`() = assertEquals(listOf("Mira Lee", "Mira Lee"), twoPlaces().map { it.professor })

    @Test
    fun `앞쪽_반시간이_겹치면_충돌한다`() = assertNotNull(conflict("12:30", "13:30"))

    @Test
    fun `뒤쪽_반시간이_겹치면_충돌한다`() = assertNotNull(conflict("14:30", "15:30"))

    @Test
    fun `등록된_수업이_새_수업_안에_들어가면_충돌한다`() = assertNotNull(conflict("13:30", "14:00"))

    @Test
    fun `새_수업이_등록된_수업_안에_들어가면_충돌한다`() = assertNotNull(conflict("12:30", "15:30"))

    @Test
    fun `같은_요일에_시간이_일치하면_충돌한다`() = assertNotNull(conflict("13:00", "15:00"))

    @Test
    fun `등록된_수업이_새_수업_시작과_동시에_끝나면_충돌하지_않는다`() = assertNull(conflict("12:00", "13:00"))

    @Test
    fun `등록된_수업이_새_수업_종료와_동시에_시작하면_충돌하지_않는다`() = assertNull(conflict("15:00", "16:00"))

    @Test
    fun `요일이_다르면_같은_시각에도_충돌하지_않는다`() = assertNull(conflict("13:00", "15:00", DayOfWeek.TUESDAY))

    @Test
    fun `등록된_수업이_없으면_충돌하지_않는다`() = assertNull(draft(afternoon).duplicationByTimeTableEvents(emptyList()))

    @Test
    fun `같은_요일에도_수업_사이에_한_시간이_비면_충돌하지_않는다`() = assertNull(conflict("11:00", "12:00"))

    @Test
    fun `두_번째로_입력한_수업도_충돌을_찾는다`() {
        val entry = draft(meeting(DayOfWeek.MONDAY, "09:00", "09:30"), afternoon.copy(id = 8))
        assertNotNull(entry.duplicationByTimeTableEvents(listOf(event(DayOfWeek.WEDNESDAY, "13:00", "15:00", 4))))
    }

    @Test
    fun `두_번째_등록된_수업도_충돌을_찾는다`() {
        val events = listOf(event(DayOfWeek.FRIDAY, "13:00", "15:00", 3), event(DayOfWeek.WEDNESDAY, "13:00", "15:00", 4))
        assertNotNull(draft(afternoon).duplicationByTimeTableEvents(events))
    }

    private val afternoon = meeting(DayOfWeek.WEDNESDAY, "13:00", "15:00")

    private fun conflict(start: String, end: String, day: DayOfWeek = DayOfWeek.WEDNESDAY) =
        draft(afternoon).duplicationByTimeTableEvents(listOf(event(day, start, end, 4)))

    @Test
    fun `같은_요일의_모든_두_구간은_반시간을_공유할_때만_충돌한다`() {
        val day = DayOfWeek.WEDNESDAY
        val times = clockBoundaries()
        val ranges = (0 until 30).flatMap { start -> (start + 1..30).map { end -> start to end } }
        val drafts = ranges.map { (start, end) -> draft(meeting(day, times[start], times[end])) }
        val registered = ranges.map { (start, end) -> listOf(event(day, times[start], times[end], 71)) }
        for ((a, candidate) in drafts.withIndex()) {
            val (start, end) = ranges[a]
            for ((b, events) in registered.withIndex()) {
                val (otherStart, otherEnd) = ranges[b]
                val expected = start < otherEnd && otherStart < end
                val actual = candidate.duplicationByTimeTableEvents(events) != null
                if (actual != expected) assertEquals("${times[start]}–${times[end]} / ${times[otherStart]}–${times[otherEnd]}", expected, actual)
            }
        }
    }

    private fun clockBoundaries() = (0 until 30).map { LocalTime.of(9 + it / 2, it % 2 * 30).toString() } + "23:59"

    private fun assertAllIntervals(day: DayOfWeek, base: Int) {
        val times = clockBoundaries()
        for (start in 0 until 30) {
            for (end in start + 1..30) {
                val expected = (base + start until base + end).toList()
                assertEquals("$day ${times[start]}–${times[end]}", expected, slots(day, times[start], times[end]))
            }
        }
    }

    private fun slots(day: DayOfWeek, start: String, end: String) =
        draft(meeting(day, start, end)).toLectures().single().classTime

    private fun twoPlaces() = draft(
        meeting(DayOfWeek.TUESDAY, "09:30", "11:00").copy(id = 2, place = "Kiln room"),
        meeting(DayOfWeek.THURSDAY, "10:00", "11:00").copy(id = 5, place = "Design studio")
    ).toLectures()

    private fun draft(vararg meetings: CustomExtraContentState) =
        CustomContentState(schedule = "Ceramic design", professor = "Mira Lee", data = persistentListOf(*meetings))

    private fun meeting(day: DayOfWeek, start: String, end: String) =
        CustomExtraContentState(dayOfWeek = day, startTime = LocalTime.parse(start), endTime = LocalTime.parse(end), place = "Gallery")

    private fun event(day: DayOfWeek, start: String, end: String, id: Int) = TimetableEvent(
        id = id,
        lectureId = id,
        name = "Printmaking",
        color = TimetableColor(header = Color.Black, content = Color.White),
        dayOfWeek = day,
        start = LocalTime.parse(start),
        end = LocalTime.parse(end)
    )
}

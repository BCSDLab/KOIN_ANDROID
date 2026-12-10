package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectureClassInfo
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.feature.timetable.utils.getTimetableEvents
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimetableLecturesEventMappingTest {
    @Test
    fun `연속된_칸은_시작부터_마지막_칸의_끝까지_하나의_블록이_된다`() {
        assertEquals(listOf(block(DayOfWeek.TUESDAY, "10:00", "11:30")), blocks(102, 103, 104))
    }

    @Test
    fun `같은_요일이라도_빈_칸을_건너뛰면_두_블록이_된다`() {
        val expected = listOf(block(DayOfWeek.TUESDAY, "10:00", "11:00"), block(DayOfWeek.TUESDAY, "11:30", "12:00"))
        assertEquals(expected, blocks(102, 103, 105))
    }

    @Test
    fun `여러_요일의_시간은_각각_그_요일의_블록이_된다`() {
        val expected = listOf(block(DayOfWeek.MONDAY, "09:00", "09:30"), block(DayOfWeek.FRIDAY, "09:00", "09:30"))
        assertEquals(expected, blocks(0, 400))
    }

    @Test
    fun `금요일_마지막_한_칸은_자정까지_이르는_금요일_블록이다`() {
        assertEquals(listOf(block(DayOfWeek.FRIDAY, "23:30", "23:59")), blocks(429))
    }

    @Test
    fun `여러_강의실을_쓰는_등록_강의는_각_강의실을_해당_시간에_배치한다`() {
        val course = Lecture(id = 41, classTime = listOf(0, 1), name = "Optics", professor = "Nora", place = "Lab", department = "Science")
        val registered = course.toTimetableLecture().copy(
            id = 501,
            classInfos = listOf(TimetableLectureClassInfo(listOf(0, 1), "Lab"), TimetableLectureClassInfo(listOf(403), "Hall"))
        )
        val schedule = TimetableLectures(timetableFrameId = 67, timetable = listOf(registered), grades = 0, totalGrades = 0)
        val rooms = schedule.getTimetableEvents().associate { it.place to Triple(it.dayOfWeek, it.start, it.end) }
        assertEquals(mapOf("Lab" to block(DayOfWeek.MONDAY, "09:00", "10:00"), "Hall" to block(DayOfWeek.FRIDAY, "10:30", "11:00")), rooms)
    }

    @Test
    fun `같은_등록_수업의_강의실이_곧이어_바뀌면_그_경계를_각_블록에_남긴다`() {
        val registered = optics.toTimetableLecture().copy(
            id = 501,
            classInfos = listOf(TimetableLectureClassInfo(listOf(101, 102), "Lab"), TimetableLectureClassInfo(listOf(103, 104), "Hall"))
        )
        val actual = events(registered).map { (it.id to it.place) to Triple(it.dayOfWeek, it.start, it.end) }.sortedBy { it.second.second }
        assertEquals(listOf((501 to "Lab") to block(DayOfWeek.TUESDAY, "09:30", "10:30"), (501 to "Hall") to block(DayOfWeek.TUESDAY, "10:30", "11:30")), actual)
    }

    @Test
    fun `같은_이름과_강의실이어도_서로_다른_등록_수업을_합치지_않는다`() {
        val first = optics.copy(classTime = listOf(401, 402)).toTimetableLecture().copy(id = 501)
        val next = optics.copy(id = 72, classTime = listOf(403, 404), professor = "Jin").toTimetableLecture().copy(id = 802)
        val actual = events(first, next).map { it.id to Triple(it.dayOfWeek, it.start, it.end) }.sortedBy { it.first }
        assertEquals(listOf(501 to block(DayOfWeek.FRIDAY, "09:30", "10:30"), 802 to block(DayOfWeek.FRIDAY, "10:30", "11:30")), actual)
    }

    @Test
    fun `순서가_섞인_시간_칸도_실제_시간대별로_나누고_모든_블록에_등록_식별자를_남긴다`() {
        val course = optics.copy(classTime = listOf(106, 403, 102, 105, 103)).toTimetableLecture().copy(id = 701)
        val actual = events(course).map { it.id to Triple(it.dayOfWeek, it.start, it.end) }.sortedWith(compareBy({ it.second.first }, { it.second.second }))
        val intervals = listOf(block(DayOfWeek.TUESDAY, "10:00", "11:00"), block(DayOfWeek.TUESDAY, "11:30", "12:30"), block(DayOfWeek.FRIDAY, "10:30", "11:00"))
        assertEquals(intervals.map { 701 to it }, actual)
    }

    private val optics = Lecture(id = 41, classTime = listOf(0, 1), name = "Optics", professor = "Nora", place = "Lab", department = "Science")

    private fun events(vararg rows: TimetableLecture) = TimetableLectures(timetableFrameId = 67, timetable = rows.toList(), grades = 0, totalGrades = 0).getTimetableEvents()

    private fun blocks(vararg slots: Int): List<Triple<DayOfWeek?, LocalTime, LocalTime>> {
        val course = Lecture(id = 41, classTime = slots.toList(), name = "Optics", professor = "Nora", place = "Lab", department = "Science")
        val schedule = TimetableLectures(timetableFrameId = 67, timetable = listOf(course.toTimetableLecture().copy(id = 501)), grades = 0, totalGrades = 0)
        return schedule.getTimetableEvents().map { Triple(it.dayOfWeek, it.start, it.end) }.sortedWith(compareBy({ it.first }, { it.second }))
    }

    private fun block(day: DayOfWeek, start: String, end: String) = Triple(day, LocalTime.parse(start), LocalTime.parse(end))
}

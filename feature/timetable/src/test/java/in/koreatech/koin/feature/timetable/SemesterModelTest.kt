package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.feature.timetable.model.SemesterModel
import `in`.koreatech.koin.feature.timetable.model.SemesterType
import org.junit.Assert.assertEquals
import org.junit.Test

class SemesterModelTest {
    @Test
    fun `봄학기는_해당_연도_일학기로_요청한다`() = assertEquals("20241", SemesterModel(2024, SemesterType.Spring).toSemester())

    @Test
    fun `여름학기는_해당_연도_여름으로_요청한다`() = assertEquals("2024-여름", SemesterModel(2024, SemesterType.Summer).toSemester())

    @Test
    fun `가을학기는_해당_연도_이학기로_요청한다`() = assertEquals("20242", SemesterModel(2024, SemesterType.Fall).toSemester())

    @Test
    fun `겨울학기는_해당_연도_겨울로_요청한다`() = assertEquals("2024-겨울", SemesterModel(2024, SemesterType.Winter).toSemester())
}

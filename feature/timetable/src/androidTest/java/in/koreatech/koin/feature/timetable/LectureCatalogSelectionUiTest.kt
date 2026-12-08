package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.feature.timetable.component.LectureBox
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.utils.getTimetableEvents
import `in`.koreatech.koin.feature.timetable.view.dialog.SelectDepartmentDialog
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LectureCatalogSelectionUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val preview = mutableListOf<List<TimetableEvent>>()
    private val course = Lecture(id = 41, classTime = listOf(102, 103), name = "Field botany", department = "Biology", professor = "Nora", place = "Garden")
    private val mutations = mutableListOf<Pair<String, Int>>()
    private val selections = mutableListOf<String>()
    private var dismissed = false

    @Test
    fun `목록의_강의를_누르면_선택한_요일과_시간을_미리_보여준다`() {
        showCourse()
        compose.onNodeWithText("Field botany").performClick()
        compose.runOnIdle {
            val intervals = preview.last().map { Triple(it.dayOfWeek, it.start, it.end) }
            assertEquals(listOf(Triple(DayOfWeek.TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))), intervals)
        }
    }

    @Test
    fun `선택한_강의를_다시_누르면_미리보기를_지운다`() {
        showCourse()
        compose.onNodeWithText("Field botany").performClick()
        compose.runOnIdle { assertEquals(1, preview.last().size) }
        compose.onNodeWithText("Field botany").performClick()
        compose.runOnIdle { assertEquals(emptyList<TimetableEvent>(), preview.last()) }
    }

    @Test
    fun `다른_동명_분반만_등록되어_있으면_버튼은_이_강의의_추가를_요청한다`() {
        showCourse(registered = course.copy(id = 91, classTime = listOf(401, 402)))
        clickMutation()
        compose.runOnIdle { assertEquals(listOf("add" to 41), mutations) }
    }

    @Test
    fun `개설_강의가_등록되어_있으면_버튼은_개설_식별자로_삭제를_요청한다`() {
        showCourse(registered = course)
        clickMutation()
        compose.runOnIdle { assertEquals(listOf("remove" to 41), mutations) }
    }

    @Test
    fun `학과를_고르고_완료하면_선택한_학과를_전달한다`() {
        showDepartments()
        compose.onNodeWithText("Biology").performClick()
        compose.onNodeWithText("완료").performClick()
        compose.runOnIdle { assertEquals(listOf("Biology"), selections) }
    }

    @Test
    fun `선택한_학과를_다시_누르고_완료하면_학과_필터가_해제된다`() {
        showDepartments()
        compose.onNodeWithText("Arts").performClick()
        compose.onNodeWithText("완료").performClick()
        compose.runOnIdle { assertEquals(listOf(""), selections) }
    }

    @Test
    fun `다른_학과를_고르고_취소하면_학과_변경을_적용하지_않는다`() {
        showDepartments()
        compose.onNodeWithText("Biology").performClick()
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle {
            assertEquals(true, dismissed)
            assertEquals(emptyList<String>(), selections)
        }
    }

    private fun showDepartments() = compose.setContent {
        RebrandKoinTheme {
            SelectDepartmentDialog(department = "Arts", departments = listOf("Arts", "Biology"), onConfirm = { selections.add(it) }, onDismiss = { dismissed = true })
        }
    }

    private fun clickMutation() = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()

    private fun showCourse(registered: Lecture? = null) {
        val selected = mutableStateOf<Lecture?>(null)
        val entries = listOfNotNull(registered?.toTimetableLecture()?.copy(id = 904))
        val events = TimetableLectures(timetableFrameId = 67, timetable = entries, grades = 0, totalGrades = 0).getTimetableEvents()
        compose.setContent {
            RebrandKoinTheme {
                LectureBox(
                    position = 0,
                    lecture = course,
                    selectedLecture = selected.value,
                    timetableEvents = events,
                    onClickAddLecture = { mutations.add("add" to it.id) },
                    onClickRemoveLecture = { mutations.add("remove" to it.id) },
                    onSelectedLecture = { selected.value = it },
                    onClickLecture = { preview.add(it) }
                )
            }
        }
    }
}

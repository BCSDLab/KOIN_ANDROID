package `in`.koreatech.koin.feature.timetable

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.feature.timetable.section.TimetableBottomSheetBasic
import `in`.koreatech.koin.feature.timetable.view.LectureBottomSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LectureBottomSheetUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val optics = Lecture(id = 41, classTime = listOf(101, 102), name = "Optics", department = "Physics", professor = "Nora", place = "Lab")
    private val studio = optics.copy(id = 59, classTime = listOf(401, 402), name = "Studio")
    private val query = mutableStateOf("")
    private val results = mutableStateOf(listOf(optics, studio))
    private val typed = mutableListOf<String>()

    @Test
    fun `강의_목록에서_검색어를_입력하면_입력한_문자열을_전달한다`() {
        showSearch()
        compose.onNode(hasSetTextAction()).performTextReplacement("pti")
        compose.runOnIdle { assertEquals(listOf("pti"), typed) }
    }

    @Test
    fun `강의_검색_결과가_바뀌면_이전_강의는_사라지고_새_목록이_보인다`() {
        showSearch()
        compose.onNodeWithText("Studio").assertIsDisplayed()
        compose.runOnIdle { results.value = listOf(optics) }
        compose.onNodeWithText("Studio").assertDoesNotExist()
        compose.onNodeWithText("Optics").assertIsDisplayed()
    }

    @Test
    fun `같은_이름의_다른_강의를_열면_상세에_선택한_강의의_교수명이_보인다`() {
        val first = optics.toTimetableLecture().copy(id = 501)
        val second = studio.copy(name = "Optics", professor = "Jin").toTimetableLecture().copy(id = 502)
        val selected = mutableStateOf(first)
        compose.setContent { RebrandKoinTheme { LectureBottomSheet(lecture = selected.value) } }
        compose.onNodeWithText("Nora", substring = true).assertIsDisplayed()
        compose.runOnIdle { selected.value = second }
        compose.onNodeWithText("Jin", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Nora", substring = true).assertDoesNotExist()
    }

    private fun showSearch() = compose.setContent {
        RebrandKoinTheme {
            TimetableBottomSheetBasic(
                searchText = query.value,
                lectures = results.value,
                sheetLazyListState = rememberLazyListState(),
                onSearchTextChange = {
                    typed.add(it)
                    query.value = it
                }
            )
        }
    }
}

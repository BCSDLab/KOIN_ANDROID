package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.model.SemesterModel
import `in`.koreatech.koin.feature.timetable.model.SemesterType
import `in`.koreatech.koin.feature.timetable.view.dialog.DeleteSemesterDialog
import `in`.koreatech.koin.feature.timetable.view.dialog.EditSemesterDialogImpl
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditSemesterDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    private var closed by mutableStateOf(false)
    private val applied = mutableListOf<Set<SemesterModel>>()

    @Test
    fun `새_연도의_학기를_적용해도_다른_연도의_기존_학기를_유지한다`() {
        show()
        compose.onNodeWithText("2025", substring = true).performClick()
        compose.onNodeWithText("다음").performClick()
        compose.onNodeWithText("여름학기").performClick()
        compose.onNodeWithText("적용하기").performClick()
        compose.runOnIdle {
            assertEquals(listOf(setOf(SemesterModel(2024, SemesterType.Spring), SemesterModel(2025, SemesterType.Summer))), applied)
        }
    }

    @Test
    fun `연도_선택을_취소하면_학기_변경을_적용하지_않는다`() {
        show()
        compose.onNodeWithText("2025", substring = true).performClick()
        compose.onNodeWithText("취소하기").performClick()
        compose.onNodeWithText("취소하기").assertDoesNotExist()
        compose.runOnIdle { assertEquals(emptyList<Set<SemesterModel>>(), applied) }
    }

    @Test
    fun `한_연도의_두_학기를_선택해_적용하면_다른_연도의_기존_학기도_유지된다`() {
        show()
        selectYear(2025)
        click("여름학기")
        click("겨울학기")
        click("적용하기")
        val expected = setOf(SemesterModel(2024, SemesterType.Spring), SemesterModel(2025, SemesterType.Summer), SemesterModel(2025, SemesterType.Winter))
        compose.runOnIdle { assertEquals(listOf(expected), applied) }
    }

    @Test
    fun `등록된_학기를_해제하고_적용하면_나머지_학기만_남는다`() {
        unselectSpring()
        click("적용하기")
        compose.runOnIdle { assertEquals(listOf(setOf(SemesterModel(2024, SemesterType.Summer))), applied) }
    }

    @Test
    fun `등록된_학기를_해제했다가_취소하면_학기_변경을_제출하지_않는다`() {
        unselectSpring()
        click("이전")
        click("취소하기")
        compose.runOnIdle {
            assertEquals(true, closed)
            assertEquals(emptyList<Set<SemesterModel>>(), applied)
        }
    }

    @Test
    fun `등록된_학기를_실수로_해제했다가_다시_선택하면_기존_학기들이_유지된다`() {
        unselectSpring()
        click("1학기")
        click("적용하기")
        val expected = setOf(SemesterModel(2024, SemesterType.Spring), SemesterModel(2024, SemesterType.Summer))
        compose.runOnIdle { assertEquals(listOf(expected), applied) }
    }

    private fun unselectSpring() {
        show(listOf(SemesterModel(2024, SemesterType.Spring), SemesterModel(2024, SemesterType.Summer)))
        selectYear(2024)
        click("1학기")
    }

    private fun selectYear(year: Int) {
        compose.onNodeWithText(year.toString(), substring = true).performClick()
        click("다음")
    }

    private fun click(label: String) = compose.onNodeWithText(label).performClick()

    @Test
    fun `학기_삭제를_취소하면_삭제를_요청하지_않는다`() = checkDeleteDecision("취소", expectedDeletes = 0)

    @Test
    fun `학기_삭제를_확인하면_한_번만_삭제를_요청한다`() = checkDeleteDecision("삭제하기", expectedDeletes = 1)

    private fun checkDeleteDecision(button: String, expectedDeletes: Int) {
        var deletions = 0
        var dismissed = false
        compose.setContent {
            RebrandKoinTheme { DeleteSemesterDialog(onDismiss = { dismissed = true }, onConfirm = { deletions++ }) }
        }
        compose.onNodeWithText(button).performClick()
        compose.runOnIdle {
            assertEquals(expectedDeletes, deletions)
            if (expectedDeletes == 0) assertEquals(true, dismissed)
        }
    }

    private fun show(terms: List<SemesterModel> = listOf(SemesterModel(2024, SemesterType.Spring))) = compose.setContent {
        if (closed) return@setContent
        RebrandKoinTheme {
            EditSemesterDialogImpl(
                years = listOf(2025, 2024),
                userSemesters = terms,
                onConfirm = { applied.add(it.toSet()) },
                onDismiss = { closed = true }
            )
        }
    }
}

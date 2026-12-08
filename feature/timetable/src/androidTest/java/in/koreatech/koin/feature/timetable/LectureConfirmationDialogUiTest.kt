package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.feature.timetable.view.dialog.DeleteLectureDialog
import `in`.koreatech.koin.feature.timetable.view.dialog.LectureDuplicationDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LectureConfirmationDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    private var replacements = 0
    private val deleted = mutableListOf<Int>()
    private var visible by mutableStateOf(true)

    @Test
    fun `충돌_안내에서_취소하면_대체하지_않는다`() {
        showConflict()
        compose.onNodeWithText("취소").performClick()
        compose.onNodeWithText("대체하기").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, replacements) }
    }

    @Test
    fun `충돌_안내에서_대체하기를_누르면_한_번_대체한다`() {
        showConflict()
        compose.onNodeWithText("대체하기").performClick()
        compose.runOnIdle { assertEquals(1, replacements) }
    }

    @Test
    fun `등록_강의의_삭제를_취소하면_삭제를_요청하지_않는다`() {
        showDelete()
        compose.onNodeWithText("취소").performClick()
        compose.onNodeWithText("삭제하기").assertDoesNotExist()
        compose.runOnIdle { assertEquals(emptyList<Int>(), deleted) }
    }

    @Test
    fun `등록_강의의_삭제를_확인하면_그_등록_식별자를_전달한다`() {
        showDelete()
        compose.onNodeWithText("삭제하기").performClick()
        compose.runOnIdle { assertEquals(listOf(501), deleted) }
    }

    private fun showConflict() = compose.setContent {
        if (visible) RebrandKoinTheme { LectureDuplicationDialog(onConfirm = { replacements++ }, onDismiss = { visible = it }) }
    }

    private fun showDelete() {
        val lecture = Lecture(id = 41, classTime = listOf(0), name = "Glazing", professor = "Nora", department = "Arts", place = "Kiln")
        val registered = lecture.toTimetableLecture().copy(id = 501)
        compose.setContent {
            if (visible) RebrandKoinTheme { DeleteLectureDialog(lecture = registered, onConfirm = { deleted.add(it) }, onDismiss = { visible = false }) }
        }
    }
}

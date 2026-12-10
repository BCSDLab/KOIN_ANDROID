package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.matcher.RootMatchers
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.feature.timetable.view.dialog.EditTimetableFrameDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditTimetableFrameDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val edits = mutableListOf<TimetableFrame>()
    private var deleteRequests = 0

    @Test
    fun `이름만_입력하면_저장하지_않는다`() = expectEdits { rename("Winter") }

    @Test
    fun `기본_시간표로_선택만_하면_저장하지_않는다`() = expectEdits { click("기본 시간표로 설정하기") }

    @Test
    fun `기본_시간표_이름을_바꾸고_저장하면_기본_설정을_유지한다`() =
        expectEdits(TimetableFrame(52, "Winter", true), original = TimetableFrame(52, "Autumn", true)) {
            rename("Winter")
            click("저장")
        }

    @Test
    fun `일반_시간표_이름을_바꾸고_저장하면_일반_시간표로_남는다`() = expectEdits(TimetableFrame(83, "Winter", false)) {
        rename("Winter")
        click("저장")
    }

    @Test
    fun `기본_시간표로_설정하고_저장하면_같은_시간표가_기본이_된다`() = expectEdits(TimetableFrame(83, "Practice", true)) {
        click("기본 시간표로 설정하기")
        click("저장")
    }

    @Test
    fun `이름과_기본_여부를_함께_바꾸면_저장_한_번에_둘_다_반영한다`() = expectEdits(TimetableFrame(83, "Concert", true)) {
        rename("Concert")
        click("기본 시간표로 설정하기")
        click("저장")
    }

    @Test
    fun `저장하기_전에_이름을_다시_바꾸면_마지막_이름만_저장한다`() = expectEdits(TimetableFrame(83, "Tour", false)) {
        rename("Concert")
        rename("Tour")
        click("저장")
    }

    @Test
    fun `일반_시간표를_기본으로_골랐다가_취소하면_일반_시간표로_저장한다`() = expectEdits(TimetableFrame(83, "Practice", false)) {
        click("기본 시간표로 설정하기")
        click("기본 시간표로 설정하기")
        click("저장")
    }

    @Test
    fun `이름을_수정하고_뒤로_가면_저장하지_않는다`() = expectEdits {
        rename("Concert")
        dismiss()
    }

    @Test
    fun `기본으로_선택하고_뒤로_가면_저장하지_않는다`() = expectEdits {
        click("기본 시간표로 설정하기")
        dismiss()
    }

    @Test
    fun `삭제를_누르면_바로_삭제하지_않고_확인을_요청한다`() =
        expectAfterDeleteRequest(0) { compose.onNodeWithText("삭제하기").assertExists() }

    @Test
    fun `수정_중인_시간표의_삭제를_취소하면_삭제도_저장도_하지_않는다`() = expectAfterDeleteRequest(0, dirty = true) {
        click("취소")
        compose.onNodeWithText("삭제하기").assertDoesNotExist()
    }

    @Test
    fun `삭제를_확인하면_한_번_삭제한다`() = expectAfterDeleteRequest(1) { click("삭제하기") }

    @Test
    fun `이름과_기본_설정을_바꾼_뒤_삭제를_확인하면_수정은_저장하지_않고_삭제만_한다`() =
        expectAfterDeleteRequest(1, dirty = true) { click("삭제하기") }

    private fun show(frame: TimetableFrame = TimetableFrame(83, "Practice", false)) = compose.setContent {
        RebrandKoinTheme {
            val visible = remember { mutableStateOf(true) }
            if (visible.value) {
                EditTimetableFrameDialog(
                    timetableFrameState = frame,
                    onDismiss = { visible.value = false },
                    onConfirmEdit = { edits.add(it) },
                    onDeleteFrame = { deleteRequests++ }
                )
            }
        }
    }

    private fun dismiss() {
        compose.dismissTimetableSettings { compose.waitUntil(timeoutMillis = 5_000, condition = it) }
        compose.onNodeWithText("저장").assertDoesNotExist()
    }

    private fun click(label: String) = compose.onNodeWithText(label).performClick()

    private fun expectAfterDeleteRequest(expected: Int, dirty: Boolean = false, act: () -> Unit) {
        show()
        if (dirty) {
            rename("Concert")
            click("기본 시간표로 설정하기")
        }
        click("삭제")
        act()
        compose.runOnIdle {
            assertEquals(expected, deleteRequests)
            assertEquals(emptyList<TimetableFrame>(), edits)
        }
    }

    private fun rename(newName: String) = compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(newName)) }

    private fun expectEdits(expected: TimetableFrame? = null, original: TimetableFrame = TimetableFrame(83, "Practice", false), act: () -> Unit) {
        show(original)
        act()
        compose.runOnIdle { assertEquals(listOfNotNull(expected), edits) }
    }
}

internal fun SemanticsNodeInteractionsProvider.dismissTimetableSettings(awaitCondition: (() -> Boolean) -> Unit) {
    val settings = isDialog() and hasAnyDescendant(hasText("시간표 설정"))
    val dialog = onNode(settings, useUnmergedTree = true).assertIsDisplayed()
    if (SemanticsActions.Dismiss in dialog.fetchSemanticsNode().config) {
        dialog.performSemanticsAction(SemanticsActions.Dismiss)
    } else {
        onView(ViewMatchers.isRoot()).inRoot(RootMatchers.isDialog()).perform(ViewActions.pressBack())
    }
    awaitCondition { onAllNodes(settings, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
}

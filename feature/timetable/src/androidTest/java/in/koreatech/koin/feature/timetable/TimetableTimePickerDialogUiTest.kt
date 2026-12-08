package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import `in`.koreatech.koin.feature.timetable.view.dialog.TimetableTimePickerDialog
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableTimePickerDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<Pair<Int, LocalTime>>()
    private var dismissed = 0

    @Test
    fun `분을_삼십_분으로_바꾸고_확인하면_해당_행의_시작_시각에_반영한다`() {
        chooseHalfPast()
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(listOf(24 to LocalTime.of(10, 30)), saved) }
    }

    @Test
    fun `분을_바꿔도_취소하면_시작_시각을_적용하지_않는다`() {
        chooseHalfPast()
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle {
            assertEquals(1, dismissed)
            assertEquals(emptyList<Pair<Int, LocalTime>>(), saved)
        }
    }

    @Test
    fun `종료_시각에서_선택한_삼십_분을_확인하면_끝에_반영한다`() {
        chooseHalfPast(isStart = false)
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(listOf(24 to LocalTime.of(11, 30)), saved) }
    }

    @Test
    fun `종료_시각_선택을_취소하면_끝을_바꾸지_않는다`() {
        chooseHalfPast(isStart = false)
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle {
            assertEquals(1, dismissed)
            assertEquals(emptyList<Pair<Int, LocalTime>>(), saved)
        }
    }

    @Test
    fun `종료_시각으로_자정을_확인하면_마지막_칸의_끝을_유지한다`() {
        show(isStart = false, end = LocalTime.of(23, 59))
        assertEquals(24, centeredHour())
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(listOf(24 to LocalTime.of(23, 59)), saved) }
    }

    @Test
    fun `영_분에서는_이전으로_넘겨도_삼십_분으로_돌아가지_않는다`() {
        show(isStart = true)
        minuteWheel().performTouchInput { swipeDown() }
        confirmStart(LocalTime.of(10, 0))
    }

    @Test
    fun `삼십_분에서는_다음으로_넘겨도_영_분으로_돌아가지_않는다`() {
        show(isStart = true)
        minuteWheel().performScrollToIndex(1).performTouchInput { swipeUp() }
        confirmStart(LocalTime.of(10, 30))
    }

    private fun hourWheel() = compose.onAllNodes(hasScrollToIndexAction()).let { wheels ->
        val leftmost = wheels.fetchSemanticsNodes().withIndex().minBy { it.value.boundsInRoot.center.x }
        wheels[leftmost.index]
    }

    private fun hourLabels(wheelId: Int) = compose.onAllNodes(
        hasAnyAncestor(SemanticsMatcher("시간 휠") { it.id == wheelId }) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
        useUnmergedTree = true
    ).fetchSemanticsNodes()

    private fun centeredHour(): Int {
        val wheel = hourWheel().fetchSemanticsNode()
        val center = wheel.boundsInRoot.center.y
        val label = hourLabels(wheel.id).single { !it.boundsInRoot.isEmpty && center in it.boundsInRoot.top..it.boundsInRoot.bottom }
        return label.config[SemanticsProperties.Text].single().text.toInt()
    }

    private fun minuteWheel() = compose.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("30")))

    private fun confirmStart(expected: LocalTime) {
        assertEquals(expected.hour, centeredHour())
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(listOf(24 to expected), saved) }
    }

    private fun chooseHalfPast(isStart: Boolean = true) {
        show(isStart)
        minuteWheel().performScrollToIndex(1)
    }

    private fun show(isStart: Boolean, end: LocalTime = LocalTime.of(11, 0)) {
        val row = CustomExtraContentState(id = 24, startTime = LocalTime.of(10, 0), endTime = end)
        compose.setContent {
            RebrandKoinTheme {
                TimetableTimePickerDialog(
                    title = if (isStart) "시작 시각" else "종료 시각",
                    isStartTime = isStart,
                    customContent = row,
                    onDismiss = { _, _ -> dismissed++ },
                    onConfirm = { saved.add(it.id to if (isStart) it.startTime else it.endTime) }
                )
            }
        }
    }
}

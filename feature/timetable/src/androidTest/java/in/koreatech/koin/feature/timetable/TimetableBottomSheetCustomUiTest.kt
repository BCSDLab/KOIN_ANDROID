package `in`.koreatech.koin.feature.timetable

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.section.TimetableBottomSheetCustom
import `in`.koreatech.koin.feature.timetable.state.CustomContentState
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableBottomSheetCustomUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val places = mutableListOf<Pair<Int, String>>()
    private val fields = mutableListOf<Pair<String, String>>()
    private val weekdays = mutableListOf<Pair<Int, DayOfWeek>>()
    private val pickers = mutableListOf<Triple<String, Int, Boolean>>()
    private val removals = mutableListOf<Int>()
    private var additions = 0

    @Test
    fun `두_번째_장소를_수정하면_그_행의_식별자와_새_장소를_전달한다`() {
        show()
        type("Courtyard", "Greenhouse")
        compose.runOnIdle { assertEquals(listOf(24 to "Greenhouse"), places) }
    }

    @Test
    fun `일정명_입력은_교수명이_아닌_제목을_변경한다`() {
        show()
        type("Field drawing", "Figure study")
        compose.onNodeWithText("Nora Kim").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("title" to "Figure study"), fields) }
    }

    @Test
    fun `교수명_입력은_일정명이_아닌_교수명을_변경한다`() {
        show()
        type("Nora Kim", "Jin Park")
        compose.onNodeWithText("Field drawing").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("professor" to "Jin Park"), fields) }
    }

    @Test
    fun `시간_및_장소_추가를_누르면_행_추가를_요청한다`() {
        show()
        val add = hasText("시간 및 장소 추가")
        scroll(add)
        compose.onNode(add).performClick()
        compose.runOnIdle { assertEquals(1, additions) }
    }

    @Test
    fun `둘째_카드의_삭제를_누르면_그_행의_식별자를_전달한다`() {
        show()
        val day = anchor("목요일")
        clickNearest(
            eligible = { it.bottom <= day.center.y && it.center.x < day.left },
            distance = { day.center.y - it.bottom }
        )
        compose.runOnIdle { assertEquals(listOf(24), removals) }
    }

    @Test
    fun `한_행만_남으면_그_행의_삭제를_요청할_수_없다`() {
        val hasSecond = mutableStateOf(true)
        show { hasSecond.value }
        val secondDay = anchor("목요일")
        val actions = compose.onAllNodes(hasClickAction() and !hasSetTextAction(), useUnmergedTree = true)
        val control = actions.fetchSemanticsNodes().withIndex()
            .filter { (_, node) -> node.boundsInRoot.let { !it.isEmpty && it.bottom <= secondDay.center.y && it.center.x < secondDay.left } }
            .maxBy { (_, node) -> node.boundsInRoot.bottom }
        val reference = control.value.boundsInRoot
        actions[control.index].performClick()
        compose.runOnIdle {
            assertEquals(listOf(24), removals)
            hasSecond.value = false
        }
        scroll(hasText("Nora Kim"))
        val firstDay = anchor("월요일")
        val region = reference.translate(firstDay.topLeft - secondDay.topLeft)
        val eligible = Rect(0f, region.top, firstDay.left, firstDay.center.y)
        val viewport = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).fetchSemanticsNode().boundsInRoot
        check(eligible.top >= viewport.top && eligible.bottom <= viewport.bottom) { "첫 행의 삭제 위치가 화면 안에 있어야 합니다" }
        val candidates = actions.fetchSemanticsNodes().withIndex().filter { (_, node) ->
            val bounds = node.boundsInRoot
            !bounds.isEmpty && eligible.contains(bounds.center)
        }
        for (candidate in candidates) actions[candidate.index].performClick()
        compose.runOnIdle { assertEquals(listOf(24), removals) }
    }

    @Test
    fun `요일_메뉴에는_월요일부터_금요일까지만_있다`() {
        show()
        clickRightOf("목요일")
        listOf("월요일", "화요일", "수요일", "목요일", "금요일").forEach { day ->
            val inMenu = hasText(day) and hasAnyAncestor(isPopup())
            compose.onNode(inMenu).assertIsDisplayed()
        }
        compose.onNodeWithText("토요일").assertDoesNotExist()
        compose.onNodeWithText("일요일").assertDoesNotExist()
    }

    @Test
    fun `둘째_카드에서_요일을_고르면_그_행의_요일이_바뀐다`() {
        show()
        clickRightOf("목요일")
        compose.onNodeWithText("금요일").performClick()
        compose.onNodeWithText("금요일").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(24 to DayOfWeek.FRIDAY), weekdays) }
    }

    @Test
    fun `둘째_카드의_시작_시각을_누르면_그_행의_시작_선택기를_연다`() {
        show()
        clickRightOf("14:30")
        compose.runOnIdle { assertEquals(listOf(Triple("start", 24, true)), pickers) }
    }

    @Test
    fun `둘째_카드의_종료_시각을_누르면_그_행의_종료_선택기를_연다`() {
        show()
        clickRightOf("16:00")
        compose.runOnIdle { assertEquals(listOf(Triple("end", 24, true)), pickers) }
    }

    private fun scroll(matcher: SemanticsMatcher) = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).performScrollToNode(matcher)

    private fun type(oldText: String, newText: String) {
        val field = hasText(oldText) and hasSetTextAction()
        scroll(field)
        compose.onNode(field).performTextReplacement(newText)
    }

    private fun anchor(text: String): Rect {
        scroll(hasText(text))
        return compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    }

    private fun clickRightOf(text: String) {
        val label = anchor(text)
        clickNearest(
            eligible = { it.center.x > label.right && label.center.y in it.top..it.bottom },
            distance = { it.center.x - label.right }
        )
    }

    private fun clickNearest(eligible: (Rect) -> Boolean, distance: (Rect) -> Float) {
        val actions = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val nearest = actions.fetchSemanticsNodes().withIndex()
            .filter { (_, node) ->
                val bounds = node.boundsInRoot
                bounds.width > 0 && bounds.height > 0 && eligible(bounds)
            }
            .minBy { (_, node) -> distance(node.boundsInRoot) }
        actions[nearest.index].performClick()
    }

    private fun show(includeSecond: () -> Boolean = { true }) {
        val first = CustomExtraContentState(id = 12, dayOfWeek = DayOfWeek.MONDAY, place = "Atrium")
        val second = mutableStateOf(first.copy(id = 24, dayOfWeek = DayOfWeek.THURSDAY, startTime = LocalTime.of(14, 30), endTime = LocalTime.of(16, 0), place = "Courtyard"))
        val title = mutableStateOf("Field drawing")
        val professor = mutableStateOf("Nora Kim")
        compose.setContent {
            RebrandKoinTheme {
                TimetableBottomSheetCustom(
                    customContents = CustomContentState(schedule = title.value, professor = professor.value, data = if (includeSecond()) persistentListOf(first, second.value) else persistentListOf(first)),
                    sheetLazyListState = rememberLazyListState(),
                    onScheduleNameChange = {
                        fields.add("title" to it)
                        title.value = it
                    },
                    onProfessorNameChange = {
                        fields.add("professor" to it)
                        professor.value = it
                    },
                    onExtraPlaceNameChange = { id, text ->
                        places.add(id to text)
                        second.value = second.value.copy(place = text)
                    },
                    onDayOfWeekChange = {
                        weekdays.add(it.id to it.dayOfWeek)
                        second.value = it
                    },
                    onClickStartTime = { row, open -> pickers.add(Triple("start", row.id, open)) },
                    onClickEndTime = { row, open -> pickers.add(Triple("end", row.id, open)) },
                    onClickAddCustomContent = { additions++ },
                    onClickRemoveCustomContent = { removals.add(it) }
                )
            }
        }
    }
}

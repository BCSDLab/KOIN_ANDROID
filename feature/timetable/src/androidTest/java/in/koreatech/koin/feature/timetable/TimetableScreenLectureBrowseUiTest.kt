package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableScreenLectureBrowseUiTest : TimetableScreenFixture() {
    @Test
    fun `다른_학기의_시간표로_바꾸면_화면_제목에_새_학기와_시간표명이_함께_보인다`() {
        show(expanded = false)
        compose.onNodeWithText("2024년 2학기 / First").assertIsDisplayed()
        compose.runOnIdle { vm.getRefreshData(19, "2024-여름", "Garden") }
        compose.onNodeWithText("2024년 여름학기 / Garden").assertIsDisplayed()
        compose.onNodeWithText("2024년 2학기 / First").assertDoesNotExist()
    }

    @Test
    fun `등록한_학기가_없으면_화면_제목을_눌러_학기_추가를_요청한다`() {
        show(expanded = false, empty = true)
        compose.onNodeWithText("학기 추가하기").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, headers) }
    }

    @Test
    fun `화면에서_검색어를_고치면_일치하는_강의만_다시_나타난다`() {
        show(rows = emptyList())
        compose.onNodeWithText("Wood Studio").assertIsDisplayed()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        search("Unlisted")
        compose.onNodeWithText("Wood Studio").assertDoesNotExist()
        compose.onNodeWithText("Dye Study").assertDoesNotExist()
        search("Dye")
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        compose.onNodeWithText("Wood Studio").assertDoesNotExist()
        compose.runOnIdle { assertEquals("Dye", searches.last()) }
    }

    @Test
    fun `검색_결과가_없는_화면에서_검색어를_지우면_처음_개설_강의가_모두_돌아온다`() {
        show(rows = emptyList())
        compose.onNodeWithText("Wood Studio").assertIsDisplayed()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        search("Unlisted")
        compose.onNodeWithText("Wood Studio").assertDoesNotExist()
        compose.onNodeWithText("Dye Study").assertDoesNotExist()
        search("")
        compose.onNodeWithText("Wood Studio").assertIsDisplayed()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
    }

    @Test
    fun `시간표의_학과_설정에서_확인한_학과만_강의_목록에_남는다`() {
        show(rows = emptyList(), catalog = listOf(lab, dye.copy(department = "Chemistry")))
        compose.onNodeWithText("Wood Studio").assertIsDisplayed()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        chooseDepartment("Chemistry")
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        compose.onNodeWithText("Wood Studio").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(59), vm.lectures.value.map { it.id }) }
    }

    @Test
    fun `검색어와_학과를_함께_고르면_두_조건을_모두_만족하는_강의만_보인다`() {
        val target = lab.copy(name = "Field Botany", department = "Biology")
        val nameOnly = otherLab.copy(name = "Field Drawing", department = "Arts")
        val departmentOnly = dye.copy(name = "Genetics", department = "Biology")
        show(rows = emptyList(), catalog = listOf(target, nameOnly, departmentOnly))
        search("Field")
        compose.onNodeWithText("Field Botany").assertIsDisplayed()
        compose.onNodeWithText("Field Drawing").assertIsDisplayed()
        chooseDepartment("Biology")
        compose.onNodeWithText("Field Botany").assertIsDisplayed()
        compose.onNodeWithText("Field Drawing").assertDoesNotExist()
        compose.onNodeWithText("Genetics").assertDoesNotExist()
    }

    private fun chooseDepartment(name: String) {
        val box = compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot
        val buttons = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val icon = buttons.fetchSemanticsNodes().withIndex().filter { (_, node) ->
            val bounds = node.boundsInRoot
            bounds.center.x >= box.right && box.center.y in bounds.top..bounds.bottom
        }.minBy { it.value.boundsInRoot.center.x }.index
        buttons[icon].performClick()
        compose.onNodeWithText(name).performClick()
        compose.onNode(hasText("완료") and hasAnyAncestor(isDialog())).performClick()
    }

    @Test
    fun `동명_분반을_차례로_누르면_목록의_선택_표시가_누른_분반으로만_옮겨간다`() {
        show(rows = emptyList(), catalog = listOf(lab, otherLab))
        val hasSelection = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
        fun row(professor: String) = compose.onNode(
            hasSelection and hasAnyDescendant(hasText(professor, substring = true)) and hasAnyAncestor(hasScrollToIndexAction()),
            useUnmergedTree = true
        )
        fun selected(professor: String) = row(professor).fetchSemanticsNode().config[SemanticsProperties.Selected]
        row("Nora Kim").assertIsDisplayed().performClick()
        assertEquals(true to false, selected("Nora Kim") to selected("Jin Park"))
        row("Jin Park").assertIsDisplayed().performClick()
        assertEquals(false to true, selected("Nora Kim") to selected("Jin Park"))
    }

    @Test
    fun `동명_강의가_이미_등록되어도_미등록_분반의_추가_버튼은_그_분반을_요청한다`() {
        show(catalog = listOf(otherLab))
        afterAdd = schedule(67, registered, second)
        clickCatalogButton("Wood Studio")
        compose.runOnIdle {
            assertEquals(listOf(73), adds)
            assertEquals(emptyList<Int>(), removes)
            assertEquals(null, vm.state.value.selectedLecture)
            assertEquals(listOf(67 to listOf(73)), posted.map { (frame, entries) -> frame to entries.map { it.id } })
            assertEquals(setOf(501 to 41, 802 to 73), vm.state.value.timetableLectures.timetable.map { it.id to it.lectureId }.toSet())
            assertEquals(setOf(501 to "North", 802 to "East"), vm.state.value.timetableEvents.map { it.id to it.place }.toSet())
        }
    }

    @Test
    fun `등록된_분반의_목록_버튼은_새로_추가하지_않고_해당_개설_강의의_삭제를_요청한다`() {
        show(rows = listOf(registered, second), catalog = listOf(lab))
        afterRemoval = schedule(67, second)
        clickCatalogButton("Wood Studio")
        compose.runOnIdle {
            assertEquals(listOf(41), removes)
            assertEquals(emptyList<Int>(), adds)
            assertEquals(null, vm.state.value.selectedLecture)
            assertEquals(listOf(67 to 41), removed)
            assertEquals(listOf(802 to 73), vm.state.value.timetableLectures.timetable.map { it.id to it.lectureId })
            assertEquals(listOf(802 to "East"), vm.state.value.timetableEvents.map { it.id to it.place })
        }
    }

    @Test
    fun `실제_격자에서_동명_수업의_수요일_블록을_터치하면_수요일_등록_항목을_연다`() {
        show(expanded = false, rows = listOf(registered, second), catalog = emptyList())
        val root = compose.onRoot()
        val origin = root.fetchSemanticsNode().boundsInRoot.topLeft
        fun header(day: String) = compose.onAllNodesWithText(day, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }.first { !it.isEmpty }
        val wed = header("수")
        val left = (header("화").center.x + wed.center.x) / 2
        val right = (wed.center.x + header("목").center.x) / 2
        val labels = compose.onAllNodesWithText("Wood Studio", useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }.filter { !it.isEmpty }
        val entry = labels.filter { it.center.x in left..right && it.center.y > wed.bottom }.minBy { it.top }
        root.performTouchInput { click(entry.center - origin) }
        compose.runOnIdle { assertEquals(listOf(802 to 73), taps.map { it.id to it.lectureId }) }
    }

    @Test
    fun `상세_모드에는_강의_목록_대신_선택한_동명_등록_수업의_교수가_보인다`() {
        openDetail()
        val heading = compose.onNodeWithText("수업 상세", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val footer = compose.onNodeWithText("강의 삭제", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        fun detailLabels(name: String) = compose.onAllNodesWithText(name, useUnmergedTree = true).fetchSemanticsNodes().count {
            val bounds = it.boundsInRoot
            !bounds.isEmpty && bounds.top >= heading.bottom && bounds.bottom <= footer.top
        }
        assertEquals(1, detailLabels("Jin Park"))
        assertEquals(0, detailLabels("Nora Kim"))
        compose.onNodeWithText("Dye Study").assertDoesNotExist()
    }

    @Test
    fun `상세에서_강의_삭제를_누르면_해당_등록_항목을_넘기고_목록_삭제를_요청하지_않는다`() {
        openDetail()
        compose.onNodeWithText("강의 삭제").performClick()
        compose.runOnIdle {
            assertEquals(listOf(802), deleted)
            assertEquals(emptyList<Int>(), removes)
        }
    }

    private fun openDetail() {
        show(rows = listOf(registered, second), catalog = listOf(dye))
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        compose.runOnIdle { vm.updateDetailLectures(vm.state.value.timetableEvents.single { it.id == 802 }) }
    }

    private fun search(query: String) = compose.onNode(hasSetTextAction()).performTextReplacement(query)

    private fun clickCatalogButton(title: String) {
        val listItem = hasAnyAncestor(hasScrollToIndexAction())
        val owner = hasClickAction() and hasAnyDescendant(hasText(title)) and listItem
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        compose.onNode(button and hasAnyAncestor(owner), useUnmergedTree = true).performClick()
    }
}

package `in`.koreatech.koin.feature.timetable

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectureClassInfo
import java.time.DayOfWeek
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableScreenCustomLectureUiTest : TimetableScreenFixture() {
    @Test
    fun `직접_추가를_누르면_강의_목록_대신_한_행의_일정_입력_화면이_나타난다`() {
        enter()
        compose.onNodeWithText("일정명").assertIsDisplayed()
        compose.onNodeWithText("Dye Study").assertDoesNotExist()
        compose.onNodeWithText("장소").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, vm.customContentState.value.data.size) }
    }

    @Test
    fun `첫_행의_일정명과_장소를_편집하면_각각의_값만_바뀐다`() {
        enter()
        val id = seedRow()
        replace("Field notes", "Etching")
        replace("North lawn", "South lawn")
        compose.runOnIdle {
            assertEquals("Etching", names.last())
            assertEquals(id to "South lawn", places.last())
            assertEquals("Etching", vm.customContentState.value.schedule)
            assertEquals(id to "South lawn", vm.customContentState.value.data.single().let { it.id to it.place })
        }
    }

    @Test
    fun `첫_행에서_다른_요일을_고르면_그_행의_요일과_미리보기가_함께_바뀐다`() {
        enter()
        val id = seedRow()
        openBeside("월요일")
        compose.onNodeWithText("금요일").performClick()
        compose.runOnIdle {
            assertEquals(listOf(id to DayOfWeek.FRIDAY), days.map { it.id to it.dayOfWeek })
            assertEquals(listOf(DayOfWeek.FRIDAY), vm.state.value.clickedTimetableEvents.map { it.dayOfWeek })
        }
    }

    @Test
    fun `첫_행의_시작_시간_버튼은_종료_대신_그_행의_시작_선택을_요청한다`() {
        enter()
        val id = seedRow()
        openBeside("09:00")
        compose.runOnIdle {
            assertEquals(listOf(id to true), starts)
            assertTrue(ends.isEmpty())
        }
    }

    @Test
    fun `첫_행의_종료_시간_버튼은_시작_대신_그_행의_종료_선택을_요청한다`() {
        enter()
        val id = seedRow()
        openBeside("10:00")
        compose.runOnIdle {
            assertEquals(listOf(id to true), ends)
            assertTrue(starts.isEmpty())
        }
    }

    @Test
    fun `직접_추가_화면의_완료를_누르면_작성한_일정의_등록을_한_번_요청한다`() {
        enter()
        seedRow()
        compose.runOnIdle { vm.updateDayOfWeekChange(vm.customContentState.value.data.single().copy(dayOfWeek = DayOfWeek.FRIDAY)) }
        val accepted = registered.copy(id = 912, lectureId = 0, classTitle = "Field notes", classInfos = listOf(TimetableLectureClassInfo(listOf(400, 401), "North lawn")))
        afterCustom = schedule(67, registered, accepted)
        compose.onNodeWithText("완료").performClick()
        compose.runOnIdle {
            assertEquals(1, submits)
            val (id, entries) = postedCustom.single()
            assertEquals(67, id)
            assertEquals(Triple("Field notes", "North lawn", listOf(400, 401)), entries.single().let { Triple(it.name, it.place, it.classTime) })
            val state = vm.state.value
            assertEquals(setOf(501, 912), state.timetableLectures.timetable.map { it.id }.toSet())
            val block = state.timetableEvents.single { it.id == 912 }
            assertEquals(Triple("Field notes", "North lawn", DayOfWeek.FRIDAY), Triple(block.name, block.place, block.dayOfWeek))
        }
    }

    @Test
    fun `돌아가기를_누르면_초안을_등록하지_않고_미리보기만_사라진다`() {
        enter()
        seedRow()
        compose.runOnIdle { vm.updateDayOfWeekChange(vm.customContentState.value.data.single().copy(dayOfWeek = DayOfWeek.FRIDAY)) }
        compose.runOnIdle { assertEquals(listOf(DayOfWeek.FRIDAY), vm.state.value.clickedTimetableEvents.map { it.dayOfWeek }) }
        val saved = captured()
        compose.onNodeWithText("돌아가기").performClick()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(0, submits)
            assertTrue(vm.state.value.clickedTimetableEvents.isEmpty())
            assertEquals(listOf(501 to 41), vm.state.value.timetableEvents.map { it.id to it.lectureId })
        }
        assertTrue(saved.sameAs(captured()))
    }

    private fun enter() {
        show()
        compose.onNodeWithText("Dye Study").assertIsDisplayed()
        compose.onNodeWithText("직접 추가").performClick()
        compose.onNodeWithText("돌아가기").assertIsDisplayed()
    }

    private fun seedRow(): Int = compose.runOnIdle {
        val row = vm.customContentState.value.data.single()
        vm.updateScheduleTextChange("Field notes")
        vm.updateExtraPlaceByIdTextChange(row.id, "North lawn")
        row.id
    }

    private fun replace(original: String, replacement: String) {
        compose.onNode(hasSetTextAction() and hasText(original)).performScrollTo().performTextReplacement(replacement)
    }

    private fun openBeside(label: String) {
        val position = compose.onNodeWithText(label, useUnmergedTree = true).performScrollTo().fetchSemanticsNode().boundsInRoot
        val buttons = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val index = buttons.fetchSemanticsNodes().withIndex().filter { (_, node) ->
            val box = node.boundsInRoot
            box.center.x > position.right && position.center.y in box.top..box.bottom
        }.minBy { (_, node) -> abs(node.boundsInRoot.center.x - position.right) }.index
        buttons[index].performClick()
    }
}

package `in`.koreatech.koin.ui.timetablev2

import android.graphics.Bitmap
import android.os.Bundle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import `in`.koreatech.koin.domain.model.timetable.Season
import `in`.koreatech.koin.domain.model.timetable.Semester
import `in`.koreatech.koin.domain.model.timetable.request.TimetableLecturesQuery
import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectureClassInfo
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.domain.repository.TimetableRepository
import `in`.koreatech.koin.domain.usecase.timetable.AddTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableFrameLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetLecturesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetUserSemestersUseCase
import `in`.koreatech.koin.feature.timetable.state.BottomSheetUI
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@SdkSuppress(minSdkVersion = 29)
@RunWith(AndroidJUnit4::class)
class TimetableActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val first = Lecture(id = 41, name = "Studio", professor = "Nora Kim", place = "North", department = "Arts", classTime = listOf(0, 1, 2, 3))
    private val other = first.copy(id = 73, professor = "Jin Park", place = "East", classTime = listOf(200, 201, 202, 203))
    private val removed = mutableListOf<Int>()
    private val replacement = first.copy(id = 91, name = "Printmaking", professor = "Eun Lee", place = "Press", classTime = listOf(1, 2))
    private val groupRemovals = mutableListOf<List<Int>>()
    private val additions = mutableListOf<Pair<Int, List<Int>>>()
    private val catalogRemovals = mutableListOf<Pair<Int, Int>>()
    private val customRequests = mutableListOf<Pair<Int, List<Lecture>>>()
    private var updated = false

    @Test
    fun `회원이_메인_시간표에서_뒤로_가면_변경_없이_호출_화면으로_돌아간다`() = backFromBoard(guest = false)

    @Test
    fun `비회원이_메인_시간표에서_뒤로_가면_변경_없이_호출_화면으로_돌아간다`() = backFromBoard(guest = true)

    private fun backFromBoard(guest: Boolean) {
        val extras = if (guest) Bundle().apply { putBoolean("isAnonymous", true) } else null
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM, forResult = true, launchExtras = extras) { scenario, _ ->
            compose.onNodeWithText("2024년 2학기", substring = true).assertIsDisplayed()
            compose.tapToolbarBack("시간표")
            scenario.result
            assertNoWrites()
        }
    }

    @Test
    fun `시간표에서_수요일_블록을_터치하면_그_등록_수업의_상세가_실제로_펼쳐진다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            touchWednesday()
            val heading = compose.onNodeWithText("수업 상세", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val footer = compose.onNodeWithText("강의 삭제", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            fun inSheet(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().count {
                val bounds = it.boundsInRoot
                !bounds.isEmpty && bounds.top >= heading.bottom && bounds.bottom <= footer.top
            }
            assertEquals(1, inSheet("Jin Park"))
            assertEquals(0, inSheet("Nora Kim"))
            compose.runOnIdle {
                assertEquals(BottomSheetUI.DETAIL, vm.state.value.bottomSheetUI)
                assertEquals(802, vm.state.value.detailLecture?.id)
            }
        }
    }

    @Test
    fun `실제로_터치해_연_동명_강의의_삭제를_확인하면_그_등록_식별자만_삭제된다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            touchWednesday()
            compose.onNodeWithText("강의 삭제").assertIsDisplayed().performClick()
            compose.runOnIdle { assertEquals(emptyList<Int>(), removed) }
            compose.onNodeWithText("삭제하기").assertIsDisplayed().performClick()
            compose.runOnIdle {
                assertEquals(listOf(802), removed)
                assertEquals(listOf(501 to 41), vm.state.value.timetableLectures.timetable.map { it.id to it.lectureId })
                assertEquals(listOf(501 to 41), vm.state.value.timetableEvents.map { it.id to it.lectureId })
            }
        }
    }

    @Test
    fun `등록_강의_상세에서_삭제를_취소하면_같은_이름의_두_수업이_모두_남는다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            touchWednesday()
            compose.onNodeWithText("강의 삭제").assertIsDisplayed().performClick()
            dialogButton("취소").assertIsDisplayed().performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(emptyList<Int>(), removed)
                assertRegistrations(vm, 501 to 41, 802 to 73)
            }
        }
    }

    @Test
    fun `수요일_수업을_두_번_짧게_누르면_그_수업의_상세가_펼쳐진다`() = openByGesture { doubleClick(it) }

    @Test
    fun `수요일_수업을_길게_누르면_그_수업의_상세가_펼쳐진다`() = openByGesture { longClick(it) }

    @Test
    fun `정규_강의_상세의_완료는_등록을_바꾸지_않고_시간표로_돌아간다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            touchWednesday()
            compose.onNodeWithText("수업 상세").assertIsDisplayed()
            compose.onNodeWithText("완료").assertIsDisplayed().performClick()
            compose.onNodeWithText("수업 상세").assertIsNotDisplayed()
            compose.runOnIdle {
                assertRegistrations(vm, 501 to 41, 802 to 73)
                assertNoWrites()
            }
        }
    }

    @Test
    fun `등록된_수업이_없는_시간표는_기본적으로_열여덟_시까지_보여준다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = true) }) { _, vm ->
            compose.onNodeWithText("2024년 2학기 / First").assertIsDisplayed()
            val hourAxis = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
                hasAnyDescendant(hasText("9")) and hasAnyDescendant(hasText("10"))
            val grids = compose.onAllNodes(hourAxis, useUnmergedTree = true).fetchSemanticsNodes().filterNot { it.boundsInRoot.isEmpty }
            assertTrue("화면에 시간표의 시간 눈금이 있어야 합니다", grids.isNotEmpty())
            for (grid in grids) {
                val inGrid = hasAnyAncestor(SemanticsMatcher("시간표의 스크롤 영역") { it.id == grid.id })
                fun hour(value: Int) = compose.onNode(inGrid and hasText(value.toString()), useUnmergedTree = true)
                hour(17).performScrollTo().assertIsDisplayed()
                // Hour labels mark row starts: the 17 row covers 17:00–18:00.
                hour(18).assertDoesNotExist()
                hour(19).assertDoesNotExist()
            }
            compose.runOnIdle {
                assertRegistrations(vm)
                assertEquals(9, vm.state.value.range)
            }
        }
    }

    @Test
    fun `비회원이_메인_시간표에서_직접_추가를_누르면_개인일정_입력_대신_로그인을_안내한다`() {
        val extras = Bundle().apply { putBoolean("isAnonymous", true) }
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = true) }, launchExtras = extras) { _, _ ->
            compose.openToolbarEditor("시간표")
            compose.onNodeWithText("직접 추가").assertIsDisplayed().performClick()
            dialogButton("로그인이 필요한 기능이에요.").assertIsDisplayed()
            dialogButton("로그인하기").assertIsDisplayed()
            compose.onNodeWithText("일정명").assertIsNotDisplayed()
            dialogButton("취소").performClick()
            compose.onNodeWithText("직접 추가").assertIsDisplayed()
            compose.runOnIdle { assertNoWrites() }
        }
    }

    @Test
    fun `직접_입력한_일정을_저장하면_편집이_닫히고_등록된_시간표로_돌아간다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = true) }) { _, vm ->
            compose.openToolbarEditor("시간표")
            compose.onNodeWithText("직접 추가").performClick()
            fillCustomField("일정명", "Etching")
            fillCustomField("장소", "West hall")
            compose.onNodeWithText("완료").performClick()
            compose.runOnIdle {
                val (frame, submitted) = customRequests.single()
                assertEquals(67, frame)
                assertEquals(Triple("Etching", "West hall", listOf(0, 1)), submitted.single().let { Triple(it.name, it.place, it.classTime) })
                assertRegistrations(vm, 921 to 0)
                assertTrue(vm.state.value.clickedTimetableEvents.isEmpty())
            }
            compose.onNodeWithText("돌아가기").assertIsNotDisplayed()
            compose.onNodeWithText("직접 추가").assertIsNotDisplayed()
            compose.onNodeWithText("2024년 2학기 / First").assertIsDisplayed()
            assertTrue("저장한 일정이 시간표에 표시되어야 합니다", compose.onAllNodesWithText("Etching").fetchSemanticsNodes().any { !it.boundsInRoot.isEmpty })
        }
    }

    private fun openCustomForm() {
        compose.openToolbarEditor("시간표")
        compose.onNodeWithText("Printmaking").assertIsDisplayed()
        compose.onNodeWithText("직접 추가").performClick()
        compose.onNodeWithText("일정명").assertIsDisplayed()
        compose.onNodeWithText("Printmaking").assertIsNotDisplayed()
    }

    @Test
    fun `둘째_행의_시작이_등록된_수업의_끝과_같으면_시간을_적용하고_충돌_안내를_띄우지_않는다`() {
        withSecondPicker(startPicker = true) { vm ->
            val minutes = hasAnyAncestor(isDialog()) and hasScrollToIndexAction() and hasAnyDescendant(hasText("30"))
            compose.onNode(minutes).performScrollToIndex(0)
            assertPickerSelection("11", "00")
            dialogButton("확인").performClick()
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithText("11:00", useUnmergedTree = true).assertIsDisplayed()
            compose.runOnIdle {
                val row = vm.customContentState.value.data.single { it.place == "Workshop" }
                assertEquals(DayOfWeek.MONDAY to LocalTime.of(11, 0), row.dayOfWeek to row.startTime)
                assertRegistrations(vm, 501 to 41, 802 to 73)
                assertNoWrites()
            }
        }
    }

    @Test
    fun `둘째_행의_종료가_등록된_수업의_시작과_같으면_시간을_적용하고_충돌_안내를_띄우지_않는다`() {
        withSecondPicker(startPicker = false) { vm ->
            val minutes = hasAnyAncestor(isDialog()) and hasScrollToIndexAction() and hasAnyDescendant(hasText("30"))
            compose.onNode(minutes).performScrollToIndex(1)
            assertPickerSelection("10", "30")
            dialogButton("확인").performClick()
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithText("10:30", useUnmergedTree = true).assertIsDisplayed()
            compose.runOnIdle {
                val row = vm.customContentState.value.data.single { it.place == "Workshop" }
                assertEquals(DayOfWeek.TUESDAY to LocalTime.of(10, 30), row.dayOfWeek to row.endTime)
                assertRegistrations(vm, 501 to 41, 802 to 73)
                assertNoWrites()
            }
        }
    }

    private fun assertPickerSelection(hour: String, minute: String) {
        val wheels = compose.onAllNodes(hasAnyAncestor(isDialog()) and hasScrollToIndexAction()).fetchSemanticsNodes().sortedBy { it.boundsInRoot.center.x }
        assertEquals(2, wheels.size)
        for ((wheel, value) in wheels.zip(listOf(hour, minute))) {
            val owner = SemanticsMatcher("시간 선택 열") { it.id == wheel.id }
            val label = compose.onNode(hasAnyAncestor(owner) and hasText(value), useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$value 값이 선택 위치에 있어야 한다", wheel.boundsInRoot.center.y in label.top..label.bottom)
        }
    }

    private fun withSecondPicker(startPicker: Boolean, test: (TimetableViewModel) -> Unit) {
        val course = if (startPicker) first else first.copy(name = "Ceramics", classTime = listOf(103, 104))
        val day = if (startPicker) DayOfWeek.MONDAY else DayOfWeek.TUESDAY
        val start = if (startPicker) LocalTime.of(11, 30) else LocalTime.of(9, 0)
        val end = if (startPicker) LocalTime.of(12, 30) else LocalTime.of(10, 0)
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, registeredCourse = course, catalog = listOf(replacement, course, other)) }) { _, vm ->
            openCustomForm()
            compose.runOnIdle {
                vm.updateScheduleTextChange("Study")
                val firstRow = vm.customContentState.value.data.single()
                vm.updateDayOfWeekChange(firstRow.copy(dayOfWeek = DayOfWeek.FRIDAY))
                vm.updateEndTimeContent(vm.customContentState.value.data.single().copy(endTime = LocalTime.of(14, 0)))
                vm.updateExtraPlaceByIdTextChange(firstRow.id, "Library")
                vm.addCustomExtraContent()
                val second = vm.customContentState.value.data.last()
                vm.updateDayOfWeekChange(second.copy(dayOfWeek = DayOfWeek.THURSDAY))
                vm.updateEndTimeContent(vm.customContentState.value.data.last().copy(endTime = end))
                vm.updateStarTimeContent(vm.customContentState.value.data.last().copy(startTime = start))
                vm.updateDayOfWeekChange(vm.customContentState.value.data.last().copy(dayOfWeek = day))
                vm.updateExtraPlaceByIdTextChange(second.id, "Workshop")
            }
            compose.runOnIdle {
                assertEquals(2, vm.customContentState.value.data.size)
                val row = vm.customContentState.value.data.single { it.place == "Workshop" }
                assertEquals(start to end, row.startTime to row.endTime)
                val registered = vm.state.value.timetableEvents.single { it.id == 501 }
                assertEquals(day, registered.dayOfWeek)
                assertEquals(if (startPicker) LocalTime.of(11, 0) else LocalTime.of(10, 30), if (startPicker) registered.end else registered.start)
                assertNoWrites()
            }
            compose.onNode(isDialog()).assertDoesNotExist()
            openRightOf((if (startPicker) start else end).toString())
            dialogButton("확인").assertIsDisplayed()
            test(vm)
        }
    }

    private fun openRightOf(label: String) {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
        val anchor = compose.onNodeWithText(label, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val actions = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val button = actions.fetchSemanticsNodes().withIndex().filter { (_, node) ->
            val box = node.boundsInRoot
            !box.isEmpty && box.center.x > anchor.right && anchor.center.y in box.top..box.bottom
        }.minBy { (_, node) -> node.boundsInRoot.center.x - anchor.right }
        actions[button.index].performClick()
    }

    @Test
    fun `상세에서_삭제한_분반을_수업_추가_목록에서_다시_담으면_동명_수업은_유지되고_새_등록_한_건만_생긴다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, catalog = listOf(first)) }) { _, vm ->
            touchMeeting("Studio", "월", "화") { longClick(it) }
            compose.onNodeWithText("강의 삭제").assertIsDisplayed().performClick()
            dialogButton("삭제하기").assertIsDisplayed().performClick()
            compose.runOnIdle {
                assertEquals(listOf(501), removed)
                assertRegistrations(vm, 802 to 73)
            }
            val catalog = hasAnyAncestor(hasScrollToIndexAction()) and hasText("Nora Kim", substring = true)
            if (compose.onAllNodes(catalog, useUnmergedTree = true).fetchSemanticsNodes().none { !it.boundsInRoot.isEmpty }) compose.openToolbarEditor("시간표")
            clickCatalogAction("Studio")
            compose.runOnIdle {
                assertEquals(listOf(67 to listOf(41)), additions)
                assertEquals(listOf(501), removed)
                assertTrue(catalogRemovals.isEmpty() && groupRemovals.isEmpty())
                assertRegistrations(vm, 802 to 73, 922 to 41)
            }
        }
    }

    @Test
    fun `목록에서_삭제한_강의를_다시_추가하면_새_등록_한_건만_생긴다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, catalog = listOf(first)) }) { _, vm ->
            compose.openToolbarEditor("시간표")
            clickCatalogAction("Studio")
            compose.runOnIdle {
                assertEquals(listOf(67 to 41), catalogRemovals)
                assertRegistrations(vm, 802 to 73)
            }
            clickCatalogAction("Studio")
            compose.runOnIdle {
                assertEquals(listOf(67 to listOf(41)), additions)
                assertRegistrations(vm, 922 to 41, 802 to 73)
            }
        }
    }

    private fun fillCustomField(label: String, value: String) {
        val caption = hasText(label)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(caption)
        val labelNode = compose.onNode(caption, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode()
        val prompt = hasText(label, substring = true) and hasText("입력", substring = true)
        val hint = compose.onAllNodes(prompt, useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()
        val editors = compose.onAllNodes(hasSetTextAction() and hasAnyAncestor(hasScrollToIndexAction()), useUnmergedTree = true)
        val candidates = editors.fetchSemanticsNodes()
        fun editorInGroup(anchor: androidx.compose.ui.semantics.SemanticsNode): Int? {
            for (group in generateSequence(anchor) { it.parent }.takeWhile { SemanticsActions.ScrollToIndex !in it.config }) {
                val index = candidates.indices.singleOrNull { i -> generateSequence(candidates[i]) { it.parent }.any { it.id == group.id } }
                if (index != null) return index
            }
            return null
        }
        val index = hint?.let(::editorInGroup) ?: editorInGroup(labelNode) ?: candidates.indices.singleOrNull { i ->
            val anchor = (hint ?: labelNode).boundsInRoot
            val field = candidates[i].boundsInRoot
            !anchor.isEmpty && !field.isEmpty && anchor.center.y in field.top..field.bottom
        }
        val editor = editors[requireNotNull(index) { "'$label' 레이블 또는 안내 문구에 연결된 입력란을 찾을 수 없습니다" }]
        editor.performScrollTo().assertIsDisplayed().performSemanticsAction(SemanticsActions.SetText) { it(androidx.compose.ui.text.AnnotatedString(value)) }
    }

    @Test
    fun `정규_강의_편집의_완료를_누르면_목록이_닫히고_시간표만_남는다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            compose.openToolbarEditor("시간표")
            compose.onNodeWithText("Printmaking").assertIsDisplayed()
            compose.onNodeWithText("완료").assertIsDisplayed().performClick()
            compose.onNodeWithText("Printmaking").assertIsNotDisplayed()
            compose.onNodeWithText("2024년 2학기 / First").assertIsDisplayed()
            compose.runOnIdle {
                assertRegistrations(vm, 501 to 41, 802 to 73)
                assertNoWrites()
            }
        }
    }

    private fun openByGesture(gesture: TouchInjectionScope.(Offset) -> Unit) {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, multiRoom = true) }) { _, vm ->
            touchWednesday(gesture = gesture)
            val heading = compose.onNodeWithText("수업 상세", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val footer = compose.onNodeWithText("강의 삭제", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            fun visibleInDetail(text: String) = compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().any {
                val rect = it.boundsInRoot
                !rect.isEmpty && rect.top >= heading.bottom && rect.bottom <= footer.top
            }
            assertTrue(visibleInDetail("Jin Park"))
            assertEquals(false, visibleInDetail("Nora Kim"))
            for (day in listOf("수", "금")) {
                val weekday = Regex("(?:^|[\\s,/(])$day(?:요일)?\\s*(?:[0-9]|$)")
                val hasMeeting = compose.onAllNodesWithText(day, substring = true, useUnmergedTree = true).fetchSemanticsNodes().any { node ->
                    val bounds = node.boundsInRoot
                    !bounds.isEmpty &&
                        bounds.top >= heading.bottom &&
                        bounds.bottom <= footer.top &&
                        node.config[SemanticsProperties.Text].any { weekday.containsMatchIn(it.text) }
                }
                assertTrue("$day 수업 시간도 상세에 표시되어야 한다", hasMeeting)
            }
            compose.runOnIdle {
                val detail = requireNotNull(vm.state.value.detailLecture)
                assertEquals(802, detail.id)
                assertEquals(mapOf("East" to listOf(200, 201, 202, 203), "Garden" to listOf(402, 403)), detail.classInfos.associate { it.classPlace to it.classTime })
            }
        }
    }

    @Test
    fun `뒤쪽_요일의_블록을_길게_누르면_같은_등록의_두_요일과_시간이_상세에_함께_보인다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, multiRoom = true) }) { _, vm ->
            touchMeeting("Studio", "금", "목") { longClick(it) }
            val heading = compose.onNodeWithText("수업 상세").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val footer = compose.onNodeWithText("강의 삭제").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val labels = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
                .filter { !it.boundsInRoot.isEmpty && it.boundsInRoot.top >= heading.bottom && it.boundsInRoot.bottom <= footer.top }
                .flatMap { it.config[SemanticsProperties.Text] }.joinToString(" ") { it.text }
            assertTrue(labels, labels.contains("Jin Park"))
            fun meeting(day: String, begin: String, end: String) = Regex("""$day(?:요일)?\s*[:(]?\s*$begin\s*[-~–]\s*$end""").containsMatchIn(labels)
            assertTrue(labels, meeting("수", "(?:0?1A|0?9(?::00)?)", "(?:0?2B|11(?::00)?)"))
            assertTrue(labels, meeting("금", "(?:0?2A|10(?::00)?)", "(?:0?2B|11(?::00)?)"))
            compose.runOnIdle { assertEquals(802, vm.state.value.detailLecture?.id) }
        }
    }

    @Test
    fun `개인_일정의_삭제를_취소하면_같은_등록_식별자로_시간표에_남는다`() {
        withPersonal { vm ->
            compose.onNodeWithText("강의 삭제").performClick()
            dialogButton("취소").performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(emptyList<Int>(), removed)
                assertRegistrations(vm, 501 to 41, 802 to 0)
            }
        }
    }

    @Test
    fun `개인_일정_삭제를_확인해야_그_등록만_사라지고_정규_수업은_남는다`() {
        withPersonal { vm ->
            compose.onNodeWithText("강의 삭제").performClick()
            compose.runOnIdle { assertEquals(emptyList<Int>(), removed) }
            dialogButton("삭제하기").performClick()
            compose.runOnIdle {
                assertEquals(listOf(802), removed)
                assertRegistrations(vm, 501 to 41)
            }
        }
    }

    private fun withPersonal(test: (TimetableViewModel) -> Unit) {
        withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = false, personal = true) }) { _, vm ->
            touchWednesday("Field sketch")
            test(vm)
        }
    }

    @Test
    fun `시간이_겹친_강의의_추가를_취소하면_등록을_요청하지_않고_기존_시간표가_남는다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            requestOverlap(vm)
            dialogButton("취소").performClick()
            dialogButton("대체하기").assertDoesNotExist()
            compose.runOnIdle {
                assertNoWrites()
                assertRegistrations(vm, 501 to 41, 802 to 73)
            }
        }
    }

    @Test
    fun `충돌_안내에서_대체를_확인하면_겹치는_등록만_지우고_새_강의를_등록한다`() {
        withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
            requestOverlap(vm)
            dialogButton("대체하기").performClick()
            dialogButton("대체하기").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(listOf(listOf(501)), groupRemovals)
                assertEquals(listOf(67 to listOf(91)), additions)
                assertRegistrations(vm, 802 to 73, 919 to 91)
            }
        }
    }

    private fun requestOverlap(vm: TimetableViewModel) {
        compose.openToolbarEditor("시간표")
        clickCatalogAction("Printmaking")
        dialogButton("대체하기").assertIsDisplayed()
        compose.runOnIdle {
            assertNoWrites()
            assertRegistrations(vm, 501 to 41, 802 to 73)
        }
    }

    private fun clickCatalogAction(title: String) {
        val owner = hasClickAction() and hasAnyDescendant(hasText(title)) and hasAnyAncestor(hasScrollToIndexAction())
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasAnyAncestor(owner)
        compose.onNode(button, useUnmergedTree = true).assertIsDisplayed().performClick()
    }

    private fun dialogButton(label: String) = compose.onNode(hasText(label) and hasAnyAncestor(isDialog()))

    @Test
    @SdkSuppress(minSdkVersion = 30)
    fun `다운로드를_확인해_저장한_사진에는_삭제한_수요일_수업_대신_남은_월요일_수업만_보인다`() {
        OwnedTimetableDownloads().use { album ->
            lateinit var blank: Bitmap
            withActivityVM<TimetableActivity, TimetableViewModel>({ createVM(empty = true) }) { _, vm ->
                compose.runOnIdle { assertRegistrations(vm) }
                blank = downloaded(album)
            }
            withActivityVM<TimetableActivity, TimetableViewModel>(::createVM) { _, vm ->
                compose.runOnIdle { assertRegistrations(vm, 501 to 41, 802 to 73) }
                val both = downloaded(album)
                touchWednesday()
                compose.onNodeWithText("강의 삭제").assertIsDisplayed().performClick()
                dialogButton("삭제하기").performClick()
                compose.runOnIdle { assertRegistrations(vm, 501 to 41) }
                val mondayOnly = downloaded(album)
                val monday = horizontalSignal(blank, mondayOnly)
                val wednesday = horizontalSignal(mondayOnly, both)
                assertTrue("남은 수업과 삭제한 수업은 서로 다른 요일에 표시되어야 한다", percentile(monday, 85) < percentile(wednesday, 15))
            }
        }
    }

    private fun downloaded(album: OwnedTimetableDownloads): Bitmap {
        compose.onNodeWithText("시간표 다운로드").assertIsDisplayed().performClick()
        return album.decodeAfter { dialogButton("다운로드").assertIsDisplayed().performClick() }
    }

    private fun horizontalSignal(first: Bitmap, second: Bitmap): LongArray {
        assertEquals(first.width to first.height, second.width to second.height)
        val a = IntArray(first.width)
        val b = IntArray(first.width)
        val difference = LongArray(first.width)
        for (y in 0 until first.height) {
            first.getPixels(a, 0, a.size, 0, y, a.size, 1)
            second.getPixels(b, 0, b.size, 0, y, b.size, 1)
            for (x in a.indices) {
                for (shift in 0..16 step 8) difference[x] += abs(((a[x] ushr shift) and 255) - ((b[x] ushr shift) and 255)).toLong()
            }
        }
        return difference
    }

    private fun percentile(signal: LongArray, percent: Int): Int {
        val total = signal.sum()
        assertTrue("다운로드한 격자에서 등록된 수업의 유무가 구별되어야 한다", total > 0)
        var cumulative = 0L
        return signal.indices.first { x ->
            cumulative += signal[x]
            cumulative * 100 >= total * percent
        }
    }

    private fun assertNoWrites() {
        assertEquals(false, updated)
        assertEquals(emptyList<Int>(), removed)
        assertEquals(emptyList<List<Int>>(), groupRemovals)
        assertEquals(emptyList<Pair<Int, List<Int>>>(), additions)
        assertTrue(catalogRemovals.isEmpty())
        assertTrue(customRequests.isEmpty())
    }

    private fun assertRegistrations(vm: TimetableViewModel, vararg expected: Pair<Int, Int>) {
        val state = vm.state.value
        assertEquals(expected.sortedBy { it.first }, state.timetableLectures.timetable.map { it.id to it.lectureId }.sortedBy { it.first })
        assertEquals(expected.sortedBy { it.first }, state.timetableEvents.map { it.id to it.lectureId }.sortedBy { it.first })
    }

    private fun touchWednesday(title: String = "Studio", gesture: TouchInjectionScope.(Offset) -> Unit = { click(it) }) = touchMeeting(title, "수", "화", gesture)

    private fun touchMeeting(title: String, day: String, neighbor: String, gesture: TouchInjectionScope.(Offset) -> Unit) {
        val root = compose.onRoot()
        fun header(day: String) = compose.onAllNodesWithText(day, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }.first { !it.isEmpty }
        val target = header(day)
        val radius = abs(header(neighbor).center.x - target.center.x) / 2
        val label = compose.onAllNodesWithText(title, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
            .filter { !it.isEmpty && abs(it.center.x - target.center.x) < radius && it.center.y > target.bottom }.minBy { it.top }
        val origin = root.fetchSemanticsNode().boundsInRoot.topLeft
        root.performTouchInput { gesture(label.center - origin) }
    }

    private fun createVM(): TimetableViewModel = createVM(empty = false)

    private fun createVM(empty: Boolean, personal: Boolean = false, multiRoom: Boolean = false, catalog: List<Lecture> = listOf(replacement, first, other), registeredCourse: Lecture = first): TimetableViewModel {
        val lookup = mockk<TimetableRepository>()
        every { lookup.getUserSemesters() } returns flowOf(listOf(Semester(2024, Season.Fall)))
        every { lookup.getSemesters() } returns flowOf(listOf(Semester(2024, Season.Fall)))
        every { lookup.getLectures("20242") } returns flowOf(catalog)
        every { lookup.getTimetableFrames("20242") } returns flowOf(listOf(TimetableFrame(67, "First", true)))
        val wednesday = other.toTimetableLecture().copy(id = 802)
        val meetings = if (multiRoom) listOf(TimetableLectureClassInfo(listOf(200, 201, 202, 203), "East"), TimetableLectureClassInfo(listOf(402, 403), "Garden")) else wednesday.classInfos
        val selected = wednesday.copy(classInfos = meetings)
        val rows = mutableListOf(registeredCourse.toTimetableLecture().copy(id = 501), if (personal) selected.copy(lectureId = 0, classTitle = "Field sketch") else selected)
        if (empty) rows.clear()
        val repo = object : TimetableRepository by lookup {
            override suspend fun getTimetableLectures(semester: String): Result<TimetableLectures> {
                require(semester == "20242")
                return Result.success(TimetableLectures(timetableFrameId = -1, timetable = emptyList(), grades = 0, totalGrades = 0))
            }

            override suspend fun getTimetableLectures(timetableFrameId: Int): Result<TimetableLectures> {
                require(timetableFrameId == 67)
                return Result.success(TimetableLectures(timetableFrameId = 67, timetable = rows.filterNot { it.id in removed }, grades = 0, totalGrades = 0))
            }

            override suspend fun putTimetableLectures(lectures: TimetableLecturesQuery): Result<TimetableLectures> {
                updated = true
                return Result.failure(IllegalStateException("Unexpected timetable update"))
            }

            override suspend fun deleteTimetableLecture(id: Int): Result<Unit> {
                removed.add(id)
                return Result.success(Unit)
            }

            override suspend fun deleteTimetableLectures(lectureIds: List<Int>): Result<Unit> {
                groupRemovals.add(lectureIds)
                rows.removeAll { it.id in lectureIds }
                return Result.success(Unit)
            }

            override suspend fun deleteTimetableFrameLecture(frameId: Int, lectureId: Int): Result<Unit> {
                catalogRemovals.add(frameId to lectureId)
                require(frameId == 67)
                rows.removeAll { it.lectureId == lectureId }
                return Result.success(Unit)
            }

            override suspend fun postTimetableCustomLectures(frameId: Int, lectures: List<Lecture>): Result<TimetableLectures> {
                customRequests.add(frameId to lectures)
                rows.add(lectures.single().toTimetableLecture().copy(id = 921, lectureId = 0))
                return getTimetableLectures(frameId)
            }

            override suspend fun postTimetableLectures(frameId: Int, lectures: List<Lecture>): Result<TimetableLectures> {
                additions.add(frameId to lectures.map { it.id })
                val lecture = lectures.single()
                val id = when (lecture.id) {
                    replacement.id -> 919
                    first.id -> 922
                    else -> error("Unexpected course: ${lecture.id}")
                }
                rows.add(lecture.toTimetableLecture().copy(id = id))
                return getTimetableLectures(frameId)
            }
        }
        return TimetableViewModel(GetLecturesUseCase(repo), GetUserSemestersUseCase(repo), GetTimetableFramesUseCase(repo), AddTimetableLectureUseCase(repo), DeleteTimetableLectureUseCase(repo), DeleteTimetableFrameLectureUseCase(repo), repo)
    }
}

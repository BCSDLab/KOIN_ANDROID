package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.feature.timetable.model.SemesterModel
import `in`.koreatech.koin.feature.timetable.model.SemesterType
import `in`.koreatech.koin.feature.timetable.view.SemesterScreen
import `in`.koreatech.koin.feature.timetable.view.dialog.EditTimetableFrameDialog
import `in`.koreatech.koin.feature.timetable.viewmodel.ScreenState
import `in`.koreatech.koin.feature.timetable.viewmodel.ScreenStateUIMode
import kotlin.math.roundToInt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SemesterScreenUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val spring = SemesterModel(2024, SemesterType.Spring)
    private val summer = SemesterModel(2024, SemesterType.Summer)
    private val groups = mapOf(
        summer to listOf(TimetableFrame(82, "Botany", true)),
        spring to listOf(TimetableFrame(29, "Studio", true))
    )

    @Test
    fun `로그인한_학생에게_시간표가_없으면_추가_안내가_보인다`() {
        show(emptyMap())
        compose.onNodeWithText("등록된 시간표가 없어요.", substring = true).assertIsDisplayed()
        assertAddInstruction()
    }

    @Test
    fun `시간표를_누르면_해당_학기와_시간표를_연다`() {
        val opened = mutableListOf<Pair<SemesterModel, Int>>()
        val namedAlike = groups + (spring to listOf(TimetableFrame(17, "Studio", true), TimetableFrame(29, "Studio", false)))
        show(namedAlike) { semester, frame -> opened.add(semester to frame.id) }
        compose.onAllNodesWithText("Studio")[1].performClick()
        compose.runOnIdle { assertEquals(listOf(SemesterModel(2024, SemesterType.Spring) to 29), opened) }
    }

    @Test
    fun `비회원에게는_학기_설정을_표시하지_않는다`() {
        val frame = TimetableFrame(29, "시간표1", true)
        val guest = mutableStateOf(false)
        val edits = mutableListOf<Pair<SemesterModel, Int>>()
        show(mapOf(spring to listOf(frame)), role = { guest.value }, edit = { term, item -> edits.add(term to item.id) })
        val root = compose.onRoot()
        val origin = root.fetchSemanticsNode().boundsInRoot.topLeft
        fun nameCenter() = compose.onNodeWithText(frame.timetableName, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.center
        val memberName = nameCenter()
        val gear = compose.onNodeWithContentDescription("설정").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        fun pixels(area: Rect): IntArray {
            val width = area.width.roundToInt()
            val height = area.height.roundToInt()
            val offset = area.topLeft - origin
            return IntArray(width * height).also {
                root.captureToImage().asAndroidBitmap().getPixels(it, 0, width, offset.x.roundToInt(), offset.y.roundToInt(), width, height)
            }
        }
        val memberIcon = pixels(gear)
        compose.runOnIdle { guest.value = true }
        assertGuestGuidance()
        val guestArea = gear.translate(nameCenter() - memberName)
        assertTrue("비회원 행에는 회원 설정 아이콘이 없어야 합니다", !pixels(guestArea).contentEquals(memberIcon))
        compose.onNodeWithContentDescription("설정").assertDoesNotExist()
        root.performTouchInput { click(guestArea.center - origin) }
        compose.runOnIdle {
            assertTrue(edits.isEmpty())
            guest.value = false
        }
        val restored = gear.translate(nameCenter() - memberName)
        assertArrayEquals(memberIcon, pixels(restored))
        root.performTouchInput { click(restored.center - origin) }
        compose.runOnIdle { assertEquals(listOf(spring to 29), edits) }
    }

    @Test
    fun `비회원에게는_로그인_안내가_보인다`() {
        show(groups, guest = true)
        compose.onNodeWithText("로그인", substring = true).assertIsDisplayed()
        assertGuestGuidance()
    }

    @Test
    fun `비회원이_로그인_안내를_누르면_로그인을_요청한다`() {
        var logins = 0
        show(groups, guest = true, login = { logins++ })
        compose.onNodeWithText("로그인", substring = true).performClick()
        compose.runOnIdle { assertEquals(1, logins) }
    }

    @Test
    fun `여름학기_동명_시간표의_설정을_누르면_그_학기와_식별자로_편집한다`() = checkSettings(0, summer, 82)

    @Test
    fun `봄학기_동명_시간표의_설정을_누르면_그_학기와_식별자로_편집한다`() = checkSettings(1, spring, 29)

    @Test
    fun `학기_머리글의_추가를_누르면_해당_학기에_시간표를_요청한다`() {
        val additions = mutableListOf<SemesterModel>()
        show(groups, add = { additions.add(it) })
        val title = compose.onNodeWithText("2024 1학기", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val actions = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val index = actions.fetchSemanticsNodes().withIndex().single { (_, node) ->
            val bounds = node.boundsInRoot
            bounds.left >= title.right && title.center.y in bounds.top..bounds.bottom
        }.index
        actions[index].performClick()
        compose.runOnIdle { assertEquals(listOf(spring), additions) }
    }

    @Test
    fun `각_학기의_행은_해당_학기_제목_아래에_최신_학기부터_보인다`() {
        show(groups)
        val ordered = listOf("2024 여름학기", "Botany", "2024 1학기", "Studio")
            .map { compose.onNodeWithText(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        assertTrue(ordered.zipWithNext().all { (before, after) -> before.bottom <= after.top })
    }

    @Test
    fun `기본_시간표가_바뀌면_동명_목록에서_두_행의_표시만_바뀐다`() {
        val rows = listOf(TimetableFrame(29, "Studio", true), TimetableFrame(17, "Studio", false), TimetableFrame(83, "Studio", false))
        val frames = mutableStateOf(mapOf(spring to rows))
        show(frames.value, current = { frames.value })
        assertBookmarks(listOf(true, false, false))
        compose.runOnIdle { frames.value = mapOf(spring to listOf(rows[0].copy(isMain = false), rows[1].copy(isMain = true), rows[2])) }
        assertBookmarks(listOf(false, true, false))
        compose.runOnIdle { frames.value = mapOf(spring to rows) }
        assertBookmarks(listOf(true, false, false))
    }

    @Test
    fun `이름을_저장하면_회원_목록에_새_이름이_보이고_이전_이름은_사라진다`() {
        editName()
        compose.onNodeWithText("저장").performClick()
        compose.onNodeWithText("Etching").assertIsDisplayed()
        compose.onNodeWithText("Studio").assertDoesNotExist()
    }

    @Test
    fun `이름_편집을_취소하고_목록으로_돌아오면_기존_이름이_남는다`() {
        editName()
        compose.dismissTimetableSettings { compose.waitUntil(timeoutMillis = 5_000, condition = it) }
        compose.onNodeWithText("저장").assertDoesNotExist()
        compose.onNodeWithText("Studio").assertIsDisplayed()
        compose.onNodeWithText("Etching").assertDoesNotExist()
    }

    @Test
    fun `목록에서_빈_상태로_바뀌면_기존_행_대신_추가_안내가_나타난다`() {
        val mode = mutableStateOf(ScreenStateUIMode.BASIC)
        val items = mutableStateOf(groups)
        show(groups, current = { items.value }, mode = { mode.value })
        compose.onNodeWithText("Studio").assertIsDisplayed()
        compose.runOnIdle {
            mode.value = ScreenStateUIMode.EMPTY
            items.value = emptyMap()
        }
        compose.onNodeWithText("Studio").assertDoesNotExist()
        compose.onNodeWithText("등록된 시간표가 없어요.", substring = true).assertIsDisplayed()
        assertAddInstruction()
        compose.runOnIdle {
            mode.value = ScreenStateUIMode.BASIC
            items.value = groups
        }
        compose.onNodeWithText("Studio").assertIsDisplayed()
        compose.onNodeWithText("시간표를 추가해보세요", substring = true).assertDoesNotExist()
    }

    @Test
    fun `빈_상태에서_목록으로_바뀌면_추가_안내_대신_새_행이_나타난다`() {
        val mode = mutableStateOf(ScreenStateUIMode.EMPTY)
        val items = mutableStateOf(emptyMap<SemesterModel, List<TimetableFrame>>())
        show(emptyMap(), current = { items.value }, mode = { mode.value })
        compose.onNodeWithText("등록된 시간표가 없어요.", substring = true).assertIsDisplayed()
        assertAddInstruction()
        compose.runOnIdle {
            mode.value = ScreenStateUIMode.BASIC
            items.value = groups
        }
        compose.onNodeWithText("등록된 시간표가 없어요.", substring = true).assertDoesNotExist()
        compose.onNodeWithText("시간표를 추가해보세요", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Studio").assertIsDisplayed()
    }

    @Test
    fun `동명_시간표의_삭제를_취소한_뒤_다른_행에서_확인하면_나중_행만_삭제를_요청한다`() {
        val pair = listOf(TimetableFrame(29, "Studio", true), TimetableFrame(82, "Studio", false))
        val editor = mutableStateOf<TimetableFrame?>(null)
        val removals = mutableListOf<Int>()
        compose.setContent {
            RebrandKoinTheme {
                SemesterScreen(
                    state = ScreenState(mode = ScreenStateUIMode.BASIC),
                    userTimetables = mapOf(spring to pair),
                    isAnonymous = false,
                    onClickEditTimetable = { _, selected -> editor.value = selected }
                )
                editor.value?.let { selected ->
                    EditTimetableFrameDialog(
                        timetableFrameState = selected,
                        onDismiss = { editor.value = null },
                        onConfirmEdit = {},
                        onDeleteFrame = {
                            removals.add(selected.id)
                            editor.value = null
                        }
                    )
                }
            }
        }
        compose.onAllNodesWithContentDescription("설정")[0].performClick()
        compose.onNodeWithText("삭제").performClick()
        compose.onNodeWithText("취소").performClick()
        compose.onNodeWithText("삭제하기").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(emptyList<Int>(), removals)
            editor.value = null
        }
        compose.onNodeWithText("저장").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("설정")[1].performClick()
        compose.onNodeWithText("삭제").performClick()
        compose.runOnIdle { assertEquals(emptyList<Int>(), removals) }
        compose.onNodeWithText("삭제하기").performClick()
        compose.runOnIdle { assertEquals(listOf(82), removals) }
    }

    @Test
    fun `같은_목록에서_로그인_상태가_바뀌면_회원_설정과_비회원_안내가_서로_교체된다`() {
        val guest = mutableStateOf(false)
        show(groups, role = { guest.value })
        fun member() {
            compose.onAllNodesWithContentDescription("설정").assertCountEquals(2)
            compose.onNodeWithText("학기를 편집", substring = true).assertDoesNotExist()
        }
        member()
        compose.runOnIdle { guest.value = true }
        assertGuestGuidance()
        compose.onNodeWithContentDescription("설정").assertDoesNotExist()
        compose.runOnIdle { guest.value = false }
        member()
    }

    private fun assertGuestGuidance() {
        compose.onNodeWithText("학기를 편집", substring = true).assertIsDisplayed()
        compose.onNodeWithText("예비 시간표", substring = true).assertIsDisplayed()
    }

    private fun assertAddInstruction() {
        compose.onNodeWithText("우측 상단 버튼", substring = true).assertIsDisplayed()
        compose.onNodeWithText("시간표를 추가해보세요", substring = true).assertIsDisplayed()
    }

    private fun checkSettings(index: Int, expectedTerm: SemesterModel, expectedId: Int) {
        val requests = mutableListOf<Pair<SemesterModel, Int>>()
        val namesakes = groups + (summer to listOf(TimetableFrame(82, "Studio", true)))
        show(namesakes, edit = { term, frame -> requests.add(term to frame.id) })
        compose.onAllNodesWithContentDescription("설정")[index].performClick()
        compose.runOnIdle { assertEquals(listOf(expectedTerm to expectedId), requests) }
    }

    private fun assertBookmarks(expected: List<Boolean>) {
        val names = compose.onAllNodesWithText("Studio", useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        val settings = compose.onAllNodesWithContentDescription("설정", useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        val actions = compose.onAllNodes(hasClickAction(), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        val bookmarks = names.map { name ->
            val gear = settings.single { name.center.y in it.top..it.bottom }
            actions.any { action -> name.center.y in action.top..action.bottom && action.left >= name.right && action.center.x < gear.left }
        }
        assertEquals(expected, bookmarks)
    }

    private fun editName() {
        val frame = mutableStateOf(TimetableFrame(29, "Studio", true))
        val editing = mutableStateOf(false)
        compose.setContent {
            RebrandKoinTheme {
                SemesterScreen(
                    state = ScreenState(mode = ScreenStateUIMode.BASIC),
                    userTimetables = mapOf(spring to listOf(frame.value)),
                    isAnonymous = false,
                    onClickEditTimetable = { _, _ -> editing.value = true }
                )
                if (editing.value) {
                    EditTimetableFrameDialog(
                        timetableFrameState = frame.value,
                        onDismiss = { editing.value = false },
                        onConfirmEdit = {
                            frame.value = it
                            editing.value = false
                        },
                        onDeleteFrame = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Studio").assertIsDisplayed()
        compose.onNodeWithContentDescription("설정").performClick()
        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString("Etching")) }
    }

    private fun show(
        frames: Map<SemesterModel, List<TimetableFrame>>,
        guest: Boolean = false,
        login: () -> Unit = {},
        edit: (SemesterModel, TimetableFrame) -> Unit = { _, _ -> },
        add: (SemesterModel) -> Unit = {},
        current: () -> Map<SemesterModel, List<TimetableFrame>> = { frames },
        mode: () -> ScreenStateUIMode = { if (frames.isEmpty()) ScreenStateUIMode.EMPTY else ScreenStateUIMode.BASIC },
        role: () -> Boolean = { guest },
        open: (SemesterModel, TimetableFrame) -> Unit = { _, _ -> }
    ) {
        compose.setContent {
            RebrandKoinTheme {
                SemesterScreen(
                    state = ScreenState(mode = mode()),
                    userTimetables = current(),
                    isAnonymous = role(),
                    onClickTimetable = open,
                    onClickEditTimetable = edit,
                    onClickAddTimetable = add,
                    onClickLoginText = login
                )
            }
        }
    }
}

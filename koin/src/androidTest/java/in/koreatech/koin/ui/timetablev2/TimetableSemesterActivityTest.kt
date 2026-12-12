package `in`.koreatech.koin.ui.timetablev2

import android.graphics.Bitmap
import android.os.Bundle
import android.view.KeyEvent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import `in`.koreatech.koin.domain.model.timetable.Season
import `in`.koreatech.koin.domain.model.timetable.Semester
import `in`.koreatech.koin.domain.model.timetable.request.TimetableFrameCreateQuery
import `in`.koreatech.koin.domain.model.timetable.request.TimetableFrameQuery
import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.domain.model.user.User
import `in`.koreatech.koin.domain.repository.TimetableRepository
import `in`.koreatech.koin.domain.repository.UserRepository
import `in`.koreatech.koin.domain.usecase.timetable.AddSemesterUseCase
import `in`.koreatech.koin.domain.usecase.timetable.AddTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteSemesterUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetAllFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetSemestersUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableLecturesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetUserSemestersUseCase
import `in`.koreatech.koin.domain.usecase.timetable.RollbackFrameUseCase
import `in`.koreatech.koin.domain.usecase.timetable.UpdateTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.timetable.model.SemesterModel
import `in`.koreatech.koin.feature.timetable.model.SemesterType
import `in`.koreatech.koin.feature.timetable.viewmodel.ScreenStateUIMode
import `in`.koreatech.koin.feature.timetable.viewmodel.SemesterViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@SdkSuppress(minSdkVersion = 29)
@RunWith(AndroidJUnit4::class)
class TimetableSemesterActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val spring = SemesterModel(2024, SemesterType.Spring)
    private val studio = TimetableFrame(29, "Studio", false)
    private val optics = TimetableFrame(17, "Optics", true)
    private val groups = mutableMapOf("20241" to listOf(studio, optics))
    private val created = mutableListOf<String>()
    private val deletedTerms = mutableListOf<String>()
    private val edits = mutableListOf<Triple<Int, String, Boolean>>()
    private val deleted = mutableListOf<Int>()
    private var reject = false
    private var guest = false
    private var populatedIds = setOf(optics.id)
    private val nextFrames = ArrayDeque<TimetableFrame>()
    private val restored = mutableListOf<Int>()

    @Test
    fun `회원이_목록에서_뒤로_가면_시간표를_선택하거나_수정하지_않고_닫힌다`() = backFromList(isGuest = false)

    @Test
    fun `비회원이_목록에서_뒤로_가면_시간표를_선택하거나_수정하지_않고_닫힌다`() = backFromList(isGuest = true)

    private fun backFromList(isGuest: Boolean) {
        guest = isGuest
        val current = Bundle().apply {
            putBoolean(TimetableActivity.IS_ANONYMOUS, isGuest)
            putString(TimetableActivity.SEMESTER, "20241")
            if (!isGuest) {
                putInt(TimetableActivity.FRAME_ID, optics.id)
                putString(TimetableActivity.FRAME_NAME, optics.timetableName)
            }
        }
        val extras = Bundle().apply { putBundle(TimetableActivity.BUNDLE_EXTRA_KEY, current) }
        withActivityVM<TimetableSemesterActivity, SemesterViewModel>(::newVM, forResult = true, launchExtras = extras) { scenario, _ ->
            compose.onNodeWithText(if (guest) "시간표1" else "Optics").assertIsDisplayed()
            compose.tapToolbarBack("시간표 목록")
            val result = scenario.result
            if (result.resultCode != android.app.Activity.RESULT_CANCELED) {
                assertEquals(android.app.Activity.RESULT_OK, result.resultCode)
                val returned = requireNotNull(result.resultData?.getBundleExtra(TimetableSemesterActivity.BUNDLE_EXTRA_KEY))
                assertEquals("20241", returned.getString(TimetableSemesterActivity.SEMESTER))
                if (isGuest) {
                    assertEquals(false, returned.containsKey(TimetableSemesterActivity.TIMETABLE_FRAME_ID))
                    assertEquals(false, returned.containsKey(TimetableSemesterActivity.TIMETABLE_FRAME_NAME))
                } else {
                    assertEquals(optics.id, returned.getInt(TimetableSemesterActivity.TIMETABLE_FRAME_ID))
                    assertEquals(optics.timetableName, returned.getString(TimetableSemesterActivity.TIMETABLE_FRAME_NAME))
                }
            }
            assertEquals(emptyList<String>(), created + deletedTerms)
            assertEquals(emptyList<Int>(), deleted + restored)
            assertEquals(0, edits.size)
        }
    }

    @Test
    fun `삭제와_추가_선택을_취소하고_같은_연도를_다시_열면_저장된_선택만_복원된다`() {
        withSemester { vm ->
            compose.onNodeWithText("Optics").assertIsDisplayed()
            val before = compose.runOnIdle { vm.screenState.value.userTimetableFrames.toMap() }
            fun chip(label: String): Bitmap {
                val text = hasText(label)
                val row = hasAnyAncestor(isDialog()) and hasClickAction() and (text or hasAnyDescendant(text))
                return compose.onNode(row, useUnmergedTree = true).assertIsDisplayed().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            }
            openSpringYear()
            val selected = chip("1학기")
            val absent = chip("2학기")
            dialogButton("1학기").performClick()
            dialogButton("2학기").performClick()
            assertEquals(false, selected.sameAs(chip("1학기")))
            assertEquals(false, absent.sameAs(chip("2학기")))
            dialogButton("이전").performClick()
            dialogButton("취소하기").performClick()
            openSpringYear()
            assertEquals(true, selected.sameAs(chip("1학기")))
            assertEquals(true, absent.sameAs(chip("2학기")))
            dialogButton("적용하기").performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            compose.onNodeWithText("Optics").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(before, vm.screenState.value.userTimetableFrames)
                assertEquals(emptyList<String>(), created + deletedTerms)
            }
        }
    }

    @Test
    fun `기본_시간표가_비어도_보조_시간표에_수업이_있으면_학기_삭제_경고가_나타난다`() {
        populatedIds = setOf(studio.id)
        withSemester { vm ->
            compose.onNodeWithText("Studio").assertIsDisplayed()
            requestSpringRemoval()
            dialogButton("취소").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(setOf(optics.id, studio.id), vm.screenState.value.userTimetableFrames.getValue(spring).map { it.id }.toSet())
                assertEquals(emptyList<String>(), created + deletedTerms)
            }
        }
    }

    @Test
    fun `첫_학기를_추가하면_학기_화면의_빈_안내가_사라지고_서버의_첫_시간표가_보인다`() {
        groups.clear()
        withSemester { vm ->
            instruction().assertIsDisplayed()
            toggleSpring()
            compose.runOnIdle { assertEquals(emptyList<String>(), created) }
            dialogButton("적용하기").performClick()
            compose.onNodeWithText("시간표1").assertIsDisplayed()
            instruction().assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(listOf("20241"), created)
                assertEquals(ScreenStateUIMode.BASIC, vm.screenState.value.mode)
                assertEquals(listOf(103), vm.screenState.value.userTimetableFrames.getValue(spring).map { it.id })
            }
        }
    }

    @Test
    fun `마지막_학기를_삭제하면_보이던_시간표가_사라지고_학기_추가_안내가_나타난다`() {
        withSemester { vm ->
            compose.onNodeWithText("Studio").assertIsDisplayed()
            requestSpringRemoval()
            dialogButton("삭제하기").performClick()
            instruction().assertIsDisplayed()
            compose.onNodeWithText("Studio").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(listOf("20241"), deletedTerms)
                assertEquals(ScreenStateUIMode.EMPTY, vm.screenState.value.mode)
                assertEquals(emptyMap<SemesterModel, List<TimetableFrame>>(), vm.screenState.value.userTimetableFrames)
            }
        }
    }

    @Test
    fun `마지막_학기의_삭제를_취소하면_그_학기의_모든_시간표가_남는다`() {
        withSemester { vm ->
            compose.onNodeWithText("Studio").assertIsDisplayed()
            requestSpringRemoval()
            dialogButton("취소").performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            compose.onNodeWithText("Studio").assertIsDisplayed()
            compose.onNodeWithText("Optics").assertIsDisplayed()
            instruction().assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(emptyList<String>(), deletedTerms)
                assertEquals(emptyList<String>(), created)
                assertEquals(setOf(17, 29), vm.screenState.value.userTimetableFrames.getValue(spring).map { it.id }.toSet())
            }
        }
    }

    @Test
    fun `수업이_있는_학기와_빈_학기를_함께_해제하고_취소하면_세_학기의_시간표가_그대로_남는다`() {
        withMixedRemoval { vm, initial ->
            dialogButton("취소").performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(emptyList<String>(), deletedTerms)
                assertEquals(emptyList<String>(), created)
                assertEquals(initial, vm.screenState.value.userTimetableFrames)
            }
            for (name in listOf("Studio", "Optics", "Garden", "History")) compose.onNodeWithText(name).assertIsDisplayed()
        }
    }

    @Test
    fun `수업이_있는_학기와_빈_학기의_삭제를_한_번_확인하면_두_학기만_사라진다`() {
        withMixedRemoval { vm, initial ->
            dialogButton("삭제하기").performClick()
            compose.waitUntil { deletedTerms.size >= 2 }
            dialogButton("삭제하기").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(listOf("20241", "20242"), deletedTerms.sorted())
                assertEquals(emptyList<String>(), created)
                val kept = initial.filterValues { rows -> rows.any { it.id == 93 } }
                assertEquals(kept, vm.screenState.value.userTimetableFrames)
            }
            for (name in listOf("Studio", "Optics", "Garden")) compose.onNodeWithText(name).assertDoesNotExist()
            compose.onNodeWithText("History").assertIsDisplayed()
        }
    }

    private fun withMixedRemoval(decide: (SemesterViewModel, Map<SemesterModel, List<TimetableFrame>>) -> Unit) {
        groups["20242"] = listOf(TimetableFrame(82, "Garden", true))
        groups["20232"] = listOf(TimetableFrame(93, "History", true))
        val terms = mapOf("20241" to Semester(2024, Season.Spring), "20242" to Semester(2024, Season.Fall), "20232" to Semester(2023, Season.Fall))
        withActivityVM<TimetableSemesterActivity, SemesterViewModel>({ newVM(terms.values.toList(), terms) }) { _, vm ->
            compose.onNodeWithText("Garden").assertIsDisplayed()
            val initial = compose.runOnIdle { vm.screenState.value.userTimetableFrames.toMap() }
            assertEquals(setOf(17, 29, 82, 93), initial.values.flatten().map { it.id }.toSet())
            toggleSpring()
            dialogButton("2학기").performClick()
            dialogButton("적용하기").performClick()
            dialogButton("삭제하기").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(emptyList<String>(), deletedTerms)
                assertEquals(emptyList<String>(), created)
                assertEquals(initial, vm.screenState.value.userTimetableFrames)
            }
            decide(vm, initial)
        }
    }

    @Test
    fun `어느_시간표에도_등록_수업이_없는_학기는_삭제_경고_없이_적용된다`() {
        populatedIds = emptySet()
        withSemester { vm ->
            compose.onNodeWithText("Studio").assertIsDisplayed()
            toggleSpring()
            dialogButton("적용하기").performClick()
            dialogButton("삭제하기").assertDoesNotExist()
            instruction().assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(listOf("20241"), deletedTerms)
                assertEquals(emptyMap<SemesterModel, List<TimetableFrame>>(), vm.screenState.value.userTimetableFrames)
            }
        }
    }

    @Test
    fun `같은_학기에_예비_시간표를_두_번_추가하면_서버가_붙인_이름으로_각각_보인다`() {
        groups["20241"] = listOf(TimetableFrame(29, "시간표1", true))
        nextFrames.addAll(listOf(TimetableFrame(101, "시간표2", false), TimetableFrame(108, "시간표3", false)))
        withSemester { vm ->
            compose.onNodeWithText("시간표1").assertIsDisplayed()
            addAtSpring()
            compose.onNodeWithText("시간표2").assertIsDisplayed()
            addAtSpring()
            val ordered = listOf("시간표1", "시간표2", "시간표3").map { compose.onNodeWithText(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
            assertEquals(true, ordered.zipWithNext().all { (a, b) -> a.bottom <= b.top })
            compose.runOnIdle {
                assertEquals(listOf("20241", "20241"), created)
                assertEquals(setOf(29, 101, 108), vm.screenState.value.userTimetableFrames.getValue(spring).map { it.id }.toSet())
            }
        }
    }

    @Test
    fun `비회원이_학기_편집을_누르면_학기_편집_대신_로그인을_안내한다`() = expectLogin {
        compose.openToolbarEditor("시간표 목록")
    }

    @Test
    fun `비회원이_학기_머리글의_추가를_누르면_예비_시간표를_만들지_않고_로그인을_안내한다`() = expectLogin { addAtSpring() }

    @Test
    fun `비회원이_목록의_로그인_안내를_누르면_로그인_여부를_선택할_수_있다`() = expectLogin {
        compose.onNodeWithText("로그인", substring = true).performClick()
    }

    @Test
    fun `비회원도_공개된_시간표_행을_눌러_선택한_학기를_열_수_있다`() {
        guest = true
        withActivityVM<TimetableSemesterActivity, SemesterViewModel>(::newVM, forResult = true) { scenario, _ ->
            compose.onNodeWithText("시간표1").assertIsDisplayed().performClick()
            val result = scenario.result
            assertEquals(android.app.Activity.RESULT_OK, result.resultCode)
            val data = requireNotNull(result.resultData?.getBundleExtra(TimetableSemesterActivity.BUNDLE_EXTRA_KEY))
            assertEquals("20241", data.getString(TimetableSemesterActivity.SEMESTER))
        }
    }

    private fun expectLogin(action: () -> Unit) {
        guest = true
        withSemester { vm ->
            compose.onNodeWithText("시간표1").assertIsDisplayed()
            action()
            dialogButton("로그인이 필요한 기능이에요.").assertIsDisplayed()
            dialogButton("로그인하기").assertIsDisplayed()
            dialogButton("다음").assertDoesNotExist()
            dialogButton("취소").performClick()
            compose.onNodeWithText("시간표1").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(true, vm.screenState.value.isAnonymous)
                assertEquals(emptyList<String>(), created)
                assertEquals(emptyList<String>(), deletedTerms)
                assertEquals(emptyList<Int>(), deleted)
            }
        }
    }

    private fun addAtSpring() {
        val title = compose.onNodeWithText("2024 1학기", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val actions = compose.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val index = actions.fetchSemanticsNodes().withIndex().single { (_, node) ->
            val bounds = node.boundsInRoot
            bounds.left >= title.right && title.center.y in bounds.top..bounds.bottom
        }.index
        actions[index].performClick()
    }

    @Test
    fun `동명_시간표를_선택하면_해당_행의_학기와_등록_식별자와_이름을_결과로_반환한다`() {
        groups["2024-여름"] = listOf(TimetableFrame(82, "Studio", true))
        withActivityVM<TimetableSemesterActivity, SemesterViewModel>(::newVM, forResult = true) { scenario, _ ->
            val summer = compose.onNodeWithText("2024 여름학기").fetchSemanticsNode().boundsInRoot
            val springHeading = compose.onNodeWithText("2024 1학기").fetchSemanticsNode().boundsInRoot
            val rows = compose.onAllNodesWithText("Studio")
            val summerRow = rows.fetchSemanticsNodes().withIndex().single { (_, node) ->
                val box = node.boundsInRoot
                !box.isEmpty && box.top >= summer.bottom && box.bottom <= springHeading.top
            }
            rows[summerRow.index].assertIsDisplayed().performClick()
            val result = scenario.result
            assertEquals(android.app.Activity.RESULT_OK, result.resultCode)
            val data = requireNotNull(result.resultData?.getBundleExtra(TimetableSemesterActivity.BUNDLE_EXTRA_KEY))
            assertEquals("2024-여름", data.getString(TimetableSemesterActivity.SEMESTER))
            assertEquals(82, data.getInt(TimetableSemesterActivity.TIMETABLE_FRAME_ID))
            assertEquals("Studio", data.getString(TimetableSemesterActivity.TIMETABLE_FRAME_NAME))
        }
    }

    @Test
    fun `수정한_이름을_저장하면_학기_화면에_그_등록_식별자의_새_이름이_보인다`() = rename(accepted = true)

    @Test
    fun `이름_저장을_거절하면_학기_화면에_기존_이름이_남는다`() = rename(accepted = false)

    @Test
    fun `기본_설정을_받아들이면_변경한_행으로_기본_표시가_이동한다`() = promote(accepted = true)

    @Test
    fun `기본_설정을_거절하면_원래_행의_기본_표시가_남는다`() = promote(accepted = false)

    @Test
    fun `시간표_삭제를_확인하고_서버가_받아들이면_그_행만_사라진다`() = deleteFrame(accepted = true)

    @Test
    fun `시간표_삭제를_거절하면_선택한_행이_학기_화면에_그대로_남는다`() = deleteFrame(accepted = false)

    private fun rename(accepted: Boolean) {
        reject = !accepted
        withSemester { vm ->
            settings("Studio")
            compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString("Atelier")) }
            dialogButton("저장").performClick()
            captureOutcome { edits.isNotEmpty() }
            val expected = if (accepted) "Atelier" else "Studio"
            compose.onNodeWithText(expected).assertIsDisplayed()
            compose.onNodeWithText(if (accepted) "Studio" else "Atelier").assertDoesNotExist()
            compose.runOnIdle {
                assertEquals(listOf(Triple(29, "Atelier", false)), edits)
                assertEquals(expected, vm.screenState.value.userTimetableFrames.getValue(spring).single { it.id == 29 }.timetableName)
            }
        }
    }

    private fun promote(accepted: Boolean) {
        reject = !accepted
        withSemester { vm ->
            assertEquals(true, bookmarked("Optics"))
            assertEquals(false, bookmarked("Studio"))
            settings("Studio")
            compose.onNodeWithText("기본 시간표로 설정하기").performClick()
            compose.onNodeWithText("저장").performClick()
            captureOutcome { edits.isNotEmpty() }
            assertEquals(accepted, bookmarked("Studio"))
            assertEquals(!accepted, bookmarked("Optics"))
            compose.runOnIdle {
                assertEquals(listOf(Triple(29, "Studio", true)), edits)
                assertEquals(if (accepted) 29 else 17, vm.screenState.value.userTimetableFrames.getValue(spring).single { it.isMain }.id)
            }
        }
    }

    private fun deleteFrame(accepted: Boolean) {
        reject = !accepted
        withSemester { vm ->
            settings("Studio")
            compose.onNodeWithText("삭제").performClick()
            compose.onNodeWithText("삭제하기").performClick()
            captureOutcome { deleted.isNotEmpty() }
            val studioRow = compose.onNodeWithText("Studio")
            if (accepted) studioRow.assertDoesNotExist() else studioRow.assertIsDisplayed()
            compose.onNodeWithText("Optics").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(listOf(29), deleted)
                val rows = vm.screenState.value.userTimetableFrames.getValue(spring)
                assertEquals(if (accepted) setOf(17) else setOf(17, 29), rows.map { it.id }.toSet())
            }
        }
    }

    private fun dialogButton(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun openSpringYear() {
        compose.openToolbarEditor("시간표 목록")
        dialogButton("2024").performClick()
        dialogButton("다음").performClick()
    }

    private fun toggleSpring() {
        openSpringYear()
        dialogButton("1학기").performClick()
    }

    private fun requestSpringRemoval() {
        toggleSpring()
        dialogButton("적용하기").performClick()
        dialogButton("삭제하기").assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<String>(), deletedTerms) }
    }

    private fun instruction() = compose.onNodeWithText("시간표를 추가해보세요", substring = true)

    private fun captureOutcome(replied: () -> Boolean) {
        compose.waitUntil { replied() }
        compose.waitForIdle()
        if (compose.onAllNodesWithText("저장").fetchSemanticsNodes().isNotEmpty()) {
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.onNodeWithText("저장").assertDoesNotExist()
        }
    }

    private fun settings(name: String) {
        val index = gearIndex(name)
        compose.onAllNodesWithContentDescription("설정", useUnmergedTree = true)[index].performClick()
    }

    private fun gearIndex(name: String): Int {
        val y = compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.y
        return compose.onAllNodesWithContentDescription("설정", useUnmergedTree = true).fetchSemanticsNodes().indexOfFirst { y in it.boundsInRoot.top..it.boundsInRoot.bottom }.also { require(it >= 0) }
    }

    private fun bookmarked(name: String): Boolean {
        val title = compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val gear = compose.onAllNodesWithContentDescription("설정", useUnmergedTree = true)[gearIndex(name)].fetchSemanticsNode().boundsInRoot
        return compose.onAllNodes(hasClickAction(), useUnmergedTree = true).fetchSemanticsNodes().any {
            val box = it.boundsInRoot
            box.left >= title.right && box.center.x < gear.left && title.center.y in box.top..box.bottom
        }
    }

    private fun withSemester(test: (SemesterViewModel) -> Unit) {
        withActivityVM<TimetableSemesterActivity, SemesterViewModel>(::newVM) { _, vm -> test(vm) }
    }

    private fun newVM(): SemesterViewModel = newVM(listOf(Semester(2024, Season.Spring)))

    private fun newVM(years: List<Semester>, memberTerms: Map<String, Semester> = mapOf("20241" to Semester(2024, Season.Spring))): SemesterViewModel {
        val lookup = mockk<TimetableRepository>()
        val users = mockk<UserRepository>()
        val student = mockk<User.Student>(relaxed = true)
        every { users.getUserInfoFlow() } returns flowOf(if (guest) User.Anonymous else student)
        every { lookup.getSemesters() } returns flowOf(years)
        every { lookup.getAllFrames() } answers { flowOf(groups.toMap()) }
        every { lookup.getTimetableFrames(any()) } answers { flowOf(groups[firstArg<String>()].orEmpty()) }
        every { lookup.getUserSemesters() } answers { flowOf(groups.keys.mapNotNull(memberTerms::get)) }
        val repo = object : TimetableRepository by lookup {
            override suspend fun getTimetableLectures(timetableFrameId: Int): Result<TimetableLectures> = Result.success(contents(timetableFrameId))

            override suspend fun postRollbackFrame(frameId: Int): Result<TimetableLectures> {
                restored.add(frameId)
                return Result.failure(IllegalStateException("Unexpected timetable rollback"))
            }

            override suspend fun postTimetableFrame(frame: TimetableFrameCreateQuery): Result<TimetableFrame> {
                created.add(frame.semester)
                val first = nextFrames.removeFirstOrNull() ?: TimetableFrame(103, "시간표1", true)
                groups[frame.semester] = groups[frame.semester].orEmpty() + first
                return Result.success(first)
            }

            override suspend fun deleteAllTimetableFrame(semester: String): Result<Unit> {
                deletedTerms.add(semester)
                groups.remove(semester)
                return Result.success(Unit)
            }

            override suspend fun putTimetableFrame(id: Int, frame: TimetableFrameQuery): Result<TimetableFrame> {
                edits.add(Triple(id, frame.timetableName, frame.isMain))
                if (reject) return Result.failure(IllegalStateException("Rejected"))
                val updated = TimetableFrame(id, frame.timetableName, frame.isMain)
                groups["20241"] = groups.getValue("20241").map {
                    when {
                        it.id == id -> updated
                        updated.isMain -> it.copy(isMain = false)
                        else -> it
                    }
                }
                return Result.success(updated)
            }

            override suspend fun deleteTimetableFrame(frameId: Int): Result<Unit> {
                deleted.add(frameId)
                if (reject) return Result.failure(IllegalStateException("Rejected"))
                groups["20241"] = groups.getValue("20241").filterNot { it.id == frameId }
                return Result.success(Unit)
            }
        }
        return SemesterViewModel(GetUserSemestersUseCase(repo), GetSemestersUseCase(repo), GetTimetableFramesUseCase(repo), DeleteSemesterUseCase(repo), AddSemesterUseCase(repo), AddTimetableFrameUseCase(repo), UpdateTimetableFrameUseCase(repo), DeleteTimetableFrameUseCase(repo), RollbackFrameUseCase(repo), GetAllFramesUseCase(repo), GetUserStatusUseCase(users), GetTimetableLecturesUseCase(repo))
    }

    private fun contents(frameId: Int): TimetableLectures {
        val lesson = Lecture(id = 41, name = "Optics lab", professor = "Jin", place = "West hall", department = "Physics", classTime = listOf(0, 1, 2))
        val rows = if (frameId in populatedIds) listOf(lesson.toTimetableLecture().copy(id = 501)) else emptyList()
        return TimetableLectures(timetableFrameId = frameId, timetable = rows, grades = 0, totalGrades = 0)
    }
}

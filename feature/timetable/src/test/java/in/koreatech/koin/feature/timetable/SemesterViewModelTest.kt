package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.domain.usecase.timetable.AddSemesterUseCase
import `in`.koreatech.koin.domain.usecase.timetable.AddTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteSemesterUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetAllFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetSemestersUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetUserSemestersUseCase
import `in`.koreatech.koin.domain.usecase.timetable.UpdateTimetableFrameUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserStatusUseCase
import `in`.koreatech.koin.feature.timetable.model.SemesterModel
import `in`.koreatech.koin.feature.timetable.model.SemesterType
import `in`.koreatech.koin.feature.timetable.viewmodel.ScreenStateUIMode
import `in`.koreatech.koin.feature.timetable.viewmodel.SemesterViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SemesterViewModelTest {
    @get:Rule
    val main = MainCoroutineRule()

    private val spring = SemesterModel(2024, SemesterType.Spring)
    private val summer = SemesterModel(2024, SemesterType.Summer)
    private val winter = SemesterModel(2024, SemesterType.Winter)
    private val studio = TimetableFrame(29, "Studio", false)
    private val botany = TimetableFrame(82, "Botany", true)
    private val optics = TimetableFrame(17, "Optics", false)
    private val added = TimetableFrame(103, "New term", false)
    private val groups = mapOf("20241" to listOf(studio, optics), "2024-여름" to listOf(botany))
    private val namesake = TimetableFrame(82, "Studio", true)
    private val mainStudio = studio.copy(isMain = true)
    private val mainOptics = optics.copy(isMain = true)
    private val userSemesters = mockk<GetUserSemestersUseCase>()
    private val semesters = mockk<GetSemestersUseCase>()
    private val frames = mockk<GetTimetableFramesUseCase>()
    private val deleteSemester = mockk<DeleteSemesterUseCase>()
    private val addSemester = mockk<AddSemesterUseCase>()
    private val addFrame = mockk<AddTimetableFrameUseCase>()
    private val updateFrame = mockk<UpdateTimetableFrameUseCase>()
    private val deleteFrame = mockk<DeleteTimetableFrameUseCase>()
    private val allFrames = mockk<GetAllFramesUseCase>()
    private val status = mockk<GetUserStatusUseCase>()

    @Test
    fun `등록된_시간표가_없으면_빈_상태가_된다`() = runTest(main.dispatcher) {
        assertEquals(ScreenStateUIMode.EMPTY, open(emptyMap()).screenState.value.mode)
    }

    @Test
    fun `등록된_시간표가_있으면_학기_목록을_보여준다`() = runTest(main.dispatcher) {
        assertEquals(ScreenStateUIMode.BASIC, open().screenState.value.mode)
    }

    @Test
    fun `연도와_계절을_함께_고려해_최신_학기부터_보여준다`() = runTest(main.dispatcher) {
        val keys = listOf("2024-여름", "20251", "2024-겨울", "20241", "20242")
        val state = open(keys.associateWith { listOf(studio) }).screenState.value
        assertEquals(listOf("20251", "2024-겨울", "20242", "2024-여름", "20241"), state.userTimetableFrames.keys.map { it.toSemester() })
    }

    @Test
    fun `학기별_시간표는_등록된_식별자와_이름을_그대로_보여준다`() = runTest(main.dispatcher) {
        val actual = open().screenState.value.userTimetableFrames.mapValues { (_, rows) -> rows.associate { it.id to it.timetableName } }
        assertEquals(mapOf(spring to mapOf(29 to "Studio", 17 to "Optics"), summer to mapOf(82 to "Botany")), actual)
    }

    @Test
    fun `시간표_추가는_선택한_학기로_요청한다`() = runTest(main.dispatcher) {
        open().onClickAddTimetable(summer)
        advanceUntilIdle()
        coVerify(exactly = 1) { addFrame("2024-여름") }
    }

    @Test
    fun `추가에_성공한_시간표는_선택한_학기에_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.onClickAddTimetable(summer)
        advanceUntilIdle()
        val groupsById = vm.screenState.value.userTimetableFrames.mapValues { (_, rows) -> rows.associate { it.id to it.timetableName } }
        assertEquals(mapOf(summer to mapOf(82 to "Botany", 103 to "New term"), spring to mapOf(29 to "Studio", 17 to "Optics")), groupsById)
    }

    @Test
    fun `새로_선택한_학기를_적용하면_첫_시간표를_요청한다`() = runTest(main.dispatcher) {
        val vm = open(mapOf("20241" to listOf(studio), "2024-겨울" to listOf(optics)))
        applySelection(vm, listOf(spring, summer, winter))
        coVerify(exactly = 1) { addSemester("2024-여름") }
        val visible = vm.screenState.value.userTimetableFrames
        assertEquals(listOf(103 to "New term"), visible.getValue(summer).map { it.id to it.timetableName })
        assertEquals(listOf(winter, summer, spring), visible.keys.toList())
    }

    @Test
    fun `선택했던_학기를_제외하고_확인하면_그_학기만_삭제한다`() = runTest(main.dispatcher) {
        val vm = open()
        applySelection(vm, listOf(summer))
        val deletions = mutableListOf<String>()
        coVerify { deleteSemester(capture(deletions)) }
        assertEquals(listOf("20241"), deletions)
        assertEquals(mapOf(summer to listOf(82)), vm.screenState.value.userTimetableFrames.mapValues { (_, rows) -> rows.map { it.id } })
    }

    @Test
    fun `두_학기를_추가하면_서로_다른_첫_시간표가_기존_학기와_함께_남는다`() = runTest(main.dispatcher) {
        val vm = open()
        val fall = SemesterModel(2024, SemesterType.Fall)
        coEvery { addSemester("20242") } returns Result.success(TimetableFrame(211, "Fall studio", true))
        coEvery { addSemester("2024-겨울") } returns Result.success(TimetableFrame(307, "Winter studio", true))
        applySelection(vm, listOf(spring, summer, fall, winter))
        val ids = vm.screenState.value.userTimetableFrames.mapValues { (_, frames) -> frames.map { it.id }.toSet() }
        assertEquals(mapOf(spring to setOf(17, 29), summer to setOf(82), fall to setOf(211), winter to setOf(307)), ids)
    }

    @Test
    fun `두_학기의_삭제를_확인하면_계속_선택한_학기만_남는다`() = runTest(main.dispatcher) {
        val stored = (groups + ("2024-겨울" to listOf(added))).toMutableMap()
        val vm = open(stored.toMap())
        recordSemesterDeletes(stored)
        applySelection(vm, listOf(spring))
        assertEquals(mapOf(spring to setOf(17, 29)), vm.screenState.value.userTimetableFrames.mapValues { (_, frames) -> frames.map { it.id }.toSet() })
        assertEquals(mapOf("20241" to groups.getValue("20241")), stored)
    }

    @Test
    fun `마지막_학기까지_삭제하면_남아_있는_학기별_시간표가_없다`() = runTest(main.dispatcher) {
        val stored = groups.toMutableMap()
        val vm = open(stored.toMap())
        recordSemesterDeletes(stored)
        applySelection(vm, emptyList())
        assertEquals(emptyMap<SemesterModel, List<TimetableFrame>>(), vm.screenState.value.userTimetableFrames)
        assertEquals(emptyMap<String, List<TimetableFrame>>(), stored)
    }

    private fun recordSemesterDeletes(stored: MutableMap<String, List<TimetableFrame>>) {
        coEvery { deleteSemester(any()) } answers {
            stored.remove(firstArg<String>())
            Result.success(Unit)
        }
    }

    @Test
    fun `학기_선택을_바꾸기만_하면_등록하거나_삭제하지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateSelectedSemesters(listOf(summer, winter))
        advanceUntilIdle()
        coVerify(exactly = 0) { addSemester(any()) }
        coVerify(exactly = 0) { deleteSemester(any()) }
    }

    @Test
    fun `선택을_유지한_학기는_다시_추가하지_않는다`() = runTest(main.dispatcher) {
        applySelection(open(), listOf(spring, summer))
        coVerify(exactly = 0) { addSemester(any()) }
    }

    @Test
    fun `선택을_유지한_학기는_삭제하지_않는다`() = runTest(main.dispatcher) {
        applySelection(open(), listOf(spring, summer))
        coVerify(exactly = 0) { deleteSemester(any()) }
    }

    @Test
    fun `편집한_시간표의_식별자와_변경한_이름과_기본_여부로_저장한다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.onClickEditTimetable(spring, studio)
        vm.editTimetableFrame(TimetableFrame(29, "Workshop", true))
        advanceUntilIdle()
        coVerify(exactly = 1) { updateFrame(29, "Workshop", true) }
    }

    @Test
    fun `일반_시간표의_이름을_바꾸면_새_이름으로_남고_다른_학기의_동명_시간표는_그대로다`() = runTest(main.dispatcher) {
        val renamed = TimetableFrame(29, "Atelier", false)
        val vm = saveAndRefresh(studio, mainOptics, renamed, mainOptics)
        assertFrameGroups(vm, renamed, mainOptics)
    }

    @Test
    fun `기본_시간표의_이름을_바꿔도_새_목록에서_기본_설정이_유지된다`() = runTest(main.dispatcher) {
        val renamed = TimetableFrame(29, "Workshop", true)
        val vm = saveAndRefresh(mainStudio, optics, renamed, optics)
        assertFrameGroups(vm, renamed, optics)
    }

    @Test
    fun `기본_시간표를_바꾸면_같은_학기의_기존_기본만_해제된다`() = runTest(main.dispatcher) {
        val vm = saveAndRefresh(studio, mainOptics, mainStudio, optics)
        assertFrameGroups(vm, mainStudio, optics)
    }

    @Test
    fun `이름과_기본_설정을_함께_저장하면_해당_식별자의_시간표에_둘_다_반영된다`() = runTest(main.dispatcher) {
        val changed = TimetableFrame(29, "Workshop", true)
        val vm = saveAndRefresh(studio, mainOptics, changed, optics)
        assertFrameGroups(vm, changed, optics)
    }

    @Test
    fun `열려_있는_시간표의_이름을_바꾸면_현재_제목도_갱신된다`() = runTest(main.dispatcher) {
        val vm = saveAndRefresh(studio, mainOptics, TimetableFrame(29, "Atelier", false), mainOptics)
        assertEquals("Atelier", vm.currentTimetableName.value)
    }

    @Test
    fun `다른_동명_시간표의_이름을_바꿔도_현재_제목은_유지된다`() = runTest(main.dispatcher) {
        val changed = studio.copy(timetableName = "Atelier")
        val vm = saveAndRefresh(studio, mainOptics, changed, mainOptics, active = namesake)
        assertFrameGroups(vm, changed, mainOptics)
        assertEquals("Studio", vm.currentTimetableName.value)
    }

    @Test
    fun `삭제를_확인하면_선택한_시간표의_식별자로_요청한다`() = runTest(main.dispatcher) {
        val sameName = botany.copy(timetableName = "Studio")
        val vm = open(groups + ("2024-여름" to listOf(sameName)))
        vm.onClickEditTimetable(summer, sameName)
        vm.deleteTimetableFrame()
        advanceUntilIdle()
        coVerify(exactly = 1) { deleteFrame(82) }
    }

    @Test
    fun `삭제한_시간표는_해당_학기의_새_목록에서_사라진다`() = runTest(main.dispatcher) {
        val stored = (groups + ("2024-여름" to listOf(namesake))).mapValues { (_, rows) -> rows.toMutableList() }
        val vm = open(stored.mapValues { (_, rows) -> rows.toList() })
        coEvery { deleteFrame(any()) } answers {
            val id = firstArg<Int>()
            stored.values.forEach { rows -> rows.removeAll { it.id == id } }
            Result.success(Unit)
        }
        coEvery { frames(any()) } answers { flowOf(stored.getValue(firstArg<String>()).toList()) }
        vm.onClickEditTimetable(spring, studio)
        vm.deleteTimetableFrame()
        advanceUntilIdle()
        assertFrameGroups(vm, optics)
    }

    @Test
    fun `빈_목록에_첫_학기를_적용하면_응답의_첫_시간표가_보인다`() = runTest(main.dispatcher) {
        val vm = open(emptyMap())
        applySelection(vm, listOf(summer))
        coVerify(exactly = 1) { addSemester("2024-여름") }
        assertEquals(mapOf(summer to listOf(TimetableFrame(103, "New term", false))), vm.screenState.value.userTimetableFrames)
    }

    @Test
    fun `유일한_학기의_삭제를_확인하면_학기별_시간표가_비워진다`() = runTest(main.dispatcher) {
        val vm = open(mapOf("20241" to listOf(studio)))
        applySelection(vm, emptyList())
        coVerify(exactly = 1) { deleteSemester("20241") }
        assertEquals(emptyMap<SemesterModel, List<TimetableFrame>>(), vm.screenState.value.userTimetableFrames)
    }

    @Test
    fun `동명_시간표의_삭제를_취소하고_다른_시간표의_삭제를_확인하면_처음_시간표는_남는다`() = runTest(main.dispatcher) {
        val other = TimetableFrame(17, "Studio", true)
        val vm = open(mapOf("20241" to listOf(studio, other), "2024-여름" to listOf(namesake)))
        vm.onClickEditTimetable(spring, studio)
        vm.updateEditTimetableDialogVisible(false)
        advanceUntilIdle()
        coVerify(exactly = 0) { deleteFrame(any()) }
        var removed = false
        coEvery { deleteFrame(17) } answers {
            removed = true
            Result.success(Unit)
        }
        coEvery { frames("20241") } answers { flowOf(if (removed) listOf(studio) else listOf(studio, other)) }
        vm.onClickEditTimetable(spring, other)
        vm.deleteTimetableFrame()
        advanceUntilIdle()
        coVerify(exactly = 1) { deleteFrame(17) }
        assertFrameGroups(vm, studio)
    }

    @Test
    fun `시간표_추가가_거절되면_새_시간표가_목록에_생기지_않는다`() = runTest(main.dispatcher) {
        val vm = open(editGroups)
        coEvery { addFrame("20241") } returns Result.failure(IllegalStateException("Rejected"))
        vm.onClickAddTimetable(spring)
        advanceUntilIdle()
        coVerify(exactly = 1) { addFrame("20241") }
        assertFrameGroups(vm, studio, mainOptics)
    }

    @Test
    fun `현재_시간표_이름_저장이_거절되면_기존_목록과_제목을_유지한다`() = runTest(main.dispatcher) { rejectEdit("Atelier", false) }

    @Test
    fun `기본_시간표_변경이_거절되면_기존_기본_시간표를_유지한다`() = runTest(main.dispatcher) { rejectEdit("Studio", true) }

    @Test
    fun `시간표_삭제가_거절되면_해당_시간표가_목록에_남는다`() = runTest(main.dispatcher) {
        val vm = open(editGroups)
        coEvery { deleteFrame(29) } returns Result.failure(IllegalStateException("Rejected"))
        vm.onClickEditTimetable(spring, studio)
        vm.deleteTimetableFrame()
        advanceUntilIdle()
        coVerify(exactly = 1) { deleteFrame(29) }
        assertFrameGroups(vm, studio, mainOptics)
    }

    @Test
    fun `새_학기_추가가_거절되면_그_학기는_목록에_생기지_않는다`() = runTest(main.dispatcher) {
        val vm = open(editGroups)
        coEvery { addSemester("2024-겨울") } returns Result.failure(IllegalStateException("Rejected"))
        applySelection(vm, listOf(spring, summer, winter))
        coVerify(exactly = 1) { addSemester("2024-겨울") }
        assertFrameGroups(vm, studio, mainOptics)
    }

    @Test
    fun `학기_삭제가_거절되면_그_학기의_시간표가_남는다`() = runTest(main.dispatcher) {
        val vm = open(editGroups)
        coEvery { deleteSemester("20241") } returns Result.failure(IllegalStateException("Rejected"))
        applySelection(vm, listOf(summer))
        coVerify(exactly = 1) { deleteSemester("20241") }
        assertFrameGroups(vm, studio, mainOptics)
    }

    private val editGroups = mapOf("20241" to listOf(studio, mainOptics), "2024-여름" to listOf(namesake))

    private fun TestScope.rejectEdit(name: String, primary: Boolean) {
        val vm = open(editGroups)
        vm.updateIntentData(false, 29, "20241", "Studio")
        advanceUntilIdle()
        coEvery { updateFrame(29, name, primary) } returns Result.failure(IllegalStateException("Rejected"))
        vm.onClickEditTimetable(spring, studio)
        vm.editTimetableFrame(TimetableFrame(29, name, primary))
        advanceUntilIdle()
        coVerify(exactly = 1) { updateFrame(29, name, primary) }
        assertFrameGroups(vm, studio, mainOptics)
        assertEquals("Studio", vm.currentTimetableName.value)
    }

    private fun TestScope.saveAndRefresh(
        original: TimetableFrame,
        previousPeer: TimetableFrame,
        changed: TimetableFrame,
        returnedPeer: TimetableFrame,
        active: TimetableFrame = original
    ): SemesterViewModel {
        val vm = open(mapOf("20241" to listOf(original, previousPeer), "2024-여름" to listOf(namesake)))
        vm.updateIntentData(false, active.id, if (active.id == namesake.id) "2024-여름" else "20241", active.timetableName)
        advanceUntilIdle()
        var accepted = false
        coEvery { updateFrame(changed.id, changed.timetableName, changed.isMain) } answers {
            accepted = true
            Result.success(changed)
        }
        coEvery { frames("20241") } answers { flowOf(if (accepted) listOf(returnedPeer, changed) else listOf(original, previousPeer)) }
        vm.onClickEditTimetable(spring, original)
        vm.editTimetableFrame(changed)
        advanceUntilIdle()
        return vm
    }

    private fun assertFrameGroups(vm: SemesterViewModel, vararg springFrames: TimetableFrame) {
        val actual = vm.screenState.value.userTimetableFrames.mapValues { (_, frames) -> frames.toSet() }
        assertEquals(mapOf(spring to springFrames.toSet(), summer to setOf(namesake)), actual)
    }

    private fun TestScope.applySelection(vm: SemesterViewModel, selected: List<SemesterModel>) {
        vm.updateSelectedSemesters(selected)
        vm.updateUserSemesters()
        advanceUntilIdle()
    }

    @Test
    fun `비회원은_공개_학기를_보되_회원의_시간표를_볼_수_없다`() = runTest(main.dispatcher) {
        val publicTerms = listOf("20251", "20242", "20241")
        val state = open(mapOf("20231" to listOf(studio)), anonymous = true, guestTerms = publicTerms).screenState.value
        assertEquals(true, state.isAnonymous)
        assertEquals(publicTerms.toSet(), state.userTimetableFrames.keys.map { it.toSemester() }.toSet())
        assertEquals(true, state.userTimetableFrames.values.flatten().none { it.timetableName == "Studio" })
    }

    @Test
    fun `회원은_비회원용_학기가_아닌_회원에게_등록된_학기와_시간표를_본다`() = runTest(main.dispatcher) {
        val state = open(guestTerms = listOf("20251", "2024-겨울")).screenState.value
        assertEquals(false, state.isAnonymous)
        assertEquals(mapOf(spring to setOf(17, 29), summer to setOf(82)), state.userTimetableFrames.mapValues { it.value.map { frame -> frame.id }.toSet() })
    }

    @Test
    fun `어느_학기의_유일한_시간표를_삭제해도_다른_학기의_동명_시간표는_남는다`() = runTest(main.dispatcher) {
        val vm = open(mapOf("20241" to listOf(studio), "2024-여름" to listOf(namesake)))
        var deleted = false
        coEvery { deleteFrame(29) } answers {
            deleted = true
            Result.success(Unit)
        }
        coEvery { frames("20241") } answers { flowOf(if (deleted) emptyList() else listOf(studio)) }
        vm.onClickEditTimetable(spring, studio)
        vm.deleteTimetableFrame()
        advanceUntilIdle()
        coVerify(exactly = 1) { deleteFrame(29) }
        val result = vm.screenState.value.userTimetableFrames
        assertEquals(listOf(namesake.id to namesake.timetableName), result.getValue(summer).map { it.id to it.timetableName })
        assertEquals(emptyList<Int>(), result[spring].orEmpty().map { it.id })
    }

    private fun TestScope.open(
        initial: Map<String, List<TimetableFrame>> = groups,
        anonymous: Boolean = false,
        guestTerms: List<String> = emptyList()
    ): SemesterViewModel {
        every { userSemesters(false) } returns flowOf(initial.keys.toList())
        every { userSemesters(true) } returns flowOf(guestTerms)
        every { semesters() } returns flowOf(listOf("20251", "2024-겨울", "20242", "2024-여름", "20241"))
        every { status() } returns flowOf(mockk { every { isAnonymous } returns anonymous })
        coEvery { allFrames() } returns flowOf(initial)
        coEvery { frames(any()) } answers { flowOf(initial[firstArg<String>()].orEmpty()) }
        coEvery { addFrame("20241") } returns Result.success(TimetableFrame(104, "Spring workshop", false))
        coEvery { addFrame("2024-여름") } returns Result.success(added)
        coEvery { addSemester(any()) } returns Result.success(added)
        coEvery { deleteSemester(any()) } returns Result.success(Unit)
        coEvery { deleteFrame(any()) } returns Result.success(Unit)
        coEvery { updateFrame(any(), any(), any()) } returns Result.success(TimetableFrame(29, "Workshop", true))
        val vm = SemesterViewModel(userSemesters, semesters, frames, deleteSemester, addSemester, addFrame, updateFrame, deleteFrame, mockk(), allFrames, status)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.screenState.collect() }
        advanceUntilIdle()
        return vm
    }
}

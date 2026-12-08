package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectureClassInfo
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableViewModelLectureRegistrationTest : LectureScheduleFixture() {
    private val replacement = course(81, "Nature drawing", "Arts", listOf(1, 102))
    private val replaced = replacement.toTimetableLecture().copy(id = 504)

    @Test
    fun `겹치지_않는_강의는_선택한_시간표_식별자로_추가한다`() = runTest(main.dispatcher) {
        val vm = open(initial = schedule(registeredEcology.copy(id = 605)))
        vm.getRefreshData(19, "20242", "Second")
        settle()
        coEvery { add(any(), any()) } returns Result.success(schedule(registeredPottery, registeredEcology, frameId = 19))
        vm.updateTimetableLectures(ecology)
        settle()
        assertAddedTo(19, 73)
        assertPublished(vm, 502 to 59, 503 to 73)
    }

    @Test
    fun `강의_추가에_성공하면_응답에_담긴_등록_강의를_보여준다`() = runTest(main.dispatcher) {
        val vm = open()
        recordCourseWrites(vm, firstNewId = 502)
        vm.updateTimetableLectures(pottery)
        settle()
        assertPublished(vm, 501 to 41, 502 to 59)
    }

    @Test
    fun `시간이_겹치는_강의는_대체_확인을_요청한다`() = runTest(main.dispatcher) {
        assertTrue(requestReplacement().dialogState.value.isLectureDuplicationVisible)
    }

    @Test
    fun `대체를_확인하기_전에는_겹치는_강의를_추가하지_않는다`() = runTest(main.dispatcher) {
        requestReplacement()
        coVerify(exactly = 0) { add(any(), any()) }
        coVerify(exactly = 0) { repository.deleteTimetableLectures(any()) }
    }

    @Test
    fun `대체를_취소하면_기존_강의가_시간표에_남는다`() = runTest(main.dispatcher) {
        val vm = requestReplacement()
        vm.updateIsLectureDuplicationDialogVisible(false)
        settle()
        coVerify(exactly = 0) { add(any(), any()) }
        coVerify(exactly = 0) { repository.deleteTimetableLectures(any()) }
        assertPublished(vm, 501 to 41, 502 to 59, 503 to 73)
    }

    @Test
    fun `대체를_확인하면_겹치는_등록_강의만_삭제한다`() = runTest(main.dispatcher) {
        confirmReplacement()
        val deleted = slot<List<Int>>()
        coVerify(exactly = 1) { repository.deleteTimetableLectures(capture(deleted)) }
        assertEquals(listOf(501, 502), deleted.captured.sorted())
    }

    @Test
    fun `대체를_확인하면_선택한_새_강의를_추가한다`() = runTest(main.dispatcher) {
        confirmReplacement()
        assertAddedTo(67, 81)
    }

    @Test
    fun `강의를_대체해도_시간이_겹치지_않는_강의는_남는다`() = runTest(main.dispatcher) {
        val vm = requestReplacement()
        recordCourseWrites(vm, firstNewId = 504)
        vm.updateDuplicationTimetableLecture()
        settle()
        assertPublished(vm, 503 to 73, 504 to 81, additionalBlocks = listOf(504 to 81))
    }

    @Test
    fun `강의_목록에서_빼면_시간표와_개설_강의의_식별자로_삭제한다`() = runTest(main.dispatcher) {
        val vm = open(initial = schedule(registeredPottery.copy(id = 602)))
        vm.getRefreshData(19, "20242", "Second")
        settle()
        coEvery { removeFromFrame(19, 59) } returns Result.success(Unit)
        coEvery { repository.getTimetableLectures(19) } returns Result.success(schedule(frameId = 19))
        vm.removeTimetableLectures(pottery)
        settle()
        assertPublished(vm)
        coVerify(exactly = 1) { removeFromFrame(19, 59) }
        vm.getRefreshData(67, "20242", "First")
        settle()
        assertPublished(vm, 602 to 59)
    }

    @Test
    fun `상세에서_삭제하면_개설_강의가_아닌_등록_항목의_식별자를_사용한다`() = runTest(main.dispatcher) {
        deleteFromDetail()
        coVerify(exactly = 1) { removeById(501) }
    }

    @Test
    fun `상세에서_삭제한_강의는_갱신한_시간표에서_사라진다`() = runTest(main.dispatcher) {
        assertPublished(deleteFromDetail(), 502 to 59)
    }

    @Test
    fun `상세에서_마지막_강의를_삭제하면_시간표에_블록이_남지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateDetailLectures(vm.state.value.timetableEvents.single())
        settle()
        recordCourseWrites(vm)
        vm.removeTimetableLectureById(requireNotNull(vm.state.value.detailLecture).id)
        settle()
        assertPublished(vm)
    }

    @Test
    fun `추가가_거절되면_요청한_강의는_시간표에_나타나지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.getRefreshData(19, "20242", "Second")
        settle()
        coEvery { add(19, any()) } returns Result.failure(IllegalStateException("Rejected"))
        vm.updateTimetableLectures(botany)
        settle()
        assertAddedTo(19, 41)
        assertPublished(vm, 502 to 59)
    }

    @Test
    fun `삭제가_거절되면_기존_강의는_시간표에_남는다`() = runTest(main.dispatcher) {
        val vm = openNamesakes()
        coEvery { removeFromFrame(any(), any()) } returns Result.failure(IllegalStateException("Rejected"))
        vm.removeTimetableLectures(splitCourse)
        settle()
        coVerify(exactly = 1) { removeFromFrame(67, 41) }
        assertPublished(vm, 501 to 41, 502 to 59, additionalBlocks = listOf(501 to 41))
    }

    @Test
    fun `목록에서_성공적으로_삭제하면_남은_등록_강의만_보인다`() = runTest(main.dispatcher) {
        val vm = openNamesakes()
        recordCourseWrites(vm)
        vm.removeTimetableLectures(splitCourse)
        settle()
        assertPublished(vm, 502 to 59)
    }

    @Test
    fun `상세에서_삭제가_거절되면_등록_강의가_그대로_보인다`() = runTest(main.dispatcher) {
        val vm = openNamesakes()
        coEvery { removeById(501) } returns Result.failure(IllegalStateException("Rejected"))
        vm.updateDetailLectures(vm.state.value.timetableEvents.last { it.id == 501 })
        settle()
        vm.removeTimetableLectureById(requireNotNull(vm.state.value.detailLecture).id)
        settle()
        coVerify(exactly = 1) { removeById(501) }
        assertPublished(vm, 501 to 41, 502 to 59, additionalBlocks = listOf(501 to 41))
    }

    @Test
    fun `겹친_강의의_삭제가_성공한_뒤에만_대체_강의를_등록한다`() = runTest(main.dispatcher) {
        val vm = requestReplacement()
        val deletion = CompletableDeferred<Result<Unit>>()
        coEvery { repository.deleteTimetableLectures(any()) } coAnswers { deletion.await() }
        vm.updateDuplicationTimetableLecture()
        settle()
        try {
            coVerify(exactly = 1) { repository.deleteTimetableLectures(any()) }
            coVerify(exactly = 0) { add(any(), any()) }
        } finally {
            deletion.complete(Result.success(Unit))
        }
        settle()
        assertAddedTo(67, 81)
    }

    @Test
    fun `일반_추가_응답을_기다리는_강의는_목록과_격자에_등록되지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        checkPending(vm, pottery, schedule(registeredBotany, registeredPottery)) { vm.updateTimetableLectures(pottery) }
    }

    @Test
    fun `대체_추가_응답을_기다리는_강의는_목록과_격자에_등록되지_않는다`() = runTest(main.dispatcher) {
        val vm = requestReplacement()
        checkPending(vm, replacement, schedule(registeredEcology, replaced)) { vm.updateDuplicationTimetableLecture() }
        coVerify(exactly = 1) { repository.deleteTimetableLectures(match { it.sorted() == listOf(501, 502) }) }
    }

    @Test
    fun `충돌_항목_삭제_성공_뒤_대체_추가가_거절되면_새_강의는_등록되지_않는다`() = runTest(main.dispatcher) {
        val vm = requestReplacement()
        var deleted = false
        coEvery { repository.deleteTimetableLectures(match { it.sorted() == listOf(501, 502) }) } answers {
            deleted = true
            Result.success(Unit)
        }
        coEvery { add(67, match { rows -> rows.map { it.id } == listOf(81) }) } answers {
            assertTrue("겹친 등록 항목을 먼저 삭제해야 한다", deleted)
            Result.failure(IllegalStateException("Rejected"))
        }
        vm.updateDuplicationTimetableLecture()
        settle()
        assertTrue(deleted)
        assertAddedTo(67, 81)
        assertCatalogAbsent(vm, 81)
    }

    @Test
    fun `다른_시간표에서_강의를_대체하면_그_시간표의_등록_항목만_바뀐다`() = runTest(main.dispatcher) {
        val vm = open(initial = schedule(replaced.copy(id = 681)), catalog = listOf(replacement, botany, pottery, ecology))
        val target = schedule(registeredBotany.copy(id = 701), registeredPottery.copy(id = 702), registeredEcology.copy(id = 703), frameId = 19)
        coEvery { repository.getTimetableLectures(19) } returns Result.success(target)
        vm.getRefreshData(19, "20242", "Second")
        settle()
        coEvery { repository.deleteTimetableLectures(any()) } returns Result.success(Unit)
        coEvery { add(19, any()) } returns Result.success(schedule(registeredEcology.copy(id = 703), replaced.copy(id = 781), frameId = 19))
        vm.updateTimetableLectures(replacement)
        settle()
        vm.updateDuplicationTimetableLecture()
        settle()
        coVerify(exactly = 1) { repository.deleteTimetableLectures(match { it.sorted() == listOf(701, 702) }) }
        assertAddedTo(19, 81)
        assertPublished(vm, 703 to 73, 781 to 81, additionalBlocks = listOf(781 to 81))
        vm.getRefreshData(67, "20242", "First")
        settle()
        assertPublished(vm, 681 to 81, additionalBlocks = listOf(681 to 81))
    }

    @Test
    fun `대체를_취소하고_다른_강의를_고르면_마지막_강의의_충돌만_해결한다`() = runTest(main.dispatcher) {
        val chosen = course(94, "Water study", "Arts", listOf(205))
        val vm = requestReplacement(chosen)
        vm.updateIsLectureDuplicationDialogVisible(false)
        vm.updateTimetableLectures(chosen)
        settle()
        coEvery { add(67, any()) } returns Result.success(schedule(registeredBotany, registeredPottery, chosen.toTimetableLecture().copy(id = 694)))
        vm.updateDuplicationTimetableLecture()
        settle()
        val deletions = mutableListOf<List<Int>>()
        coVerify { repository.deleteTimetableLectures(capture(deletions)) }
        assertEquals(listOf(listOf(503)), deletions)
        assertAddedTo(67, 94)
        assertPublished(vm, 501 to 41, 502 to 59, 694 to 94)
    }

    @Test
    fun `개설_강의의_마지막_시간만_겹쳐도_추가하지_않고_충돌을_알린다`() = runTest(main.dispatcher) { expectConflict(listOf(0, 201, 306)) }

    @Test
    fun `등록된_강의의_시작과_동시에_끝나는_강의는_추가한다`() = runTest(main.dispatcher) { accept(listOf(102, 103)) }

    @Test
    fun `등록된_강의의_종료와_동시에_시작하는_강의는_추가한다`() = runTest(main.dispatcher) { accept(listOf(108, 109)) }

    @Test
    fun `요일이_다른_같은_시각의_강의는_추가한다`() = runTest(main.dispatcher) { accept(listOf(204, 205, 206, 207)) }

    @Test
    fun `같은_요일에_시각이_떨어져_있는_강의는_추가한다`() = runTest(main.dispatcher) { accept(listOf(111, 112)) }

    @Test
    fun `비어_있는_시간표에는_선택한_강의를_추가한다`() = runTest(main.dispatcher) { accept(listOf(104, 105), schedule()) }

    @Test
    fun `시간이_정확히_같은_다른_강의는_충돌한다`() = runTest(main.dispatcher) { expectConflict(listOf(104, 105, 106, 107)) }

    @Test
    fun `기존_강의에_완전히_포함된_강의는_충돌한다`() = runTest(main.dispatcher) { expectConflict(listOf(105, 106)) }

    @Test
    fun `첫_강의실이_아닌_둘째_강의실의_시각도_충돌을_찾는다`() = runTest(main.dispatcher) { expectConflict(listOf(306)) }

    @Test
    fun `한_등록_항목의_여러_강의실과_겹쳐도_그_항목을_한_번만_삭제한다`() = runTest(main.dispatcher) {
        val vm = chooseCourse(listOf(104, 105, 306, 307), twoPlaces())
        vm.updateDuplicationTimetableLecture()
        settle()
        val ids = slot<List<Int>>()
        coVerify(exactly = 1) { repository.deleteTimetableLectures(capture(ids)) }
        assertEquals(listOf(502), ids.captured)
    }

    private fun twoPlaces() = schedule(
        registeredPottery.copy(
            classInfos = listOf(TimetableLectureClassInfo(listOf(104, 105, 106, 107), "Studio"), TimetableLectureClassInfo(listOf(306, 307), "Kiln"))
        )
    )

    private fun TestScope.chooseCourse(slots: List<Int>, original: TimetableLectures): TimetableViewModel {
        val candidate = replacement.copy(classTime = slots)
        val vm = open(initial = original, catalog = listOf(pottery, candidate))
        coEvery { add(any(), any()) } returns Result.success(schedule(candidate.toTimetableLecture().copy(id = 504)))
        coEvery { repository.deleteTimetableLectures(any()) } returns Result.success(Unit)
        vm.updateTimetableLectures(candidate)
        settle()
        return vm
    }

    private fun TestScope.accept(slots: List<Int>, original: TimetableLectures = twoPlaces()) {
        assertFalse(chooseCourse(slots, original).dialogState.value.isLectureDuplicationVisible)
        assertAddedTo(67, 81)
    }

    private fun TestScope.expectConflict(slots: List<Int>) {
        assertTrue(chooseCourse(slots, twoPlaces()).dialogState.value.isLectureDuplicationVisible)
        coVerify(exactly = 0) { add(any(), any()) }
    }

    private fun TestScope.requestReplacement(vararg others: Lecture): TimetableViewModel {
        val vm = open(initial = schedule(registeredBotany, registeredPottery, registeredEcology), catalog = listOf(botany, pottery, ecology, replacement, *others))
        coEvery { repository.deleteTimetableLectures(any()) } returns Result.success(Unit)
        coEvery { add(any(), any()) } returns Result.success(schedule(registeredEcology, replaced))
        vm.updateTimetableLectures(replacement)
        settle()
        return vm
    }

    private fun TestScope.confirmReplacement(): TimetableViewModel = requestReplacement().also {
        it.updateDuplicationTimetableLecture()
        settle()
    }

    private fun TestScope.deleteFromDetail(): TimetableViewModel {
        val vm = openNamesakes()
        vm.updateDetailLectures(vm.state.value.timetableEvents.last { it.id == 501 })
        settle()
        recordCourseWrites(vm)
        vm.removeTimetableLectureById(requireNotNull(vm.state.value.detailLecture).id)
        settle()
        return vm
    }

    private fun recordCourseWrites(vm: TimetableViewModel, firstNewId: Int = 900) {
        var stored = vm.state.value.timetableLectures
        val frame = stored.timetableFrameId
        var nextId = firstNewId
        coEvery { add(any(), any()) } answers {
            if (firstArg<Int>() != frame) return@answers Result.failure(NoSuchElementException("선택하지 않은 시간표"))
            val added = secondArg<List<Lecture>>().map { it.toTimetableLecture().copy(id = nextId++) }
            stored = stored.copy(timetable = stored.timetable + added)
            Result.success(stored)
        }
        coEvery { removeFromFrame(frame, any()) } answers {
            val course = secondArg<Int>()
            stored = stored.copy(timetable = stored.timetable.filterNot { it.lectureId == course })
            Result.success(Unit)
        }
        coEvery { removeById(any()) } answers {
            val id = firstArg<Int>()
            stored = stored.copy(timetable = stored.timetable.filterNot { it.id == id })
            Result.success(Unit)
        }
        coEvery { repository.deleteTimetableLectures(any()) } answers {
            val ids = firstArg<List<Int>>()
            stored = stored.copy(timetable = stored.timetable.filterNot { it.id in ids })
            Result.success(Unit)
        }
        coEvery { repository.getTimetableLectures(frame) } answers { Result.success(stored) }
    }

    private fun assertAddedTo(frame: Int, course: Int) {
        val requested = slot<List<Lecture>>()
        coVerify(exactly = 1) { add(frame, capture(requested)) }
        assertEquals(listOf(course), requested.captured.map { it.id })
    }

    private val splitCourse = botany.copy(classTime = listOf(0, 1, 306, 307))
    private val sibling = pottery.copy(name = "Field Botany", professor = "Jin Park")
    private val namesake = sibling.toTimetableLecture().copy(id = 502)

    private fun TestScope.openNamesakes(): TimetableViewModel {
        val vm = open(initial = schedule(splitCourse.toTimetableLecture().copy(id = 501), namesake), catalog = listOf(splitCourse, sibling))
        assertPublished(vm, 501 to 41, 502 to 59, additionalBlocks = listOf(501 to 41))
        return vm
    }

    private fun checkPending(vm: TimetableViewModel, candidate: Lecture, result: TimetableLectures, submit: () -> Unit) {
        val response = CompletableDeferred<Result<TimetableLectures>>()
        coEvery { add(67, any()) } coAnswers { response.await() }
        try {
            submit()
            settle()
            assertAddedTo(67, candidate.id)
            assertCatalogAbsent(vm, candidate.id)
        } finally {
            response.complete(Result.success(result))
            settle()
        }
    }

    private fun assertCatalogAbsent(vm: TimetableViewModel, id: Int) {
        assertFalse(vm.state.value.timetableLectures.timetable.any { it.lectureId == id })
        assertFalse(vm.state.value.timetableEvents.any { it.lectureId == id })
    }

    private fun assertPublished(vm: TimetableViewModel, vararg expected: Pair<Int, Int>, additionalBlocks: List<Pair<Int, Int>> = emptyList()) {
        val rows = vm.state.value.timetableLectures.timetable.map { it.id to it.lectureId }
        val blocks = vm.state.value.timetableEvents.map { it.id to it.lectureId }
        assertEquals(expected.toList().groupingBy { it }.eachCount(), rows.groupingBy { it }.eachCount())
        assertEquals((expected.toList() + additionalBlocks).groupingBy { it }.eachCount(), blocks.groupingBy { it }.eachCount())
    }
}

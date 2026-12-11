package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectureClassInfo
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import `in`.koreatech.koin.feature.timetable.utils.toTimetableEvents
import `in`.koreatech.koin.feature.timetable.view.TimetableBottomSheetContentMode
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableViewModelCustomLectureRegistrationTest : LectureScheduleFixture() {
    @Test
    fun `개인_일정은_선택한_시간표에_저장한다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.getRefreshData(19, "20242", "Second")
        settle()
        prepare(vm)
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(19, any()) }
    }

    @Test
    fun `저장_요청에는_일정명과_각_장소의_시간이_담긴다`() = runTest(main.dispatcher) {
        val vm = open()
        prepare(vm)
        vm.updateCustomContent()
        settle()
        val payload = slot<List<Lecture>>()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, capture(payload)) }
        val meetings = payload.captured.map { Triple(it.name, it.place, it.classTime.sorted()) }.sortedBy { it.second }
        assertEquals(listOf(Triple("Sketching", "Atrium", listOf(302, 303)), Triple("Sketching", "Garden", listOf(404, 405))), meetings)
        assertEquals(listOf("Jin Park", "Jin Park"), payload.captured.map { it.professor })
    }

    @Test
    fun `저장된_개인_일정은_선택한_시간표의_등록_블록에_반영된다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.getRefreshData(19, "20242", "Second")
        settle()
        prepare(vm)
        var stored = vm.state.value.timetableLectures
        coEvery { repository.postTimetableCustomLectures(19, any()) } answers {
            val rows = secondArg<List<Lecture>>()
            val entry = rows.first().toTimetableLecture().copy(
                id = 801,
                lectureId = 0,
                classInfos = rows.map { TimetableLectureClassInfo(it.classTime, it.place.orEmpty()) }
            )
            stored = stored.copy(timetable = stored.timetable + entry)
            Result.success(stored)
        }
        coEvery { repository.getTimetableLectures(19) } answers { Result.success(stored) }
        vm.updateCustomContent()
        settle()
        val state = vm.state.value
        assertEquals(19, state.frameId)
        val blocks = state.timetableEvents.filter { it.id == 801 }.map { Triple(it.place, it.dayOfWeek, it.start) }.toSet()
        assertEquals(setOf(Triple("Atrium", DayOfWeek.THURSDAY, LocalTime.of(10, 0)), Triple("Garden", DayOfWeek.FRIDAY, LocalTime.of(11, 0))), blocks)
    }

    @Test
    fun `기존_수업_시작에_끝나는_개인_일정은_저장할_수_있다`() = runTest(main.dispatcher) { submitBesidePottery(DayOfWeek.TUESDAY, "09:30", "10:00") }

    @Test
    fun `기존_수업_종료에_시작하는_개인_일정은_저장할_수_있다`() = runTest(main.dispatcher) { submitBesidePottery(DayOfWeek.TUESDAY, "11:00", "11:30") }

    @Test
    fun `요일만_다르면_같은_시각의_개인_일정을_저장할_수_있다`() = runTest(main.dispatcher) { submitBesidePottery(DayOfWeek.WEDNESDAY, "10:00", "11:00") }

    @Test
    fun `일정명이_비어_있으면_저장을_요청하지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        prepare(vm)
        vm.updateScheduleTextChange("")
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    @Test
    fun `등록된_시간과_겹치는_개인_일정은_전송하지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        prepare(vm)
        setMeeting(vm, 1, DayOfWeek.MONDAY, MeetingTime("09:00", "10:00"), "Garden")
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    @Test
    fun `겹치는_개인_일정에_대해_충돌_안내를_보여준다`() = runTest(main.dispatcher) {
        val distractor = registeredBotany.copy(classTitle = "Optics")
        val conflict = registeredPottery.copy(
            classTitle = "Optics",
            classInfos = listOf(
                TimetableLectureClassInfo(listOf(101, 102), "West"),
                TimetableLectureClassInfo(listOf(405, 406), "East")
            )
        )
        val vm = open(initial = schedule(distractor, conflict))
        prepare(vm)
        vm.updateCustomContent()
        settle()
        assertTrue(vm.dialogState.value.isCustomLectureDuplicationVisible)
        val event = requireNotNull(vm.state.value.duplicationTimetableEvent)
        assertEquals(502 to "Optics", event.id to event.name)
        assertEquals(Triple(DayOfWeek.FRIDAY, LocalTime.of(11, 30), LocalTime.of(12, 30)), Triple(event.dayOfWeek, event.start, event.end))
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    @Test
    fun `두_번째_장소를_지우면_첫_장소의_일정은_남는다`() = runTest(main.dispatcher) {
        val vm = open()
        prepare(vm)
        vm.removeCustomExtraContent(row(vm, 1).id)
        settle()
        val rows = vm.customContentState.value.data.map { listOf(it.place, it.dayOfWeek.name, it.startTime.toString(), it.endTime.toString()) }
        assertEquals(listOf(listOf("Atrium", "THURSDAY", "10:00", "11:00")), rows)
        assertEquals(listOf(DayOfWeek.THURSDAY), vm.state.value.clickedTimetableEvents.map { it.dayOfWeek })
    }

    @Test
    fun `둘째_행의_요일을_바꾸면_해당_요일에_미리보기가_뜬다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        vm.updateDayOfWeekChange(row(vm, 1).copy(dayOfWeek = DayOfWeek.TUESDAY))
        assertPreview(vm, DayOfWeek.TUESDAY, "11:00", "12:00")
    }

    @Test
    fun `둘째_행의_시작_시각을_바꾸면_미리보기도_그때_시작한다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        vm.updateStarTimeContent(row(vm, 1).copy(startTime = LocalTime.of(11, 30)))
        assertPreview(vm, DayOfWeek.FRIDAY, "11:30", "12:00")
    }

    @Test
    fun `둘째_행의_종료_시각을_바꾸면_미리보기도_그때_끝난다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        vm.updateEndTimeContent(row(vm, 1).copy(endTime = LocalTime.of(12, 30)))
        assertPreview(vm, DayOfWeek.FRIDAY, "11:00", "12:30")
    }

    @Test
    fun `중간_장소를_삭제하고_저장하면_남은_두_장소의_일정만_전송한다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        vm.addCustomExtraContent()
        setMeeting(vm, 2, DayOfWeek.WEDNESDAY, MeetingTime("11:30", "12:30"), "Loft")
        vm.removeCustomExtraContent(row(vm, 1).id)
        vm.updateCustomContent()
        settle()
        val payload = slot<List<Lecture>>()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, capture(payload)) }
        val actual = payload.captured.map { Triple(it.place, it.name, it.classTime) }.sortedBy { it.first }
        assertEquals(listOf(Triple("Atrium", "Sketching", listOf(302, 303)), Triple("Loft", "Sketching", listOf(205, 206))), actual)
    }

    @Test
    fun `겹치는_시간을_고친_뒤에는_개인_일정을_등록할_수_있다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        setMeeting(vm, 1, DayOfWeek.MONDAY, MeetingTime("09:00", "10:00"), "Garden")
        vm.updateCustomContent()
        settle()
        assertTrue(vm.dialogState.value.isCustomLectureDuplicationVisible)
        vm.updateIsCustomLectureDuplicationDialogVisible(false)
        setMeeting(vm, 1, DayOfWeek.FRIDAY, MeetingTime("11:00", "12:00"), "Garden")
        assertRegisteredAfterSave(vm)
    }

    @Test
    fun `누락한_이름을_입력한_뒤에는_개인_일정을_등록할_수_있다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        vm.updateScheduleTextChange("")
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
        vm.updateScheduleTextChange("Sketching")
        assertRegisteredAfterSave(vm)
    }

    @Test
    fun `개인_일정을_저장해도_기존_등록_강의는_시간표에_남는다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        assertRegisteredAfterSave(vm)
        val original = vm.state.value.timetableEvents.single { it.id == 501 }
        assertEquals(Triple("Field Botany", DayOfWeek.MONDAY, LocalTime.of(9, 0)), Triple(original.name, original.dayOfWeek, original.start))
    }

    @Test
    fun `저장하지_않은_직접_입력_일정은_실제_미리보기에만_있고_저장용_등록_블록에는_없다`() = runTest(main.dispatcher) {
        val state = openDraft().state.value
        val visible = state.clickedTimetableEvents.map { Triple(it.dayOfWeek, it.start, it.end) }.toSet()
        val first = Triple(DayOfWeek.THURSDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))
        val second = Triple(DayOfWeek.FRIDAY, LocalTime.of(11, 0), LocalTime.NOON)
        assertEquals(setOf(first, second), visible)
        assertEquals(listOf(501 to "Field Botany"), state.timetableEvents.map { it.id to it.name })
    }

    @Test
    fun `처음_한_행만_입력해도_자정에_끝나는_일정의_모든_정보가_저장된다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateScheduleTextChange("Observing")
        vm.updateProfessorTextChange("Jin Park")
        setMeeting(vm, 0, DayOfWeek.FRIDAY, MeetingTime("23:30", "23:59"), "Deck")
        val saved = registeredBotany.copy(id = 811, lectureId = 0, classTitle = "Observing", classInfos = listOf(TimetableLectureClassInfo(listOf(429), "Deck")))
        val payload = slot<List<Lecture>>()
        val accepted = schedule(registeredBotany, saved)
        coEvery { repository.postTimetableCustomLectures(67, capture(payload)) } answers {
            coEvery { repository.getTimetableLectures(67) } returns Result.success(accepted)
            Result.success(accepted)
        }
        vm.updateCustomContent()
        settle()
        val row = payload.captured.single()
        assertEquals(listOf("Observing", "Jin Park", "Deck"), listOf(row.name, row.professor, row.place))
        assertEquals(listOf(429), row.classTime)
        val block = vm.state.value.timetableEvents.single { it.id == 811 }
        assertEquals(Triple(DayOfWeek.FRIDAY, LocalTime.of(23, 30), LocalTime.of(23, 59)), Triple(block.dayOfWeek, block.start, block.end))
    }

    @Test
    fun `같은_장소인_두_행도_서로_다른_시간으로_빠짐없이_전송한다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        setMeeting(vm, 1, DayOfWeek.THURSDAY, MeetingTime("13:00", "14:00"), "Atrium")
        vm.updateCustomContent()
        settle()
        val payload = slot<List<Lecture>>()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, capture(payload)) }
        val rows = payload.captured.map { it.place to it.classTime }.sortedBy { it.second.first() }
        assertEquals(listOf("Atrium" to listOf(302, 303), "Atrium" to listOf(308, 309)), rows)
    }

    @Test
    fun `이미_등록된_개인_일정과_겹쳐도_새_개인_일정을_전송하지_않는다`() = runTest(main.dispatcher) {
        val original = registeredBotany.copy(id = 811, lectureId = 0, classTitle = "Gardening", classInfos = listOf(TimetableLectureClassInfo(listOf(404), "Yard")))
        assertBlockedBy(original)
    }

    @Test
    fun `등록_강의의_두_번째_수업_시간만_겹쳐도_개인_일정을_전송하지_않는다`() = runTest(main.dispatcher) {
        val original = registeredBotany.copy(classInfos = listOf(TimetableLectureClassInfo(listOf(0, 1), "Lab"), TimetableLectureClassInfo(listOf(405), "Hall")))
        assertBlockedBy(original)
    }

    @Test
    fun `충돌하는_행만_삭제한_뒤에는_남은_행의_일정을_등록한다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        setMeeting(vm, 1, DayOfWeek.MONDAY, MeetingTime("09:00", "10:00"), "Garden")
        vm.updateCustomContent()
        settle()
        assertTrue(vm.dialogState.value.isCustomLectureDuplicationVisible)
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
        vm.updateIsCustomLectureDuplicationDialogVisible(false)
        vm.removeCustomExtraContent(row(vm, 1).id)
        val stored = registeredBotany.copy(id = 811, lectureId = 0, classTitle = "Sketching", classInfos = listOf(TimetableLectureClassInfo(listOf(302, 303), "Atrium")))
        val accepted = schedule(registeredBotany, stored)
        coEvery { repository.postTimetableCustomLectures(67, match { it.singleOrNull()?.classTime == listOf(302, 303) }) } answers {
            coEvery { repository.getTimetableLectures(67) } returns Result.success(accepted)
            Result.success(accepted)
        }
        vm.updateCustomContent()
        settle()
        assertEquals(listOf(811 to "Atrium"), vm.state.value.timetableEvents.filter { it.name == "Sketching" }.map { it.id to it.place })
    }

    @Test
    fun `개인_일정_등록이_거절되면_새_일정은_등록_목록과_격자에_나타나지_않는다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        coEvery { repository.postTimetableCustomLectures(67, any()) } returns Result.failure(IllegalStateException("Rejected"))
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, match { rows -> rows.all { it.name == "Sketching" } && rows.size == 2 }) }
        val state = vm.state.value
        assertTrue(state.timetableLectures.timetable.none { it.classTitle == "Sketching" || it.classInfos.any { room -> 302 in room.classTime || 404 in room.classTime } })
        assertTrue(state.timetableEvents.none { it.name == "Sketching" || it.dayOfWeek == DayOfWeek.THURSDAY || it.dayOfWeek == DayOfWeek.FRIDAY })
        assertEquals(listOf(501 to 41), state.timetableLectures.timetable.map { it.id to it.lectureId })
        assertEquals(listOf(501 to 41), state.timetableEvents.map { it.id to it.lectureId })
    }

    @Test
    fun `개인_일정_추가_응답을_기다리면_기존_등록_목록과_격자가_바뀌지_않는다`() = runTest(main.dispatcher) {
        val vm = openDraft()
        val response = CompletableDeferred<Result<TimetableLectures>>()
        coEvery { repository.postTimetableCustomLectures(67, any()) } coAnswers { response.await() }
        vm.updateCustomContent()
        settle()
        try {
            coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, match { it.map { row -> row.classTime }.toSet() == setOf(listOf(302, 303), listOf(404, 405)) }) }
            assertEquals(listOf(501 to "Field Botany"), vm.state.value.timetableLectures.timetable.map { it.id to it.classTitle })
            assertEquals(listOf(501 to DayOfWeek.MONDAY), vm.state.value.timetableEvents.map { it.id to it.dayOfWeek })
        } finally {
            response.complete(Result.failure(IllegalStateException("Rejected")))
            settle()
        }
    }

    @Test
    fun `직접_입력을_열면_이전_강의와_대안_분반의_미리보기가_남지_않는다`() = runTest(main.dispatcher) {
        val vm = openWithCatalogPreview()
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM)
        settle()
        assertEquals(TimetableBottomSheetContentMode.CUSTOM, vm.state.value.bottomSheetMode)
        assertTrue(vm.state.value.clickedTimetableEvents.none { it.id == 59 })
        assertTrue(vm.state.value.etcClickedTimetableEvents.isEmpty())
    }

    @Test
    fun `작성하던_개인_일정에서_돌아가면_초안_블록은_사라지고_등록된_강의는_남는다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM)
        prepare(vm)
        assertEquals(setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), vm.state.value.clickedTimetableEvents.map { it.dayOfWeek }.toSet())
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.BASIC)
        settle()
        assertTrue(vm.state.value.clickedTimetableEvents.isEmpty())
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    @Test
    fun `직접_입력을_다시_열면_이전에_포기한_일정의_시간과_장소가_나타나지_않는다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM)
        settle()
        fun formRows() = vm.customContentState.value.data.map { (it.dayOfWeek to it.startTime) to (it.endTime to it.place) }
        val fresh = formRows()
        prepare(vm)
        assertEquals(listOf("Atrium", "Garden"), vm.customContentState.value.data.map { it.place })
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.BASIC)
        settle()
        assertTrue(vm.state.value.clickedTimetableEvents.isEmpty())
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM)
        settle()
        assertEquals(fresh, formRows())
        assertTrue(vm.state.value.clickedTimetableEvents.none { it.dayOfWeek == DayOfWeek.THURSDAY || it.dayOfWeek == DayOfWeek.FRIDAY })
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    @Test
    fun `직접_입력을_저장하면_등록_블록만_남고_초안과_이전_분반은_미리보기에서_사라진다`() = runTest(main.dispatcher) {
        val vm = openWithCatalogPreview()
        vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM)
        prepare(vm)
        assertTrue(vm.state.value.clickedTimetableEvents.any { it.dayOfWeek == DayOfWeek.FRIDAY })
        assertRegisteredAfterSave(vm)
        assertEquals(listOf(501, 801), vm.state.value.timetableLectures.timetable.map { it.id }.sorted())
        assertTrue(vm.state.value.clickedTimetableEvents.isEmpty())
        assertTrue(vm.state.value.etcClickedTimetableEvents.isEmpty())
    }

    private fun TestScope.openWithCatalogPreview(): TimetableViewModel {
        val peer = pottery.copy(id = 86, classTime = listOf(306, 307))
        val vm = open(catalog = listOf(botany, pottery, peer))
        vm.updateSelectedLecture(pottery)
        vm.updateClickedTimetableEvents(pottery.toTimetableEvents())
        settle()
        assertEquals(listOf(59), vm.state.value.clickedTimetableEvents.map { it.id })
        assertEquals(listOf(86), vm.state.value.etcClickedTimetableEvents.map { it.id })
        return vm
    }

    @Test
    fun `교수명만_생략한_개인_일정도_빈_교수명으로_등록된다`() = runTest(main.dispatcher) {
        val row = submitOne("Etching", "", "Studio")
        assertEquals(listOf("Etching", "", "Studio"), listOf(row.name, row.professor, row.place))
    }

    @Test
    fun `유일한_행에_장소가_없으면_등록을_요청하지_않는다`() = runTest(main.dispatcher) {
        assertMissingPlaceBlocked(singleRowWithoutPlace())
    }

    @Test
    fun `유일한_행의_빈_장소를_채우고_제출하면_해당_시간과_장소를_등록한다`() = runTest(main.dispatcher) {
        val vm = singleRowWithoutPlace()
        coEvery { repository.postTimetableCustomLectures(67, any()) } returns Result.success(schedule(registeredBotany))
        vm.updateExtraPlaceByIdTextChange(row(vm, 0).id, "Studio")
        settle()
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 1) {
            repository.postTimetableCustomLectures(
                67,
                match { rows ->
                    rows.singleOrNull()?.let { it.name == "Etching" && it.place == "Studio" && it.classTime == listOf(302, 303) } == true
                }
            )
        }
    }

    @Test
    fun `추가한_행의_장소가_없으면_첫_행만_저장하지_않는다`() = runTest(main.dispatcher) {
        assertMissingPlaceBlocked(secondRowWithoutPlace())
    }

    @Test
    fun `추가한_행의_빈_장소를_채우고_제출하면_두_행을_모두_저장한다`() = runTest(main.dispatcher) {
        val vm = secondRowWithoutPlace()
        vm.updateExtraPlaceByIdTextChange(row(vm, 1).id, "Garden")
        settle()
        assertRegisteredAfterSave(vm)
    }

    private fun TestScope.singleRowWithoutPlace(): TimetableViewModel = open().also { vm ->
        vm.updateScheduleTextChange("Etching")
        vm.updateProfessorTextChange("Jin")
        setMeeting(vm, 0, DayOfWeek.THURSDAY, MeetingTime("10:00", "11:00"), "")
    }

    private fun TestScope.secondRowWithoutPlace(): TimetableViewModel = openDraft().also { vm ->
        vm.updateExtraPlaceByIdTextChange(row(vm, 1).id, "")
        settle()
    }

    private fun assertMissingPlaceBlocked(vm: TimetableViewModel) {
        val before = vm.state.value
        coEvery { repository.postTimetableCustomLectures(any(), any()) } returns Result.success(schedule(registeredBotany))
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
        assertEquals(listOf(registeredBotany), before.timetableLectures.timetable)
        assertEquals(before.timetableLectures, vm.state.value.timetableLectures)
        assertEquals(before.timetableEvents, vm.state.value.timetableEvents)
    }

    @Test
    fun `일정명과_교수명과_장소_앞뒤의_공백을_빼고_등록한다`() = runTest(main.dispatcher) {
        val row = submitOne("  Field study ", " Jin Park  ", " North hall ")
        assertEquals(listOf("Field study", "Jin Park", "North hall"), listOf(row.name, row.professor, row.place))
    }

    private fun TestScope.submitOne(name: String, professor: String, place: String): Lecture {
        val vm = open()
        vm.updateScheduleTextChange(name)
        vm.updateProfessorTextChange(professor)
        setMeeting(vm, 0, DayOfWeek.THURSDAY, MeetingTime("10:00", "11:00"), place)
        val payload = slot<List<Lecture>>()
        coEvery { repository.postTimetableCustomLectures(67, capture(payload)) } returns Result.success(schedule(registeredBotany))
        vm.updateCustomContent()
        settle()
        return payload.captured.single()
    }

    private fun TestScope.assertBlockedBy(original: TimetableLecture) {
        val vm = open(initial = schedule(original))
        prepare(vm)
        vm.updateCustomContent()
        settle()
        assertTrue(vm.dialogState.value.isCustomLectureDuplicationVisible)
        coVerify(exactly = 0) { repository.postTimetableCustomLectures(any(), any()) }
    }

    private fun assertRegisteredAfterSave(vm: TimetableViewModel) {
        val meetings = listOf(TimetableLectureClassInfo(listOf(302, 303), "Atrium"), TimetableLectureClassInfo(listOf(404, 405), "Garden"))
        val added = pottery.copy(name = "Sketching").toTimetableLecture().copy(id = 801, classInfos = meetings)
        val result = schedule(registeredBotany, added)
        val expected = mapOf("Atrium" to listOf(302, 303), "Garden" to listOf(404, 405))
        var accepted = false
        coEvery {
            repository.postTimetableCustomLectures(
                67,
                match { rows -> rows.all { it.name == "Sketching" } && rows.associate { it.place to it.classTime } == expected }
            )
        } answers {
            accepted = true
            Result.success(result)
        }
        coEvery { repository.getTimetableLectures(67) } answers { Result.success(if (accepted) result else schedule(registeredBotany)) }
        vm.updateCustomContent()
        settle()
        assertEquals(setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), vm.state.value.timetableEvents.filter { it.id == 801 }.map { it.dayOfWeek }.toSet())
    }

    private fun TestScope.submitBesidePottery(day: DayOfWeek, start: String, end: String) {
        val vm = open(initial = schedule(registeredPottery))
        prepare(vm)
        setMeeting(vm, 1, day, MeetingTime(start, end), "Garden")
        vm.updateCustomContent()
        settle()
        coVerify(exactly = 1) { repository.postTimetableCustomLectures(67, any()) }
    }

    private fun TestScope.openDraft() = open().also(::prepare)

    private fun prepare(vm: TimetableViewModel) {
        coEvery { repository.postTimetableCustomLectures(any(), any()) } returns Result.success(schedule())
        vm.updateScheduleTextChange("Sketching")
        vm.updateProfessorTextChange("Jin Park")
        vm.addCustomExtraContent()
        setMeeting(vm, 0, DayOfWeek.THURSDAY, MeetingTime("10:00", "11:00"), "Atrium")
        setMeeting(vm, 1, DayOfWeek.FRIDAY, MeetingTime("11:00", "12:00"), "Garden")
    }

    private data class MeetingTime(val start: String, val end: String)

    private fun setMeeting(vm: TimetableViewModel, index: Int, day: DayOfWeek, meetingTime: MeetingTime, place: String) {
        vm.updateDayOfWeekChange(row(vm, index).copy(dayOfWeek = day))
        val time = LocalTime.parse(meetingTime.start)
        if (time < row(vm, index).endTime) vm.updateStarTimeContent(row(vm, index).copy(startTime = time))
        vm.updateEndTimeContent(row(vm, index).copy(endTime = LocalTime.parse(meetingTime.end)))
        vm.updateStarTimeContent(row(vm, index).copy(startTime = time))
        vm.updateExtraPlaceByIdTextChange(row(vm, index).id, place)
        settle()
    }

    private fun row(vm: TimetableViewModel, index: Int): CustomExtraContentState = vm.customContentState.value.data[index]

    private fun assertPreview(vm: TimetableViewModel, day: DayOfWeek, start: String, end: String) {
        settle()
        val blocks = vm.state.value.clickedTimetableEvents.map { Triple(it.dayOfWeek, it.start, it.end) }.toSet()
        val unchanged = Triple(DayOfWeek.THURSDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))
        assertEquals(setOf(unchanged, Triple(day, LocalTime.parse(start), LocalTime.parse(end))), blocks)
    }
}

package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.state.BottomSheetUI
import `in`.koreatech.koin.feature.timetable.utils.getTimetableEvents
import `in`.koreatech.koin.feature.timetable.utils.toTimetableEvents
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TimetableViewModelLectureBrowseTest : LectureScheduleFixture() {
    @Test
    fun `첫_시간표가_기본이_아니면_기본_시간표의_강의를_연다`() = runTest(main.dispatcher) {
        val vm = open()
        assertEquals(listOf(501), vm.state.value.timetableLectures.timetable.map { it.id })
    }

    @Test
    fun `등록한_학기가_없으면_시간표에_강의가_없다`() = runTest(main.dispatcher) {
        val vm = open(terms = emptyList())
        assertEquals(emptyList<Int>(), vm.state.value.timetableLectures.timetable.map { it.id })
    }

    @Test
    fun `시간표를_전환하면_선택한_식별자의_등록_강의를_보여준다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.getRefreshData(19, "20242", "Second")
        settle()
        assertEquals(listOf(502), vm.state.value.timetableLectures.timetable.map { it.id })
        vm.getRefreshData(67, "20242", "First")
        settle()
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `강의가_없는_시간표로_전환하면_이전_블록이_사라진다`() = runTest(main.dispatcher) {
        val vm = open()
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
        coEvery { repository.getTimetableLectures(19) } returns Result.success(schedule(frameId = 19))
        vm.getRefreshData(19, "20242", "Second")
        settle()
        assertEquals(emptyList<Int>(), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `이름이_같은_다른_학기의_시간표를_열면_그_학기의_개설_강의를_보여준다`() = runTest(main.dispatcher) {
        val vm = open(
            terms = listOf("20242", "20241"),
            catalogsByTerm = mapOf("20242" to listOf(botany), "20241" to listOf(ecology)),
            framesByTerm = mapOf("20242" to listOf(TimetableFrame(67, "Studio", true)), "20241" to listOf(TimetableFrame(19, "Studio", true)))
        )
        assertEquals(listOf(41), vm.lectures.value.map { it.id })
        vm.getRefreshData(19, "20241", "Studio")
        settle()
        assertEquals(listOf(73), vm.lectures.value.map { it.id })
    }

    @Test
    fun `비어_있는_기본_시간표를_열면_강의가_있는_다른_시간표로_바꾸지_않는다`() = runTest(main.dispatcher) {
        val state = open(initial = schedule()).state.value
        coVerify { repository.getTimetableLectures(67) }
        assertEquals(67, state.frameId)
        assertEquals(emptyList<Int>(), state.timetableLectures.timetable.map { it.id })
        assertEquals(emptyList<Int>(), state.timetableEvents.map { it.id })
    }

    @Test
    fun `마지막_학기를_삭제하고_돌아오면_이전_등록_목록과_격자가_비워진다`() = runTest(main.dispatcher) {
        val vm = open()
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
        vm.getRefreshData(-1, "", "")
        settle()
        assertEquals(emptyList<Int>(), vm.state.value.timetableLectures.timetable.map { it.id })
        assertEquals(emptyList<Int>(), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `같은_시간표_식별자로_돌아와도_바깥에서_바꾼_제목과_기존_블록이_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.getRefreshData(67, "20242", "Atelier")
        settle()
        assertEquals("Atelier", vm.state.value.timetableName)
        assertEquals(listOf(501 to 41), vm.state.value.timetableEvents.map { it.id to it.lectureId })
    }

    @Test
    fun `시간표명과_개설_강의가_같아도_선택한_시간표의_등록_정보를_보여준다`() = runTest(main.dispatcher) {
        val vm = open(framesByTerm = mapOf("20242" to listOf(TimetableFrame(19, "Studio", false), TimetableFrame(67, "Studio", true))))
        val alternate = botany.copy(classTime = listOf(405, 406), place = "West hall").toTimetableLecture().copy(id = 741)
        coEvery { repository.getTimetableLectures(19) } returns Result.success(schedule(alternate, frameId = 19))
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
        vm.getRefreshData(19, "20242", "Studio")
        settle()
        val state = vm.state.value
        assertEquals(listOf(741 to 41), state.timetableLectures.timetable.map { it.id to it.lectureId })
        val event = state.timetableEvents.single()
        assertEquals(Triple(741, 41, "West hall"), Triple(event.id, event.lectureId, event.place))
        assertEquals(Triple(DayOfWeek.FRIDAY, LocalTime.of(11, 30), LocalTime.of(12, 30)), Triple(event.dayOfWeek, event.start, event.end))
    }

    @Test
    fun `강의명_일부를_입력하면_그_문자열이_들어간_강의만_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateSearchText("ield")
        settle()
        assertEquals(setOf(41, 73), vm.lectures.value.map { it.id }.toSet())
    }

    @Test
    fun `강의명과_일치하는_검색_결과가_없으면_빈_목록이_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateSearchText("Glaciology")
        settle()
        assertEquals(emptyList<Int>(), vm.lectures.value.map { it.id })
    }

    @Test
    fun `학과를_지정하지_않고_검색어를_지우면_모든_강의가_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateSearchText("Glaciology")
        settle()
        assertEquals(emptyList<Int>(), vm.lectures.value.map { it.id })
        vm.updateSearchText("")
        settle()
        assertEquals(setOf(41, 59, 73), vm.lectures.value.map { it.id }.toSet())
    }

    @Test
    fun `검색어를_좁혔다가_넓히면_이름이_같은_분반도_각각_다시_보인다`() = runTest(main.dispatcher) {
        val vm = open(catalog = listOf(botany, pottery, ecology, botany.copy(id = 86, professor = "Jin Park", classTime = listOf(303))))
        fun search(text: String): List<Int> {
            vm.updateSearchText(text)
            settle()
            return vm.lectures.value.map { it.id }.sorted()
        }
        assertEquals(listOf(41, 73, 86), search("Field"))
        assertEquals(listOf(73), search("Ecology"))
        assertEquals(listOf(41, 73, 86), search("Field"))
        assertEquals(listOf(41, 59, 73, 86), search(""))
    }

    @Test
    fun `학과_선택지에는_여러_강의를_개설한_학과도_한_번만_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        assertEquals(listOf("Arts", "Biology"), vm.departments.value.filter { it.isNotBlank() }.sorted())
    }

    @Test
    fun `학기를_바꾸면_더는_개설되지_않은_학과가_선택지에서_사라진다`() = runTest(main.dispatcher) {
        val vm = open(
            terms = listOf("20242", "20241"),
            catalogsByTerm = mapOf("20242" to listOf(botany, pottery), "20241" to listOf(ecology.copy(department = "Physics"))),
            framesByTerm = mapOf("20242" to listOf(TimetableFrame(67, "Studio", true)), "20241" to listOf(TimetableFrame(19, "Studio", true)))
        )
        assertEquals(listOf("Arts", "Biology"), vm.departments.value.filter { it.isNotBlank() }.sorted())
        vm.getRefreshData(19, "20241", "Studio")
        settle()
        assertEquals(listOf("Physics"), vm.departments.value.filter { it.isNotBlank() })
    }

    @Test
    fun `학과와_검색어가_모두_있으면_두_조건의_교집합만_남는다`() = runTest(main.dispatcher) {
        val vm = open(catalog = listOf(botany, ecology.copy(department = "Arts"), pottery.copy(department = "Biology")))
        vm.updateDepartment("Biology")
        settle()
        assertEquals(setOf(41, 59), vm.lectures.value.map { it.id }.toSet())
        vm.updateSearchText("Field")
        settle()
        assertEquals(listOf(41), vm.lectures.value.map { it.id })
    }

    @Test
    fun `학과를_선택하면_그_학과의_강의만_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateDepartment("Biology")
        settle()
        assertEquals(setOf(41, 73), vm.lectures.value.map { it.id }.toSet())
    }

    @Test
    fun `학과를_다시_고르면_이전_학과가_아닌_새_학과의_강의만_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateDepartment("Biology")
        settle()
        assertEquals(setOf(41, 73), vm.lectures.value.map { it.id }.toSet())
        vm.updateDepartment("Arts")
        settle()
        assertEquals(listOf(59), vm.lectures.value.map { it.id })
    }

    @Test
    fun `학과_선택을_해제하면_모든_강의가_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        vm.updateDepartment("Arts")
        settle()
        vm.updateDepartment("")
        settle()
        assertEquals(setOf(41, 59, 73), vm.lectures.value.map { it.id }.toSet())
    }

    @Test
    fun `강의를_선택하면_시간이_다른_동명_분반도_미리_보여준다`() = runTest(main.dispatcher) {
        val vm = previewSections()
        val intervals = vm.state.value.etcClickedTimetableEvents.map { Triple(it.dayOfWeek, it.start, it.end) }
        assertEquals(listOf(Triple(DayOfWeek.THURSDAY, LocalTime.of(12, 0), LocalTime.of(13, 0))), intervals)
    }

    @Test
    fun `장소만_다르고_시간이_같은_동명_분반은_다른_시간_미리보기에_넣지_않는다`() = runTest(main.dispatcher) {
        val selected = pottery.copy(classTime = listOf(102, 103), place = "Kiln")
        val simultaneous = selected.copy(id = 86, place = "Courtyard")
        val alternative = selected.copy(id = 91, classTime = listOf(204, 205), place = "Gallery")
        val vm = open(initial = schedule(), catalog = listOf(selected, simultaneous, alternative, ecology.copy(classTime = listOf(306, 307))))
        select(vm, selected)
        assertEquals(listOf("59 TUESDAY 10:00–11:00"), previewKeys(vm.state.value.clickedTimetableEvents))
        assertEquals(listOf("91 WEDNESDAY 11:00–12:00"), previewKeys(vm.state.value.etcClickedTimetableEvents))
    }

    @Test
    fun `다른_강의를_누르면_이전_미리보기와_분반을_새_강의의_블록으로_교체한다`() = runTest(main.dispatcher) {
        val clayPeer = pottery.copy(id = 86, classTime = listOf(306, 307))
        val ecologyPeer = ecology.copy(id = 91, classTime = listOf(406, 407))
        val vm = open(catalog = listOf(botany, pottery, clayPeer, ecology, ecologyPeer))
        vm.updateSelectedLecture(pottery)
        vm.updateClickedTimetableEvents(pottery.toTimetableEvents())
        settle()
        assertEquals(listOf(DayOfWeek.THURSDAY), vm.state.value.etcClickedTimetableEvents.map { it.dayOfWeek })
        vm.updateSelectedLecture(ecology)
        vm.updateClickedTimetableEvents(ecology.toTimetableEvents())
        settle()
        val state = vm.state.value
        assertEquals(listOf(Triple(DayOfWeek.WEDNESDAY, LocalTime.of(11, 0), LocalTime.NOON)), state.clickedTimetableEvents.map { Triple(it.dayOfWeek, it.start, it.end) })
        assertEquals(listOf(Triple(DayOfWeek.FRIDAY, LocalTime.NOON, LocalTime.of(13, 0))), state.etcClickedTimetableEvents.map { Triple(it.dayOfWeek, it.start, it.end) })
        assertEquals(listOf(501), state.timetableEvents.map { it.id })
    }

    @Test
    fun `선택을_해제하면_선택한_분반과_다른_분반의_미리보기가_모두_사라진다`() = runTest(main.dispatcher) {
        val vm = previewSections()
        assertEquals(listOf(1, 1), vm.state.value.let { listOf(it.clickedTimetableEvents.size, it.etcClickedTimetableEvents.size) })
        vm.updateSelectedLecture(null)
        vm.updateClickedTimetableEvents(emptyList())
        settle()
        assertEquals(emptyList<Int>(), vm.state.value.let { (it.clickedTimetableEvents + it.etcClickedTimetableEvents).map { block -> block.id } })
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `분반을_미리_보는_것만으로는_등록되지_않는다`() = runTest(main.dispatcher) {
        val vm = previewSections()
        coVerify(exactly = 0) { add(any(), any()) }
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `미리보기는_같은_요일의_떨어진_수업_사이를_채우지_않는다`() = runTest(main.dispatcher) {
        val split = pottery.copy(classTime = listOf(102, 103, 106))
        val vm = open(catalog = listOf(split))
        select(vm, split)
        assertEquals(listOf("59 TUESDAY 10:00–11:00", "59 TUESDAY 12:00–12:30"), previewKeys(vm.state.value.clickedTimetableEvents))
        assertEquals(listOf(501), vm.state.value.timetableEvents.map { it.id })
    }

    @Test
    fun `동명이_강의_중_누른_블록의_등록_식별자로_상세를_연다`() = runTest(main.dispatcher) {
        val second = pottery.copy(name = "Field Botany", place = "Arboretum", professor = "Jin Park").toTimetableLecture().copy(id = 502)
        val namesakes = schedule(registeredBotany, second)
        val vm = open(initial = namesakes)
        select(vm, ecology)
        assertEquals(listOf(73), vm.state.value.clickedTimetableEvents.map { it.id })
        val tapped = namesakes.getTimetableEvents().single { it.id == 502 }
        vm.updateDetailLectures(tapped)
        settle()
        val details = requireNotNull(vm.state.value.detailLecture)
        assertEquals(BottomSheetUI.DETAIL, vm.state.value.bottomSheetUI)
        assertEquals(listOf(501, 502), vm.state.value.timetableEvents.map { it.id }.sorted())
        assertEquals(502, details.id)
        assertEquals("Jin Park", details.professor)
        assertEquals(listOf("Arboretum"), details.classInfos.map { it.classPlace })
    }

    @Test
    fun `동명_분반이_없으면_선택한_강의의_블록만_미리_보인다`() = runTest(main.dispatcher) {
        val vm = open()
        select(vm, pottery)
        assertEquals(listOf("59 TUESDAY 10:00–11:00"), previewKeys(vm.state.value.clickedTimetableEvents))
        assertEquals(emptyList<String>(), previewKeys(vm.state.value.etcClickedTimetableEvents))
    }

    @Test
    fun `동명_분반을_다시_고르면_선택한_분반과_나머지_모든_분반의_블록이_구분된다`() = runTest(main.dispatcher) {
        val a = pottery.copy(classTime = listOf(0, 102))
        val b = pottery.copy(id = 86, professor = "Jin", classTime = listOf(204, 306))
        val c = pottery.copy(id = 91, professor = "Han", classTime = listOf(108, 410))
        val vm = open(initial = schedule(), catalog = listOf(a, b, c, ecology))
        val first = listOf("59 MONDAY 09:00–09:30", "59 TUESDAY 10:00–10:30")
        val second = listOf("86 THURSDAY 12:00–12:30", "86 WEDNESDAY 11:00–11:30")
        val third = listOf("91 FRIDAY 14:00–14:30", "91 TUESDAY 13:00–13:30")
        select(vm, a)
        assertEquals(first, previewKeys(vm.state.value.clickedTimetableEvents))
        assertEquals(second + third, previewKeys(vm.state.value.etcClickedTimetableEvents))
        select(vm, b)
        assertEquals(second, previewKeys(vm.state.value.clickedTimetableEvents))
        assertEquals(first + third, previewKeys(vm.state.value.etcClickedTimetableEvents))
    }

    @Test
    fun `여러_블록으로_나뉜_수업의_뒤쪽_블록도_같은_등록_강의의_상세를_연다`() = runTest(main.dispatcher) {
        val split = botany.copy(classTime = listOf(0, 404), professor = "Jin", place = "Garden").toTimetableLecture().copy(id = 741)
        val vm = open(initial = schedule(registeredPottery, split))
        val events = vm.state.value.timetableEvents
        vm.updateDetailLectures(events.single { it.id == 502 })
        settle()
        assertEquals(502, vm.state.value.detailLecture?.id)
        vm.updateDetailLectures(events.single { it.dayOfWeek == DayOfWeek.FRIDAY })
        settle()
        val details = requireNotNull(vm.state.value.detailLecture)
        assertEquals(Triple(741, "Field Botany", "Jin"), Triple(details.id, details.classTitle, details.professor))
        assertEquals(listOf("Garden"), details.classInfos.map { it.classPlace })
    }

    private fun select(vm: TimetableViewModel, course: Lecture) {
        vm.updateSelectedLecture(course)
        vm.updateClickedTimetableEvents(course.toTimetableEvents())
        settle()
    }

    private fun previewKeys(events: List<TimetableEvent>) = events.map { "${it.id} ${it.dayOfWeek} ${it.start}–${it.end}" }.sorted()

    private fun TestScope.previewSections(): TimetableViewModel {
        val alternate = pottery.copy(id = 86, classTime = listOf(306, 307), place = "East hall")
        val vm = open(catalog = listOf(botany, pottery, alternate))
        vm.updateSelectedLecture(pottery)
        vm.updateClickedTimetableEvents(pottery.toTimetableEvents())
        settle()
        return vm
    }
}

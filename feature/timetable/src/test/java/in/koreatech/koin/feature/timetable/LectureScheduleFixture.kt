package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.model.timetable.response.Lecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableFrame
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLecture
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLectures
import `in`.koreatech.koin.domain.repository.TimetableRepository
import `in`.koreatech.koin.domain.usecase.timetable.AddTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableFrameLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetLecturesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetUserSemestersUseCase
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule

@OptIn(ExperimentalCoroutinesApi::class)
abstract class LectureScheduleFixture {
    @get:Rule
    val main = MainCoroutineRule()

    protected val botany = course(41, "Field Botany", "Biology", listOf(0, 1))
    protected val pottery = course(59, "Studio Ceramics", "Arts", listOf(102, 103))
    protected val ecology = course(73, "Field Ecology", "Biology", listOf(204, 205))
    protected val registeredBotany = botany.toTimetableLecture().copy(id = 501)
    protected val registeredPottery = pottery.toTimetableLecture().copy(id = 502)
    protected val registeredEcology = ecology.toTimetableLecture().copy(id = 503)
    protected val repository = mockk<TimetableRepository>()
    protected val add = mockk<AddTimetableLectureUseCase>()
    protected val removeFromFrame = mockk<DeleteTimetableFrameLectureUseCase>()
    protected val removeById = mockk<DeleteTimetableLectureUseCase>()
    private val listCourses = mockk<GetLecturesUseCase>()
    private val semesters = mockk<GetUserSemestersUseCase>()
    private val frames = mockk<GetTimetableFramesUseCase>()

    protected fun course(id: Int, title: String, department: String, slots: List<Int>) = Lecture(
        id = id,
        name = title,
        department = department,
        professor = "Nora Kim",
        place = "North hall",
        classTime = slots
    )

    protected fun schedule(vararg entries: TimetableLecture, frameId: Int = 67) =
        TimetableLectures(timetableFrameId = frameId, timetable = entries.toList(), grades = 0, totalGrades = 0)

    protected fun TestScope.open(
        initial: TimetableLectures = schedule(registeredBotany),
        terms: List<String> = listOf("20242"),
        catalog: List<Lecture> = listOf(botany, pottery, ecology),
        catalogsByTerm: Map<String, List<Lecture>> = emptyMap(),
        framesByTerm: Map<String, List<TimetableFrame>> = emptyMap()
    ): TimetableViewModel {
        every { semesters(false) } returns flowOf(terms)
        every { listCourses(any()) } answers { flowOf(catalogsByTerm.getOrDefault(firstArg(), catalog)) }
        val defaultFrames = listOf(TimetableFrame(19, "Second", false), TimetableFrame(67, "First", true))
        coEvery { frames(any()) } answers { flowOf(framesByTerm.getOrDefault(firstArg(), defaultFrames)) }
        coEvery { repository.getTimetableLectures(67) } returns Result.success(initial)
        coEvery { repository.getTimetableLectures(19) } returns Result.success(schedule(registeredPottery, frameId = 19))
        val vm = TimetableViewModel(listCourses, semesters, frames, add, removeById, removeFromFrame, repository)
        vm.updateIsAnonymous(false)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.lectures.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.departments.collect() }
        vm.getInitData()
        settle()
        return vm
    }

    protected fun settle() = main.scheduler.runCurrent()
}

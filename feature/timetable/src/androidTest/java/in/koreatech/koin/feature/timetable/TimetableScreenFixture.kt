package `in`.koreatech.koin.feature.timetable

import android.graphics.Bitmap
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.BottomSheetValue
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.rememberBottomSheetScaffoldState
import androidx.compose.material.rememberBottomSheetState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.viewModelScope
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.timetable.Season
import `in`.koreatech.koin.domain.model.timetable.Semester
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
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.state.CustomExtraContentState
import `in`.koreatech.koin.feature.timetable.view.TimetableBottomSheetContentMode
import `in`.koreatech.koin.feature.timetable.view.TimetableScreen
import `in`.koreatech.koin.feature.timetable.view.dialog.SelectDepartmentDialog
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Rule

abstract class TimetableScreenFixture {
    @get:Rule
    val compose = createComposeRule()

    protected val lab = Lecture(id = 41, name = "Wood Studio", professor = "Nora Kim", place = "North", department = "Arts", classTime = listOf(0, 1, 2, 3))
    protected val dye = lab.copy(id = 59, name = "Dye Study", professor = "Alan Park", place = "Garden", classTime = listOf(100, 101, 102, 103))
    protected val otherLab = lab.copy(id = 73, professor = "Jin Park", place = "East", classTime = listOf(200, 201, 202, 203))
    protected val registered = lab.toTimetableLecture().copy(id = 501)
    protected val second = otherLab.toTimetableLecture().copy(id = 802)
    protected val repo = mockk<TimetableRepository>()
    protected lateinit var vm: TimetableViewModel
    protected lateinit var layer: GraphicsLayer
    protected val taps = mutableListOf<TimetableEvent>()
    protected val adds = mutableListOf<Int>()
    protected val removes = mutableListOf<Int>()
    protected val deleted = mutableListOf<Int>()
    protected val searches = mutableListOf<String>()
    protected val places = mutableListOf<Pair<Int, String>>()
    protected val days = mutableListOf<CustomExtraContentState>()
    protected val starts = mutableListOf<Pair<Int, Boolean>>()
    protected val ends = mutableListOf<Pair<Int, Boolean>>()
    protected val names = mutableListOf<String>()
    protected var headers = 0
    protected var submits = 0
    protected val downloads = mutableListOf<Bitmap>()
    protected val display = mutableStateOf<List<TimetableEvent>?>(null)
    protected val selected = mutableStateOf<List<TimetableEvent>?>(null)
    protected val alternatives = mutableStateOf<List<TimetableEvent>?>(null)

    protected val posted = mutableListOf<Pair<Int, List<Lecture>>>()
    protected val postedCustom = mutableListOf<Pair<Int, List<Lecture>>>()
    protected val removed = mutableListOf<Pair<Int, Int>>()
    protected var afterAdd: TimetableLectures? = null
    protected var afterCustom: TimetableLectures? = null
    protected var afterRemoval: TimetableLectures? = null

    protected fun schedule(frameId: Int, vararg rows: TimetableLecture) =
        TimetableLectures(timetableFrameId = frameId, timetable = rows.toList(), grades = 0, totalGrades = 0)

    @OptIn(ExperimentalMaterialApi::class)
    protected fun show(
        expanded: Boolean = true,
        empty: Boolean = false,
        rows: List<TimetableLecture> = listOf(registered),
        catalog: List<Lecture> = listOf(lab, dye),
        summerRows: List<TimetableLecture> = emptyList()
    ) {
        every { repo.getUserSemesters() } returns flowOf(if (empty) emptyList() else listOf(Semester(2024, Season.Fall), Semester(2024, Season.Summer)))
        every { repo.getLectures(any()) } returns flowOf(catalog)
        every { repo.getTimetableFrames("20242") } returns flowOf(listOf(TimetableFrame(67, "First", true)))
        every { repo.getTimetableFrames("2024-여름") } returns flowOf(listOf(TimetableFrame(19, "Garden", true)))
        val schedules = mutableMapOf(
            67 to TimetableLectures(timetableFrameId = 67, timetable = rows, grades = 0, totalGrades = 0),
            19 to TimetableLectures(timetableFrameId = 19, timetable = summerRows, grades = 0, totalGrades = 0)
        )
        val repository = object : TimetableRepository by repo {
            override suspend fun getTimetableLectures(timetableFrameId: Int): Result<TimetableLectures> = Result.success(schedules.getValue(timetableFrameId))

            override suspend fun postTimetableLectures(frameId: Int, lectures: List<Lecture>): Result<TimetableLectures> {
                posted.add(frameId to lectures)
                return accept(frameId, afterAdd)
            }

            override suspend fun postTimetableCustomLectures(frameId: Int, lectures: List<Lecture>): Result<TimetableLectures> {
                postedCustom.add(frameId to lectures)
                return accept(frameId, afterCustom)
            }

            override suspend fun deleteTimetableFrameLecture(frameId: Int, lectureId: Int): Result<Unit> {
                removed.add(frameId to lectureId)
                return accept(frameId, afterRemoval).map { Unit }
            }

            private fun accept(frameId: Int, response: TimetableLectures?): Result<TimetableLectures> {
                val accepted = requireNotNull(response) { "Unscripted timetable mutation" }
                check(frameId == accepted.timetableFrameId)
                schedules[frameId] = accepted
                return Result.success(accepted)
            }
        }
        compose.runOnUiThread {
            vm = TimetableViewModel(
                GetLecturesUseCase(repository),
                GetUserSemestersUseCase(repository),
                GetTimetableFramesUseCase(repository),
                AddTimetableLectureUseCase(repository),
                DeleteTimetableLectureUseCase(repository),
                DeleteTimetableFrameLectureUseCase(repository),
                repository
            )
            vm.updateIsAnonymous(false)
            vm.getInitData()
        }
        compose.setContent {
            RebrandKoinTheme {
                val state by vm.state.collectAsState()
                val lectures by vm.lectures.collectAsState()
                val custom by vm.customContentState.collectAsState()
                val search by vm.searchEngineState.collectAsState()
                val dialogs by vm.dialogState.collectAsState()
                val departments by vm.departments.collectAsState()
                val sheet = rememberBottomSheetState(if (expanded) BottomSheetValue.Expanded else BottomSheetValue.Collapsed)
                val scaffold = rememberBottomSheetScaffoldState(bottomSheetState = sheet)
                layer = rememberGraphicsLayer()
                val scope = rememberCoroutineScope()
                DisposableEffect(vm) { onDispose { vm.viewModelScope.cancel() } }
                TimetableScreen(
                    range = state.range,
                    lectures = lectures,
                    detailLecture = state.detailLecture,
                    semesters = state.semesters,
                    currentSemester = state.currentSemester,
                    timetableName = state.timetableName,
                    customContents = custom,
                    selectedLecture = state.selectedLecture,
                    searchText = search.text,
                    bottomSheetContentMode = state.bottomSheetMode,
                    bottomSheetUI = state.bottomSheetUI,
                    sheetState = sheet,
                    sheetLazyListState = rememberLazyListState(),
                    scaffoldState = scaffold,
                    graphicsLayer = layer,
                    timetableEvents = display.value ?: state.timetableEvents,
                    clickedTimetableEvents = selected.value ?: state.clickedTimetableEvents,
                    etcClickedTimetableEvents = alternatives.value ?: state.etcClickedTimetableEvents,
                    onClickTimetableSchedule = { headers++ },
                    onClickDownloadTimetable = {
                        scope.launch { downloads.add(layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)) }
                    },
                    onClickAddLecture = {
                        adds.add(it.id)
                        vm.updateTimetableLectures(it)
                    },
                    onClickRemoveLecture = {
                        removes.add(it.id)
                        vm.removeTimetableLectures(it)
                    },
                    onClickLecture = vm::updateClickedTimetableEvents,
                    onSelectedLecture = vm::updateSelectedLecture,
                    onClickTimetableEvent = {
                        taps.add(it)
                        vm.updateDetailLectures(it)
                    },
                    onClickBottomSheetDetailDelete = { deleted.add(it.id) },
                    onClickSettingIcon = vm::updateIsSelectDepartmentDialogVisible,
                    onSearchTextChange = {
                        searches.add(it)
                        vm.updateSearchText(it)
                    },
                    onClickAddLectureMode = vm::updateTimetableBottomSheetMode,
                    onClickAddCustomLectureMode = { vm.updateTimetableBottomSheetMode(TimetableBottomSheetContentMode.CUSTOM) },
                    onClickBottomSheetComplete = {
                        submits++
                        vm.updateCustomContent()
                    },
                    onScheduleNameChange = {
                        names.add(it)
                        vm.updateScheduleTextChange(it)
                    },
                    onProfessorNameChange = vm::updateProfessorTextChange,
                    onExtraPlaceNameChange = { id, text ->
                        places.add(id to text)
                        vm.updateExtraPlaceByIdTextChange(id, text)
                    },
                    onDayOfWeekChange = {
                        days.add(it)
                        vm.updateDayOfWeekChange(it)
                    },
                    onClickStartTime = { row, requested -> starts.add(row.id to requested) },
                    onClickEndTime = { row, requested -> ends.add(row.id to requested) }
                )
                if (dialogs.isSelectDepartmentVisible) {
                    SelectDepartmentDialog(
                        department = search.department,
                        departments = departments,
                        onConfirm = vm::updateDepartment,
                        onDismiss = vm::updateIsSelectDepartmentDialogVisible
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    protected fun captured(): Bitmap = runBlocking { layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false) }
}

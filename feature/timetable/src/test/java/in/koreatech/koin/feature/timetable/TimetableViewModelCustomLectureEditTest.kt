package `in`.koreatech.koin.feature.timetable

import `in`.koreatech.koin.domain.repository.TimetableRepository
import `in`.koreatech.koin.domain.usecase.timetable.AddTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableFrameLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.DeleteTimetableLectureUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetLecturesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetTimetableFramesUseCase
import `in`.koreatech.koin.domain.usecase.timetable.GetUserSemestersUseCase
import `in`.koreatech.koin.feature.timetable.viewmodel.TimetableViewModel
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TimetableViewModelCustomLectureEditTest {
    @get:Rule
    val main = MainCoroutineRule()

    @Test
    fun `두_번째_행의_장소를_수정하면_그_행에_새_장소가_남는다`() = assertEquals("Greenhouse", editSecondPlace()[1].place)

    @Test
    fun `두_번째_행의_장소를_수정해도_첫_번째_장소는_유지된다`() = assertEquals("Atrium", editSecondPlace()[0].place)

    @Test
    fun `첫_행의_장소를_수정해도_다음_행의_장소는_유지된다`() {
        val vm = viewModel()
        vm.addCustomExtraContent()
        val rows = vm.customContentState.value.data
        vm.updateExtraPlaceByIdTextChange(rows[1].id, "Atrium")
        vm.updateExtraPlaceByIdTextChange(rows[0].id, "Greenhouse")
        assertEquals(listOf("Greenhouse", "Atrium"), vm.customContentState.value.data.map { it.place })
    }

    @Test
    fun `중간_행을_교체해도_기존_식별자로_그_수업만_수정한다`() {
        val vm = viewModel()
        vm.addCustomExtraContent()
        vm.addCustomExtraContent()
        val (first, middle, last) = vm.customContentState.value.data
        vm.updateExtraPlaceByIdTextChange(first.id, "Kiln")
        vm.updateExtraPlaceByIdTextChange(last.id, "Studio")
        vm.removeCustomExtraContent(middle.id)
        vm.addCustomExtraContent()
        vm.updateExtraPlaceByIdTextChange(vm.customContentState.value.data.last().id, "Garden")
        vm.updateExtraPlaceByIdTextChange(last.id, "Gallery")
        assertEquals(listOf("Kiln", "Gallery", "Garden"), vm.customContentState.value.data.map { it.place })
    }

    private fun viewModel() = mockk<TimetableRepository>().let { repository ->
        TimetableViewModel(
            GetLecturesUseCase(repository),
            GetUserSemestersUseCase(repository),
            GetTimetableFramesUseCase(repository),
            AddTimetableLectureUseCase(repository),
            DeleteTimetableLectureUseCase(repository),
            DeleteTimetableFrameLectureUseCase(repository),
            repository
        )
    }

    private fun editSecondPlace() = viewModel().let { viewModel ->
        viewModel.addCustomExtraContent()
        val rows = viewModel.customContentState.value.data
        viewModel.updateExtraPlaceByIdTextChange(rows[0].id, "Atrium")
        viewModel.updateExtraPlaceByIdTextChange(rows[1].id, "Greenhouse")
        viewModel.customContentState.value.data
    }
}

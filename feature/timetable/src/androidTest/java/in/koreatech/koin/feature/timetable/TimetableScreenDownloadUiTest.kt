package `in`.koreatech.koin.feature.timetable

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import `in`.koreatech.koin.feature.timetable.model.TimetableColor
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.utils.getTimetableEvents
import `in`.koreatech.koin.feature.timetable.utils.toTimetableEvents
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableScreenDownloadUiTest : TimetableScreenFixture() {
    @Test
    fun `시간표_화면에는_선택한_강의와_다른_분반이_각각_보이지만_저장용_격자에는_둘_다_없다`() {
        show(expanded = false)
        val registeredOnly = captured()
        val block = listOf(preview(59, DayOfWeek.TUESDAY))
        compose.runOnIdle { selected.value = block }
        val neutral = clearSelectionAndCapture()
        compose.runOnIdle { selected.value = block }
        val selectedOnly = visible()
        assertFalse(neutral.sameAs(selectedOnly))
        compose.runOnIdle { alternatives.value = listOf(preview(73, DayOfWeek.THURSDAY)) }
        val both = visible()
        assertFalse(selectedOnly.sameAs(both))
        assertTrue(registeredOnly.sameAs(captured()))
        compose.runOnIdle { selected.value = emptyList() }
        val alternateOnly = visible()
        assertFalse(both.sameAs(alternateOnly))
        compose.runOnIdle { alternatives.value = emptyList() }
        val restored = visible()
        assertFalse(alternateOnly.sameAs(restored))
        assertTrue(neutral.sameAs(restored))
        compose.runOnIdle { display.value = emptyList() }
        compose.waitForIdle()
        assertFalse(registeredOnly.sameAs(captured()))
    }

    @Test
    fun `같은_블록도_선택한_강의는_실선이고_다른_분반은_점선이다`() {
        show(expanded = false)
        val block = listOf(preview(59, DayOfWeek.TUESDAY))
        compose.runOnIdle { selected.value = block }
        val picked = visible()
        val neutral = clearSelectionAndCapture()
        compose.runOnIdle { alternatives.value = block }
        val peer = visible()
        val solid = edgeProfiles(neutral, picked)
        val dashed = edgeProfiles(neutral, peer)
        assertTrue("선택 블록의 테두리는 중간에 끊기면 안 된다", solid.any { it.all { ink -> ink } })
        assertTrue(
            "다른 분반의 테두리에는 선과 빈틈이 반복되어야 한다",
            dashed.any { line ->
                (1 until line.size).count { line[it - 1] != line[it] } >= 3
            }
        )
    }

    private fun changedBounds(before: Bitmap, after: Bitmap): android.graphics.Rect {
        val bounds = android.graphics.Rect()
        val a = IntArray(before.width)
        val b = IntArray(before.width)
        for (y in 0 until before.height) {
            before.getPixels(a, 0, a.size, 0, y, a.size, 1)
            after.getPixels(b, 0, b.size, 0, y, b.size, 1)
            for (x in a.indices) if (a[x] != b[x]) bounds.union(x, y, x + 1, y + 1)
        }
        assertFalse("미리보기 블록이 실제 화면에 보여야 한다", bounds.isEmpty)
        return bounds
    }

    private fun edgeProfiles(neutral: Bitmap, image: Bitmap): List<BooleanArray> {
        val bounds = changedBounds(neutral, image)
        val width = (bounds.width() / 12).coerceAtLeast(1)
        val firstY = bounds.centerY()
        val height = (bounds.height() * 3 / 8).coerceAtLeast(1)
        return (bounds.right - width until bounds.right).map { x ->
            BooleanArray(height) { index ->
                val y = firstY + index
                image.getPixel(x, y) != neutral.getPixel(x, y)
            }
        }
    }

    private fun clearSelectionAndCapture(): Bitmap {
        compose.runOnIdle { selected.value = emptyList() }
        return visible()
    }

    @Test
    fun `시간표_화면의_다운로드를_한_번_누르면_미리보기_없는_현재_격자를_받는다`() {
        show(expanded = false)
        val expected = captured()
        compose.runOnIdle {
            selected.value = listOf(preview(59, DayOfWeek.TUESDAY))
            alternatives.value = listOf(preview(73, DayOfWeek.THURSDAY))
        }
        compose.onNodeWithText("시간표 다운로드").performClick()
        compose.waitUntil { downloads.isNotEmpty() }
        val image = compose.runOnIdle {
            assertEquals(1, downloads.size)
            downloads.single()
        }
        assertTrue(expected.sameAs(image))
        compose.runOnIdle { display.value = emptyList() }
        compose.waitForIdle()
        assertFalse(captured().sameAs(image))
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun `다른_학기의_시간표를_열어_다운로드하면_이전_시간표가_아닌_새_등록_강의만_파일에_남는다`() {
        val alternate = dye.copy(id = 87, classTime = listOf(300, 301, 302, 303))
        show(expanded = false, catalog = listOf(lab, dye, alternate), summerRows = listOf(second))
        val expected = reference(schedule(19, second).getTimetableEvents())
        val previous = captured()
        compose.runOnIdle { vm.getRefreshData(19, "2024-여름", "Garden") }
        compose.onNodeWithText("2024년 여름학기 / Garden").assertExists()
        val noPreview = visible()
        compose.runOnIdle {
            vm.updateSelectedLecture(dye)
            vm.updateClickedTimetableEvents(dye.toTimetableEvents())
        }
        compose.runOnIdle {
            assertEquals(listOf(802), vm.state.value.timetableEvents.map { it.id })
            assertEquals(listOf(59), vm.state.value.clickedTimetableEvents.map { it.id })
            assertEquals(listOf(87), vm.state.value.etcClickedTimetableEvents.map { it.id })
        }
        assertFalse(noPreview.sameAs(visible()))
        assertStoredGrid(expected, previous)
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun `등록_강의를_삭제한_뒤_다운로드한_파일은_남은_강의만_보여준다`() {
        show(expanded = false, rows = listOf(registered, second))
        val expected = reference(schedule(67, second).getTimetableEvents())
        val previous = captured()
        afterRemoval = schedule(67, second)
        compose.runOnIdle { vm.removeTimetableLectures(lab) }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(listOf(67 to 41), removed)
            assertEquals(listOf(802), vm.state.value.timetableLectures.timetable.map { it.id })
        }
        assertStoredGrid(expected, previous)
    }

    private fun reference(events: List<TimetableEvent>): Bitmap {
        compose.runOnIdle { display.value = events }
        compose.waitForIdle()
        val image = captured()
        compose.runOnIdle { display.value = null }
        compose.waitForIdle()
        return image
    }

    private fun assertStoredGrid(expected: Bitmap, previous: Bitmap) {
        val signal = pixelDifference(expected, previous)
        assertTrue(signal > 0)
        compose.onNodeWithText("시간표 다운로드").performClick()
        compose.waitUntil { downloads.isNotEmpty() }
        val image = compose.runOnIdle { downloads.single() }
        withStoredTimetableImage(image) { decoded ->
            assertTrue(pixelDifference(expected, decoded) < signal / 4)
            assertTrue(pixelDifference(previous, decoded) > signal / 2)
        }
    }

    private fun visible(): Bitmap = compose.onRoot().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)

    private fun preview(id: Int, day: DayOfWeek) = TimetableEvent(
        id = id,
        lectureId = id,
        name = "Dye Study",
        place = "Shop",
        color = TimetableColor(Color.Blue, Color.Cyan),
        dayOfWeek = day,
        start = LocalTime.of(10, 0),
        end = LocalTime.NOON
    )
}

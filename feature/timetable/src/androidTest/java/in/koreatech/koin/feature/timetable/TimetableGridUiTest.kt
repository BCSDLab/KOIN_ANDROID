package `in`.koreatech.koin.feature.timetable

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.component.TimetableDownloadBox
import `in`.koreatech.koin.feature.timetable.model.TimetableColor
import `in`.koreatech.koin.feature.timetable.model.TimetableEvent
import `in`.koreatech.koin.feature.timetable.section.TimetableContent
import `in`.koreatech.koin.feature.timetable.view.Timetable
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableGridUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val registered = event(501, "Glass", "Kiln", DayOfWeek.MONDAY, Color.Blue)
    private val other = event(502, "Wood", "Shop", DayOfWeek.THURSDAY, Color.Red)
    private val saved = mutableStateOf(emptyList<TimetableEvent>())
    private val preview = mutableStateOf(emptyList<TimetableEvent>())
    private val alternates = mutableStateOf(emptyList<TimetableEvent>())
    private lateinit var export: GraphicsLayer

    @Test
    fun `긴_등록_강의_블록은_강의명을_표시한다`() {
        showContent()
        compose.onNodeWithText("Glass").assertIsDisplayed()
    }

    @Test
    fun `긴_등록_강의_블록은_강의실을_표시한다`() {
        showContent()
        compose.onNodeWithText("Kiln").assertIsDisplayed()
    }

    @Test
    fun `등록된_블록을_누르면_그_블록의_등록_식별자를_전달한다`() {
        val tapped = mutableListOf<Int>()
        showContent { tapped.add(it.id) }
        compose.onNodeWithText("Wood").performClick()
        compose.runOnIdle { assertEquals(listOf(502), tapped) }
    }

    @Test
    fun `화면에만_미리_보이는_강의는_저장용_시간표에_그리지_않는다`() = checkPreviewExcluded(alternate = false)

    @Test
    fun `같은_이름의_다른_분반_미리보기도_저장용_시간표에서는_제외한다`() = checkPreviewExcluded(alternate = true)

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun `등록_강의가_있는_시간표를_저장하고_다시_열면_실제_격자와_블록이_보존된다`() {
        showExport()
        val blank = exported()
        compose.runOnIdle { saved.value = listOf(registered, other) }
        val source = exported()
        val registrationSignal = pixelDifference(blank, source)
        assertTrue("등록된 강의가 빈 격자와 구별돼야 한다", registrationSignal > 0)
        withStoredTimetableImage(source) { image ->
            assertTrue("저장된 이미지는 등록된 시간표와 같아야 한다", pixelDifference(source, image) < registrationSignal / 4)
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun `미리보기만_있는_시간표를_다운로드하면_등록이_없는_격자_이미지를_다시_열_수_있다`() {
        val clicked = CompletableDeferred<Bitmap>()
        showExport(clicked)
        val empty = exported()
        val screen = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.runOnIdle { preview.value = listOf(other) }
        assertFalse(screen.sameAs(compose.onRoot().captureToImage().asAndroidBitmap()))
        compose.onNodeWithText("시간표 다운로드").performClick()
        val downloaded = runBlocking { withTimeout(5_000) { clicked.await() } }
        compose.runOnIdle {
            saved.value = listOf(other)
            preview.value = emptyList()
        }
        val visibleBlockSignal = pixelDifference(empty, exported())
        assertTrue(visibleBlockSignal > 0)
        withStoredTimetableImage(downloaded) { decoded ->
            assertTrue("격자의 눈금까지 저장되어야 한다", hasInk(decoded))
            assertTrue(pixelDifference(empty, decoded) < visibleBlockSignal / 4)
        }
    }

    @Test
    fun `시간표를_바꾼_뒤_저장하는_격자에는_새_시간표의_등록_블록만_남는다`() {
        saved.value = listOf(other)
        showExport()
        val targetOnly = exported()
        compose.runOnIdle {
            saved.value = listOf(registered)
            preview.value = listOf(event(703, "Drawing", "Hall", DayOfWeek.TUESDAY, Color.Green))
        }
        assertFalse(targetOnly.sameAs(exported()))
        compose.runOnIdle { saved.value = listOf(other) }
        assertTrue(targetOnly.sameAs(exported()))
    }

    @Test
    fun `등록_블록을_하나_삭제하면_저장용_격자에는_나머지_블록만_남는다`() {
        saved.value = listOf(registered)
        showExport()
        val survivorOnly = exported()
        compose.runOnIdle { saved.value = listOf(registered, other) }
        assertFalse(survivorOnly.sameAs(exported()))
        compose.runOnIdle { saved.value = listOf(registered) }
        assertTrue(survivorOnly.sameAs(exported()))
    }

    private fun hasInk(bitmap: Bitmap): Boolean {
        val row = IntArray(bitmap.width)
        val first = bitmap.getPixel(0, 0)
        for (y in 0 until bitmap.height) {
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            if (row.any { it != first }) return true
        }
        return false
    }

    private fun checkPreviewExcluded(alternate: Boolean) {
        val candidate = event(703, "Glass", "Shop", DayOfWeek.THURSDAY, Color.Red)
        saved.value = listOf(registered)
        if (alternate) preview.value = listOf(event(702, "Glass", "Hall", DayOfWeek.TUESDAY, Color.Green))
        showExport()
        val baseline = exported()
        val beforePreview = compose.onRoot().captureToImage().asAndroidBitmap()
        val active = if (alternate) alternates else preview
        compose.runOnIdle { active.value = listOf(candidate) }
        val duringPreview = exported()
        assertFalse("미리보기가 실제 화면에 표시돼야 한다", beforePreview.sameAs(compose.onRoot().captureToImage().asAndroidBitmap()))
        assertTrue("미리보기는 저장할 이미지에 들어가지 않는다", baseline.sameAs(duringPreview))
        compose.runOnIdle {
            saved.value = listOf(registered, candidate)
            active.value = emptyList()
        }
        assertFalse("같은 강의를 등록한 뒤에는 저장할 이미지가 달라져야 한다", baseline.sameAs(exported()))
    }

    private fun showExport(download: CompletableDeferred<Bitmap>? = null) = compose.setContent {
        RebrandKoinTheme {
            export = rememberGraphicsLayer()
            val scope = rememberCoroutineScope()
            Column {
                Timetable(
                    range = 9,
                    events = saved.value,
                    graphicsLayer = export,
                    modifier = Modifier.size(320.dp, 420.dp),
                    clickEvent = preview.value,
                    etcClickEvent = alternates.value
                )
                if (download != null) {
                    TimetableDownloadBox(onClick = {
                        scope.launch { download.complete(export.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)) }
                    })
                }
            }
        }
    }

    private fun exported(): Bitmap {
        compose.waitForIdle()
        return runBlocking { export.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false) }
    }

    private fun showContent(onTap: (TimetableEvent) -> Unit = {}) = compose.setContent {
        RebrandKoinTheme { TimetableContent(range = 9, events = listOf(registered, other), onEventClick = onTap) }
    }

    private fun event(id: Int, name: String, place: String, day: DayOfWeek, color: Color) = TimetableEvent(
        id = id,
        lectureId = id - 400,
        name = name,
        place = place,
        dayOfWeek = day,
        color = TimetableColor(header = color, content = color),
        start = LocalTime.of(10, 0),
        end = LocalTime.of(12, 30)
    )
}

internal fun pixelDifference(left: Bitmap, right: Bitmap): Long {
    assertEquals(left.width to left.height, right.width to right.height)
    val a = IntArray(left.width)
    val b = IntArray(left.width)
    var error = 0L
    for (y in 0 until left.height) {
        left.getPixels(a, 0, a.size, 0, y, a.size, 1)
        right.getPixels(b, 0, b.size, 0, y, b.size, 1)
        for (x in a.indices) {
            for (shift in 0..24 step 8) error += abs(((a[x] ushr shift) and 255) - ((b[x] ushr shift) and 255))
        }
    }
    return error
}

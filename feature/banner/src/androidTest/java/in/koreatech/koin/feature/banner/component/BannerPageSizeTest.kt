package `in`.koreatech.koin.feature.banner.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BannerPageSizeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun positiveWidthPagesFillTheViewport() {
        var viewportWidth = 0
        val pageWidths = mutableMapOf<Int, Int>()
        lateinit var state: PagerState

        compose.setContent {
            state = rememberPagerState(initialPage = Int.MAX_VALUE / 2) { Int.MAX_VALUE }
            Box(Modifier.width(240.dp).height(100.dp)) {
                HorizontalPager(
                    state = state,
                    pageSize = BannerPageSize,
                    modifier = Modifier.fillMaxSize().onSizeChanged { viewportWidth = it.width }
                ) { page ->
                    Text(
                        text = page.toString(),
                        modifier = Modifier.fillMaxSize().onSizeChanged { pageWidths[page] = it.width }
                    )
                }
            }
        }

        compose.runOnIdle {
            assertTrue(viewportWidth > 0)
            assertEquals(viewportWidth, pageWidths[state.currentPage])
            assertEquals(viewportWidth, state.layoutInfo.pageSize)
        }
    }

    @Test
    fun zeroWidthHasBoundedCompositionAndCanResumeScrolling() {
        val width = mutableStateOf(0.dp)
        val activePages = mutableSetOf<Int>()
        lateinit var state: PagerState
        lateinit var scope: CoroutineScope
        var startingPage = 0

        compose.setContent {
            state = rememberPagerState(initialPage = Int.MAX_VALUE / 2) { Int.MAX_VALUE }
            scope = rememberCoroutineScope()
            Box(Modifier.width(width.value).height(100.dp)) {
                HorizontalPager(
                    state = state,
                    pageSize = BannerPageSize,
                    modifier = Modifier.fillMaxSize().testTag("pager")
                ) { page ->
                    DisposableEffect(page) {
                        activePages.add(page)
                        onDispose { activePages.remove(page) }
                    }
                    Text(page.toString(), Modifier.fillMaxSize())
                }
            }
        }

        compose.runOnIdle {
            assertEquals(1, state.layoutInfo.pageSize)
            assertTrue(activePages.isNotEmpty())
            assertTrue(activePages.size < 20)
            startingPage = state.currentPage
            width.value = 240.dp
        }

        compose.runOnIdle {
            assertEquals(startingPage, state.currentPage)
            assertTrue(state.layoutInfo.pageSize > 1)
        }
        compose.onNodeWithTag("pager").performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertEquals(startingPage + 1, state.currentPage)
            assertTrue(activePages.size < 20)
            scope.launch { state.animateScrollToPage(startingPage + 2) }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(startingPage + 2, state.currentPage)
            assertTrue(!state.isScrollInProgress)
            width.value = 0.dp
        }
        compose.runOnIdle {
            assertEquals(startingPage + 2, state.currentPage)
            assertEquals(1, state.layoutInfo.pageSize)
            assertTrue(activePages.size < 20)
        }
    }
}

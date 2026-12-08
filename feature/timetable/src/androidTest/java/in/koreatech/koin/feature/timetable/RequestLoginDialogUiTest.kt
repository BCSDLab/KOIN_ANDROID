package `in`.koreatech.koin.feature.timetable

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.timetable.view.dialog.RequestLoginDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RequestLoginDialogUiTest {
    @get:Rule
    val compose = createComposeRule()

    private var confirmations = 0

    @Test
    fun `취소를_누르면_로그인을_요청하지_않고_안내만_닫힌다`() {
        show()
        compose.onNodeWithText("취소").assertIsDisplayed().performClick()
        compose.onNodeWithText("로그인하기").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, confirmations) }
    }

    @Test
    fun `로그인하기를_누르면_로그인을_한_번_요청한다`() {
        show()
        compose.onNodeWithText("로그인하기").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, confirmations) }
    }

    private fun show() = compose.setContent {
        var visible by remember { mutableStateOf(true) }
        RebrandKoinTheme {
            if (visible) RequestLoginDialog(onConfirm = { confirmations++ }, onDismiss = { visible = it })
        }
    }
}

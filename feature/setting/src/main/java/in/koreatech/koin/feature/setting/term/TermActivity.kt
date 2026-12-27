package `in`.koreatech.koin.feature.setting.term

import android.os.Bundle
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import `in`.koreatech.koin.core.activity.ActivityBase
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.designsystem.util.enableEdgeToEdgeWithLightStatusBar
import `in`.koreatech.koin.core.navigation.utils.EXTRA_TERM_TYPE
import `in`.koreatech.koin.feature.setting.model.termTypeOf
import `in`.koreatech.koin.feature.setting.model.toNameRes

@AndroidEntryPoint
class TermActivity : ActivityBase() {
    override val screenTitle: String
        get() = termTypeOf(intent.getStringExtra(EXTRA_TERM_TYPE))
            ?.let { getString(it.toNameRes()) }
            .orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeWithLightStatusBar()
        super.onCreate(savedInstanceState)

        setContent {
            RebrandKoinTheme {
                TermScreen(
                    onBackClick = { onBackPressedDispatcher.onBackPressed() }
                )
            }
        }
    }
}

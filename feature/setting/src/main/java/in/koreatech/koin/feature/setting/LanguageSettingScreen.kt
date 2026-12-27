package `in`.koreatech.koin.feature.setting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.feature.setting.component.LanguageItem
import `in`.koreatech.koin.feature.setting.model.toNameRes
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSettingScreen(
    selectedLanguage: AppLanguage?,
    enabled: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val languages = remember { AppLanguage.entries.toImmutableList() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RebrandKoinTheme.colors.neutral0,
        topBar = {
            KoinTopAppBar2(
                title = {
                    Text(
                        text = stringResource(R.string.setting_language_appbar_title),
                        style = RebrandKoinTheme.typography.medium16
                    )
                },
                onNavigationIconClick = onBackClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            languages.forEach { language ->
                LanguageItem(
                    name = stringResource(language.toNameRes()),
                    selected = language == selectedLanguage,
                    enabled = enabled,
                    onClick = { onLanguageSelected(language) }
                )
            }
        }
    }
}

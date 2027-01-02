package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.setting.R
import `in`.koreatech.koin.feature.setting.model.VersionState

@Composable
fun SettingVersionItem(
    versionState: VersionState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RebrandKoinTheme.colors.neutral0)
            .clickable(onClick = onClick)
            .bottomBorder(RebrandKoinTheme.colors.neutral100)
            .heightIn(min = 58.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.setting_item_app_version),
            style = RebrandKoinTheme.typography.regular16,
            color = RebrandKoinTheme.colors.neutral800
        )

        when (versionState) {
            is VersionState.Latest -> VersionColumn(
                currentVersion = versionState.currentVersion,
                description = stringResource(R.string.setting_app_version_is_latest),
                descriptionColor = RebrandKoinTheme.colors.neutral500
            )

            is VersionState.Outdated -> VersionColumn(
                currentVersion = versionState.currentVersion,
                description = stringResource(
                    R.string.setting_app_version_display_latest,
                    versionState.latestVersion
                ),
                descriptionColor = RebrandKoinTheme.colors.primary500
            )

            VersionState.Init,
            VersionState.Failure -> Unit
        }
    }
}

@Composable
private fun VersionColumn(
    currentVersion: String,
    description: String,
    descriptionColor: Color
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = currentVersion,
            style = RebrandKoinTheme.typography.regular14,
            color = RebrandKoinTheme.colors.neutral800
        )
        Text(
            text = description,
            style = RebrandKoinTheme.typography.regular12,
            color = descriptionColor
        )
    }
}

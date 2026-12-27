package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.setting.R

@Composable
fun SettingItem(
    text: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    showArrow: Boolean = false,
    dividerColor: Color = RebrandKoinTheme.colors.neutral100,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RebrandKoinTheme.colors.neutral0)
            .clickable(onClick = onClick)
            .bottomBorder(dividerColor)
            .heightIn(min = 58.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = RebrandKoinTheme.typography.regular16,
            color = RebrandKoinTheme.colors.neutral800
        )

        if (showArrow || trailingText != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trailingText?.let {
                    Text(
                        text = it,
                        style = RebrandKoinTheme.typography.regular16,
                        color = RebrandKoinTheme.colors.neutral500
                    )
                }
                if (showArrow) {
                    Box(
                        modifier = Modifier.size(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_setting_arrow_forward),
                            contentDescription = null,
                            tint = RebrandKoinTheme.colors.neutral500
                        )
                    }
                }
            }
        }
    }
}

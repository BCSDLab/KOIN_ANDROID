package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme

// Description color from the Figma US notification setting frames (#8E8E8E, not in the theme palette).
private val DescriptionColor = Color(0xFF8E8E8E)
private val ItemPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
private val SubItemPadding = PaddingValues(start = 32.dp, top = 16.dp, end = 24.dp, bottom = 16.dp)

@Composable
fun NotificationToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RebrandKoinTheme.colors.neutral0)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .bottomBorder(RebrandKoinTheme.colors.neutral100)
            .padding(ItemPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = RebrandKoinTheme.typography.regular16,
                color = RebrandKoinTheme.colors.neutral800
            )
            SettingSwitch(checked = checked)
        }
        Text(
            text = description,
            style = RebrandKoinTheme.typography.regular13,
            color = DescriptionColor
        )
    }
}

@Composable
fun NotificationSubToggleItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RebrandKoinTheme.colors.neutral0)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .bottomBorder(RebrandKoinTheme.colors.neutral100)
            .padding(SubItemPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = RebrandKoinTheme.typography.regular16,
            color = RebrandKoinTheme.colors.neutral600
        )
        SettingSwitch(checked = checked)
    }
}

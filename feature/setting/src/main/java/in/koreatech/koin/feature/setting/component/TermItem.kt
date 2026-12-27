package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme

private val HeaderPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
private val IndexPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp)
private val ContentTitlePadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp)
private val ContentBodyPadding = PaddingValues(horizontal = 26.dp, vertical = 16.dp)

@Composable
fun TermHeaderItem(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(RebrandKoinTheme.colors.neutral0)
            .bottomBorder(RebrandKoinTheme.colors.neutral100)
            .padding(HeaderPadding)
    ) {
        Text(
            text = text,
            style = RebrandKoinTheme.typography.regular16,
            color = RebrandKoinTheme.colors.neutral800
        )
    }
}

@Composable
fun TermIndexItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .background(RebrandKoinTheme.colors.neutral0)
            .clickable(onClick = onClick)
            .bottomBorder(RebrandKoinTheme.colors.neutral100)
            .padding(IndexPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = RebrandKoinTheme.typography.regular14,
            color = RebrandKoinTheme.colors.neutral800
        )
    }
}

@Composable
fun TermContentItem(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = RebrandKoinTheme.typography.bold15,
            color = RebrandKoinTheme.colors.neutral800,
            modifier = Modifier
                .fillMaxWidth()
                .bottomBorder(RebrandKoinTheme.colors.neutral100)
                .padding(ContentTitlePadding)
        )
        Text(
            text = body,
            style = RebrandKoinTheme.typography.regular12,
            color = RebrandKoinTheme.colors.neutral800,
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentBodyPadding)
        )
    }
}

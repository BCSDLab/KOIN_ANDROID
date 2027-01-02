package `in`.koreatech.koin.feature.setting.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.setting.R

private val HeaderPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
private val IndexPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp)
private val ContentTitlePadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp)
private val ContentBodyPadding = PaddingValues(horizontal = 26.dp, vertical = 16.dp)

// Scaffold already adds a 16dp margin around the FAB; these extras bring it to the old screen's 24dp / 38dp.
private val ScrollToTopButtonEndPadding = 8.dp
private val ScrollToTopButtonBottomPadding = 22.dp

@Composable
fun TermScrollToTopButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(end = ScrollToTopButtonEndPadding, bottom = ScrollToTopButtonBottomPadding)
            .size(40.dp)
            .clip(CircleShape)
            .background(RebrandKoinTheme.colors.neutral0)
            .border(
                width = 1.dp,
                color = RebrandKoinTheme.colors.neutral300,
                shape = CircleShape
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_setting_arrow_up),
            contentDescription = stringResource(R.string.setting_term_scroll_to_top),
            tint = Color.Unspecified
        )
    }
}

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

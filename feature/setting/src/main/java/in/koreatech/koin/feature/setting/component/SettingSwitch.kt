package `in`.koreatech.koin.feature.setting.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme

// Layout box in Figma is 40x16, but the drawn track has a 3dp stroke, so it renders 46x22.
private val LayoutWidth = 40.dp
private val LayoutHeight = 16.dp
private val TrackWidth = 46.dp
private val TrackHeight = 22.dp
private val ThumbSize = 16.dp
private val ThumbPadding = 3.dp
private const val ANIMATION_DURATION_MILLIS = 250

@Composable
fun SettingSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) TrackWidth - ThumbSize - ThumbPadding * 2 else 0.dp,
        animationSpec = tween(durationMillis = ANIMATION_DURATION_MILLIS),
        label = "settingSwitchThumbOffset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            RebrandKoinTheme.colors.primary500
        } else {
            RebrandKoinTheme.colors.neutral300
        },
        animationSpec = tween(durationMillis = ANIMATION_DURATION_MILLIS),
        label = "settingSwitchTrackColor"
    )

    Box(
        modifier = modifier.size(width = LayoutWidth, height = LayoutHeight),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .requiredSize(width = TrackWidth, height = TrackHeight)
                .clip(CircleShape)
                .background(trackColor)
                .padding(ThumbPadding)
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
                    .size(ThumbSize)
                    .background(
                        color = RebrandKoinTheme.colors.neutral0,
                        shape = CircleShape
                    )
            )
        }
    }
}

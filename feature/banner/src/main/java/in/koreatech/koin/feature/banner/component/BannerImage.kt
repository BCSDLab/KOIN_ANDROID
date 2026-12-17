package `in`.koreatech.koin.feature.banner.component

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import `in`.koreatech.koin.core.analytics.BannerAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventCategory
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.designsystem.noRippleClickable
import `in`.koreatech.koin.core.designsystem.theme.KoinTheme
import `in`.koreatech.koin.core.toast.ToastUtil
import `in`.koreatech.koin.core.util.KoinCoilImageLoader
import `in`.koreatech.koin.domain.constant.KOIN_PLAYSTORE_URL
import `in`.koreatech.koin.feature.banner.BANNER_AUTO_SCROLL_MILLISECONDS
import `in`.koreatech.koin.feature.banner.R
import `in`.koreatech.koin.feature.banner.model.LocalBanner
import `in`.koreatech.koin.feature.banner.util.ImageUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield

object BannerPageSize : PageSize {
    override fun Density.calculateMainAxisPageSize(availableSpace: Int, pageSpacing: Int): Int =
        availableSpace.coerceAtLeast(1)
}

@Composable
fun BannerImage(
    bannerList: ImmutableList<LocalBanner>,
    currentKoinVersion: Int,
    modifier: Modifier = Modifier,
    dismiss: () -> Unit = {},
    onBannerIndexChange: (Int) -> Unit = {}
) {
    BoxWithConstraints(modifier = modifier) {
        val bannerCount = bannerList.size
        if (constraints.maxWidth > 0 && bannerCount > 0) {
            key(bannerCount) {
                BannerPager(bannerList, currentKoinVersion, dismiss, onBannerIndexChange)
            }
        }
    }
}

@Composable
private fun BannerPager(
    bannerList: ImmutableList<LocalBanner>,
    currentKoinVersion: Int,
    dismiss: () -> Unit,
    onBannerIndexChange: (Int) -> Unit
) {
    val bannerCount = bannerList.size
    val looping = bannerCount > 1
    // Duplicate the end pages so the user can swipe past either edge.
    val firstPage = if (looping) 1 else 0
    val pagerState = rememberPagerState(initialPage = firstPage) {
        if (looping) bannerCount + 2 else 1
    }
    val bannerIndex = (pagerState.currentPage - firstPage).mod(bannerCount)

    if (looping) {
        LoopBannerPager(pagerState, bannerCount)
    }
    LaunchedEffect(bannerIndex) {
        onBannerIndexChange(bannerIndex)
    }

    HorizontalPager(
        state = pagerState,
        pageSize = BannerPageSize
    ) { page ->
        BannerContent(
            banner = bannerList[(page - firstPage).mod(bannerCount)],
            dismiss = dismiss,
            currentKoinVersion = currentKoinVersion
        )
    }
    BannerPageIndicator(bannerIndex + 1, bannerCount)
}

@Composable
private fun LoopBannerPager(pagerState: PagerState, bannerCount: Int) {
    LaunchedEffect(pagerState) {
        val scrolling = snapshotFlow { pagerState.isScrollInProgress }
        while (true) {
            scrolling.first { !it }
            try {
                when (val page = pagerState.settledPage) {
                    0 -> pagerState.scrollToPage(bannerCount)
                    bannerCount + 1 -> pagerState.scrollToPage(1)
                    else -> pagerState.advanceAfterIdle(page)
                }
            } catch (_: CancellationException) {
                // Let the drag take over; yield still propagates cancellation of the effect itself.
                yield()
            }
        }
    }
}

private suspend fun PagerState.advanceAfterIdle(page: Int) {
    val interrupted = withTimeoutOrNull(BANNER_AUTO_SCROLL_MILLISECONDS) {
        snapshotFlow { isScrollInProgress || settledPage != page }.first { it }
    }
    if (interrupted == null && !isScrollInProgress && settledPage == page) {
        animateScrollToPage(page + 1)
    }
}

@Composable
private fun BannerPageIndicator(page: Int, bannerCount: Int) {
    Row(
        modifier = Modifier.padding(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Text(
            modifier = Modifier
                .clip(KoinTheme.shapes.medium)
                .background(Color(0x80000000))
                .padding(horizontal = 12.dp),
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = KoinTheme.colors.neutral0)) {
                    append("$page")
                }
                withStyle(SpanStyle(color = KoinTheme.colors.neutral400)) {
                    append("/$bannerCount")
                }
            },
            style = KoinTheme.typography.regular14
        )
    }
}

@Composable
private fun BannerContent(
    banner: LocalBanner,
    currentKoinVersion: Int,
    modifier: Modifier = Modifier,
    dismiss: () -> Unit = {}
) {
    val context = LocalContext.current

    val resizedImageUrl by remember(banner.imageUrl) { mutableStateOf(ImageUtil.getResizedImageUrl(banner.imageUrl, width = 400)) }

    SubcomposeAsyncImage(
        modifier = modifier
            .fillMaxSize()
            .noRippleClickable {
                EventLogger.logCustomEvent(
                    BannerAnalyticsConstant.EVENT_NAME,
                    EventCategory.CLICK.value,
                    BannerAnalyticsConstant.Label.MODAL_CLICK,
                    banner.id.toString()
                )
                if (banner.redirectLink == null) return@noRippleClickable
                if (banner.version > currentKoinVersion) { // If the banner link requires a higher version of the app
                    ToastUtil.getInstance().makeShort(R.string.banner_require_new_version)
                    val intent = Intent(Intent.ACTION_VIEW, KOIN_PLAYSTORE_URL.toUri())
                    context.startActivity(intent)
                } else {
                    if (banner.redirectLink.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_VIEW, banner.redirectLink.toUri())
                        intent.`package` = context.packageName
                        context.startActivity(intent)
                    }
                }
                dismiss()
            },
        contentScale = ContentScale.Crop,
        imageLoader = KoinCoilImageLoader.getImageLoader(context),
        model = ImageRequest.Builder(LocalContext.current)
            .data(resizedImageUrl)
            .crossfade(true)
            .build(),
        alignment = Alignment.BottomCenter,
        loading = {
            Box(
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        },
        contentDescription = "Banner ${banner.id}"
    )
}

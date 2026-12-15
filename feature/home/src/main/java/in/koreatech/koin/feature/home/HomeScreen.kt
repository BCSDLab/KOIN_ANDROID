package `in`.koreatech.koin.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.analytics.HomeEventLabels
import `in`.koreatech.koin.core.designsystem.component.card.FeatureCard
import `in`.koreatech.koin.core.designsystem.component.card.FeatureRow
import `in`.koreatech.koin.core.designsystem.component.icon.IconBadge
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinMainTopBar
import `in`.koreatech.koin.core.designsystem.noRippleClickable
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.navigation.utils.rememberNavigator
import `in`.koreatech.koin.core.util.KoinCoilImageLoader
import `in`.koreatech.koin.core.util.fullNameRes
import `in`.koreatech.koin.domain.util.DiningUtil
import `in`.koreatech.koin.feature.home.component.DiningPager
import `in`.koreatech.koin.feature.home.component.DiningPagerData
import `in`.koreatech.koin.feature.home.component.HomeChip
import `in`.koreatech.koin.feature.home.component.HomeChipDefaults
import `in`.koreatech.koin.feature.home.component.HomeIcon
import `in`.koreatech.koin.feature.home.component.HomeSection
import `in`.koreatech.koin.feature.home.component.MediumHomeCard
import `in`.koreatech.koin.feature.home.component.ShuttleTicketCard
import `in`.koreatech.koin.feature.home.model.LocalWeather
import java.time.LocalDate
import kotlinx.collections.immutable.ImmutableList
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    navigateToNotification: () -> Unit = {}
) {
    val uiState by viewModel.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars
    ) { paddingValues ->
        HomeScreen(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F8FA))
                .padding(paddingValues),
            uiState = uiState,
            navigateToNotification = navigateToNotification
        )
    }
}

@Composable
private fun HomeScreen(
    uiState: HomeState,
    modifier: Modifier = Modifier,
    navigateToNotification: () -> Unit = {}
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        HeaderSection(
            isNewNotificationReceived = uiState.isNewNotificationReceived,
            onNotificationClick = navigateToNotification
        )
        InfoSection(
            username = uiState.username,
            weather = uiState.weather
        )
        DiningSection(
            diningData = uiState.diningData
        )
        BusSection(
            callVanRecruitCount = uiState.callVanRecruitCount
        )
        ShopSection(
            shopEventForKoin = uiState.shopEventForKoin,
            openShopCount = uiState.openShopCount,
            shopCount = uiState.shopCount
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HeaderSection(
    isNewNotificationReceived: Boolean,
    modifier: Modifier = Modifier,
    onNotificationClick: () -> Unit = {}
) {
    KoinMainTopBar(
        modifier = modifier,
        isNewNotificationReceived = isNewNotificationReceived,
        onNotificationClick = {
            EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.NOTIFICATION_ENTRY, "알림 아이콘")
            onNotificationClick()
        }
    )
}

@Composable
private fun InfoSection(
    username: String,
    weather: LocalWeather?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val currentDate = stringResource(
        R.string.home_date_format,
        today.monthValue,
        today.dayOfMonth,
        stringResource(today.dayOfWeek.fullNameRes())
    )

    Column(
        modifier = modifier.padding(top = 16.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentDate,
                style = RebrandKoinTheme.typography.regular13,
                color = Color(0xFFB611F5)
            )

            weather?.let {
                Spacer(modifier = Modifier.width(4.dp))

                AsyncImage(
                    model = it.weatherIconUrl,
                    contentDescription = it.weather,
                    modifier = Modifier.size(16.dp),
                    imageLoader = remember(context) { KoinCoilImageLoader.getImageLoader(context) }
                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = stringResource(R.string.home_weather_format, it.weather, it.temperature),
                    style = RebrandKoinTheme.typography.regular13,
                    color = Color(0xFF6F6F6F)
                )
            }
        }

        Text(
            text = stringResource(
                R.string.home_welcome_text_1,
                username.ifEmpty { stringResource(R.string.home_username_default) }
            ),
            style = RebrandKoinTheme.typography.bold20.copy(fontSize = 24.sp),
            color = Color(0xFF0B0B0D)
        )
    }
}

@Composable
private fun DiningSection(
    diningData: ImmutableList<DiningPagerData>,
    modifier: Modifier = Modifier
) {
    val navigator = rememberNavigator()
    val context = LocalContext.current

    HomeSection(
        modifier = modifier.fillMaxWidth(),
        text = {
            Text(
                text = stringResource(R.string.dining_section),
                style = RebrandKoinTheme.typography.medium18.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        more = {
            Row(
                modifier = Modifier.noRippleClickable {
                    EventLogger.logClickEvent(
                        EventAction.DA2,
                        HomeEventLabels.DINING_ENTRY,
                        "${DiningUtil.getKoreanName(diningData.firstOrNull()?.type ?: DiningUtil.getCurrentType().typeEnglish)}_전체보기"
                    )
                    navigator.navigateToDining(context).let(context::startActivity)
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.view_all),
                    style = RebrandKoinTheme.typography.regular13
                )
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = ImageVector.vectorResource(R.drawable.ic_home_card_arrow),
                    contentDescription = null
                )
            }
        }
    ) {
        DiningPager(data = diningData) {
            EventLogger.logClickEvent(
                EventAction.DA2,
                HomeEventLabels.DINING_ENTRY,
                "${DiningUtil.getKoreanName(it.type)}_카드"
            )
            navigator.navigateToDining(context).let(context::startActivity)
        }
    }
}

@Composable
private fun BusSection(
    callVanRecruitCount: Int,
    modifier: Modifier = Modifier
) {
    val navigator = rememberNavigator()
    val context = LocalContext.current

    HomeSection(
        modifier = modifier.fillMaxWidth(),
        text = {
            Text(
                text = stringResource(R.string.bus_section),
                style = RebrandKoinTheme.typography.medium18
            )
        },
        more = {
            ShuttleTicketCard {
                EventLogger.logClickEvent(EventAction.DA1, HomeEventLabels.SHUTTLE_TICKET, "셔틀 탑승권")
                navigator.navigateToUnibus(context).let(context::startActivity)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            MediumHomeCard(
                title = {
                    Text(
                        text = stringResource(R.string.callvan_title),
                        style = RebrandKoinTheme.typography.medium15,
                        color = Color.White
                    )
                },
                icon = {
                    HomeIcon(
                        tint = Color(0xFFFFFFFF),
                        backgroundColor = Color(0xFFB611F5),
                        imageVector = ImageVector.vectorResource(R.drawable.ic_home_callvan),
                        contentDescription = null
                    )
                },
                label = {
                    HomeChip(
                        text = stringResource(R.string.callvan_recruit_count, callVanRecruitCount),
                        colors = HomeChipDefaults.colors(
                            textColor = Color(0xFF980AC9),
                            backgroundColor = Color(0xFFFAFAFA)
                        )
                    )
                },
                description = {
                    Text(
                        text = stringResource(R.string.callvan_description),
                        style = RebrandKoinTheme.typography.regular12,
                        color = Color(0xFFA8A8A8)
                    )
                },
                actionButton = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFB611F5))
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.callvan_action),
                            color = Color(0xFFFAFAFA),
                            style = RebrandKoinTheme.typography.medium13
                        )
                    }
                },
                onClick = {
                    EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.CALLVAN_ENTRY, "콜밴팟 모집보기")
                    navigator.navigateToCallvan(context).let(context::startActivity)
                }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                modifier = Modifier.weight(1f),
                onClick = {
                    EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.BUS_TIMETABLE, "버스 시간표")
                    navigator.navigateToBusTimeTable(context).let(context::startActivity)
                },
                title = stringResource(R.string.bus_timetable),
                icon = {
                    IconBadge(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_home_bus_timetable),
                        contentDescription = null
                    )
                },
                description = stringResource(R.string.bus_timetable_description),
                descriptionStyle = RebrandKoinTheme.typography.regular12.copy(color = Color(0xFFA8A8A8)),
                actionButton = {
                    Text(
                        text = stringResource(R.string.view_more),
                        color = Color(0xFFB611F5),
                        style = RebrandKoinTheme.typography.regular10
                    )
                }
            )

            FeatureCard(
                modifier = Modifier.weight(1f),
                onClick = {
                    EventLogger.logClickEvent(EventAction.DA1, HomeEventLabels.BUS_SEARCH, "버스 노선 조회")
                    navigator.navigateToBusSearch(context).let(context::startActivity)
                },
                title = stringResource(R.string.bus_route),
                icon = {
                    IconBadge(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_home_bus_route),
                        contentDescription = null
                    )
                },
                description = stringResource(R.string.bus_route_description),
                descriptionStyle = RebrandKoinTheme.typography.regular12.copy(color = Color(0xFFA8A8A8)),
                actionButton = {
                    Text(
                        text = stringResource(R.string.view_more),
                        color = Color(0xFFB611F5),
                        style = RebrandKoinTheme.typography.regular10
                    )
                }
            )
        }
    }
}

@Composable
private fun ShopSection(
    shopEventForKoin: Int,
    openShopCount: Int,
    shopCount: Int,
    modifier: Modifier = Modifier
) {
    val navigator = rememberNavigator()
    val context = LocalContext.current
    val shopOpen = stringResource(R.string.shop_open)
    val shopOpenCount = stringResource(R.string.shop_open_count, openShopCount)
    val shopTotal = stringResource(R.string.shop_total, shopCount)

    HomeSection(
        modifier = modifier.fillMaxWidth(),
        text = {
            Text(
                text = stringResource(R.string.shop_section),
                style = RebrandKoinTheme.typography.medium18
            )
        },
        more = {
            Row(
                modifier = Modifier.noRippleClickable {
                    EventLogger.logClickEvent(EventAction.DA2, HomeEventLabels.SHOP_ENTRY, "주변상점")
                    navigator.navigateToStore(context).let(context::startActivity)
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.view_all),
                    style = RebrandKoinTheme.typography.regular13
                )
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = ImageVector.vectorResource(R.drawable.ic_home_card_arrow),
                    contentDescription = null
                )
            }
        }
    ) {
        FeatureRow(
            onClick = {
                EventLogger.logClickEvent(EventAction.DA1, HomeEventLabels.POPULAR_SHOP_ENTRY, "많이 찾는 상점 둘러보기")
                navigator.navigateToStore(context).let(context::startActivity)
            },
            title = stringResource(R.string.shop_title),
            titleStyle = RebrandKoinTheme.typography.medium16,
            icon = {
                IconBadge(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_home_store),
                    contentDescription = null
                )
            },
            label = {
                HomeChip(
                    text = stringResource(R.string.shop_event_count, shopEventForKoin)
                )
            },
            description = {
                Text(
                    text = buildAnnotatedString {
                        append(shopOpen)
                        withStyle(style = RebrandKoinTheme.typography.bold13.toSpanStyle().copy(color = Color(0xFFB611F5))) {
                            append(" ")
                            append(shopOpenCount)
                        }
                        append(" | ")
                        append(shopTotal)
                    },
                    style = RebrandKoinTheme.typography.regular13,
                    color = Color(0xFFA8A8A8)
                )
            },
            trailingIcon = {
                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = ImageVector.vectorResource(R.drawable.ic_home_card_arrow),
                    contentDescription = null
                )
            }
        )
    }
}

package `in`.koreatech.koin.feature.home.mapper

import `in`.koreatech.koin.domain.model.dining.DiningWithOperationTime
import `in`.koreatech.koin.feature.home.component.DiningPagerData
import `in`.koreatech.koin.feature.home.component.DiningState
import kotlinx.collections.immutable.toImmutableList

fun DiningWithOperationTime.toDiningPagerDataList(): DiningPagerData = DiningPagerData(
    place = place,
    type = type,
    startTime = startTime,
    endTime = endTime,
    price = priceCard.toIntOrNull() ?: priceCash.toIntOrNull() ?: 0,
    kcal = kcal.toIntOrNull() ?: 0,
    diningState = when {
        soldOutAt.isNotEmpty() -> DiningState.DiningSoldOut
        changedAt.isNotEmpty() -> DiningState.DiningChanged
        else -> DiningState.None
    },
    menu = menu.toImmutableList()
)

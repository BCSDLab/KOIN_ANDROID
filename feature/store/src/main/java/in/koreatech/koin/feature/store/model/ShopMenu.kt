package `in`.koreatech.koin.feature.store.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * 상점 메뉴 모델
 */

data class MenuCategoryModel(
    val menuGroupId: Int,
    val menuGroupName: String,
    val menus: ImmutableList<MenuModel>,
    val isChecked: Boolean = false
)

data class MenuModel(
    val id: Int,
    val name: String,
    val description: String?,
    val thumbnailImage: String?,
    val isSoldOut: Boolean,
    val prices: ImmutableList<MenuPriceModel>,
    val isSingle: Boolean, // 단일 메뉴인지 여부
    // 단일 가격이 있는 경우에만 사용
    val singlePrice: Int? = null
)

data class MenuPriceModel(
    val id: Int?,
    val name: String?, // null이면 단일 가격
    val price: Int?
)

/**
 * 상점 정보 모델
 */
data class ShopInfoModel(
    val shopId: Int,
    val orderableShopId: Int?,
    val name: String,
    val imageUrls: ImmutableList<String>?,
    val isCardOk: Boolean,
    val isBankOk: Boolean,
    val bank: String?,
    val isDeliveryAvailable: Boolean,
    val isTakeoutAvailable: Boolean,
    val minimumOrderAmount: Int?,
    val minimumDeliveryTip: Int?,
    val maximumDeliveryTip: Int?
) {
    companion object {
        fun empty() = ShopInfoModel(
            shopId = 0,
            orderableShopId = null,
            name = "",
            imageUrls = persistentListOf(),
            isCardOk = false,
            isBankOk = false,
            bank = null,
            isDeliveryAvailable = false,
            isTakeoutAvailable = false,
            minimumOrderAmount = null,
            minimumDeliveryTip = null,
            maximumDeliveryTip = null
        )
    }
}

/**
 * 가게 정보 원산지 모델
 */
data class StoreDescriptionModel(
    val id: Int,
    val storeName: String,
    val address: String,
    val description: String?,
    val notice: String?,
    val phone: String,
    val openTime: String,
    val closeTime: String,
    val closedDayResIds: List<Int>,
    val deliveryTips: List<DeliveryTipModel>?,
    val origins: List<OriginModel>?,
    val ownerInfo: OwnerInfoModel?
) {
    companion object {
        fun empty() = StoreDescriptionModel(
            id = 0,
            storeName = "",
            address = "",
            description = null,
            notice = null,
            phone = "",
            openTime = "",
            closeTime = "",
            closedDayResIds = emptyList(),
            deliveryTips = null,
            origins = listOf(OriginModel.empty()),
            ownerInfo = OwnerInfoModel.empty()
        )
    }
}
data class DeliveryTipModel(
    val fromAmount: Int?,
    val toAmount: Int?,
    val fee: Int?
)

data class OwnerInfoModel(
    val name: String?,
    val shopName: String?,
    val address: String?,
    val companyRegistrationNumber: String?
) {
    companion object {
        fun empty() = OwnerInfoModel(
            name = "",
            shopName = "",
            address = "",
            companyRegistrationNumber = ""
        )
    }
}

data class OriginModel(
    val ingredients: String,
    val origin: String
) {
    companion object {
        fun empty() = OriginModel(
            ingredients = "",
            origin = ""
        )
    }
}

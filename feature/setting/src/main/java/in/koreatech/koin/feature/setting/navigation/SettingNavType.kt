package `in`.koreatech.koin.feature.setting.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class SettingNavType {
    @Serializable
    data object Setting : SettingNavType()

    @Serializable
    data object Language : SettingNavType()
}

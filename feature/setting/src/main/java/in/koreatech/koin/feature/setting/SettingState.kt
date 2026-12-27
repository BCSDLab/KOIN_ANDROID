package `in`.koreatech.koin.feature.setting

import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.feature.setting.model.VersionState

data class SettingState(
    val isLoggedIn: Boolean = false,
    val versionState: VersionState = VersionState.Init,
    val language: AppLanguage? = null,
    val isLanguageUpdating: Boolean = false
) {
    val isLanguageSelectable: Boolean
        get() = language != null && !isLanguageUpdating
}

package `in`.koreatech.koin.domain.repository

import `in`.koreatech.koin.domain.model.setting.AppLanguage

interface SettingRepository {
    suspend fun getDeveloperSettingValue(key: String): Boolean
    suspend fun setDeveloperSettingValue(key: String, value: Boolean)
    suspend fun getAppLanguage(): AppLanguage
    suspend fun setAppLanguage(language: AppLanguage)
}

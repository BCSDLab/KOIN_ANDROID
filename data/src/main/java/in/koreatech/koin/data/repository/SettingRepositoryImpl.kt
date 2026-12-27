package `in`.koreatech.koin.data.repository

import `in`.koreatech.koin.data.source.local.AppLanguageLocalDataSource
import `in`.koreatech.koin.data.source.local.SettingLocalDataSource
import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.domain.repository.SettingRepository
import javax.inject.Inject

class SettingRepositoryImpl @Inject constructor(
    private val settingLocalDataSource: SettingLocalDataSource,
    private val appLanguageLocalDataSource: AppLanguageLocalDataSource
) : SettingRepository {
    override suspend fun getDeveloperSettingValue(key: String): Boolean {
        return settingLocalDataSource.getDeveloperSettingValue(key)
    }

    override suspend fun setDeveloperSettingValue(key: String, value: Boolean) {
        settingLocalDataSource.setDeveloperSettingValue(key, value)
    }

    override suspend fun getAppLanguage(): AppLanguage {
        return AppLanguage.fromLanguageTag(appLanguageLocalDataSource.getLanguageTag())
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        appLanguageLocalDataSource.setLanguageTag(language.languageTag)
    }
}

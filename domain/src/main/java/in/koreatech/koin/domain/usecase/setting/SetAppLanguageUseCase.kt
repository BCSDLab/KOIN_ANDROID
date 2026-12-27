package `in`.koreatech.koin.domain.usecase.setting

import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.domain.repository.SettingRepository
import `in`.koreatech.koin.domain.util.suspendRunCatching
import javax.inject.Inject

class SetAppLanguageUseCase @Inject constructor(
    private val settingRepository: SettingRepository
) {
    suspend operator fun invoke(language: AppLanguage): Result<Unit> = suspendRunCatching {
        settingRepository.setAppLanguage(language)
    }
}

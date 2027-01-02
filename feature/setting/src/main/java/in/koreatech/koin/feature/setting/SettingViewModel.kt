package `in`.koreatech.koin.feature.setting

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.domain.usecase.setting.GetAppLanguageUseCase
import `in`.koreatech.koin.domain.usecase.setting.SetAppLanguageUseCase
import `in`.koreatech.koin.domain.usecase.user.GetUserInfoUseCase
import `in`.koreatech.koin.domain.usecase.version.GetLatestVersionUseCase
import `in`.koreatech.koin.feature.setting.model.VersionState
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
class SettingViewModel @Inject constructor(
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val getLatestVersionUseCase: GetLatestVersionUseCase,
    private val getAppLanguageUseCase: GetAppLanguageUseCase,
    private val setAppLanguageUseCase: SetAppLanguageUseCase
) : ViewModel(),
    ContainerHost<SettingState, Nothing> {

    override val container = container<SettingState, Nothing>(SettingState())

    private val languageUpdateMutex = Mutex()

    init {
        // The login state is fetched on ON_RESUME in koinSettingGraph, which also runs on first open.
        fetchVersion()
        fetchLanguage()
    }

    fun fetchUserInfo() = intent {
        getUserInfoUseCase()
            .onSuccess { user ->
                reduce { state.copy(isLoggedIn = user.isStudent || user.isGeneral) }
            }
            .onFailure { Timber.e(it) }
    }

    fun onLanguageSelected(language: AppLanguage) = intent {
        if (!languageUpdateMutex.tryLock()) return@intent

        try {
            val savedLanguage = state.language
            if (savedLanguage == null || savedLanguage == language) return@intent

            reduce { state.copy(language = language, isLanguageUpdating = true) }
            setAppLanguageUseCase(language)
                .onFailure {
                    Timber.e(it)
                    reduce { state.copy(language = savedLanguage) }
                }
            reduce { state.copy(isLanguageUpdating = false) }
        } finally {
            languageUpdateMutex.unlock()
        }
    }

    private fun fetchVersion() = intent {
        getLatestVersionUseCase()
            .onSuccess { (currentVersion, latestVersion) ->
                reduce {
                    state.copy(
                        versionState = if (currentVersion == latestVersion) {
                            VersionState.Latest(currentVersion)
                        } else {
                            VersionState.Outdated(currentVersion, latestVersion)
                        }
                    )
                }
            }
            .onFailure {
                Timber.e(it)
                reduce { state.copy(versionState = VersionState.Failure) }
            }
    }

    private fun fetchLanguage() = intent {
        getAppLanguageUseCase()
            .onSuccess { language -> reduce { state.copy(language = language) } }
            .onFailure {
                Timber.e(it)
                reduce { state.copy(language = AppLanguage.Default) }
            }
    }
}

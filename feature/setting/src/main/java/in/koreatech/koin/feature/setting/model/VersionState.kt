package `in`.koreatech.koin.feature.setting.model

sealed interface VersionState {
    data object Init : VersionState
    data class Latest(val currentVersion: String) : VersionState
    data class Outdated(val currentVersion: String, val latestVersion: String) : VersionState
    data object Failure : VersionState
}

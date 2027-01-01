package `in`.koreatech.koin.core.developer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

object DeveloperOptionUtil {
    private val developerOptions = MutableStateFlow(mapOf<DeveloperOption, Boolean>())

    fun getDeveloperOptionFlow(developerOption: DeveloperOption): Flow<Boolean> = developerOptions.map { it[developerOption] ?: false }.distinctUntilChanged()

    fun getDeveloperOption(developerOption: DeveloperOption): Boolean = developerOptions.value[developerOption] ?: false

    fun setDeveloperOption(developerOption: DeveloperOption, value: Boolean) {
        developerOptions.update {
            it.toMutableMap().apply { put(developerOption, value) }
        }
    }
}

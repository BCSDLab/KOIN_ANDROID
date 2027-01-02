package `in`.koreatech.koin.feature.setting.term

import `in`.koreatech.koin.core.navigation.TermType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class TermState(
    val termType: TermType? = null,
    val header: String? = null,
    val articles: ImmutableList<TermArticleUi> = persistentListOf()
)

data class TermArticleUi(
    val title: String,
    val body: String
)

sealed interface TermSideEffect {
    data object TypeRequired : TermSideEffect

    data object LoadFailed : TermSideEffect
}

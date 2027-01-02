package `in`.koreatech.koin.feature.setting.term

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.core.navigation.TermType
import `in`.koreatech.koin.core.navigation.utils.EXTRA_TERM_TYPE
import `in`.koreatech.koin.domain.usecase.signup.GetKoinTermUseCase
import `in`.koreatech.koin.domain.usecase.signup.GetMarketingTermUseCase
import `in`.koreatech.koin.domain.usecase.signup.GetPrivacyTermUseCase
import `in`.koreatech.koin.feature.setting.model.termTypeOf
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
class TermViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getKoinTermUseCase: GetKoinTermUseCase,
    private val getPrivacyTermUseCase: GetPrivacyTermUseCase,
    private val getMarketingTermUseCase: GetMarketingTermUseCase
) : ViewModel(),
    ContainerHost<TermState, TermSideEffect> {

    private val termType = termTypeOf(savedStateHandle[EXTRA_TERM_TYPE])

    override val container = container<TermState, TermSideEffect>(TermState(termType = termType)) {
        loadTerm()
    }

    private fun loadTerm() = intent {
        val result = when (termType) {
            TermType.KOIN -> getKoinTermUseCase()
            TermType.PRIVACY_POLICY -> getPrivacyTermUseCase()
            TermType.MARKETING -> getMarketingTermUseCase()
            null -> {
                postSideEffect(TermSideEffect.TypeRequired)
                return@intent
            }
        }

        result
            .onSuccess { term ->
                val articles = term.articles
                    .map { TermArticleUi(title = it.article, body = it.content.joinToString(separator = "\n")) }
                    .toImmutableList()
                reduce { state.copy(header = term.header, articles = articles) }
            }
            .onFailure {
                Timber.e(it)
                postSideEffect(TermSideEffect.LoadFailed)
            }
    }
}

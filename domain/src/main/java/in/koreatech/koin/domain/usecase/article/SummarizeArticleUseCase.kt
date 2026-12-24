package `in`.koreatech.koin.domain.usecase.article

import `in`.koreatech.koin.domain.model.article.ArticleAiSummary
import `in`.koreatech.koin.domain.repository.ArticleRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SummarizeArticleUseCase @Inject constructor(
    private val articleRepository: ArticleRepository
) {
    operator fun invoke(content: String, imagePaths: List<String>): Flow<ArticleAiSummary> =
        articleRepository.summarizeArticle(content, imagePaths)
}

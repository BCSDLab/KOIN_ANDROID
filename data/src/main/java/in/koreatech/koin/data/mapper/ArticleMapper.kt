package `in`.koreatech.koin.data.mapper

import `in`.koreatech.koin.data.request.article.ArticleLostAndFoundRequest
import `in`.koreatech.koin.domain.model.article.ArticleAiSummary
import `in`.koreatech.koin.domain.model.article.ArticleLostAndFoundUpload

fun List<ArticleLostAndFoundUpload>.toArticleLostAndFoundRequest(): ArticleLostAndFoundRequest {
    return ArticleLostAndFoundRequest(
        articles = this.map { it.toArticleLostAndFoundBody() }
    )
}

fun ArticleLostAndFoundUpload.toArticleLostAndFoundBody(): ArticleLostAndFoundRequest.ArticleLostAndFoundBody {
    return ArticleLostAndFoundRequest.ArticleLostAndFoundBody(
        category = category,
        foundPlace = foundPlace.ifBlank { "장소 미상" },
        foundDate = foundDate,
        content = content,
        images = images,
        type = type
    )
}

internal fun CharSequence.toArticleSummaryItems(): List<ArticleAiSummary.SummaryItem> =
    lineSequence()
        .mapNotNull { line ->
            val separator = line.indexOf('|')
            if (separator < 0) return@mapNotNull null
            val text = line.substring(separator + 1).trim()
            if (text.isEmpty()) return@mapNotNull null

            val icon = when (line.substring(0, separator).trim().uppercase()) {
                "CALENDAR" -> "📅"
                "TARGET" -> "🎯"
                "LOCATION" -> "📍"
                "ACTION" -> "📝"
                "MONEY" -> "💰"
                "NOTICE" -> "📌"
                "DOCUMENT" -> "📎"
                else -> "✅"
            }
            ArticleAiSummary.SummaryItem(icon = icon, text = text)
        }
        .take(3)
        .toList()

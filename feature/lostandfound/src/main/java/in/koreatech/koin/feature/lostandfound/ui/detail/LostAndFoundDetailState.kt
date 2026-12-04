package `in`.koreatech.koin.feature.lostandfound.ui.detail

import android.net.Uri
import android.os.Parcelable
import android.webkit.URLUtil
import `in`.koreatech.koin.domain.model.article.ArticleLostAndFound
import `in`.koreatech.koin.feature.lostandfound.enums.LostItemCategory
import `in`.koreatech.koin.feature.lostandfound.enums.LostOrFoundType
import `in`.koreatech.koin.feature.lostandfound.model.LostAndFoundItemState
import java.time.LocalDate
import kotlinx.parcelize.Parcelize

@Parcelize
data class LostAndFoundDetailState(
    val loadState: LoadState = LoadState.Init,
    val isLoggedIn: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showFoundDialog: Boolean = false,
    val showLoginDialog: Boolean = false,
    val recentArticles: List<LostAndFoundItemState> = emptyList(),
    val recentArticlesCurrentPage: Int = 1,
    val recentArticlesTotalPage: Int = 1,
    val isLoadingMoreArticles: Boolean = false,
    val hasMoreArticles: Boolean = true
) : Parcelable {
    internal val article: LoadState.Loaded? get() = loadState as? LoadState.Loaded

    val isLoading: Boolean get() = loadState is LoadState.Loading || article?.isRefreshing == true
    val id: Int get() = article?.id ?: 0

    sealed interface LoadState : Parcelable {
        @Parcelize
        object Init : LoadState

        @Parcelize
        object Loading : LoadState

        @Parcelize
        data class Loaded(
            val lostOrFound: LostOrFoundType,
            val id: Int,
            val category: LostItemCategory,
            val foundPlace: String,
            val foundDate: LocalDate,
            val content: String,
            val author: String,
            val images: List<Uri>?,
            val registeredAt: LocalDate,
            val updatedAt: String,
            val organization: Organization?,
            val isMine: Boolean,
            val isFound: Boolean,
            val isRefreshing: Boolean = false
        ) : LoadState {
            val isAuthorWithdraw: Boolean get() = author == "탈퇴한 사용자"
        }
    }
}

@Parcelize
data class Organization(
    val name: String,
    val location: String
) : Parcelable

private fun ArticleLostAndFound.ArticleLostAndFoundOrganization.toOrganization() = Organization(
    name = name,
    location = location
)

internal fun ArticleLostAndFound.toLoadedDetail(): LostAndFoundDetailState.LoadState.Loaded {
    return LostAndFoundDetailState.LoadState.Loaded(
        lostOrFound = LostOrFoundType.entries.find { it.name == type } ?: LostOrFoundType.FOUND,
        id = id,
        category = LostItemCategory.safeValueOf(category),
        foundPlace = foundPlace,
        foundDate = LocalDate.parse(foundDate),
        content = content ?: "",
        author = author,
        images = images?.mapNotNull { Uri.parse(it.imageUrl).takeIf { uri -> URLUtil.isValidUrl(uri.toString()) } },
        registeredAt = LocalDate.parse(registeredAt),
        updatedAt = updatedAt,
        organization = organization?.toOrganization(),
        isMine = isMine,
        isFound = isFound
    )
}

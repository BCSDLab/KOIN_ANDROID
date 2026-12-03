package `in`.koreatech.koin.feature.dining.ui.diningdetail

import android.content.Context
import android.widget.Toast
import com.kakao.sdk.share.ShareClient
import com.kakao.sdk.template.model.Button
import com.kakao.sdk.template.model.Content
import com.kakao.sdk.template.model.FeedTemplate
import com.kakao.sdk.template.model.ItemContent
import com.kakao.sdk.template.model.ItemInfo
import com.kakao.sdk.template.model.Link
import `in`.koreatech.koin.domain.model.dining.Dining
import `in`.koreatech.koin.feature.dining.R
import `in`.koreatech.koin.feature.dining.constants.PARAMS_DATE
import `in`.koreatech.koin.feature.dining.constants.PARAMS_PLACE
import `in`.koreatech.koin.feature.dining.constants.PARAMS_TYPE

internal fun shareDining(context: Context, dining: Dining, profileText: String, viewAllText: String) {
    if (!ShareClient.instance.isKakaoTalkSharingAvailable(context)) {
        Toast.makeText(context, context.getString(R.string.kakao_share_unable), Toast.LENGTH_SHORT).show()
        return
    }
    val template = createFeedMessageTemplate(dining, profileText, viewAllText)
    ShareClient.instance.shareDefault(context, template) { result, error ->
        error?.printStackTrace()
        result?.let { context.startActivity(it.intent) }
    }
}

private fun createFeedMessageTemplate(
    dining: Dining,
    profileText: String,
    viewAllText: String
): FeedTemplate {
    val executionParams = mapOf(
        PARAMS_DATE to dining.date,
        PARAMS_TYPE to dining.type,
        PARAMS_PLACE to dining.place
    )
    val link = Link(
        androidExecutionParams = executionParams,
        iosExecutionParams = executionParams
    )
    return FeedTemplate(
        content = Content(
            title = "ㅤ",
            imageUrl = dining.imageUrl,
            link = link
        ),
        itemContent = ItemContent(
            profileText = profileText,
            items = listOf(
                ItemInfo(
                    item = dining.place,
                    itemOp = dining.menu.joinToString(", ")
                )
            )
        ),
        buttons = listOf(
            Button(viewAllText, link)
        )
    )
}

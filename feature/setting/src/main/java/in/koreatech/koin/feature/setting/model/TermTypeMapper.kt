package `in`.koreatech.koin.feature.setting.model

import androidx.annotation.StringRes
import `in`.koreatech.koin.core.navigation.TermType
import `in`.koreatech.koin.feature.setting.R

@StringRes
fun TermType.toNameRes(): Int = when (this) {
    TermType.PRIVACY_POLICY -> R.string.setting_item_privacy_policy
    TermType.KOIN -> R.string.setting_item_koin_terms
    TermType.MARKETING -> R.string.setting_item_marketing_terms
}

fun termTypeOf(name: String?): TermType? = TermType.entries.firstOrNull { it.name == name }

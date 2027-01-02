package `in`.koreatech.koin.feature.setting.model

import androidx.annotation.StringRes
import `in`.koreatech.koin.domain.model.setting.AppLanguage
import `in`.koreatech.koin.feature.setting.R

@StringRes
fun AppLanguage.toNameRes(): Int = when (this) {
    AppLanguage.KOREAN -> R.string.setting_language_korean
    AppLanguage.ENGLISH -> R.string.setting_language_english
}

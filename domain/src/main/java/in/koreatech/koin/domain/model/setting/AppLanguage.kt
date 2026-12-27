package `in`.koreatech.koin.domain.model.setting

enum class AppLanguage(val languageTag: String) {
    KOREAN("ko-KR"),
    ENGLISH("en-US");

    companion object {
        val Default: AppLanguage = KOREAN

        fun fromLanguageTag(languageTag: String?): AppLanguage =
            entries.firstOrNull { it.languageTag == languageTag } ?: Default
    }
}

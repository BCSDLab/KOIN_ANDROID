package `in`.koreatech.koin.data.source.local

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import `in`.koreatech.koin.core.qualifier.MainDispatcher
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class AppLanguageLocalDataSource @Inject constructor(
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher
) {
    fun getLanguageTag(): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        return appLocales[0]?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()
    }

    // TODO: English resources (values-en) are not provided yet, so app text stays Korean until translations are added.
    // TODO: Review locale-sensitive formatting (dates, numbers) once English is actually displayed.
    suspend fun setLanguageTag(languageTag: String) {
        withContext(mainDispatcher) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
        }
    }
}

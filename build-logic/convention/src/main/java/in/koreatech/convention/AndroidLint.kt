package `in`.koreatech.convention

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project


internal fun Project.configureAndroidLint(
    commonExtension: CommonExtension,
) {
    if (commonExtension is ApplicationExtension || commonExtension is LibraryExtension) {
        commonExtension.apply {
        }
    }
}

package `in`.koreatech.convention

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.plugins.ExtensionAware

internal fun configureAndroidProject(
    commonExtension: CommonExtension,
) {
    if (commonExtension is ApplicationExtension) {
        commonExtension.apply {
            compileSdk = 36
            defaultConfig {
                minSdk = 28
                targetSdk = 36
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                vectorDrawables.useSupportLibrary = true
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            buildTypes {
                create("qa") {
                    matchingFallbacks += listOf("debug")
                }
            }
        }
    }
}

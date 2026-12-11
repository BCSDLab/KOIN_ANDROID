import com.android.build.api.dsl.LibraryExtension
import `in`.koreatech.convention.configureAndroidCompose
import `in`.koreatech.convention.configureAndroidLint
import `in`.koreatech.convention.configureAndroidProject
import `in`.koreatech.convention.configureAndroidTest
import `in`.koreatech.convention.configureDetekt
import `in`.koreatech.convention.configureKtlint
import `in`.koreatech.convention.configureTest
import `in`.koreatech.convention.libs
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jlleitschuh.gradle.ktlint.KtlintExtension

internal class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply(libs.findPlugin("androidLibrary").get().get().pluginId)
                apply(libs.findPlugin("kotlin-android").get().get().pluginId)
                apply(libs.findPlugin("kotlin-parcelize").get().get().pluginId)
                apply(libs.findPlugin("ksp").get().get().pluginId)
                apply(libs.findPlugin("ktlint").get().get().pluginId)
                apply(libs.findPlugin("compose-compiler").get().get().pluginId)
                apply(libs.findPlugin("detekt").get().get().pluginId)
                apply(libs.findPlugin("kover").get().get().pluginId)
            }

            extensions.configure<LibraryExtension> {
                configureAndroidProject(this)
                configureAndroidCompose(this)
                configureTest()
                configureAndroidTest()
                configureAndroidLint(this)
            }

            extensions.configure<DetektExtension> {
                configureDetekt(this)
            }

            extensions.configure<KtlintExtension> {
                configureKtlint(this)
            }

            val deviceCoverageProjects = rootProject.extensions.extraProperties["deviceCoverageProjects"] as Set<*>
            if (path !in deviceCoverageProjects) extensions.configure<KoverProjectExtension> {
                reports {
                    filters {
                        includes {
                            classes("*ViewModel")
                        }
                    }
                }
            }
        }
    }
}

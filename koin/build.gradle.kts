import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.koin.application)
    alias(libs.plugins.koin.hilt)
    alias(libs.plugins.koin.firebase)
    alias(libs.plugins.koin.oss.license)
    alias(libs.plugins.dependency.guard)
    id("com.google.gms.google-services")
}

dependencyGuard {
    configuration("releaseRuntimeClasspath")
}

val localProperties = Properties()
localProperties.load(FileInputStream(rootProject.file("local.properties")))

android {
    namespace = "in.koreatech.koin"

    defaultConfig {
        applicationId = "in.koreatech.koin"
        versionCode = rootProject.extra["versionCode"] as Int
        versionName = rootProject.extra["versionName"].toString()
        manifestPlaceholders["naverMapKey"] = getPropertyKey("navermap_key")
    }

    signingConfigs {
        create("release") {
            storeFile = file("./team_kap_android.jks")
            storePassword = getPropertyKey("koin_store_password")
            keyAlias = "koin_release_key"
            keyPassword = getPropertyKey("koin_store_password")
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".dev"
            isDebuggable = true
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            manifestPlaceholders["appName"] = "@string/app_name_dev"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
            manifestPlaceholders["appLinkUri"] = "stage.koreatech.in"
            buildConfigField(
                "String",
                "KAKAO_NATIVE_APP_KEY",
                "String.valueOf(\"${localProperties["kakao_native_app_key"]}\")"
            )
            buildConfigField("String", "OKHTTP_VERSION", "\"${libs.versions.okhttp.get()}\"")
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
        }

        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            manifestPlaceholders["appName"] = "@string/app_name"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
            manifestPlaceholders["appLinkUri"] = "koreatech.in"
            signingConfig = signingConfigs.getByName("release")
            buildConfigField(
                "String",
                "KAKAO_NATIVE_APP_KEY",
                "String.valueOf(\"${localProperties["kakao_native_app_key"]}\")"
            )
            buildConfigField("String", "OKHTTP_VERSION", "\"${libs.versions.okhttp.get()}\"")
            firebaseAppDistribution {
                artifactType = "AAB"
                releaseNotes = "${rootProject.extra["versionName"]} release"
                groups = "bcsd"
            }
        }

        getByName("qa") {
            initWith(getByName("debug"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            manifestPlaceholders["appName"] = "@string/app_name_qa"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
            manifestPlaceholders["appLinkUri"] = "stage.koreatech.in"
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = true
            }
            firebaseAppDistribution {
                artifactType = "APK"
                releaseNotes = "${rootProject.extra["versionName"]} ${getBuildDate()} QA"
                groups = "koin-qa"
                serviceCredentialsFile = "./google-credentials.json"
            }
        }
    }
    buildFeatures {
        dataBinding = true
        viewBinding = true
    }
}

fun getBuildDate(): String {
    return if (project.hasProperty("buildDate")) project.property("buildDate").toString() else ""
}

fun getPropertyKey(propertyKey: String): String {
    val nullableProperty: String? =
        gradleLocalProperties(rootDir, providers).getProperty(propertyKey)
    return nullableProperty ?: "null"
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    implementation(projects.core)
    implementation(projects.core.notification)
    implementation(projects.core.navigation)
    implementation(projects.core.designsystem)
    implementation(projects.core.analytics)
    implementation(projects.core.network)
    implementation(projects.data)
    implementation(projects.domain)
    implementation(projects.core.onboarding)
    implementation(projects.feature.timetable)
    implementation(projects.feature.bus)
    implementation(projects.feature.article)
    implementation(projects.feature.chat)
    implementation(projects.feature.banner)
    implementation(projects.feature.store)
    implementation(projects.feature.user)
    implementation(projects.feature.club)
    implementation(projects.feature.dining)
    implementation(projects.feature.lostandfound)
    implementation(projects.feature.callvan)
    implementation(projects.feature.recruitment)
    implementation(projects.feature.home)
    implementation(projects.feature.profile)
    implementation(projects.feature.notification)
    implementation(projects.feature.category)
    implementation(projects.feature.department)
    implementation(projects.feature.land)
    implementation(projects.feature.setting)

    implementation(libs.guava)

    // Dependency - glide & coil
    implementation(libs.glide)
    implementation(libs.coil)
    ksp(libs.glide.ksp)

    // Dependency - naver api
    implementation(libs.naver.map.sdk)

    // Dependency -google play core
    implementation(libs.play.app.update)
    implementation(libs.play.app.update.ktx)
    implementation(libs.play.feature.delivery.ktx)

    implementation(libs.colorpicker)
    implementation(libs.photoview)

    implementation(libs.markerman.roundedImageView)
    implementation(libs.powerSpinner)
    implementation(libs.androidx.viewpager2)

    implementation(libs.kakao.share)
    implementation(libs.lottie)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.navigation.dynamic.features.fragment)

    implementation(libs.play.feature.delivery.ktx)

    implementation(libs.gson)

    implementation(libs.timber)

    implementation(libs.firebase.crashlytics)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.collections.immutable)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose)

    androidTestImplementation(libs.androidx.test.ext.junit.ktx)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.android)
    androidTestImplementation(libs.mockkAndroid) {
        exclude(group = "org.junit.jupiter")
    }
}

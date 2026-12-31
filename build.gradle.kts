import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension

// Top-level build file where you can add configuration options common to all sub-projects/modules.

buildscript {
    repositories {
        google()
        mavenCentral()
    }

    extra.apply {
        set("versionName", "5.2.5")
        set("versionCode", 50205)
        // 코인 버전 관리

        set("versionBusinessName", "1.0.1")
        set("versionBusinessCode", 1000002)
        //코안 사장님 버전 관리
    }

    dependencies {
        classpath(libs.android.gradle.tool)
        classpath(libs.kotlin.gradle)
        classpath(libs.firebase.crashlytics.gradle)
        classpath(libs.firebase.appdistribution.gradle)
        classpath(libs.oss.licenses.plugin)
        classpath(libs.hilt.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlinx.serialization) apply false
    alias(libs.plugins.google.service) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.dependency.guard) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.sonarqube)
}

val deviceCoverageProjects = subprojects.filter {
    it.parent?.path == ":feature" && it.file("src/androidTest").isDirectory
}.map { it.path }.toSet()
extra["deviceCoverageProjects"] = deviceCoverageProjects
val selectedDeviceCoverageModule = providers.gradleProperty("deviceCoverageModule").orNull
val activeDeviceCoverageProjects = when {
    selectedDeviceCoverageModule != null -> {
        require(selectedDeviceCoverageModule in deviceCoverageProjects) {
            "No Android device test source set: $selectedDeviceCoverageModule"
        }
        setOf(selectedDeviceCoverageModule)
    }
    providers.gradleProperty("deviceCoverage").isPresent -> deviceCoverageProjects
    else -> emptySet()
}
val koverJvmCoverage = tasks.register("koverJvmCoverage")
subprojects.filterNot { it.path in deviceCoverageProjects }.forEach { module ->
    module.pluginManager.withPlugin("org.jetbrains.kotlinx.kover") {
        koverJvmCoverage.configure { dependsOn("${module.path}:koverXmlReport") }
    }
}

val host = project(":koin")
val hostDeviceTest = "${host.path}:connectedDebugAndroidTest"
tasks.register("koverDeviceCoverage") {
    check(activeDeviceCoverageProjects.isNotEmpty()) { "Enable device coverage with -PdeviceCoverage" }
    dependsOn(hostDeviceTest)
    for (module in activeDeviceCoverageProjects) {
        dependsOn("$module:testDebugUnitTest", "$module:connectedDebugAndroidTest", "$module:koverXmlReportDebug")
    }
}
if (activeDeviceCoverageProjects.isNotEmpty()) {
    host.pluginManager.withPlugin("com.android.application") {
        host.extensions.configure<ApplicationExtension> {
            buildTypes.named("debug") { enableAndroidTestCoverage = true }
        }
    }
}

for (deviceCoverageModule in activeDeviceCoverageProjects) {
    val feature = project(deviceCoverageModule)
    feature.pluginManager.withPlugin("com.android.library") {
        feature.extensions.configure<LibraryExtension> {
            buildTypes.named("debug") {
                enableUnitTestCoverage = true
                enableAndroidTestCoverage = true
            }
        }
    }
    feature.pluginManager.withPlugin("org.jetbrains.kotlinx.kover") {
        val jvm = feature.layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
        val device = listOf(feature, host).map { producer ->
            producer.files(producer.layout.buildDirectory.dir("outputs/code_coverage/debugAndroidTest/connected"))
                .asFileTree.matching { include("**/*.ec") }
        }
        feature.extensions.configure<KoverProjectExtension> {
            useJacoco()
            currentProject {
                instrumentation { disabledForTestTasks.add("testDebugUnitTest") }
            }
            reports.variant("debug") {
                additionalBinaryReports.addAll(feature.provider { listOf(jvm.get().asFile).filter { it.length() > 0 } + device.flatMap { it.files } })
            }
        }
        feature.tasks.matching { it.name == "koverXmlReportDebug" }.configureEach {
            mustRunAfter("$deviceCoverageModule:testDebugUnitTest", "$deviceCoverageModule:connectedDebugAndroidTest", hostDeviceTest)
            doFirst {
                check(device.all { tree -> tree.any { it.length() > 0 } }) {
                    "Missing device coverage data for $deviceCoverageModule"
                }
            }
        }
    }
}

val reportsDir = subprojects.map { subproject ->
    subproject.projectDir.absolutePath
}.filter {
    !it.endsWith("domain") && !it.endsWith("feature")
}.map { subproject ->
    "${subproject}/build/reports"
}

val ktlintReports = reportsDir.joinToString(",") { subproject ->
    "${subproject}/ktlint/ktlintMainSourceSetCheck/ktlintMainSourceSetCheck.xml"
}

val lintReports = reportsDir.joinToString(",") { subproject ->
    "${subproject}/lint-results-debug.xml"
}

val detektReports = reportsDir.joinToString(",") { subproject ->
    "${subproject}/detekt/detekt.xml"
}

val koverReports = subprojects.filter { it.path != ":domain" && it.path != ":feature" }.joinToString(",") { module ->
    val report = if (module.path in deviceCoverageProjects) "reportDebug.xml" else "report.xml"
    "${module.projectDir}/build/reports/kover/$report"
}

val sonarCoverageExclusions = listOf(
    "**/core/analytics/**",
    "**/core/designsystem/**",
    "**/core/navigation/**",
    "**/core/network/**",
    "**/core/notification/**",
    "**/core/onboarding/**",
    "**/core/webapp/**",
    "**/firebase/**",
    "**/di/**",
    "**/navigation/*",
    "**/feature/**/model/**",
    "**/feature/**/component/**",
    "**/ui/**/*Screen.kt",
    "**/ui/**/*State.kt",
    "**/ui/**/*SideEffect.kt",
    "**/*Activity.kt",
    "**/*RecyclerAdapter.kt",
    "**/*RecyclerViewAdapter.kt",
    "**/*Fragment.kt"
).joinToString(", ")

val sonarExclusions = listOf(
    "**/*.java",
    "business/**/*"
).joinToString(",")

sonar {
    properties {
        property("sonar.projectKey", "BCSDLab_KOIN_ANDROID")
        property("sonar.organization", "bcsdlab")
        property("sonar.coverage.jacoco.xmlReportPaths", koverReports)
        property("sonar.androidLint.reportPaths", lintReports)
        property("sonar.kotlin.detekt.reportPaths", detektReports)
        property("sonar.kotlin.ktlint.reportPaths", ktlintReports)
        property("sonar.coverage.exclusions", sonarCoverageExclusions)
        property("sonar.exclusions", sonarExclusions)
    }
}

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        target("**/*.kts")
        targetExclude("**/build/**", "business/**/*")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

tasks.named<Delete>("clean") {
    delete(rootProject.buildDir)
}
tasks.register("installGitHooks") {
    doLast {
        providers.exec {
            commandLine("git", "config", "core.hooksPath", ".githooks")
        }.result.get().assertNormalExitValue()
        println("Git hooks installed!")
    }
}

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvmToolchain(11)
    android {
        namespace = "io.github.mihraiz.kswatch.sample"
        compileSdk = 37
        minSdk = 29
    }
    jvm()
    iosArm64 {
        binaries.framework {
            baseName = "SampleApp"
            isStatic = true
        }
    }
    iosSimulatorArm64 {
        binaries.framework {
            baseName = "SampleApp"
            isStatic = true
        }
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "kswatch-sample"
        browser {
            commonWebpackConfig {
                outputFileName = "kswatch-sample.js"
            }
        }
        binaries.executable()
    }
    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":kswatch"))
                implementation(project(":kswatch-datastore"))
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.components.resources)
                implementation(compose.components.uiToolingPreview)
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.activityCompose)
                implementation(libs.androidx.coreSplashscreen)
                implementation(libs.compose.uitooling)
                implementation(compose.ui)
            }
        }

        val iosMain by getting {
            dependencies {
                implementation(compose.ui)
            }
        }

        val jvmMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(compose.ui)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageVersion = "1.0.0"
            packageName = "KSwatchSample"

            windows { iconFile.set(project.file("icons/kswatch.ico")) }
            macOS { iconFile.set(project.file("icons/kswatch.icns")) }
            linux { iconFile.set(project.file("icons/kswatch.png")) }
        }
    }
}

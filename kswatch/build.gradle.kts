import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)

}


kotlin {
    explicitApi()
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation()
    // JVM and Android
    jvmToolchain(11)
    android {
        namespace = "io.github.mihraiz.kswatch"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 29
        withHostTest {}
    }
    jvm()
    // iOS
    iosArm64()
    iosSimulatorArm64()
    // macOS
    macosArm64()

    js(IR) {
        nodejs()
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        // Compose UI tests on wasmJs need the Skiko runtime bundled by webpack (CMP-4906).
        binaries.executable()
    }

    applyDefaultHierarchyTemplate()
    sourceSets {
        val commonMain by getting {
            dependencies {
                // Compose runtime and ui types, and material3's SheetState, appear in the public API.
                api(libs.compose.runtime)
                api(libs.compose.ui)
                api(libs.compose.material3)
                implementation(libs.compose.foundation)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }

        val jvmTest by getting {
            dependencies {
                implementation(libs.compose.ui.test)
                implementation(libs.compose.desktop)
            }
        }
    }
}

mavenPublishing {
    configure(KotlinMultiplatform(javadocJar = JavadocJar.Empty()))
}

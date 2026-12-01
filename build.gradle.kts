import com.android.build.api.dsl.ApplicationExtension
import com.android.build.gradle.LibraryExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import java.io.FileInputStream
import java.util.Properties

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.rikka.tools.refine) apply false
    alias(libs.plugins.android.test) apply false
}

apply(from = "api/manifest.gradle.kts")
val releaseProperties = Properties().apply {
    rootProject.file("grimfox.properties").inputStream().use { load(it) }
}
val verCode = releaseProperties.getProperty("app.versionCode").toInt()
val verName = releaseProperties.getProperty("app.versionName")
require(verCode > 0 && verName.isNotBlank()) { "Set a valid GrimFox release version" }

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

subprojects {
    plugins.withId("com.android.application") {
        extensions.configure<ApplicationExtension> {
            compileSdk = 37
            buildToolsVersion = "36.0.0"
            ndkVersion = "29.0.14206865"
            signingConfigs {
                create("grimfox-project") {
                    storeFile =
                        localProperties.getProperty("signing.storeFile")?.let { rootProject.file(it) }
                    storePassword = localProperties.getProperty("signing.storePassword")
                    keyAlias = localProperties.getProperty("signing.keyAlias")
                    keyPassword = localProperties.getProperty("signing.keyPassword")
                    storeType = localProperties.getProperty("signing.storeType", "JKS")
                    // [GrimFox] sign with APK Signature Scheme v3 as well (key rotation ready)
                    enableV3Signing = true
                }
            }
            defaultConfig {
                minSdk = 26
                targetSdk = 37
                versionCode = verCode
                versionName = verName
            }
            packaging {
                jniLibs {
                    useLegacyPackaging = true
//                    excludes += "**/libapplovin-native-crash-reporter.so"
                }
                dex {
                    useLegacyPackaging = true
                }
                resources {
                    excludes += "**"
                }
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
        }
    }
    plugins.withId("com.android.library") {
        extensions.configure<LibraryExtension> {
            compileSdk = 37
            buildToolsVersion = "36.0.0"
            ndkVersion = "29.0.14206865"
            defaultConfig {
                minSdk = 26
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
        }
    }
    plugins.withId("org.jetbrains.kotlin.android") {
        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_21)
                // Every module here belongs to the GrimFox build; apps building on the api don't get this.
                optIn.add("com.grimfox.shell.InternalGrimfoxApi")
            }
        }
    }
}


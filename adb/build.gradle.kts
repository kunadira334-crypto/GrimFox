plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.grimfox.adb"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")

        // [GrimFox] native build removed: prebuilt .so in manager/src/main/jniLibs

    }

    // [GrimFox] native build removed: prebuilt .so in manager/src/main/jniLibs


    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        prefab = true
    }

}

dependencies {
    implementation(project(":api"))
    implementation(libs.core.ktx)
    implementation(libs.bcpkix.jdk18on)
    implementation(libs.androidx.annotation.jvm)
    implementation(libs.androidx.lifecycle.livedata.core.ktx)

    implementation(libs.boringssl)
    implementation(libs.libcxx)

    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)
}
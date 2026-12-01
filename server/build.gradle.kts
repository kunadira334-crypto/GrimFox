plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.rikka.tools.refine)
    id("kotlin-parcelize")
}

android {
    namespace = "com.grimfox.server"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
        // [GrimFox] native build removed: prebuilt .so in manager/src/main/jniLibs

    }

    // [GrimFox] native build removed: prebuilt .so in manager/src/main/jniLibs


    buildFeatures {
        buildConfig = true
        prefab = true
    }
}

dependencies {
    implementation(libs.androidx.annotation)
    implementation(libs.gson)

    implementation(libs.rikka.parcelablelist)
    annotationProcessor(libs.rikka.refine.annotation.processor)
    implementation(libs.rikka.refine.runtime)
    implementation(libs.rikka.refine.annotation)
    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)

    implementation(libs.androidx.core.ktx)

    implementation(libs.libcxx)

    implementation(project(":aidl"))
    implementation(project(":shared"))
    implementation(project(":api"))
    implementation(project(":provider"))
    implementation(project(":grimsh"))
    implementation(project(":server-shared"))
    compileOnly(project(":server:stub"))
}
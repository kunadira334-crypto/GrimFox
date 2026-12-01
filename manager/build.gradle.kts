import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.rikka.tools.refine)
    id("kotlin-parcelize")
}

val splitAbis = false // [GrimFox] one universal APK
val grimFoxProperties = Properties().apply {
    rootProject.file("grimfox.properties").inputStream().use { load(it) }
}
val grimFoxUpdateRepo = grimFoxProperties.getProperty("update.githubRepo", "").trim()
require(grimFoxUpdateRepo.isEmpty() || (Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+").matches(grimFoxUpdateRepo) &&
    grimFoxUpdateRepo.split('/').none { it == "." || it == ".." })) {
    "update.githubRepo must be empty or a GitHub owner/repository"
}


android {
    // [GrimFox] Robolectric screenshot checks of the Compose UI (no emulator on the build box).
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = providers.gradleProperty("grim.testHeap").getOrElse("1000m")
                // The screens are compared with the pictures in src/test/screenshots and the
                // test fails when one differs. After an intended UI change, record them again:
                //   ./gradlew :manager:testDebugUnitTest -Pgrim.record
                val record = providers.gradleProperty("grim.record").isPresent
                it.systemProperty(
                    if (record) "roborazzi.test.record" else "roborazzi.test.verify", "true"
                )
                it.inputs.files(fileTree("src/test/screenshots"))
                    .withPropertyName("grimScreenshots")
                    .withPathSensitivity(PathSensitivity.RELATIVE)
            }
        }
    }
    namespace = "com.grimfox.manager"

    defaultConfig {
        applicationId = "com.grimfox.manager"
        buildConfigField("String", "GRIMFOX_UPDATE_REPO", "\"$grimFoxUpdateRepo\"")
    }

    // [GrimFox] The project key comes from local.properties (signing.*). When it is not there
    // (a clean checkout, CI) the release is unsigned. Debug always uses the debug key; the release
    // key is never used for a debuggable APK.
    val projectSigning = signingConfigs.getByName("grimfox-project")
        .takeIf { it.storeFile?.isFile == true }
    if (projectSigning == null) {
        logger.lifecycle(
            "[GrimFox] signing.* not set in local.properties: debug uses the debug key, " +
                "release is unsigned."
        )
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            signingConfig = projectSigning
            // [GrimFox] R8 and resource shrinking are enabled. The mapping file is
            // copied to out/mapping (below): keep it with every release to read stack traces.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Release: an APK per ABI plus a universal one. Only the ABIs the server ships its binaries
    // for (server/src/main/jniLibs). Off for other builds, so Studio's run installs one APK.
    // Every APK keeps the same versionCode: the server's update check goes by it.
    splits {
        abi {
            isEnable = splitAbis
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    applicationVariants.all {
        val ts = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyMMddHHmm"))
        outputs.all {
            val outputImpl = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            val abi = outputImpl.getFilter(com.android.build.OutputFile.ABI)
                ?: if (splitAbis) "universal" else null
            val abiSuffix = abi?.let { "-$it" } ?: ""
            // Without the project key the release APK is not signed: say so in its name.
            val unsignedSuffix =
                if (buildType.name == "release" && projectSigning == null) "-unsigned" else ""
            outputImpl.outputFileName =
                "GrimFox_v${versionName}_${versionCode}-${buildType.name}${abiSuffix}${unsignedSuffix}.apk"

            val outDir = File(rootDir, "out")
            val mappingPath = File(outDir, "mapping").absolutePath

            assembleProvider.get().doLast {
                // copy mapping.txt kalau minify aktif
                if (buildType.isMinifyEnabled) {
                    copy {
                        from(mappingFileProvider.get())
                        into(mappingPath)
                        rename {
                            "manager-v${versionName}.txt"
                        }
                    }
                }
            }
        }
    }

    lint {
        checkReleaseBuilds = false
        // [GrimFox] ./gradlew :manager:lintRelease fails on a new problem. Those that were
        // already there at 3.2.1 (mostly strings not translated to zh-CN) are listed in
        // lint-baseline.xml; ./gradlew :manager:updateLintBaselineRelease writes it again.
        abortOnError = true
        baseline = file("lint-baseline.xml")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {

    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit)
    // [GrimFox] screenshot checks
    testImplementation(platform(libs.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.79.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.79.0")
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)
    implementation(libs.colorpicker.compose)

    implementation(libs.compose.coil)

    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.ktx)

    implementation(libs.rikka.compatibility)
    implementation(libs.rikka.parcelablelist)
    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)

    implementation(libs.topjohnwu.libsu.core)
    implementation(libs.topjohnwu.libsu.io)

    implementation(libs.gson)
    implementation(libs.markdown)
    implementation(project(":server"))

    implementation(project(":aidl"))
    implementation(project(":api"))
    implementation(project(":adb"))
    implementation(project(":shared"))
    implementation(project(":provider"))
    implementation(project(":server-shared"))
    // libgrimsh.so (default shell, and the binary other apps exec) plus its broker/bootstrap.
    implementation(project(":grimsh"))
    // libgrimreignite.so: the plugin igniter, run by the plugin service and the server's watchdog.
    implementation(project(":reignite"))
    implementation(libs.sdp.android)
    implementation(libs.material)
    implementation(libs.hiddenapibypass)
    implementation(libs.ansi.library)
    implementation(libs.ansi.library.ktx)

    implementation(libs.sheet.compose.dialogs.core)
    implementation(libs.sheet.compose.dialogs.list)
    implementation(libs.sheet.compose.dialogs.input)
    implementation(libs.capsule)
}
// [GrimFox] The class transforms rewrite signed jars (conscrypt, bouncycastle) on the unit-test
// classpath, which then fail their own signature check under Robolectric. Tests get copies
// without the signature files instead.
tasks.withType<Test>().configureEach {
    val outDir = layout.buildDirectory.dir("grim-unsigned-jars")
    doFirst {
        val test = this as Test
        val dir = outDir.get().asFile.apply { mkdirs() }
        test.classpath = files(test.classpath.files.map { jar ->
            if (!jar.isFile || jar.name.endsWith(".class")) return@map jar
            val signed = runCatching { ZipFile(jar) }.getOrNull()?.use { zip ->
                zip.entries().asSequence().any { it.name.startsWith("META-INF/") && it.name.endsWith(".SF") }
            } ?: false
            if (!signed) return@map jar
            val copy = File(dir, "${jar.parentFile.parentFile.name}-${jar.name.removeSuffix(".jar")}.jar")
            if (!copy.exists()) {
                ZipFile(jar).use { zip ->
                    ZipOutputStream(copy.outputStream().buffered()).use { out ->
                        zip.entries().asSequence()
                            .filterNot {
                                it.name.startsWith("META-INF/") &&
                                    (it.name.endsWith(".SF") || it.name.endsWith(".RSA") ||
                                        it.name.endsWith(".DSA") || it.name.endsWith(".EC"))
                            }
                            .forEach { e ->
                                out.putNextEntry(ZipEntry(e.name))
                                if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                                out.closeEntry()
                            }
                    }
                }
            }
            copy
        })
    }
}

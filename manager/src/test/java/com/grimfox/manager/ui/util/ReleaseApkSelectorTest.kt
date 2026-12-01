package com.grimfox.manager.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseApkSelectorTest {
    private fun apk(abi: String, code: Int = 32300) = ReleaseApkAsset(
        "GrimFox_v3.2.3_${code}-release-${abi}_2611291200.apk", "https://example.com/$code/$abi.apk")
    private val assets = listOf(apk("universal"), apk("armeabi-v7a"), apk("x86_64"), apk("arm64-v8a"))

    @Test fun prefersFirstSupportedAbiRegardlessOfAssetOrder() {
        val result = selectReleaseApk(assets, listOf("arm64-v8a", "armeabi-v7a"))
        assertEquals("https://example.com/32300/arm64-v8a.apk", result?.downloadUrl)
        assertEquals(32300, result?.versionCode)
    }
    @Test fun supports32BitAndX86_64Devices() {
        assertEquals(apk("armeabi-v7a").downloadUrl, selectReleaseApk(assets, listOf("armeabi-v7a"))?.downloadUrl)
        assertEquals(apk("x86_64").downloadUrl, selectReleaseApk(assets, listOf("x86_64", "x86"))?.downloadUrl)
    }
    @Test fun fallsBackToUniversal() {
        assertEquals(apk("universal").downloadUrl, selectReleaseApk(assets, listOf("x86"))?.downloadUrl)
    }
    @Test fun rejectsOtherAppsOverflowAndUnsupportedAbis() {
        val invalid = listOf(
            ReleaseApkAsset("demo-grimsh-release.apk", "https://example.com/demo.apk"),
            ReleaseApkAsset("AnotherApp_v3_32300-release-arm64-v8a.apk", "https://example.com/other.apk"),
            ReleaseApkAsset("GrimFox_v3_999999999999999999999-release-arm64-v8a.apk", "https://example.com/overflow.apk"))
        assertNull(selectReleaseApk(invalid, listOf("arm64-v8a")))
        assertNull(selectReleaseApk(listOf(apk("arm64-v8a")), listOf("armeabi-v7a")))
    }
    @Test fun acceptsTheActualUniversalReleaseFilename() {
        val universal = ReleaseApkAsset("GrimFox_v3.2.3_32300-release.apk", "https://example.com/release.apk")
        assertEquals(32300, selectReleaseApk(listOf(universal), listOf("arm64-v8a"))?.versionCode)
    }
    @Test fun rejectsLegacyBrandDebugUnsignedAndNonHttps() {
        val names = listOf("GrimManager_v3.2.3_32300-release-arm64-v8a.apk",
            "GrimFox_v3.2.3_32300-debug.apk", "GrimFox_v3.2.3_32300-release-unsigned.apk",
            "GrimFox_v3.2.3_32300-release_debug.apk")
        assertNull(selectReleaseApk(names.map { ReleaseApkAsset(it, "https://example.com/a.apk") }, listOf("arm64-v8a")))
        assertNull(selectReleaseApk(listOf(ReleaseApkAsset("GrimFox_v3.2.3_32300-release.apk", "http://example.com/a.apk")), listOf("arm64-v8a")))
    }
    @Test fun choosesNewestCodeWithinPreferredAbi() {
        val candidates = listOf(apk("arm64-v8a", 32300), apk("arm64-v8a", 32400), apk("universal", 32500))
        assertEquals(32400, selectReleaseApk(candidates, listOf("arm64-v8a"))?.versionCode)
    }
}

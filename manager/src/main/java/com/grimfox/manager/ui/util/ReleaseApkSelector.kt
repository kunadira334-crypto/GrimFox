package com.grimfox.manager.ui.util

/** A signed-app candidate listed in the project's configured release feed. */
internal data class ReleaseApkAsset(val name: String, val downloadUrl: String)
internal data class SelectedReleaseApk(val versionCode: Int, val downloadUrl: String)

// Mirrors manager/build.gradle.kts. An omitted ABI means the universal build.
// Debug, unsigned, other brands, unsupported ABIs and overflowed version codes are rejected.
private val releaseApkName = Regex(
    """^GrimFox_v.+?_(\d+)-release(?:-(arm64-v8a|armeabi-v7a|x86_64|universal))?(?:_[0-9]{10,14})?\.apk$""",
    RegexOption.IGNORE_CASE
)

internal fun selectReleaseApk(assets: List<ReleaseApkAsset>, supportedAbis: List<String>): SelectedReleaseApk? {
    val parsed = assets.mapNotNull { asset ->
        val match = releaseApkName.matchEntire(asset.name) ?: return@mapNotNull null
        val code = match.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
        if (!asset.downloadUrl.startsWith("https://")) return@mapNotNull null
        val abi = match.groupValues[2].ifEmpty { "universal" }.lowercase()
        abi to SelectedReleaseApk(code, asset.downloadUrl)
    }
    for (abi in supportedAbis + "universal") {
        parsed.filter { it.first == abi.lowercase() }.maxByOrNull { it.second.versionCode }
            ?.let { return it.second }
    }
    return null
}

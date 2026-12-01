package com.grimfox.manager.ui.util

import com.grimfox.manager.BuildConfig

/** Only an explicitly configured GrimFox repository is used. There is no upstream fallback. */
internal object GrimFoxProject {
    val releaseApiUrl: String? get() = releaseApiUrlFor(BuildConfig.GRIMFOX_UPDATE_REPO)
    val repositoryUrl: String? get() = normalizedRepository(BuildConfig.GRIMFOX_UPDATE_REPO)
        ?.let { "https://github.com/$it" }
}

internal fun normalizedRepository(value: String): String? {
    val repo = value.trim()
    return repo.takeIf { Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+").matches(it) &&
        it.split('/').none { part -> part == "." || part == ".." } }
}

internal fun releaseApiUrlFor(repository: String): String? = normalizedRepository(repository)
    ?.let { "https://api.github.com/repos/$it/releases/latest" }

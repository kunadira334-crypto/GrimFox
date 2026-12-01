package com.grimfox.manager.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GrimFoxProjectTest {
    @Test fun emptyConfigurationHasNoUpstreamFallback() {
        assertNull(releaseApiUrlFor(""))
        assertNull(releaseApiUrlFor("   "))
    }
    @Test fun usesOnlyTheExplicitRepository() {
        assertEquals("https://api.github.com/repos/owner/GrimFox/releases/latest", releaseApiUrlFor("owner/GrimFox"))
    }
    @Test fun trimsTheRepositorySetting() {
        assertEquals("team-name/grimfox-app", normalizedRepository("  team-name/grimfox-app  "))
    }
    @Test fun rejectsUrlsTraversalAndExtraPaths() {
        listOf("https://github.com/owner/repo", "owner/repo/releases", "owner/..", "./repo",
            "owner//repo", "owner/repo?token=x", "owner/re po").forEach { assertNull(normalizedRepository(it)) }
    }
}

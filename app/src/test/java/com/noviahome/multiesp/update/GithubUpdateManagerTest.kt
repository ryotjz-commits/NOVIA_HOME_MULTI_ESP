package com.noviahome.multiesp.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubUpdateManagerTest {
    @Test fun comparesNumericSegmentsRatherThanStrings() {
        assertTrue(GithubUpdateManager.isNewer("v1.0.10", "1.0.9"))
        assertTrue(GithubUpdateManager.isNewer("1.1.0", "1.0.99"))
        assertFalse(GithubUpdateManager.isNewer("v1.0.1", "1.0.1"))
        assertFalse(GithubUpdateManager.isNewer("1.0.0", "1.0.1"))
    }
}

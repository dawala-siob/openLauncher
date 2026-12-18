package io.github.bonfiglioalessio.openlauncher.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingMigrationTest {

    @Test
    fun `fresh install has no existing setup so the guide shows`() {
        assertFalse(hasExistingSetupKeys(emptyList()))
    }

    @Test
    fun `batch 3A keys alone do not count as an existing setup`() {
        assertFalse(hasExistingSetupKeys(BATCH_3A_PREF_KEYS))
    }

    @Test
    fun `any pre-guide preference marks an existing setup`() {
        assertTrue(hasExistingSetupKeys(listOf("theme_mode")))
        assertTrue(hasExistingSetupKeys(BATCH_3A_PREF_KEYS + "hidden_app_keys"))
    }
}

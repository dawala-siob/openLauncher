package io.github.bonfiglioalessio.openlauncher.data.backup

import io.github.bonfiglioalessio.openlauncher.data.repository.AutoBackupPrefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupTest {

    private val week = AUTO_BACKUP_INTERVAL_MILLIS
    private val enabled = AutoBackupPrefs(enabled = true, treeUri = "content://tree/backup")

    @Test
    fun `disabled or no folder is never due`() {
        assertFalse(isAutoBackupDue(enabled.copy(enabled = false), nowMillis = week * 10))
        assertFalse(isAutoBackupDue(enabled.copy(treeUri = null), nowMillis = week * 10))
        assertFalse(isAutoBackupDue(enabled.copy(treeUri = " "), nowMillis = week * 10))
    }

    @Test
    fun `first backup is due immediately once enabled with a folder`() {
        assertTrue(isAutoBackupDue(enabled.copy(lastAtMillis = 0L), nowMillis = 1_000L))
    }

    @Test
    fun `due exactly after seven days, not before`() {
        val last = 1_000_000L
        assertFalse(isAutoBackupDue(enabled.copy(lastAtMillis = last), nowMillis = last + week - 1))
        assertTrue(isAutoBackupDue(enabled.copy(lastAtMillis = last), nowMillis = last + week))
    }

    @Test
    fun `clock moved backwards does not stall backups`() {
        val last = 10 * week
        assertTrue(isAutoBackupDue(enabled.copy(lastAtMillis = last), nowMillis = last - week))
    }
}

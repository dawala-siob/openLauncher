package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogTest {

    private fun report(index: Int): String = CrashLog.formatReport(
        threadName = "main",
        throwable = RuntimeException("boom-$index"),
        appVersion = "1.6.0-rc.5",
        deviceModel = "motorola moto g86",
        androidRelease = "16",
        timestampMillis = 1_700_000_000_000L + index * 1_000L,
    )

    @Test
    fun `report carries version device and stack trace`() {
        val text = report(1)
        assertTrue(text.startsWith("=== "))
        assertTrue(text.contains("App: Siobi Launcher 1.6.0-rc.5"))
        assertTrue(text.contains("Device: motorola moto g86 (Android 16)"))
        assertTrue(text.contains("boom-1"))
        assertEquals(1, CrashLog.countReports(text))
    }

    @Test
    fun `trim keeps only the newest five reports`() {
        val all = (1..8).joinToString("") { report(it) }
        val trimmed = CrashLog.trim(all)
        assertEquals(CrashLog.MAX_REPORTS, CrashLog.countReports(trimmed))
        assertTrue(trimmed.contains("boom-8"))
        assertTrue(!trimmed.contains("boom-3"))
        assertTrue(trimmed.contains("boom-4"))
    }

    @Test
    fun `trim bounds total size`() {
        val huge = (1..5).joinToString("") { index ->
            CrashLog.formatReport(
                threadName = "main",
                throwable = RuntimeException("x".repeat(200_000) + index),
                appVersion = "1.6.0-rc.5",
                deviceModel = "motorola",
                androidRelease = "16",
                timestampMillis = 1_700_000_000_000L,
            )
        }
        val trimmed = CrashLog.trim(huge)
        assertTrue(trimmed.toByteArray(Charsets.UTF_8).size <= CrashLog.MAX_BYTES)
    }

    @Test
    fun `empty log counts zero`() {
        assertEquals(0, CrashLog.countReports(""))
        assertEquals("", CrashLog.trim(""))
    }
}

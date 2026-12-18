package io.github.bonfiglioalessio.openlauncher.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Robolectric provides the real `org.json` the parser is built on. */
@RunWith(RobolectricTestRunner::class)
class UpdateInfoTest {

    private val validJson = """
        {
          "versionCode": 29,
          "versionName": "1.6.0-rc.4",
          "apkUrl": "https://github.com/dawala-siob/openLauncher/releases/download/terbaru/OpenLauncher.apk",
          "sha256": "43AE05E0314D3AAAE93ADDA18DAABDE058CDEEE67C78DD2162EECF6055F071EC",
          "releaseNotes": "Catatan rilis"
        }
    """.trimIndent()

    @Test
    fun `parse accepts a well-formed version json and lowercases the hash`() {
        val info = UpdateInfo.parse(validJson)
        assertEquals(29, info?.versionCode)
        assertEquals("1.6.0-rc.4", info?.versionName)
        assertEquals(
            "43ae05e0314d3aaae93adda18daabde058cdeee67c78dd2162eecf6055f071ec",
            info?.sha256,
        )
        assertEquals("Catatan rilis", info?.releaseNotes)
    }

    @Test
    fun `parse rejects malformed or untrusted metadata`() {
        assertNull(UpdateInfo.parse("bukan json"))
        assertNull(UpdateInfo.parse("{}"))
        // Plain HTTP downloads are never trusted.
        assertNull(UpdateInfo.parse(validJson.replace("https://", "http://")))
        // A hash that is not 64 hex chars is rejected.
        assertNull(UpdateInfo.parse(validJson.replace("43AE05E0", "xyz")))
        assertNull(UpdateInfo.parse(validJson.replace("\"versionCode\": 29", "\"versionCode\": 0")))
    }

    @Test
    fun `isNewerThan compares version codes only`() {
        val info = UpdateInfo.parse(validJson)!!
        assertTrue(info.isNewerThan(28))
        assertFalse(info.isNewerThan(29))
        assertFalse(info.isNewerThan(30))
    }

    @Test
    fun `sha256Hex matches known digests for bytes and files`() {
        // SHA-256 of the empty input and of "abc" (FIPS 180-4 examples).
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            sha256Hex(ByteArray(0)),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc".toByteArray()),
        )
        val file = File.createTempFile("update-hash", ".bin").apply {
            writeBytes("abc".toByteArray())
            deleteOnExit()
        }
        assertEquals(sha256Hex("abc".toByteArray()), sha256Hex(file))
    }
}

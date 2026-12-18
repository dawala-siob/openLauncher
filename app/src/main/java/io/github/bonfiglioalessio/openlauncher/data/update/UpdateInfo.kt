package io.github.bonfiglioalessio.openlauncher.data.update

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Metadata published next to the APK in the `terbaru` GitHub release as
 * `version.json`. The in-app updater only trusts an update whose SHA-256
 * matches [sha256] and whose signing certificate matches the installed app.
 */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val releaseNotes: String = "",
) {
    fun isNewerThan(installedVersionCode: Int): Boolean = versionCode > installedVersionCode

    companion object {
        /** Parses `version.json`; returns null for anything malformed or untrusted. */
        fun parse(json: String): UpdateInfo? = runCatching {
            val obj = JSONObject(json)
            val info = UpdateInfo(
                versionCode = obj.getInt("versionCode"),
                versionName = obj.getString("versionName").trim(),
                apkUrl = obj.getString("apkUrl").trim(),
                sha256 = obj.getString("sha256").trim().lowercase(),
                releaseNotes = obj.optString("releaseNotes").trim(),
            )
            info.takeIf {
                it.versionCode > 0 &&
                    it.versionName.isNotBlank() &&
                    it.apkUrl.startsWith("https://") &&
                    it.sha256.matches(Regex("[0-9a-f]{64}"))
            }
        }.getOrNull()
    }
}

/** Lowercase hex SHA-256 of [bytes]. */
fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

/** Lowercase hex SHA-256 of [file], streamed so large APKs stay off the heap. */
fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().toHex()
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

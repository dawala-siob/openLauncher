package io.github.bonfiglioalessio.openlauncher.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app updater for the fork's own releases.
 *
 * Checks `version.json` from the `terbaru` GitHub release at most once a day
 * in the background (failures are silent) or on demand from Settings. A
 * downloaded APK is only handed to the Android installer after its SHA-256
 * matches `version.json` and its signing certificate matches the installed
 * app, so a tampered or differently-signed build can never replace this one.
 * The user still confirms the install in the system installer.
 */
object UpdateManager {

    const val VERSION_JSON_URL =
        "https://github.com/dawala-siob/openLauncher/releases/download/terbaru/version.json"

    private const val PREFS_NAME = "openlauncher_updates"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_PENDING_VERSION_CODE = "pending_version_code"
    private const val KEY_PENDING_VERSION_NAME = "pending_version_name"
    private const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    private const val TIMEOUT_MS = 15_000

    sealed interface CheckResult {
        data class UpdateAvailable(val info: UpdateInfo) : CheckResult
        data object UpToDate : CheckResult
        data object Failed : CheckResult
    }

    fun installedVersionCode(context: Context): Int = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
    }.getOrDefault(0)

    fun installedVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    /** Version name of an update found by the daily check, if still pending. */
    fun pendingUpdateVersionName(context: Context): String? {
        val prefs = prefs(context)
        val code = prefs.getInt(KEY_PENDING_VERSION_CODE, 0)
        if (code <= installedVersionCode(context)) return null
        return prefs.getString(KEY_PENDING_VERSION_NAME, null)
    }

    /**
     * Daily background check: does nothing when the last check is younger
     * than 24 hours, and never surfaces errors. A found update is remembered
     * so Settings can show it.
     */
    suspend fun checkDailyIfDue(context: Context) {
        val prefs = prefs(context)
        val last = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        if (System.currentTimeMillis() - last < CHECK_INTERVAL_MS) return
        check(context)
    }

    suspend fun check(context: Context): CheckResult = withContext(Dispatchers.IO) {
        val info = runCatching { fetchVersionInfo() }.getOrNull()
            ?: return@withContext CheckResult.Failed
        prefs(context).edit()
            .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
            .apply {
                if (info.isNewerThan(installedVersionCode(context))) {
                    putInt(KEY_PENDING_VERSION_CODE, info.versionCode)
                    putString(KEY_PENDING_VERSION_NAME, info.versionName)
                } else {
                    remove(KEY_PENDING_VERSION_CODE)
                    remove(KEY_PENDING_VERSION_NAME)
                }
            }
            .apply()
        if (info.isNewerThan(installedVersionCode(context))) {
            CheckResult.UpdateAvailable(info)
        } else {
            CheckResult.UpToDate
        }
    }

    /**
     * Downloads the APK, verifies SHA-256 and signing certificate, then
     * opens the system installer. Returns false on any failure; nothing is
     * installed without the user's confirmation in the installer.
     */
    suspend fun downloadVerifyAndInstall(
        context: Context,
        info: UpdateInfo,
        onProgress: (percent: Int) -> Unit,
    ): Boolean {
        val apk = withContext(Dispatchers.IO) {
            runCatching { downloadApk(context, info, onProgress) }.getOrNull()
        } ?: return false
        val verified = withContext(Dispatchers.IO) {
            sha256Hex(apk).equals(info.sha256, ignoreCase = true) &&
                hasSameSignatureAsInstalled(context, apk)
        }
        if (!verified) {
            apk.delete()
            return false
        }
        return openInstaller(context, apk)
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /** Opens the system screen where the user allows installs from this app. */
    fun openInstallPermissionSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun fetchVersionInfo(): UpdateInfo? {
        val connection = openConnection(VERSION_JSON_URL)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return UpdateInfo.parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (percent: Int) -> Unit,
    ): File? {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "SiobiLauncher-${info.versionName}.apk")
        val partial = File(dir, target.name + ".part")
        val connection = openConnection(info.apkUrl)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        if (target.exists()) target.delete()
        return if (partial.renameTo(target)) target else null
    }

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SiobiLauncher-Updater")
        }

    private fun hasSameSignatureAsInstalled(context: Context, apk: File): Boolean {
        val installed = signingCertificateDigests(context, context.packageName, null)
        val candidate = signingCertificateDigests(context, null, apk.absolutePath)
        return installed.isNotEmpty() && installed == candidate
    }

    private fun signingCertificateDigests(
        context: Context,
        packageName: String?,
        archivePath: String?,
    ): Set<String> = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val info = if (archivePath != null) {
            pm.getPackageArchiveInfo(archivePath, flags)
        } else {
            pm.getPackageInfo(packageName!!, flags)
        } ?: return emptySet()
        val signingInfo = info.signingInfo ?: return emptySet()
        val signatures = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        signatures.map { sha256Hex(it.toByteArray()) }.toSet()
    }.getOrDefault(emptySet())

    private fun openInstaller(context: Context, apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        true
    }.getOrDefault(false)
}

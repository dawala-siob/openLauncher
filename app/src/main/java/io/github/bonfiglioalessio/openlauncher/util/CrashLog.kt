package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Local-only crash reports: never uploaded; the user exports them from Settings if they wish. */
object CrashLog {
    const val FILE_NAME = "crash_log.txt"
    const val MAX_REPORTS = 5
    const val MAX_BYTES = 256 * 1024
    private const val HEADER_PREFIX = "=== "

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun formatReport(
        threadName: String,
        throwable: Throwable,
        appVersion: String,
        deviceModel: String,
        androidRelease: String,
        timestampMillis: Long,
    ): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMillis))
        return buildString {
            append("$HEADER_PREFIX$timestamp [$threadName] ===\n")
            append("App: Siobi Launcher $appVersion\n")
            append("Device: $deviceModel (Android $androidRelease)\n")
            append(throwable.stackTraceToString())
            append("\n")
        }
    }

    /** Reports are separated by their `=== ` header line; old-format entries count too. */
    fun countReports(content: String): Int =
        content.lineSequence().count { it.startsWith(HEADER_PREFIX) }

    /**
     * Keeps only the newest [MAX_REPORTS] reports and at most [MAX_BYTES] bytes,
     * dropping whole old reports first so no report is left half-cut at the top.
     */
    fun trim(content: String): String {
        var result = content
        val headerIndexes = result.lineSequence()
            .runningFold(0) { offset, line -> offset + line.length + 1 }
            .toList()
        val starts = result.split("\n").indices
            .filter { result.split("\n")[it].startsWith(HEADER_PREFIX) }
            .map { headerIndexes[it] }
        if (starts.size > MAX_REPORTS) {
            result = result.substring(starts[starts.size - MAX_REPORTS])
        }
        if (result.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            // Drop oldest whole reports until it fits; a single huge report is tail-cut.
            while (countReports(result) > 1 &&
                result.toByteArray(Charsets.UTF_8).size > MAX_BYTES
            ) {
                val nextHeader = result.indexOf("\n$HEADER_PREFIX", startIndex = 1)
                if (nextHeader < 0) break
                result = result.substring(nextHeader + 1)
            }
            if (result.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
                result = result.takeLast(MAX_BYTES / 2)
            }
        }
        return result
    }

    fun append(context: Context, threadName: String, throwable: Throwable) {
        val appVersion = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "?" }
        val report = formatReport(
            threadName = threadName,
            throwable = throwable,
            appVersion = appVersion,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidRelease = Build.VERSION.RELEASE ?: "?",
            timestampMillis = System.currentTimeMillis(),
        )
        val file = file(context)
        val existing = if (file.exists()) runCatching { file.readText() }.getOrDefault("") else ""
        file.writeText(trim(existing + report))
    }

    fun count(context: Context): Int {
        val file = file(context)
        if (!file.exists()) return 0
        return runCatching { countReports(file.readText()) }.getOrDefault(0)
    }

    fun clear(context: Context): Boolean = runCatching { file(context).delete() }.getOrDefault(false)
}

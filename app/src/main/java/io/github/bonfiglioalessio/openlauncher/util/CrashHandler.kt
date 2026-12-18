package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context

/**
 * Writes uncaught exceptions to the local crash log (see [CrashLog]) before
 * delegating to the default handler, so the OS crash dialog / process kill
 * still fires. Nothing is uploaded; the user can export or delete the log
 * from Settings > About.
 */
class CrashHandler(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(t: Thread, e: Throwable) {
        try {
            CrashLog.append(context, t.name, e)
        } catch (_: Exception) {
            // Never let the crash handler itself crash
        }
        defaultHandler?.uncaughtException(t, e)
    }
}

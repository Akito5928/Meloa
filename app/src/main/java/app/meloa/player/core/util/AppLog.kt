package app.meloa.player.core.util

import android.util.Log

/** Thin logging wrapper (kept JVM-safe for unit tests). Logs stay on the device; nothing is transmitted. */
object AppLog {
    private const val TAG = "Meloa"

    fun d(msg: String) = safe { Log.d(TAG, msg) }
    fun w(msg: String, t: Throwable? = null) = safe { if (t != null) Log.w(TAG, msg, t) else Log.w(TAG, msg) }
    fun e(msg: String, t: Throwable? = null) = safe { if (t != null) Log.e(TAG, msg, t) else Log.e(TAG, msg) }

    private inline fun safe(block: () -> Unit) {
        try { block() } catch (_: Throwable) { }
    }
}

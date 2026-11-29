package com.irregular.xenopowermeter.notification

import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log

/**
 * Picks which "live surface" carries the real-time measurement notification,
 * in priority order:
 *
 * 1. [Mode.ISLAND] — Xiaomi HyperOS 超级岛 (OS3 focus-notification template),
 *    when the OS advertises the island feature and the app holds the focus
 *    notification permission. Detection per the Xiaomi developer docs:
 *    `persist.sys.feature.island` via SystemProperties reflection, the
 *    `notification_focus_protocol` Settings.System key (1=OS1, 2=OS2, 3=OS3
 *    island), and the `canShowFocus` content call for the permission.
 * 2. [Mode.LIVE_UPDATE] — Google Live Updates (Android 16 QPR1+ promoted
 *    ongoing notification). Both the OS API and the user's per-app toggle
 *    must be on; OEMs ship the API on Android 16+/17 devices while the
 *    toggle defaults to off (Xiaomi/OPPO: user enables manually; vivo: not
 *    exposed at all as of the probed builds).
 * 3. [Mode.PLAIN] — the classic ongoing notification, everywhere else.
 *
 * The result is cached per process: every probe is either a property read,
 * a Settings row read, or (only on island-capable builds) one binder call,
 * and the sample loop notifies at 1 Hz. Call [invalidate] after the user
 * flips a relevant system setting to re-run detection.
 */
object LiveNotificationRouter {

    private const val TAG = "LiveNotifRouter"

    enum class Mode {
        /** HyperOS focus notification carrying the island JSON payload. */
        ISLAND,

        /** Promoted ongoing notification (Google Live Updates). */
        LIVE_UPDATE,

        /** Plain ongoing notification, no special surface. */
        PLAIN
    }

    @Volatile
    private var cached: Mode? = null

    fun mode(context: Context): Mode {
        cached?.let { return it }
        val resolved = detect(context.applicationContext)
        cached = resolved
        Log.d(TAG, "notification mode = $resolved")
        return resolved
    }

    /** Re-run detection on the next [mode] call. */
    fun invalidate() {
        cached = null
    }

    private fun detect(context: Context): Mode {
        // 1. Xiaomi island: OS must advertise it AND the app must hold the
        // focus-notification permission, or the island silently drops the
        // push. Permission check is a binder call — only made on island-
        // capable builds, and the result is cached with the mode.
        val featureIsland = sysPropBoolean("persist.sys.feature.island", false)
        val focusProtocol = try {
            Settings.System.getInt(context.contentResolver, "notification_focus_protocol", 0)
        } catch (e: Exception) {
            0
        }
        if (featureIsland || focusProtocol >= 3) {
            if (hasFocusPermission(context)) return Mode.ISLAND
            Log.d(TAG, "island supported but focus permission off; falling through")
        }

        // 2. Google Live Updates: needs API 36 (Android 16 QPR1). The method
        // itself landed in the same release, but QPR updates keep the API
        // level, so the try/catch also covers Android 16.0 devices without
        // the promoted-notification stack.
        if (Build.VERSION.SDK_INT >= 36 && canPostPromotedNotifications(context)) {
            return Mode.LIVE_UPDATE
        }

        return Mode.PLAIN
    }

    private fun sysPropBoolean(key: String, def: Boolean): Boolean = try {
        val clazz = Class.forName("android.os.SystemProperties")
        val method = clazz.getDeclaredMethod(
            "getBoolean", String::class.java, Boolean::class.javaPrimitiveType
        )
        (method.invoke(null, key, def) as? Boolean) ?: def
    } catch (e: Exception) {
        def
    }

    private fun hasFocusPermission(context: Context): Boolean = try {
        val uri = Uri.parse("content://miui.statusbar.notification.public")
        val extras = Bundle().apply { putString("package", context.packageName) }
        context.contentResolver.call(uri, "canShowFocus", null, extras)
            ?.getBoolean("canShowFocus", false) ?: false
    } catch (e: Exception) {
        false
    }

    private fun canPostPromotedNotifications(context: Context): Boolean = try {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.canPostPromotedNotifications()
    } catch (e: Exception) {
        Log.d(TAG, "canPostPromotedNotifications unavailable: $e")
        false
    }
}

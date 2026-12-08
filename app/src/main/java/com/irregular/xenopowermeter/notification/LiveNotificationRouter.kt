package com.irregular.xenopowermeter.notification

import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log

/**
 * Probes which "live surfaces" this device can carry for the real-time
 * measurement notification:
 *
 * 1. [islandAvailable] — Xiaomi HyperOS 超级岛 (OS3 focus-notification
 *    template), when the OS advertises the island feature and the app holds
 *    the focus notification permission. Detection per the Xiaomi developer
 *    docs: `persist.sys.feature.island` via SystemProperties reflection, the
 *    `notification_focus_protocol` Settings.System key (1=OS1, 2=OS2, 3=OS3
 *    island), and the `canShowFocus` content call for the permission.
 * 2. [liveUpdateAvailable] — Google Live Updates (Android 16 QPR1+ promoted
 *    ongoing notification). Both the OS API and the user's per-app toggle
 *    must be on; OEMs ship the API on Android 16+/17 devices while the
 *    toggle defaults to off (Xiaomi/OPPO: user enables manually; vivo: not
 *    exposed at all as of the probed builds).
 *
 * 3. Everything else falls back to the classic plain ongoing notification.
 *
 * The user picks a surface explicitly in settings; unsupported picks are
 * answered by these probes (the settings page shows an "unsupported" hint)
 * and the notification pipeline falls back to the plain template.
 *
 * Every probe is either a property read, a Settings row read, or (only on
 * island-capable builds) one binder call — all cached per process. Call
 * [invalidate] after the user flips a relevant system setting to re-run
 * detection.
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
    private var islandCache: Boolean? = null

    @Volatile
    private var liveUpdateCache: Boolean? = null

    /** Whether this device can carry the HyperOS 超级岛 surface. */
    fun islandAvailable(context: Context): Boolean {
        islandCache?.let { return it }
        val available = detectIsland(context.applicationContext)
        islandCache = available
        Log.d(TAG, "island available = $available")
        return available
    }

    /** Whether this device can carry the Google Live Updates surface. */
    fun liveUpdateAvailable(context: Context): Boolean {
        liveUpdateCache?.let { return it }
        val available = detectLiveUpdate(context.applicationContext)
        liveUpdateCache = available
        Log.d(TAG, "live update available = $available")
        return available
    }

    /** Re-run detection on the next probe call. */
    fun invalidate() {
        islandCache = null
        liveUpdateCache = null
    }

    private fun detectIsland(context: Context): Boolean {
        // Xiaomi island: OS must advertise it AND the app must hold the
        // focus-notification permission, or the island silently drops the
        // push. Permission check is a binder call — only made on island-
        // capable builds.
        val featureIsland = sysPropBoolean("persist.sys.feature.island", false)
        val focusProtocol = try {
            Settings.System.getInt(context.contentResolver, "notification_focus_protocol", 0)
        } catch (e: Exception) {
            0
        }
        return (featureIsland || focusProtocol >= 3) && hasFocusPermission(context)
    }

    private fun detectLiveUpdate(context: Context): Boolean {
        // Google Live Updates: needs API 36 (Android 16 QPR1). The method
        // itself landed in the same release, but QPR updates keep the API
        // level, so the try/catch also covers Android 16.0 devices without
        // the promoted-notification stack.
        return Build.VERSION.SDK_INT >= 36 && canPostPromotedNotifications(context)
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

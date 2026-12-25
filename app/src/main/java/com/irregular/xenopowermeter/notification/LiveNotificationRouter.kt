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
 * 1. [islandSupported] — Xiaomi HyperOS 超级岛 (OS3 focus-notification
 *    template) capability advertised by the OS: `persist.sys.feature.island`
 *    via SystemProperties reflection, or `notification_focus_protocol >= 3`
 *    from Settings.System (1=OS1, 2=OS2, 3=OS3 island).
 *    [islandAvailable] additionally requires the app's `canShowFocus` content
 *    permission, checked separately so a supported device can still be
 *    recognised before that permission is granted.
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
    private var islandSupportCache: Boolean? = null

    @Volatile
    private var islandPermissionCache: Boolean? = null

    @Volatile
    private var liveUpdateCache: Boolean? = null

    /** Whether the installed ROM advertises the HyperOS 超级岛 capability. */
    fun islandSupported(context: Context): Boolean {
        islandSupportCache?.let { return it }
        val supported = detectIslandSupport(context.applicationContext)
        islandSupportCache = supported
        Log.d(TAG, "island supported = $supported")
        return supported
    }

    /** Whether this app is currently allowed to use the island focus surface. */
    fun islandAvailable(context: Context): Boolean =
        islandSupported(context) && hasCachedIslandPermission(context)

    private fun hasCachedIslandPermission(context: Context): Boolean {
        islandPermissionCache?.let { return it }
        val granted = hasFocusPermission(context.applicationContext)
        islandPermissionCache = granted
        Log.d(TAG, "island focus permission = $granted")
        return granted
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
        islandSupportCache = null
        islandPermissionCache = null
        liveUpdateCache = null
    }

    private fun detectIslandSupport(context: Context): Boolean {
        val featureIsland = sysPropBoolean("persist.sys.feature.island", false)
        val focusProtocol = try {
            Settings.System.getInt(context.contentResolver, "notification_focus_protocol", 0)
        } catch (e: Exception) {
            0
        }
        return featureIsland || focusProtocol >= 3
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

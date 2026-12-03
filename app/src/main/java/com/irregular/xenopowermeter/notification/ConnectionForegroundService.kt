package com.irregular.xenopowermeter.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.irregular.xenopowermeter.AppSettings

/**
 * Runs for the duration of the USB device connection — not the recording
 * session — and exists for exactly one reason: holding the process at
 * foreground priority so OEM battery savers cannot tear down the USB sample
 * stream while the activity is backgrounded or the screen is off.
 *
 * Android requires a foreground service to post a notification. The anchor
 * reuses [IslandHelper.NOTIFICATION_ID], so the tray keeps showing one
 * entry, and its content follows the notification preference:
 *
 *  - enabled: a plain live-measurement entry (same id and channel). The
 *    sample loop's periodic notify() with the same id keeps refreshing the
 *    readings. The island and promoted Live Updates surfaces inside the
 *    notification are recording-gated in [IslandHelper] — a bare connection
 *    never pops the island, only the tray entry shows live data.
 *  - disabled: a silent IMPORTANCE_MIN keep-alive entry on its own channel,
 *    so the preference stays honored while the process keeps its priority.
 *
 * START_NOT_STICKY: a dead recording session must not be silently restarted
 * by the system; the user starts the next one from the UI.
 */
class ConnectionForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        // Must be called promptly after startForegroundService. The anchor
        // already carries the live-measurement layout (zeros until the first
        // 1 Hz refresh); the island payloads are recording-gated inside the
        // builder, so a connection anchor is always the plain entry.
        val anchor = if (AppSettings.notificationEnabled) {
            IslandHelper.buildLiveMeasurementNotification(this, 0f, 0f, 0f, isRecording = false)
        } else {
            IslandHelper.buildKeepAliveNotification(this)
        }
        ServiceCompat.startForeground(
            this,
            IslandHelper.NOTIFICATION_ID,
            anchor,
            type
        )
        return START_NOT_STICKY
    }

    companion object {
        /**
         * Connection established: raise the process to foreground priority.
         * Also re-invoked when the notification preference changes while the
         * service is running, to swap the anchor notification in place.
         */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ConnectionForegroundService::class.java)
            )
        }

        /** Connection ended: release the priority. No-op when not running. */
        fun stop(context: Context) {
            context.stopService(Intent(context, ConnectionForegroundService::class.java))
        }
    }
}

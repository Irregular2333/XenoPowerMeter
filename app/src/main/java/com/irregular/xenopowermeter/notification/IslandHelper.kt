package com.irregular.xenopowermeter.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.AppSettings.ChipMetric
import com.irregular.xenopowermeter.AppSettings.NotificationMetric
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.data.converter.DataConverter
import org.json.JSONObject

object IslandHelper {

    private const val CHANNEL_ID = "power_meter_live"
    // Shared with RecordingForegroundService: one tray entry does two jobs.
    internal const val NOTIFICATION_ID = 1001
    private const val PREF_NAME = "island_helper"
    private const val KEY_RECORDING_START_MS = "recording_start_ms"

    private var notificationManager: NotificationManager? = null
    private var quotes: List<String> = emptyList()
    private var currentQuote: String = ""
    private var recordingStartTimeMs: Long = 0L
    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        recordingStartTimeMs = prefs?.getLong(KEY_RECORDING_START_MS, 0L) ?: 0L
        createChannel(context)
        loadQuotes(context)
    }

    private fun loadQuotes(context: Context) {
        try {
            context.assets.open("island_quotes.txt").use { stream ->
                quotes = stream.bufferedReader().readLines().filter { it.isNotBlank() }
            }
        } catch (e: Exception) {
            quotes = listOf("XenoPowerMeter")
        }
    }

    private fun getRandomQuote(): String {
        if (currentQuote.isEmpty()) {
            currentQuote = if (quotes.isNotEmpty()) quotes.random() else "XenoPowerMeter"
        }
        return currentQuote
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.island_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.island_channel_description)
        }
        notificationManager?.createNotificationChannel(channel)
    }

    fun showLiveMeasurement(
        context: Context,
        voltage: Float,
        current: Float,
        power: Float,
        isRecording: Boolean
    ) {
        val nm = notificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildLiveMeasurementNotification(
            context, voltage, current, power, isRecording
        ))
    }

    /**
     * The foreground service's notification. It shares [NOTIFICATION_ID] and
     * the channel with the live-measurement push, so once the service calls
     * startForeground with it, the tray keeps showing exactly one entry —
     * the one the user already opted into — while the sample loop's regular
     * notify() calls with the same id keep refreshing its content in place.
     */
    fun buildForegroundNotification(context: Context): Notification =
        buildLiveMeasurementNotification(context, 0f, 0f, 0f, isRecording = true)

    private fun buildLiveMeasurementNotification(
        context: Context,
        voltage: Float,
        current: Float,
        power: Float,
        isRecording: Boolean
    ): Notification {
        // Resolve strings in the in-app locale so a hot language switch is
        // reflected on the very next update.
        val context = com.irregular.xenopowermeter.AppSettings.localizedContext(context)

        if (isRecording && recordingStartTimeMs == 0L) {
            recordingStartTimeMs = System.currentTimeMillis()
            prefs?.edit()?.putLong(KEY_RECORDING_START_MS, recordingStartTimeMs)?.apply()
        }

        val voltageStr = DataConverter.formatVoltage(voltage)
        val currentStr = DataConverter.formatCurrent(current)
        val powerStr = DataConverter.formatPower(power)

        val durationMs = if (isRecording) System.currentTimeMillis() - recordingStartTimeMs else 0L
        val durationSec = durationMs / 1000
        val durationMin = durationSec / 60
        val durationS = durationSec % 60
        val durationStr = String.format("%02d:%02d", durationMin, durationS)

        // NotificationCompat ignores the channel on API 24/25 and uses the
        // channel created above on API 26+, matching the application's minSdk.
        // The base builder is shared by all three surfaces: the readings in
        // contentText, ongoing, alert-once — what differs is only the extra
        // surface payload added below.
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("XenoPowerMeter")
            .setContentText("$voltageStr | $currentStr | $powerStr")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setOngoing(true)

        val intent = Intent(context, com.irregular.xenopowermeter.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.island_open_app),
                pendingIntent
            )

        // User gate: switching the live surfaces off drops everything to the
        // plain ongoing notification. The router's cached detection is left
        // alone, so flipping the toggle back takes effect on the next tick.
        val mode = if (AppSettings.liveSurfaceEnabled) {
            LiveNotificationRouter.mode(context)
        } else {
            LiveNotificationRouter.Mode.PLAIN
        }
        when (mode) {
            LiveNotificationRouter.Mode.ISLAND -> {
                // HyperOS 超级岛: the template lives in a JSON blob under
                // "miui.focus.param", its images/actions in the paired
                // bundles. Anything MIUI ignores on other ROMs is only
                // extra weight, so this payload is gated to island builds.
                val slots = notificationSlots(context, voltageStr, currentStr, powerStr, durationStr)
                val islandParams = buildIslandParams(
                    context = context,
                    slots = slots,
                    isRecording = isRecording
                )

                val picsBundle = Bundle().apply {
                    putParcelable("miui.focus.pic_imageText", Icon.createWithResource(context, R.drawable.app_icon))
                    putParcelable("miui.focus.pic_small", Icon.createWithResource(context, R.drawable.app_icon))
                    putParcelable("miui.focus.pic_small_dark", Icon.createWithResource(context, R.drawable.app_icon))
                }

                val action = Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.app_icon),
                    context.getString(R.string.island_open_app),
                    pendingIntent
                ).build()

                val actionsBundle = Bundle().apply {
                    putParcelable("miui.focus.action_open_app", action)
                }

                builder.addExtras(Bundle().apply {
                    putBundle("miui.focus.pics", picsBundle)
                    putBundle("miui.focus.actions", actionsBundle)
                })

                val notification = builder.build()
                notification.extras.putString("miui.focus.param", islandParams)
                return notification
            }

            LiveNotificationRouter.Mode.LIVE_UPDATE -> {
                builder.setRequestPromotedOngoing(true)

                // The promoted template draws its two icons from different
                // sources: the status-bar chip renders the smallIcon, while
                // the expanded card's header pulls the launcher icon. Point
                // the smallIcon at the app icon too so both surfaces carry
                // the same brand mark the island does — the monochrome bolt
                // reads out of place next to the metric template.
                // Decoded once; the sample loop reuses it at 1 Hz.
                builder.setSmallIcon(appIconCompat(context))

                // The island's title is "XenoPowerMeter - <status>"; mirror
                // it here. The chip keeps showing the critical metric, so
                // the longer title costs nothing there.
                val status = if (isRecording) {
                    context.getString(R.string.island_status_recording)
                } else {
                    context.getString(R.string.island_status_monitoring)
                }
                builder.setContentTitle("XenoPowerMeter - $status")

                // MetricStyle (API 37 template, androidx.core >= 1.17):
                // the expanded card renders the readings as a labelled
                // metric grid, and the status-bar chip shows the critical
                // metric instead of the truncated contentTitle. Values are
                // the same pre-formatted strings the app UI uses, so the
                // unit auto-scaling (µA→A, mW→W) matches everywhere.
                // Pre-37 platforms fall back to the standard template with
                // contentTitle/contentText below.
                builder.setStyle(
                    NotificationCompat.MetricStyle()
                        .addMetric(
                            NotificationCompat.Metric(
                                NotificationCompat.Metric.FixedText(voltageStr),
                                context.getString(R.string.voltage_label)
                            )
                        )
                        .addMetric(
                            NotificationCompat.Metric(
                                NotificationCompat.Metric.FixedText(currentStr),
                                context.getString(R.string.current_label)
                            )
                        )
                        .addMetric(
                            NotificationCompat.Metric(
                                NotificationCompat.Metric.FixedText(powerStr),
                                context.getString(R.string.power_label)
                            )
                        )
                        // The chip carries the user-selected headline metric;
                        // the index refers to the fixed V/I/P metric grid.
                        .setCriticalMetric(
                            when (AppSettings.chipMetric) {
                                ChipMetric.VOLTAGE -> 0
                                ChipMetric.CURRENT -> 1
                                ChipMetric.POWER -> 2
                            }
                        )
                )

                // The promoted template's header row hosts the subtext; the
                // metric grid replaces the contentText line entirely.
                if (isRecording) {
                    builder.setSubText(
                        "${context.getString(R.string.island_status_recording)} · $durationStr"
                    )
                }
            }

            LiveNotificationRouter.Mode.PLAIN -> {
                // Plain ongoing notification — nothing to add.
            }
        }

        return builder.build()
    }

    /** The two user-selected island display slots resolved to (label, value) pairs. */
    private fun notificationSlots(
        context: Context,
        voltageStr: String,
        currentStr: String,
        powerStr: String,
        durationStr: String
    ): List<Pair<String, String>> = listOf(
        AppSettings.islandSlotFirst,
        AppSettings.islandSlotSecond
    ).map { metric ->
        when (metric) {
            NotificationMetric.VOLTAGE -> context.getString(R.string.island_voltage_label) to voltageStr
            NotificationMetric.CURRENT -> context.getString(R.string.island_current_label) to currentStr
            NotificationMetric.POWER -> context.getString(R.string.island_power_label) to powerStr
            NotificationMetric.DURATION -> context.getString(R.string.island_duration_label) to durationStr
        }
    }

    private fun buildIslandParams(
        context: Context,
        slots: List<Pair<String, String>>,
        isRecording: Boolean
    ): String {
        val status = if (isRecording) {
            context.getString(R.string.island_status_recording)
        } else {
            context.getString(R.string.island_status_monitoring)
        }
        val (primaryLabel, primaryValue) = slots[0]
        val (secondaryLabel, secondaryValue) = slots[1]
        val now = System.currentTimeMillis()

        return JSONObject().apply {
            put("param_v2", JSONObject().apply {
                put("business", "power_meter")
                put("protocol", 1)
                put("enableFloat", false)
                put("updatable", true)
                put("outEffectSrc", "")
                put("reopen", "reopen")
                put("sequence", now)

                put("baseInfo", JSONObject().apply {
                    put("type", 2)
                    put("title", "XenoPowerMeter - $status")
                    put("content", getRandomQuote())
                    put("colorTitle", "#111111")
                    put("colorTitleDark", "#ffffff")
                    put("colorContent", "#333333")
                    put("colorContentDark", "#cccccc")
                    put("showDivider", true)
                })

                put("hintInfo", JSONObject().apply {
                    put("type", 2)
                    put("content", primaryLabel)
                    put("title", primaryValue)
                    put("subContent", secondaryLabel)
                    put("subTitle", secondaryValue)
                    put("colorContent", "#666666")
                    put("colorContentDark", "#aaaaaa")
                    put("colorTitle", "#222222")
                    put("colorTitleDark", "#eeeeee")
                    put("colorSubContent", "#666666")
                    put("colorSubContentDark", "#aaaaaa")
                    put("colorSubTitle", "#222222")
                    put("colorSubTitleDark", "#eeeeee")
                    put("actionInfo", JSONObject().apply {
                        put("actionTitle", context.getString(R.string.island_open_app))
                        put("actionIntentType", 1)
                        put("action", "miui.focus.action_open_app")
                    })
                })

                put("picInfo", JSONObject().apply {
                    put("type", 1)
                    put("pic", "miui.focus.pic_imageText")
                })

                put("param_island", JSONObject().apply {
                    put("islandProperty", 1)
                    put("islandTimeout", 3600)
                    put("bigIslandArea", JSONObject().apply {
                        put("templateNo", 2)
                        put("imageTextInfoLeft", JSONObject().apply {
                            put("type", 1)
                            put("textInfo", JSONObject().apply {
                                put("title", primaryValue)
                                put("content", "")
                                put("showHighlightColor", false)
                                put("narrowFont", false)
                            })
                            put("picInfo", JSONObject().apply {
                                put("type", 1)
                                put("pic", "miui.focus.pic_imageText")
                            })
                        })
                        put("textInfo", JSONObject().apply {
                            put("frontTitle", "")
                            put("title", secondaryValue)
                            put("content", "")
                            put("showHighlightColor", false)
                            put("narrowFont", false)
                        })
                    })
                    put("smallIslandArea", JSONObject().apply {
                        put("picInfo", JSONObject().apply {
                            put("type", 1)
                            put("pic", "miui.focus.pic_imageText")
                        })
                    })
                })
            })
        }.toString()
    }

    /**
     * The app icon as a small-icon [IconCompat]. The notification template
     * rebuilds its remote views on every notify(), but decoding the source
     * webp is the expensive part — cache the decoded bitmap's Icon and let
     * the 1 Hz sample loop reuse it.
     */
    private var cachedAppIconCompat: IconCompat? = null

    private fun appIconCompat(context: Context): IconCompat {
        cachedAppIconCompat?.let { return it }
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.app_icon)
        return IconCompat.createWithBitmap(bitmap).also { cachedAppIconCompat = it }
    }

    fun cancelNotification(context: Context) {
        notificationManager?.cancel(NOTIFICATION_ID)
        currentQuote = ""
        recordingStartTimeMs = 0L
        prefs?.edit()?.remove(KEY_RECORDING_START_MS)?.apply()
        // Natural re-detection point: the next recording session re-runs the
        // router, so a focus permission or Live Updates toggle flipped in
        // system settings since the last session takes effect then — without
        // the 1 Hz sample loop paying for detection on every notify().
        LiveNotificationRouter.invalidate()
    }
}

package com.irregular.xenopowermeter

import android.app.LocaleManager
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.irregular.xenopowermeter.data.model.RangeMode
import com.irregular.xenopowermeter.notification.LiveNotificationRouter
import java.util.Locale

object AppSettings {
    private const val PREF_NAME = "app_settings"
    private const val KEY_LANGUAGE = "language_name"
    private const val KEY_LANGUAGE_LEGACY = "language"
    private const val KEY_COLOR_MODE = "color_mode_name"
    private const val KEY_COLOR_MODE_LEGACY = "color_mode"
    private const val KEY_NOTIFICATION_ENABLED = "notification_enabled"
    private const val KEY_NOTIFICATION_STYLE = "notification_style_name"
    private const val KEY_LIVE_SURFACE_LEGACY = "live_surface_enabled"
    private const val KEY_ISLAND_SLOT_FIRST = "island_slot_first"
    private const val KEY_ISLAND_SLOT_SECOND = "island_slot_second"
    private const val KEY_CHIP_METRIC = "chip_metric_name"
    private const val KEY_AUTO_CONNECT = "auto_connect"
    private const val KEY_RANGE = "range_name"
    private const val KEY_RANGE_LEGACY = "range"
    private const val KEY_CHART_SCALE_MODE = "chart_scale_mode"
    private const val KEY_CHART_AXIS_LEFT = "chart_axis_left_name"
    private const val KEY_CHART_AXIS_RIGHT = "chart_axis_right_name"
    private const val KEY_CHART_LANDSCAPE_WINDOW = "chart_landscape_window_name"
    private const val KEY_RECORDING_DURATION_LIMIT = "recording_duration_limit"
    private const val KEY_CHART_TUNE_BUTTON_ENABLED = "chart_tune_button_enabled"
    private const val KEY_RAIL_ON_RIGHT = "rail_on_right"

    enum class Language { SYSTEM, CHINESE, ENGLISH, JAPANESE }
    enum class ColorMode { SYSTEM, LIGHT, DARK }
    enum class ChartScaleMode { AUTO, FULL_RANGE }

    /** Visible waveform window in the tablet landscape ("large screen") layout. */
    enum class ChartLandscapeWindow(val durationMs: Long) {
        SECONDS_8(8_000L),
        SECONDS_12(12_000L),
        SECONDS_16(16_000L),
    }

    /** Metrics selectable for the island/live-notification display slots. */
    enum class NotificationMetric { VOLTAGE, CURRENT, POWER, DURATION }

    /**
     * The surface the real-time measurement notification renders on:
     * the classic tray entry, the HyperOS 超级岛, or Google Live Updates.
     * A pick the device can't carry falls back to the plain template (the
     * settings page shows an unsupported hint).
     */
    enum class NotificationStyle { PLAIN, ISLAND, LIVE_UPDATE }

    /** Headline metric shown in the Live Updates status-bar chip (grid stays fixed). */
    enum class ChipMetric { VOLTAGE, CURRENT, POWER }

    /**
     * Metric bound to one of the two waveform-chart y-axes. Binding a metric
     * to an axis both draws its trace and labels that axis; NONE hides the
     * axis (and its trace) entirely. At least one axis always shows a metric.
     */
    enum class ChartAxisMetric { VOLTAGE, CURRENT, POWER, NONE }

    val RECORDING_DURATION_OPTIONS = listOf(1, 5, 10, 15, 20, 25, 30)

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null
    private var initialized = false

    var language by mutableStateOf(Language.SYSTEM)
        private set
    var colorMode by mutableStateOf(ColorMode.SYSTEM)
        private set
    var notificationEnabled by mutableStateOf(true)
        private set
    var notificationStyle by mutableStateOf(NotificationStyle.PLAIN)
        private set
    var islandSlotFirst by mutableStateOf(NotificationMetric.VOLTAGE)
        private set
    var islandSlotSecond by mutableStateOf(NotificationMetric.CURRENT)
        private set
    var chipMetric by mutableStateOf(ChipMetric.POWER)
        private set
    var autoConnect by mutableStateOf(true)
        private set
    var range by mutableStateOf(RangeMode.AUTO)
        private set
    var chartScaleMode by mutableStateOf(ChartScaleMode.AUTO)
        private set
    var chartAxisLeft by mutableStateOf(ChartAxisMetric.VOLTAGE)
        private set
    var chartAxisRight by mutableStateOf(ChartAxisMetric.CURRENT)
        private set
    var chartLandscapeWindow by mutableStateOf(ChartLandscapeWindow.SECONDS_8)
        private set
    var recordingDurationLimitMin by mutableStateOf(5)
        private set
    /** Whether the home screen shows the chart-tune quick button at all. */
    var chartTuneButtonEnabled by mutableStateOf(true)
        private set
    /**
     * Which edge the tablet-landscape rail docks to: false = the start edge
     * (left), true = the end edge (right). Meaningless on phones — the rail
     * only exists on large screens.
     */
    var railOnRight by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        language = loadEnum(KEY_LANGUAGE, KEY_LANGUAGE_LEGACY, Language.entries, Language.SYSTEM)
        colorMode = loadEnum(KEY_COLOR_MODE, KEY_COLOR_MODE_LEGACY, ColorMode.entries, ColorMode.SYSTEM)
        notificationEnabled = prefs?.getBoolean(KEY_NOTIFICATION_ENABLED, true) ?: true
        notificationStyle = loadNotificationStyle(context)
        islandSlotFirst = loadEnum(KEY_ISLAND_SLOT_FIRST, "", NotificationMetric.entries, NotificationMetric.VOLTAGE)
        islandSlotSecond = loadEnum(KEY_ISLAND_SLOT_SECOND, "", NotificationMetric.entries, NotificationMetric.CURRENT)
        // The two island slots must always differ; fall back rather than showing one metric twice.
        if (islandSlotSecond == islandSlotFirst) {
            islandSlotSecond = NotificationMetric.entries.firstOrNull { it != islandSlotFirst }
                ?: NotificationMetric.CURRENT
        }
        chipMetric = loadEnum(KEY_CHIP_METRIC, "", ChipMetric.entries, ChipMetric.POWER)
        autoConnect = prefs?.getBoolean(KEY_AUTO_CONNECT, true) ?: true
        range = loadEnum(KEY_RANGE, KEY_RANGE_LEGACY, RangeMode.entries, RangeMode.AUTO)
        chartScaleMode = loadEnum(KEY_CHART_SCALE_MODE, KEY_CHART_SCALE_MODE, ChartScaleMode.entries, ChartScaleMode.AUTO)
        chartAxisLeft = loadEnum(KEY_CHART_AXIS_LEFT, "", ChartAxisMetric.entries, ChartAxisMetric.VOLTAGE)
        chartAxisRight = loadEnum(KEY_CHART_AXIS_RIGHT, "", ChartAxisMetric.entries, ChartAxisMetric.CURRENT)
        chartLandscapeWindow = loadEnum(
            KEY_CHART_LANDSCAPE_WINDOW,
            "",
            ChartLandscapeWindow.entries,
            ChartLandscapeWindow.SECONDS_8
        )
        // Corrupt prefs are the only way both axes end up NONE (the picker
        // never offers it); reset to the classic layout rather than a blank chart.
        if (chartAxisLeft == ChartAxisMetric.NONE && chartAxisRight == ChartAxisMetric.NONE) {
            chartAxisLeft = ChartAxisMetric.VOLTAGE
            chartAxisRight = ChartAxisMetric.CURRENT
        }
        recordingDurationLimitMin = prefs?.getInt(KEY_RECORDING_DURATION_LIMIT, 5) ?: 5
        chartTuneButtonEnabled = prefs?.getBoolean(KEY_CHART_TUNE_BUTTON_ENABLED, true) ?: true
        railOnRight = prefs?.getBoolean(KEY_RAIL_ON_RIGHT, false) ?: false
    }

    /** Persist enums by name so inserting/reordering entries can't shift saved values. */
    private fun <T : Enum<T>> loadEnum(key: String, legacyKey: String, values: List<T>, default: T): T {
        val name = prefs?.getString(key, null)
        if (name != null) {
            return values.firstOrNull { it.name == name } ?: default
        }
        val legacyOrdinal = prefs?.getInt(legacyKey, -1) ?: -1
        return values.getOrNull(legacyOrdinal) ?: default
    }

    /**
     * Context override carrying the in-app language, used for hot language
     * switching: string lookups resolve immediately without recreating the
     * activity.
     *
     * SYSTEM must read [android.app.LocaleManager.getSystemLocales] (the
     * device-level locales): once a launch applied a per-app locale through
     * LocaleManager.applicationLocales, Resources.getSystem()'s configuration
     * carries that override too, so switching back to SYSTEM would keep
     * resolving the stale in-app language until the next cold start.
     */
    fun localizedContext(base: Context): Context {
        val locales = when (language) {
            Language.SYSTEM -> systemLocales(base)
            Language.CHINESE -> LocaleList(Locale.SIMPLIFIED_CHINESE)
            Language.ENGLISH -> LocaleList(Locale.ENGLISH)
            Language.JAPANESE -> LocaleList(Locale.JAPANESE)
        }
        val config = android.content.res.Configuration(base.resources.configuration)
        config.setLocales(locales)
        return base.createConfigurationContext(config)
    }

    fun updateLanguage(lang: Language) {
        language = lang
        prefs?.edit()?.putString(KEY_LANGUAGE, lang.name)?.remove(KEY_LANGUAGE_LEGACY)?.apply()
        applyApplicationLocale()
    }

    /**
     * Mirrors the selected in-app language into Android's per-app locale.
     * This keeps system dialogs and the next launch in sync, and makes
     * switching back to SYSTEM clear the previously persisted app override
     * immediately instead of only on the next cold start.
     */
    fun applyApplicationLocale() {
        val context = appContext ?: return
        context.getSystemService(LocaleManager::class.java).applicationLocales =
            applicationLocalesFor(language)
    }

    private fun applicationLocalesFor(lang: Language): LocaleList = when (lang) {
        Language.SYSTEM -> LocaleList.getEmptyLocaleList()
        Language.CHINESE -> LocaleList(Locale.SIMPLIFIED_CHINESE)
        Language.ENGLISH -> LocaleList(Locale.ENGLISH)
        Language.JAPANESE -> LocaleList(Locale.JAPANESE)
    }

    private fun systemLocales(base: Context): LocaleList {
        val context = appContext ?: base
        return context.getSystemService(LocaleManager::class.java)
            .systemLocales
            .takeUnless { it.isEmpty }
            ?: Resources.getSystem().configuration.locales
    }

    fun updateColorMode(mode: ColorMode) {
        colorMode = mode
        prefs?.edit()?.putString(KEY_COLOR_MODE, mode.name)?.remove(KEY_COLOR_MODE_LEGACY)?.apply()
    }

    fun updateNotificationEnabled(enabled: Boolean) {
        notificationEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_NOTIFICATION_ENABLED, enabled)?.apply()
    }

    /**
     * The notification style, migrated from the retired boolean:
     * on = the old auto-router, whose best surface on this user's HyperOS
     * device was the island; off = plain. Fresh installs default to the
     * island when the ROM advertises HyperOS 超级岛 support, otherwise plain.
     * An explicit choice (including plain) is persisted and never overridden.
     */
    private fun loadNotificationStyle(context: Context): NotificationStyle {
        if (prefs?.contains(KEY_NOTIFICATION_STYLE) == true) {
            val raw = prefs?.getString(KEY_NOTIFICATION_STYLE, null)
            val style = NotificationStyle.entries.firstOrNull { it.name == raw }
            if (style != null) return style
        }
        if (prefs?.contains(KEY_LIVE_SURFACE_LEGACY) == true) {
            return if (prefs?.getBoolean(KEY_LIVE_SURFACE_LEGACY, false) == true) {
                NotificationStyle.ISLAND
            } else {
                NotificationStyle.PLAIN
            }
        }
        return if (LiveNotificationRouter.islandSupported(context)) {
            NotificationStyle.ISLAND
        } else {
            NotificationStyle.PLAIN
        }
    }

    fun updateNotificationStyle(style: NotificationStyle) {
        notificationStyle = style
        prefs?.edit()?.putString(KEY_NOTIFICATION_STYLE, style.name)?.apply()
    }

    /** The two island slots always hold distinct metrics — conflicting picks swap. */
    fun updateIslandSlots(first: NotificationMetric, second: NotificationMetric) {
        islandSlotFirst = first
        islandSlotSecond = second
        prefs?.edit()
            ?.putString(KEY_ISLAND_SLOT_FIRST, first.name)
            ?.putString(KEY_ISLAND_SLOT_SECOND, second.name)
            ?.apply()
    }

    fun updateChipMetric(metric: ChipMetric) {
        chipMetric = metric
        prefs?.edit()?.putString(KEY_CHIP_METRIC, metric.name)?.apply()
    }

    fun updateAutoConnect(enabled: Boolean) {
        autoConnect = enabled
        prefs?.edit()?.putBoolean(KEY_AUTO_CONNECT, enabled)?.apply()
    }

    fun updateRange(mode: RangeMode) {
        range = mode
        prefs?.edit()?.putString(KEY_RANGE, mode.name)?.remove(KEY_RANGE_LEGACY)?.apply()
    }

    fun updateChartScaleMode(mode: ChartScaleMode) {
        chartScaleMode = mode
        prefs?.edit()?.putString(KEY_CHART_SCALE_MODE, mode.name)?.apply()
    }

    fun updateChartLandscapeWindow(window: ChartLandscapeWindow) {
        chartLandscapeWindow = window
        prefs?.edit()?.putString(KEY_CHART_LANDSCAPE_WINDOW, window.name)?.apply()
    }

    fun updateChartTuneButtonEnabled(enabled: Boolean) {
        chartTuneButtonEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_CHART_TUNE_BUTTON_ENABLED, enabled)?.apply()
    }

    fun updateRailOnRight(onRight: Boolean) {
        railOnRight = onRight
        prefs?.edit()?.putBoolean(KEY_RAIL_ON_RIGHT, onRight)?.apply()
    }

    /**
     * The two axes must always differ (conflicting picks swap in the picker)
     * and must not both be NONE — a picker that somehow produces a blank
     * chart recovers by pinning the right axis back to voltage.
     */
    fun updateChartAxes(left: ChartAxisMetric, right: ChartAxisMetric) {
        chartAxisLeft = left
        chartAxisRight = if (left == ChartAxisMetric.NONE && right == ChartAxisMetric.NONE) {
            ChartAxisMetric.VOLTAGE
        } else {
            right
        }
        prefs?.edit()
            ?.putString(KEY_CHART_AXIS_LEFT, chartAxisLeft.name)
            ?.putString(KEY_CHART_AXIS_RIGHT, chartAxisRight.name)
            ?.apply()
    }

    fun updateRecordingDurationLimit(minutes: Int) {
        recordingDurationLimitMin = minutes
        prefs?.edit()?.putInt(KEY_RECORDING_DURATION_LIMIT, minutes)?.apply()
    }
}

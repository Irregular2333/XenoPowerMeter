package com.irregular.xenopowermeter.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card as NexioCard
import com.haooz.nexioui.card.CardDefaults as NexioCardDefaults
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.switch.Switch as NexioSwitch
import com.haooz.nexioui.text.NexioText
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.data.model.RangeMode
import com.irregular.xenopowermeter.notification.LiveNotificationRouter
import com.irregular.xenopowermeter.platform.showToast

import com.irregular.xenopowermeter.ui.isTabletDevice
import com.irregular.xenopowermeter.ui.bottomBarTopEdge
import com.irregular.xenopowermeter.ui.BottomMeltOverhang
import com.irregular.xenopowermeter.ui.GlassActionButton
import com.irregular.xenopowermeter.ui.bottomEdgeContentFade
import com.irregular.xenopowermeter.ui.RailPageEnd
import com.irregular.xenopowermeter.ui.RailPageStart
import com.irregular.xenopowermeter.ui.RailPageStart
import com.irregular.xenopowermeter.ui.isTabletLandscape
import com.irregular.xenopowermeter.ui.theme.AppWindowInsets
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurBottomEdge
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopEdge
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.CustomizeFill
import com.irregular.xenopowermeter.ui.ScrollPageTitle
import com.irregular.xenopowermeter.ui.rememberTopEdgeProgress
import com.irregular.xenopowermeter.ui.scrollEdgeContentFade
import com.irregular.xenopowermeter.viewmodel.WaveformViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: WaveformViewModel,
    appInsets: AppWindowInsets,
) {
    val colors = XenoTheme.colors
    val cardTextColor = colors.buttonText
    val cardColor = colors.card
    // Settings card buttons share the home pill's colour logic: the deeper
    // teal connect-button fill, home text colour, and the home pill's gray
    // disabled state (onSurface 12% with content dimmed to 45%).
    val settingsButtonColor = colors.connectButton
    val settingsButtonTextColor = colors.settingsButtonText
    val calibration by viewModel.calibration.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Resolve resources in composition, then keep asynchronous permission and
    // export results in sync with hot language/configuration changes.
    val notificationEnableFailed by rememberUpdatedState(stringResource(R.string.notification_enable_failed))
    val exportDirectoryUnknown by rememberUpdatedState(stringResource(R.string.export_dir_unknown))
    val exportBinSuccess by rememberUpdatedState(stringResource(R.string.export_bin_success))
    val exportCsvSuccess by rememberUpdatedState(stringResource(R.string.export_csv_success))
    val exportFailed by rememberUpdatedState(stringResource(R.string.export_fail))

    val recorder = viewModel.recorder
    val entryCount by recorder.entryCount.collectAsState()
    val duration by recorder.duration.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        // Granting needs no announcement — the switch has already moved to
        // "on" in plain sight. A refusal does: the switch stays off and the
        // system sheet has gone, so this is the only thing that explains why.
        if (granted) {
            AppSettings.updateNotificationEnabled(true)
        } else {
            showToast(notificationEnableFailed)
        }
    }

    fun generateFileName(ext: String): String {
        val endCal = java.util.Calendar.getInstance().apply { timeInMillis = recorder.endMillis }
        val startCal = java.util.Calendar.getInstance().apply { timeInMillis = recorder.startMillis }
        val date = String.format(Locale.US, "%04d%02d%02d", endCal.get(java.util.Calendar.YEAR), endCal.get(java.util.Calendar.MONTH) + 1, endCal.get(java.util.Calendar.DAY_OF_MONTH))
        val startTime = String.format(Locale.US, "%02d%02d%02d", startCal.get(java.util.Calendar.HOUR_OF_DAY), startCal.get(java.util.Calendar.MINUTE), startCal.get(java.util.Calendar.SECOND))
        val endTime = String.format(Locale.US, "%02d%02d%02d", endCal.get(java.util.Calendar.HOUR_OF_DAY), endCal.get(java.util.Calendar.MINUTE), endCal.get(java.util.Calendar.SECOND))
        return "XenoPowerMeter_Recording_${date}_${startTime}_${endTime}.$ext"
    }

    // Human-readable directory of a SAF document uri, e.g. "/Download"; empty
    // if it can't be resolved. Providers differ: externalstorage hands out
    // real paths, media/downloads only a numeric document id (resolved via
    // MediaStore.DATA) or a raw: filesystem path.
    fun exportDirName(context: android.content.Context, uri: Uri): String {
        return try {
            val decoded = java.net.URLDecoder.decode(uri.toString(), "UTF-8")
            if ("raw:" in decoded) {
                val path = decoded.substringAfter("raw:")
                return path.substringBeforeLast('/')
            } else when (uri.authority) {
                "com.android.externalstorage.documents" ->
                    "/" + decoded.substringAfterLast(':').substringBeforeLast('/')
                else -> {
                    context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.MediaStore.MediaColumns.DATA),
                        null, null, null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val path = c.getString(0)
                            if (path.isNullOrBlank()) "" else path.substringBeforeLast('/')
                        } else ""
                    } ?: ""
                }
            }
        } catch (e: Exception) {
            ""
        }
    }

    val saveBinLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("The document provider did not open an output stream")
                    output.use { os ->
                        recorder.exportToBin(os)
                    }
                    // Resolve the directory here (ContentResolver.query is
                    // binder IPC) — not on the main thread below.
                    val directory = exportDirName(context, uri)
                    withContext(Dispatchers.Main) {
                        showToast(
                            String.format(Locale.getDefault(), exportBinSuccess, entryCount,
                                directory.ifEmpty { exportDirectoryUnknown })
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        showToast(exportFailed)
                    }
                }
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("The document provider did not open an output stream")
                    output.use { os ->
                        recorder.exportToCsv(os)
                    }
                    val directory = exportDirName(context, uri)
                    withContext(Dispatchers.Main) {
                        showToast(
                            String.format(Locale.getDefault(), exportCsvSuccess, entryCount,
                                directory.ifEmpty { exportDirectoryUnknown })
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        showToast(exportFailed)
                    }
                }
            }
        }
    }

    // The two-column card arrangement follows the DEVICE — a tablet gets the
    // two-column settings page in portrait too, where the container below
    // still reserves the floating bottom bar.
    val useTwoColumns = isTabletDevice()
    val settingsScrollState = rememberScrollState()
    // Flat card-colour recording layer for the three action buttons' glass.
    // The buttons live inside the scroll layer ScrollableSettingsPage records
    // for its blur bands (they would be sampling themselves), so — like the
    // home pills' background-only layer — the glass samples this flat colour
    // instead: it only needs what sits directly under the buttons, the card
    // fill. ScrollableSettingsPage paints the matching flat Box behind the
    // page.
    val pillBackdrop = rememberLayerBackdrop()

    // Dropdown menus are NexioUI OptionDropdownMenus now: they render into the
    // root AppNexioScaffold's popup slot, so this page needs no popup host or
    // backdrop layer of its own. NexioTheme (from AppNexioTheme) already
    // provides NexioIndication for the rows' press feedback.
    Box(modifier = Modifier.fillMaxSize()) {
        if (useTwoColumns) {
            TwoColumnSettingsLayout(
                scrollState = settingsScrollState,
                pillBackdrop = pillBackdrop,
                cardTextColor = cardTextColor,
                settingsButtonColor = settingsButtonColor,
                cardColor = cardColor,
                calibration = calibration,
                isConnected = isConnected,
                viewModel = viewModel,
                recorder = recorder,
                entryCount = entryCount,
                duration = duration,
                scope = scope,
                context = context,
                appInsets = appInsets,
                permissionLauncher = permissionLauncher,
                saveBinLauncher = saveBinLauncher,
                saveCsvLauncher = saveCsvLauncher,
                generateFileName = ::generateFileName
            )
        } else {
            PortraitSettingsLayout(
                scrollState = settingsScrollState,
                pillBackdrop = pillBackdrop,
                cardTextColor = cardTextColor,
                settingsButtonColor = settingsButtonColor,
                cardColor = cardColor,
                calibration = calibration,
                isConnected = isConnected,
                viewModel = viewModel,
                recorder = recorder,
                entryCount = entryCount,
                duration = duration,
                scope = scope,
                context = context,
                appInsets = appInsets,
                permissionLauncher = permissionLauncher,
                saveBinLauncher = saveBinLauncher,
                saveCsvLauncher = saveCsvLauncher,
                generateFileName = ::generateFileName
            )
        }
    }
}

@Composable
private fun ScrollableSettingsPage(
    scrollState: ScrollState,
    pillBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    appInsets: AppWindowInsets,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    // Landscape hangs the bar off the start edge, so the space the page has to
    // clear moves from the bottom to the side, and there is nothing left to
    // dissolve at the bottom.
    val isLandscape = isTabletLandscape()
    // The three pages share one start edge (rail + gutter in landscape, the
    // phone's 16dp otherwise). Keep reading it from BottomInset instead of
    // re-deriving it here: the old "16 + rail + 8" made Settings start 16dp
    // further in than Main did.
    val contentStart = if (isLandscape) RailPageStart else 16.dp

    // Last row rests 8dp clear of the pill so it never ends up hidden behind it
    // (and a plain 16dp from the bottom edge when the pill is on the side).
    val bottomBarTopEdge = bottomBarTopEdge(appInsets)
    val bottomRestSpace = if (isLandscape) 16.dp else bottomBarTopEdge + 8.dp

    // The status bar gap lives *inside* the scrolling content rather than
    // around the viewport: at rest the first card still starts below the clock,
    // but as soon as the page scrolls the rows slide up under the status bar
    // and into the blur band. With the old system-bar padding outside, the top
    // of the band fell on empty background and its strongest part dissolved
    // nothing.
    val statusBarTop = appInsets.top
    val contentTopSpace = statusBarTop + 8.dp

    // Snapshot of just the scrolling column, for the blur slab below to read.
    // It has to sit outside the scroll so it covers the viewport instead of the
    // whole (much taller) content.
    val pageBackdrop = rememberLayerBackdrop()
    // The top material only exists while the page is scrolled.
    val topEdgeProgress = rememberTopEdgeProgress(scrollState)
    // Shorter than the shared 56dp bar height: this page has no title living
    // in the band, so a shallow slab covers the status bar plus 45dp and
    // stays out of the first card's way.
    val topMaterialHeight = statusBarTop + 45.dp

    Box(modifier = modifier.fillMaxSize()) {
        // The flat colour the action buttons' glass samples (see pillBackdrop):
        // recorded behind the page, one viewport large.
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(pillBackdrop)
                .background(XenoTheme.colors.card)
        )
        // The bounce is the app-wide translation-only overscroll (the library's
        // NexioOverscrollFactory): it moves the viewport without re-recording the
        // content into a stretched RenderNode, so the backdrop this page hands
        // to the glass stays valid from frame to frame.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop, alwaysRecord = true)
                // Inside the recorded layer on purpose: the slab above must be
                // an opaque copy of this, or the sharp page shows through the
                // blur and ghosts while scrolling.
                .background(NexioTheme.colorScheme.background)
                // Content fades towards the status bar before it is recorded,
                // so the material never has to cover sharp text with a
                // half-transparent copy.
                .scrollEdgeContentFade(
                    progress = { topEdgeProgress.value },
                    headerHeight = topMaterialHeight + 10.dp,
                    // Fade only below the status bar, matching the changelog
                    // page: without this the ramp spreads across the status
                    // bar strip and content there never fully dissolves.
                    headerTop = statusBarTop,
                    maskColor = XenoTheme.colors.scrollFadeMask,
                )
                // Bottom mirror: rows dissolve into the page as they slide
                // under the pill, the same dissolve-to-background the top
                // edge does — the mask spans exactly the bottom band and the
                // opaque column background stays outside the buffer. Always
                // on, like the band's blur: content rests inside the band
                // even before the first scroll.
                .then(
                    if (!isLandscape) {
                        Modifier.bottomEdgeContentFade(
                            bandHeight = bottomBarTopEdge + BottomMeltOverhang,
                            maskColor = XenoTheme.colors.scrollFadeMask,
                        )
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(scrollState)
                .padding(start = contentStart, end = RailPageEnd)
        ) {
            Spacer(Modifier.height(contentTopSpace))
            content()
            Spacer(Modifier.height(bottomRestSpace))
        }

        if (!isLandscape) {
            // Anchored below the pill's crown: the radius ramps from exactly
            // zero at the band's top edge, so the overhang draws no line of
            // its own — it just moves the melt start higher, so a row is
            // already slightly soft by the time it meets the glass instead of
            // changing state at the pill's top edge.
            ProgressiveBlurBottomEdge(
                backdrop = pageBackdrop,
                modifier = Modifier.align(Alignment.BottomCenter),
                bandHeight = bottomBarTopEdge + BottomMeltOverhang,
                maxBlur = 20.dp
            )
        }

        ProgressiveBlurTopEdge(
            backdrop = pageBackdrop,
            progress = { topEdgeProgress.value },
            modifier = Modifier.align(Alignment.TopCenter),
            bandHeight = topMaterialHeight,
            maxBlur = 20.dp,
            tintIntensity = 0f,
            edgeFadeStart = 0.85f
        )

        // Page name in the band once content has slid underneath — the blur
        // strip alone doesn't say which page you are on. Composed after the
        // band so it stays sharp on top of the blur.
        ScrollPageTitle(
            progress = topEdgeProgress,
            icon = Icons.Default.Settings,
            label = stringResource(R.string.nav_settings),
            color = NexioTheme.colorScheme.onBackground,
            modifier = Modifier
                .align(Alignment.TopStart)
                // Same leading edge as the section titles below: they sit
                // directly on the column's contentStart, so this label must
                // too — not the cards' inner 16dp inset.
                .padding(top = statusBarTop, start = contentStart)
            )
        }
    }
 
@Composable
private fun PortraitSettingsLayout(
    scrollState: ScrollState,
    pillBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    appInsets: AppWindowInsets,
    cardTextColor: androidx.compose.ui.graphics.Color,
    settingsButtonColor: androidx.compose.ui.graphics.Color,
    cardColor: androidx.compose.ui.graphics.Color,
    calibration: com.irregular.xenopowermeter.data.model.Calibration,
    isConnected: Boolean,
    viewModel: WaveformViewModel,
    recorder: com.irregular.xenopowermeter.recording.Recorder,
    entryCount: Int,
    duration: Double,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context,
    permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveBinLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveCsvLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    generateFileName: (String) -> String
) {
    ScrollableSettingsPage(
        scrollState = scrollState,
        pillBackdrop = pillBackdrop,
        appInsets = appInsets,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val valueColor = XenoTheme.colors.accent

            DisplaySectionTitle(stringResource(R.string.display), Icons.Default.Palette)
            DisplayCard(cardTextColor, valueColor, viewModel)

            DisplaySectionTitle(stringResource(R.string.chart_display), Icons.Default.ShowChart)
            ChartDisplayCard(cardTextColor, valueColor)

            DisplaySectionTitle(stringResource(R.string.data_record), Icons.Default.Usb)
            DataRecordCard(cardTextColor, valueColor, settingsButtonColor, pillBackdrop, viewModel, recorder, entryCount, duration, scope, context, permissionLauncher, saveBinLauncher, saveCsvLauncher, generateFileName)

            DisplaySectionTitle(stringResource(R.string.settings_notification), Icons.Default.Notifications)
            NotificationCard(cardTextColor, valueColor, permissionLauncher)

            DisplaySectionTitle(stringResource(R.string.calibration), Icons.Default.Straighten)
            CalibrationCard(settingsButtonColor, pillBackdrop, calibration, isConnected, viewModel)
        }
    }
}

@Composable
private fun TwoColumnSettingsLayout(
    scrollState: ScrollState,
    pillBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    appInsets: AppWindowInsets,
    cardTextColor: androidx.compose.ui.graphics.Color,
    settingsButtonColor: androidx.compose.ui.graphics.Color,
    cardColor: androidx.compose.ui.graphics.Color,
    calibration: com.irregular.xenopowermeter.data.model.Calibration,
    isConnected: Boolean,
    viewModel: WaveformViewModel,
    recorder: com.irregular.xenopowermeter.recording.Recorder,
    entryCount: Int,
    duration: Double,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context,
    permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveBinLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveCsvLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    generateFileName: (String) -> String
) {
    val valueColor = XenoTheme.colors.accent

    ScrollableSettingsPage(
        scrollState = scrollState,
        pillBackdrop = pillBackdrop,
        appInsets = appInsets,
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DisplaySectionTitle(stringResource(R.string.display), Icons.Default.Palette)
                DisplayCard(cardTextColor, valueColor, viewModel)

                DisplaySectionTitle(stringResource(R.string.chart_display), Icons.Default.ShowChart)
                ChartDisplayCard(cardTextColor, valueColor)

                DisplaySectionTitle(stringResource(R.string.settings_notification), Icons.Default.Notifications)
                NotificationCard(cardTextColor, valueColor, permissionLauncher)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DisplaySectionTitle(stringResource(R.string.data_record), Icons.Default.Usb)
                DataRecordCard(cardTextColor, valueColor, settingsButtonColor, pillBackdrop, viewModel, recorder, entryCount, duration, scope, context, permissionLauncher, saveBinLauncher, saveCsvLauncher, generateFileName)

                DisplaySectionTitle(stringResource(R.string.calibration), Icons.Default.Straighten)
                CalibrationCard(settingsButtonColor, pillBackdrop, calibration, isConnected, viewModel)
            }
        }
    }
}

@Composable
private fun DisplaySectionTitle(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            // A touch softer than the title so the glyph reads as a tag, not
            // a second headline.
            tint = NexioTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(7.dp))
        NexioText(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = NexioTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun DisplayCard(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    viewModel: WaveformViewModel
) {
    @Suppress("UNUSED_VARIABLE")
    val lang = AppSettings.language
    // NexioUI Card: its container explicitly uses the app's card token.
    // in the theme bridge, continuous-curvature 20dp corners, zero inside margin
    // so the rows still span the full card width.
    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = XenoTheme.colors.card),
    ) {
        // No padding at all: the rows span the full card and each is
        // exactly one half of the card height, so the press-row highlight
        // highlight covers a perfect half of the card, clipped to the
        // rounded corners. Rows inset their own content by 16dp
        // (PreferenceRowInsideMargin).
        Column {
            // Everything on this card shows its new value the moment it is
            // picked, so none of it announces itself with a snackbar.
            LanguageSetting(labelColor, valueColor)
            ColorModeSetting(labelColor, valueColor)
            // The large-screen rail's dock side is an app-display preference.
            // It is visible everywhere but only live on tablet-class devices —
            // a phone's landscape keeps the portrait bottom bar, so there the
            // row is greyed out rather than hidden.
            RailSideSetting(labelColor, valueColor)
        }
    }
}

/**
 * Chart display preferences — shared with the home screen's chart-tune
 * panel and kept in sync by construction since both go through [AppSettings].
 */
@Composable
private fun ChartDisplayCard(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = XenoTheme.colors.card),
    ) {
        // Same recipe as DisplayCard: no card padding, rows span the full
        // card width at a uniform 44dp and inset their own content by 16dp.
        Column {
            ChartScaleModeSetting(labelColor, valueColor)
            ChartLandscapeWindowSetting(labelColor, valueColor)
            ChartAxisSetting(primary = true, labelColor = labelColor, valueColor = valueColor)
            ChartAxisSetting(primary = false, labelColor = labelColor, valueColor = valueColor)
            ChartQuickToggleSetting(labelColor, valueColor)
        }
    }
}

@Composable
private fun DataRecordCard(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    settingsButtonColor: androidx.compose.ui.graphics.Color,
    pillBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    viewModel: WaveformViewModel,
    recorder: com.irregular.xenopowermeter.recording.Recorder,
    entryCount: Int,
    duration: Double,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context,
    permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveBinLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    saveCsvLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    generateFileName: (String) -> String
) {
    val isRecording by recorder.isRecording.collectAsState()
    val exportNeedPause by rememberUpdatedState(stringResource(R.string.export_need_pause))
    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = XenoTheme.colors.card),
    ) {
        // Same recipe as DisplayCard: no card padding — every row spans the
        // full card width at a uniform 44dp (the duration-limit row's
        // press highlight covers its whole line, clipped to the rounded
        // corners), each row insets its own content by 16dp, and the button
        // row carries its own vertical spacing. Every row is preference-row
        // pressable: dropdown/switch rows act on tap; pure read-out rows
        // (count / duration) intentionally expose no click semantics.
        Column {
            Column {
                AutoConnectSetting(labelColor, valueColor)
                // The range is a device-side concern (it drives what the meter
                // is told to measure), so it lives on the device card now.
                RangeSetting(labelColor, valueColor) { range -> viewModel.setRange(range) }
                RecordingDurationLimitSetting(labelColor, valueColor)

                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexioText(stringResource(R.string.record_count_label), fontSize = 15.sp, color = labelColor)
                    NexioText(String.format(stringResource(R.string.recording_value), entryCount), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexioText(stringResource(R.string.record_duration_label), fontSize = 15.sp, color = labelColor)
                    NexioText(String.format(stringResource(R.string.duration_value), duration), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
                }
            }

            var showExportMenu by remember { mutableStateOf(false) }
            var showClearDialog by remember { mutableStateOf(false) }
            var clearSessionId by remember { mutableLongStateOf(0L) }
            Row(
                modifier = Modifier.fillMaxWidth()
                    // Perceived margin, not box margin: the row above centers
                    // its 15sp/24dp text in 44dp, leaving ~10dp of whitespace
                    // under the text. 2dp here makes the VISIBLE gap between
                    // that text and the button 12dp — matching the left/right
                    // and bottom insets exactly.
                    .padding(start = 12.dp, top = 2.dp, end = 12.dp, bottom = 12.dp)
                    .height(40.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Same glass recipe as the home pills (soft-glass material,
                    // press light, 2dp press growth) minus the finger-follow
                    // drag: see GlassActionButton. Disabled content dims via
                    // the button's own 45% content alpha.
                    GlassActionButton(
                        onClick = {
                            if (isRecording) {
                                showToast(exportNeedPause)
                            } else {
                                showExportMenu = true
                            }
                        },
                        onClickLabel = stringResource(R.string.export_data),
                        tint = settingsButtonColor,
                        backdrop = pillBackdrop,
                        enabled = entryCount > 0,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = null,
                            tint = labelColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        NexioText(
                            text = stringResource(R.string.export_data),
                            color = labelColor,
                            fontSize = 14.sp,
                            // Pin the line box to the glyph size: inheriting the
                            // theme's 24sp bodyLarge line height centres the *line
                            // box* but leaves the CJK glyphs sagging below centre
                            // (asymmetric font metrics). The home pill's BasicText
                            // builds a fresh TextStyle for the same reason.
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    // NexioUI 玻璃选择弹窗：与清除数据弹窗同一配方（蓝青玻璃 +
                    // 分档标题色），仅让用户选导出格式，两个选项同款中性样式。
                    // 无取消键：点外部或返回键关闭（同原下拉菜单）。
                    val exportTitle = stringResource(R.string.export_format_title)
                    val binLabel = stringResource(R.string.export_button_bin)
                    val csvLabel = stringResource(R.string.export_button_csv)
                    OverlayDialog(
                        show = showExportMenu,
                        onDismissRequest = { showExportMenu = false },
                        title = exportTitle,
                        titleColor = XenoTheme.colors.dialogTitle,
                        fill = CustomizeFill(XenoTheme.colors.bar.copy(alpha = 0.58f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlatTextButton(
                                text = binLabel,
                                onClick = {
                                    showExportMenu = false
                                    saveBinLauncher.launch(generateFileName("bin"))
                                },
                                modifier = Modifier.weight(1f),
                                textColor = XenoTheme.colors.menuTitle,
                                // 深色档 White@0.14：按钮面从暗玻璃上浮出来（清除弹窗同款）。
                                colors = ButtonDefaults.textButtonColors(
                                    color = XenoTheme.colors.cancelButtonGlass,
                                    alpha = if (XenoTheme.colors.isDark) 0.14f else 0.10f,
                                ),
                            )
                            FlatTextButton(
                                text = csvLabel,
                                onClick = {
                                    showExportMenu = false
                                    saveCsvLauncher.launch(generateFileName("csv"))
                                },
                                modifier = Modifier.weight(1f),
                                textColor = XenoTheme.colors.menuTitle,
                                colors = ButtonDefaults.textButtonColors(
                                    color = XenoTheme.colors.cancelButtonGlass,
                                    alpha = if (XenoTheme.colors.isDark) 0.14f else 0.10f,
                                ),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    GlassActionButton(
                        onClick = {
                            clearSessionId = recorder.sessionId
                            showClearDialog = true
                        },
                        onClickLabel = stringResource(R.string.clear),
                        tint = settingsButtonColor,
                        backdrop = pillBackdrop,
                        enabled = entryCount > 0 && !isRecording,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = labelColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        NexioText(
                            text = stringResource(R.string.clear),
                            color = labelColor,
                            fontSize = 14.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // NexioUI 玻璃确认弹窗：配方与首页清除波形弹窗一致（蓝青玻璃 +
            // 分档标题色 + 红色确认键），仅文案不同——清除的是全部已记录数据。
            // 问句直接作为标题（首页同款：无正文行）。字符串在组合期解析，
            // 语言热切换时随重组刷新。
            val clearTitle = stringResource(R.string.clear_recorded_data_confirm)
            val confirmLabel = stringResource(R.string.confirm_clear)
            val cancelLabel = stringResource(R.string.cancel)
            OverlayDialog(
                show = showClearDialog,
                onDismissRequest = { showClearDialog = false },
                title = clearTitle,
                titleColor = XenoTheme.colors.dialogTitle,
                fill = CustomizeFill(XenoTheme.colors.bar.copy(alpha = 0.58f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatTextButton(
                        text = cancelLabel,
                        onClick = { showClearDialog = false },
                        modifier = Modifier.weight(1f),
                        textColor = XenoTheme.colors.menuTitle,
                        // 深色档 White@0.14：按钮面从暗玻璃上浮出来（首页同款）。
                        colors = ButtonDefaults.textButtonColors(
                            color = XenoTheme.colors.cancelButtonGlass,
                            alpha = if (XenoTheme.colors.isDark) 0.14f else 0.10f,
                        ),
                    )
                    FlatTextButton(
                        text = confirmLabel,
                        onClick = {
                            showClearDialog = false
                            val expectedSessionId = clearSessionId
                            scope.launch(Dispatchers.IO) {
                                recorder.clearRecordingIfStopped(expectedSessionId)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        textColor = XenoTheme.colors.onDestructiveAction,
                        colors = ButtonDefaults.textButtonColors(
                            color = XenoTheme.colors.destructiveAction,
                            alpha = 1f,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationCard(
    settingsButtonColor: androidx.compose.ui.graphics.Color,
    pillBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    calibration: com.irregular.xenopowermeter.data.model.Calibration,
    isConnected: Boolean,
    viewModel: WaveformViewModel
) {
    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = XenoTheme.colors.card),
    ) {
        // Same recipe as DisplayCard: no card padding, rows span the full
        // card width at a uniform 44dp and inset their own content by 16dp;
        // the read button carries its own spacing.
        Column {
            Column {
                CalibrationRow(stringResource(R.string.calibration_low_scale), calibration.lowScaleMultiplier)
                CalibrationRow(stringResource(R.string.calibration_low_offset), calibration.lowOffsetUa, "\u03BCA")
                CalibrationRow(stringResource(R.string.calibration_mid_scale), calibration.midScaleMultiplier)
                CalibrationRow(stringResource(R.string.calibration_mid_offset), calibration.midOffsetUa, "\u03BCA")
                CalibrationRow(stringResource(R.string.calibration_high_scale), calibration.highScaleMultiplier)
                CalibrationRow(stringResource(R.string.calibration_high_offset), calibration.highOffsetUa, "\u03BCA")
            }

            GlassActionButton(
                onClick = { viewModel.loadCalibration() },
                onClickLabel = stringResource(R.string.read),
                tint = settingsButtonColor,
                backdrop = pillBackdrop,
                enabled = isConnected,
                modifier = Modifier.fillMaxWidth()
                    // Same perceived-margin trick as the device card: the
                    // last calibration row leaves ~10dp of centered-text
                    // whitespace below it, so 2dp here yields a visible 12dp
                    // gap — identical to the left/right/bottom insets.
                    .padding(start = 12.dp, top = 2.dp, end = 12.dp, bottom = 12.dp)
                    .height(40.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = XenoTheme.colors.buttonText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                NexioText(
                    stringResource(R.string.read),
                    color = XenoTheme.colors.buttonText,
                    fontSize = 14.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Content inset for preference rows. The horizontal 16dp matches the
 * card padding the hand-built rows live under, but is applied INSIDE the row:
 * the row itself spans the full card width, so the press-row highlight/hold highlight
 * covers the whole line (clipped to the card's rounded corners by the card
 * surface) instead of an inset rectangle. Vertical 8dp + title line height
 * keeps the ~38dp rhythm the hand-built rows use.
 */
private val PreferenceRowInsideMargin = androidx.compose.foundation.layout.PaddingValues(
    horizontal = 16.dp, vertical = 8.dp
)

/**
 * Uniform 44dp height for the dropdown/switch preference rows. The card
 * comments (e.g. DisplayCard) describe how the press-row highlight highlight covers
 * a uniform fraction of the card given this height.
 */
private val PreferenceDisplayRowHeight = Modifier.height(44.dp)

@Composable
private fun LanguageSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val langCtx = AppSettings.localizedContext(LocalContext.current)
    val currentLanguage = AppSettings.language

    SettingsDropdownPreference(
        title = stringResource(R.string.language),
        items = listOf(
            langCtx.getString(R.string.system_default),
            langCtx.getString(R.string.chinese),
            langCtx.getString(R.string.english),
            langCtx.getString(R.string.japanese)
        ),
        selectedIndex = currentLanguage.ordinal,
        onSelectedIndexChange = { index ->
            AppSettings.updateLanguage(AppSettings.Language.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun ColorModeSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val currentMode = AppSettings.colorMode
    val localizedCtx = AppSettings.localizedContext(LocalContext.current)

    SettingsDropdownPreference(
        title = stringResource(R.string.color_mode),
        items = listOf(
            localizedCtx.getString(R.string.system_default),
            localizedCtx.getString(R.string.always_light),
            localizedCtx.getString(R.string.always_dark)
        ),
        selectedIndex = currentMode.ordinal,
        onSelectedIndexChange = { index ->
            AppSettings.updateColorMode(AppSettings.ColorMode.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun ChartScaleModeSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val currentMode = AppSettings.chartScaleMode
    val localizedCtx = AppSettings.localizedContext(LocalContext.current)

    SettingsDropdownPreference(
        title = stringResource(R.string.chart_scale_mode),
        items = listOf(
            localizedCtx.getString(R.string.chart_scale_auto),
            localizedCtx.getString(R.string.chart_scale_full_range)
        ),
        selectedIndex = currentMode.ordinal,
        onSelectedIndexChange = { index ->
            AppSettings.updateChartScaleMode(AppSettings.ChartScaleMode.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

/**
 * Visible history length in the tablet-landscape ("large screen") chart.
 * Like the rail-side setting it stays visible on phones but is disabled
 * there: the large-screen layout only exists on tablet-class devices.
 */
@Composable
private fun ChartLandscapeWindowSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val localizedCtx = AppSettings.localizedContext(LocalContext.current)

    SettingsDropdownPreference(
        title = stringResource(R.string.chart_landscape_window_setting),
        items = listOf(
            localizedCtx.getString(R.string.chart_landscape_window_8s),
            localizedCtx.getString(R.string.chart_landscape_window_12s),
            localizedCtx.getString(R.string.chart_landscape_window_16s),
        ),
        selectedIndex = AppSettings.chartLandscapeWindow.ordinal,
        enabled = isTabletDevice(),
        onSelectedIndexChange = { index ->
            AppSettings.updateChartLandscapeWindow(AppSettings.ChartLandscapeWindow.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun ChartAxisSetting(
    primary: Boolean,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val localizedCtx = AppSettings.localizedContext(LocalContext.current)
    val items = AppSettings.ChartAxisMetric.entries.map { metric ->
        when (metric) {
            AppSettings.ChartAxisMetric.VOLTAGE -> localizedCtx.getString(R.string.island_voltage_label)
            AppSettings.ChartAxisMetric.CURRENT -> localizedCtx.getString(R.string.island_current_label)
            AppSettings.ChartAxisMetric.POWER -> localizedCtx.getString(R.string.island_power_label)
            AppSettings.ChartAxisMetric.NONE -> localizedCtx.getString(R.string.chart_axis_none)
        }
    }
    SettingsDropdownPreference(
        title = stringResource(if (primary) R.string.chart_axis_left else R.string.chart_axis_right),
        items = items,
        selectedIndex = (if (primary) AppSettings.chartAxisLeft else AppSettings.chartAxisRight).ordinal,
        onSelectedIndexChange = { index ->
            val chosen = AppSettings.ChartAxisMetric.entries[index]
            // The two axes always stay distinct: picking the other side's
            // metric swaps the two instead of duplicating it.
            if (primary) {
                if (chosen == AppSettings.chartAxisRight) {
                    AppSettings.updateChartAxes(chosen, AppSettings.chartAxisLeft)
                } else {
                    AppSettings.updateChartAxes(chosen, AppSettings.chartAxisRight)
                }
            } else {
                if (chosen == AppSettings.chartAxisLeft) {
                    AppSettings.updateChartAxes(AppSettings.chartAxisRight, chosen)
                } else {
                    AppSettings.updateChartAxes(AppSettings.chartAxisLeft, chosen)
                }
            }
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

/**
 * Whether the home screen shows the chart-tune quick button at all (the disc
 * beside the bottom bar / the rail's first circle). Same switch-row recipe as
 * the other boolean preferences: the whole line toggles, the NexioUI switch on
 * the right mirrors the state.
 */
@Composable
private fun ChartQuickToggleSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val enabled = AppSettings.chartTuneButtonEnabled
    val title = stringResource(R.string.chart_quick_toggle)
    val toggleLabel = stringResource(R.string.a11y_toggle_option, title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                role = Role.Switch,
                onClickLabel = toggleLabel,
                onClick = { AppSettings.updateChartTuneButtonEnabled(!enabled) }
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioText(title, fontSize = 15.sp, color = labelColor)
        Box(
            modifier = Modifier.width(130.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            NexioSwitch(
                checked = enabled,
                onCheckedChange = { AppSettings.updateChartTuneButtonEnabled(it) },
            )
            // NexioUI Switch: thumb stays white, the track reads the theme
            // primary (the app's teal via the Nexio theme bridge) — same
            // recipe the legacy switch had, with drag-to-toggle on top.
        }
    }
}

/**
 * Which screen edge the tablet-landscape rail docks to. Flipping it plays the
 * dock switch: the rail slides out through its edge, the content glides over,
 * the rail slides in through the other edge (see MainActivity / RailDock).
 */
@Composable
private fun RailSideSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    SettingsDropdownPreference(
        title = stringResource(R.string.settings_rail_side),
        items = listOf(
            stringResource(R.string.settings_rail_side_left),
            stringResource(R.string.settings_rail_side_right)
        ),
        selectedIndex = if (AppSettings.railOnRight) 1 else 0,
        // The dock switch only exists in the tablet landscape layout, but the
        // choice persists across rotation — gate on the DEVICE class, not the
        // current orientation, so a tablet in portrait can still edit it.
        // A phone never has the rail at all: there the row stays greyed out.
        enabled = isTabletDevice(),
        onSelectedIndexChange = { index ->
            AppSettings.updateRailOnRight(index == 1)
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun NotificationCard(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = XenoTheme.colors.card),
    ) {
        Column {
            NotificationSetting(labelColor, valueColor, permissionLauncher)
            NotificationStyleSetting(labelColor, valueColor)
            IslandSlotSetting(primary = true, labelColor = labelColor, valueColor = valueColor)
            IslandSlotSetting(primary = false, labelColor = labelColor, valueColor = valueColor)
            ChipMetricSetting(labelColor, valueColor)
        }
    }
}

/**
 * The notification style dropdown: plain tray entry, HyperOS 超级岛, or
 * Google Live Updates. When the picked style is one the device can't carry,
 * a hint line appears under the row (the notification pipeline falls back
 * to the plain template at runtime). Support probes are cached by the
 * router, so the check is free after the first evaluation.
 */
@Composable
private fun NotificationStyleSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val ctx = AppSettings.localizedContext(LocalContext.current)
    val items = listOf(
        ctx.getString(R.string.notification_style_plain),
        ctx.getString(R.string.notification_style_island),
        ctx.getString(R.string.notification_style_live_update)
    )
    SettingsDropdownPreference(
        title = stringResource(R.string.notification_style),
        items = items,
        selectedIndex = AppSettings.notificationStyle.ordinal,
        onSelectedIndexChange = { index ->
            AppSettings.updateNotificationStyle(AppSettings.NotificationStyle.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )

    val style = AppSettings.notificationStyle
    // Only the island option carries the unsupported hint: picking it on a
    // device without the focus protocol silently falls back to plain and the
    // user deserves a why. Live-update quietly falls back the same way, but
    // its lack of support (old Android) isn't worth a permanent red line —
    // the dropdown simply reads as a no-op until it does.
    val unsupported = when (style) {
        AppSettings.NotificationStyle.ISLAND ->
            if (!LiveNotificationRouter.islandSupported(ctx))
                stringResource(R.string.island_unsupported_hint) else null
        else -> null
    }
    if (unsupported != null) {
        NexioText(
            text = unsupported,
            fontSize = 13.sp,
            color = NexioTheme.colorScheme.error,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}

/** Metric picker labels resolved in the in-app locale. */
@Composable
private fun notificationMetricLabels(): List<String> {
    val ctx = AppSettings.localizedContext(LocalContext.current)
    return AppSettings.NotificationMetric.entries.map { metric ->
        when (metric) {
            AppSettings.NotificationMetric.VOLTAGE -> ctx.getString(R.string.island_voltage_label)
            AppSettings.NotificationMetric.CURRENT -> ctx.getString(R.string.island_current_label)
            AppSettings.NotificationMetric.POWER -> ctx.getString(R.string.island_power_label)
            AppSettings.NotificationMetric.DURATION -> ctx.getString(R.string.island_duration_label)
        }
    }
}

@Composable
private fun IslandSlotSetting(
    primary: Boolean,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val items = notificationMetricLabels()
    SettingsDropdownPreference(
        title = stringResource(if (primary) R.string.island_slot_first else R.string.island_slot_second),
        items = items,
        selectedIndex = (if (primary) AppSettings.islandSlotFirst else AppSettings.islandSlotSecond).ordinal,
        onSelectedIndexChange = { index ->
            val chosen = AppSettings.NotificationMetric.entries[index]
            // The two slots always stay distinct: picking the other slot's
            // metric swaps the two instead of duplicating.
            if (primary) {
                if (chosen == AppSettings.islandSlotSecond) {
                    AppSettings.updateIslandSlots(chosen, AppSettings.islandSlotFirst)
                } else {
                    AppSettings.updateIslandSlots(chosen, AppSettings.islandSlotSecond)
                }
            } else {
                if (chosen == AppSettings.islandSlotFirst) {
                    AppSettings.updateIslandSlots(AppSettings.islandSlotSecond, chosen)
                } else {
                    AppSettings.updateIslandSlots(AppSettings.islandSlotFirst, chosen)
                }
            }
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun ChipMetricSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val ctx = AppSettings.localizedContext(LocalContext.current)
    val items = AppSettings.ChipMetric.entries.map { metric ->
        when (metric) {
            AppSettings.ChipMetric.VOLTAGE -> ctx.getString(R.string.island_voltage_label)
            AppSettings.ChipMetric.CURRENT -> ctx.getString(R.string.island_current_label)
            AppSettings.ChipMetric.POWER -> ctx.getString(R.string.island_power_label)
        }
    }
    SettingsDropdownPreference(
        title = stringResource(R.string.chip_metric_label),
        items = items,
        selectedIndex = AppSettings.chipMetric.ordinal,
        onSelectedIndexChange = { index ->
            AppSettings.updateChipMetric(AppSettings.ChipMetric.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun NotificationSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    val context = LocalContext.current
    val enabled = AppSettings.notificationEnabled
    val title = stringResource(R.string.notification_push)
    val toggleLabel = stringResource(R.string.a11y_toggle_option, title)

    // Shared toggle target: the row click and the switch itself both funnel
    // through here, so pressing anywhere on the line behaves the same
    // (permission ask on turn-on). The keep-alive service only exists while
    // a recording runs, so a preference flip needs no service interaction:
    // the next 1 Hz sample tick re-evaluates what (if anything) is pushed.
    val toggleNotification: (Boolean) -> Unit = { turnOn ->
        if (turnOn) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED
            ) {
                AppSettings.updateNotificationEnabled(true)
            } else {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            AppSettings.updateNotificationEnabled(false)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                role = Role.Switch,
                onClickLabel = toggleLabel,
                onClick = { toggleNotification(!enabled) }
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioText(title, fontSize = 15.sp, color = labelColor)
        Box(
            modifier = Modifier.width(130.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            NexioSwitch(
                checked = enabled,
                onCheckedChange = toggleNotification,
            )
        }
    }
}

@Composable
private fun AutoConnectSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val enabled = AppSettings.autoConnect
    val title = stringResource(R.string.auto_connect)
    val toggleLabel = stringResource(R.string.a11y_toggle_option, title)

    // preference-row switch rows: the WHOLE line is the toggle target. Tapping
    // the row flips the switch (the PressRowIndication highlight plays under
    // the finger); tapping the switch itself still works — the switch
    // consumes its own tap, so the row handler never double-fires.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                role = Role.Switch,
                onClickLabel = toggleLabel,
                onClick = { AppSettings.updateAutoConnect(!enabled) }
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioText(title, fontSize = 15.sp, color = labelColor)
        Box(
            modifier = Modifier.width(130.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            NexioSwitch(
                checked = enabled,
                onCheckedChange = { turnOn -> AppSettings.updateAutoConnect(turnOn) },
            )
        }
    }
}

@Composable
private fun RecordingDurationLimitSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val currentLimit = AppSettings.recordingDurationLimitMin
    val limitCtx = AppSettings.localizedContext(LocalContext.current)

    SettingsDropdownPreference(
        title = stringResource(R.string.recording_duration_limit),
        items = AppSettings.RECORDING_DURATION_OPTIONS.map { minutes ->
            String.format(limitCtx.getString(R.string.recording_duration_value), minutes)
        },
        selectedIndex = AppSettings.RECORDING_DURATION_OPTIONS.indexOf(currentLimit),
        onSelectedIndexChange = { index ->
            AppSettings.updateRecordingDurationLimit(AppSettings.RECORDING_DURATION_OPTIONS[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
private fun RangeSetting(
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    onRangeChange: (RangeMode) -> Unit
) {
    val currentRange = AppSettings.range
    val rangeCtx = AppSettings.localizedContext(LocalContext.current)

    SettingsDropdownPreference(
        title = stringResource(R.string.range),
        items = RangeMode.entries.map { mode ->
            when (mode) {
                RangeMode.AUTO -> rangeCtx.getString(R.string.range_auto)
                RangeMode.LOW -> rangeCtx.getString(R.string.range_low)
                RangeMode.MID -> rangeCtx.getString(R.string.range_mid)
                RangeMode.HIGH -> rangeCtx.getString(R.string.range_high)
            }
        },
        selectedIndex = currentRange.ordinal,
        onSelectedIndexChange = { index ->
            // Persistence and the device push live in the ViewModel: it owns
            // the rollback / device-truth correction, so the dropdown must
            // not write AppSettings.range directly.
            onRangeChange(RangeMode.entries[index])
        },
        modifier = PreferenceDisplayRowHeight,
        insideMargin = PreferenceRowInsideMargin
    )
}

@Composable
fun CalibrationRow(label: String, value: Float, unit: String = "") {
    val colors = XenoTheme.colors
    val labelColor = colors.buttonText
    val valueColor = colors.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioText(label, fontSize = 15.sp, color = labelColor)
        NexioText(
            "${String.format("%.6f", value)} $unit",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

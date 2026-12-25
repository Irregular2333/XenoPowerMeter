package com.irregular.xenopowermeter

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.ComponentActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalOverscrollFactory
import com.haooz.nexioui.overscroll.NexioOverscrollFactory
import com.haooz.softglass.backdrop.backdrops.layerBackdrop as softglassLayerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop as rememberSoftglassLayerBackdrop
import com.irregular.xenopowermeter.ui.XenoRail
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haooz.nexioui.iconbutton.IconButton as NexioIconButton
import com.haooz.nexioui.dropdown.DropdownColors
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.navstack.MainLayerTransition
import com.haooz.nexioui.navstack.NavStackDirection
import com.haooz.nexioui.navstack.NavTransitionState
import com.haooz.nexioui.navstack.NexioNavStack
import com.haooz.nexioui.navstack.rememberNavTransitionState
import com.haooz.nexioui.navstack.resumeOnCurveRange
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.glass.CustomizeFill
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.AppSettings.ChartAxisMetric
import com.irregular.xenopowermeter.AppSettings.ChartLandscapeWindow
import com.irregular.xenopowermeter.AppSettings.ChartScaleMode
import com.irregular.xenopowermeter.platform.initToast
import com.irregular.xenopowermeter.platform.showToast
import com.irregular.xenopowermeter.ui.bottomBarInset
import com.irregular.xenopowermeter.ui.BottomBarHeight
import com.irregular.xenopowermeter.ui.BottomBarLift
import com.irregular.xenopowermeter.ui.isTabletDevice
import com.irregular.xenopowermeter.ui.isTabletLandscape
import com.irregular.xenopowermeter.ui.RailPageEnd
import com.irregular.xenopowermeter.ui.RailPageStart
import com.irregular.xenopowermeter.ui.RailDock
import com.irregular.xenopowermeter.ui.RailDockSlide
import com.irregular.xenopowermeter.ui.RailPageGutter
import com.irregular.xenopowermeter.ui.RailActionGap
import com.irregular.xenopowermeter.ui.BottomBarItem
import com.irregular.xenopowermeter.ui.ChartTuneShadowRoom
import com.irregular.xenopowermeter.ui.XenoBottomBar
import com.irregular.xenopowermeter.ui.RailLength
import com.irregular.xenopowermeter.ui.RailThickness
import com.irregular.xenopowermeter.ui.railTopInset
import com.haooz.nexioui.dropdown.DropdownSubmenuRow
import com.haooz.nexioui.dropdown.MorphDropdownMenu
import com.haooz.nexioui.dropdown.MorphDropdownMenuItem
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.dropdown.MorphDropdownShadowPadding
import com.haooz.nexioui.overlaydialog.LocalOverlayDialogBackdrop
import com.haooz.nexioui.overlaydialog.LocalOverlayDialogBackdropFallbackColor
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.overlaydialog.OverlayDialogGlassPrewarm
import com.irregular.xenopowermeter.ui.main.MainScreen
import com.irregular.xenopowermeter.ui.about.AboutScreen
import com.irregular.xenopowermeter.ui.about.ChangelogScreen
import com.irregular.xenopowermeter.ui.about.DeveloperNoteScreen
import com.irregular.xenopowermeter.ui.bottomNavItems
import com.irregular.xenopowermeter.ui.settings.SettingsScreen
import com.irregular.xenopowermeter.ui.theme.AppNexioScaffold
import com.irregular.xenopowermeter.ui.theme.AppNexioTheme
import com.irregular.xenopowermeter.ui.theme.AppWindowInsets
import com.irregular.xenopowermeter.ui.theme.XenoMotion
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import com.irregular.xenopowermeter.ui.theme.XenoPowerMeterTheme
import com.irregular.xenopowermeter.ui.theme.rememberScreenCornerRadiiPx
import com.irregular.xenopowermeter.viewmodel.WaveformViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private const val DIALOG_GLASS_PREWARM_DELAY_MS = 120L
private const val DIALOG_GLASS_PREWARM_FRAMES = 3
// 1dp 面积本身几乎不可见；alpha 保持非零，避免 HWUI 把 alpha=0 的节点直接跳过。
private const val DIALOG_GLASS_PREWARM_ALPHA = 0.01f

/** 每个进程只预热一次；Activity 重建时不必重复执行。 */
private object DialogGlassPrewarmSession {
    var warmed = false
}

/**
 * Context carrying the in-app locale for Compose string lookups. Still
 * exposes the activity's result registry — rememberLauncherForActivityResult
 * resolves it from LocalContext, and a plain configuration context would
 * break the SAF export and permission launchers.
 */
private class LocalizedActivityContext(
    context: Context,
    private val activity: ComponentActivity
) : ContextWrapper(context), ActivityResultRegistryOwner {
    override val activityResultRegistry: ActivityResultRegistry
        get() = activity.activityResultRegistry

    // The wrapped configuration context carries no activity token, so
    // startActivity on it crashes with "Calling startActivity() from outside
    // of an Activity context" (link clicks on the About page). Delegate to
    // the real activity instead.
    override fun startActivity(intent: Intent) {
        activity.startActivity(intent)
    }
}

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    /** Set when the activity was launched (or re-delivered) by a USB_DEVICE_ATTACHED intent. */
    private val usbAttachEvents = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The landscape layout is tablet-only by design: phones never enter it,
        // so stop them from rotating at all (tablet-class devices stay free).
        if (!isTabletDevice(this)) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        AppSettings.init(this)
        applyLocale()
        // 全局提示条接线：applicationContext 避免 Toast 挂住 Activity 实例；
        // 时长语义与系统一致（SHORT/LONG）。
        initToast { message, long ->
            android.widget.Toast.makeText(
                applicationContext,
                message,
                if (long) android.widget.Toast.LENGTH_LONG
                else android.widget.Toast.LENGTH_SHORT
            ).show()
        }
        enableEdgeToEdge()
        requestNotificationPermission()
        if (intent?.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            usbAttachEvents.value = true
        }
        setContent {
            XenoPowerMeterTheme {
                // Hot language switching: provide a context carrying the
                // in-app locale so every stringResource re-resolves as soon as
                // AppSettings.language changes — no activity recreation.
                val language = AppSettings.language
                // locale is in configChanges (the per-app locale write no
                // longer recreates the activity), so key the remember on the
                // live configuration locales as well: in SYSTEM mode a device
                // language change must still refresh the localized context.
                val configuration = LocalConfiguration.current
                val localizedContext = remember(language, configuration.locales) {
                    AppSettings.localizedContext(this)
                }
                CompositionLocalProvider(
                    LocalContext provides LocalizedActivityContext(localizedContext, this),
                    // The navigationevent compose local resolves via a View-tree
                    // tag that ComponentActivity.setContentView sets; provide
                    // the owner explicitly anyway so popup windows can never
                    // miss it regardless of host-activity quirks.
                    androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
                        provides this
                ) {
                    // NexioUI scope: app palette mapped into NexioTheme + root
                    // scaffold hosting the library's popup layer. Phase 1 of
                    // the NexioUI migration — behavior-neutral for now.
                    AppNexioTheme {
                        AppNexioScaffold { scaffoldPadding ->
                            XenoPowerApp(usbAttachEvents, scaffoldPadding)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            usbAttachEvents.value = true
        }
    }

    private fun applyLocale() {
        // Per-app locales via the platform API (minSdk 33 — the framework
        // LocaleManager IS the same mechanism AppCompatDelegate delegates to
        // on this API level). System-persisted, applies to system dialogs and
        // permission prompts too; the Compose hot-switch path runs through
        // AppSettings.localizedContext and is unaffected.
        AppSettings.applyApplicationLocale()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
fun XenoPowerApp(
    usbAttachEvents: MutableStateFlow<Boolean>,
    scaffoldPadding: PaddingValues,
) {
    val viewModel: WaveformViewModel = viewModel()
    // The About subpages (release notes and the developer's note) live above
    // the pager as full-screen pages: opening one must not tear down the tab
    // pages (or their scroll positions), and the floating bar has to disappear
    // behind it, which an in-page overlay could not do.
    //
    // Held as the State object rather than read through a delegate: reading it
    // here would put the read in this function's restart scope, so flipping it
    // would re-run the whole screen — pager, bars, waveform and all — on the
    // very frame the page is composed, which measured as a ~70ms stall right
    // after the tap. [AboutSubpageNavigationHost] reads these states instead,
    // so only that tiny composable invalidates.
    val showChangelog = rememberSaveable { mutableStateOf(false) }
    val showDeveloperNote = rememberSaveable { mutableStateOf(false) }
    // One shared progress drives both the main layer's parallax and the official
    // stack's page transition. It is only read during layout/draw by those two
    // hosts, so its animation never invalidates the whole app.
    val mainTransition = rememberNavTransitionState(initialValue = 0f)
    // ViewPager-style pager (the Compose counterpart of ViewPager2/PageView):
    // the pages sit side by side on a horizontal track, so swiping flips
    // pages with finger-following physics and tab taps scroll the track.
    val pagerState = rememberPagerState(initialPage = 0) { bottomNavItems.size }
    val view = LocalView.current
    val isRecording by viewModel.recorder.isRecording.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val usbAttached by usbAttachEvents.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.connectionEvents.collect { message ->
            showToast(message)
        }
    }

    // Auto-connect when the system launched the app by plugging the meter in.
    // Always consume the event, even while already connected — otherwise a
    // redelivered attach intent lingers and fires a bogus "connect" the moment
    // the device disconnects.
    LaunchedEffect(usbAttached) {
        if (usbAttached) {
            usbAttachEvents.value = false
            if (!isConnected) {
                viewModel.connectAuto()
            }
        }
    }

    SideEffect {
        val window = (view.context as? ComponentActivity)?.window
        if (isRecording) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val appInsets = AppWindowInsets(
        top = scaffoldPadding.calculateTopPadding(),
        bottom = scaffoldPadding.calculateBottomPadding(),
    )
    val backgroundColor = NexioTheme.colorScheme.background
    // rememberLayerBackdrop keys its onDraw lambda, so an inline lambda would
    // rebuild the backdrop on every recomposition. Hoisting it keeps the layer
    // (and its recorded layout coordinates) stable across recompositions.
    val backgroundColorState = rememberUpdatedState(backgroundColor)
    val backdropOnDraw: ContentDrawScope.() -> Unit = remember {
        {
            drawRect(backgroundColorState.value)
            drawContent()
        }
    }
    // The single glass sampling layer: NexioUI's BottomBar, the landscape rail
    // and the action discs all read this softglass snapshot, so every piece of
    // glass refracts the same page content through the same material.
    val barGlassBackdrop = rememberSoftglassLayerBackdrop(onDraw = backdropOnDraw)

    // The landscape rail's own sampling source. During a dock switch the rail
    // column travels through the window edge — partially OUTSIDE the pager's
    // recorded bounds — and SoftGlass mixes the out-of-source transparent
    // pixels into the glass tint as flat grey blocks. Same defect the
    // OverlayDialog used to show when a panel slid partly off-screen, same
    // recipe as its fix below: underlay the page colour across the whole
    // sampling clip first, then sample the real content on top. Inside the
    // pager's bounds the layer is opaque, so the underlay changes nothing;
    // outside them it supplies the missing colour instead of transparency.
    val railUnderlayOnDraw: DrawScope.() -> Unit = remember {
        {
            drawContext.canvas.nativeCanvas.drawColor(
                backgroundColorState.value.toArgb(),
                android.graphics.BlendMode.SRC,
            )
        }
    }
    val railGlassBackdrop = rememberCombinedBackdrop(
        rememberCanvasBackdrop(railUnderlayOnDraw),
        barGlassBackdrop
    )

    val bottomBarHeight = BottomBarHeight
    // Landscape turns the pill on its side and hangs it off the start edge;
    // portrait keeps it floating along the bottom. Everything below reads this
    // one flag, so the bar, the pages' insets and the pages' own bands agree.
    // Tablet-class devices only — a rotated phone keeps the bottom bar.
    val isLandscape = isTabletLandscape()

    // The rail dock switch: when the setting flips, the rail first slides out
    // through its occupied edge (the content holds its slot), then — in ONE
    // synchronized motion — the rail enters through the other edge while the
    // pages glide (RIGIDLY — the pager translates, its layout never changes)
    // to make room for it. In portrait the dock state is reset to its neutral
    // values — the pages fall back to the static insets.
    LaunchedEffect(isLandscape, AppSettings.railOnRight) {
        if (!isLandscape) {
            RailDock.dockedRight = false
            RailDock.progress.snapTo(1f)
            RailDock.shift.snapTo(1f)
            return@LaunchedEffect
        }
        val target = AppSettings.railOnRight
        if (target == RailDock.dockedRight) {
            if (RailDock.progress.value != 1f) {
                RailDock.progress.snapTo(1f)
                RailDock.shift.snapTo(if (target) 0f else 1f)
            }
            return@LaunchedEffect
        }
        // Leg 1 — exit through the occupied edge; the content holds its slot.
        val (exitMillis, exitEasing) = resumeOnCurveRange(
            fromProgress = RailDock.progress.value,
            toProgress = 0f,
            fullEasing = XenoMotion.RailDockExitEasing,
            totalDurationMillis = XenoMotion.RailDockLegMillis,
            invertGlobal = true,
            minDurationMillis = 1,
        )
        RailDock.progress.animateTo(
            0f,
            tween(exitMillis, easing = exitEasing)
        )
        // Flip the side while the rail is fully off-screen: the alignment and
        // padding swap below is then an invisible jump.
        RailDock.dockedRight = target
        // Leg 2 — the rail enters through the new edge while the content
        // glides rigidly to its new slot in lockstep (identical tween, run
        // concurrently): the rail's appearance and the content's translation
        // are ONE synchronized motion, and the 8dp gutter between them holds
        // steady through the whole flight.
        val (enterMillis, enterEasing) = resumeOnCurveRange(
            fromProgress = RailDock.progress.value,
            toProgress = 1f,
            fullEasing = XenoMotion.RailDockEnterEasing,
            totalDurationMillis = XenoMotion.RailDockLegMillis,
            minDurationMillis = 1,
        )
        launch {
            RailDock.progress.animateTo(
                1f,
                tween(enterMillis, easing = enterEasing)
            )
        }
        RailDock.shift.animateTo(
            if (target) 0f else 1f,
            tween(enterMillis, easing = enterEasing)
        )
    }

    // Chart-tune menu. It grows out of an invisible seed that hangs on
    // whichever disc opened it — the portrait/phone-landscape floating disc
    // or the tablet rail's top circle; the seed composes the NexioUI panel.
    var showChartTune by remember { mutableStateOf(false) }
    // Where the tune disc currently is, in root coordinates. The menu is hosted
    // by a full-screen box and translated onto this rect (see ChartTuneMenu):
    // the disc itself cannot host it, because a 60dp node would neither lay the
    // 200dp card out nor receive taps on it.
    var tuneAnchor by remember { mutableStateOf(Rect.Zero) }
    // The menu host box's root origin — it translates the menu's ball onto the
    // disc slot (see the host below).
    var tuneHostOrigin by remember { mutableStateOf(Offset.Zero) }
    // The tune ball sits alongside the nav chrome. While collapsed it belongs
    // underneath the bar/rail (same hierarchy as the library's capsule over
    // its action circle); while expanding, the whole menu must rise above the
    // chrome so the panel is never clipped by the bar. Tracking the library's
    // own fraction keeps the layer above the chrome until the close animation
    // has fully collapsed back to the ball.
    val chartTuneFraction = remember { Animatable(0f) }
    val chartTuneAboveChrome by remember {
        derivedStateOf { showChartTune || chartTuneFraction.value > 0.001f }
    }
    val navChromeZIndex = if (chartTuneAboveChrome) 0f else 1f
    val chartTuneZIndex = if (chartTuneAboveChrome) 2f else 0f

    // Phone-class landscape keeps the portrait layout — bar along the bottom —
    // which is where its chart-tune disc parks: above the capsule, not beside
    // it (portrait) as the same disc does upright.
    val configuration = LocalConfiguration.current
    val isPhoneLandscape =
        !isLandscape && configuration.screenWidthDp > configuration.screenHeightDp

    // 手机弹窗下移时，面板的一部分会超出 Pager 的录制范围。先补页面底色，
    // 再采样真实内容，避免 SoftGlass 将源外透明像素当作黑色参与玻璃调色。
    // 底色在效果输入侧合成，保留页面内容的折射；平板侧栏沿用原采样源。
    val dialogGlassBackdrop = if (isLandscape) {
        barGlassBackdrop
    } else {
        val dialogBackgroundOnDraw: DrawScope.() -> Unit = remember {
            {
                // 填满录制画布的实际 clip，不再只画 DrawScope.size 的面板矩形。
                // 外扩或位移后的可绘制区域也一起补底，随后仍叠加 Pager 的真实内容。
                drawContext.canvas.nativeCanvas.drawColor(
                    backgroundColorState.value.toArgb(),
                    android.graphics.BlendMode.SRC,
                )
            }
        }
        val dialogBackground = rememberCanvasBackdrop(dialogBackgroundOnDraw)
        rememberCombinedBackdrop(dialogBackground, barGlassBackdrop)
    }
    CompositionLocalProvider(
        LocalOverlayDialogBackdrop provides
            if (NexioMaterial.glassEffectsEnabled()) dialogGlassBackdrop else null,
        // HWUI 可能在录制之后裁掉离屏输入；最终 shader 的每个缺失样本也要补底。
        LocalOverlayDialogBackdropFallbackColor provides
            if (!isLandscape) backgroundColor else Color.Unspecified,
    ) {
        Box(Modifier.fillMaxSize()) {
            // The main layer — everything the release-notes page covers.
            // NexioUI owns its parallax, frozen-content signal and covered
            // skip-draw. The pager and all glass recorders stay inside this
            // layer, so they move together and sampling coordinates stay aligned.
        MainLayerTransition(
            state = mainTransition,
            modifier = Modifier.fillMaxSize(),
            parallax = XenoMotion.ChangelogParallax,
        ) {
        // Pages run edge-to-edge; the bar floats above them, and the
        // scrollable pages dissolve their edges into it with blur bands.
        // One page factory for both orientations so the two pagers can't
        // drift apart.
        val pageContent: @Composable androidx.compose.foundation.pager.PagerScope.(Int) -> Unit = { page ->
            when (page) {
                0 -> // Reserve the floating bar's zone so the info card /
                    // buttons / chart stack keeps filling the screen exactly
                    // as before. In landscape that zone is the rail on the
                    // start edge instead of the strip along the bottom.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (isLandscape) {
                                    // The pages' layout is the FIXED docked-right
                                    // slot (RailPageStart = gutter, RailPageEnd =
                                    // gutter+rail+gutter); when the rail docks on
                                    // the start edge the pager translates rigidly
                                    // by RailDockSlide instead of the insets ever
                                    // animating — a dock switch never re-lays-out
                                    // the pages, so cards glide without stretching.
                                    Modifier.padding(
                                        start = RailPageStart,
                                        end = RailPageEnd
                                    )
                                } else {
                                    Modifier
                                        .windowInsetsPadding(bottomBarInset(appInsets))
                                        .padding(bottom = bottomBarHeight + BottomBarLift)
                                }
                            )
                    ) {
                        MainScreen(viewModel = viewModel, topInset = appInsets.top)
                    }
                1 -> SettingsScreen(viewModel = viewModel, appInsets = appInsets)
                else -> AboutScreen(
                    onOpenChangelog = {
                        showDeveloperNote.value = false
                        showChangelog.value = true
                    },
                    onOpenDeveloperNote = {
                        showChangelog.value = false
                        showDeveloperNote.value = true
                    },
                    appInsets = appInsets,
                )
            }
        }

        // The pager follows the bar: portrait flips pages sideways along the
        // bottom pill, landscape flips them vertically alongside the panel —
        // the swipe axis matches the direction the navigation sits in.
        // No rubber band here: the rubber-band bounce belongs to the scrolling
        // lists, a paging swipe reads better stopping dead at the neighbour
        // page. The null provision must stop at the pager: pageContent runs
        // INSIDE the pager, so the pages (and every list in them) would inherit
        // the null and lose their bounce — provide the theme's bounce factory
        // again at the page level, where the lists actually live.
        val pagerModifier = Modifier
            .fillMaxSize()
            .softglassLayerBackdrop(barGlassBackdrop)
            .then(
                // The dock switch's rigid content glide. AFTER the glass
                // backdrop recorder — the recorder node itself must never be
                // transformed: the rail's discs map their screen position into
                // the recorder's coordinate space to sample, and a translated
                // recorder pushed that mapping off-screen (the discs' glass
                // sampled out of bounds and rendered as half-cut shapes). With
                // the translation INSIDE the recorder the sampled layer carries
                // the same glide and the refraction stays aligned.
                if (isLandscape) {
                    Modifier.graphicsLayer {
                        translationX = (RailDockSlide * RailDock.shift.value).toPx()
                    }
                } else {
                    Modifier
                }
            )
        val pagerNoBounce = LocalOverscrollFactory provides null
        val pageListBounce = LocalOverscrollFactory provides NexioOverscrollFactory
        // Container box: the pager and the nav chrome are siblings so the
        // chrome stays clickable above the pages.
        Box(
            Modifier.fillMaxSize()
        ) {
            if (isLandscape) {
                CompositionLocalProvider(pagerNoBounce) {
                    VerticalPager(
                        state = pagerState,
                        // Keep the adjacent page composed so sliding to it never pays a
                        // first-composition hitch.
                        beyondViewportPageCount = 1,
                        // The vertical swipe reads as page-flip only by accident and
                        // fights the pages' own scrolling lists; switching stays a
                        // rail-tap job, so the gesture is off entirely.
                        userScrollEnabled = false,
                        modifier = pagerModifier,
                        pageContent = { page ->
                            CompositionLocalProvider(pageListBounce) { pageContent(page) }
                        }
                    )
                }
            } else {
                CompositionLocalProvider(pagerNoBounce) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = pagerModifier,
                        pageContent = { page ->
                            CompositionLocalProvider(pageListBounce) { pageContent(page) }
                        }
                    )
                }
            }

            // Click-away sheet for the chart-tune morph menu. NexioUI's morph
            // menu is an in-layout transform, not a window overlay, so it brings
            // no scrim of its own: this transparent layer eats taps meant for
            // the pages and closes the menu. The chrome is composed after it, so
            // the bar and the action discs stay on top and remain clickable.
            // Back: NexioUI's menu registers its own predictive-back hook, but
            // that needs a navigation owner this host does not provide, so the
            // system back would simply fall through and leave the card up.
            NavigationBackHandlerFor(
                enabled = showChartTune,
                onBackCompleted = { showChartTune = false },
                onBackCancelled = { },
            )
            //
            if (showChartTune) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showChartTune = false }
                        // Touch-only click-away layer: not an app action, so it
                        // must not become an unlabeled button for TalkBack.
                        .clearAndSetSemantics {}
                )
            }

            val currentPage = pagerState.currentPage

            // Recomposition-driven, not disposal-driven: the onDispose of a
            // recreating activity's old composition can run AFTER the new
            // composition, which used to strand the flag at false and starve the
            // waveform while the Main page was clearly on screen.
            SideEffect {
                viewModel.setMainScreenVisible(currentPage == 0)
            }

            // The chart-tune disc only lives on the home page; swiping (or tapping)
            // away while its menu is open takes the menu down with it — otherwise
            // an orphaned panel would float over Settings with a dead anchor.
            LaunchedEffect(currentPage) {
                if (currentPage != 0) {
                    showChartTune = false
                }
            }

            // No entrance choreography on a cold start: when the quick-settings
            // switch is already on, the bar is born in its shifted slot and the
            // disc is born visible — animateDpAsState and animateFloatAsState
            // both start at their target, so nothing slides or fades on launch
            // (user request). The slide and fade still run for runtime changes:
            // toggling the switch, or swiping away from the home page.
            val tuneChromeVisible = remember {
                MutableTransitionState(AppSettings.chartTuneButtonEnabled)
            }
            tuneChromeVisible.targetState =
                currentPage == 0 && AppSettings.chartTuneButtonEnabled
            val discScale by animateFloatAsState(
                targetValue = if (tuneChromeVisible.targetState) 1f else 0.6f,
                animationSpec = XenoMotion.ControlSpring,
                label = "discScale"
            )

            // The portrait bar shares its bottom row with the chart-tune disc on
            // the home page: the disc sits one action gap off the capsule's end,
            // so the pair is only centred as a whole if the capsule gives up half
            // the disc's footprint. Off the home page the disc is gone and the
            // bar slides back to the true centre — the slide runs on the same
            // page-change beat as the disc's fade, so they read as one motion.
            val barRowOffset by animateDpAsState(
                targetValue = if (currentPage == 0 && AppSettings.chartTuneButtonEnabled) -(RailActionGap + BottomBarHeight) / 2 else 0.dp,
                animationSpec = XenoMotion.BarOffsetSpring,
                label = "barRowOffset"
            )

            // Tints for the action discs. The glass itself — blur, refraction,
            // directional light — is NexioUI's material (the same one the
            // bottom bar and the tablet panel wear); only the fill colour
            // differs per action, and it differs exactly the way the portrait
            // buttons do: connect wears the deeper teal, clear and record sit
            // on the bar colour, and a disabled action drops to the Material
            // grey instead of fading the teal (which read as "still active,
            // just dim"). Colours stay opaque — the library applies the glass
            // alpha itself.
            val colors = XenoTheme.colors
            val barTint = colors.bar
            val connectTint = colors.connectButton
            val disabledTintSurface = NexioTheme.colorScheme.onSurface
                .copy(alpha = 0.12f)
                .compositeOver(NexioTheme.colorScheme.surface)
            val disabledContentTint = NexioTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            val unselectedIconTint = colors.buttonText

            val barScope = rememberCoroutineScope()

            // Tab switching for both navigation surfaces: a crisp no-bounce
            // spring — a full screen-width travel settles in ~250ms without
            // overshoot.
            val goToTab: (Int) -> Unit = { target ->
                barScope.launch {
                    if (pagerState.currentPage != target ||
                        pagerState.currentPageOffsetFraction != 0f
                    ) {
                        pagerState.animateScrollToPage(
                            target,
                            animationSpec = XenoMotion.ControlSpring
                        )
                    }
                }
            }

            if (!isLandscape) {
                // NexioUI BottomBar: the tab pill with its drag-to-select
                // capsule slider, glassing the pages through the softglass
                // layer recorded above. The bar's pill width is derived from
                // the HOST width (fraction × tabs), so the bar is wrapped in a
                // fixed RailLength box: the pill then spans exactly the app's
                // 260dp capsule, floats centred, and leaves room for the tune
                // disc beside it (see barRowOffset and the disc row below).
                // tabWidthFraction stays 1f/tabs so the pill fills that box.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(navChromeZIndex)
                        .padding(bottom = BottomBarLift)
                        .windowInsetsPadding(bottomBarInset(appInsets))
                        .width(RailLength)
                        .offset(x = if (isPhoneLandscape) 0.dp else barRowOffset)
                ) {
                    // App-owned copy of NexioUI's BottomBar (ui/XenoBottomBar):
                    // identical drag-to-select interaction, but the glass fill is
                    // the app's teal instead of the library's fixed white, and the
                    // selected tab is *deepened* (black 6% / white 10%) the way the
                    // pre-migration bar did — the library hard-codes both.
                    XenoBottomBar(
                        items = bottomNavItems.map { screen ->
                            BottomBarItem(
                                icon = screen.icon,
                                label = stringResource(screen.labelRes),
                                contentDescription = stringResource(screen.labelRes)
                            )
                        },
                        selectedIndex = pagerState.currentPage,
                        onSelect = { target -> goToTab(target) },
                        backdrop = barGlassBackdrop,
                        height = bottomBarHeight,
                        tabWidthFraction = 1f / bottomNavItems.size,
                        // The pre-migration bar was `barColor` at 58% over the
                        // blurred backdrop; the glass paints the fill, so the
                        // alpha is what keeps that same pale sheet.
                        fillColor = barTint.copy(alpha = 0.58f),
                        iconColor = unselectedIconTint,
                        // The current tab wears the accent, the rest the muted
                        // 78% label colour — the pre-migration emphasis.
                        selectedIconColor = colors.accent,
                    )
                }
            } else {
                // ---- Tablet-landscape: app-owned XenoRail ----
                // The old "bottom bar standing on its end": one narrow glass
                // capsule docked to the start edge, vertically centred, with
                // the action discs riding above it in the same column. Pages
                // clear it through the fixed RailPageStart gutter — no panel
                // expand/collapse machinery any more.

                val circleTint = colors.buttonText
                val accentTint = NexioTheme.colorScheme.primary
                // Mirror the portrait record pill: the disc cross-fades its
                // base to the same red glass (62% toward E53935) and paints its
                // icon white while a measurement runs.
                val recordTransition by animateFloatAsState(
                    targetValue = if (isRecording) 1f else 0f,
                    animationSpec = XenoMotion.RecordFloatSpring,
                    label = "railRecordTransition"
                )
                val recordIconTint by animateColorAsState(
                    targetValue = if (isRecording) colors.recordingContent else circleTint,
                    animationSpec = XenoMotion.RecordColorSpring,
                    label = "railRecordIconTint"
                )
                val recordTintColor = lerp(
                    barTint,
                    colors.recordingAccent,
                    0.62f * recordTransition
                )

                // The rail's clear disc speaks the same wording as the portrait
                // ClearButton's dialog; strings resolve in composition so the
                // hot language switch provably re-resolves them.
                val clearTitle = stringResource(R.string.clear_waveform_confirm_message)
                val confirmLabel = stringResource(R.string.confirm_clear)
                val cancelLabel = stringResource(R.string.cancel)
                var showClearDialog by remember { mutableStateOf(false) }

                // NexioUI 玻璃确认弹窗（平板/横屏侧栏的清除入口）。
                OverlayDialog(
                    show = showClearDialog,
                    onDismissRequest = { showClearDialog = false },
                    title = clearTitle,
                    titleColor = colors.dialogTitle,
                    fill = CustomizeFill(colors.bar.copy(alpha = 0.58f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = cancelLabel,
                            onClick = { showClearDialog = false },
                            modifier = Modifier.weight(1f),
                            textColor = colors.menuTitle,
                            // 深色玻璃上 Black@0.10 比弹窗底还暗，按钮沉进玻璃里；
                            // 深色档翻成 White@0.14 让面从暗底上浮出来，浅色档维持原样。
                            colors = ButtonDefaults.textButtonColors(
                                color = colors.cancelButtonGlass,
                                alpha = if (colors.isDark) 0.14f else 0.10f,
                            ),
                        )
                        FlatTextButton(
                            text = confirmLabel,
                            onClick = {
                                showClearDialog = false
                                viewModel.clearWaveform()
                            },
                            modifier = Modifier.weight(1f),
                            textColor = colors.onDestructiveAction,
                            colors = ButtonDefaults.textButtonColors(
                                color = colors.destructiveAction,
                                alpha = 1f,
                            ),
                        )
                    }
                }

                // The action discs ride ABOVE the nav rail in one start-aligned
                // column (the old Monitor-era arrangement). Each disc
                // expands/fades on its own, so the column re-flows smoothly
                // when the tune disc appears.
                // Spacing lives on the children (bottom padding), NOT on a
                // Column-level spacedBy: when the tune disc's AnimatedVisibility
                // removes itself at the end of its exit animation, a spacedBy
                // gap would vanish in a single frame — a visible jump right
                // after the otherwise smooth re-centring. Padding on the
                // children keeps every gap inside the animated measurement.
                Column(
                    modifier = Modifier
                        .zIndex(navChromeZIndex)
                        .then(
                            // The dock side: start edge (left) by default,
                            // end edge (right) when the rail is mirrored.
                            // The swap happens mid-switch while the column is
                            // fully off-screen, so it never shows.
                            if (RailDock.dockedRight) {
                                Modifier.align(Alignment.CenterEnd)
                                    .padding(end = RailPageGutter)
                            } else {
                                Modifier.align(Alignment.CenterStart)
                                    .padding(start = RailPageGutter)
                            }
                        )
                        .windowInsetsPadding(railTopInset(appInsets))
                        .graphicsLayer {
                            // The dock-switch flight: slide out through the
                            // occupied edge (leg 1), then in through the new
                            // one (leg 2). Reading RailDock inside the layer
                            // keeps every frame on the draw phase — no
                            // per-frame recomposition of the column.
                            val slide = (RailThickness + RailPageGutter) *
                                (1f - RailDock.progress.value)
                            translationX = if (RailDock.dockedRight) {
                                slide.toPx()
                            } else {
                                -slide.toPx()
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Chart settings. The disc is the primary menu's
                    // anchor; the panel seed hangs on it.
                    AnimatedVisibility(
                        visible = currentPage == 0 && AppSettings.chartTuneButtonEnabled,
                        enter = fadeIn(XenoMotion.FadeInSpec) +
                            expandVertically(XenoMotion.SizeSpring) +
                            scaleIn(
                                animationSpec = XenoMotion.ControlSpring,
                                initialScale = 0.6f,
                            ),
                        exit = fadeOut(XenoMotion.FadeOutSpec) +
                            shrinkVertically(XenoMotion.SizeSpring) +
                            scaleOut(
                                animationSpec = XenoMotion.ControlSpring,
                                targetScale = 0.6f,
                            )
                    ) {
                        // The glass disc is gone: the dropdown menu's own ball
                        // (hosted full-screen below) now lives on this slot —
                        // this empty box only feeds the slot's rect to it. The
                        // gap below the disc is part of the animated content so
                        // it shrinks to zero together with the slot.
                        Column {
                            Box(
                                Modifier
                                    .size(RailThickness)
                                    .onGloballyPositioned { tuneAnchor = it.boundsInRoot() }
                            )
                            Spacer(Modifier.height(RailActionGap))
                        }
                    }
                    Box(Modifier.padding(bottom = RailActionGap)) {
                        RailActionButton(
                            backdrop = railGlassBackdrop,
                            containerColor = connectTint,
                            disabledContainerColor = disabledTintSurface,
                            disabledTint = disabledContentTint,
                            icon = if (isConnected) Icons.Default.LinkOff else Icons.Default.Usb,
                            contentDescription = stringResource(
                                if (isConnected) R.string.disconnect else R.string.connect
                            ),
                            enabled = true,
                            tint = if (isConnected) accentTint else circleTint,
                            onClick = {
                                if (isConnected) viewModel.disconnect() else viewModel.connect()
                            }
                        )
                    }
                    Box(Modifier.padding(bottom = RailActionGap)) {
                        RailActionButton(
                            backdrop = railGlassBackdrop,
                            containerColor = barTint,
                            disabledContainerColor = disabledTintSurface,
                            disabledTint = disabledContentTint,
                            icon = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.clear),
                            enabled = !isRecording,
                            tint = circleTint,
                            onClick = { showClearDialog = true }
                        )
                    }
                    Box(Modifier.padding(bottom = RailActionGap)) {
                        RailActionButton(
                            backdrop = railGlassBackdrop,
                            containerColor = recordTintColor,
                            disabledContainerColor = disabledTintSurface,
                            disabledTint = disabledContentTint,
                            icon = if (isRecording) Icons.Default.Stop
                                   else Icons.Default.FiberManualRecord,
                            contentDescription = stringResource(
                                if (isRecording) R.string.stop else R.string.record
                            ),
                            enabled = isConnected || isRecording,
                            tint = recordIconTint,
                            onClick = { viewModel.toggleRecording() }
                        )
                    }

                    // The nav rail itself: the portrait XenoBottomBar standing
                    // on its end — same glass, same deepened selected tab,
                    // same drag-to-select capsule, axis flipped to Y.
                    XenoRail(
                        items = bottomNavItems.map { screen ->
                            BottomBarItem(
                                icon = screen.icon,
                                label = stringResource(screen.labelRes),
                                contentDescription = stringResource(screen.labelRes)
                            )
                        },
                        selectedIndex = pagerState.currentPage,
                        onSelect = { target -> goToTab(target) },
                        backdrop = railGlassBackdrop,
                        fillColor = barTint.copy(alpha = 0.58f),
                        iconColor = unselectedIconTint,
                        selectedIconColor = colors.accent,
                    )
                }
            } // else (isLandscape XenoRail)

            // The chart-tune disc (phone layouts) — a full-height companion of
            // the bottom bar: same 60dp glass disc as the capsule is tall, kept
            // one RailActionGap away from it, and the bar+disc pair is centred
            // as a whole. Upright the disc stands beside the capsule's far cap
            // (the bar itself slides left by half the disc's footprint to make
            // room, see its offset); a rotated phone lifts the disc above the
            // capsule, dead centre. Home page only: the disc fades in place, so
            // nothing behind it jumps.
            if (!isLandscape) {
                // Same beat as the bar's slide: both keyed on `currentPage`, so
                // the capsule moving left and the disc arriving run as one
                // motion. An earlier version held the disc back until the pager
                // settled; that removed the blink but split the choreography in
                // two — the bar parked in its shifted slot, then the disc showed
                // up. The blink was the old spring's 2-frame snap, which
                // [XenoMotion.DiscFadeMillis] now spends as a real 250ms fade, so waiting
                // for the swipe is no longer needed to hide it.
                AnimatedVisibility(
                    visibleState = tuneChromeVisible,
                    // Fade only, in place — no scale. This box is invisible
                    // (the ball is drawn by the full-screen host below), but
                    // its bounds feed the host's anchor: scaling it would make
                    // onGloballyPositioned report a moving rect and drag the
                    // ball along with the transition.
                    enter = fadeIn(XenoMotion.FadeInSpec),
                    exit = fadeOut(XenoMotion.FadeOutSpec),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(bottomBarInset(appInsets))
                        // The shadow padding below grows the content by one
                        // ShadowRoom on every side; because the box is bottom
                        // aligned that lifts the disc by exactly that much.
                        // Slide the whole node back down, so the disc keeps its
                        // row with the bar while the extra room stays inside the
                        // fade layer (and simply hangs into the inset below).
                        .offset(y = ChartTuneShadowRoom)
                ) {
                    val tuneDisc: @Composable () -> Unit = {
                        // The disc's ring shadow is drawn *outside* its 60dp
                        // bounds (radius + 2dp, then a 10dp blur). AnimatedVisibility
                        // fades through an offscreen layer whose bounds are
                        // exactly the content size, so for the whole fade the
                        // shadow was clipped away and then popped back on the
                        // last frame — the flash. This padding gives that layer
                        // room to keep it; the disc itself does not move, since
                        // both placements centre the padded box around it.
                        Box(Modifier.padding(ChartTuneShadowRoom)) {
                            // The glass disc is gone: the dropdown menu's own ball
                            // (hosted full-screen below) now lives on this slot. The
                            // padding keeps the ball's ring shadow inside the fade
                            // layer (same clipping fix as the old disc).
                            Box(
                                Modifier
                                    .size(BottomBarHeight)
                                    .onGloballyPositioned { tuneAnchor = it.boundsInRoot() }
                            )
                        }
                    }
                    if (isPhoneLandscape) {
                        // Hover over the capsule: a column as wide as the bar
                        // keeps the disc dead centre above it, lifted clear of
                        // the capsule's crown by one action gap.
                        Box(
                            modifier = Modifier
                                .padding(bottom = BottomBarLift + BottomBarHeight + RailActionGap)
                                .width(RailLength),
                            contentAlignment = Alignment.Center
                        ) {
                            tuneDisc()
                        }
                    } else {
                        // Same row as the bar: the (already offset) capsule owns
                        // the left RailLength, the disc follows after one action
                        // gap, and the pair shares one centre line.
                        Row(
                            modifier = Modifier.padding(bottom = BottomBarLift),
                            horizontalArrangement = Arrangement.spacedBy(RailActionGap)
                        ) {
                            Spacer(Modifier.width(RailLength))
                            tuneDisc()
                        }
                    }
                }
            }

            // The chart-tune menu: NexioUI's MorphDropdownMenu, straight from
            // the locally built library (settings.gradle.kts swaps the artifact
            // for the project fork, which carries this project's ballSize /
            // triggerIconTint / colors additions — a native ball needs no
            // scale-compensation layers). Its ball IS the trigger — collapsed
            // it is the glass ball on the disc's old slot; open, the same node
            // grows into the panel (upward here, since the slot sits at the
            // bottom), and each row drills into a second-level option list that
            // folds back on selection. Hosted by a full-screen box and pinned
            // onto the slot's rect: the node can neither lay out the panel nor
            // receive taps on it without that host.
            AnimatedVisibility(
                visibleState = tuneChromeVisible,
                modifier = Modifier.zIndex(chartTuneZIndex),
                // The old disc's entrance/exit, restored: a 250ms fade while
                // the whole layer grows from 0.6. The grow is what makes the
                // ball slide in from the bar's right cap as the capsule makes
                // room (recorded in the reference video); the fade alone read
                // as a plain blink. The scale lives on the node's own
                // graphicsLayer — not on this AnimatedVisibility — so the
                // pivot can be computed in node coordinates, with no dependence
                // on root-sized state that isn't measured on the first frame
                // (an earlier attempt pinned the pivot there and the ball flew
                // in from off its slot).
                enter = fadeIn(XenoMotion.FadeInSpec),
                exit = fadeOut(XenoMotion.FadeOutSpec),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { tuneHostOrigin = it.positionInRoot() }
                ) {
                    MorphDropdownMenu(
                        show = showChartTune,
                        onDismiss = { showChartTune = false },
                        fraction = chartTuneFraction,
                        // Sample the same page layer as the bar so the menu
                        // keeps SoftGlass' real blur and refraction instead of
                        // flattening into a solid tinted slab.
                        backdrop = barGlassBackdrop,
                        ballSize = if (isLandscape) RailThickness else BottomBarHeight,
                        expandUpward = !isLandscape,
                        // Landscape rail sits on one screen edge: anchor the
                        // ball/panel on that corner so the panel unfolds INTO
                        // the screen — rightward when the rail is on the left
                        // edge, leftward when it is mirrored to the right.
                        alignStart = isLandscape && !RailDock.dockedRight,
                        // The same teal the bar's own glass wears, so ball, bar and
                        // rail stay one material.
                        fill = CustomizeFill(barTint.copy(alpha = 0.58f)),
                        triggerIcon = Icons.Default.Tune,
                        // Same tint the bar's unselected tabs wear
                        // (XenoBottomBar applies the 0.78 alpha itself).
                        triggerIconTint = unselectedIconTint.copy(alpha = 0.78f),
                        triggerContentDescription = stringResource(R.string.chart_tune),
                        onExpand = { showChartTune = true },
                        modifier = Modifier
                            .graphicsLayer {
                                // Pin the ball's centre onto the slot's centre. The
                                // ball sits one shadow padding inside this node's
                                // trailing corner, so its centre tracks the node's
                                // size — which grows while the panel opens, sliding
                                // the box so the ball stays put and the panel
                                // unfolds out of it.
                                val pad = MorphDropdownShadowPadding.toPx()
                                val ball = (if (isLandscape) RailThickness else BottomBarHeight).toPx()
                                // Ball's centre in node coords: at the corner
                                // the rail docks to — leading (landscape, rail
                                // on the left edge, panel opens rightward),
                                // trailing (portrait, panel opens leftward),
                                // trailing again when the landscape rail is
                                // mirrored to the right edge.
                                val bx = when {
                                    isLandscape && !RailDock.dockedRight ->
                                        pad + ball / 2f
                                    else -> size.width - pad - ball / 2f
                                }
                                val by = if (!isLandscape) size.height - pad - ball / 2f
                                         else pad + ball / 2f
                                // The bloom scale, anchored where the old disc's
                                // row was anchored. Composition order in
                                // graphicsLayer puts translation OUTSIDE the scale,
                                // so scaling around a pivot [ballR - discOffset]
                                // pushes the drawn ball to
                                // slot - (1 - scale) * discOffset: at 0.6 it starts
                                // 54dp left of its slot — level with the capsule's
                                // right cap — and slides right into place as it
                                // grows, exactly the old disc's motion. Pivot Y on
                                // the ball's own row, so the slide is horizontal
                                // only. Landscape blooms in place (pivot on the
                                // ball), matching its rail's expand-in-column.
                                val discOffset = (RailLength + RailActionGap).toPx() / 2f
                                val pivotX = if (!isLandscape) bx - discOffset else bx
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = pivotX / size.width,
                                    pivotFractionY = by / size.height,
                                )
                                scaleX = discScale
                                scaleY = discScale
                                translationX = tuneAnchor.center.x - tuneHostOrigin.x - bx
                                translationY = tuneAnchor.center.y - tuneHostOrigin.y - by
                            }
                    ) {
                        // Three quick settings mirroring the chart display section
                        // on the settings page. Each row shows its current value as
                        // the summary and drills into a second-level option list;
                        // picking one applies it and folds the whole menu.
                        // Old menu's text colours: dark-teal titles, teal summaries
                        // and arrows (the link colour); selected options turn teal.
                        // Both themes wear the SAME menu text colours (the light
                        // palette): the library's dark defaults render white-gray
                        // text that doesn't read as the same menu as light mode.
                        val menuColors = DropdownColors(
                            contentColor = colors.menuTitle,
                            summaryColor = colors.menuSummary,
                            containerColor = Color.Transparent,
                            selectedContentColor = colors.menuSummary,
                            selectedSummaryColor = colors.menuSummary,
                            selectedContainerColor = Color.Transparent,
                            selectedIndicatorColor = colors.menuSummary,
                        )
                        val scaleAutoLabel = stringResource(R.string.chart_scale_auto)
                        val scaleFullLabel = stringResource(R.string.chart_scale_full_range)
                        val axisLabels = mapOf(
                            ChartAxisMetric.VOLTAGE to stringResource(R.string.voltage_label),
                            ChartAxisMetric.CURRENT to stringResource(R.string.current_label),
                            ChartAxisMetric.POWER to stringResource(R.string.power_label),
                            ChartAxisMetric.NONE to stringResource(R.string.chart_axis_none),
                        )
                        MorphDropdownMenuItem(
                            text = stringResource(R.string.chart_scale_mode),
                            summary = if (AppSettings.chartScaleMode == ChartScaleMode.AUTO)
                                scaleAutoLabel else scaleFullLabel,
                            colors = menuColors,
                            children = {
                                DropdownSubmenuRow(
                                    text = scaleAutoLabel,
                                    summary = null, icon = null, hasSubmenu = false,
                                    expanded = false, arrowStartDegrees = 0f,
                                    selected = AppSettings.chartScaleMode == ChartScaleMode.AUTO,
                                    colors = menuColors,
                                    onClick = {
                                        AppSettings.updateChartScaleMode(ChartScaleMode.AUTO)
                                    },
                                )
                                DropdownSubmenuRow(
                                    text = scaleFullLabel,
                                    summary = null, icon = null, hasSubmenu = false,
                                    expanded = false, arrowStartDegrees = 0f,
                                    selected = AppSettings.chartScaleMode == ChartScaleMode.FULL_RANGE,
                                    colors = menuColors,
                                    onClick = {
                                        AppSettings.updateChartScaleMode(ChartScaleMode.FULL_RANGE)
                                    },
                                )
                            },
                        )
                        if (isLandscape) {
                            val windowLabels = listOf(
                                stringResource(R.string.chart_landscape_window_8s),
                                stringResource(R.string.chart_landscape_window_12s),
                                stringResource(R.string.chart_landscape_window_16s),
                            )
                            MorphDropdownMenuItem(
                                text = stringResource(R.string.chart_landscape_window),
                                summary = windowLabels[AppSettings.chartLandscapeWindow.ordinal],
                                colors = menuColors,
                                children = {
                                    ChartLandscapeWindow.entries.forEachIndexed { index, window ->
                                        DropdownSubmenuRow(
                                            text = windowLabels[index],
                                            summary = null, icon = null, hasSubmenu = false,
                                            expanded = false, arrowStartDegrees = 0f,
                                            selected = AppSettings.chartLandscapeWindow == window,
                                            colors = menuColors,
                                            onClick = {
                                                AppSettings.updateChartLandscapeWindow(window)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                        MorphDropdownMenuItem(
                            text = stringResource(R.string.chart_axis_left),
                            summary = axisLabels[AppSettings.chartAxisLeft],
                            colors = menuColors,
                            children = {
                                axisLabels.forEach { (metric, label) ->
                                    DropdownSubmenuRow(
                                        text = label,
                                        summary = null, icon = null, hasSubmenu = false,
                                        expanded = false, arrowStartDegrees = 0f,
                                        selected = AppSettings.chartAxisLeft == metric,
                                        colors = menuColors,
                                        onClick = {
                                            // The two axes stay distinct: taking the
                                            // other side's metric swaps them instead
                                            // of duplicating it.
                                            if (metric != AppSettings.chartAxisLeft) {
                                                if (metric == AppSettings.chartAxisRight &&
                                                    metric != ChartAxisMetric.NONE
                                                ) {
                                                    AppSettings.updateChartAxes(
                                                        metric, AppSettings.chartAxisLeft
                                                    )
                                                } else {
                                                    AppSettings.updateChartAxes(
                                                        metric, AppSettings.chartAxisRight
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                            },
                        )
                        MorphDropdownMenuItem(
                            text = stringResource(R.string.chart_axis_right),
                            summary = axisLabels[AppSettings.chartAxisRight],
                            colors = menuColors,
                            children = {
                                axisLabels.forEach { (metric, label) ->
                                    DropdownSubmenuRow(
                                        text = label,
                                        summary = null, icon = null, hasSubmenu = false,
                                        expanded = false, arrowStartDegrees = 0f,
                                        selected = AppSettings.chartAxisRight == metric,
                                        colors = menuColors,
                                        onClick = {
                                            if (metric != AppSettings.chartAxisRight) {
                                                if (metric == AppSettings.chartAxisLeft &&
                                                    metric != ChartAxisMetric.NONE
                                                ) {
                                                    AppSettings.updateChartAxes(
                                                        AppSettings.chartAxisRight, metric
                                                    )
                                                } else {
                                                    AppSettings.updateChartAxes(
                                                        AppSettings.chartAxisLeft, metric
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
        } // MainLayerTransition ends; the official page stack stays outside it

        // About subpages. The official stack owns their slide, scrim, parallax,
        // predictive back gesture and interruption continuation.
        AboutSubpageNavigationHost(
            showChangelog = showChangelog,
            showDeveloperNote = showDeveloperNote,
            onCloseChangelog = { showChangelog.value = false },
            onCloseDeveloperNote = { showDeveloperNote.value = false },
            warmWhenAboutShown = pagerState.currentPage == bottomNavItems.lastIndex,
            mainTransition = mainTransition,
            appInsets = appInsets,
        )
        DialogGlassPrewarmHost(
            backdrop = dialogGlassBackdrop,
            backdropFallbackColor = if (!isLandscape) backgroundColor else Color.Unspecified,
        )
    }
    }
}

/**
 * 首次启动后悄悄跑一遍弹窗使用的玻璃效果链，促使 HWUI 提前建立
 * `blur + RuntimeShader` 管线，避免用户第一次打开弹窗时才编译而掉帧。
 *
 * 预热状态只在这个小组件里读取，切换时不会让 [XenoPowerApp] 及整个首页重组。
 * 节点只有 1dp、1% alpha；3 帧后卸载节点，已建立的 shader / 管线缓存由 HWUI
 * 保留。每个进程只执行一次。
 */
@Composable
private fun DialogGlassPrewarmHost(
    backdrop: GlassBackdrop,
    backdropFallbackColor: Color,
) {
    if (DialogGlassPrewarmSession.warmed) return

    val glassEffectsEnabled = NexioMaterial.glassEffectsEnabled()
    var warmDialogGlass by remember { mutableStateOf(false) }

    LaunchedEffect(glassEffectsEnabled) {
        if (!glassEffectsEnabled || DialogGlassPrewarmSession.warmed) {
            return@LaunchedEffect
        }

        // 先让首页内容和 backdrop 至少完成一帧，避免把预热成本压进首帧。
        withFrameNanos { }
        delay(DIALOG_GLASS_PREWARM_DELAY_MS)

        warmDialogGlass = true

        // 让节点完成组合、录制与 HWUI 绘制，再释放节点。
        repeat(DIALOG_GLASS_PREWARM_FRAMES) {
            withFrameNanos { }
        }

        DialogGlassPrewarmSession.warmed = true
        warmDialogGlass = false
    }

    if (warmDialogGlass) {
        OverlayDialogGlassPrewarm(
            backdrop = backdrop,
            fill = CustomizeFill(
                XenoTheme.colors.bar.copy(alpha = 0.58f)
            ),
            backdropFallbackColor = backdropFallbackColor,
            modifier = Modifier
                .size(1.dp)
                .graphicsLayer { alpha = DIALOG_GLASS_PREWARM_ALPHA },
        )
    }
}

/**
 * Mounts the About subpages (release notes and the developer's note) through
 * NexioNavStack. Its own composable so that flipping a visibility flag
 * invalidates this and nothing else — see the note where the states are
 * created.
 *
 * The changelog is also pre-composed while the About tab is on screen (a beat
 * after the tab change settles) even though it is closed. Laying its cards out
 * costs ~60ms on this device, and paying that on the tap would stall the first
 * frame of the opening animation. movableContentOf moves that pre-composed
 * subtree into the stack without rebuilding it; while parked it stays
 * off-screen and hidden from accessibility.
 */
@Composable
private fun AboutSubpageNavigationHost(
    showChangelog: State<Boolean>,
    showDeveloperNote: State<Boolean>,
    onCloseChangelog: () -> Unit,
    onCloseDeveloperNote: () -> Unit,
    warmWhenAboutShown: Boolean,
    mainTransition: NavTransitionState,
    appInsets: AppWindowInsets,
) {
    val activeRoute: AboutSubpageRoute? = when {
        showDeveloperNote.value -> DeveloperNoteRoute
        showChangelog.value -> ChangelogRoute
        else -> null
    }
    val visible = activeRoute != null
    val routes = remember(activeRoute) {
        if (activeRoute != null) listOf(activeRoute) else emptyList()
    }
    val direction = if (visible) NavStackDirection.Push else NavStackDirection.Pop
    val screenCornerRadii = rememberScreenCornerRadiiPx()

    var lastPoppedRoute by remember { mutableStateOf<AboutSubpageRoute?>(null) }
    var overlayActive by remember { mutableStateOf(false) }
    var warmed by remember { mutableStateOf(false) }

    // Activity recreation can restore the route while NexioNavStack starts
    // fully settled. Keep the shared main-layer state on the same endpoint so
    // closing the restored page still runs the matching parallax return.
    LaunchedEffect(Unit) {
        if (visible) mainTransition.snapTo(1f)
    }

    // Clear the parked copy in the same snapshot as the close request. The
    // official stack immediately recomposes its outgoing layer, so waiting for
    // LaunchedEffect below would call the same movable content twice for a
    // frame, failing Compose's single-parent invariant.
    val closeSubpage: () -> Unit = {
        lastPoppedRoute = activeRoute
        warmed = false
        when (activeRoute) {
            ChangelogRoute -> onCloseChangelog()
            DeveloperNoteRoute -> onCloseDeveloperNote()
            null -> Unit
        }
    }
    val latestInsets = rememberUpdatedState(appInsets)
    val latestClose = rememberUpdatedState(closeSubpage)
    val changelogContent = remember {
        movableContentOf {
            ChangelogScreen(
                appInsets = latestInsets.value,
                onBack = { latestClose.value() },
            )
        }
    }
    val developerNoteContent = remember {
        movableContentOf {
            DeveloperNoteScreen(
                appInsets = latestInsets.value,
                onBack = { latestClose.value() },
            )
        }
    }

    LaunchedEffect(warmWhenAboutShown, visible, overlayActive) {
        if (!warmWhenAboutShown || visible || overlayActive) {
            warmed = false
        } else {
            // Let the page transition finish before paying the pre-warm layout
            // cost, so it never lands in the visible motion.
            delay(XenoMotion.ChangelogWarmDelayMillis.toLong())
            warmed = true
        }
    }

    val stackContent: @Composable (String, AboutSubpageRoute) -> Unit = remember {
        { _, route ->
            when (route) {
                ChangelogRoute -> changelogContent()
                DeveloperNoteRoute -> developerNoteContent()
            }
        }
    }

    NexioNavStack(
        routes = routes,
        current = activeRoute,
        direction = direction,
        lastPopped = if (activeRoute == null) lastPoppedRoute else null,
        routeKey = { route ->
            when (route) {
                ChangelogRoute -> "changelog"
                DeveloperNoteRoute -> "developer-note"
            }
        },
        mainTransition = mainTransition,
        screenCornerRadii = screenCornerRadii,
        config = XenoMotion.ChangelogNavConfig,
        onOverlayActivityChanged = { overlayActive = it },
        onBack = closeSubpage,
        content = stackContent,
    )

    // Exactly one movable-content call is active at a time. Once the stack is
    // empty, the same pre-composed changelog parks just off the right edge.
    if (warmed && activeRoute == null && !overlayActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = size.width }
                .clearAndSetSemantics {}
        ) {
            changelogContent()
        }
    }
}

private sealed interface AboutSubpageRoute
private object ChangelogRoute : AboutSubpageRoute
private object DeveloperNoteRoute : AboutSubpageRoute

/**
 * One action circle hanging above the landscape rail (and the portrait
 * chart-tune disc). It is NexioUI's [NexioIconButton], so the disc wears the
 * exact same softglass material as the bottom bar and the tablet panel —
 * blur, refraction, directional light, the drag-stretch under the finger and
 * the follow-the-finger press highlight all come from the library instead of
 * a second, hand-rolled glass stack. Only the fill colour is ours: connect
 * wears the deeper teal, clear/record sit on the bar colour, and a disabled
 * action drops to the Material grey so it reads as inert rather than "dim
 * but still active".
 */
@Composable
private fun RailActionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    containerColor: Color,
    disabledContainerColor: Color,
    disabledTint: Color,
    backdrop: GlassBackdrop,
    // The rail's discs ride on the rail's own thickness; the floating
    // chart-tune disc keeps the same 60dp footprint beside the bar.
    discSize: Dp = RailThickness,
    onClick: () -> Unit
) {
    val fillColor = if (enabled) containerColor else disabledContainerColor
    NexioIconButton(
        onClick = onClick,
        backdrop = backdrop,
        icon = icon,
        contentDescription = contentDescription,
        buttonHeight = discSize,
        iconTint = if (enabled) tint else disabledTint,
        // Both paths are covered: with glass on, the shader fill paints the
        // tint; on the no-material tier the library falls back to
        // containerColor, so it must carry the same colour.
        containerColor = fillColor,
        fill = CustomizeFill(fillColor),
        enabled = enabled,
        performHapticFeedback = true,
        // Rail 圆盘不参与融球：关闭与侧栏玻璃/相邻圆盘的液态融合。
        melt = false,
    )
}

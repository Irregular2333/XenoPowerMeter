package com.irregular.xenopowermeter.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.haooz.nexioui.scaffold.Scaffold as NexioScaffold
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.irregular.xenopowermeter.AppSettings

/** The app's single theme entry point and its semantic palette. */

private val isDark: Boolean @Composable
    get() = when (AppSettings.colorMode) {
        AppSettings.ColorMode.SYSTEM -> isSystemInDarkTheme()
        AppSettings.ColorMode.LIGHT -> false
        AppSettings.ColorMode.DARK -> true
    }

// Light theme chart colors
private val LightVoltageColor = Color(0xFFFF6B6B)
private val LightCurrentColor = Color(0xFF00D4FF)
private val LightPowerColor = Color(0xFFFFCC00)
private val LightAvgPowerColor = Color(0xFFFB8C00)

// Dark theme chart colors (more muted/gray)
private val DarkVoltageColor = Color(0xFFD4837A)
private val DarkCurrentColor = Color(0xFF7AB4D4)
private val DarkPowerColor = Color(0xFFD4C07A)
private val DarkAvgPowerColor = Color(0xFFD49A7A)

// Light theme colors. Saturation is deliberately a step above "washed pastel":
// against the F5F5F5 background the earlier tints (E6F5F6 cards, D0EEF0 bars)
// nearly vanished, while the dark palette kept its contrast.
private val LightBarColor = Color(0xFFBDE5E9)
private val LightButtonTextColor = Color(0xFF1E6468)
private val LightConnectButtonColor = Color(0xFF7FCED4)
private val LightCardColor = Color(0xFFD7EEF1)
private val LightLabelColor = Color(0xFF111111)
private val LightDividerColor = Color(0xFF9CB5BA)
private val LightChartBg = Color(0xFF0D0D1A)
private val LightGridColor = Color(0xFF2A2A3E)
private val LightAxisLabelColor = Color(0xFFBBBBBB)
private val LightLinkColor = Color(0xFF009FAA)
private val LightSettingsButtonColor = Color(0xFF2A8A90)
private val LightSettingsButtonTextColor = Color(0xFF010F10)

// Dark theme colors
private val DarkBarColor = Color(0xFF1A3A3C)
private val DarkButtonTextColor = Color(0xFF7CC5C9)
private val DarkConnectButtonColor = Color(0xFF2A5A5C)
private val DarkCardColor = Color(0xFF1A2E30)
private val DarkLabelColor = Color(0xFFAAAAAA)
private val DarkDividerColor = Color(0xFF4D4D4D)
private val DarkChartBg = Color(0xFF1E1E1E)
private val DarkGridColor = Color(0xFF3A3A4A)
private val DarkAxisLabelColor = Color(0xFF888888)
private val DarkLinkColor = Color(0xFF4DD0E1)
private val DarkSettingsButtonColor = Color(0xFF2A6A6E)
private val DarkSettingsButtonTextColor = Color(0xFFE0F5F7)

// Shared action/dialog colors. These remain the app's current visual values;
// the helpers below only give call sites stable, theme-owned names.
private val DestructiveActionColor = Color(0xFFE53935)
private val OnDestructiveActionColor = Color.White
private val DialogTitleLightColor = Color(0xFF00566B)
private val DialogCancelLightGlassColor = Color.Black
private val DialogCancelDarkGlassColor = Color.White

private val MenuTitleLightColor = Color(0xFF262626)
private val MenuTitleDarkColor = Color(0xFFBFBFBF)
private val MenuSummaryLightColor = Color(0xFF008799)
private val MenuSummaryDarkColor = Color(0xFF00C7D5)
private val CardGlassTintLightColor = Color(0xFFD2F4F8)
private val CardGlassTintDarkColor = Color(0xFF233D40)

// Navigation glass colors, shared by XenoBottomBar and XenoRail.
private val LightNavigationGlassFillColor = Color.White
private val DarkNavigationGlassFillColor = Color(0xFF242424)
private val LightNavigationSolidSurfaceColor = Color(0xFFFAFAFA)
private val DarkNavigationSolidSurfaceColor = Color(0xFF242424)
private val LightNavigationSelectorColor = Color.Black
private val DarkNavigationSelectorColor = Color.White
private val LightNavigationActionIconColor = Color.Black
private val DarkNavigationActionIconColor = Color.White

// Pure drawing/mask colours. They are stable across themes and intentionally
// kept explicit so alpha maths at call sites stays readable.
private val GlassDisabledBlendColor = Color.Black
private val GlassPressHighlightColor = Color.Black
private val ScrollFadeMaskColor = Color.White
private val AboutOverlayTextColor = Color.White
private val AboutOverlayShadowColor = Color.Black
private val PageScrimColor = Color.Black

/**
 * All app-owned semantic colors. In keeping with the "keep the original
 * palette" requirement these values are moved verbatim from the former
 * color helpers; no visual color is changed by the theme migration.
 */
@Immutable
data class XenoPalette(
    val isDark: Boolean,
    val dialogTitle: Color,
    val cancelButtonGlass: Color,
    val destructiveAction: Color,
    val onDestructiveAction: Color,
    val voltage: Color,
    val current: Color,
    val power: Color,
    val avgPower: Color,
    val bar: Color,
    val buttonText: Color,
    val menuTitle: Color,
    val menuSummary: Color,
    val connectButton: Color,
    val card: Color,
    val cardGlassTint: Color,
    val label: Color,
    val divider: Color,
    val chartBackground: Color,
    val grid: Color,
    val axisLabel: Color,
    val accent: Color,
    val settingsButton: Color,
    val settingsButtonText: Color,
) {
    val recordingAccent: Color get() = destructiveAction
    val recordingContent: Color get() = onDestructiveAction

    val navigationGlassFill: Color
        get() = if (isDark) DarkNavigationGlassFillColor else LightNavigationGlassFillColor

    val navigationSelector: Color
        get() = if (isDark) {
            DarkNavigationSelectorColor.copy(alpha = 0.10f)
        } else {
            LightNavigationSelectorColor.copy(alpha = 0.06f)
        }

    val navigationActionIcon: Color
        get() = if (isDark) {
            DarkNavigationActionIconColor.copy(alpha = 0.85f)
        } else {
            LightNavigationActionIconColor.copy(alpha = 0.85f)
        }

    val navigationSolidSurface: Color
        get() = if (isDark) {
            DarkNavigationSolidSurfaceColor.copy(alpha = NexioMaterial.solidSurfaceAlpha(0.6f))
        } else {
            LightNavigationSolidSurfaceColor.copy(alpha = NexioMaterial.solidSurfaceAlpha(0.5f))
        }

    val glassDisabledBlend: Color get() = GlassDisabledBlendColor
    val glassPressHighlight: Color get() = GlassPressHighlightColor
    val scrollFadeMask: Color get() = ScrollFadeMaskColor
    val aboutOverlayText: Color get() = AboutOverlayTextColor
    val aboutOverlayShadow: Color get() = AboutOverlayShadowColor
    val pageScrim: Color get() = PageScrimColor
}

private val LightXenoPalette = XenoPalette(
    isDark = false,
    dialogTitle = DialogTitleLightColor,
    cancelButtonGlass = DialogCancelLightGlassColor,
    destructiveAction = DestructiveActionColor,
    onDestructiveAction = OnDestructiveActionColor,
    voltage = LightVoltageColor,
    current = LightCurrentColor,
    power = LightPowerColor,
    avgPower = LightAvgPowerColor,
    bar = LightBarColor,
    buttonText = LightButtonTextColor,
    menuTitle = MenuTitleLightColor,
    menuSummary = MenuSummaryLightColor,
    connectButton = LightConnectButtonColor,
    card = LightCardColor,
    cardGlassTint = CardGlassTintLightColor,
    label = LightLabelColor,
    divider = LightDividerColor,
    chartBackground = LightChartBg,
    grid = LightGridColor,
    axisLabel = LightAxisLabelColor,
    accent = LightLinkColor,
    settingsButton = LightSettingsButtonColor,
    settingsButtonText = LightSettingsButtonTextColor,
)

private val DarkXenoPalette = XenoPalette(
    isDark = true,
    dialogTitle = MenuSummaryDarkColor,
    cancelButtonGlass = DialogCancelDarkGlassColor,
    destructiveAction = DestructiveActionColor,
    onDestructiveAction = OnDestructiveActionColor,
    voltage = DarkVoltageColor,
    current = DarkCurrentColor,
    power = DarkPowerColor,
    avgPower = DarkAvgPowerColor,
    bar = DarkBarColor,
    buttonText = DarkButtonTextColor,
    menuTitle = MenuTitleDarkColor,
    menuSummary = MenuSummaryDarkColor,
    connectButton = DarkConnectButtonColor,
    card = DarkCardColor,
    cardGlassTint = CardGlassTintDarkColor,
    label = DarkLabelColor,
    divider = DarkDividerColor,
    chartBackground = DarkChartBg,
    grid = DarkGridColor,
    axisLabel = DarkAxisLabelColor,
    accent = DarkLinkColor,
    settingsButton = DarkSettingsButtonColor,
    settingsButtonText = DarkSettingsButtonTextColor,
)

private val LocalXenoPalette = staticCompositionLocalOf { LightXenoPalette }

/** Theme-owned semantic colors for app-specific surfaces and chart series. */
object XenoTheme {
    val colors: XenoPalette
        @Composable get() = LocalXenoPalette.current
}

@Composable
fun XenoPowerMeterTheme(
    content: @Composable () -> Unit
) {
    val darkTheme = isDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val background = if (darkTheme) Color(0xFF000000) else Color(0xFFF5F5F5)
            window.decorView.setBackgroundColor(background.toArgb())
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    content()
}

/**
 * Vertical insets returned by the root NexioScaffold. Pages use these values
 * for safe content placement while keeping their backgrounds and blur bands
 * edge-to-edge.
 */
@Immutable
data class AppWindowInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
)

/**
 * The app-wide glass sampling layer, provided by [AppNexioScaffold]: a
 * full-size layer that records the page background plus all content. NexioUI
 * dropdowns/dialogs (renderInRootScaffold) render into the root Scaffold's
 * popup slot — a SIBLING of this box — so the glass panels can sample the
 * page without ever sampling themselves.
 */
val LocalNexioGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/**
 * NexioUI 版应用主题。基于 NexioUI 官方深/浅色板做 `.copy`，只覆盖携带本应用
 * 视觉身份的字段（青绿主色、纯黑/浅灰背景、卡片青色调），其余灰阶、禁用态、
 * 滑块配色沿用库内调校好的默认值——这样 NexioUI 组件开箱即用且不脏。
 *
 * 组件默认色从色板读取的对应关系：
 * - Card 容器色        = 显式传入 XenoPalette.card（surfaceContainer 保持库默认——
 *                        它同时是下拉弹层面板的底色，若映射成卡片青色，弹层会跟着变青）
 * - 下拉行标题色      = onSurfaceContainer（→ XenoPalette.label，与普通行一致的黑；
 *                        NexioSchedule 官方桥也映射成 onSurface。映射成 teal 会让弹层
 *                        里每一行选项都带主色，菜单读起来整列都是强调色）
 * - 设置行标题色      = onBackground（→ XenoPalette.label）
 * - 设置行摘要色      = onSurfaceVariantSummary（库默认灰阶）
 * - 分隔线            = dividerLine（→ XenoPalette.divider）
 */
private fun appNexioColorScheme(colors: XenoPalette) = if (colors.isDark) {
    NexioDarkColorScheme.copy(
        primary = colors.accent,
        background = Color(0xFF000000),
        onBackground = Color(0xFFEDEDED),
        surface = Color(0xFF1E1E1E),
        surfaceVariant = colors.card,
        onSurfaceContainer = colors.label,
        dividerLine = colors.divider,
        outline = colors.divider,
        secondary = colors.bar,
        secondaryContainer = colors.bar,
        onSecondaryContainer = colors.buttonText,
        error = colors.destructiveAction,
    )
} else {
    NexioLightColorScheme.copy(
        primary = colors.accent,
        background = Color(0xFFF5F5F5),
        onBackground = colors.label,
        surface = Color.White,
        surfaceVariant = colors.card,
        onSurfaceContainer = colors.label,
        dividerLine = colors.divider,
        outline = colors.divider,
        secondary = colors.bar,
        secondaryContainer = colors.bar,
        onSecondaryContainer = colors.buttonText,
        error = colors.destructiveAction,
    )
}

/**
 * NexioUI 主题入口：色板走 [appNexioColorScheme]。
 *
 * 越界滚动沿用 NexioTheme 注入的 [com.haooz.nexioui.overscroll.NexioOverscrollFactory]
 * ——同为 translation-only 平移方案（placeWithLayer + translation），不重录
 * RenderNode，玻璃 backdrop 快照安全。
 */
@Composable
fun AppNexioTheme(content: @Composable () -> Unit) {
    val dark = isDark
    val colors = if (dark) DarkXenoPalette else LightXenoPalette
    // Softglass 的绘制期环境镜像（NexioSchedule 同款）：玻璃高光/阴影的明暗强度、
    // lens 的 dp→px 换算都在 draw 阶段读这里。不注入的话 isDark 恒为 false，
    // 深色模式下玻璃的方向光会按浅色口径画。
    val density = LocalDensity.current.density
    SideEffect { GlassEnvironment.update(isDark = dark, density = density) }
    NexioTheme(isDark = dark, colorScheme = appNexioColorScheme(colors)) {
        CompositionLocalProvider(LocalXenoPalette provides colors) {
            content()
        }
    }
}

/**
 * 裸弹层宿主：NexioUI 的下拉菜单 / 对话框（renderInRootScaffold = true）渲染进
 * 根 Scaffold 的弹层槽，所以整棵应用树必须坐在一个 NexioScaffold 里。
 *
 * 内容包进一层带 [layerBackdrop] 采样的 Box，并把采样层通过
 * [LocalNexioGlassBackdrop] 发给所有弹层：玻璃面板据此模糊页面内容。采样层
 * 先画主题背景色再录内容——玻璃不采样的话面板会是碎的；弹层槽是这层 Box 的
 * sibling，面板永远不会采到自己。
 */
@Composable
fun AppNexioScaffold(content: @Composable (PaddingValues) -> Unit) {
    val glassBackdrop = rememberLayerBackdrop()
    val layoutDirection = LocalLayoutDirection.current
    CompositionLocalProvider(
        LocalNexioGlassBackdrop provides glassBackdrop,
    ) {
        NexioScaffold(
            containerColor = NexioTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars
                .union(WindowInsets.displayCutout),
        ) { padding ->
            val start = padding.calculateStartPadding(layoutDirection)
            val end = padding.calculateEndPadding(layoutDirection)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(glassBackdrop, alwaysRecord = true)
                    .background(NexioTheme.colorScheme.background)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = start, end = end)
                ) {
                    content(padding)
                }
            }
        }
    }
}

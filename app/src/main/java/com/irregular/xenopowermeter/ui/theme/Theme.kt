package com.irregular.xenopowermeter.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.haooz.nexioui.scaffold.Scaffold as NexioScaffold
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.irregular.xenopowermeter.AppSettings

/**
 * The app's theming in one place: the custom palette ([AppColors]), the
 * Material3 theme entry ([XenoPowerMeterTheme]) and the NexioUI bridge theme
 * with its glass sampling scaffold ([AppNexioTheme] / [AppNexioScaffold]).
 */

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

object AppColors {
    /** True when the app is currently rendering its dark palette. */
    @Composable
    fun isDarkTheme(): Boolean = isDark

    @Composable
    fun voltageColor() = if (isDark) DarkVoltageColor else LightVoltageColor

    @Composable
    fun currentColor() = if (isDark) DarkCurrentColor else LightCurrentColor

    @Composable
    fun powerColor() = if (isDark) DarkPowerColor else LightPowerColor

    @Composable
    fun avgPowerColor() = if (isDark) DarkAvgPowerColor else LightAvgPowerColor

    @Composable
    fun barColor() = if (isDark) DarkBarColor else LightBarColor

    @Composable
    fun buttonTextColor() = if (isDark) DarkButtonTextColor else LightButtonTextColor

    /**
     * 快捷菜单标题：深色档 75% 亮度白 #BFBFBF（纯白 #FFFFFF 在深色面板上刺眼，
     * 用户要求压暗）；浅色档 85% 黑 #262626（用户逐档试定）。
     * 摘要/箭头两侧见 [menuSummaryColor]。
     */
    @Composable
    fun menuTitleColor() = if (isDark) Color(0xFFBFBFBF) else Color(0xFF262626)

    /**
     * 快捷菜单摘要/箭头/选中色：保持蓝青色相（≈184°）不变，按底色分档求显眼——
     * 浅色面板 #008799（同色相加深，对白底对比度 3.2→4.3）；
     * 深色面板 #00C7D5（同色相提亮，对深底更跳）。
     */
    @Composable
    fun menuSummaryColor() = if (isDark) Color(0xFF00C7D5) else Color(0xFF008799)

    @Composable
    fun connectButtonColor() = if (isDark) DarkConnectButtonColor else LightConnectButtonColor

    @Composable
    fun cardColor() = if (isDark) DarkCardColor else LightCardColor

    /**
     * 读数卡的玻璃填充色。软玻璃的填充按固定比例与页面底色复合且不理会传入
     * alpha，真机实测复合占比 ≈ 0.75（tint 每 +1，面色 +0.75）。按该口径精确
     * 校准：浅色 = 目标 + (目标 − 未补偿实测)/0.75，深色 = 目标/0.75，玻璃面
     * 成色与纯 [cardColor] 卡一致。cardColor 若改动需按同口径重校。
     */
    @Composable
    fun cardGlassTint() = if (isDark) Color(0xFF233D40) else Color(0xFFD2F4F8)

    @Composable
    fun labelColor() = if (isDark) DarkLabelColor else LightLabelColor

    @Composable
    fun dividerColor() = if (isDark) DarkDividerColor else LightDividerColor

    @Composable
    fun chartBg() = if (isDark) DarkChartBg else LightChartBg

    @Composable
    fun gridColor() = if (isDark) DarkGridColor else LightGridColor

    @Composable
    fun axisLabelColor() = if (isDark) DarkAxisLabelColor else LightAxisLabelColor

    @Composable
    fun linkColor() = if (isDark) DarkLinkColor else LightLinkColor

    @Composable
    fun settingsButtonColor() = if (isDark) DarkSettingsButtonColor else LightSettingsButtonColor

    @Composable
    fun settingsButtonTextColor() = if (isDark) DarkSettingsButtonTextColor else LightSettingsButtonTextColor
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF009FAA),
    secondary = Color(0xFF90CAF9),
    tertiary = Color(0xFF80CBC4),
    background = Color(0xFF000000),
    surface = Color(0xFF1E1E1E),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF009FAA),
    secondary = Color(0xFF1565C0),
    tertiary = Color(0xFF00897B),
    background = Color(0xFFF5F5F5),
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = Color(0xFF212121),
    onSurface = Color(0xFF212121)
)

@Composable
fun XenoPowerMeterTheme(
    content: @Composable () -> Unit
) {
    val darkTheme = when (AppSettings.colorMode) {
        AppSettings.ColorMode.SYSTEM -> isSystemInDarkTheme()
        AppSettings.ColorMode.LIGHT -> false
        AppSettings.ColorMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.decorView.setBackgroundColor(colorScheme.background.toArgb())
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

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
 * - Card 容器色        = 显式传入 AppColors.cardColor（surfaceContainer 保持库默认——
 *                        它同时是下拉弹层面板的底色，若映射成卡片青色，弹层会跟着变青）
 * - 下拉行标题色      = onSurfaceContainer（→ AppColors.labelColor，与普通行一致的黑；
 *                        NexioSchedule 官方桥也映射成 onSurface。映射成 teal 会让弹层
 *                        里每一行选项都带主色，菜单读起来整列都是强调色）
 * - 设置行标题色      = onBackground（→ AppColors.labelColor）
 * - 设置行摘要色      = onSurfaceVariantSummary（库默认灰阶）
 * - 分隔线            = dividerLine（→ AppColors.dividerColor）
 */
@Composable
fun appNexioColorScheme() = if (AppColors.isDarkTheme()) {
    NexioDarkColorScheme.copy(
        primary = AppColors.linkColor(),
        background = Color(0xFF000000),
        onBackground = Color(0xFFEDEDED),
        surface = Color(0xFF1E1E1E),
        onSurfaceContainer = AppColors.labelColor(),
        dividerLine = AppColors.dividerColor(),
        outline = AppColors.dividerColor(),
        secondary = AppColors.barColor(),
        secondaryContainer = AppColors.barColor(),
        onSecondaryContainer = AppColors.buttonTextColor(),
    )
} else {
    NexioLightColorScheme.copy(
        primary = AppColors.linkColor(),
        background = Color(0xFFF5F5F5),
        onBackground = AppColors.labelColor(),
        surface = Color.White,
        onSurfaceContainer = AppColors.labelColor(),
        dividerLine = AppColors.dividerColor(),
        outline = AppColors.dividerColor(),
        secondary = AppColors.barColor(),
        secondaryContainer = AppColors.barColor(),
        onSecondaryContainer = AppColors.buttonTextColor(),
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
    val dark = AppColors.isDarkTheme()
    // Softglass 的绘制期环境镜像（NexioSchedule 同款）：玻璃高光/阴影的明暗强度、
    // lens 的 dp→px 换算都在 draw 阶段读这里。不注入的话 isDark 恒为 false，
    // 深色模式下玻璃的方向光会按浅色口径画。
    val density = LocalDensity.current.density
    SideEffect { GlassEnvironment.update(isDark = dark, density = density) }
    NexioTheme(isDark = dark, colorScheme = appNexioColorScheme()) {
        content()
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
fun AppNexioScaffold(content: @Composable () -> Unit) {
    val glassBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalNexioGlassBackdrop provides glassBackdrop) {
        NexioScaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(glassBackdrop)
                    .background(NexioTheme.colorScheme.background)
            ) {
                content()
            }
        }
    }
}

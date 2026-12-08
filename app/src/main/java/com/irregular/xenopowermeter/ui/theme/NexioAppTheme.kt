package com.irregular.xenopowermeter.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import com.haooz.nexioui.scaffold.Scaffold as NexioScaffold
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop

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

package com.haooz.nexioui.overlaydialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.theme.NexioTheme

/** [OverlayDialog] 的默认尺寸与配色。 */
object DialogDefaults {

    /** 内容最大宽度，避免平板上被拉满。 */
    val MaxWidth = 420.dp

    /** 弹窗外部留白。 */
    val outsideMargin = DpSize(12.dp, 12.dp)

    /** 弹窗内部留白。 */
    val insideMargin = DpSize(24.dp, 24.dp)

    /** 弹窗圆角。库默认 42dp 偏大，本项目按 M3 弹窗口径调整为 28dp（本地库改动）。 */
    val CornerRadius = 28.dp

    /** 标题颜色。 */
    @Composable
    fun titleColor(): Color = NexioTheme.colorScheme.onBackground

    /** 摘要颜色。 */
    @Composable
    fun summaryColor(): Color = NexioTheme.colorScheme.onSurfaceSecondary

    /** 弹窗底色。 */
    @Composable
    fun backgroundColor(): Color = NexioTheme.colorScheme.background

    /** 蒙层颜色，浅色与深色模式统一使用 50% 黑色。 */
    @Composable
    fun windowDimmingColor(): Color = Color.Black.copy(alpha = 0.5f)

    /** 宽屏（约 expanded 断点）时居中显示并改用缩放动画。 */
    @Composable
    internal fun isLargeScreen(): Boolean {
        val windowInfo = LocalWindowInfo.current
        val density = LocalDensity.current
        val windowWidth = with(density) { windowInfo.containerSize.width.toDp() }
        val windowHeight = with(density) { windowInfo.containerSize.height.toDp() }
        return windowHeight >= 480.dp && windowWidth >= 840.dp
    }
}

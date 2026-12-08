package com.irregular.xenopowermeter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.irregular.xenopowermeter.AppSettings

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

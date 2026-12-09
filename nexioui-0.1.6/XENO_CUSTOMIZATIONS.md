# XenoPowerMeter 本地适配说明

本目录已对照工作区 `NexioUI-0.16` 中的 NexioUI **0.1.6** 源码完成同步，依赖 SoftGlass **0.1.6**。XenoPowerMeter Android 通过 Gradle `includeBuild` 消费这里的源码；升级到后续版本时，需要重新核对以下本地适配。

## 构建接入

- NexioUI 的 AGP 与 App 统一为 **9.5.1**，避免复合构建混用 AGP 版本。
- 保留 Android 和 JVM 目标，设置 `nexioui.ios=false`；本机 SDK 位置由忽略提交的 `local.properties` 提供。
- App 的依赖坐标、复合构建目录和关于页版本显示均为 **0.1.6**；App 自身版本为 **3.0.0**。

## 必须保留的应用行为

- 菜单：`ballSize`、`triggerIconTint`、`panelWidth` 和行颜色参数；公开 `DropdownSubmenuRow`。一级和二级面板使用同一宽度，Morph 二级叶子选中后返回一级，表头读取最新状态，二级面板越出一级边界时仍可命中。
- 弹窗：自定义 `fill`，可选页面底色 `backdropFallbackColor` 及对应 Local。每次最终 shader 取样后补齐透明样本，颜色与 alpha 分开传递，避免 Android/Skiko 重复预乘。
- 弹窗外观和退场：28dp 圆角、浅深色统一 50% 黑色遮罩、原有弹簧退场，以及面板离屏后摘除全屏点击拦截节点。保留 0.1.5 上游的标题字重。
- 页面边缘：`ProgressiveBlurTopEdge` / `ProgressiveBlurBottomEdge` 与 shader 的方向参数，供设置页、关于页和更新日志页使用。
- 实时玻璃：App 和库内实时 shader 调用统一使用 SoftGlass 0.1.6 的 `applySoftGlassLive`，显式传入面板尺寸及效果 `padding`，区分面板矩形和外扩采样层。

0.1.5 新增的底部弹层、菜单重组与滑选优化、输入框修复、开关轨道和顶栏调整仍采用上游实现。

0.1.6 的全屏弹层下拉关闭、上翻二级菜单局部坐标定位、收起态菜单命中区域修复均已同步。`IconButton` 的两个重载也完整提供 `contentAlpha` 和 `pressFrozen`；`InteractiveHighlight` 的按压进度读取外部覆盖值，冻结时归零按压进度、位移与高光，解冻后继续读取当前状态。图标按钮继续使用本项目的 `applySoftGlassLive` 采样适配。

## 验证入口

在 Android 工程目录执行：

```powershell
.\gradlew.bat :NexioUI-0.1.6:nexioui:jvmTest :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --console=plain
```

JVM 套件包含上游菜单命中测试、原有的三项弹窗采样回归（两个测试文件），以及按压进度覆盖、冻结与恢复的交互回归。透明缺口场景按 SoftGlass 0.1.6 的 16dp 对话框模糊半径扩大了面板；有效中心距离、远距离取样前提与原像素误差阈值保持不变。JVM 合成缺口测试不能代替 Android/HWUI 真机验证。

本轮升级前的上游源码与 App 文件快照保存在工作区的 `.local-research/nexioui-015-20261207`，旧版 `NexioUI-0.1.4` 未被覆盖。

<h1 align="center"><img src="./screenshots/round_app_icon.png" width="100"><br>XenoPowerMeter<br><span style="display: inline-block; margin-top: 11px;"><sub><sup>一个用于采集Power-Pico数据的App</sup></sub></span></h1>

<div align="center">
<img src="https://img.shields.io/badge/Version-2.0.0-blue">
<img src="https://img.shields.io/badge/License-Apache2.0-yellow">
<img src="https://img.shields.io/badge/Kotlin-purple?logo=Kotlin">
<img src="https://img.shields.io/badge/OS-Android-green">
</div>

<p align="center" style="margin-top: 24px;"><strong>本项目基于<a href="https://github.com/No-Chicken/Power-Pico">Power-Pico</a>以及<a href="https://github.com/No-Chicken/Power-Pico/blob/main/PC_Client/PowerPico_Client_Setup_v0.0.8.exe">PowerPico_Client</a>进行开发，仅适配Power-Pico USB功率表，实现了若干基本功能</strong></p>

----

## 支持功能
- 采集并记录电流、电压、功率等数据，绘制折线图
- 导出已采集的数据，支持二次开发、与PC版客户端互通
- 读取设备的量程参数
- 适配小米Hyper OS超级岛、Google Live Updates
- 支持多语言，已适配中日英三语

## 应用界面预览

| <div align="center">平板-主页</div> | <div align="center">手机-主页</div> | <div align="center">手机-深色模式-主页</div> |
|----------|----------|----------|
| <img src="./screenshots/Monitor.jpg" height="500"> | <img src="./screenshots/Monitor_Phone.jpg" height="500"> | <img src="./screenshots/Monitor_Phone_Dark.jpg" height="500"> |
| <div align="center">平板-设置</div> | <div align="center">手机-设置</div> | <div align="center">手机-深色模式-设置</div> |
| <img src="./screenshots/Settings.jpg" height="500"> | <img src="./screenshots/Settings_Phone.jpg" height="500"> | <img src="./screenshots/Settings_Phone_Dark.jpg" height="500"> |
| <div align="center">平板-关于</div> | <div align="center">手机-关于</div> | <div align="center">手机-深色模式-关于</div> |
| <img src="./screenshots/About.jpg" height="500"> | <img src="./screenshots/About_Phone.jpg" height="500"> | <img src="./screenshots/About_Phone_Dark.jpg" height="500"> |

## 超级岛适配预览

| <div align="center">桌面</div> | <div align="center">桌面展开大卡片</div> |
|----------|----------|
| <img src="./screenshots/HyperIsland_Desktop.jpg" height="500"> | <img src="./screenshots/HyperIsland_Desktop_Expand.jpg" height="500"> |
| <div align="center"><strong>通知中心卡片</strong></div> | <div align="center"><strong>锁屏卡片</strong></div> |
| <img src="./screenshots/HyperIsland_Notification_Center.jpg" height="500"> | <img src="./screenshots/HyperIsland_Lockscreen.jpg" height="500"> |

## Live Updates适配预览

| <div align="center">折叠态</div> | <div align="center">展开态</div> | <div align="center">通知中心</div> | <div align="center">锁屏</div> |
|----------|----------|----------|----------|
| <img src="./screenshots/LiveUpdates_Phone_Small.jpg" height="500"> | <img src="./screenshots/LiveUpdates_Phone_Big.jpg" height="500"> | <img src="./screenshots/LiveUpdates_Phone_Down.jpg" height="500"> | <img src="./screenshots/LiveUpdates_Phone_LockScreen.jpg" height="500"> |

## 项目结构

```
app/src/
├── main/java/com/irregular/xenopowermeter/
│   ├── MainActivity.kt                       // 应用入口
│   ├── AppSettings.kt                        // 应用设置
│   ├── ui/
│   │   ├── BottomInset.kt                    // 底栏/侧边导轨尺寸常量
│   │   ├── LiquidBar.kt                      // 液态底栏组件
│   │   ├── GlassRim.kt                       // 玻璃边缘高光/描边样式
│   │   ├── ProgressiveBlur.kt                // 渐进模糊
│   │   ├── BouncyOverscroll.kt               // 弹性回弹效果
│   │   ├── TabletLayout.kt                   // 平板设备判断与横竖屏布局切换
│   │   ├── main/
│   │   │   ├── MainScreen.kt                 // 主界面(波形图表/测量数据/网格渲染)
│   │   │   ├── ChartAxis.kt                  // 图表坐标轴(刻度计算与轴标签绘制)
│   │   │   └── ChartTunePopup.kt             // 首页图表快捷设置(级联玻璃弹层)
│   │   ├── settings/
│   │   │   ├── SettingsScreen.kt             // 设置页(采样/校准/显示项配置)
│   │   │   ├── SettingsDropdownPreference.kt // miuix组件库
│   │   │   └── SettingsMiuixTheme.kt         // 桥接配色方案
│   │   ├── about/
│   │   │   ├── AboutScreen.kt                // 关于页
│   │   │   └── ChangelogScreen.kt            // 更新日志
│   │   ├── navigation/
│   │   │   └── Navigation.kt                 // 底栏页面定义
│   │   └── theme/
│   │       ├── Theme.kt                      // Material3主题配置
│   │       └── Color.kt                      // 自定义颜色定义
│   ├── viewmodel/
│   │   ├── WaveformViewModel.kt              // 核心:数据采集/波形图表/状态管理
│   │   ├── PowerStatistics.kt                // 功率统计
│   │   ├── WaveformPoint.kt                  // 波形数据点模型
│   │   ├── WaveformTimeline.kt               // 波形时间轴
│   │   ├── WaveformDownsampler.kt            // 波形降采样
│   │   └── WaveformStartupGate.kt            // 波形显示启动门控
│   ├── data/
│   │   ├── model/
│   │   │   ├── UsbAdcPacket.kt               // USB数据包模型
│   │   │   ├── Commands.kt                   // MCU通信协议指令
│   │   │   └── Calibration.kt                // 校准参数模型
│   │   ├── usb/
│   │   │   ├── UsbCdcManager.kt              // USB CDC虚拟串口管理
│   │   │   ├── FrameDemuxer.kt               // 字节流分帧器(ADC包/响应帧)
│   │   │   ├── Crc16.kt                      // CRC16-CCITT校验
│   │   │   └── ProtocolParser.kt             // 协议解析器(采样换算/数据流分发)
│   │   └── converter/
│   │       └── DataConverter.kt              // 数据格式化(电压/电流/功率显示)
│   ├── recording/
│   │   └── Recorder.kt                       // 录制管理(流式落盘+.bin/.csv导出)
│   └── notification/
│       ├── IslandHelper.kt                   // 通知通道管理、小米HyperOS超级岛适配
│       ├── LiveNotificationRouter.kt         // Live Updates通知路由
│       └── ConnectionForegroundService.kt    // 连接期保活前台服务
└── test/java/com/irregular/xenopowermeter/   // 单元测试
    ├── data/
    │   ├── usb/                              // Crc16/FrameDemuxer/ProtocolParser/
    │   │                                     // UsbAdcPacket测试
    │   ├── model/                            // Calibration测试
    │   └── converter/                        // DataConverter测试
    ├── recording/                            // Recorder测试
    ├── ui/main/                              // ChartAxis测试
    └── viewmodel/                            // PowerStatistics/WaveformDownsampler/
                                              // WaveformStartupGate/WaveformTimeline测试                
```

## 特别感谢：
- [《异度神剑X 终极版 NS2版》](https://www.nintendo.com/zh-hans-hk/games/switch2/bas6a/index.html)
- [Github - miuix Compose](https://github.com/compose-miuix-ui/miuix)
- [Github - Glasmio Compose](https://github.com/NEORUAA/Glasmio)
- [Github - Power-Pico](https://github.com/No-Chicken/Power-Pico)
- [Github - NexioSchedule](https://github.com/HaoZai000/NexioSchedule)
- [Github - Android Liquid Glass](https://github.com/Kyant0/AndroidLiquidGlass)
- 以及陪伴我大学生活的JPRG们
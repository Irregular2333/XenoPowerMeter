pluginManagement {
    repositories {
        // 阿里云镜像（国内直连快），失败自动落到官方源
        maven("https://maven.aliyun.com/repository/google") {
            content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") }
        }
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google") {
            content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") }
        }
        maven("https://maven.aliyun.com/repository/public")
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "XenoPowerMeter"
include(":app")

// NexioUI 0.1.17 官方源码复合构建：0.1.6 时代的项目定制（菜单参数、二级菜单交互、
// 弹窗补色、圆角、遮罩、离屏摘拦截、边缘糊带）已重新落库，详见库内 CHANGELOG 与
// 本文件注释；iOS/wasm 目标已在库 gradle.properties 关闭。
// 按 group:name 显式替换 JitPack 构件，SoftGlass 由新库传递引入（JitPack 坐标）。
includeBuild("nexioui-0.1.17") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.NexioUI:nexioui")).using(project(":nexioui"))
    }
}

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

// NexioUI 0.1.5 使用仓库内自带的定制源码复合构建（保留菜单参数、二级菜单
// 交互，以及弹窗补色、圆角和遮罩定制，详见 nexioui-0.1.5/XENO_CUSTOMIZATIONS.md）。
// 按 group:name 显式替换 JitPack 构件，SoftGlass 由新库传递引入（JitPack 坐标）。
includeBuild("nexioui-0.1.5") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.NexioUI:nexioui")).using(project(":nexioui"))
    }
}

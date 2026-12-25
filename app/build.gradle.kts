import java.time.LocalDate
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

android {
    namespace = "com.irregular.xenopowermeter"
    // 37.2（次版本 API）：NexioUI/SoftGlass 的要求口径
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.irregular.xenopowermeter"
        // SoftGlass 玻璃 shader 需要 Android 13+，升级前为 24
        minSdk = 33
        targetSdk = 36
        versionCode = 3000002
        versionName = "3.0.2"

        // Bake the build date into the APK at compile time (zip entry
        // timestamps are normalized by the toolchain, so the About page
        // reads this instead). Day granularity: same-day rebuilds don't
        // invalidate incremental compilation.
        val buildDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Ship only the locales the app actually translates. Every AAR (AppCompat,
    // Compose, Material) bundles 80+ language tables; without this filter they
    // all land in resources.arsc.
    androidResources {
        localeFilters += listOf("en", "ja", "zh")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")

    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // NexioUI：主 UI 组件库（Card/Switch/下拉弹层/底栏/侧栏/越界滚动），SoftGlass 随传递引入
    // 0.1.17 坐标由 settings.gradle.kts 的 nexioui-0.1.17 本地源码替换；
    // 0.1.6 定制（菜单参数/二级交互/弹窗补色/圆角/遮罩/离屏摘拦截/边缘糊带）已重落库；传递依赖 SoftGlass 0.1.12。
    implementation("com.github.HaoZai000.NexioUI:nexioui:0.1.17")

    // Activity & ViewModel
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")

    // USB Serial
    implementation("com.github.mik3y:usb-serial-for-android:3.7.3")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Core
    // 1.19.0 pinned for NotificationCompat.MetricStyle / promoted-ongoing
    // Live Updates APIs (transitive resolution otherwise lands on 1.18.0).
    implementation("androidx.core:core:1.19.0")

    // Splash Screen
    implementation("androidx.core:core-splashscreen:1.0.1")
}

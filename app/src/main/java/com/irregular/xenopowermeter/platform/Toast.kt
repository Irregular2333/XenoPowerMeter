package com.irregular.xenopowermeter.platform

import android.util.Log

private const val TAG = "Toast"

/**
 * 全局提示条，语义与 `Toast.makeText` 一致：**不排队、不合并** —— 连续调用
 * 各弹各的（系统 Toast 自行叠放），不像 Snackbar 那样一条弹完才轮到下一条。
 *
 * 全局函数而不是 `@Composable`：调用点大量在协程、回调、SAF 结果这类非组合
 * 上下文里，够不着组合环境，也不该为一条提示建一条组合通道。
 */
private var toastHost: ((message: String, longDuration: Boolean) -> Unit)? = null

/** 必须在 [showToast] 首次调用前接线一次，之后 [showToast] 才弹得出来。 */
fun initToast(host: (message: String, longDuration: Boolean) -> Unit) {
    toastHost = host
}

fun showToast(message: String, longDuration: Boolean = false) {
    val host = toastHost
    if (host == null) {
        // 未注入是宿主接线漏了，不是业务错误：记一笔、丢弃，
        // 绝不能让「提示用户」把应用搞崩。
        Log.w(TAG, "showToast 未注入，丢弃提示：$message")
        return
    }
    host(message, longDuration)
}

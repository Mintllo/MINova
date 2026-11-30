package com.HyperX.MI.Na

import android.app.Application
import android.content.Context

class App : Application() {
    companion object {
        lateinit var instance: App
    }
    override fun onCreate() {
        super.onCreate()
        instance = this
        // 全局崩溃记录：任何未捕获异常写入文件并在屏幕上短暂显示异常类名，方便真机排查
        val systemHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                val sb = StringBuilder()
                sb.append("=== CRASH ").append(java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())).append(" ===\n")
                sb.append(e.javaClass.name).append(": ").append(e.message).append("\n")
                e.stackTrace.take(25).forEach { sb.append("  at ").append(it.toString()).append("\n") }
                e.cause?.let { c ->
                    sb.append("Caused by: ").append(c.javaClass.name).append(": ").append(c.message).append("\n")
                    c.stackTrace.take(15).forEach { sb.append("  at ").append(it.toString()).append("\n") }
                }
                val f = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "minova_crash.txt")
                f.appendText(sb.toString())
                android.widget.Toast.makeText(this, "崩溃: " + e.javaClass.simpleName + "（详情见 Download/minova_crash.txt）", android.widget.Toast.LENGTH_LONG).show()
            }
            systemHandler?.uncaughtException(thread, e)
        }
        // 首次运行时捕获系统显示密度并永久冻结（只存一次，后续不再更新）。
        // 之后用户再改系统「显示大小」也不影响应用；MainActivity.attachBaseContext 读取该值。
        val prefs = getSharedPreferences("app_display", Context.MODE_PRIVATE)
        if (!prefs.contains("density_dpi")) {
            val dpi = resources.configuration.densityDpi  // 记录用：缩放统一在 MainActivity ×0.9
            if (dpi > 0) prefs.edit().putInt("density_dpi", dpi).apply()
        }
    }
}

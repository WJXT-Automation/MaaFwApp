package com.aliothmoon.maafw.runner

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** 主屏采集前让助手退到后台，显示先前的游戏；不创建虚拟屏，也不关闭助手。 */
object ForegroundRunHandoff {
    private var host = WeakReference<AppCompatActivity>(null)

    fun attach(activity: AppCompatActivity) {
        host = WeakReference(activity)
    }

    fun detach(activity: AppCompatActivity) {
        if (host.get() === activity) host.clear()
    }

    suspend fun yieldScreen() = withContext(Dispatchers.Main) {
        val activity = host.get() ?: return@withContext
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@withContext
        check(activity.moveTaskToBack(true)) { "Cannot move the assistant behind the game" }
        // 等生命周期确认窗口已隐藏；不能让首个识别任务截到助手自己的界面。
        withTimeout(5_000L) {
            activity.lifecycle.currentStateFlow.first { !it.isAtLeast(Lifecycle.State.STARTED) }
        }
        Unit
    }
}

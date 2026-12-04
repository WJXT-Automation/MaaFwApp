package com.aliothmoon.maafw.runner

import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.domain.RunMode
import com.aliothmoon.maafw.i18n.uiTextOf
import com.aliothmoon.maafw.privileged.PrivilegedServicePort
import com.aliothmoon.maafw.privileged.callWithTimeout
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Duration.Companion.seconds

/** Android 外壳扩展：只读选中 controller 的声明，不猜当前桌面上的应用。 */
internal fun RunPlan.foregroundStartApp(): String? =
    (controller.raw["foreground_start_app"] as? JsonPrimitive)?.content
        ?.takeIf { it.matches(Regex("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+(?:/[A-Za-z0-9_.$]+)?")) }

/** 倒计时结束、遮挡撤掉后，以已授权的特权进程打开游戏并确认主屏目标。 */
class ForegroundScheduleHook(private val servicePort: PrivilegedServicePort) : RunEnvHook {
    override val id = "foreground-start-app"
    override val anchor = Anchor.BeforeDispatch
    override val order = HookOrder.OVERLAY_CLEAR + 1
    override val gating = true
    override val engageTimeoutMs = 40_000L

    override suspend fun engage(ctx: RunContext): EngageResult {
        if (ctx.runMode != RunMode.FOREGROUND || ctx.trigger !is RunTrigger.Schedule) {
            return EngageResult.Skipped()
        }
        val target = ctx.plan.foregroundStartApp()
            ?: return EngageResult.Failed(uiTextOf(R.string.runner_foreground_target_missing))
        val packageName = target.substringBefore('/')
        repeat(2) { attempt ->
            ctx.journal.info(ctx.executionId, uiTextOf(R.string.run_log_foreground_launch, packageName, attempt + 1))
            val launched = servicePort.callWithTimeout(5.seconds) { it.launchForegroundApp(target) } == true
            if (launched) {
                repeat(8) {
                    val visible = servicePort.callWithTimeout(1.seconds) { it.getVisiblePackages(0).orEmpty() }
                    if (visible?.firstOrNull() == packageName) {
                        ctx.journal.info(ctx.executionId, uiTextOf(R.string.run_log_foreground_ready, packageName))
                        return EngageResult.Skipped()
                    }
                    delay(300)
                }
            }
        }
        return EngageResult.Failed(uiTextOf(R.string.runner_foreground_launch_failed, packageName))
    }
}

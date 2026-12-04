package com.aliothmoon.maafw.runner

import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.domain.RunMode
import com.aliothmoon.maafw.i18n.uiTextOf

/**
 * 前台定时必须声明目标应用，避免从桌面或其他应用开始盲点。
 * 启用定时规则即允许到点使用主屏；唤醒、倒计时和目标应用确认由环境挂载物完成。
 */
object ForegroundModePrecheck : RunPrecheck {

    const val ID = "foreground-mode"

    override val id: String = ID

    override suspend fun evaluate(ctx: RunContext): Verdict =
        if (ctx.runMode == RunMode.FOREGROUND && ctx.trigger is RunTrigger.Schedule &&
            ctx.plan.foregroundStartApp() == null) {
            Verdict.Block(uiTextOf(R.string.runner_foreground_target_missing))
        } else {
            Verdict.Pass
        }
}

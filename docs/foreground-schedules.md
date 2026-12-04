# 前台定时运行（乌鸡小助手 Android）

原实现主动禁止 `RunMode.FOREGROUND + RunTrigger.Schedule`，源码注释的理由是
“没人看着的执行不该强占主屏”。这是产品策略；原有的定时唤醒、解锁、倒计时和配置绑定均可复用。

## 使用

1. 安装包含此前台定时修改的核心 APK，继续使用前台模式。
2. 在“定时任务”中新建规则，选择运行配置、日期和时间并启用。
3. 完成调度环境检查：特权后端运行且已授权，允许通知、后台运行；系统要求时允许精确闹钟。
4. 有锁屏密码时在“唤醒解锁”配置凭证；无密码的云手机使用无密码方式。
5. 先设置几分钟后的规则，确认自动执行后再设置正式时间。

到点流程：连接特权服务 → 采样原屏幕状态 → 唤醒解锁 → 30 秒通知倒计时
（可立即开始或取消）→ 隐藏悬浮球、面板和控制边框 → 打开主应用并确认其位于主屏
→ 建立主屏采集 → 执行绑定配置。没有在线 Activity 的冷启动也通过特权服务打开游戏。

游戏启动最多尝试两次；未确认目标应用位于主屏则停止并记录原因，不对桌面继续执行任务。
运行期间不创建虚拟屏，也不关闭物理屏。任务执行中的通知提供“停止任务”；通知按执行 ID
匹配，过期通知不能停止下一轮。主屏供游戏使用，运行期间不要操作其他应用。

手机内部的定时不依赖电脑 ADB 连接。强行停止助手、特权服务失效或云手机停机时不能保证触发；
恢复后应检查调度环境和下一次触发时间。

## 资源与构建

Android 外壳扩展读取 `controller[].foreground_start_app`，支持包名或 `包名/Activity`。
MaaWJXT-Android 的 `stage.py` 在 Android staging 中声明主应用 `com.fzlbd.xzalg`，
不改 Windows 资源。多账号和副应用切换仍由业务任务执行。

构建使用原 MaaFwApp CPython/OpenCV 运行时、arm64-v8a、core profile，包含一个 Core Agent、59 个任务。
设置 `JAVA_HOME` 为 JDK 21、`ANDROID_HOME` 为现有 Android SDK、`PI_PROFILE` 为适配器
`pi-profile.yaml`，先执行适配器的 `stage.py --source <MaaWJXT源码> --profile core --abi arm64-v8a`，
再在 MaaFwApp 执行 `gradlew.bat :app:clean :app:assembleDebug -Pbuild.debugAbi=arm64-v8a`。

## 2026-12-02 验证

- 最终 clean 构建成功；6 组相关 JVM 测试共 163 项通过，0 失败、0 错误。
- 前台定时声明、启动确认、有限重试、失败与后台/手动路径隔离已有测试覆盖。
- 核心任务入口检查、APK 原生依赖/ABI 和 OpenCV 绑定检查、APK v2 签名验证通过。
- APK：`E:/WJXT-Android/dist/MaaWJXT-core-20261202-arm64-foreground-schedule.apk`。
- 当前 ADB 没有在线设备，尚未安装到红手指，也未验证真实云手机上的定时触发、解锁与通知停止。

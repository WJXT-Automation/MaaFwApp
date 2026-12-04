# MaaWJXT Android 前台版

本地同步基于 Aliothmoon/MaaFwApp `1736e50deef562dc7bc0addf7c232a64897b55ac`（2026-11-24）。原分支 `codex/android-native-opencv` 保留，合并与适配在 `codex/android-upstream-20261201`。

## 运行方式

- 新安装默认前台模式，直接操作手机当前屏幕。已保存的设置不强制更改。
- 先打开游戏，再切到助手选择任务并点击运行。助手窗口会退到后台，等生命周期确认窗口隐藏后才启动主屏采集。
- 不创建虚拟屏，不强制重启游戏；前台悬浮控制沿用上游实现。
- 竖屏预设为 720×1280 和 1080×1920，DPI 均为 320。自定义横屏预设仍可用，全屏预览跟随实际画面方向。
- 保留上游的服务连接、超时、停止、Agent 异常、日志、输入和任务恢复改进。前台定时触发仍受上游的检查限制。

## 构建约束

- 上游要求 MaaFramework 至少 5.13.0。Agent core 使用相同 MaaFramework 版本，不能复用旧的 `3.13.15-maafw5.12.3`。
- Agent 默认 CPython 3.13.15；`--core-python` 可显式覆盖。下载与解包缓存同时按 core tag 和 Python 版本隔离。
- OpenCV 原生扩展、NumPy 和 CPython 必须匹配同一 ABI。此次前端同步不更换原生 cv2 为兼容层。
- `-Pbuild.debugAbi=arm64-v8a` 或 `-Pbuild.debugAbi=x86_64` 仍可限制调试包 ABI。
- PI 归档生成 SHA-256 指纹，覆盖安装相同版本但不同资源的 APK 时也会更新资源。

应用 JVM 回归命令（无 PI profile，避免测试预设被产品配置覆盖）：

```powershell
.\gradlew.bat :app:testDebugUnitTest -Pbuild.debugAbi=x86_64 `
  --tests com.aliothmoon.maafw.runner.MaaFrameworkRunnerPortTest `
  --tests com.aliothmoon.maafw.runner.RunLauncherTest `
  --tests com.aliothmoon.maafw.runner.ResolutionPresetsTest `
  --tests com.aliothmoon.maafw.project.PiInstallerTest `
  --tests com.aliothmoon.maafw.session.SessionViewModelTest
.\gradlew.bat -p build-logic :convention:test
python -X utf8 scripts/check_i18n_strings.py
python -X utf8 -m unittest discover -s scripts/tests
```

本地 SDK/NDK/CMake 缓存在 `E:/WJXT-Android/maafwapp-sdk`；`local.properties` 是机器配置，不提交到 Git。

构建、JVM 测试与设备实际运行分别记录；通过前两项不代表已完成真机任务验收。

## 2026-12-01 验证记录

- 应用 Kotlin / Java 与测试代码编译通过；5 个核心套件共 130 项测试通过，0 失败、0 错误。
- 构建逻辑共 12 项测试通过，包含竖屏配方、原有资源检查和版本规则。
- Python core 缓存隔离测试通过，覆盖相同文件名在不同 MaaFramework tag 与 Python 版本之间的隔离。
- 中英文资源各 960 条，校验 0 错误、0 警告。
- 构建脚本 PowerShell 与 Python 语法检查通过。
- 原生 bridge、launcher、agentexec 在 arm64-v8a 与 x86_64 两种 ABI 上编译通过。
- 尚未生成本次新版 APK，也未覆盖模拟器里的旧助手；设备运行待新包完成后验收。

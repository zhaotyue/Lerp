# 极简原生 Android 打包模板开发规范（Lerp）

本项目基于 `zhaotyue/android-slim-template` 重构，为极简原生 `Activity` 应用（不使用 `AppCompat`、`Material`、`ConstraintLayout` 或 `Compose` 运行时依赖），启用 R8 Full Mode 与资源缩减，面向现代手机与斐讯 N1 等无触屏电视/盒子设备。

## 架构与约束

1. **零三方 UI/运行时依赖**：使用原生 `android.app.Activity`、原生 `View` 控件与 `@android:style/Theme.DeviceDefault.Light.NoActionBar`。
2. **包名与 `namespace` 解耦**：
   - `namespace` 保持固定，源码目录无需随 `applicationId` 搬迁。
   - CI 打包时可通过 `-PAPP_ID` 动态注入 `defaultConfig.applicationId`。
3. **显示名称与 ABI 注入**：
   - 传入 `-PAPP_NAME` 时通过 `resValue("string", "app_name", escapeResString(...))` 安全注入（配合 `.github/workflows/build-apk.yml` 自动清理重复项）。
   - 传入 `-PABI_MODE` 时按 `arm64-v8a` / `armeabi-v7a` / `both` 启用 ABI 分包。
4. **Edge-to-Edge 与盒子兼容**：
   - `MainActivity.kt` 使用纯框架 `setOnApplyWindowInsetsListener`（兼容 API 23~35+）适配状态栏、导航栏、刘海屏与软键盘。
   - `AndroidManifest.xml` 声明 `<uses-feature android:name="android.hardware.touchscreen" android:required="false" />`，所有可交互控件保留 `48dp` 最小触控区域与 D-pad 焦点态。
5. **模块划分**：
   - `LerpSolver.kt`：纯 Kotlin 6 参数线性插值求解与 `BigDecimal` 格式化逻辑。
   - `HistoryStore.kt`：基于 `SharedPreferences` + `org.json` 的历史记录持久化（兼容原 `interp_calc_prefs` 键名）。
   - `MainActivity.kt`：轻量原生界面绑定、状态提示、键盘 `IME_ACTION_DONE` 与历史卡片渲染。

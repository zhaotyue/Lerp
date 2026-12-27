# Lerp

基于 [`zhaotyue/android-slim-template`](https://github.com/zhaotyue/android-slim-template) 极简原生 Android 模板重构的**线性插值 / 比例换算计算器**。

## 核心功能

- 根据公式 `(Xc - X0) / (X1 - X0) = (Yc - Y0) / (Y1 - Y0)`，任意填写 5 项、留空 1 项自动求解（支持 `X0`、`Xc`、`X1`、`Y0`、`Yc`、`Y1` 全部 6 个未知数）
- 完整的分母为零检测、无效数字校验与 `BigDecimal` 高精度去零格式化
- 本地历史记录持久化（最多 30 条，兼容原版 `SharedPreferences` 数据），支持点击回填、单条删除与清空全部
- 兼容现代手机（Edge-to-Edge + 软键盘避让）与斐讯 N1 等无触屏盒子设备（D-pad 焦点态 + `48dp` 触控区）

## 相对旧版 `zhaotyue/lerp` 的重构点

- 对齐 `android-slim-template`：补充 API 23~35+ `WindowInsets` 适配、`touchscreen required=false`、`allowBackup=false`、`escapeResString` 安全转义、`kotlin_builtins` 保留与 R8 Full Mode 配置
- 升级 `.github/workflows/build-apk.yml` 至模板最新版（支持 GitHub Secrets 签名注入、`actions/upload-artifact@v7`）
- 拆分为 `LerpSolver.kt`、`HistoryStore.kt`、`MainActivity.kt`，补齐单元测试 `LerpSolverTest.kt`
- 统一抽取 `strings.xml` 与 `colors.xml` 资源，修复状态栏圆角丢失并优化深海蓝公式横幅与反馈态

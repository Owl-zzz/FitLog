# 健身记录 FitLog

一款简洁、轻量的原生安卓健身记录应用（Kotlin + Jetpack Compose + Material 3 + Room），专注于快速记录每个动作的重量与次数，并内置训练计划、人体发力肌群图例与 AI 健身教练。

## 下载安装

- 最新版 APK（Android 8.0+，约 1.3 MB）：[下载 FitLog-v1.4.1.apk](https://github.com/Owl-zzz/FitLog/raw/main/releases/FitLog-v1.4.1.apk)

## 核心功能

- **极简训练记录**：动作快速切换、重量与次数并排步进输入、支持 `kg / lb` 切换、一键复制同组、可选备注与迷你组间休息计时器（`60s / 90s / 120s`）。
- **训练计划与周排班**：内置推拉腿（PPL）三分化模板，支持自定义计划、配置周一～周日排班，并在训练页实时打卡进度。
- **锻炼部位与正背面人体图例**：内置 19 个常见动作的细分目标肌群（支持自定义动作），按 **主发力（珊瑚红）** 与 **协同肌（琥珀橙）** 高亮展示正背面人体图例。
- **历史记录与进步统计**：按日归档训练明细，自动计算各动作个人纪录（最大重量、Epley 估算 1RM、单组最大容量）并绘制重量进步折线图。
- **AI 健身教练**：支持 **Google Gemini** 与 **OpenAI 兼容协议**（DeepSeek、通义千问、Kimi、OpenAI、自定义反代），提供带近期训练上下文的实时问答与 AI 一键生成导入周计划。
- **亮色 / 黑色双主题**：顶栏与设置内一键切换并持久化记忆。

## 技术栈

- **语言**：Kotlin 2.0
- **UI**：Jetpack Compose + Material 3
- **架构**：MVVM（`StateFlow` + `AndroidViewModel`）
- **本地存储**：Room Database（SQLite，含 `MIGRATION_1_2` 平滑迁移）+ `SharedPreferences`
- **最低系统版本**：Android 8.0（API 26），Target SDK 35

## 本地构建

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建精简版 APK（R8 压缩与资源裁剪）
./gradlew assembleRelease
```

构建产物位于 `app/build/outputs/apk/release/app-release.apk`。

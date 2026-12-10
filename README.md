# 记录 (Jilu)

一款基于 **Jetpack Compose + Material 3** 打造的极简离线订阅管理 Android 应用，帮你清晰掌控每月的定期订阅扣费与年度支出。

## 核心特性

- **订阅总览与预算管控**：自动将所有订阅折算为基准货币的**月均支出**、**年度预计**与**本月实扣**；支持设置月度预算上限与进度提示。
- **多周期 & 多币种换算**：支持周付、月付、季付、半年付、年付 5 种计费周期（精准处理月末日期，如 1 月 31 日 → 2 月 28 日 → 3 月 31 日无漂移），内置 CNY / USD / HKD / EUR / GBP / JPY / TWD 7 种币种并支持自定义汇率。
- **热门服务一键预设**：内置 ChatGPT Plus、Claude Pro、Cursor Pro、iCloud+、Netflix、Spotify、B站大会员、淘宝 88VIP 等 15 个常用服务模板，快速录入。
- **扣费日历与时间线**：月历视图以品牌色圆点直观标出每日扣费计划，支持按天筛选或浏览整月扣费时间线。
- **分类统计与图表洞察**：交互式分类占比圆环图（支持月均/年度视角切换）、计费周期分布、外币敞口统计与 Top 5 高支出排行。
- **纯本地存储 & JSON 备份**：所有数据保存在本地，零追踪、零服务器依赖；支持通过系统文件选择器导出/导入 JSON 备份（合并或覆盖模式）。
- **应用内检查更新**：内置 GitHub Releases 更新检查，新版本可直接在应用内查看更新日志、下载 APK 并无缝覆盖安装。

## 下载安装

前往 [Releases 页面](https://github.com/yzTaki/jilu/releases) 下载最新的 `.apk` 安装包安装即可（要求 **Android 12 / API 31 及以上**）。

## 本地开发与编译

1. 使用最新版 **Android Studio** 打开本项目。
2. 等待 Gradle Sync 完成，直接点击 **Run** 即可运行到模拟器或真机。
3. 运行单元测试与编译 Debug 包：

```bash
./gradlew testDebugUnitTest assembleDebug
```

## 正式版签名打包（Release）

1. 在本地生成签名密钥（仅需一次，请妥善备份 `.jks` 文件和密码，切勿上传到 GitHub）：

```bash
keytool -genkeypair -v -keystore release-keystore.jks -alias jilu -keyalg RSA -keysize 2048 -validity 10000
```

2. 参考 `keystore.properties.example` 创建本地 `keystore.properties`（已在 `.gitignore` 中排除），填好路径与密码。
3. 执行 Release 构建（自动启用 R8 优化瘦身）：

```bash
./gradlew assembleRelease
```

## 自动化发布新版本（GitHub Actions）

本仓库内置 [.github/workflows/release.yml](.github/workflows/release.yml)：

1. （可选）在 GitHub 仓库的 **Settings → Secrets and variables → Actions** 中配置以下 4 个 Secrets，即可让 CI 自动使用你的正式密钥签名：
   - `SIGNING_KEYSTORE_BASE64`（`release-keystore.jks` 的 Base64 编码）
   - `SIGNING_STORE_PASSWORD`
   - `SIGNING_KEY_ALIAS`
   - `SIGNING_KEY_PASSWORD`
2. 每次发版时，在 `app/build.gradle.kts` 中递增 `versionCode` 和 `versionName`（例如 `1.1.0`），提交并推送对应标签：

```bash
git tag v1.1.0
git push origin v1.1.0
```

GitHub Actions 会自动运行单元测试、编译 APK 并发布到 GitHub Releases，旧版本 App 在「设置 → 检查新版本」中即可检测到更新。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。

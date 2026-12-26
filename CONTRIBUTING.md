# 参与贡献

感谢关注 UCSlim。任何 Issue、适配反馈、文档改进与代码 PR 都欢迎。

## 开发环境

- JDK 17+
- Android SDK Platform 37、Build Tools 36.0.0
- Android NDK 28.2.13676358（仅重新编译 Rust 核心时需要）
- Rust 稳定版 + `aarch64-linux-android`、`armv7-linux-androideabi` target
- 注入框架：LSPosed（推荐）、LSPatch 或 NPatch

构建步骤见 [docs/构建指南.md](docs/构建指南.md)。**切勿提交 `local.properties`、`rustCore/.cargo/config.toml`、`.jks` 或任何密码**。

## 提交规范

- 提交前执行 `./gradlew assembleRelease`，并确认 Rust 单元测试 `cargo test` 通过（本机宿主环境）。
- PR 描述包含：改动目的、适配的 UC 版本、测试设备与 Android 版本、是否涉及配置键变更。
- 新增 Hook 必须独立 `try/catch`，任何反射失败不得向宿主抛出异常。
- 新增配置项须同步更新 `Config.ALLOWED_KEYS`、`Config.defaultsJson()`、`FeatureRows` 或对应设置卡片，以及 README 的配置表。
- 代码风格与现有 Java 文件保持一致（4 空格缩进、纯 Java 字符串拼接、无额外第三方运行时依赖）。

## 适配反馈模板

UC 版本更新后若出现功能失效，请提供：

- UC 浏览器版本号（含 build number）
- 日志标签 `UCSlim` 的 logcat 输出
- 失效的具体功能（去广告 / 简洁主页 / 隐藏短剧 / 极简我的页）
- 如可提供，相关类的 dex 反编译片段

## 许可

向本项目提交贡献即表示同意该贡献以 **GPLv3（或更高版本）** 授权，与本项目主许可证一致；请确保你有权提交该内容。

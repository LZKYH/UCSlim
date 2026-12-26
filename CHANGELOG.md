# 更新日志

本项目所有版本均遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 格式与语义化版本。
当前公开记录起始于 `2.4.0`（versionCode 7）；更早版本的逐条历史未随源码留存，故不臆造。

## [2.4.0] - 2026-12-26

### 新增

- Rust 原生核心 `libucslim.so`（arm64-v8a / armeabi-v7a）：广告规则引擎、官方图标发现与 HTML 解析、跨进程配置 JSON 合并、精选发现内容数据。
- 简洁主页：官方圆角图标快捷网址（最多 8 个）、常用功能入口、7 分类「精选发现」与「换一换」轮转。
- 官方高清图标引擎：内置 30 个站点图标，支持 iTunes Search API / apple-touch-icon / favicon.im / icon.horse 候选择优，磁盘缓存与自定义 Base64 图标。
- 搜索引擎同步：合并 UC CMS 原生引擎与 8 个内置引擎，选择后同步写入 UC 原生 `KEY_SEARCH_ENGINE_CUR`。
- 主题跟随：默认跟随 UC 浅色/深色模式，支持手动覆盖，主题变化时注入视图自动重建。
- 双设置入口：LSPosed 独立设置页 `SettingsActivity` 与 LSPatch / NPatch 进程内设置面板 `SettingsDialog`，共用 `FeatureRows` / `SearchCard` / `QuickLinksCard`。
- GPLv3 开源发布配套：完整 LICENSE、第三方声明、构建指南、CI 工作流与发布检查清单。

### 改进

- 配置同步采用 ContentProvider + ContentObserver + 广播 + Activity 结果 + Intent extra 多渠道冗余，`Config.ALLOWED_KEYS` 白名单过滤非法键。
- 各 Hook 独立 `try/catch`，任一签名变化不影响其他功能与宿主稳定性。
- `NativeCore` 对全部 JNI 调用提供 Java 兜底，`.so` 缺失时降级为兼容模式。

### 适配

- 仅适配**国内版 UC 浏览器**（`com.UCMobile`）19.3.8.1574 及后续 19.x；国际版 / 海外版（`com.UCMobile.intl`）未做适配验证，不在支持范围内。
- Android 7.0（API 24）+，targetSdk 35，compileSdk 37。

[2.4.0]: release/UCSlim-v2.4.0.apk

# 安全政策

## 支持范围

- 当前版本：`2.4.0`（versionCode 7）
- 支持平台：Android 7.0（API 24）及以上，配合 LSPosed / LSPatch / NPatch 使用
- 适配目标：**国内版 UC 浏览器**（`com.UCMobile`）19.3.8.1574 及后续 19.x 版本；国际版 / 海外版（`com.UCMobile.intl`）未适配验证，不在支持范围内

## 报告渠道

请通过 GitHub Issues 或 GitHub Security Advisories 提交问题，包含：

1. 复现步骤与预期/实际行为
2. UCSlim 版本、UC 浏览器版本、Android 版本、注入框架及版本
3. 脱敏后的 `logcat` 片段（标签 `UCSlim`）
4. 是否涉及配置同步、外链跳转或第三方图标请求

## 处理原则

- 本模块不收集、不上传用户浏览记录、账号信息或搜索关键词。
- 配置仅在设备内通过 `SharedPreferences`、`ContentProvider`、广播与 Activity 结果传递。
- 图标发现会向 iTunes Search API、favicon.im、icon.horse 以及用户配置的目标站点发起只读 HTTP(S) 请求；请求 URL 中含目标主机域名，不含搜索词或账号凭据。
- 涉及隐私或安全的修复优先发布补丁版本，并在 CHANGELOG 中说明。

## 已知边界

- 广告规则为本地静态域名/协议后缀表与 CSS 选择器，属于启发式过滤，不保证拦截全部广告形式，也不保证第三方站点结构变化后持续有效。
- UC 客户端混淆类名或布局 ID 变更后，对应的 Hook 可能失效；各 Hook 独立 try/catch，不会导致宿主崩溃，但需更新适配。

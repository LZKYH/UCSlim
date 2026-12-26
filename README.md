# UCSlim

> 简洁 · 高效 · 专注 —— 基于 Rust 原生核心的 UC 浏览器精简 Xposed 模块

<p align="center">
  <img src="images/宣传图.png" alt="UCSlim — 国内版 UC 浏览器精简模块" width="720">
</p>

[许可证：GPLv3](LICENSE) · [更新日志](CHANGELOG.md) · [技术解析](docs/技术解析.md) · [构建指南](docs/构建指南.md) · [发布检查清单](docs/发布检查清单.md)

UCSlim 通过 LSPosed / LSPatch / NPatch 作用于**国内版 UC 浏览器（`com.UCMobile`）**，在**不修改宿主 APK、不替换网页内容源**的前提下，提供去广告、隐藏短剧入口、简洁主页、极简「我的」页与原生搜索联动。广告规则、官方图标发现、配置合并、精选内容数据等核心逻辑下沉到 Rust 原生库 `libucslim.so`，Java 层仅保留 Xposed 入口、View 构建与网络胶水。

> 适配范围仅限**国内版 UC 浏览器**（`com.UCMobile`），国际版 / 海外版（`com.UCMobile.intl`）未做适配与验证，不在支持范围内。

> 本项目为独立第三方开源项目，与 UC 浏览器及其权利人无隶属或合作关系。

## 功能特性

| 功能        | 说明                                                                   |
| --------- | -------------------------------------------------------------------- |
| 去广告       | 跳过开屏广告，隐藏 Noah 资讯流原生广告卡，拦截 WebView / U4 内核 / OkHttp 广告请求，并注入去广告 CSS  |
| 简洁主页      | 替换 UC 首页为自绘清爽主页：8 个官方圆角图标快捷网址、常用功能、可切换分类的「精选发现」                      |
| 隐藏导航栏「短剧」 | 从底部导航栏移除「短剧」入口，关闭开关可原位恢复                                             |
| 极简「我的」页   | 用精简页替换原版「我的」页；关闭开关可恢复原版并仅保留底部设置入口条                                   |
| 原生搜索联动    | 点击搜索框直达 UC 原生搜索界面，搜索记录、热搜榜与搜索引擎均由 UC 原生维护                            |
| 搜索引擎同步    | 自动合并 UC CMS 下发的原生引擎与内置 8 个常用引擎，选择后同步写入 UC 原生 `KEY_SEARCH_ENGINE_CUR` |
| 官方高清图标    | 内置 30 个站点 App Store 官方图标；任意网址自动发现官方图标并按分辨率择优，支持上传自定义图标               |
| 主题跟随      | 默认跟随 UC 浅色/深色模式，支持手动覆盖；切换时注入视图自动重建                                   |
| 实时生效      | 设置修改后经 ContentProvider / 广播 / Activity 结果多渠道同步，无需重启浏览器               |

所有开关均可在**模块独立设置页（LSPosed）**或**浏览器进程内设置面板（LSPatch / NPatch）**中调整，两处与极简「我的」页共用同一套组件，文案与行为一致。

## 效果展示

以下截图均来自**国内版 UC 浏览器 19.x** 真机实测，覆盖简洁主页、极简「我的」页 / 进程内设置面板与 LSPosed 独立设置页。

### 简洁主页

- 顶部搜索框直达 UC 原生搜索，搜索记录、热搜榜与搜索引擎均由 UC 原生维护
- 8 个官方圆角图标快捷网址（长按可编辑 / 置顶 / 删除，支持自定义图标）
- 常用功能：收藏、历史、下载、UC 设置
- 7 分类「精选发现」与「换一换」轮转
- 底部导航栏已移除「短剧」入口，关闭开关可原位恢复

<p align="center">
  <img src="images/简洁主页效果.jpg" alt="UCSlim 简洁主页效果" width="340">
</p>

<p align="center"><a href="images/简洁主页效果.jpg">查看完整原图</a></p>

### 极简「我的」页与浏览器进程内设置面板（LSPatch / NPatch）

- 顶部显示已开启的精简功能数量，右上角「设置」直达进程内设置面板
- 常用功能：收藏、历史、下载、书架、文件、扫码、隐私、UC 设置
- 精简设置：去广告、简洁主页、隐藏导航栏「短剧」、极简「我的」页 4 个开关，修改即时生效
- 搜索引擎与外观主题跟随 UC 原生，底部标注 `UCSlim v2.4.0 · 设置实时生效`

<details>
<summary>展开查看进程内设置面板截图</summary>

<p align="center">
  <img src="images/浏览器设置面板.jpg" alt="UCSlim 浏览器进程内设置面板" width="340">
</p>

<p align="center"><a href="images/浏览器设置面板.jpg">查看完整原图</a></p>

</details>

### 模块独立设置页（LSPosed）

- 功能开关：去广告、简洁主页、隐藏导航栏「短剧」、极简「我的」页，支持一键恢复默认
- 搜索与外观：搜索引擎同步、外观主题（跟随浏览器 / 浅色 / 深色）
- 快捷网址管理：8 个内置站点，支持编辑、删除、添加网址、恢复默认网址与上传自定义图标
- 关于页：版本、适配范围、隐私说明，以及「恢复全部默认设置」

<details>
<summary>展开查看模块独立设置页长截图</summary>

<p align="center">
  <img src="images/模块设置页.jpg" alt="UCSlim 模块独立设置页" width="340">
</p>

<p align="center"><a href="images/模块设置页.jpg">查看完整原图</a></p>

</details>

> 宣传图见 [images/宣传图.png](images/宣传图.png)（1080 × 480）。

## 兼容范围

- 系统：Android 7.0（API 24）及以上
- 注入框架：LSPosed（推荐，需激活模块并勾选作用域）、LSPatch、NPatch
- 宿主：**国内版 UC 浏览器 `com.UCMobile`**，已适配 19.3.8.1574 及后续 19.x 版本（国际版 `com.UCMobile.intl` 未适配验证，不在支持范围内）
- ABI：`arm64-v8a`、`armeabi-v7a`
- Xposed API 最低版本：82（`xposedminversion`）

## 安装与使用

### LSPosed 方式

1. 安装 [UCSlim-v2.4.0.apk](release/UCSlim-v2.4.0.apk)（签名校验信息见 [签名与校验信息](release/签名与校验信息.md)）。
2. 在 LSPosed 中启用 UCSlim，作用域勾选**国内版 UC 浏览器**（`com.UCMobile`；请确认不是国际版 / 海外版）。
3. 强制停止 UC 浏览器后重新打开。
4. 从桌面打开 UCSlim 独立设置页，或在 UC 首页右上角齿轮 /「我的」页设置入口调整选项。

### LSPatch / NPatch 方式

1. 使用 LSPatch 或 NPatch 将 UCSlim 嵌入 UC 浏览器并激活。
2. 由于模块未作为独立应用安装，设置入口会自动降级为浏览器进程内原生设置面板，修改即时生效。

> UC 客户端升级后若出现局部失效，多数情况下是宿主混淆类名变化所致；各 Hook 独立 `try/catch`，不会导致宿主崩溃，可在 Issues 中反馈 UC 版本与 `UCSlim` 日志。

## 配置说明

配置保存在模块私有 `ucslim_prefs`（`SharedPreferences`），通过 `content://com.lzkyhc.ucslim.config`、广播 `com.lzkyhc.ucslim.CONFIG_UPDATED`、Activity 结果和 Intent extra 多通道同步到 UC 进程。

| 键              | 类型           | 默认值      | 含义                                           |
| -------------- | ------------ | -------- | -------------------------------------------- |
| `adBlock`      | boolean      | `true`   | 去广告总开关                                       |
| `cleanHome`    | boolean      | `true`   | 启用简洁主页                                       |
| `hideDramaTab` | boolean      | `true`   | 隐藏底部导航栏「短剧」                                  |
| `simpleMine`   | boolean      | `true`   | 极简「我的」页                                      |
| `quickLinks`   | string(JSON) | 内置 8 项   | 快捷网址列表，上限 8 个，支持 `icon` / `iconData`         |
| `feedCategory` | string       | `全部`     | 精选发现分类：全部 / 热榜 / 科技 / 财经 / 体育 / 影视 / 出行 / 生活 |
| `searchEngine` | string       | `shenma` | 搜索引擎 ID，同步 UC 原生设置                           |
| `themeMode`    | string       | `0`      | `0` 跟随浏览器、`1` 浅色、`2` 深色                      |

`Config.ALLOWED_KEYS` 白名单会过滤未知键与旧版本残留键，避免外部非法写入。

## 架构概览

```
UCSlim (com.lzkyhc.ucslim)
├── XposedEntry                 入口：按进程与包名分发 Hook，捕获主题/生命周期/Activity 结果
├── AdBlockHook                 4 层广告拦截：开屏 / Noah 原生广告 / WebView+U4 / OkHttp
├── NavBarHook                  导航栏「短剧」项移除与恢复（保留原布局索引与 LayoutParams）
├── HomePageHook                首页容器注入（d52.t / c52.u）与 HomePageView 挂载
├── UserCenterHook              我的页浮层（极简页 / 原版页 + 设置入口条）
├── Config / ConfigProvider     跨进程配置中心与多通道同步
├── SearchEngines / NativeSearchBridge  搜索引擎列表与 UC 原生搜索桥接
├── Theme / Ui / IconView / ToggleView  纯代码自绘 UI 与深浅色主题中心
├── FaviconLoader / FaviconView 官方图标发现、磁盘缓存、自定义图标与首字兜底
├── SettingsActivity / SettingsDialog / LinkEditDialog  设置界面与快捷网址编辑
├── NativeCore                  JNI 桥接（含完整 Java 兜底）
└── rustCore/src/lib.rs         Rust 核心：广告规则、图标发现/HTML 解析、配置合并、精选数据
```

Rust 核心导出 9 个 JNI 函数（`nativeVersion`、`nativeIsAdHost`、`nativeIsAdUrl`、`defaultQuickLinks`、`mergeSettings`、`iconCandidates`、`parseIconLinks`、`feedCategories`、`feedItems`）。`NativeCore` 在 `.so` 加载失败或调用异常时全部降级为 Java 实现，不会向宿主抛出 `UnsatisfiedLinkError`。

详见 [docs/技术解析.md](docs/技术解析.md)。

## 本地构建

```bash
# 1. 复制配置模板并填写本机 SDK、NDK 与签名信息
cp local.properties.example local.properties
cp rustCore/.cargo/config.toml.example rustCore/.cargo/config.toml

# 2. 构建 APK（使用已随仓库提供的预编译 libucslim.so）
./gradlew assembleRelease

# 3. 如需重新编译 Rust 核心
cd rustCore
cargo build --release --target aarch64-linux-android
cargo build --release --target armv7-linux-androideabi
cargo test
```

完整步骤见 [docs/构建指南.md](docs/构建指南.md)。签名凭据通过 `local.properties` 或环境变量提供，**绝不入库**。

## 隐私与权限

- 清单未声明 `INTERNET`、`READ_EXTERNAL_STORAGE` 等权限；仅包含 AndroidX 自动生成的 `com.lzkyhc.ucslim.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`。
- 不上传浏览历史、搜索词、账号或设备标识；配置仅存于本机。
- 官方图标发现会访问 iTunes Search API、`favicon.im`、`icon.horse` 及目标站点首页，仅发出只读请求并缓存图标。

详见 [docs/隐私与权限说明.md](docs/隐私与权限说明.md)。

## 常见问题

**Q：国际版 / 海外版 UC 浏览器能用吗？**
A：不支持。UCSlim 仅针对**国内版 UC 浏览器（`com.UCMobile`）**的 19.x 版本适配与测试；虽然代码入口白名单包含 `com.UCMobile.intl`，但国际版的广告域名、CMS 引擎、类与布局结构均未验证，不在支持范围内。

**Q：为什么没有网络权限还能加载在线图标？**
A：模块代码注入在 UC 浏览器进程内运行，复用宿主的 `INTERNET` 权限。独立设置页进程中不发起在线图标请求，显示内置图标、磁盘缓存或首字兜底。

**Q：部分广告仍然存在？**
A：广告规则为本地静态域名/协议/CSS 后缀表，且网页内容由远端动态下发；可反馈具体广告域名，按版本补充规则。

**Q：LSPatch 下找不到独立设置页？**
A：模块检测到自身未作为独立应用安装时，自动改为在浏览器进程内弹出设置面板，所有选项一致。

**Q：切换主题后界面没刷新？**
A：模块 Hook 了 UC 的主题消息与 `onConfigurationChanged`，若 ROM 或 UC 版本变更导致通知失效，可重新进入首页或重启浏览器触发重建。

## 许可证

```
UCSlim
Copyright (C) 2026 LZKyhc

Licensed under the GNU General Public License, Version 3.0 (GPLv3).
```

完整协议见 [LICENSE](LICENSE)，第三方组件与商标声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

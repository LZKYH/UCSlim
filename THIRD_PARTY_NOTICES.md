# 第三方组件与商标声明

UCSlim 源码与预编译原生库以 **GNU General Public License v3.0（GPLv3）** 发布，完整协议见 [LICENSE](LICENSE)。
下列第三方组件按各自原许可证发布，均与 GPLv3 兼容；其版权归各自权利人所有。

## 1. Android / JVM 依赖

| 组件 | 版本 | 许可证 | 用途 |
|---|---|---|---|
| androidx.appcompat:appcompat | 1.7.0 | Apache-2.0 | 设置页 AppCompatActivity |
| androidx.core:core | 1.17.0 | Apache-2.0 | WindowCompat / ViewCompat / Insets |
| com.google.android.material:material | 1.14.0 | Apache-2.0 | Android 主题与资源链 |
| Kotlin stdlib / coroutines（传递依赖） | 随 AndroidX 版本 | Apache-2.0 | AndroidX 运行时依赖 |
| `app/libs/api-82.jar`（XposedBridge API，rovo89） | 82 | Apache-2.0 | `compileOnly` 编译期 Xposed 接口 |

Apache License 2.0 全文：<https://www.apache.org/licenses/LICENSE-2.0>

## 2. Rust 依赖

| Crate | 版本约束 | 许可证 | 用途 |
|---|---|---|---|
| `jni` | 0.21 | MIT OR Apache-2.0 | JNI 桥接 |
| `serde_json` | 1 | MIT OR Apache-2.0 | 配置 JSON 合并与精选数据序列化 |

精确版本与校验哈希见 `rustCore/Cargo.lock`。
MIT 全文：<https://opensource.org/licenses/MIT>

## 3. 预编译原生库

`app/src/main/jniLibs/arm64-v8a/libucslim.so` 与
`app/src/main/jniLibs/armeabi-v7a/libucslim.so` 由 `rustCore/src/lib.rs` 使用
Android NDK 28.2.13676358 交叉编译生成，属于 UCSlim 本体，适用 GPLv3。
构建命令与 NDK 配置见 [docs/构建指南.md](docs/构建指南.md)。

## 4. 图标与商标（非 GPLv3 授权范围）

- `assets/ic_ucslim_logo.png`、`assets/ic_ucslim_logo_source.png`、启动器图标：UCSlim 项目原创视觉素材，随项目以 GPLv3 发布。
- `app/src/main/assets/sites/ic_app_*.png`、`ic_site_*.png`：为快捷网址识别而内置的第三方站点 App Store 官方图标（百度、哔哩哔哩、知乎、微博、淘宝、GitHub、豆瓣、京东等）。
  这些图标的著作权与相关商标归各自权利人所有，**不属于 UCSlim 的 GPLv3 授权范围**，仅用于标识对应站点。
  如需在再分发版本中移除这些第三方图标，可删除该目录并使用在线图标发现或首字兜底图标；核心功能不受影响。

## 5. 相关商标声明

UC 浏览器、UCBrowser、UC 及其标识为阿里巴巴集团 / 优视科技相关权利人的商标或注册商标。UCSlim 仅针对**国内版 UC 浏览器（`com.UCMobile`）**适配，与上述权利人无隶属或合作关系。
LSPosed、LSPatch、NPatch、Xposed 分别为各自项目的商标。
UCSlim 与上述主体无隶属、背书或授权关系。

## 6. GPLv3 合规要点

1. 分发 APK 二进制时，应同时提供完整对应源码（本仓库即为 Corresponding Source）。
2. 修改本项目并分发时，须以 GPLv3（或更高版本）开源修改后的完整源码，并保留原版权与许可声明。
3. 本项目不含任何闭源商业 SDK、统计或广告组件；应用不申请网络以外的敏感权限。
4. 若将本项目与独立第三方作品一并分发（如宣传图、站点图标），这些独立作品保持各自许可，不因聚合而自动转为 GPLv3。

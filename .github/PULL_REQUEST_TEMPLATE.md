## 改动说明

<!-- 简要说明目的与实现方式 -->

## 关联 Issue

<!-- 例如 Closes #12 -->

## 测试环境

- UCSlim 版本：
- UC 浏览器版本：
- Android 版本 / 设备：
- 注入框架与版本：
- 已执行：`./gradlew assembleRelease` □  `cargo test` □

## 兼容性检查

- [ ] 新增 Hook 均有独立 `try/catch`，反射失败不会向宿主抛异常
- [ ] 新增/修改配置键已同步 `Config.ALLOWED_KEYS` 与 `Config.defaultsJson()`
- [ ] 未提交 `local.properties`、`.cargo/config.toml`、`.jks` 或任何凭据
- [ ] 同意本次贡献以 GPLv3（或更高版本）授权

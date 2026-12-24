# 小小桌宠

Windows 桌面宠物客户端，当前主推版本是 **小小桌宠2**，见下方下载。

基于 **[PC2005-cloud](https://github.com/PC2005-cloud)** 的 **[dsh-pet](https://github.com/PC2005-cloud/dsh-pet)** 改造，感谢原作者提供桌宠引擎，保留原 MIT 许可。新增角色、动画和图标由本项目作者创作。

## 下载：小小桌宠2

各平台独立更新；正式版为已正式发布的版本，测试版用于体验和反馈。各平台验证情况见下方说明。

### 正式版

| 平台 | 当前正式发布 | 说明 |
|---|---|---|
| Windows x64 | [v1.1.1 便携包](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/download/xiaoxiao2-v1.1.1/xiaoxiao2-windows-v1.1.1-portable-x64.zip) · [发布说明](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-v1.1.1) | 退出旧版后解压到新文件夹，运行 `小小桌宠2.exe`。 |
| Android 8.0 及以上 | [v0.4.8 APK](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/download/xiaoxiao2-v1.1.0/xiaoxiao2-android-v0.4.8.apk) · [发布说明及源码](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-v1.1.0) | 普通版；安装后按提示允许悬浮显示。 |
| macOS Apple Silicon | [v1.1.0 DMG](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/download/xiaoxiao2-v1.1.0/xiaoxiao2-v1.1.0-macos-arm64.dmg) · [发布说明](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-v1.1.0) | 已发布，但未经 Apple 公证，且未进行 Mac 实机运行测试。 |

### 测试版

| 平台 | 测试发布 | 说明 |
|---|---|---|
| Android | [本机 AI test.3](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/android-v0.4.8-localapi-test.3) · [连接指南](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/download/android-v0.4.8-localapi-test.1/android-localai-guide-zh.txt) | 用于连接手机上的本地模型服务；需自备服务和模型。test.3 包内版本号仍显示 test.2；签名与 test.2 不同，安装前请阅读发布页。 |
| Android | [本机 AI test.1（历史测试版）](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/android-v0.4.8-localapi-test.1) | 较早的测试版，供查阅。 |
| Windows x64 | [v1.1.1 test.1（历史测试版）](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-windows-v1.1.1-test.1) | 已有对应的 v1.1.1 正式版，日常使用请选择正式版。 |

[全部发布和历史版本](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases) · [小小桌宠2 详细说明](xiaoxiao2/README.md)

> 早先的小小桌宠 v1.0.x（六角色）和安卓 v0.x 发布已经下架。下方保留的是早期版本的源码说明。

## 源码与构建

Windows 客户端在 `client/`，六角色配置、成品动画和人设在 `characters/`。实际运行的引擎 JavaScript 在 `dsh-pet/lib/` 与 `dsh-pet/runtime/`，同时保留原 TypeScript 源码；直接重编原 TypeScript 会覆盖本项目已有集成改动。

安卓当前已发布版本的完整源码和成品素材在 `android/`，构建方法见 [Android BUILD](android/BUILD.md)。安卓与 Windows 分别发布和安装。

Windows 可使用 `tools/client-release/build-1.0.5.py` 配合已有 Electron 与 Node 运行环境构建。GitHub 自动生成的 Source code 是源码；直接使用请下载上面的小小桌宠2 对应平台发布包。

[完整使用步骤与常见问题](使用说明.md) · [本版动作列表](docs/RELEASE-CONTENT-1.0.5.json)

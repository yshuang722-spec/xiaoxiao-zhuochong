# 小小桌宠2

[小小桌宠](../README.md) 的第二个版本：Windows 电脑版加安卓手机版，同样基于 **[PC2005-cloud](https://github.com/PC2005-cloud)** 的 **[dsh-pet](https://github.com/PC2005-cloud/dsh-pet)** 改造，保留原 MIT 许可。

当前正式发布：**Windows v1.1.1 · Android v0.4.8 · macOS Apple Silicon v1.1.0**；共九个角色。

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

[全部发布和历史版本](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases) · [返回项目首页](../README.md)

> 早先的小小桌宠 v1.0.x（六角色）和安卓 v0.x 发布已经下架。

## 九个角色

蓝毛小女仆、橙毛大小姐、黄毛该溜子、白毛小龙娘、黑毛小狐狸、奶茶千金、北美大豆包、豆小妹、中二少女。

## Windows v1.1.1 的变化

- 改进桌宠轮廓碰撞和 Windows 飞行，修复提前弹开、双向高速漏撞，以及抓停和窗口重载后的状态异常。
- Android 本次没有更新。

## v1.1.0 / 手机 v0.4.8 的变化

- 新角色：**中二少女**。
- 电脑版角色卡可以**直接用鼠标按住拖动换位**，其他卡片顺滑让位；窗口放大后一排放三张卡。
- 每个角色新增**动作分类**（待机、转向、拖拽、点击回应）和**轮播编排**，在角色卡里设置。
- 「查看动作」里点任何一个动作，桌面上的角色马上演给你看。
- 鼠标移到角色卡上播放待机动画时，放大幅度调小，不再切掉头部。
- 「添加角色」先弹出说明，讲清楚角色文件夹要怎么准备、需要哪些文件。
- 北美大豆包、豆小妹的动画首帧重新对齐；中二少女的睡在月亮上去掉了灰边。
- 手机版：**长按角色卡直接拖动换位**；贴边后第一次点击招手，**两秒内**再点一次才恢复，超时回到待命，避免误触；新增动作分类和轮播编排界面。

## 目录

- `client/`：电脑版控制界面和服务（Electron）。
- `engine-patch/`：对引擎的三处修改，替换安装目录 `resources/engine/` 下的同名文件：
  - `sprite.js` → `runtime/electron-helper/sprite.js`（拖动放置位置）
  - `canvas-layout.js` → `runtime/electron-helper/canvas-layout.js`（画布对齐）
  - `standalone.js` → `lib/standalone.js`（动作分类的读写接口）
- `android/`：手机版源码（不含角色视频素材），构建方法见 [android/BUILD.md](android/BUILD.md)。

安装包里的引擎和角色动画不放在仓库中，请从发布页下载。

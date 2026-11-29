# 手机版构建

请使用当前分支 `xiaoxiao2/android/` 下的 `src/`、`res/` 和 `AndroidManifest.xml`。角色视频和 `catalog.json` 不在当前分支，需从[发布页](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-v1.1.0)下载 `xiaoxiao2-android-v0.4.8-source.zip`，按同页的 `SHA256.txt` 校验后，**只复制解压后的 `assets/`** 到当前工程。不要拿旧 ZIP 的代码或清单覆盖当前分支，否则不会包含本机 API 适配。

需要 Android SDK（build-tools 36、android-34 平台）和 JDK 17。步骤：

1. `aapt package -f -m -J gen -M AndroidManifest.xml -I android.jar -S res` 生成 R。
2. `javac -encoding UTF-8 -source 8 -target 8 -classpath android.jar` 编译 `src` 和 `gen`。
3. `d8 --lib android.jar --min-api 26` 转成 `classes.dex`。
4. `aapt package -f -M AndroidManifest.xml -I android.jar -A assets -S res -0 mp4 -F unsigned.apk`，再 `aapt add unsigned.apk classes.dex`。
5. `zipalign -f 4` 对齐，用你自己的密钥 `apksigner sign` 签名。

如需与正式版并排安装，保持第 1 步生成 `R` 时的源码命名空间不变，仅在第 4 步打包 APK 时加上 `--rename-manifest-package com.xiaoxiao2.pet.localapitest`，用醒目的测试版名称和单独的测试密钥签名。正式 v0.4.8 APK 的应用 ID 是 `com.xiaoxiao2.pet.mobile`，与源码清单里的资源命名空间不同；上述测试包不用于覆盖正式版。

视频资源不要压缩（`-0 mp4`），否则播放器无法按偏移读取。角色素材格式和贴边停靠素材的做法见 `src/com/xiaoxiao/pet/Data.java` 与 catalog 里的 `dock` / `dockWave` 字段（贴边两段点击用 `dockWave2` / `dockHold`）。

## 本机 AI（OpenAI 兼容接口）

- 先在同一台手机上启动本地模型服务，再到「设置 → AI 接口设置」填写 `http://127.0.0.1:8080/v1` 或 `http://localhost:8080/v1`。`8080` 是示例，请用服务实际监听的端口；模型名请填 `GET /v1/models` 返回的 `data[].id`。两种地址都直连本机 IPv4 回环；其他主机（含局域网地址）仍须 HTTPS。
- 默认请求头是 `Authorization: Bearer <Key>`。仅在服务明确要求时开启「使用 api-key 请求头」。本机服务没有鉴权时可以留空；切换协议、主机或端口不会沿用旧 Key。
- 先点「测试连接」确认收到文本回复，再保存并打开任一角色对话。若本机服务返回 401，检查 Key 及所选的请求头。
- 如服务启动失败，先确认监听端口没有被占用。若在小米 HyperOS 上分屏能聊、切到全屏却超时，可尝试仅将 ServLlama 的应用省电策略设为「无限制」。这个设置可能增加耗电。小米 13 已用 ServLlama + Qwen2.5 0.5B Q4_0 真机验证全屏角色对话；未验证 Gemma、锁屏或长时间待机。
- 在 JDK 17 上使用 `JSON_JAR=/绝对路径/json-20240303.jar ./tests/run-chat-api-tests.sh` 可验证地址策略、Key 隔离、模拟 HTTP 请求和 HTTPS 回归，不需要模型。此脚本不代替 Android 上的界面与真机验收。

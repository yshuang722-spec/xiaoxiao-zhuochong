# 手机版构建

这里只有源码。角色视频和 `catalog.json` 在发布页的 `xiaoxiao2-android-v0.4.8-source.zip` 里（解压后是完整工程：`AndroidManifest.xml`、`res/`、`src/`、`assets/`），想自己构建的话用那个包最省事。

需要 Android SDK（build-tools 36、android-34 平台）和 JDK 17。步骤：

1. `aapt package -f -m -J gen -M AndroidManifest.xml -I android.jar -S res` 生成 R。
2. `javac -encoding UTF-8 -source 8 -target 8 -classpath android.jar` 编译 `src` 和 `gen`。
3. `d8 --lib android.jar --min-api 26` 转成 `classes.dex`。
4. `aapt package -f -M AndroidManifest.xml -I android.jar -A assets -S res -0 mp4 -F unsigned.apk`，再 `aapt add unsigned.apk classes.dex`。
5. `zipalign -f 4` 对齐，用你自己的密钥 `apksigner sign` 签名。

视频资源不要压缩（`-0 mp4`），否则播放器无法按偏移读取。角色素材格式和贴边停靠素材的做法见 `src/com/xiaoxiao/pet/Data.java` 与 catalog 里的 `dock` / `dockWave` 字段（贴边两段点击用 `dockWave2` / `dockHold`）。

## 本机 AI（OpenAI 兼容接口）

- 在「设置 → AI 接口设置」填写 `http://127.0.0.1:8080/v1` 或 `http://localhost:8080/v1` 和服务显示的模型名。两种写法都直连本机 IPv4 回环；服务须在同一台设备上监听该端口。其他主机（含局域网地址）仍须 HTTPS。
- 默认请求头是 `Authorization: Bearer <Key>`。仅在服务明确要求时开启「使用 api-key 请求头」。本机服务没有鉴权时可以留空；切换协议、主机或端口不会沿用旧 Key。
- 先点「测试连接」确认收到文本回复，再保存并打开任一角色对话。若本机服务返回 401，检查 Key 及所选的请求头。
- 在 JDK 17 上使用 `JSON_JAR=/绝对路径/json-20240303.jar ./tests/run-chat-api-tests.sh` 可验证地址策略、Key 隔离、模拟 HTTP 请求和 HTTPS 回归，不需要模型。此脚本不代替 Android 上的界面与真机验收。

# Windows 轮廓碰撞与飞行修正版

以公开 **小小桌宠2 Windows v1.1.0** 完整安装包的引擎文件为基线。移植思路来自 [PR #2](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/pull/2)，感谢 [psun7462](https://github.com/psun7462)。沿用仓库 MIT 许可。原 PR 的二进制未纳入本目录。

- 根据可见轮廓计算碰撞，按两边实际采样时间对齐轨迹，避免快速交叉和帧迟到时漏撞。
- 兼容旧资源服务器：轮廓不可读取时仍播放，并退回原版碰撞框。
- 在支持的 Windows 100% 线性坐标路径上从源码构建原生辅助程序；其他路径仍使用 Electron 移动窗口。
- 按角色可见顶部触顶，处理抓停、窗口重载与显示器原点变化。

## 在独立构建目录使用

从 [v1.1.0 发布页](https://github.com/yshuang722-spec/xiaoxiao-zhuochong/releases/tag/xiaoxiao2-v1.1.0) 取完整安装包（安装包 SHA-256 为 `d056b641a1816b117112b644735befa38af3826aff586dde9062ee4746c2fe85`）。先在构建环境取得其 `resources/engine/runtime/electron-helper` 目录，不要把正在运行的安装目录作为输出。需要 Python 3.9+、Node.js 及 Windows C# 编译器。

```powershell
python apply.py X:\release\resources\engine\runtime\electron-helper X:\test\electron-helper
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /optimize+ /target:winexe /out:X:\test\electron-helper\flight-presenter.exe X:\test\electron-helper\flight-presenter.cs
node --test X:\test\electron-helper\collision-original.test.cjs X:\test\electron-helper\collision-relative.test.cjs
```

补丁逐文件核对基线与产物，遇到不匹配会退出，不覆盖原版。这个目录是源码构建方案，不是覆盖安装包；自定义引擎应单独移植。测试通过后，才将新目录用于自己的 Windows 构建。

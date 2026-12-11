<p align="center">
  <img src="docs/icon.png" width="112" alt="PDF to TXT batch converter 应用图标">
</p>

<h1 align="center">PDF to TXT batch converter</h1>

<p align="center">
  <b>将 PDF 文件中的文本提取为 TXT 文件——离线、批量。</b><br>
  离线 · 批量 · 后台运行 · 11 种语言
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

**PDF → TXT** 是一款 Android 应用，可提取 PDF 文件中嵌入的文本，并保存为 UTF-8 编码的 `.txt` 文件——可一次处理单个文件、多个文件或整个文件夹（包括子文件夹）。所有操作都在设备上完成：本应用没有网络访问权限。

**下载：** APK 位于[发布页面](../../releases/latest)。需要 Android 7.0 或更高版本。

## 截图

| 主界面 | 正在转换 | 设置 |
|---|---|---|
| <img src="docs/screenshots/zh/1-main.png" width="260" alt="主界面"> | <img src="docs/screenshots/zh/2-progress.png" width="260" alt="正在转换"> | <img src="docs/screenshots/zh/3-settings.png" width="260" alt="设置"> |

## 功能

- 选择 PDF 文件或输入文件夹（包括子文件夹）以及输出文件夹。
- 绝不覆盖已有文件：`报告.txt` 会变成 `报告 (2).txt`。
- **进度条**显示百分比、已用时间和预计剩余时间；处理大型 PDF 时进度也会逐页前进。
- **后台运行**：通知会显示进度和剩余时间，并提供取消按钮。在 Android 15 及以上版本，系统每天最多允许 6 小时；达到上限时会正常结束并给出提示。
- **取消**会在两页之间停止；**重置**清除所有输入和结果；**退出**关闭应用。
- **11 种界面语言**：英语、德语、普通话（中文）、印地语、西班牙语、法语、阿拉伯语（从右到左）、孟加拉语、葡萄牙语、俄语和乌尔都语。首次启动时选择语言，之后可在设置中更改。
- **调试日志**为 `.txt` 文件（菜单 ⋮ → 调试日志）：可查看、分享、保存或删除。

纯图像扫描件不含嵌入文本，需要 OCR，应用会如实提示。受密码保护的 PDF 没有密码无法读取。

## 隐私

- 没有网络权限，没有统计，没有广告，无需账户。
- 文件通过 Android 的文件选择器（存储访问框架）打开；应用不会请求访问整个存储空间。
- 调试日志保存在应用的私有存储中，只有在你分享或保存时才会离开设备。应用备份已关闭。

## 调试日志

日志有助于查找错误。安装后的前 24 小时内会自动记录，之后只在每次启动应用后的第一分钟内记录。在**设置 → 调试日志**中，你可以

- 立即开启记录（直到退出应用），
- 设置每次启动后记录的分钟数，或始终记录，
- 打开日志并查看、分享、保存或删除。

## 权限

| 权限 | 用途 |
|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | 应用在后台时继续转换 |
| `POST_NOTIFICATIONS` | 在通知中显示进度和取消按钮（可选） |
| `WAKE_LOCK` | 转换期间保持处理器唤醒 |

## 校验下载

发布页面上的 `SHA256SUMS.txt` 包含 APK 的 SHA-256 校验和。APK 使用以下证书签名（SHA-256 指纹）：

```
5C:FF:F7:5F:9D:D8:99:DF:5D:AB:B5:5E:80:EA:E6:4B:3B:22:79:4C:35:B9:81:E7:2D:8B:68:DB:F2:51:0F:BE
```

## 从源码构建

1. 在 Android Studio 中打开文件夹（**File → Open**）。Gradle Wrapper 8.11.1、Android Gradle Plugin 8.9.2、JDK 17 或更高版本、Android SDK 35。
2. 选择构建变体 `githubDebug` 并点击 **Run ▶**，或在终端中运行：
   ```
   ./gradlew assembleGithubDebug
   ```
3. 如需签名的发布版本，请在项目文件夹中创建 `github-signing.properties` 文件（Git 会忽略），填写 `storeFile`、`storePassword`、`keyAlias` 和 `keyPassword`，然后运行 `./gradlew assembleGithubRelease`。
4. 测试：`./gradlew testGithubDebugUnitTest`（单元测试，以及使用 Robolectric 的界面和 PDF 检查）。

技术：Java、Android 框架视图（不使用 AndroidX）、PdfBox-Android；`minSdk 24`，`targetSdk 35`。

## 许可证

Apache License 2.0——见 [LICENSE](LICENSE)。

第三方组件：[PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0（Apache License 2.0），其中包含 Bouncy Castle（MIT 风格的 Bouncy Castle 许可证）。

---

*本页翻译借助 AI 完成。*

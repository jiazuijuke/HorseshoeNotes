<p align="center">
  <img src="docs/showcase/brand.png" width="104" height="104" alt="马蹄铁笔记图标，蓝天下的骑手与金色麦穗">
</p>

<h1 align="center">马蹄铁笔记 · HorseshoeNotes</h1>

<p align="center">
  摘下喜欢的句子，记住当时的想法。想读两句时，滑一滑就能重逢。
</p>

<p align="center">
  <a href="https://github.com/jiazuijuke/HorseshoeNotes/releases"><img src="docs/showcase/version.svg" alt="版本 v1.5.2"></a>
  <img src="docs/showcase/android.svg" alt="Android 8.0 及以上">
  <a href="LICENSE"><img src="docs/showcase/license.svg" alt="MIT 许可"></a>
</p>

<p align="center">
  <strong><a href="https://github.com/jiazuijuke/HorseshoeNotes/releases">↓ 获取 Android 安装包</a></strong>
  · <a href="docs/03-使用说明.md">使用说明</a>
  · <a href="DISCLAIMER.md">数据与备份风险</a>
</p>

![实机界面，从左到右依次为摘录与想法、随机漫游、按花数排列的落花榜](docs/showcase/tour.png)

*实机截图节选。各页使用不同笔记演示，部分界面文字可能因版本而异。*

## 1. 安装到手机

马蹄铁笔记是一款免费的安卓摘录本。无需注册，离线就能记录、搜索和重读。笔记保存在本机，系统备份取决于设备设置。

1. 打开 [Releases 版本列表](https://github.com/jiazuijuke/HorseshoeNotes/releases)，找到 **v1.5.2**，展开 **Assets**。
2. 选择 **HorseshoeNotes-v1.5.2-Android-universal.apk**（约 1.64 MiB）。这是手机安装包，源码 ZIP 仅供开发者使用。
3. 一并下载 `SHA256SUMS.txt`，按[使用说明](docs/03-使用说明.md)核对文件，再在手机上打开 APK 安装。

若列表中没有该版本的 APK，请等待正式发布。已安装旧版的朋友，请先保留旧版，按下方迁移步骤操作。

## 2. 从摘下一句到再读一次

**先收好。** 在「笔记」页点 ＋，写下“雨停了，水洼里还亮着一小块月亮。”在「想法」里写“下次散步，记得低头看看。”点「收好」。赶时间时只写正文也能保存。

**还记得一点线索？** 在笔记页搜“散步”，就能找回刚才那句写月亮的话。搜索会同时查找正文、出处、作者和想法。每条笔记还能选一个分类、加最多三个标签。

**想随机读两句？** 打开「漫游」，左右滑动卡片，点开读全文。刚收好的句子没出现时，检查范围并点刷新。

| 今天想怎么读 | 操作 | 会看到什么 |
| --- | --- | --- |
| 随手翻一张 | 选「全部 → 随缘」 | 随机出现一条摘录，写过的想法也会一起显示 |
| 在不同主题之间跳着读 | 选「全部 → 移景」 | 相邻两张来自不同分类，只有一个分类时自动用随缘 |
| 重温某本书或某个话题 | 点「范围」，选分类或标签 | 只翻看这一组笔记 |

### 给喜欢的句子送花

在漫游卡片右下角，或下图详情页左下角，点一下小花。再打开底部的「落花榜」，就能按收到的花数从多到少重读。点榜单里的句子可以查看全文。

![实机演示，详情页左下角小花亮起，表示这次已送花](docs/showcase/flower.png)

## 3. 备份和换机

进入「管理 → 备份与恢复」。旧版和本版（`com.jiazui.horseshoenotes`）可以分别保留，笔记不会自动迁移。

![实机演示，在备份与恢复页面先导出 JSON，换机后选择备份并合并导入](docs/showcase/backup.png)

1. 在旧版点「导出备份（JSON）」，保存到可信位置，确认文件存在且非空，再传到新设备。
2. 在新版点「导入备份」，选取文件后点「合并导入」。创建时间和正文都相同的笔记会跳过。
3. 核对笔记数量、想法、分类、标签和花数，重启复查后再考虑清理旧版。

> **请保管好明文 JSON。** 覆盖导入会先清空当前数据，无法撤销。请先另存一份备份。详见[免责声明](DISCLAIMER.md)。

## 4. 自行构建

<details>
<summary>开发者展开查看构建环境和命令</summary>

进入 `ShiGuangNotes`，准备 JDK 17、Android SDK 34 和 Build Tools 34.0.0，配置 ANDROID_HOME。项目使用 Gradle 8.7，首次构建需下载依赖。Windows 下执行

~~~powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
~~~

macOS / Linux 上使用 `./gradlew`。产物位于 `app/build/outputs/apk/` 对应目录。release 启用 R8，生成未签名 APK，分发前需自行对齐和签名。请将密钥留在仓库外。自签包不能直接覆盖其他签名的同包名应用。

</details>

## 5. 许可与反馈

原创代码及随附应用图标采用 [MIT](LICENSE)。依赖和构建工具见 [第三方说明](THIRD_PARTY.md)。反馈请附系统版本、应用版本和脱敏后的操作步骤。作者 假醉 · 小红书号 2914963372。

## 6. 更新日志

### v1.5.2 · 版本号 8

独立包名和签名，文件分享适配新包名。更新作者卡片，支持复制小红书号，补充明文备份提醒。

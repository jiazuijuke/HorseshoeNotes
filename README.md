# 马蹄铁笔记

**Android · v1.5.2 · MIT**　把喜欢的句子和当时的想法放在一起，想读的时候随机翻一张。

## 1. 先收一句

在「笔记」点 ＋，只写正文也能收好。试试写下“雨停了，水洼里还亮着一小块月亮。”再给它留一句想法。

## 2. 再遇见它

- 在「漫游」左右滑动。选「全部」时可以用「随缘」随机翻看，或用「移景」在不同分类之间切换。
- 再读时喜欢，就给它送朵花。「落花榜」按收到的花数排列。
- 无需登录。通过系统分享和文件选择器自行备份与恢复。

## 3. 使用与迁移

[使用说明](docs/03-使用说明.md) · [免责声明与备份风险](DISCLAIMER.md)

版本标签 `v1.5.2`，Android 通用包 `HorseshoeNotes-v1.5.2-Android-universal.apk`。独立版包名为 `com.jiazui.horseshoenotes`。旧版数据不会自动转入。请保留旧版，导出 JSON，再到新版选择「合并导入」。请勿向反馈渠道发送笔记或备份。

## 4. 自行构建

进入 `ShiGuangNotes`，准备 JDK 17、Android SDK 34 和 Build Tools 34.0.0，配置 ANDROID_HOME。项目使用 Gradle 8.7，首次构建需下载依赖。Windows 下执行

~~~powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
~~~

macOS / Linux 上使用 `./gradlew`。产物位于 `app/build/outputs/apk/` 对应目录。release 启用 R8，生成未签名 APK，分发前需自行对齐和签名。请将密钥留在仓库外。自签包不能直接覆盖其他签名的同包名应用。

## 5. 许可与反馈

原创代码及随附应用图标采用 [MIT](LICENSE)。依赖和构建工具见 [第三方说明](THIRD_PARTY.md)。反馈请附系统版本、应用版本和脱敏后的操作步骤。作者 假醉 · 小红书号 2914963372。

## 6. 更新日志

### v1.5.2 · 版本号 8

独立包名和签名，文件分享适配新包名。更新作者卡片，支持复制小红书号，补充明文备份提醒。

# 鹿角快递 | Antler Post

**八扇窗，八个声部。你沿哪条路送礼，谁就先开口唱歌。**

PICO Space Program 中国区 · Spatial 空间应用创作 · Android Spatial / 游戏。比赛版 0.9.0（versionCode 9），包名 `art.yuletide.antlerpost`。工程根目录就是 Gradle 根目录。本仓库只包含 PICO 原生版，运行不依赖网页、在线服务、游戏账号、外置素材或 API 密钥。

## 一局怎么玩

1. 面向前方平视启动，等雪橇就位。手柄指向礼盒，按住拖向下方再松开。轻拉投近处，用力些投远处。也能点雪屋指定一户，或点礼盒自动送下一户。雪橇两侧的箭头可以换站。
2. 每户有自己的乐器。送出两份后，左右鹿角各快速拨一枚回礼，听两扇窗呼应，看星光相遇。也可以点下方金色「回信柜」，打开「双音雪花」，左右各选一件乐器，点「合奏」。窗口会收起，声音从场景中传回。
3. 回信柜里的暗窗可以寄礼物，亮窗可以重听。回听不会把同一户计为两次。试着把礼物投向桥上的兔子，看看它会回什么。
4. 点亮八户，等金色回礼到达，点开或拉开蝴蝶结。听八户按寄送顺序接奏。曲终拖动小树摆放，点树重听，碰红鼻子开新局。退出使用系统的应用管理。单局进度仅保存在运行中，重开进程会回到新局。

## 构建和安装

推荐 JDK 17，Android SDK Platform 35、Build Tools 35，Gradle Wrapper 8.13、AGP 8.13.2、Kotlin 2.1.20、PICO Spatial SDK BOM 6.3.4。设置 ANDROID_HOME。首次构建需要访问 Gradle、Google、Maven Central 和 Volcengine 依赖仓库。已缓存时可附加 --offline。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n art.yuletide.antlerpost/.platform.LaunchActivity
```

仅连接一台目标设备，或在 adb 命令里指定设备序列号。目标为 PICO OS 6 / Space Pro 或对应 PICO 模拟器，arm64-v8a，minSdk 与 targetSdk 均为 35。普通 Android 手机无法提供运行所需的空间服务。评测 APK 为开发签名 debug 版。release 产物未签名，工程不含个人签名材料。更换签名时请使用独立测试设备或相同签名版本，避免覆盖其他安装。

## 维护地图

源码位于 app/src/main/java/art/yuletide/antlerpost，单元测试位于 app/src/test。

| 入口 | 责任 |
| --- | --- |
| Main.kt、content/HomeStage.kt | 空间舞台、两扇窗口、头部定位、逐帧同步、前后台与资源释放 |
| content/DeliveryHands.kt | 左右手直接捏合、控制器射线、跟踪丢失时的操作取消 |
| content/Desk.kt、play/Dispatch.kt | 回信柜和选音窗。只向主场景发送户号，窗口关闭后再次检验是否可演奏 |
| play/Post.kt、play/Town.kt | 投递、命中、回礼、重玩、住户和节拍。第一次点亮的顺序决定演奏分配 |
| play/ChimeRail.kt、play/StarChoir.kt | 鹿角键位左右交替，双音判定和空中回声 |
| content/SpatialScore.kt、content/Chamber.kt | 游戏事件驱动的立体声混音、听者方向与播音时钟 |
| app/src/main/assets/toys.bin、res/raw | 已打包的程序化模型库和音频，可直接编译 |

验证改动时用两种相反的投递顺序各玩一局，检查第一声、回礼键位、双音和最终声部分配。更换地址需要一并检查 Desk.kt 的住户和乐器表、Post.kt 的顺序以及对应的音频。空间窗口不复制进度，收起窗口不会重置游戏。

## 版本与来源

* baseline-0.8.0 为从原生工程归档重新导入的对照版本，已具备八户投递、鹿角琴和结局。原压缩包 SHA-256 为 `6b3f8b4a6c08f976ea3214fa9fa089fe3a99a02184502636f7af4c363b9a228a`。
* 0.9.0 新增两扇可独立收起的空间窗口、按户投递与回放入口、免快速连拨的双音合奏、状态防护和回归测试。用 `git diff baseline-0.8.0 HEAD -- app/src` 核验。
* 单局中读取头部姿态和手关节用于场景定位、交互与立体声方位。应用不要求注册、不上传姿态或录音，不接入广告或第三方分析。调试构建会向本机日志输出进度、音频事件与耗时。素材来源见 [CREDITS.md](CREDITS.md)。

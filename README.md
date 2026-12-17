# 鹿角快递 | Antler Post

**第一份礼物选领奏，最后一份改写夜空。**

参加「圣诞空间奇境」征集赛

Android Spatial / 游戏 · 0.10.0（versionCode 10）· `art.yuletide.antlerpost`。根目录是完整的 Gradle 工程。运行时无需网络、登录、外置资源或密钥。

## 第一次坐上雪橇

1. 面向前方平视启动，等雪橇就位。用手柄指向礼盒，按住向下拉，松开投出。轻拉投近处，用力些投远处。也可点雪屋选收件人，或轻点红礼盒自动送下一户。用雪橇两侧箭头换站。
2. 一扇窗对应一件乐器。第一户领奏，后续按投递顺序加入。点下方金色「回信柜」可以把礼物寄给暗窗，也可以重听亮窗。试试故意把礼物扔向桥上的兔子。
3. 点亮两户后，左右鹿角各快拨一枚回礼，星光会在空中相遇。也可打开「回信柜」里的「双音雪花」，左右各选一件乐器，点「合奏」。送完前后都可以试。开演前拨足四音（或合奏两次），最后四次选窗会在尾声化成四点灯光和一小段回信，节奏收进末尾和弦。
4. 八户都亮时，拆开金色回礼。看灯从窗边升起，听八件乐器接奏。乐声停后可摆放小树、点树再听，或碰驯鹿红鼻子重开。通过系统的应用管理退出。

## 再玩半分钟

在「回信柜」里选「重寄三份」，保留五扇亮窗和原领奏。把三户中的任意一户留到最后。自动投递会尽量为你留下一枚还没收过的邮戳，手动选窗优先。

| 最后一户 | 终曲 | 看哪儿 |
| --- | --- | --- |
| 圣诞玩具坊、小熊糖果铺 | 炉边合唱 | 熟悉的旋律收束时，灯火绕着树向上走 |
| 企鹅冰鞋铺、猫头鹰观星台、猫咪星灯铺 | 极光来信 | 先听一个空拍，再看高音撑开八瓣冰晶 |
| 姜饼烤坊、雪兔邮局、狐狸制琴坊 | 午夜列车 | 切分节奏接管旋律，循着灯轨找穿过夜空的火车 |

集齐三枚邮戳后，「换首曲」可以让同一组乐手轮换结尾。此后只点红礼盒自动投递也会轮到三种结尾。完整重开仍能换领奏。退出进程只保留本机已收集的三枚邮戳状态，投递进度和四音不会保留。当前版本以手柄为优先体验，在模拟器中验证过流程。使用渐进式舞台，默认沉浸度 100%，可调至 35%。手部追踪、环境融合、空间音频定位及长时间佩戴舒适度仍需真机复核。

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
| play/Finale.kt、play/Signature.kt | 终曲分组、三份重寄、四音回信的编码与节奏 |
| play/MusicSky.kt、play/SnowConcert.kt | 器乐与分频光效、冰晶、树灯和空中列车 |
| play/AltMusic.kt、content/MusicBank.kt | 编配的节拍与包络、音频资源明细 |
| app/src/main/assets/toys.bin、res/raw | 已打包的程序化模型库和音频，可直接编译 |

验证改动时用两种相反的投递顺序各玩一局，检查第一声、回礼键位、双音和最终声部分配。更换地址需要一并检查 Desk.kt 的住户和乐器表、Post.kt 的顺序以及对应的音频。空间窗口不复制进度，收起窗口不会重置游戏。

## 版本与来源

* baseline-0.8.0 为从原生工程归档重新导入的对照版本，已具备八户投递、鹿角琴和结局。原压缩包 SHA-256 为 `6b3f8b4a6c08f976ea3214fa9fa089fe3a99a02184502636f7af4c363b9a228a`。
* 0.9.0 新增两扇可独立收起的空间窗口、按户投递与回放入口、免快速连拨的双音合奏、状态防护和回归测试。用 `git diff baseline-0.8.0 HEAD -- app/src` 核验。
* 0.10.0 增加三种声画结尾、可收集的邮戳、局部重玩与四音回信。上一版提交为 `f5e4e6b`。
* 单局中读取头部姿态和手关节用于场景定位、交互与立体声方位。应用不要求注册、不上传姿态或录音，不接入广告或第三方分析。调试构建会向本机日志输出进度、音频事件与耗时。素材来源见 [CREDITS.md](CREDITS.md)。

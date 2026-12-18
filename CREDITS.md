# 鹿角快递 · 制作记录

* 雪橇、驯鹿、雪屋、住客、火车、琴键、礼物、邮戳、冰晶与星光装饰由本项目程序化建模与动画系统制作。图标取自本项目小鹿和礼盒造型。原生场景不需要网页的远景图。
* 终曲以传统节日曲调 *We Wish You a Merry Christmas* 为基础，按八户设计器乐编配、分句及回应。[旋律核对参考](https://playinstrumentsonline.com/songs/we-wish-you-a-merry-christmas)。保留传统主题，「午夜列车」与「极光来信」后四小节另作新旋律、配器与应答。四音回信来自玩家本局的按键顺序。游戏没有使用第三方成曲录音。
* 音色采样来自两个 CC0 取样库。63 个来自 [VSCO 2 Community Edition](https://github.com/sgossner/VSCO-2-CE/tree/440300901dfe9275fd84e0b7763af1f8443ae62e)，6 个来自 [Versilian Community Sample Library](https://github.com/sgossner/VCSL/tree/c1ea7bcc3c7309650ab0da9d15c9cd1fbc4a4c7e)。[逐项来源](samples.json)列有仓库、提交、路径与 Git 对象校验值。感谢 Versilian Studios、Sam Gossner、Simon Dalzell / Ivy Audio、Elan Hickler 及其他贡献者。
* 原生开发使用 PICO CLI、Android Spatial SDK、Kotlin、Jetpack Compose 与 Gradle。开发、调试和整理材料使用 OpenAI Codex 辅助。依赖版本及仓库见 gradle/libs.versions.toml 和 settings.gradle.kts。各依赖和第三方素材遵循各自的许可条款。

* 0.11.0 的三种邮票、五位动物朋友的头像与合影均为本项目原创的程序化矢量插画，运行时读取随包 PNG。伴舞复用本项目三维角色骨架和零件，按每局已收集的角色现场编排。

* 0.12.0 的邮局小调、八户寄语、玩具动画和指路星由本项目制作。回信使用现有音色和玩家点按的音高与间隔。雪地反光取自同一雪镇模型和原有灯位，在制作时离线计算，演出时由乐句、乐器和终曲驱动局部光色。

* 0.13.0 的三张纪念照与六枚动物头像使用项目的立体模型单独摆姿势、布光和渲染，随包保存为 WebP。邮局的抽屉、礼盒、相机和桌面小剧场由本项目建模。快门音由程序合成，不请求设备摄像头、麦克风和相册权限。

* 0.13.1 的屋顶预告沿用雪镇的小树、列车、冰晶和飞信模型。开场回信沿用游戏内音色与玩家保存的简短节奏。

* 0.14.0 的角色表情、六件挂饰、屋顶合奏、八束窗光和拆盒动作均在本项目中制作。回礼与挂饰使用项目的立体模型、程序动画和既有音色，未引入外部游戏的画面、模型或音频。
* 0.14.1 的眼神、耳尖、蹄子和鼻尖小雪星均由项目内的模型和动作程序驱动。喷嚏沿用雪镇的音色。

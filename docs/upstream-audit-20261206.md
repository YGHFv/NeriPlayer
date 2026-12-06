# 上游逐提交合并审计（2026-12-06）

本次保留 `master` 原有功能及提交历史，将上游 `cwuom/NeriPlayer` 的固定目标
`13a2b4b05d67bd6d49e241db98cfb8b295c4d35a` 逐个以独立 merge commit 合入。
合并前分支头为 `fd7fdb757`，备份分支为 `backup/pre-upstream-audit-20261206`。
共同祖先为 `a7debf9a15043fb72073cf137fe5c6b7bab72a53`。

## 集成原则与处理

- 保留 QQ 音乐登录（QQ / 微信扫码、网页 Cookie）、推荐、搜索、歌单、歌词、播放、音质、下载和跨源回退。
- 接受上游播放器及下载器的拆分结构，将分支逻辑迁入新 owner / resolver；删除已经迁移的旧扩展，避免重复符号。
- QQ 音质写入启动快照、移动数据偏好、缓存键、一起听共享音源，并接入新的设置观察器。
- QQ 下载保留登录请求头、候选 CDN 地址切换及暂存文件重置，并兼容上游范围下载、空间检查、取消和持久化恢复。
- QQ 首页模块接入排序与可见性；QQ 曲库保留选择状态恢复、歌单导航与新标签排序；国际版仍按其独立首页配置显示。
- QQ 搜索保留账号身份、歌曲及媒体 ID、分页后端固定，增加网页 musicu 身份及旧 CGI 回退；429 立即停止，网络及 5xx 有限重试。
- 保留本仓库四 ABI 自动签名发布，更新源与滚动 CI、Nightly 仓库改为 `YGHFv/NeriPlayer`，补传 `KEY_ALIAS`。
- 拆分新增长函数；签名变化只迁移原函数基线键，长度预算保持或收紧，不提高质量阈值。
- 原有 `.codex-*.png` 和窗口 XML 为用户工作区文件，不纳入集成提交。

## 验证

### 历史与功能保留

- 核对全部 151 行映射：每个合并提交均以对应的上游提交为第二父提交，未将多笔上游修改压成一个提交。
- 原分支备份和上游目标均为整合后分支的祖先；`HEAD..13a2b4b05` 提交数为 0，无未解决冲突。
- 合并前 35 个 QQ Music 主代码及测试 Kotlin 路径全部保留（其中主代码 23 个），并检查新 owner、设置、页面与下载入口的接线。
- 本次只完成本地整合与提交，没有推送或触发远端发布。

### JVM 测试与构建

应用及 14 个库模块共 **18,455 项测试通过，失败 0**：

| 模块 | 测试数 |
| --- | ---: |
| app | 4,677 |
| common | 138 |
| network | 64 |
| model | 166 |
| database | 75 |
| playback:logic | 494 |
| playback:runtime | 3,098 |
| download:logic | 227 |
| download:runtime | 2,961 |
| lyrics | 212 |
| platform | 1,710 |
| local | 2,827 |
| sync | 1,054 |
| listentogether | 477 |
| ltwlan | 275 |

- `:app:assembleDebug` 成功，当前集成代码及其单测均编译通过。
- `verifyModularization` 聚合门禁成功（5 分 53 秒）：覆盖率数据完整性、CRAP、应用与全部 15 个归属模块的 Lint、构建约定及静态预算检查通过。
- 构建约定测试另计 11 项；质量工具测试 252 项、CI 脚本测试 157 项通过。
- `:app:lintDebug` 通过：0 个错误、78 个警告、4 个提示，未通过添加抑制项隐藏问题。
- 模块边界、函数长度、领域依赖、god object、测试反射预算均通过；应用领域依赖检查为 0 个违规。
- 可维护性评分 **93.18 / 100**，高于门槛 90。
- CRAP 使用完整实际测试覆盖率：共报告 68,484 个方法，其中 17,253 个纳入门禁，**0 个超过阈值 9**。未提高阈值或缩小方法范围；QQ 搜索范围随类迁移至实际包名。

Windows 使用 JDK 21、Gradle 9.6.1 和 UTF-8 完成编译、Lint 与质量门禁。
为避免 Windows 路径、进程命令行与宿主文件系统对大规模 Robolectric/JVM 执行的影响，
测试使用 Gradle 导出的同一批字节码、完整类路径、系统属性、Mockito/JaCoCo agent，
在 WSL Ubuntu 的 JDK 21 下执行，启用 Java assertions；目录资源仍以目录形式提供。
工作区源码镜像按 Linux 检出方式规范为 LF，未改写被测逻辑或放宽断言。
应用测试分为两个互不重叠的分片（2,375 与 2,302 项），核对共 735 个唯一测试类。
等待两个 JVM 完全退出后再合并真实 JaCoCo 数据，并将各库执行数据回填 Gradle 声明的位置，
由正常的覆盖率数据完整性检查、报告及 CRAP 任务验证。
最终聚合门禁只复用这些已完成的 Android 单测执行结果，未跳过覆盖率或静态检查；
构建约定测试仍使用常规 Gradle Test 任务。

### Native host 测试

| 测试组 | 结果 |
| --- | --- |
| USB release-werror-asserts | 37 / 37 通过 |
| USB asan-ubsan | 37 / 37 通过 |
| USB tsan | 37 / 37 通过 |
| DSP none | 2 / 2 通过 |
| DSP asan-ubsan | 2 / 2 通过 |

TSan 初次使用 Clang 18 时，分配故障注入测试的全局 new/delete 与 TSan runtime 定义冲突而链接失败。
改用 CI 默认的 GCC 后完成编译，但 WSL ASLR 导致 runtime 启动报 `unexpected memory mapping`。
最终以 GCC 13.3、`setarch x86_64 -R` 在本次测试进程树内关闭 ASLR 后，完整 host runner 通过 37 项测试，
包括指纹、告警、端口和后台进程的 fail-closed 检查。未修改系统级 ASLR 设置，也未关闭 sanitizer 或删减测试。

### 验证边界与本地证据

本次未进行实体 USB DAC、Android 设备 instrumentation、在线账号登录/搜索/播放或真实签名发布验证；
自动化结果不代表这些外部环境已经实测。
详细日志和执行数据保留在本地 `.git/upstream-audit/`、各模块 `build/` 以及 `.report/usb/`，不纳入源代码提交。
关键日志为 `final-modularization.log`、`final-utf8-lint-build.log`、
`linux-tests-app-shard-0/run.log`、`linux-tests-app-shard-1/run.log`、
`verified-library-test-counts.json`、`native-tsan-no-aslr-verified.log` 和 `native-dsp-verified.log`。

## 每个上游提交对应的合并

| 序号 | 上游提交 | 本分支合并提交 | 内容 | 合并方式 |
| --- | --- | --- | --- | --- |
| 1 | `839705512` | `7185c896c` | perf(stats): use row-value comparison for keyset pagination (#636) | 自动合并；纳入集成检查 |
| 2 | `bb5df863d` | `937f43a8f` | perf(android): streamline startup and preserve theme rendering (#640) | 自动合并；纳入集成检查 |
| 3 | `1ce32a4b3` | `898f00c58` | fix(settings): 修复设置默认启动页后启动应用时需要从首页跳转到启动页 (#641) | 自动合并；纳入集成检查 |
| 4 | `a4c471ee5` | `e07e629af` | fix(download): repair Hi-Res finalization and retry progress (#642) | 自动合并；纳入集成检查 |
| 5 | `7e1b65715` | `ff983a778` | fix(backup): remove aggregate metadata size limit (#645) | 自动合并；纳入集成检查 |
| 6 | `e68362561` | `f19846cb6` | fix(sync): preserve GitHub repository creation fields (#649) | 自动合并；纳入集成检查 |
| 7 | `3df9ee49d` | `b0aeb4a48` | fix(webdav): accept legacy OpenList lock roots (#650) | 自动合并；纳入集成检查 |
| 8 | `e7210eaa5` | `2c46cb8d2` | fix(library): reduce playlist cover work on the main thread (#648) | 自动合并；纳入集成检查 |
| 9 | `ebaecd6b7` | `04f97314a` | feat(player): 支持从播放页收藏到网易云歌单 (#647) | 自动合并；纳入集成检查 |
| 10 | `dcc3edebf` | `29f58b5ce` | fix(youtube): avoid startup crash on legacy WebView (#653) | 自动合并；纳入集成检查 |
| 11 | `38fa735b1` | `78333bd56` | fix(playback): mitigate high-rate PCM underruns (#656) | 自动合并；纳入集成检查 |
| 12 | `bcc057a15` | `053f06068` | fix(icon): ship a real adaptive launcher icon with a monochrome layer for themed icons (#654) | 自动合并；纳入集成检查 |
| 13 | `bb93fa4ae` | `a57b2e612` | feat(netease): 支持云盘歌曲浏览与播放 (#655) | 自动合并；纳入集成检查 |
| 14 | `4bb75b7d0` | `8fb9c09fe` | fix(download): stream startup library snapshots and catalog backups (#667) | 自动合并；纳入集成检查 |
| 15 | `f85f45193` | `cea58477e` | fix(playback): restore overseas Bilibili CDN playback (#668) | 自动合并；纳入集成检查 |
| 16 | `59e21ed81` | `59c20be7e` | fix(local): restore metadata matching for read-only audio folders (#669) | 自动合并；纳入集成检查 |
| 17 | `c9e98d190` | `c400ea3ec` | fix(playback): reduce USB exclusive CPU overhead (#670) | 自动合并；纳入集成检查 |
| 18 | `e83a80828` | `f2be43f5f` | fix(local): authorize metadata edits for legacy audio paths (#673) | 自动合并；纳入集成检查 |
| 19 | `095268153` | `1d2abc64b` | fix(playback): keep playback running after task removal (#674) | 冲突后合并，保留本分支并迁移至新结构 |
| 20 | `1df9a8fa2` | `e2653c857` | fix(bilibili): support desktop-synced multipart favorites (#675) | 自动合并；纳入集成检查 |
| 21 | `20df99098` | `bee447a1d` | fix(bilibili): restore multipart fallback and pass dependency checks (#676) | 自动合并；纳入集成检查 |
| 22 | `7b4a47cb2` | `fc00d0e5a` | docs: rewrite wording and layout across all owned documentation (#678) | 冲突后合并，保留本分支并迁移至新结构 |
| 23 | `22f7d8fc8` | `76cb7ef67` | feat(ui): add enhanced visual effects for the clean style (#680) | 自动合并；纳入集成检查 |
| 24 | `a679dd631` | `23bfc9a20` | fix(listen-together): resolve host activity behind localized sheet context (#684) | 自动合并；纳入集成检查 |
| 25 | `9b9869f5b` | `ba9d6421e` | feat(playback): turn the Android 16 Live Update into a now-playing island (#686) | 自动合并；纳入集成检查 |
| 26 | `ae907e821` | `45d7bf340` | ci(android): tolerate emulator flakes without hiding real failures (#690) | 自动合并；纳入集成检查 |
| 27 | `8c31890bb` | `ca92578f5` | fix(playlist): prevent the Bilibili part picker from flashing (#691) | 自动合并；纳入集成检查 |
| 28 | `be41e3fe1` | `68698604c` | feat(lan): 局域网一起听 (#632) | 冲突后合并，保留本分支并迁移至新结构 |
| 29 | `fc259c33b` | `facb4ef39` | fix(ui): blur both windows behind stacked dialogs (#695) | 自动合并；纳入集成检查 |
| 30 | `5cdb585f5` | `61c65cc3a` | feat(home): 支持首页模块排序、可见性配置与榜单卡片样式 (#689) | 冲突后合并，保留本分支并迁移至新结构 |
| 31 | `69f9773e9` | `74a5118e0` | fix(playback): reduce underruns with larger audio buffers (#698) | 自动合并；纳入集成检查 |
| 32 | `496d2dcfa` | `f47008e09` | fix(car): 修复蓝牙歌词在车机上丢行与翻译开关失效 (#700) | 自动合并；纳入集成检查 |
| 33 | `f2a3cc194` | `fb085104b` | feat(onboarding): redesign first-run onboarding with a live Now Playing preview (#699) | 冲突后合并，保留本分支并迁移至新结构 |
| 34 | `47dcfbea6` | `5aac6fc42` | fix(onboarding): sync step glass opacity and drop size transform on step switch (#702) | 自动合并；纳入集成检查 |
| 35 | `c8ecee1af` | `175add33c` | fix(playback): remove duplicate icons from Live Update controls (#703) | 自动合并；纳入集成检查 |
| 36 | `5cd255695` | `d5d18539b` | feat(comment): 评论区时间坐标自动识别并点击跳转播放 (#696) | 自动合并；纳入集成检查 |
| 37 | `74a8aa3cf` | `3374d0bad` | feat(lan): synchronize playback with AudioTrack timestamps (#704) | 自动合并；纳入集成检查 |
| 38 | `b8065d1ad` | `e1961feb8` | feat(onboarding): adapt tablet onboarding and immersive now playing to orientation (#705) | 自动合并；纳入集成检查 |
| 39 | `3ba04f744` | `f94ac4adf` | perf(ui): fix Clean style scroll jank across Home, Explore, Library, and Settings (#694) | 自动合并；纳入集成检查 |
| 40 | `e12da1051` | `ef00a6c23` | feat(explore): add Bilibili song, video, and creator search (#706) | 冲突后合并，保留本分支并迁移至新结构 |
| 41 | `c396c0225` | `7e10e1c00` | fix(playback): prevent proxy-induced underruns and shorten source fallback startup (#707) | 冲突后合并，保留本分支并迁移至新结构 |
| 42 | `cfef08dd3` | `2c4485845` | docs(readme): credit HyperCeiler for the original fluid background shader (#708) | 自动合并；纳入集成检查 |
| 43 | `82a57aadb` | `007343142` | fix(onboarding): prevent tablet playback setup from crashing (#711) | 自动合并；纳入集成检查 |
| 44 | `a8eba56f0` | `7ed13c2d8` | feat(ui): redesign Material You and Clean screens across the app (#710) | 冲突后合并，保留本分支并迁移至新结构 |
| 45 | `185817a58` | `1def6cc8e` | fix(nowplaying): keep the toolbar visible on short portrait screens (#715) | 自动合并；纳入集成检查 |
| 46 | `1fb79f60c` | `9bd6511fe` | perf: cut GPU, CPU and background memory cost on low-end and Dimensity devices (#714) | 自动合并；纳入集成检查 |
| 47 | `88cf00cbc` | `679ab7daf` | feat(app): expand international discovery, network settings, and listening stats (#712) | 冲突后合并，保留本分支并迁移至新结构 |
| 48 | `2def0c954` | `919813301` | fix(ui): keep dialogs usable across themes and compact screens (#716) | 自动合并；纳入集成检查 |
| 49 | `59923e787` | `d229d3d25` | fix(sync): synchronize hourly listening totals across devices (#719) | 自动合并；纳入集成检查 |
| 50 | `6257b9871` | `bbf683596` | feat(netease): 云盘页对齐歌单详情的播放/搜索/多选交互 (#681) | 自动合并；纳入集成检查 |
| 51 | `4fc637d45` | `0e15c1213` | ci(release): publish signed nightly APKs (#721) | 冲突后合并，保留本分支并迁移至新结构 |
| 52 | `f55f95bc6` | `68d4168c5` | fix(ui): stabilize dialog sizing and emphasize Material actions (#724) | 自动合并；纳入集成检查 |
| 53 | `10f63a7ac` | `6a794c226` | chore(playlist): remove YouTube Music similar-song suggestions (#731) | 自动合并；纳入集成检查 |
| 54 | `9f788ed15` | `9bc4f4794` | feat(ui): return to tab root or top on reselect and title bar tap (#730) | 自动合并；纳入集成检查 |
| 55 | `f0411c54b` | `404be598a` | fix(auth): prevent QR login crashes during animator inflation (#733) | 自动合并；纳入集成检查 |
| 56 | `693842c8d` | `b3241b745` | feat(playback): sync listening history to NetEase and Bilibili (#732) | 冲突后合并，保留本分支并迁移至新结构 |
| 57 | `5de117ca4` | `6c65e92cc` | fix(nowplaying): raise horizontal page swipe threshold to avoid mis-touches (#736) | 自动合并；纳入集成检查 |
| 58 | `6db5ef594` | `a4a97e9c9` | fix(settings): stop advertising storage options in download subtitle (#735) | 自动合并；纳入集成检查 |
| 59 | `7fd37fffb` | `2b896a49b` | docs: update README with Trendshift badges (#739) | 冲突后合并，保留本分支并迁移至新结构 |
| 60 | `88f739a55` | `4bc6dd9cf` | fix(playback): align media notification action order with MediaSession (#734) | 自动合并；纳入集成检查 |
| 61 | `87b1117a7` | `9e6f86d6b` | ci(release): keep only the latest nightly release (#740) | 冲突后合并，保留本分支并迁移至新结构 |
| 62 | `771b6b008` | `39e50799c` | fix: avoid crashes when no document picker is available (#742) | 自动合并；纳入集成检查 |
| 63 | `7b0aec9e0` | `25adea08e` | feat(playback): add native adaptive and lossless DLNA/UPnP casting (#688) | 冲突后合并，保留本分支并迁移至新结构 |
| 64 | `7dfb558a4` | `112ad05d5` | feat: 新增网易云心动模式 (#558) | 自动合并；纳入集成检查 |
| 65 | `692fccc48` | `986363a17` | fix(home): dedupe NetEase home playlists by id (#747) | 自动合并；纳入集成检查 |
| 66 | `f18aa14e5` | `f8b40db5b` | fix(youtube): keep falling back when WEB_REMIX only misses the PO token (#743) | 冲突后合并，保留本分支并迁移至新结构 |
| 67 | `91b1379e6` | `11c668d7d` | fix(download): keep UIDT job callbacks off the main thread (#746) | 自动合并；纳入集成检查 |
| 68 | `239251159` | `e0a7aaae6` | fix(playback): fall back and prompt re-authorization when SAF grants are lost (#756) | 冲突后合并，保留本分支并迁移至新结构 |
| 69 | `6f77ad292` | `c294bfb7c` | perf(startup): add baseline and startup profiles for release (#754) | 冲突后合并，保留本分支并迁移至新结构 |
| 70 | `5537d0e3c` | `bd2e4afdc` | fix(playback): re-send Live Update posts the system dropped (#752) | 自动合并；纳入集成检查 |
| 71 | `f9b54b10a` | `f69ac7c75` | fix(playlist): stop the IME from panning the two-pane playlist page (#749) | 自动合并；纳入集成检查 |
| 72 | `9c28e7f3c` | `b10ee7911` | docs: add Turkish README translation (README_TR.md) (#758) | 自动合并；纳入集成检查 |
| 73 | `798d93239` | `9eda2adcc` | fix(player): show NetEase stream bit depth and sample rate above the progress bar (#757) | 自动合并；纳入集成检查 |
| 74 | `6bd1648b8` | `99a3f7c4c` | fix(player): merge the audio spec row into the info row below the progress bar (#762) | 自动合并；纳入集成检查 |
| 75 | `edb9f51ec` | `52452f89b` | fix(nowplaying): keep cover corners round while pressed in Clean style (#761) | 自动合并；纳入集成检查 |
| 76 | `2986103fb` | `651c9d477` | fix(lyrics): stop mixed timestamp markers from eating lyric text (#760) | 自动合并；纳入集成检查 |
| 77 | `8b19326fc` | `367d29956` | perf(playlist): reduce frame stalls when opening and scrolling song lists (#763) | 自动合并；纳入集成检查 |
| 78 | `571eb8050` | `7793713c3` | feat(lyrics): drop platform promo notices and Bilibili AI subtitle music notes (#767) | 自动合并；纳入集成检查 |
| 79 | `1ceb4af01` | `0f52e9c0e` | perf(playlist): defer favorite lookup until opening the song menu (#764) | 自动合并；纳入集成检查 |
| 80 | `dbabc311f` | `e7b0ef827` | docs(github): add AI assistance disclosure to PR template (#768) | 自动合并；纳入集成检查 |
| 81 | `2fd407855` | `335a95f1e` | feat(update): add opt-in in-app updates with delta packages and redesign About (#766) | 冲突后合并，保留本分支并迁移至新结构 |
| 82 | `651199d5e` | `a8d74a250` | fix(sleep-timer): carry rounded minutes into hours in notification countdown (#759) | 自动合并；纳入集成检查 |
| 83 | `1570292fa` | `5b44df9ba` | fix(update): stop the install confirmation crash and fix delta and settings exit regressions (#769) | 自动合并；纳入集成检查 |
| 84 | `76a855165` | `48693ad0d` | feat(playback): remember per-track loudness and add boost limit and per-source offsets (#770) | 冲突后合并，保留本分支并迁移至新结构 |
| 85 | `f1c20aae1` | `febc32ca0` | fix(ui): keep clean press highlights within surface outlines (#772) | 自动合并；纳入集成检查 |
| 86 | `2cd8dd840` | `ce11a16bb` | feat(playlist): add sorting and undoable activity history to local playlists (#771) | 自动合并；纳入集成检查 |
| 87 | `d811add2c` | `cbb643b28` | fix: harden persistence, playback, and verification gates (#773) | 自动合并；纳入集成检查 |
| 88 | `f137f1307` | `8c4509a20` | fix(playback): preserve streamed audio and improve cache reuse (#774) | 自动合并；纳入集成检查 |
| 89 | `7b0c42576` | `7e8711f90` | feat(bilibili): add Watch Later entry to the library tab (#779) | 冲突后合并，保留本分支并迁移至新结构 |
| 90 | `512cfa518` | `7e3a85d95` | fix(theme): read the system night mode first when it is on a schedule (#778) | 自动合并；纳入集成检查 |
| 91 | `e8cf59d63` | `2fae5944c` | fix(lan): stabilize synchronized playback and shared queues (#781) | 自动合并；纳入集成检查 |
| 92 | `b8855dfd3` | `7665fe0f9` | fix(widget): improve sizing and add transparent player styles (#782) | 自动合并；纳入集成检查 |
| 93 | `d6b66bd24` | `871a621d3` | fix(download): release a finished full-delete fence without a restart (#797) | 自动合并；纳入集成检查 |
| 94 | `47b294e6a` | `ca06338a6` | refactor: improve maintainability across playback, native, downloads and quality gates (#795) | 冲突后合并，保留本分支并迁移至新结构 |
| 95 | `c04699b1e` | `d7ac2bcb5` | fix(nowplaying): keep monochrome ink for progress bar and active controls (#799) | 自动合并；纳入集成检查 |
| 96 | `7dde992cf` | `f4f034b06` | feat(stats): read calendar listening reports from a single snapshot (#798) | 自动合并；纳入集成检查 |
| 97 | `acd01c12f` | `86b2d073d` | fix: make advanced lyrics and immersive mode toggles work in tablet landscape (#800) | 自动合并；纳入集成检查 |
| 98 | `9799a4f0c` | `7aceee533` | refactor(playback): split PlayerManager into owners and add a god object budget (#804) | 冲突后合并，保留本分支并迁移至新结构 |
| 99 | `2690ed4e8` | `166eb24d9` | fix(download): stop batch progress from sticking after failed members (#802) | 自动合并；纳入集成检查 |
| 100 | `57a498b10` | `6dd17bea4` | ci: retry infrastructure flakes so correct changes pass on the first run (#807) | 冲突后合并，保留本分支并迁移至新结构 |
| 101 | `1715a8b0e` | `f77511efc` | refactor(download): move stalled batch settlement into an owner (#808) | 自动合并；纳入集成检查 |
| 102 | `3b612fce6` | `e73ee7068` | fix(lyrics): center header cover on the title block (#805) | 自动合并；纳入集成检查 |
| 103 | `362fb1ce6` | `d96387676` | feat(lyrics): rework floating lyrics settings with an on-screen position editor (#803) | 自动合并；纳入集成检查 |
| 104 | `cc5accdff` | `d3135ebf0` | feat(subsonic): add online lyric fallback for music server tracks (#776) | 冲突后合并，保留本分支并迁移至新结构 |
| 105 | `4f6b1aac2` | `07733d783` | refactor(test): replace reflective host swaps with replaceForTest hooks and cap test reflection (#810) | 冲突后合并，保留本分支并迁移至新结构 |
| 106 | `1de4eed59` | `8ceea728d` | refactor(test): pass sync storage and repository scopes through test seams instead of reflection (#811) | 自动合并；纳入集成检查 |
| 107 | `fa38bca1f` | `2d4785ccd` | build(quality): score maintainability and register every god object (#812) | 自动合并；纳入集成检查 |
| 108 | `74335eaf4` | `12dba664f` | refactor(download): move GlobalDownloadManager state into owner classes (#813) | 自动合并；纳入集成检查 |
| 109 | `d95f1d7ad` | `9e5417614` | refactor(local): dissolve LocalAudioImportManager into stateless import helpers (#814) | 自动合并；纳入集成检查 |
| 110 | `ac56d9c45` | `a7113f0dc` | refactor(download): dissolve AudioDownloadManager into owners with constructor dependencies (#816) | 冲突后合并，保留本分支并迁移至新结构 |
| 111 | `a78f1d7c2` | `d5ad4d034` | refactor(local): dissolve LocalMediaSupport into cache owners and media collaborators (#817) | 自动合并；纳入集成检查 |
| 112 | `de5dcf9a6` | `b1b0c06e7` | refactor(app): split 23 oversized UI files by moving whole declarations (#818) | 冲突后合并，保留本分支并迁移至新结构 |
| 113 | `ac8dbc4a6` | `5d7ece9e1` | refactor(player): move singleton state into controllers and split DLNA casting (#819) | 自动合并；纳入集成检查 |
| 114 | `73df4a241` | `9be15cd13` | refactor(local): dissolve LocalPlaylistRepository into state, persistence and editing collaborators (#820) | 自动合并；纳入集成检查 |
| 115 | `f7fc88221` | `6898b977e` | refactor(player): move PlayerManager leaf features into classes (#821) | 冲突后合并，保留本分支并迁移至新结构 |
| 116 | `b29f03836` | `27968e475` | refactor(download): move ManagedDownloadStorage nested types to the top level (#822) | 自动合并；纳入集成检查 |
| 117 | `58ae56685` | `2893483de` | refactor(download): dissolve ManagedDownloadStorage into storage collaborators (#824) | 冲突后合并，保留本分支并迁移至新结构 |
| 118 | `b0a8ce558` | `d16bc1067` | refactor(download): split the download execution store and host into collaborators (#825) | 冲突后合并，保留本分支并迁移至新结构 |
| 119 | `a055292f5` | `9e1d81dfc` | refactor(player): move PlayerManager persistence, queue and metadata features into classes (#826) | 冲突后合并，保留本分支并迁移至新结构 |
| 120 | `f616b8ce9` | `3a17d62b7` | refactor(download): turn the GlobalDownloadManager admission and batch hubs into classes (#827) | 自动合并；纳入集成检查 |
| 121 | `70c9fe80c` | `dcf458c4d` | refactor(player): move PlayerManager URL resolution and engine callbacks into classes (#828) | 冲突后合并，保留本分支并迁移至新结构 |
| 122 | `c74ab19e9` | `d1ec1bc62` | test: replace reflective field access in unit tests with compile-checked seams (#829) | 冲突后合并，保留本分支并迁移至新结构 |
| 123 | `f33d115f4` | `553a56317` | refactor(player): move PlayerManager playback and queue navigation into classes (#830) | 冲突后合并，保留本分支并迁移至新结构 |
| 124 | `782ce769c` | `b80ed6b81` | refactor(download): turn the GlobalDownloadManager clear, catalog and commit families into classes (#831) | 自动合并；纳入集成检查 |
| 125 | `2e74a0d27` | `8c1f5d4d9` | refactor(player): move PlayerManager initialization, release and USB control into classes (#832) | 冲突后合并，保留本分支并迁移至新结构 |
| 126 | `5b9d07d54` | `765400b9c` | refactor(player): let playback features depend on small host interfaces instead of PlayerManager internals (#833) | 自动合并；纳入集成检查 |
| 127 | `93dcd7d2f` | `9588afbcf` | refactor(download): move the last GlobalDownloadManager extensions into classes (#834) | 自动合并；纳入集成检查 |
| 128 | `fd8495538` | `c3c1d8910` | perf(startup): regenerate the release baseline and startup profiles (#835) | 自动合并；纳入集成检查 |
| 129 | `b867e7a30` | `1a1b66a62` | fix(quality): close parser and ratchet gaps found in review (#839) | 自动合并；纳入集成检查 |
| 130 | `a0f83c67d` | `19d3957e0` | fix(youtube): stop background WebView renderer exits and cache read errors from crashing the app (#844) | 自动合并；纳入集成检查 |
| 131 | `d29db07b0` | `b6662aff8` | fix(webview): handle renderer exits in NetEase token and web login pages (#845) | 自动合并；纳入集成检查 |
| 132 | `245f03eea` | `ad1a7cda6` | fix(youtube): prefer album cover for album tracks without artwork (#842) | 自动合并；纳入集成检查 |
| 133 | `7f188a1df` | `20cae5a4c` | feat(library): let users reorder library tabs and open the first one (#843) | 自动合并；纳入集成检查 |
| 134 | `bcb1e6636` | `f491f781e` | fix(ui): extend page viewports under the gesture bar (#853) | 自动合并；纳入集成检查 |
| 135 | `93470a94a` | `27e5d5a53` | fix(update): summarize GitHub-generated release notes and theme the startup prompt (#850) | 自动合并；纳入集成检查 |
| 136 | `45542ccae` | `48f0e7b49` | fix(netease): decrypt overseas search results and report risk control (#847) | 冲突后合并，保留本分支并迁移至新结构 |
| 137 | `5397a317b` | `ad717ca4f` | fix(qqmusic): search through the web musicu identity with legacy fallback (#848) | 冲突后合并，保留本分支并迁移至新结构 |
| 138 | `4c0ed5a99` | `cdbbba43f` | feat(netease): add phone number login via the web endpoints (#849) | 自动合并；纳入集成检查 |
| 139 | `05d83c221` | `3ad4ccae1` | fix(home): hide NetEase sections blocked by risk control while signed out (#854) | 自动合并；纳入集成检查 |
| 140 | `604ddb79c` | `ef676b4cb` | fix(widget): fall back to a single legacy RemoteViews on Honor launchers (#856) | 自动合并；纳入集成检查 |
| 141 | `821da4647` | `e593af4f4` | fix(download): keep transfers working after a staging directory is removed (#862) | 自动合并；纳入集成检查 |
| 142 | `db5670291` | `173f66b18` | fix(youtube): validate GVS tokens and reroute rejected streams (#855) | 自动合并；纳入集成检查 |
| 143 | `cb793ec09` | `708d11885` | fix(youtube): keep the saved session renewing instead of forking it (#859) | 自动合并；纳入集成检查 |
| 144 | `61f0edd83` | `88b09afde` | feat(playlist): 从 txt / csv 导入自定义顺序 (#755) | 自动合并；纳入集成检查 |
| 145 | `6e74f6575` | `89b8c8cf1` | fix(playback): let manual next wrap at the end of the queue in repeat-one (#861) | 自动合并；纳入集成检查 |
| 146 | `1f898b6d0` | `adef66389` | fix(netease): report listens under the phone's name instead of "unknown" (#865) | 自动合并；纳入集成检查 |
| 147 | `cfb4b77a8` | `7dad23367` | fix(usb): keep real sub-kHz precision in sample rate labels (#870) | 自动合并；纳入集成检查 |
| 148 | `46332515b` | `b12f51808` | fix(youtube): keep the account card stable across renewals and stop login copies of the session (#866) | 冲突后合并，保留本分支并迁移至新结构 |
| 149 | `0946285b1` | `92bb047f0` | perf(youtube): cut first-play latency when GVS tokens are unavailable (#871) | 自动合并；纳入集成检查 |
| 150 | `3cc8fd504` | `85e3a0d53` | perf(network): reuse googlevideo redirect targets for range requests (#872) | 自动合并；纳入集成检查 |
| 151 | `13a2b4b05` | `9537c9816` | perf(download): fetch signed googlevideo ranges in parallel (#873) | 自动合并；纳入集成检查 |

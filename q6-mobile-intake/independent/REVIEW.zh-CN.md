# Q6a独立审查：HOLD_GRADLE_BOOTSTRAP_NETWORK_UNREACHABLE
## 事实
- Q1 Git commit 517a84e7903a95387519812c2671d04da47ea5ec, parent d3298f4cf2e1fda6e6a07ac95a62722a1da74245, tree6f81ad6425c36f375a811a523cdbf33209efa19e。固定对象直接git show（原接收库没有HEAD工作树）；作者隔离固定源码目录171/171文件按真实Git blob SHA1及内容SHA256核对，无额外文件。36/36旧核心源码与Q1锁7f7d57e56a749d1fb9400f49e098e335a694c8a05d2e8f7436743cf1b20ce1ad逐项一致。当前更新pilot36共同比较中ZonalForcing已发生变化（另I1 B2b有旧核心两处覆盖），旧Q1通过不能给后续候选背书。
- Q1源码只存在DiagnosticMod类，使用net.neoforged.fml.common.Mod注解，构造函数日志含WorldKey/SurfaceContract类名；不触及ChunkGenerator、NoiseRouter、DensityFunction、Heightmap、Registry、BlockState、洞穴、矿物、实际世界或存档。
- 固定pins：Java21，Gradle8.9（wrapper distro SHA d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab），MDG1.0.24，NF21.1.268，MC1.21.1，Parchment2024.11.17，wrapper JAR 43504B自身SHA498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17。当前JDK Temurin21.0.13.1+2真实输出可用；Q1 Git树唯一JAR是wrapper，未含mapped game artifact或Gradle distro。
- Q1 README明确原Q1借用上次已知目标tuple的SHA合规mapped 4 artifact，离线assemble -x createMinecraftArtifacts，且createMinecraftArtifacts NOT_RUN；原Q1编译/packaging不代表当前机器依赖或真实MC函数接入。用户当前正式批准第一可玩版保留原版材质矿石洞穴不改变以上证据边界。

## 实际失败与停止
独立读取作者两个真实尝试 initial-build / authorized-build 的退出/日志：两次exit1，stdout明确下载 https://services.gradle.org/distributions/gradle-8.9-bin.zip，stderr精确 java.net.SocketException: Network is unreachable（wrapper Install.forceFetch）。两次日志字节一致；stderr SHA393fb8bd49cca8c4d8ed4e80d4a7c7f41d8641a75e1156ae6610cf11200c24f7。独立检查隔离Gradle缓存只0B .lck/.part，q1/build不在，mapper SDK JAR零。作者固定源码在两次后仍171原文件逐blob无差异。
因而失败在Gradle wrapper下载，**Gradle实际启动、ModDev、NeoForge/Parchment依赖解析、createMinecraftArtifacts、Q6适配编译、任何实际MC方法签名、洞穴矿物材质实测均NOT_RUN**。不能误报NeoForge版本兼容失败，亦不能宣称新源码编译失败。独立不再额外下载、不第三次重复、不用伪stub或改版本绕过；无代码可合规做新JAR验证。Q6a HOLD，原核心/生产/远端未触及。

## 可恢复条件（最小、不分发第三方库）
优先使用已授权电脑上固定同tuple合法SDK与Gradle完整缓存的本地可读取证，或待手机云环境允许官方依赖下载后，一次正规Gradle固定构建。Q1 RUN-OFFLINE-Q1.ps1既有4个精确参考SHA（仅历史哈希，不是此轮测量）：
- neoforge-21.1.268-minecraft-merged.jar F920AC29C36E6D8F6E2C7EDFFDB340CBE91CD4D892D8D14EAF53494672AFEC9E
- neoforge-21.1.268-minecraft-resources-aka-client-extra.jar 8E9CF6F4B6EAFB1C6BF745A67A61DD1736F31865CAD409E5B2BEC918667DAB5E
- neoforge-21.1.268-minecraft-sources.jar 3E41D1041CF3220B631B6459EDE67FC911443F46A5B2C1EF7193FABCAC51B5E4
- neoforge-21.1.268-minecraft.jar CC662C36703B9E0D505C7B40E85350489B6618D17D6A106E164564861DA17F2E
四项只是旧offline参考；等版本锁一致、新干净实际构建、实际dependency/classpath及JAR哈希；不同环境重新生成产物若有差别，记录原因并建立独立新锁，不假装旧哈希一致。不要把这些版权SDK本身上传公开GitHub或当项目源码分发；仅授权环境实际本地验证和报告。
真实SDK可用后，读取原ChunkGenerator/NoiseBasedChunkGenerator、NoiseRouter/NoiseChunk、DensityFunctions准确签名及真实调用路径，进行隔离最小编译证据；不臆测入口或使用stub。首个可玩版设计仅允许保持原版材质矿物洞穴生成机制、真实采样owner/seed/dim/registry/profile和H0绝对坐标。候选不得按海基准填水或虚构材质、不得整列填实替代洞穴、不得自动认为finalDensity扭曲保留洞穴形态。尽可能在原版正式洞穴组合之前验证单一地形高程接入，若真实API无安全位置则HOLD，需授权决定。保留原版算法不等于分布不变；真实洞穴矿物/材料、heightmap、旧存档、FULL和性能由另行真实MC测试确认。电脑Q5c与本任务独立、不阻塞电脑其他工作。
本次停写，保留日志和独立源身份报告。

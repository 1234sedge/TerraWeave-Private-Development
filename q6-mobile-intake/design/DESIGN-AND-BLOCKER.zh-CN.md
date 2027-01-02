# Q6a｜实际Minecraft适配前置：固定Q1审计 / 本轮HOLD

目标：首个可玩版尽快接入真实新地形、暂保留原版材料/矿物/洞穴机制。用户已批准该研发路线，但电脑Q5c仍在验证真实写入者；手机不重复真正游戏试验、不改共享源码/主线/存档，不启动Minecraft，不发布。本轮只作固定源和实际工具链诊断，不生成虚构适配类。

## 1. 固定实际证据

直接从 `q6-mobile-intake/q1-readonly` 的只读Git对象读取完整commit517a84e7903a95387519812c2671d04da47ea5ec，171树文件。逐文件将全部36个 `payload/src/core` Java SHA256与 `q1/src/main/resources/META-INF/terraweave-q1-source-lock.json` 核对全相等。q1生产Java仅1个 DiagnosticMod.java，构造函数只是 `@Mod` 入口和日志，不注册生成器、registry/mixin、worldpreset，不调用Minecraft worldgen。这是Q1实际源，不是Q5或更新主线的生产源码。

`q1/build.gradle` MDG1.0.24、Java21、NeoForge21.1.268、Parchment MC1.21.1/2024.11.17；只把../payload/src/core作为单一源根，-proc:none/-implicit:none、debug source,lines；archive reproducible。`q1/gradle.properties` 关闭自动Java下载，最多2个worker；`q1/gradle/wrapper/gradle-wrapper.properties` Gradle8.9 service distribution SHA d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab，Wrapper JAR SHA498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17。`q1/settings.gradle`原NeoForge仓库和GradlePluginPortal；原META-INF依赖[21.1.268,21.2)和[1.21.1,1.21.2)仅兼容声明，不可用新版本取代固定本次构建目标。

本地q1-fixed-identity.json记录真实树计数、12项Q1关键源与工具文件SHA/大小、全36锁验证通过，SHA 503afdecad9a32ff7a3c3bb804c42d83e2bd60d7d2aabbddc5726e8929137516。没有修改.git、源文件或原件。

过去Q1电脑报告（不是本次手机重新验证）明确 Windows已有映射游戏依赖4个jar，84条已验compile classpath，compile-only 2轮exit0、原259 core class逐字节一致，加诊断类1个；最终旧jar SHA e14473ae708e65e618f9c2272c9ae4316f32e28ad2f2799ecaf2fa099c81fb16，不代表游戏已运行。旧脚本仅在固定4个mapped文件SHA吻合时才`assemble -x createMinecraftArtifacts`，从未新生成NeoForm；不分发Minecraft二进制/源。

|名称前缀 neoforge-21.1.268-minecraft|旧Q1 `RUN-OFFLINE-Q1.ps1`固定SHA256|
|---|---|
|-merged.jar|F920AC29C36E6D8F6E2C7EDFFDB340CBE91CD4D892D8D14EAF53494672AFEC9E|
|-resources-aka-client-extra.jar|8E9CF6F4B6EAFB1C6BF745A67A61DD1736F31865CAD409E5B2BEC918667DAB5E|
|-sources.jar|3E41D1041CF3220B631B6459EDE67FC911443F46A5B2C1EF7193FABCAC51B5E4|
|.jar|CC662C36703B9E0D505C7B40E85350489B6618D17D6A106E164564861DA17F2E|

## 2. 本次实际阻断及处理

作者独立实验副本真实原wrapper两次尝试，两次均exit1；JDK21.0.13.1+2实际运行，下载Gradle8.9时 `java.net.SocketException: Network is unreachable`，尚未启动Gradle，MDG/NeoForge依赖解析与新MC artifacts均未执行。原initial/authorized stdout SHA b015bad94021c46e84ee7fc5a9a99a842598a678369fbd51be611fa5781fec22，stderr SHA393fb8bd49cca8c4d8ed4e80d4a7c7f41d8641a75e1156ae6610cf11200c24f7，authorized exit SHA4355a46b19d348dc2f57c046f8ef63d4538ebb936000f3c9ee954a27460dd865。设计者已读实际两份日志；不重复下载/构建。当前不存在已确认的可访问本地固定SDK，故**实际NoiseChunk/density router源码、符号和接口均UNVERIFIED，Q6a HOLD_TOOLCHAIN_NETWORK**。不是代码编译失败，不是密度算法失败，而是构建工具分发前的网络阻塞。不能根据旧版本/手册/Minecraft API记忆虚构实现，不制造假编译通过。不建议将大体积受版权限制的Minecraft源码/映射二进制上传公开仓库或反复人工传送。按用户授权由电脑现有合法固定SDK在本地验证，优先提供下面的非敏感接口事实、构件/源路径指纹与执行结果。以后若可重新独立从官方恢复准确tuple且Linux生成构件SHA不同，保留全新来源/哈希，明确独立复现，不冒称原Windows Q1逐字节依赖复用。不得为了跳过阻塞安装其他MC版本、升级Gradle/MDG或偷偷跳过artifact生成真实性。

## 3. PC在Q5c结束后所需的最小非敏感签名/调用图清单

仅按已固定映射SDK实测、签名/调用关系事实，可回传私有工程诊断记录；不要复制源代码或二进制到公开GitHub。以下是建议查找的**概念和候选类名**，不是本轮已验证的1.21.1 Java签名，真实名称/描述符必须由本机`jar tf`及`javap -p -s`等得到，使用对应source jar只读定位file/class/method+行号及描述性调用关系；包括实际构件完整SHA、MC/NF/MDG/Gradle/Parchment版本、source/class字节指纹和来源。缺项即HOLD：

1. generation entry/实际writer：候选 NoiseBasedChunkGenerator、ChunkGenerator、NoiseGeneratorSettings。确认实际 terrain stage 入口、先后radius/邻接要求、调用者、世界创建时的generator codec/registry、seed/dimension/profile所有权、何处构建/持有noise router。不能依赖未来loader或伪造全局world；避免跨世界/维度/规则串cache。
2. density函数与组合：候选 DensityFunction、DensityFunctions、NoiseRouter、NoiseChunk。确认真实类型/serialization/registry封装、采样context的绝对x/z/y坐标、批量fill与逐点compute语义、插值/caches及生命周期、shape-bearing terrain分支进入 cave/carver/slide/aquifer前后的准确路径。仅有字段名不够；要记录真实数据流和每个调用点共享/重复情况、几何函数是否共享于矿石/水或地表计算。分支常量/codec/shared graph不能贸然变更。
3. 紧邻物料与流体边界：候选 Aquifer、SurfaceSystem、Carver、世界gen feature/ore与结构调用。确认实际默认solid/default fluid来源、噪声洞穴/独立carver何阶段执行、原Surface rule依赖的既有高度/噪声/biome、矿石与feature随机/可替换谓词及高度范围，结构地形适配、beardifier/blending等是否插于候选点前后（名称以实际SDK为准）。明确哪些参数/输出可保持、哪些必受形状变化影响，不能宣称原洞穴/矿物位置完全逐位不变。
4. H0离散边界与游戏高度：候选 ChunkPos、LevelHeightAccessor、Heightmap及Type；核实际 runtime profile/坐标换算、世界内真实最小方块边、每种高度图predicate及返回最高匹配/首自由index的具体方法和阶段、内部相对minY存储是否应解码。对照I2的独立真实H0 Oracle，不将 firstAirAboveSolidY硬塞入所有游戏高度图；实际水始终未知，不用缺值作空气、水或dry。
5. 输出最小事实表：角色(terrain/cave/material/flow/ore/structure/heightmap), 实际FQCN, 实际member+JVM descriptor, source path+line或可核classpath source hash, 直接 caller/callee, 执行阶段, owner/thread, cache/interpolation, actual data ownership, status PASS/UNVERIFIED；所有不可查项明列。不要将搜索出的名字冒充固定版本实际证据。只有Q5c真实writer证据与本表匹配后，才选择最小适配切口。

## 4. 备选技术路线及放行条件（设计，未实现）

A 优先评估：单一真实宏观形态控制点，在**实际源码证明存在的地形承载density分支**上用同源H0提供世界坐标的受限表面引导，保留原后续噪声细节、洞穴组合、流体/表层材料/矿石与结构机制。必须先证明具体分支、函数值量纲和高程零交越的实际含义、现有缓存/插值与调用顺序；不能按“每升一格就加1 density”定系数，也不能从H0直接创建虚假全柱最终density。若这个分支本身也参与洞穴门控/水或surface height，必须记录真实交互；保持算法与资源策略不等于保持所有原位置或开口不变。旧规则完全no-op/原结果逐位；新规则完整WorldKey和唯一真实H0，未知/异源拒绝，无另建高程权威、无逐体素反复调用地理。只有实际锁定SDK的源码调用图及有限实验支持后才通过设计，当前**UNVERIFIED**。

B 拒作为首版：整个最终density统一y重采样/覆写阈值，或者按H0直接填整列再把“洞穴/矿物原版”当后置补丁。将同时改变地形之外的3D洞穴、水/材料/结构语义，无法证明原洞穴行为保持、可能填死洞穴/床面与高度图错配、需后续补丁；旧/新世界也会隐蔽共享未协调高度权威。不用这个途径抢进度。若A实际不存在可隔离的稳定切点，则停止并报告HOLD，另由项目负责人批准真正替代路线，而非继续凭假设实现。

进入最小非生产实验前：先固定合法 SDK/source fingerprints，真实只读静态/编译诊断选择由映射源码确认的接口；现有I2两seed四邻chunk绝对列与B2b正锚旧/新H0差−5、负Y未表示控制作为现成几何oracle，不重新扫描。仅允许独立诊断类编译、读现有API和调用证据，不能注册/修改世界或启动游戏。若真实噪声图运行需要完整Minecraft registry bootstrap、线程或save环境，编译成功也仍只是符号资格，不把它称作实际terrain；需明示授权由电脑在真正运行环境另验，不注入伪registry或伪density对象。

真实后续验收：固定原source和新版candidate，确认旧默认逐位无行为变化；独立两seed/固定窗 actual H0对比与地形变化实际出现、全高密度剖面以真实采样证据分辨地表与洞穴，保留洞穴/矿物/材质/结构生成配置与真实调用路径；来源与规则交叉、UNKNOWN/不兼容datum/非法坐标、负坐标、邻接采样顺序、cache/thread owner、重复调用、结构影响及生成状态明确；全区块实际FULL/保存/重启/NBT、真实高度图谓词、性能、原版材料与资源回归。不要因H0符合或普通Java构建成功就宣称真实洞穴、原水、矿物或可玩。H3/E1均条件量禁止供真实方块，真实自然水/材料体系先保留明确原版机制及未验证实际行为边界，不编造新权威。若Q5c真实write-owner还不清楚，暂停正式适配，避免改错层。

## 5. 结论与止损

固定Q1源身份/read-only核查 PASS；Java21 现有运行 PASS；Gradle8.9工具链恢复 FAIL（真实网络不可达）；实际mapped源/符号、density branch和非生产MC诊断编译均UNVERIFIED；实际游戏接入 HOLD。没有新增适配源码、没有新模型或“猜API”实现。请电脑在Q5c结束后利用现存合法固定SDK完成签名/实际调用图并由独审复核，再决定简单可行的真实切点；不要求传Minecraft jar。此次停止设计写入。

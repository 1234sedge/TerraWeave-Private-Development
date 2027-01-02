# TerraWeave A′｜Java 核心与 Minecraft 兼容边界独立审查

状态：只读设计审查／研究 HOLD，非生产修改、非实际多版本兼容认证。当前目标仅 Minecraft Java 1.21.1 + NeoForge 21.1.268 + Java 21；1.21.4、Fabric 与将来新版本均为路线图。固定远端提交 c262bfdb6a9ac47a4be6c9b37a43efab6b420d07。本轮没有修改现有源码、构建配置、世界存档、协议或远端，没有构建/启动 Minecraft。

## 1. 实际证据与范围

- 本地冻结源锁 source-lock.json SHA256 = b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。重新计算105个 Java、43个 fixture、456个 class 共604件，全部匹配。远端固定提交使用 GitHub 文件接口读取文件对象，以本地按 Git blob 规则重新计算 SHA1 比对全部105个 Java、源锁、6个 OB1–3 源文件：112/112 一致；不是仅凭 README 判断。
- Q1 旧快照 snapshot/baseline-02d90ae/q1 的 META-INF/terraweave-q1-source-lock.json 锁定36源文件，逐个核实远端对应源文件的 Git blob 与 snapshot/UPLOAD-MANIFEST.json 一致，其 SHA256 与 Q1 源锁36/36匹配。对照当前冻结源：35/36未变，唯一变动 tw/core/ZonalForcing.java：旧 SHA256 16d603cfff72f43d52b8c3ee46bf870fb0c30625f7b3a45df4b539b2e72af1aa，新 SHA256 34d67899700ddaf22a04463aaad5d587af83e2e76f4f44089f86f2bbf6ba67a9。因此历史 Q1 JAR 不能充当最新冻结源的兼容性证明。
- OB1 源/产物分项锁8/8实现 class；另1个验收类。OB2 13/13 class（12实现＋1验收）；OB3-R1 12/12 class（11实现＋1验收）。远端 mobile-geography-archive/START-HERE.zh-CN.md 的 Git blob d8b2fffda11610915416b3a43e472061b9ead6a9，并核对阶段报告与评审证据。OB1作者每模式339检查×4模式、独立150案例293检查/1496 Decimal 检查；OB2作者682、独立160案例1267检查/1288 Decimal；OB3-R1作者1497、独立181案例1290检查/1700 Decimal，另压力扫掠1906请求/558接受/3906腿≤1%数值误差，保留旧精度缺陷。这里复核的是源/产物身份与已有报告，不冒充本次独立重跑全部科学门禁。三个研究机制只产生条件实验结果，并非真实自然天气、全局水文或 MC 原生世界生成。

## 2. 36 个核心源码与 105 个冻结 Java 并非同一概念

本地 JDK 的 jdeps --version 为21.0.13.1。实跑：

    JDK/bin/jdeps --recursive -verbose:class -filter:none --class-path <四目录，以冒号分隔> <四目录>

四目录分别为 pilot-root/clean/classes、phase03-open-study/experiment/classes、phase03-condensation-study/experiment/classes、phase03-deposition-study/experiment/classes。退出0、stderr为空。按源文件包+外部类名映射全部490个 class；没有无法归属的类，也未发现未解析依赖。以下是实际字节码类级依赖边数量（不是方法调用次数）：

| 编译范围 | 源文件 | class | java.base | 核心 | 研究 | 验证 | 其他 JDK |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 原核心目录 |36|259|2231|1442|0|0|0|
| 冻结研究目录 |11|71|634|131|262|2|java.management 2；jdk.management 1|
| 冻结验证目录 |58|126|2571|1022|283|183|java.management 18；jdk.management 1|

OB1–3实验追加34 class。其实现依赖按 OB3→OB2→OB1 及本地核心/研究下行，不依赖验证 gate。105个冻结源＋6个 OB 平行研究源所产字节码的源码 import 搜索及 jdeps 未发现 net.minecraft、net.neoforged、net.fabricmc、com.mojang 或 org.spongepowered 依赖；实际核心没有反向依赖研究/验证。静态字节码分析不能证明动态反射、所有运行路径或跨平台文件系统行为。

真实缺陷：tw/geo/StageCombo115.java（研究目录，L2/6管理监测接口，L118 CLI，L145/149）直接引用验证目录的 tw.geo.BudgetExperiment114 及其 Row。它是诊断实验而非生产算法；现有 36 源纯核心不受此边牵连。后续授权时才考虑将此入口归回验证/诊断边界或提取确有必要的公共计算，保持诊断输出不变。绝不能直接将105文件全部编入生产核心，亦不能为了包名整洁机械搬类。真实核心 package-level 双向依赖也存在：tw.geo.MarinePotential L5–8 使用 SurfaceDrainage、InitialSurfaceH0、SurfaceContract；tw.surface.SurfaceContract L8–10、L60–92 反向引用 geo，InitialSurfaceH0 的 IsostaticBase 亦引用 geo；tw.hydro.BasinStorage/SurfaceDrainage 使用 surface。包循环不等于运行递归，不建议当前按每个地理领域拆成单独 Gradle 模块；保留核心同一编译边界，待真实调用图与改进收益明确后再调整协调桥接职责。

## 3. Q1 历史集成证据与真实目标

固定提交下 snapshot/baseline-02d90ae/q1/ 的 build.gradle（Git blob 6b3dc7fd12a9f893a42e0e044b89a3aaaa1efe72）、gradle.properties、settings.gradle、gradle/wrapper/gradle-wrapper.properties、src/main/resources/META-INF/neoforge.mods.toml（blob a791ae1810d42f75c64e621ef9eb261dacc60e43）、src/main/java/com/terraweave/aprime/q1/DiagnosticMod.java（blob ee292dc78f706646428cd3d00c094a066d5eb5be）均为实际读取。

- Java toolchain/release 21，ModDevGradle 1.0.24，Gradle 8.9，wrapper distribution SHA256 d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab；NeoForge 21.1.268，Parchment Minecraft 1.21.1 / mappings 2024.11.17。构建使用相邻 payload/src/core，而非一份重复核心源码；禁注解处理与隐式编译，调试信息 source,lines，固定归档顺序与时间戳。
- mod metadata 为 javafml、loaderVersion [4,)、modId terraweave_aprime_q1、版本0.0.47-q1.research；NeoForge依赖 [21.1.268,21.2)，Minecraft [1.21.1,1.21.2)。范围声明不是实际验证范围。DiagnosticMod 的 NeoForge @Mod 入口只调用 WorldKey / SurfaceContract 的诊断日志，不访问真实世界、不注册世界生成、不进行区块写入。
- Q1 旧报告两次真实离线 Gradle assemble，使用当时已有且经 SHA 验证的 mapped jars，跳过 createMinecraftArtifacts，未启动游戏；259旧核心 class 完全一致，另1诊断 class，共260 class、major65。产物413936字节，SHA256 e14473ae708e65e618f9c2272c9ae4316f32e28ad2f2799ecaf2fa099c81fb16。保留了默认 debug 设置导致256/259类差异的失败证据；修正 debug 属性后才一致。
- 不应把上述历史 Q1 构建等同于新冻结源完整独立依赖重建、最新 JAR、实际运行加载、原版/自定义生成器、存档或当前 NeoForge 工具链。本轮未运行 Gradle/客户端/服务器；后续历史 Q2–Q4 诊断与相应固定候选须独立归属，不能用 Q1 结论掩盖其证据，也不能自动继承其结果。

## 4. 真正的兼容风险与数据契约

| 当前源／边界 | 实际语义 | 适配要求 |
|---|---|---|
| tw/core/WorldKey.java | identity、seed、dimension、rules，纯值对象 | 来源只能是实际 level/preset 配置；持久且稳定的世界身份、实际有效种子、命名空间维度、规则/内容版本指纹；禁止默认零、依赖对象地址或只有 seed 的共享缓存 |
| tw/surface/SurfaceContract.java L23–42、L45–55 | VerticalProfile 的 minY 含端、maxY 不含端；海平面是参考；evidenceStatus 为 TEST_PROFILE_UNVERIFIED_RUNTIME；绝对 Column 坐标 | 从真实维度/生成器读取并核实边界；不得把测试剖面冒充实际维度或把参考海平面当水的所有权 |
| SurfaceContract L60–92、L95–128 | MacroPrior 含坐标、阶段、world；CandidateRevision 含 profile、producer version、epoch；WaterCandidate UNKNOWN/DRY/WET 不相同 | 验证同源同阶段及 revision，绝不把 UNKNOWN 变成 DRY 或给默认水量；即使 WET 也须核查该阶段的条件语义 |
| SurfaceContract L130起；InitialSurfaceH0 L118–140；MarinePotential | WholeBlocks 为测试离散；H0 非最终 Hn，水 UNKNOWN；MarinePotential 为条件无限水库 | 不接管真实方块地形、不冒充海水、水文终态、实际群系；OB1–3 条件实验 receipt 亦非自然终态 |
| tw/geo/TectonicContext.java L18–37、L258–278 | 0.5 world/model 水平比例是旧模型几何尺度而非真实米；±30000000边界；Session 有线程所有者及 close | 不擅改比例、不传 session 到其他线程、不 close 后复用；只有依法可跨作用域的不可变结果才能传递 |
| tw/land/EpochSettlement.java | 固定 world/source/iteration、区域结算所有权及共享面 | 延续事务和区域权威；chunk 调用只读/写其合法所属数据，不主动等待邻区 FULL 或将跨区事务交给随机 chunk 回调 |
| tw/land/CheckpointCodec.java L23–24、40–48、66 | magic/version1、编码 WorldKey，拒绝未知格式，规范重编码 | 格式与世界规则版本独立明确，未知/不匹配 fail closed；不是原版 NBT 兼容证明，更不是自动存档迁移许可 |
| tw/land/CheckpointStore.java L19、23–35、37–71、76、87–92、124/180、193/200 | 全 JVM semaphore、PlatformAccess、默认 UNIX、可能阻塞 FileLock、unix:nlink、force、原子移动 | 纯Java不等于纯函数/OS无关；不在 tick/区块回调执行阻塞文件IO；保留已有独立 OS seam，不能用 MC loader 层替代持久化协议 |

已有 optional-windows/src/platform/tw/land/WindowsCheckpointStores.java 是明确可选的 OS 侧层，不属于 Q1，现审查未验证实际 Windows 行为。其存在不能证明 Unix/Windows 都经过运行认证。OS 适配与 Forge/Fabric 适配是两种不同边界；不引入一个包办线程、文件、世界、注册表的 PlatformManager。生成规则变化或坐标语义变化，必须明确旧世界影响；迁移仅在批准后对备份副本进行，未知写入禁止。

## 5. 最小渐进适配架构（提案，不是已实现功能）

推荐短期保持现有被证实的 Java21 source set 作为共用核心，建立一个独立的 1.21.1 NeoForge 集成工程（延续 Q1 的直接源输入，不复制算法）；研究/验证/OB 分开 classpath，不随生产 mod 发布。核心继续保持无 Minecraft/NeoForge/Fabric 类型的值契约，传入实际 WorldKey、Column、VerticalProfile 和 CandidateRevision，只返回当前已实现阶段的不可变结果。Minecraft 类、维度注册表、level 生命周期、世界预设 codec、注册事件、区块写入、方块/群系解析、资源包只在实际适配工程中持有。真实终端 Hn/水文/材质方案存在并获批准之后，才定义最小必要的区块终端数据契约；不要现在假造完整 ChunkPlan 接口，更不做 IBlock/IWorld/IChunk 等替代 API 架构。

实际适配职责按以下两条方向单向依赖：

    NeoForge 1.21.1（实际注册与世界生命周期） → 当前36 Java核心（已证实独立）
    研究／验证（含OB） → 当前核心 ＋ 受控研究依赖（不反向）

适配器把真实维度和生成配置转换为原有值类型；转换需核对 abs x/z 与负坐标、维度命名空间、world id 和海平面参考、Y min/max。只有经过批准的自定义 world preset/codec 入口才绑定 TW，不替换 minecraft:normal；register/codec/持久化使用现实目标版本源码的准确签名，世界数据保存使用稳定 registry ID 而非运行序号或对象地址；按 world 生命周期关闭/清理缓存或 session。核心不得获得 ServerLevel、RegistryAccess、BlockState/Holder 或区块对象。世界写入只在 MC 允许的线程/生成阶段内，不能为了跨 loader 统一而伪造安全性。worldgen/存档语义必需 fail closed：未知世界数据/规则版本不隐式默认迁移。

备选路线A：现在制作通吃各 loader/版本的抽象接口、自动反射桥接并声称支持宽版本范围。成本：多重语义源、重复测试、反射破坏静态边界，功能尚缺就提前形成债务；拒绝。路线B（推荐）：一个受真实测试约束的适配器；在第二个实际 loader/版本任务获批后，仅提取重复且行为一致的桥接逻辑。若同一 MC 版本出现真正可复用的 vanilla 映射代码，可建立该 MC 版本内部的共享层（允许 MC 类型，但不可冒充纯 Java 核心），NeoForge/Fabric 各自保留元数据、入口、注册/生命周期钩子、构建打包。不同 MC 版本只复用真实 Java 核心和已证实共通的值契约，不强行共享所有 MC 签名。

## 6. 建议的分阶段验收门（均为待执行；不改变现有规范）

1. **当前源身份及静态边界**：冻结源锁重新哈希，明确36/105/OB编译范围；字节码无第三方 loader/MC 依赖、核心不反向引用验证、禁止研究泄入生产构件。历史全量冻结及针对专项已有验证不得降级。此轮实际做到身份比对和 jdeps（PASS），并找到研究→验证逆依赖需保持隔离，未执行各历史全量 gate（UNVERIFIED）。
2. **1.21.1 真实独立构建**：固定当前源码锁、Gradle8.9、MDG1.0.24、NeoForge21.1.268、实际 JDK21 与 mappings，干净独立工作区获取权威依赖后的完整编译/打包，复核产物与当前源锁，必须新 JAR；保留错误与真实退出码。不能沿用 Q1 旧 JAR SHA。UNVERIFIED。
3. **最小实际 loader 诊断**：独立测试目录、实际授权/EULA方可运行 NeoForge 客户端和专服最小诊断，读取真实 world/seed/profile 和阶段数据，验证命名空间、原版对照及日志，不修改原版区块。H0 这里只用于诊断，最终地形尚缺不得作为生成器启用。UNVERIFIED。
4. **最小实际选择加入式生成器**（后续授权，且 Hn/最终水态权威具备）：真实注册/codec 序列化往返、非法/缺失配置拒绝、世界维度边界、负坐标；至少一个目标 FULL 区块，然后依据风险扩至多个区块、双种子、冷热缓存/顺序/线程、真实 NBT 对照和退出重启，检查世界隔离和原版对照不变。必须有真实存档与性能门，不以纯 Java 采样代替。UNVERIFIED。
5. **单独新版本候选**：首先完成1.21.1目标实际行为，然后为1.21.4固定独立版本依赖及适配源码；在相同核心种子/规则数据上的兼容测试，外加该目标真实运行、codec/registry/profile、FULL/重启及性能。Fabric 同理先一个实际目标，不建立 N×M 组合承诺。不同 MC 版本 NBT/原版区块或资源映射可能不同，不承诺字节一致；新旧区块边界和迁移须专门验证。UNVERIFIED。

## 7. 官方规格及版本路线证据

- NeoForge 1.21.1 [Getting started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/) 明确构建和 runClient/runServer 的不同意义；[Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/) 定义 metadata；[Registries](https://docs.neoforged.net/docs/1.21.1/concepts/registries/) 的动态 worldgen 注册表需实际世界上下文；[Codecs](https://docs.neoforged.net/docs/1.21.1/datastorage/codecs/) 说明注册表感知编解码。故不能把旧 Q1 metadata 或纯 Java 锁当真实世界集成验收。
- 1.21.4 官方 [NeoForge getting started](https://docs.neoforged.net/docs/1.21.4/gettingstarted/)；[1.21.2 migration primer](https://docs.neoforged.net/primer/docs/1.21.2/) 证实从1.21.1向后，GenerationStep.Carving 与 ChunkGenerator.applyCarvers 参数发生变更；[1.21.4 migration primer](https://docs.neoforged.net/primer/docs/1.21.4/) 还列出后续改动。Minecraft [1.21.4 官方发布](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-4) 数据包版本61，不能单纯延宽依赖版本范围替代迁移。
- Fabric 官方 [1.21.4 发布说明](https://www.fabricmc.net/2024/12/02/1214.html) 在当时说明了 Loom、Loader 与 mappings 变化；[1.21.4 项目结构](https://github.com/FabricMC/fabric-docs/blob/main/versions/1.21.4/develop/getting-started/project-structure.md) 使用独立 fabric.mod.json 和 entrypoint。以上仅证明需单独构建/注册路径，不推荐把历史发布时版本直接当未来最佳固定版本，需实际获取获批版本依赖。
- Minecraft 官方 [版本编号新制度](https://www.minecraft.net/en-us/article/minecraft-new-version-numbering-system) 从2026起采用年份编号，故“1.22”保留为用户的未来路线代号，不是本报告确认存在的正式版本号。NeoForge [26.1 primer](https://docs.neoforged.net/primer/docs/26.1/) 记载1.21.11→26.1 Java目标从21到25的变化；不为未来路线擅自升级当前 Java21，也不假设未来具体版本/接口。获批的实际版本须另固定 MC/loader/JDK/mappings，并验证核心源码可复用性。

## 8. 裁决与风险分级

**纯 Java 核心静态隔离：PASS（36源/259 class，限定本次证据）。** 历史 Q1 NeoForge 1.21.1 诊断编译：有固定历史证据，非最新版本通过。最新核心与 OB 的真实 loader/世界接管、多版本、Fabric、跨 OS、存档迁移、性能、可玩性：UNVERIFIED/HOLD。研究目录中有真实反向依赖，OS 层包含有意的平台函数；二者是工程边界风险，不等于已发现生产运行故障。近期只做1.21.1最小垂直切片，不扩大物理研究范围，也不能因适配需求提前改写核心算法或放松原有世界确定性规则。

本报告没有改变项目三维评分、发布门槛、源代码写入权或世界设计；没有所谓已成熟的1.21.4/1.22/Fabric支持。下一阶段是否实际实现此方案，由既有研发流水线及负责人核准。


# TerraWeave A′｜跨版本兼容性独审及最小验收矩阵（设计候选）

状态：**设计研究/HOLD；未实施兼容层，未授权修改源码或正式存档；不构成任何新版本支持声明。** 第一目标仍是 Java 21 / Minecraft 1.21.1 / NeoForge 21.1.268。将未来可移植性、当前模型正确性、运行兼容性及旧世界延续性分别验收，不用一个「兼容分」抵消发布阻断。

## 1. 独立读取事实

固定公开归档：[c262bfdb6a9ac47a4be6c9b37a43efab6b420d07](https://github.com/1234sedge/TerraWeave-Private-Development/tree/c262bfdb6a9ac47a4be6c9b37a43efab6b420d07)。实际读取其非截断完整 Git 树及 Q1 的 README、REPORT、build.gradle、settings.gradle、gradle.properties、Wrapper properties、DiagnosticMod.java、neoforge.mods.toml 原文件；同时实读冻结 payload 的 WorldKey、SurfaceContract、InitialSurfaceH0、CheckpointCodec、CheckpointStore。

- [Q1 build.gradle](https://github.com/1234sedge/TerraWeave-Private-Development/blob/c262bfdb6a9ac47a4be6c9b37a43efab6b420d07/snapshot/baseline-02d90ae/q1/build.gradle) 仅复用同一36份纯 Java core，锁 Gradle 8.9、MDG 1.0.24、NeoForge 21.1.268、Minecraft 1.21.1/Parchment 2024.11.17、Java release21；末端 JAR 名称明确 NOT-PLAYABLE。入口只写诊断日志，无世界生成、注册、Mixin、存档读写。真实历史报告：两次离线重新编译打包，使用已锁定映射依赖并跳过 createMinecraftArtifacts，259核心class同旧锁、1入口、class65、JAR413936B SHA256 e14473ae708e65e618f9c2272c9ae4316f32e28ad2f2799ecaf2fa099c81fb16。此轮只读报告与源码，不重复运行 Q1，也不重新宣称完整新依赖生成或加载通过。
- Q1 元数据 MC [1.21.1,1.21.2)、NF [21.1.268,21.2)，是语言/Loader 自检范围，不是范围内每个构建均获实证。正式发行应仅声明实际验收范围。不可因为版本号相近直接放宽。
- 当前 S2b3d.2a 源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3，105 Java、43 fixtures、456 class 历史锁。独立静态搜索整个105 Java 的 Minecraft/NeoForge/Fabric import及限定类名无命中。这是可移植性良好证据，不是 mod 已支持其他游戏版本，也非动态加载/依赖完整审计。并交叉核对本轮根Agent真实编译/分析证据：36 core 源 javac --release21 exit0、259/259 class 与当前锁相同，jdeps 只见 java.base；全456冻结类 jdeps 为 java.base/java.management/jdk.management。不能称105 Java全是生产纯算法：StageCombo115 research 中存在反向引用 verification 的 BudgetExperiment114/Row；CheckpointStore 包含明确NIO与平台I/O责任。实际另外直接读取Q1资源source-lock与旧payload锁，对比36↔36，唯一变更是 tw/core/ZonalForcing.java（旧16d603cff…→新34d678997…）；35/36相同（需重新做新候选平台构建/加载，不可沿用旧编译资格）。Q1的NeoForge API实际引用仅 @Mod，MC ChunkGenerator等尚未接入。
- WorldKey 已有完整 identity/seed/dimension/rules；VerticalProfile 包含 min、max-exclusive、sea datum，但 evidenceStatus 明示 TEST_PROFILE_UNVERIFIED_RUNTIME。真实维度动态注册上下文须由对应适配层采集和核实；H0 不是最终地形，初始水仍 UNKNOWN。禁止退化为伪造高度、空值=0、缺水=干燥或以样例接替真实权威。
- 已有 CheckpointCodec magic/version=1、限制大小、摘要及规范重编码，CheckpointStore 单事务与平台窄 seam，支持同一专用 checkpoint 的原子替换、不做非原子回退。它不等同于整个 Minecraft 存档含 level/player/region/POI/entity 的迁移事务，不可把实验 checkpoint 恢复宣传成跨版本或断电保证。
- OB1–OB3-R1 只是明确边界/暖相冷却/机械液体转移的研究实验，已独审的数值守恒证据与跨版本游戏加载、存档读写无关。正式1.21.1运行及世界生成、实际跨版与跨Loader，当前均未达到验收条件。

## 2. 验收原则及目标优先级

将「可移植」分为独立层次：纯 Java 核心算法／适配层 API 和资源／运行与实际生成一致性／存档及迁移／与其他 mod、客户端渲染互操作。只要求既有核心不耦合某一游戏版本和 Loader，待真实第二目标出现才抽取观察到的变化点。避免现在建设万能 Loader/版本注册表、为每个核心类型添转换接口、多套地理实现或长期维持两套同质算法。

优先次序：
1. 当前1.21.1+21.1.268真实隔离 Loader、真实注册及最终地形入口。首个能写玩家存档的MVP之前必须已有最小世界身份/规则/schema锁和拒绝未知的预检，不能在可玩发布后补。完整产品门槛合格后才发布。
2. 同 MC、相邻确有需求的 NeoForge 补丁或同族目标。仅一个明确第二目标做端到端迁移实验，单独产物；避免笼统承诺整个1.21.x。
3. 新MC主/次版本或Fabric，必须有项目负责人批准需求、确认工具链/映射、独立适配器及单独交付/验证。Forge旧版本、旧Java、Bedrock均非默认支持。任何Java级降级另立研究，不为目标版本牺牲当前正确性。CPU核心证据可复用，不可将Loader、资源、集成或存档测试跨目标复用为PASS。

正确性、资源、确定性、存档安全均门禁。若没有现成被支持旧版本的完整可玩基线，新世界支持和旧世界延续性不能合并宣称，未来兼容方案标为待测。

## 3. 最小风险对应测试矩阵（不是已经执行）

按受影响范围触发；同一固定 commit / JDK / OS / MC / Loader / mappings / Gradle / mod依赖及数据包集合真实绑定报告。每次真实生成选黄金种子+独立种子42；必要专项第三种子，性能仅一轮一个种子。基线未测时不公布虚构百分比，提前登记样本及阈值；不以快速测试覆盖必须全链验证。

| ID / 触发 | 实际测试与最低证据 | 阻断/退出 |
|---|---|---|
| C0 源码、依赖规则、每次目标增删 | 源锁、编译产物、依赖树、JDK/OS/目标元组、新旧差异；独立核心仅JDK清洁编译（当前基线直接扫描）；依赖禁入规则和可反证测试（人为引入平台依赖需失败）；固定旧47、4356列等历史 oracle 依变更类别执行 | 任何未声明平台依赖、核心复制、旧锁被擅改、FAIL/未执行必需项→HOLD |
| A1 适配/API/映射/依赖 | 每支持目标独立真实Gradle Wrapper干净build和打包；有条件启动全新的准确依赖生成，不以Q1跳过项代替；JAR唯一入口、资源、版本元数据、SHA、class major检查；目标正例、错误MC/Loader/Java/缺必需依赖/过期映射负例，明确拒绝非宽范围碰运气 | 编译且正负例实际通过才是该目标的编译/装载资格；错误元组应在用户世界被访问前阻止 |
| A2 Registry/资源/Codec | 目标真实隔离server及client（若宣称client）载入；有效mod/维度/biome/方块/预设资源键及tag（不依赖不稳定数字ID）、编码解码重载同义、实际数据包上下文；缺键、重复键、未知字段/必需字段丢失、错误datapack/profile/维度上下界、旧键迁移映射反例；检查vanilla normal未改写 | 未识别必需绑定停止，不静默换丢失方块、生态、dimension或水语义；真实注册及加载证据缺失→HOLD |
| A3 坐标/数值契约 | MC→统一坐标映射，绝对负坐标、0/±1/±16、维度高度边界、海面基准、整数溢出、不同世界同种子、跨世界缓存；H0/最终水/未知值不混用；相同地理规则核心输出不因目标Loader改变 | 任意绑定、单位、边界、符号、未知语义错配→HOLD；无需在不同MC数字ID上追求假字节一致 |
| G1 核心/方块/阶段/调度修改及每新增目标 | 在真实server中生成同一冻结目标坐标集 FULL chunks，含跨区域/负坐标/山河湖海/过渡（每种子预先有代表窗口，历史16区块/4356列应保留且扩展邻居，不以其单次代替全覆盖）；比较冷缓存、暖缓存；正向反向顺序、单/多线程或目标真实调度路径，重启再读；输出阶段CRC、canonical NBT字段diff、所有差异与数量；MC生态、装饰、结构、流体 tick 及跨区块写入尤其需审查 | 同目标同规则同输入权威状态必须0未解释差异；不把原版随机噪声当TW豁免。传输/压缩、时间戳等仅在事前声明语义无关并记录完整原始差异时可规范化；未运行FULL、缺结果的GameTest NO-SOURCE、跳过检查非PASS |
| G2 同规则旧/新接缝（含不同MC） | 一份冻结旧版真实世界复制件做A/B旧→新；已有区块（用户编辑、结构、入口、实体、POI、玩家和地形）不改语义；对交界两侧跨多个区域/正负轴，至少覆盖平原至山河湖海中代表风险边界；检查高度图、坡度、水体连通与水头、岩性与植被分界、区块数据及实体；分别生成新邻区与未升级旧算法对照；保留俯视/斜视/剖面/实际视角证据 | 不是要求世界全平：不允许版本造成未经批准的高度墙、水头跃变、旧块被重算、截断河流或跨边界物料重复。阈值在真实旧版基线和地貌风险上预先定义；同目标如承诺精确无缝，则边界字段必须相符。改变生成规则须用户明确迁移或新世界政策 |
| S1 任何世界/schema/版本/注册改动 | 启动前预检现存核心规则/存档 schema/MC DataVersion/Loader/pack/dimension/registry 兼容。未知未来版本、损坏 NBT、缺必要字段或被删方块/biome、错误身份、旧JAR回退未迁移路径至少各一反例；使用只读副本或独立工具检查原世界文件树前后SHA、真实进程退出码与错误提示。测试未获授权目标不写原存档任何权威文件 | 在原存档写入前拒绝而非首次存档后发现。Loader依赖检查不能保证阻止 vanilla 加载/DataFixer 写；如无法证明足够早期的游戏钩子，强制有外部离线预检/用户备份、新世界限定。不能把读取时产生session.lock的目录级副作用假装为零写；分开验证原件完全未动与临时测试副本文件行为 |
| S2 明确支持的旧→新迁移／恢复 | 仅隔离完整复制件，备份原sha清单和恢复验证。迁移幂等（已完成重跑不重复），旧）读取新 schema 失败，无自动降级；注入损坏、磁盘满、权限拒绝、独立进程竞争、临时写中断、发布前后kill/restart、commit成功但清理失败。启动后从权威epoch读回，二次更新恰好一次，验证完整源数据/玩家/实体/方块/物料收支等语义与预计差异清单；恢复备份需真打开旧版并核对 | 任一步业务状态不确定停止写入并保留恢复证据；只允许旧完整备份或新完整已验副本，不批准部分转换；无法验证Windows/Unix文件系统或断电测试分别标UNVERIFIED；不自动对真实用户存档操作 |
| M1 列入支持矩阵的第三方/客户端兼容 | 独立 clean profiles，目标Loader+准确mod版本，先纯净server/客户端，再加入每个已声明依赖，必要时组合；有新增方块则客户端资源/模型、协议或注册同步；近远LOD与原始权威是否同源，若用户使用DH/Sodium等仅在对应目标实际运行后宣称支持 | 非必要第三方不绑核心；未测试组合不承诺通用兼容；不因优化/光影隐藏地图错误 |
| P1 新目标、核心热路径、缓存/线程或实际区块改动 | 每轮单种子/单性能会话（该会话包括同固定环境该目标 baseline/candidate 的对应窗口）；记录生成P50/P95/P99、吞吐、CPU/RSS/GC/MSPT、资源与缓存生命周期、异常；授权前预定容忍范围/必要最低性能并保留原测量条件；慢/失败不删除核心机制规避 | 未定可靠基线或未跑真实性能时UNVERIFIED，不用估算冒充实测。稳定性/必要性能门槛失败不发布 |

跨目标比较原则：同生成规则的纯核心用原语义及固定环境精确数值 oracle；编译器/目标JDK不同不以 class bytes 跨版本相等为普适要求，但相同冻结环境的历史class锁必须保留。跨MC DataVersion/格式变化用规范化的结构与语义（资源键及标准状态属性）和已批准的转换差异；原旧世界备份仍保留完整原始字节SHA。任何被规范化的项必须保存原始数据，不可掩盖电路、结构、实体、物料、地形的变化。

## 4. 轻量持续集成与验收出口

- 单一核心代码库与每个真实目标单独构建配置；不需要现在部署矩阵自动化。第一个能跑通1.21.1的工作流后，才为实际新增第二目标复制最少的版本参数和窄适配层。每个目标的缓存key至少包含 JDK、Gradle、MC、Loader、mapping、依赖锁；不可跨目标捏合已编译类。核心编译一次复用同一版本结果，不同 JDK目标针对性重建。
- PR 快速门：C0、适配改动A1的最小编译与单位反例。快速PASS只说明局部门通过，默认HOLD。
- 集成门：C0+A1/A2/A3、G1及受影响的相关历史回归。以实际Server FULL/NBT 与独立审查证明所有当前目标通过；GameTest报告发现数、必需/可选测试及失败/跳过数，不能只有进程exit0。
- 发布门：本目标完整风险门、存档声明对应G2/S1/S2、第三方声明M1、P1，核对候选SHA、写权已交回、项目负责人批准。建立可审查状态列：PLANNED / COMPILE_ONLY / LOAD_ONLY / NEW_WORLD_QUALIFIED / SAVE_UPGRADE_QUALIFIED / RELEASE_APPROVED。状态按具体元组和旧→新方向，非单一总分。
- 缺少授权或设备时清楚标记NOT_RUN/HOLD，不自动接受EULA、引入新依赖、运行用户世界、迁移或正式发布。不增建一套独立管理制度，可用既有生产流水线任务简报记录上表触发项、必要证据/退出码、已知未测项。

## 5. 依据及界限（官方一手）

1. NeoForge 1.21.1 [Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/)：依赖版本范围描述Loader可接受条件，不是运行/存档兼容证书。
2. NeoForge 1.21.1 [Registries](https://docs.neoforged.net/docs/1.21.1/concepts/registries/)：世界数据包动态注册与Codec、RegistryAccess需按实际世界识别；因此只依靠Loader初始化或静态整数不能证明世界注册正确。
3. NeoForge 1.21.1 [Game Tests](https://docs.neoforged.net/docs/1.21.1/misc/gametest/)：GameTestServer需显式命名空间，退出状态取决必需测试失败；确有真实测试和实际发现量需另记。
4. NeoForge [SavedData 1.21.1](https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata/) 与 [SavedData 1.21.11](https://docs.neoforged.net/docs/1.21.11/datastorage/saveddata/) 可见保存API签名/上下文差异；这仅是变化例证，不承诺后一版本可适配，也不假设代办自定义 DataFixers 支持全部TW数据。
5. NeoForge [1.21.4→1.21.5 Porting Primer](https://docs.neoforged.net/primer/docs/1.21.5/) 表明GameTest从之前注解风格向数据驱动的接口演进。每个目标真实API需要自身测试定义而非复制旧入口。

## 6. 交叉审查（候选原则与存档设计）

- LONG-TERM-COMPATIBILITY-V1.zh-CN.md：已核实修改后将最小世界身份/规则/schema锁和拒绝未知的预检提前为可写MVP的先决条件；明确 vanilla 先期写入可能避开模组钩子，跨 DataVersion 需要原始NBT及规范语义差异。通过设计方向审查。
- SAVE-VERSION-MIGRATION.zh-CN.md：固定每世界旧规则、版本轴分离、外置离线预检、独立冷备和 staging、副本验证、保留旧源及实际 rollback、原子切换依文件系统实证、异常后读权威，科学有效。两个范围限制：既有锁/活动pointer只协调受控本机或启动器遵守协议的进程，不能声称跨未受控机器或所有同UUID副本的全局唯一写权；普通不变更的启动只做身份/规则/环境的轻预检，不必扫描全部区块/全树SHA或重复冷备。全量审计只触发实际迁移与新增风险；外置原子pointer只是可选未来实现，停机人工明确指向已验证副本亦可。不得先建全局事务框架，也不将当前研究 checkpoint 的单文件原子性等同整世界耐久。

- CORE-AND-ADAPTER.zh-CN.md（冻结SHA256 b0785ffe2e355a4018abb30c2750c4b7d0369e9b982e23431d97c058c3f4ce6e）：已阅读全文并抽核实际TectonicContext坐标契约和StageCombo115逆依赖。对36/105边界、研究验证隔离、OS I/O与Loader不同概念、同一编译边界的真实包环依赖识别，以及第二目标出现才抽共同适配、禁止替换vanilla normal的路线，PASS。其诊断编译和初期单个FULL作为逐步实验，不是完整发布门；真正终端Hn/水态及世界身份预检应先就绪，最终要走本文件风险矩阵全部适用门。未发现要求立即广泛重构或虚报跨版本支持的条款。

**独审结论：候选设计审查 PASS，研发实施与工程兼容实测状态仍为 HOLD/UNVERIFIED。** 本轮三份设计和总纲已经交叉核查，前述两项世界启动/预检建议、受控锁边界及避免重复全量备份限制已由根Agent纳入最终V1（未修改正式协议）。当前Q1编译证据有明确积极作用，不能虚构其他MC、Loader、旧世界迁移已通过；不能凭缺失实现给正式成熟度高分。仅本审查文件新增，其余不改；未执行任何游戏、平台构建、实际迁移或GitHub写入。

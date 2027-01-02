# TerraWeave A′ 存档身份、版本与迁移契约（设计候选）
**状态：HOLD / 研究设计，不是实现或正式兼容声明。** 本轮仅编写本文件，不修改源码、游戏注册表、现有存档或远程仓库。目标：将来在 Minecraft Java 1.21.1 / NeoForge 21.1.268 / Java 21 上安装同一 TerraWeave 模组新版本时，已有世界默认继续其原明确生成契约；其他游戏版本、存档格式、方块映射和生成规则各自独立拒绝或验证。不能将 A′ 研究源码可编译等同可玩模组，不能把旧 R11/R12、Vanilla 或其他世界当作已有 A′ 正式存档。

## 1. 已实证的源码与边界
固定远端提交 [c262bfdb6a9ac47a4be6c9b37a43efab6b420d07](https://github.com/1234sedge/TerraWeave-Private-Development/tree/c262bfdb6a9ac47a4be6c9b37a43efab6b420d07)，实际用 GitHub 连接器按完整提交读取源码和交接文档，固定提交题为 `research(OB3-R1): archive condensate transfer, precision repair and review [HOLD]`。基线亦在本地冻结源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3 中；本轮只读检查现存历史日志，不重跑游戏或存储测试。下列文件为远端真实路径，Git blob 指纹可独立再核：

| 真实文件 | Git blob SHA | 能证明什么 / 不能证明什么 |
|---|---|---|
| `pilot-root/payload/src/core/tw/core/WorldKey.java` | eb9197c7632e2aced6394cd900edc579cef095b3 | 四字段不可变 record：identity、seed、dimension、rules，非空/非全空白；没有 UUID 持久化、格式版本、运行环境或兼容矩阵。 |
| `pilot-root/payload/src/verification/WorldKeyContract.java` | 864c28758e51ac92d9869783e643a041b4865e6f | 真实旧验26 checks；四字段差异隔离，且明确保留部分非空控制字符和长文本的历史兼容，不能擅自收紧旧 record 当作迁移。新磁盘契约应另行严格边界校验。 |
| `pilot-root/payload/src/core/tw/surface/SurfaceContract.java` | 53b4ba7f745ae059faaa7d02794355d5fcd37777 | L19–40 VerticalProfile 含 WorldKey 与版本、绝对Y上下界和海平面参考；L95–104 CandidateRevision=profile/producerVersion/epoch，stage为研究候选；L182–193 量化前严格核对完整修订、绝对柱和水位语义。不是生产 GeneratorRevision、没有世界存档持久化。 |
| `pilot-root/payload/src/core/tw/geo/TectonicContext.java` | 3f3fd5ab3b9e4828a530f23467ad960f5ae5ace0 | 源头从 WorldKey 接收身份；地质计算 Scratch 使用 world.seed()，Session 固定创建线程，关闭后不可用。未来实例分离应继承此所有权，不把新运行 UUID 混入随机噪声破坏同种子地貌。 |
| `pilot-root/payload/src/core/tw/land/CheckpointCodec.java` | 3f9ef64faf3c33b203e49c9492b1e04b0a2f82e8 | MAGIC=0x54574C33、格式 VERSION=1，64MiB硬限；WorldKey、sourceStage、sourceVersion、iteration、declaredClosed、完整精确库存、尾 SHA256；拒绝不支持格式、损坏、非规范编码。此摘要仅检测损坏，不鉴别恶意重签。 |
| `pilot-root/payload/src/core/tw/land/CheckpointStore.java` | fe376e461050212a6ecbee9600ad3b3dacff2707 | 信任专用目录的 land.chk 与稳定 land.lock；JVM单许可、OS文件锁、缺失/未知侧锁或目标拒绝、旧 Snapshot 读取、临时文件 force(true) 与 ATOMIC_MOVE，禁止非原子降级；异常可能发生在发布后，须重读权威再决定重试。只覆盖该单文件协议，不是多文件 Minecraft 存档事务。 |
| `pilot-root/payload/src/core/tw/land/EpochSettlement.java` | 46ceab163c314e788d80ad6704ec8ec8a355b6bc | manifest 内完整 expected Snapshot、owners/topology，包核对 WorldKey/sourceStage/sourceVersion/iteration，闭合才发新 Snapshot；过期前态不得双重结算。这是地表有限域研究事务，不是跨平台世界迁移。 |
| `pilot-root/build.stdout` | 488d382fe5ce957c34e197b3e321a0c6e530ff4b | 冻结历史36 core+69 research/verification=105源，456 exact class，47 legacy门控；其中 Unix checkpoint group：47 checks/5拒绝+16014旧断言、17实际协议、48恢复/UNKNOWN。 |
| `snapshot/baseline-02d90ae/optional-windows/src/platform/tw/land/WindowsCheckpointStores.java` | 94a58026ee0a626c15da32cca5f66373e404ffa7 | Windows 是另行显式平台侧层，不是任意文件系统都有效。上述本地 Unix 回执明确 WINDOWS_NOT_RUN。 |
| `snapshot/baseline-02d90ae/q1/src/main/java/com/terraweave/aprime/q1/DiagnosticMod.java` | ee292dc78f706646428cd3d00c094a066d5eb5be | Q1 独立诊断 mod 只记录 WorldKey/SurfaceContract 类名，未访问世界/注册表/存档；NOT PLAYABLE。 |
| `snapshot/baseline-02d90ae/q1/src/main/resources/META-INF/neoforge.mods.toml` | a791ae1810d42f75c64e621ef9eb261dacc60e43 | modId=terraweave_aprime_q1，0.0.47-q1.research；Minecraft [1.21.1,1.21.2)，NeoForge [21.1.268,21.2)。依赖范围非存档兼容承诺。 |
| `snapshot/baseline-02d90ae/q1/src/main/resources/META-INF/terraweave-q1-source-lock.json` | 07b04ef0bc834fec26ea8deed0427ff5b1a99581 | Q1 实际绑定旧47源锁 e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b，与当前新地理冻结源锁不同。 |
| `snapshot/handoff/TW-Q1-Q4-Readonly-Handoff-20270101-2308.md` | 41f8524d84e365108d09b2074a2acdb497fc894a | Q1–Q4 A2b.1 上游交接实证及限制，不同源锁不可混用。实际 Q3/Q4 原Java未在所核仓快照直接取得，本轮不能称重新读过其实现；只按该交接证据报告，待电脑端原件重核。 |

本地历史 `pilot-root/clean/gate-logs/checkpoint-unix-compat.stdout` 记录旧读取者看到完整旧快照、硬链接/符号链接拒绝、2线程/1写JVM/1持锁OS时仅1次发布、恢复后精确一致，16014断言（10000微步+5904恢复路径步）；`checkpoint-unix-protocol.stdout` 17项证明侧锁丢失、已有/非规则目标、启动前提交不得自动制造锁权威；`checkpoint-recovery.stdout` 48项证明受控发布前/后故障及真实 Linux exists=false、notExists=false 仍拒绝（注入故障并非自然断电）；`land-threads.stdout` 并发结果 FAILED_NO_PUBLISH/VALIDATED_CLOSED epoch=1。这些结果并不证明 directory entry fsync、断电持久性、Minecraft NBT/region/玩家文件全体一致、Windows 本机或网络盘。

旧47实际诊断链交接：Q2隔离服正常停止，临时 level.dat DataVersion=3955，三维仍原版生成器；Q3读真实两种子共28条原始列读数（含重复）、实际竖向 datum [-64,320)、海平面63；Q4-A2 后台只读6912柱/27区块坐标足迹，未向游戏申请这些区块；Q4-A2b.1 新控制器真实服 NOT_RUN。Q3的 WORLD/RULES/PROFILE 和 read-only worker 是可借鉴数据契约，不是生成接管或存档迁移。当前实际 A′ 没有可依赖的正式生成版本历史或 Minecraft 存档读写迁移器；这里所称 GeneratorRevision 为**拟议**类型，不能把研究 CandidateRevision 直接认作生产版。OB1–OB3-R1 的地表接收槽也不是 H0 真实水权威、不得写回游戏水位。

## 2. 最小、相互独立的身份与版本轴（提议）
一个持久化 `WorldManifest`，一个游戏适配层加载的不可变 `WorldContext`。核心保留现有 WorldKey 价值契约，新增生产语义由适配层负责；不要为了版本化复制每套算法。下列各轴分别判定，不得以 modVersion 替代所有轴。

| 轴 | 含义与所有权 | 变化处理 |
|---|---|---|
| worldId / seed / dimensionKey | 首次批准创建世界时写 UUID；同一世界移动路径不变，seed 为64位有符号整数，维度为完整 ResourceLocation。复制世界须明确 clone 流程新 UUID，原几何 seed 不变。worldId 用于所有权/缓存隔离，不加入地理 RNG。 | 同种子世界不共用库存；修改 seed/维度 datum 不视为同世正常升级。UUID/目录/level.dat 不符 HOLD。 |
| generatorRevision + generatorContractDigest | 每维生产生成语义的不可变版本，确定地质/地形/气候/水文/侵蚀/生态/装饰/量化、单位与坐标、算法顺序、地理/世界预设配置和有效 worldgen datapack 的闭包，包含已存阶段的兼容语义。生成器 ID 可通过单一明确的兼容 dispatch 选择；digest 用规范生成契约得到，与 JAR release 不同。 | 改地貌、随机序列、默认配置、世界尺度、垂直 datum、方块选择、生成顺序、实际有效世界生成数据，应提升对应契约并按迁移处理；纯性能修复只有冻结输出、FULL 和旧世界回归一致才能保留 ID。不能用相同 ID 偷换算法。 |
| gameRuntime / vanillaDataVersion | 运行环境 MC1.21.1、NeoForge21.1.268、Java21；各存档文件自身 DataVersion 及真实维度定义来自游戏；mod 依赖版本范围不代表实际结构兼容。 | 未来游戏升级独立准入；只允许明确验证的旧→目标 vanilla/NeoForge 读写路径，禁止直接降级 DataVersion、猜测 DFU 自动覆盖 TW。 |
| twSaveSchema / checkpointCodecSchema | TW 世界 metadata、chunk provenance、区域演化库存，各自有持久化 schema。世界 manifest 有独立封装 schema；CheckpointCodec=1仅为有限 land 研究 checkpoint 示例，不充当整个游戏存档格式。 | 版本差异只走白名单离线转换，明确支持源/目标，保留原精确库存和单次结算；未知版本、丢字段或损坏拒绝。可重算缓存不是持久化物料账。 |
| blockMapRevision / registryContractDigest | block/item/biome/entity/blockEntity/structure/维度键及 block-state 属性集合/必要含义，实际生效 datapack 与 worldgen codec 定义；生成材料映射另列。名称用稳定 namespace:path 而非本进程数值 ID。 | 新 ID/别名/属性、移除/改名必须能解析所有已存引用；任何找不到数据的安全性不靠将未知方块换 air。别名映射/转换经过独立批准且保留 inventory 与 block entity NBT。材质仅改纹理且不改地貌/registry，则只需资源版本；若颜色是实际另一种方块选择则不是纯纹理更新。 |
| buildArtifact / resourcePack | 用于构建溯源、发布与重现，不是世界语义的版本。 | JAR SHA 变但生成契约未变属于可能兼容的实现更新，仍需测证。不得将每次构建 SHA 当作生成器 ID，使无害修复都被迫迁移。 |

最小 world key 映射：`WorldKey(identity=worldId,seed,dimension=完整维度键,rules=generatorRevision+"@"+generatorContractDigest)`。现有 core 其余接口保持，不把 Minecraft API、存储和新版 Gate 反向引入地理域。由世界 owner 验证一次固定的真实 registry/datum，纯 worker 仅接收不可变 WorldContext；缓存键包含四字段与完整必要 lineage，地理输入改变时废弃整个相关版本命名空间，停机后清理；缓存失效不得删除权威 checkpoint。对重新载入 datapack/配置：涉及生成、registry 或持久化契约的变化禁止热加载替换已绑定版本，须走停机准入。

worldId 不是路径、世界名、seed 或当前登录用户；同 UUID 的备份不能并发作为可写原世界使用。clone 仅在离线、批准、检查原库存 lineage 并以明示新 identity 重签合法引用后办理，无法安全映射则 HOLD。已有无 TW metadata 的世界若是 Vanilla/其他 mod/r11-r12 旧世界，先识别其现有原生成器，不自动建立 TW 世界权威。

## 3. 方案比较与决策
| 方案 | 一致性/成本 | 结论 |
|---|---|---|
| A 每世界固定旧生成器 | 同版本/seed/维度/配置仍应与旧邻区一致，零迁移生成器风险，旧已存块不重新生成；代价是少数仍支持旧世界必须可获得原生成器实现和配置。支持矩阵之外拒开，不以重复复制全部新旧机制保无限兼容。 | 默认采用。纯 bugfix/性能更新只在旧契约真正等价时复用实现，否则 pin 或显式迁移。 |
| B 显式离线选择新版生成器 | 新地理价值高，但未生成区域接合、旧未 FULL 区块、跨边界水流物料、结构延伸、旧材料和 epoch 结算均有风险；须版本接口、边界合同、必要逐块 provenance 与长期回滚。 | 仅在完整真实集成与已审查路径后 opt-in；未实证默认 HOLD。 |
| C 自动全世界重算或通用“混合平滑” | 会破坏旧建筑/玩家改动、流域因果、存档兼容，且伪造用户同意。 | REJECT；不作为兜底。 |

为避免永久技术债：首个正式版本就建立单一版本契约；兼容实现只保留明确支持窗口内具有实际用户存档的 revision，按需要共享稳定算法组件。若原版本不再支持，提供原运行包/备份路径或明确 HOLD；不为所有未来组合提前造插件化框架。暂只有研究，不新增任何旧生产生成器。第一阶段实现优先 world identity + 版本检查 + 安全备份验证；第二阶段才允许 schema 迁移，第三阶段才研究 generator opt-in。不要把 B 所需的逐块混合框架提前塞入 A。

## 4. 磁盘 manifest（设计示例，不能直接写入当前存档）
建议启动器/离线 preflight 读取 `<world>/terraweave/world-manifest.json`，它是唯一版本权威，而非服务端启动后用默认值猜测。服务器内部只加载该校验后的不可变对象。NeoForge 1.21.1 的 SavedData/Attachment 可用于运行中的辅助版本索引/逐块证据（需实际验证其生命周期，并避免第二份可变版本权威）；SavedData 在 world load 后可能才读或建立，不能单凭 ServerStartedEvent 保证在任何写入前拒绝。因此第一层必须在启动原版服务器之前、独占停机目录中完成；启动后首次生成、载入维度、缓存/worker 调用再验证真实环境一致，验证失败时不启动生成工作并停机。任何不能控制潜在游戏先期写入的兼容检查只在临时世界副本运行，不将源目录暴露给游戏。

以下例仅表达必要字段、实际 schema 版本和 hash 是占位示例，不是项目已经拥有的正式 world save；manifest 中的 UNKNOWN/占位符在真正 Gate 全部拒绝。

```json
{
  "manifestSchema": 1,
  "worldId": "8533a7c1-7f0d-459a-a3af-84befe65c88c",
  "seedDecimal": "6542668978087074185",
  "generationEpoch": 0,
  "game": {"minecraft":"1.21.1","neoforge":"21.1.268","expectedDataVersion":3955},
  "twSaveSchema": 1,
  "checkpointFormat": "tw-land/1",
  "blockMapRevision": "registry-map.example.1",
  "registryContractDigest": "<actual lowercase SHA256>",
  "effectiveDatapackDigest": "<actual lowercase SHA256>",
  "dimensions": {
    "minecraft:overworld": {
      "generatorRevision":"example.1",
      "generatorContractDigest":"<actual lowercase SHA256>",
      "datum":{"minBlockY":-64,"maxBlockYExclusive":320,"seaReferenceY":63},
      "preset":"west-europe-green.example"
    }
  },
  "buildProvenance":{"artifactSha256":"<actual lowercase SHA256>"},
  "lastApprovedMigration": null
}
```

seedDecimal 防 JSON/JS 对超2^53长整数舍入；严格经过 signed64 验证和唯一规范格式。manifest 内不保存任意文件路径/代码/动态命令。

规范摘要：UTF-8，拒重复键、异常/超预算深度、无效 Number/NaN、未知 schema/需识别字段、无效 UUID/dimension/path、hash 非64位 hex、loose JSON 类型。摘要按明确 schema 规范编码（UTF-8，键次序、名称和列表排序规则、单位、字符串/数值编码固定；整数无多余零；不自动丢未知字段）。生成器 digest 按声明的生成输入完整有效闭包计算；datapack 列表以实际优先顺序解析，不仅仅 hash 文件名，不把目录顺序、时间戳等无效差异引入世界语义。不能完整确认有效依赖/registry 数据时 HOLD；对旧生成规则精确支持应靠公开可验证的实现/源锁/回归，而不是用户自行修改 digest 来授权。如果摘要算法变更需 schema 迁移。世界版本 authority 属于批准的安装/发布清单+世界 manifest 的结合，不凭磁盘自报身份自动信任。

升级事务使用另一个**短命的**离线迁移清单 `migration-plan.json`（保留签发和复测证据，非长期第二权威）：
- migrationId（唯一），原 worldId、源 manifest 完整 SHA256/ generationEpoch，目标 manifest 完整 SHA256/ epoch+1，源/目标 artifact+环境+schema+registry 指纹，已支持的转换 ID。
- source backup ID、完整目录树路径/大小/digest 摘要、可恢复性测试证据；candidate 目录的目标摘要与 expected 状态是两个独立集合。
- allowedChanges（如只允许 TW metadata）、预定旧数据保全范围、原/候选测试报告，用户明确批准对应 plan SHA。
- commit receipt 状态 `PLANNED / STAGED / VERIFIED / COMMITTED / HOLD`，永不重用 ID。记录只用于恢复与审计，最终可写权威是经过独占锁校验且激活的唯一世界。
- 若存在源版本读者、未确认 WAL/锁、目录冲突、manifest 无法读取/状态未知，拒绝执行；不得把 UNKNOWN 当 ABSENT 而初始化。

## 5. 准入状态机及原子迁移、回滚
### G0 离线只读预检
1. 明确迁移目标与授权，停服并确认拥有进程/资源已退出。独占稳定存档锁，禁止并行服务器/工具写；确认文件为普通可读目录，符号链接、别名、数据路径逃逸、权限不足、磁盘不足、异常文件/未知版本直接 HOLD。不能确定没有其他 writer 就不启动迁移。只读取必要 NBT、manifest、region 索引与所有持久化注册表引用；不可用压缩法掩盖未知。
2. 核实际游戏 runtime、实际 level/chunk/各独立数据文件 DataVersion、维度/seed/预设、源完整 manifest、所有旧数据依赖与旧 generator 实现有实际支持记录。明确区分没有数据的经证明的新建空世界与既有世界缺档；绝不自动推测默认旧 revision。
3. 比较所有版本轴：完全一致且历史门均已通过可 `READY_PINNED`；源/目标存在明确批准迁移路径可 `READY_STAGE_COPY`（仅允许副本操作）；其他 `HOLD_UNKNOWN / REJECT_UNSUPPORTED`。输出 machine-readable reason 和差异路径；不允许任何写入源世界。依赖库元数据 versionRange 通过也不能替代它。未知 registry ID、已记录数据版本高于目标、unsupported downgrade、schema future、不同 seed 均止写。

### G1+G2 完整冷备份和 staging
- 记录源文件清单逐文件大小+SHA，比对冷备份目录为完整独立字节副本（非源硬链接，不只备 level.dat）。包括 region/entities/poi、dimensions（所有维度）、level.dat*、data、playerdata、advancements、stats、datapacks、mod storage、权威 checkpoint/manifest 及加载环境/配置/注册映射版本清单。排除缓存或日志必须白名单证明可再生；不删未知文件。备份存不同目录/推荐不同介质，读回 CRC/manifest SHA及完整备份验证。旧环境和 JAR 必须可恢复。
- 在唯一新建隔离 staging 世界对**副本**执行白名单迁移，明确源→目的 schema；非必要数据原字节不可变。schema-only 不修改源或任何原版已生成块。registry 改名需显式无损映射及 block state/容器/实体/结构/POI等受影响全部引用验证；没有语义映射则拒绝。
- 迁移对同一源身份、epoch 与计划只能发生一次；重复 plan 绝不再转移地理库存。后续 checkpoint、缓存按 owner/revision 校验；只迁权威状态一次，缓存可丢重算。留未修改的源世界原路径和独立冷备份；不得覆盖原世界。

### G3 验证候选
- 先离线解析所有变更文件与必要旧文件，缺失、未知物料、异常格式、重复 UID 拒绝。使用独立解码/NBT 差分比较真实数据与计划，保全白名单原有块状态/实体/NBT/player库存等不受影响部分；迁移涉及 registry 显式检查每个映射是否等价/批准。精确库存量与源阶段有无合法变换回执。对候选执行固定 seed、生成器和目标运行环境的真实 FULL/重启/旧邻区回归，并验证改动范围与性能；候选服若发生世界写入处于隔离副本，记录候选最终摘要。
- 在候选验证后重新停服、清除活态 writer、验候选和旧源 manifest/快照摘要未漂移，项目负责人批准具体迁移计划+风险+证据摘要。没有任何理由以新版本测试 PASS 替代具体世界备份与版本检查。可在临时 clone 再做 restore-test，恢复测试不写原备份。

### G4 只发布唯一新活动入口，不对旧多文件目录原地改写
优先保留两个完整目录（旧 world、已验证候选 world），由**外置单一受锁的活动 pointer/启动配置**决定下一次使用的唯一目录。pointer 只保存受控相对目录 ID+manifest SHA+generationEpoch+migrationId，先在同一文件系统写临时、force 文件、读回核验，然后实际环境支持的原子替换；若目标已存在，JDK 对 ATOMIC_MOVE 与替换行为依 provider，必须实测原子替换目标成功，不可假定 REPLACE_EXISTING 通用。整目录和 Minecraft 多文件状态没有统一原子性保证，禁止逐文件搬回旧世界。若要求原目录名，宁采用停机人工明确激活经验证的新目录；对于不支持 pointer wrapper 或文件系统不支持已验证原子转移语义，保持 HOLD，不做普通 move/copy 降级。服务器在激活后重新预检 pointer 和目标 identity/digest，再绑定真实 runtime，任一错误停止。
- 对磁盘断电级耐久要求另有 fsync/目录持久化验证，Java 跨平台不保证所有 provider 均支持，云盘/NAS/Windows/Unix 分开测。当前 CheckpointStore 仅证明单文件受控原子性；不宣称全局耐久成功。
- I/O 异常可能已完成发布（例如 close/cleanup 报错）。先按稳定锁读取 pointer、源/候选 manifest、事务证据，再判：
  - pointer 精确旧值：源权威未变，可 HOLD，已验证候选可在重新审核计划后重试；
  - pointer 精确新版：新权威已发布，ID视已消费，不得重复迁移；
  - 损坏/缺失/不确定/第三值：HOLD，禁止启动任一为可写；人工从独立备份恢复后重新预检。
- 回滚是在重新停机后的另一次明确批准的指针切换，或恢复独立原冷备份为新目录，并使用原环境/原算法。不可将新版已写存档直接交给旧版读取。新版已经产生的玩家建筑和探索可能留在新版分支，需先保留新版副本，告知回滚失去新进度；不自动把新旧世界数据合并。绝不覆盖用户旧存档，也不把删除旧数据当作版本清理。

## 6. 旧区块与新区块边界
- A 固定旧生成器：已有 FULL 的玩家世界是权威，禁止重新生成/重新雕刻/覆写建筑；未完成 ProtoChunk/不确定状态不可按新规则续做，使用原有效 revision 及精确流水线。生成器支持范围包含装饰、结构以及跨区块写；若旧算法本身存在确定性问题（如历史 FULL 装饰顺序），仍为发布阻断，版本 pin 不能把旧缺陷变正确。
- B opt-in 的最低规则：对纯空未生成世界可批准更换整个生成器，但仍需证据确认无已生成块/历史物料；对含旧块的世界必须先搞清所有旧块、部分块和结构跨边界来源。以保留旧已生成块为硬约束，未来若支持混用，必须关联逐块持久化 generatorRevision 或明确迁移时冻结的生成区域索引（含 PARTIAL 状态），缺失或新旧冲突绝不猜测。使用读磁盘索引/NBT，不以数据库遗漏、当前加载区块或玩家足迹推断边界。不可在不受控 ChunkAccess 回调里 retro-generation。
- 边界需要同源高度/海平面/河网/湖泊与地下水约束、区域物料连通及生态/结构安全。先建物理地理数据契约与区域对齐，考察两侧相接的高程/坡度、绝对坐标、流向/水头/跨面收支、洞穴与结构/装饰覆写、近远景。任何桥接或过渡算法都必须是已批准的新 generatorRevision 的确定性系统规则（其半径来自物理依赖，而非固定每次临时平滑16块），且只能写允许的新区块，不得靠重设旧高程掩盖问题。既有世界当前无经验证新旧地理 owner 和接缝协议，**B 对已有地形世界现阶段 HOLD**；新世界是合理替代。
- 版本或 datapack/registry 变更含语义不兼容时，不承诺视觉自然无接缝或旧世界可玩。全局连续性需实测实际世界；单个 H0 样点或 CPU 图不能替代 FULL 数据。

## 7. 最小迁移门与验收案例（待实施，所有此节均 UNVERIFIED）
| 案例 | 必须验收结果与证据 |
|---|---|
| 真新空目录；存在但无 manifest 的 Vanilla/旧TW/损坏目录 | 仅经授权新空可创建版本 metadata。既有原版可原版路线打开，但 A′ 接管 HOLD；无 manifest 不算新。用读前后所有源文件 SHA/mtime 验证无写入，进程不启动旧世界。 |
| 同 seed 不同 worldId、同 UUID 不同 seed、同世界改名、目录副本同时写、不同 dimension、旧 epoch token | 隔离；不同id不得串缓存/库存，改名不改原世界地理，双 writer 拒绝，过期请求不产生写入。无权注入任意 WorldKey 替代真实环境。 |
| 仅 release/纯资源变，同 generator/hash/registry；纯性能实现变化 | 用两独立种子不同生成顺序、缓存冷热、EA/DA、4356列冻结、实际 FULL/NBT/重启原旧世界副本。写保护源；旧块实际方块/资产语义/玩家数据不受损；性能独立一轮一seed并记录 P95/P99/MSPT 与旧基线。 |
| manifest/hash缺失、重复JSON键、未来schema、损坏NBT、registry未知、datapack priority变化、MC DataVersion太新 | 在真实源目录启动任何游戏之前稳定拒绝，提供精确原因；不默认 schema、不空气替换、不把高版本 DataVersion 改小。 |
| 允许的元数据 schema1→2，合法 checkpoint 迁移、坏/超预算输入、重复 migrationId | 新 schema readback、原源 byte-identical，未计划数据或物料零改、旧 checkpoint 的版本校验，重复不会重转物料；不能证明闭合/精确单位则拒。 |
| 同文件系统/跨文件系统/权限失败、source drift、锁冲突、发布前后异常、真实进程 kill/restart 与故障点 | 旧或新 pointer/目录只有一个可写权威；未知 HOLD，旧源和冷备份全部可恢复；模拟与真实分别记录，真实断电能力另测。Linux/Windows分别用实际 FS 平台验证。 |
| 已有区块内外邻区、负坐标、区域/多维边界、旧结构跨区块、旧 PARTIAL、新旧湖河/洞穴边缘 | A 旧规则自然基线应不退化；B 只在候选中测，具体接缝门禁需有预注册阈值/零非法断裂、零未批准旧块改写和物料收支证据。未建 B 接缝机制本节保持 HOLD。 |
| rollback 已发布但有新进度、恢复失败、原版本 artifact 不可得 | 无法证明原环境可恢复则不批准迁移。用完整备份启动独立原环境，精确回读并再次探索；新版 progress 分支保留，报告不可自动合并。 |

建议 Gate 输出：`status,reasonCodes,actual/source/target versions,worldId,dimensionKeys,sourceManifestSha256,backupManifestSha256,candidateManifestSha256,plannedChanges,unexpectedChanges,gateResults,when,approvalId`。通过只表示对应检查；任何未执行项目一律 UNVERIFIED。第一项实现验收目标不是升级后的景观评分，而是错误不写源及可靠恢复。整个发布仍依真实 game/NeoForge FULL/性能/确定性和独立审查；分数不得抵消。

## 8. 依据与下一步
- [NeoForge 1.21.1 SavedData 官方指南](https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata/)：运行中级别数据存取、显式标记 dirty、按维度保存；不提供跨全世界迁移事务证明。
- [NeoForge 1.21.1 Registries 官方指南](https://docs.neoforged.net/docs/1.21.1/concepts/registries/)：动态 worldgen 注册表随 world load 读数据包并用 Codec 序列化；这支持独立核对有效数据而非仅 mod 版本。
- [NeoForge 1.21.1 Attachments 官方指南](https://docs.neoforged.net/docs/1.21.1/datastorage/attachments/)：可持久化逐块附件及 dirty 语义；附件访问可能建立默认实例，不能用于无副作用的离线只读身份探查。
- [Java 21 Files.move](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/file/Files.html#move(java.nio.file.Path,java.nio.file.Path,java.nio.file.CopyOption...))、[FileChannel.force](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/channels/FileChannel.html#force(boolean))：原子操作与写入持久化有文件系统条件；不等于整个目录断电事务。
- [Minecraft 官方 Java 世界备份说明](https://help.minecraft.net/hc/en-us/articles/40340122067085)：用户可保存旧世界备份；项目需更严格的完整校验与恢复测试。上述文献是设计依据而非 TW 实测。

推荐下一专项：先做只读离线 `WorldManifestPreflight` 研究原型与负例（身份、版本、读取错误、registry/依赖不支持、未知/重复等）。继续以三 Agent 逐项、单源码作者、独立审查、限定预算。真实游戏或源码接入须另行批准。当前没有新实现、没有新运行证据，不能为新版世界兼容加分；本设计待统一架构/独审和负责人批准。

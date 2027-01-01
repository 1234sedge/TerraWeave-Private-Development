# TerraWeave / A′｜四 Agent 共享工程交接：工程架构、可复现性、风险和验收

**用途：** 统一四 Agent 对已证事实、版本、接口与交付门的理解。本文件是只读工程交接资料，不含生产源码正文、游戏/存档、私人绝对路径、凭证。源文件、原ZIP或完整Git的外部分享需要项目所有者另行明确授权。哈希用于核对已授权的原件，不意味着任何人都有权下载。

**范围：** MC 1.21.1 / NeoForge21.1.268 / Java21；A′独立研究地理核心与诊断适配器。区别只读真实服务器观察、纯算法研究、真FULL生成、客户端游戏与可安装正式模组。目前研究证据不授权发行或改已有世界。

## 1. 唯一基线和真实版本身份

### 已入整合本地Git的冻结主干

| 项目 | 冻结身份 |
|---|---|
| 研究主干本地提交 | 02d90ae61cdd623514692485db580074fa76ade3 |
| Git tree | e932c7db26ce51b0b96b39c72bf09e2da4955413 |
| 完整Git bundle | TerraWeave-Aprime47-Q1-TW002-0002-Integrated-Local-main.bundle |
| 原件字节/SHA256 | 1060142 / a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd |
| 跟踪文件 | 174；历史记录零remote、clean；每次后续实际使用仍重新核 |
| 父版本链 | 517a84e7903a95387519812c2671d04da47ea5ec → 13e2360860e51a313958109bdaf4e76e1c9a2d5a → 02d90ae |
| TW002增量 | 前171个blob逐byte不变；仅tools/tw-002/README.md、q1_artifact_gate.py、test_q1_artifact_gate.py |
| 47源选择锁 | payload/source-lock.json SHA e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b |
| 源/fixture | 94 source（36 core，其余research/verification），43 fixture |
| 新鲜清洁编译见证 | 417 class，class list SHA 6fedf2fb9d1622b7718e86fea09d72fc605d6102a14bca513e1fa70eace3a5bc |
| 验证入口 | 原47 gate groups，60实际子过程（58正常exit0、2预期类型拒绝exit1）；另11 portable静态负例 |

Git基线是已整合的本地研究主干，不是可玩JAR或任意未来研究ZIP的HEAD。研究候选保持独立源码、验证和冻结记录；未独立审核且未获主协调合并批准，不得直接替换02d90ae。生成包不等于进入主线。

### 阶段证据链（按范围分层）

| 分支 | 已有成果/边界 |
|---|---|
| 47/Checkpoint v3b | 完整原47门；默认Unix持久层、Windows显式可选平台层。Linux真实存在性UNKNOWN双false受控拒绝；Windows该双false未观察，明确NOT_RUN。不声称抵抗恶意同用户TOCTOU。 |
| S2b3a/P3 | 2808真实研究来源标签、风向，不是真实蒸发/风速。旧验证器静态计数不可重入、源/类overlay锁不严格已修；2源/17class精确锁、8负例、4serial+6parallel同JVM实际门。 |
| S2b3b.1 暖P2 | 数值合同独立PASS、研究HOLD。97源（36core/8research/53verification）、43fixture、427class。source-lock 690a064aa7473f293461f32767543c259d1c8731d9ceff417973b54e7fec8afe；class list 604c5f925b61dae57ee8853791a92a6f0822d05655a06d75320fb5243b64e1c5。旧4ULP误判红绿、次正规明确不可表示；旧公式649个真值bit相同。 |
| S2b3c.1 空气参考面/高度权威 | 当前可核作者冻结候选SHA ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6；99源（36core/9research/54verification）、43fixture、433class；前97源/427class冻结不变。source-lock 1c3278aafc27bd2b9aebbb18b3587668767111c1f6820b5e5d89d52cb6849d43；class list 6746c69b390a392b30121b2e7760fdee73b57af9735ea31334c200b23b6b2bc2。作者报告373真位置、7767断言/37拒每序、3类型负编译及原47+11通过。本交接亲自核候选与源锁SHA，不重跑候选，独立结论以总协调正式验收为准。1156条件参考、336未决，不是真气温/气压。 |
| Q4-A2b真实服务器只读诊断 | 原真实两隔离服6912列、768旧中心逐byte相同；宏高/H0只读代理，非FULL生成。历史全机Java库存额外门17156消失真实FAIL，原因未知保留。 |
| Q4-A2b.1诊断工具 | 独立复评85/15（旧83/17），两个P2闭环，真实Win短fixture+两真实fresh预检；本新控制器未启动Minecraft，NOT_RUN。 |

上述各分支范围不同，不能平均数值研究、纯核心、诊断工具和完整游戏评分。仍HOLD，不是地形视觉或可玩验收。

### 重要冻结档案指纹（已授权输入才可使用）

- S2b3a原专项：1a510789fb252cbd9f761b56acc4b1c63f9fbaa51b666558147ae1b20c6657e3；P3工具修正：8cc40fedba5f70428ce54730fe3ff8cc17126b1ccae097ec83d1a87eecf15722。
- 保留缺陷的S2b3b原候选：39a0bd55f6325ac4c9e0ba8afdce4dd3cca1a74628045abb868c9144456f5eff。
- S2b3b.1 P2主ZIP：4526903B，5b3f87db8bcd4e9cbaaccd006b4fa3cd455a40cf62d3c983bebdcdab78fffe14；原始精度附包1964006B，d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9。
- P2独立工程主审查3490118B，52ddc7664e3491b8a807f1e43ba28947b2735dbb6c3f90ccf14c79f231f3d736；附包1954696B，fa70cdf1c04b5f4fd12b14605503192ef2c1bf08b17e4709080e7beae2946677。
- Q4-A2历史实际失败：63db2657db5bbf7db3c2a98ce7bce907b3ce21759fa4a8bbe7d5247a422548ed。
- Q4-A2b真实结果817514B，da217085c70e731059a715d9bcfa229b6e00a2b35f8184e200625a9aff0f73ee；原预检649157B，ff533b55a6be49b755f52cc030e1d543e3aa52958f61522bdc1a8d34578fbede；独立工程审查23061B，9eaca76fd23b7ac4a5ba37c154e6a619bedc5b8118de1a19fe5764fc528348f3。
- Q4-A2b.1候选660556B，69f4ae39fa74097588630d261da2c4c41c3531ac0d9ba1dd477f70a86270f66a；独立复核22418B，64e0acef00ac59af274ea843675c49432f4997e8faa3a571c8e8689f5a99b109。
- Q4-A2诊断JAR一直453317B，23b22b02105a1a692a1758335549553dd64d43ac8f5c33f51a7a71948afc10d0；278个Java21 class（259冻结核心、4 Q3、15诊断）。文件名含NOT-PLAYABLE，不安装，不注册TW世界生成器。

这些冻结原件及旧失败证据完整保存。若重复字节拆包，提供完整逻辑路径、size、SHA及对应档案内member映射，不用“之前通过”替代新复演。

## 2. 四Agent分工及唯一写者

四方共享阶段图、证据身份和数据契约，但每个任务范围只有一个明确实现写者。具体Agent由总协调分配，角色不绑定模型或厂商。

| 角色 | 可以独立开展 | 禁止 |
|---|---|---|
| 总协调/系统架构 | 基线冻结，任务分配，数据合同/依赖审核、集成批准、最终质量门 | 作者自审代替独立审查；未授权修改正式存档 |
| 领域实现 | 仅在独立实验副本变更已划定源模块，最小改动、RFC/ADR、回滚 | 覆盖其他Agent、副本不隔离、直接替换主干、临时修改fixture掩盖红门 |
| 验证与可靠性 | 独立隔离replay、旧/新同基准差分、边界/并发/性能、实际运行 | 改主源以“修复测试”，删负例，未经授权启动游戏或操作外部进程 |
| 独立质量审查 | 只读源码根因、独立数学/数据oracle，回归、架构、视觉和地理评审，P级与评分 | 同时写作者模块、测试数量或截图好看代替真实验收、替作者宣布放行 |

实际领域可以并行地分地质与地貌、气候水文、生态材质、验证审查。协调者记录本轮文件唯一写者及审查人。前一候选审核时，下一独立模块可研究接口/负例/可行性，但不可抢占不稳定上游或叠加未闭合的严重数据缺陷。审核阻塞合并而不必阻塞所有研究。

写入前的任务单必须包含：目标、base SHA/HEAD、修改范围、保留的成熟机制、资源预算、预计影响、验收、回滚、责任人。根因跨范围时先报告实证再由主协调调整分工。工作结束宣布停写、锁哈希后，下一写者或独覈才能接管。外部Agent只交独立patch和证据，不能直接覆盖工程；Codex只评价/建议，额度规则未满足或未知就由其他独立Agent接力，不伪称使用了Codex。重大公共接口、时空尺度、存档兼容、外发源码均遵循真实授权。

## 3. 真正可复现的工作流

### 环境

- Minecraft 1.21.1，NeoForge21.1.268，Java21（实际JDK21.0.13.1+2，class major65）。报告操作系统、JDK实际版本、Gradle/MDG版本、依赖散列。
- 原隔离Minecraft诊断实测Gradle8.9/ModDevGradle1.0.24/Parchment2024.11.17，已有锁定mapped artifacts与离线缓存。手机TW001示例Gradle9.2.1/MDG2.0.152且官方MDK默认patch另有差异，示例成功不能替代本项目全量构建。
- 纯研究统一入口只需Java21/Python3/合法冻结本地输入；不依赖MC/网络/渲染，地理核心不导入NeoForge。Windows可选JNA层不进入默认纯核心。
- Q4 Windows native诊断工具明确CPython3.12 x64（记录实测3.12.16），可信新独立工作目录和固定JDK/依赖，不能冒称Unix或任意Windows环境兼容。
- 若工具链、额度、权限或环境中断：保实际失败/检查点，继续可独立合法的纯工作。无环境、无实际测量就记录NOT_RUN。

### 入口及真实证据

以下是已验证入口的用法说明，只在授权、全新隔离目录使用；不在用户正在使用的正式项目、游戏/存档运行。

    git bundle verify <verified-02d90ae.bundle>
    git clone --no-checkout <verified-02d90ae.bundle> <new-review-directory>
    git -C <new-review-directory> checkout --detach 02d90ae61cdd623514692485db580074fa76ade3
    git -C <new-review-directory> fsck --strict --full

核HEAD/tree、追踪文件、干净状态；原件SHA、ZIP CRC、路径安全及唯一、完整manifest。每个source-lock选择唯一Java目标路径、角色、来源、哈希、排他原因、全部fixture与期望class。历史旧class只作bit oracle，不用来冒充新fresh build；验证与生产classpath隔离，不打包多个重复同名class。

47统一入口示意：

    python -B payload/research_entry.py verify --payload payload
    python -B payload/research_entry.py build --payload payload --out <new-empty-output> --gates
    python -B -OO portable-static-negative-test.py <separate-test-payload>

负例在专门测试副本运行，不对原件执行破坏性测试。原47组和11静态门都要保留，负编译需与预期错误类型及exit码一致，不可把任意失败当PASS。

S2b3b.1研究候选入口REPRODUCE-P2.sh，精确bundle+全新输出，原47/11、P3锁、正逆/同JVM与高精数值；S2b3c.1候选REPRODUCE-AIR.sh <exact-02d90ae-bundle> <new-empty-directory>增补空气参考scope及3真类型负编译。以授权真实源码及fixture锁复验，不用“计划上会跑”冒充已验。

原Q4-A2实际只读项目离线构建入口RUN-OFFLINE-Q4A2.ps1，使用固定JDK/Gradle和4 mapped artifacts；新Q4-A2b.1 checks/run-q4a2b1-isolated.py 以前序Q2/Q3/Q3.5的固定launcher及111依赖全部锁定为前提，--prepare-only / --preflight-only仅真实预检。--authorized-isolated-eula-run必须单独获得实际隔离服授权；不直接启动正式游戏、不进已有世界、不扩大权限。短fixture checks/test-owner-observation-cleanup.py 有预编译目录复演问题，见P3；只在新副本安排fresh输出。独立审查不得执行未知第三方脚本/按日志PID操作进程。

必须遵循：
- 固定UTF-8+LF原字节比较，Windows CRLF与Linux LF历史格式差异及canonical规则保留；只规范格式，不改值或降低断言。
- Python门以显式require/raise/SystemExit判失败，普通/-O/-OO不得绕过；预期类型拒绝检查具体错误。拒绝静态计数污染、同JVM非重入以及extra overlay源码/class。
- 保真实旧红、最小输入、独立oracle、旧/新raw、性能记录及源码/类锁；class仅LineNumberTable调整时采取真实classfile字段对照，不忽略整个class。语义变更另行评审。
- 原样保golden，更新测试只因批准的需求变化且保新旧对照；禁重算/删除失败golden掩盖问题。
- 相同原始证据可以哈希去重、按索引复原；超过包预算时分包或者获得特别授权，不删必要源码/测试/失败记录，更不能把研究证据包说成可玩mod。
- 每轮文档包含真实输入指纹、实际命令与退出码、样本/断言含义、新旧输出哈希、已确认与假设/未知、资源限制、未测项目。只共享授权的项目数据，私人路径/环境值/存档与凭证脱敏或不外发。

## 4. 回归和验收矩阵

| 类别 | 必测实际代表项 | 当前证据/未验边界 |
|---|---|---|
| 架构/依赖 | 单一权威、模块职责、无循环、type/owner/revision、纯core隔离平台 | 47 source-lock、11静态负例、S2b3c.1三实际类型拒绝；新接口审查仍以最终验收为准 |
| 数值/边界 | 真实Java高精对照、溢出/次正规/零/ULP、坐标与量化 | 暖P2旧4ULP误判已证，保守误差带与UNREPRESENTABLE门通过；原649旧接口真值bit一致 |
| 确定性 | GOLD 6542668978087074185、独立42及必要多seed、负坐标、顺逆/冷热/并发/重启 | P3同JVM4serial+6parallel，风向/来源正逆；有限海根七datum shift；不外推全世界FULL |
| 空间/水文 | D4 vs D8、完整共享面、严格坡rank、未知边不补、盆地唯一溢口/体积守恒、跨rev/预算 | S2a排水/S2b1储量/模型海根限定范围已有证据；实际水量、全球海界、真实蒸发未证 |
| 地貌演化 | 共享面只结一次，面积/厚度/体积守恒、库存非负、跨epoch、多步稳定 | 早期Slice红绿为参考；S3新完整因果链必须重新证，不能冒称已有真实气候与流量 |
| 持久/并发 | JVM mix，同epoch唯一提交、真实锁身份，异常发布读回、重启，硬链/路径权限/UNKNOWN | 47含Unix真实和Win可选平台证据。Win特定未知存在性未实际见证，正式世界保存未证 |
| 服务端/诊断 | 精确JAR/依赖、线程责任、合法own native handle、失败释放、正常save/EOF、隔离临时NBT | 原Q4-A2b两实际服只读6912列；Q4-A2b.1仅短Win与预检，未启动新服 |
| FULL/兼容/游戏 | 真FULL逐块NBT、顺序/并发/重启、旧新接缝、客户端、LOD、生存 | A′真正TW生成未证明；不能用H0读数据、原版临时NBT、CPU预览或R11s历史替代 |
| 视觉 | 固定seed/尺度/取样、俯视高度/剖面、多视角/真实游玩、对照PDF、不隐藏失败区域 | 尚无最终输出足以评分；视觉、风格相似度独立于工程 |
| 性能 | P50/P95/P99、CPU、内存/分配/GC、缓存/资源、真实吞吐/MSPT/异常率 | 有实际有限研究与只读隔离服性能观察；不是整引擎TPS或长期生产性能 |

按风险决定测试范围，非每个微小修改全重跑；核心权威/坐标/时序/并发/世界写入变化必含相关下游及真实约束。科学文献/优秀项目思想只作设计参考，具体实现用真实机制、许可和证据，不盲目移植。

重要历史失败须保留：

1. 暖P2：旧4ULP带不足，4096和21411等真实精度试验出现错误侧别。已审解析舍入界和外包保守区间（64u级、次正规最小量保护、nextDown/nextUp；严格带外才分类）；正次正规等不可可靠表示时明示UNREPRESENTABLE，合法零保留。数学误差界不是真实物理模型精度。S2b3b早期ZonalForcing只同公式提取、旧原值bit同；P2修复仅研究类与新增验证。
2. P3验证工具：旧静态计数同JVM重复运行翻倍，extra overlay未锁。新2源/17class精确锁、8负控、真实十次同JVM测试。不是新地理输出。
3. MarinePotential原P1：native datum63与target sea混用，真实整体平移-104/-128令根错拒。统一native权威并经七移位实际验；模型根资格依旧只是条件，不是真实海水。
4. 早期Checkpoint P0：竞争JVM内关闭其他channel破坏跨进程锁，导致同epoch双成功；统一锁所有权/真实文件协议、同JVM+跨JVM测试后才可进稳定。存在性UNKNOWN不能当不存在；不能为了Windows平台兼容放宽数据保护。
5. R11s历史FULL：同序zero，逆序21057方块差异。存在原版features、历史装饰跨区等因素；不能归因单一缓存，也不能当作新A′已发生/已修。未来真FULL追首次差异阶段。
6. Q4-A2b.1两P2：GetProcessTimes活态exit字段无定义，改保留handle wait为权威；旧finally异常会跳过close，新无条件dispose/紧急own Job优先且forced/UNKNOWN不PASS。真实Windows短例和独立旧6红/新7返通过。原旧全机库存历史失败不洗白，ambient观察无控制权限。新控制器未启动Minecraft。

## 5. 共享数据契约及跨模块接线

地理因果链：构造/岩性→宏观地形/初始床→基础气候与大气→水文→风化、侵蚀、沉积→土壤→生态/植被→地表材质。逻辑依赖非强制僵化执行；反馈必须有界、重算且可复现。不建万能DataManager、不重复权威。每次上游变更明确影响的下游、缓存版本/生命周期/旧receipt失效。

| 数据 | 应明确的共通语义 | 明令禁止 |
|---|---|---|
| WorldKey/seed/维度/规则 | 完整身份、配置revision、world/epoch隔离 | 只凭seed/坐标复用跨世界cache/receipt |
| 绝对坐标与尺度 | X/Z block绝对坐标、负坐标floor、粗细格转换及物理面；Y独立datum/profile和单位 | 近远地理不同权威，把水平尺度偷用于Y、混合native/target海面 |
| 当期来源与更新时间 | producer、所属world/阶段/revision/epoch/valid interval、immutable事实、消费者 | 隐式共享mutable、上游自修、过期权威参与下游 |
| MacroPrior与H0 | 宏高先验、H0初始床非终端；实体/void/未知和整格量化分开 | 直接H0摆方块，未知/无床当干地或0 |
| 水文根和容量 | 完整面/路径/来源授权；模型无限头和真实水/储量及未知边界分离 | 裸Sample/Result/Cell冒充授权proof，无根/floor低就赋真实海/湖 |
| 空气参考 | 同真实H0/producer/world/rev/epoch/profile/坐标/scope；候选2m offset与m/block明确假设；实际T/p/q/RH仍UNKNOWN | 海床直接算气压、另一seed旧热力、条件水头当实际水面 |
| 大气/水汽 | 风向标签只是研究方向/有限假设来源；真实风速、质量通量/时间/蒸发/相变/能量另有权威 | 方向冒充速度，假设标签冒充真蒸发/实际降雨和河流补水 |
| S3演化 | 岩性→风化→活动层→坡面迁移→沉积，一致面积/厚度/体积或质量及时间，面仅结一次，Hn变化重新证路由与参考面 | 多套高度/侵蚀修正、重复结算、库存未知当0、未知实际流量算真冲刷 |
| S4生态/材质 | 终端床、高程/坡度、可信水态/深度、气候季节/根区水、土层岩性及物源、生态适生性；缺关键字段DEFER | 以群系/噪声制造海河冰川，用色彩掩盖底层错误 |
| MC适配 | 合法线程/阶段/空间状态所有权，纯地理不读写World；正式生成/存档/结构/材质登记独立实测 | 只读ServerStarted诊断token冒充正式ChunkGenerator owner，跨域状态操作未建契约 |

所有协作输出标明事实/条件模型/明示合成/未知，不能给UNKNOWN找“默认0”或伪造值。并行Agent发现缺字段，提真实需求、必要边界、最小合同与负例交总协调，不另造同义权威。对暂未真正消费的场景不为了未来想象提前架复杂全局系统。

## 6. 性能、资源、风险与安全

每次先声明输入规模、线程/内存/持续时间、产物大小、超限处理及可回滚状态。性能用同环境、同输入、同口径对照，至少elapsed/CPU/peak RSS/分配/GC/缓存；大样本P50/P95/P99/吞吐和MSPT。有限海根17²/33²的初始化与遍历分别测；访问预算不等初始化/全世界成本。纯算法可合理并行、世界写必须遵循MC/NeoForge明确线程和生命周期。同样seed、规则、空间、缓存状态、线程/序列及重启不影响权威输出。

原两次Q4-A2b真实只读：GOLD/42捕获4.4585/5.0729ms；总22.843/22.968s，RSS peak905977856/736915456B。真实观察原阈值主50ms、每区2s/256MiB累计分配/512KiB结果，服务端heap1536MiB，2CPU提示，RSS2GiB，95/125s等待/业务期限。新控制器64KiB/line+read、4MiB日志，单nonblocking消费者；短fixtureJob128/256MiB commit不同于服务端RSS。以上仅相关环境测量，非硬实时保证/长期TPS。

只操作合法owner的私有Job/direct retained handle；外部ambient只读观察不授控制权。使用可信隔离目录，正常save/完整EOF/exit0/合法成员/终态release必须同时通过。forced/UNKNOWN不成为正常。保真实主错误及清理证明，不访问正式存档。

| 仍有风险 | 状态 / 最小后续门 |
|---|---|
| P3 Windows构造本地临时pipe复合close错误 | 独立同源码AST合成3标签第一close错，只尝试1/跳2；非真实泄漏或伤害。构造期所有临时句柄逐项attempt与保主错误/unknown，短fixture即可不启动MC。 |
| P3 后置证据JSON磁盘满 | 已cleanup后首JSON真实满盘可能丢失后续报告；独立AST合成验证，作者短例只注入sink ENOSPC不是真满盘。先独立输出失败摘要，逐项best-effort持久化，未确认明示，不另写无权限路径。 |
| P3 Q4短复演入口预编译 | 包含fixtures/classes/OwnedLifecycleProbe.class，test-owner-observation-cleanup.py固定mkdir(exist_ok=False)，fresh解包直接复演失败；历史固定JDK路径也阻碍移植。给全新输出位置/参数，保二进制锁，不覆盖原件。 |
| 高影响跨区/时序未来门 | 模型根实际水量、跨区非矩形长域互证、完整Hn反馈后空气/水文proof失效及真实时间结算尚未通过；实际消费前研究有限资源和同rev/面唯一性，不能为未知建巨型框架。 |
| 高影响气候水文未来门 | 真T/p/湿度、真风速、真实水源蒸发与潜热、雨量/河湖补给与跨时守恒未知。只能证明候选气候位置；下阶段绑定可信热力来源或明确未决，禁止由条件头推真实海/雨。 |
| 高影响S3/S4未来门 | 地貌统一物质搬运与库存、土壤/生态/材质、原版风格/生存及近远LOD仍待真实终态；按因果链、真实数据、PDF评价逐步接入。 |
| 正式release阻塞 | 真TW ChunkGenerator接入、FULL实际NBT/装饰顺逆确定性、存档/重启、新旧接缝、客户端、长期压力、真实生存和视觉未整体通过。保独立新世界并正式独验。 |

这些风险精确分等级与状态，不把潜在问题写成实际生产事故。无新高严重度缺陷的短研究验证，不等全模组安全或可玩。未来必要时以受控真实失败/最小修复为主，不做无实际需求的复杂设计。

## 7. 固定评价、门禁与版本

| 工程健康度维度 | 权重 | 主要证据 |
|---|---:|---|
| 架构合理性 |20| 模块边界、数据流、职责及源/生命周期 |
| 可维护性 |15| 理解与修改成本、冗余/复杂度、源/验证可恢复 |
| 模块耦合度 |15| 循环/隐式依赖、共享mutable状态及接口 |
| 数据一致性 |15| 单一权威、单位/坐标/世界/阶段/守恒/确定性 |
| 代码规范 |10| API/异常/平台合同、命名与边界 |
| 测试可靠性 |10| 真实运行、负例、独立复现与证据保留 |
| 性能资源管理 |10| 有界缓存/调度/资源、真实测量、并发 |
| 技术债管理 |5| 历史失败、废弃机制、明确后续处理 |
| 总计 |100| 技术债程度=100−工程健康度 |

遵守既有QUALITY-GATE及用户规则；若实际输入缺详细子项文件，说明依据，不发明额外封顶或变更权重。同根因不重复扣或奖励，版本增加/拆类/测试数量不自动加分。S2b3b.1独立恢复研究组合85/15（18/11/13/14/9/9/7/4），Q4-A2b.1恢复Windows诊断专项85/15（18/11/13/14/9/8/8/4），两个不是同一范围，不与其他Agent对子专项高分直接平均。

P0灾难级（实际数据丢失、安全越权等难恢复）；P1严重核心正确性/确定性/并发/权威问题；P2限定域但实证合同和验证错误、足以阻断相应专项；P3局部维护、证据/可复现性等低等级风险。以项目正式细则为准。按已证事实、合理假设、未测试分开，给源码位置和根因。严重已知P0/P1/P2不能批准相应范围正式合格，高分不能抵消；P3需明确风险及计划。研究HOLD可真实交付实验及证据，但不可冒充正式成果。

三个分数保持独立：
1. 工程健康度100及派生技术债，仅在已审核范围。
2. 地貌综合分=视觉美观65%+地理真实性35%，根据实际可比输出、固定采样、地貌文献和生存条件。
3. 用户最新版参考图册相似度单独评价，精确PDF/版本/hash由协调者核并共享授权材料。不机械复刻图册。

正确性、稳定性、性能、兼容性、生存体验均独立发布门。西欧自然绿色平缓、原版方块和生存风格是主要目标；需遵循最新用户设计和标定尺度，目标PDF/定量与实际视觉独审不能互相替代。没有真实可比最终地貌则视觉字段“未验/不适用”，不虚报分。

## 8. 每轮提交与下一Agent交接模板

    candidate/
      README-STATUS.md        # 用途、版本阶段、HOLD/批准状态、可运行/不可玩
      TASK-SCOPE.md           # base HEAD/SHA、唯一写者、范围、必须保留、风险
      RFC-ADR.md              # 根因、比较方案、选择理由、代价、下游和rollback
      patch/                  # 已授权变更范围，建议独立diff；完整源码须授权
      tests/                  # 验收入口、冻结fixture、真实负例及独立oracle
      SOURCE-LOCK.json        # 完整唯一src/角色/路径/hash/替换理由
      CLASS-SHA256SUMS       # 清洁Java21重编译实际证明
      evidence/
        commands/ logs/      # 运行环境/命令/退出码/原始证据；必要脱敏+原hash
        old-new/             # 首差异位置，旧红新绿
        performance/         # 实测环境、N、范围、CPU/RSS/GC指标及不确定性
      REPORT.zh-CN.md        # 已证/未知、P0-P3、八维/视觉未验、风险与回滚
      HANDOFF-NEXT.md        # 下一阶段权威、需要证据、遗留与可复演入口
      SHA256SUMS             # 安全路径、全部有效成员，无未知extra

遵循现项目既有文件命名和布局，不为模板重构。实现者完成后停写并固定SHA，独审使用原件独立复验；主协调批准合并，检查下游合同和各Agent范围。保稳定回滚、全部关键失败/未完成及可重复原始证据。游戏正式发行才提供实际可安装JAR与对应可复现源码、必要Gradle Wrapper/固定依赖，不将只读诊断JAR或研究模块装入用户游戏。

只在用户明确授权的新正式游戏包交付时执行保留最近两份的Windows Downloads清理规则，并版本对应清理旧报告；绝不扩大到云归档、研究证据、用户正式存档或其他目录。

每轮更新HANDOFF-NEXT，使下一任Agent不依赖聊天记忆：真版本/合同/选择理由、已验和未验、失败恢复、技术债、证据SHA与复验入口。工程原则是系统整体因果正确、地理自然、维护成本下降，而不是更大的框架或更漂亮的主观分。严谨证据决定进度及正式发布。


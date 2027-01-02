# I2 / Q6 前置｜绝对区块地址与真实 H0 WholeBlocks oracle

固定原地理核心6618dd4fe242617b7a76853925d4ec779fb42d2c；B2b 52dcf316bbe0a254189f32a568cdd952ad2a45ce，I1已验集成只读研究。当前电脑Q5实际游戏接入独立进行，不改其基线、共享/生产源、协议、正式世界、远端；不运行游戏，不下载/安装工具。任务只形成可供电脑Q6真实接入复核的来源几何oracle，**SOURCE_ONLY_RESEARCH_HOLD**。

## 1. 原源码已经证明的与真正缺口

- core/tw/surface/SurfaceContract.java VerticalProfile 是绝对 world-block 连续边界测试datum，minY=-64，maxYExclusive=320，seaReferenceY=63。实际方块索引合法[-64,319]，连续顶面可等于-64（空固体）或320（顶端哨兵），海参考是平面，不指实际水。BedCandidate.solidTopY excludes fluid/decorative vegetation/snow, Optional.empty未知且不得补0。
- 同文件 WholeBlocks（134–193）通过原discretize完整核revision/coord、未知bed无结果；已知顶面原 firstAirAboveSolidY=ceil(continuousH0)，含上下哨兵，不保证此index属于真实空气；highestSolidBlockY absent iff first==min，否则first−1。例负-52.249→first=-52、高est=-53，不可把直接转int/负floor当首自由固体边界。即便普通纯实心代理可用[min,first)表达固体候选区间，也只是假设区间，不能据此放置列或宣称没有洞穴。WaterCandidate.UNKNOWN 的深度/计数/口部和头部均为空，不是DRY或零。
- 原 SurfaceContractGate 已实际逐个整数Y、上下临界±1ULP、移位datum、极端int、独立dry/wet、unknown、foreign失效用例；原s1a-surface exit0。InitialSurfaceH0Gate 以实际旧macro数据22915列、348670检查/24拒绝，完整回归exit0，已有冷热、逆序、重叠、并发与不兼容datum证据。B2b验证了同源新rule与旧默认。不是重新发明ceil，也不重跑上述全部旧suite，引用父锁。真正缺口是把原几何明确绑定完整16×16绝对chunk局部坐标及相邻chunk顺序，提供固定机器可读oracle给Q6，不等于真实MC heightmap。
- core/tw/geo/TectonicContext.java MAX_ABSOLUTE_WORLD_COORDINATE=30,000,000、MAX_BATCH=16384；已有世界→模型 x2，每轴独立。research/tw/geo/ChunkSupportBudget.java 原 package-private Chunk origin须在16对齐完整世界范围内：[-30,000,000,29,999,984]有效origin（源码上限29999985且整16）；对应chunk indices[-1,875,000,1,874,999]。+30m单点合法但起点+30m不是合法完整chunk。以long乘16后校验整chunk两角，再转int；不得 int溢出、裁边凑完整或Java负坐标截断 `/ %` 替代 floorDiv/floorMod。绝对点回读不修改老几何/cache。
- B2b HillResearchRule 通过完整WorldKey新rules和真实共享宏观入口；原reference不变。Q6必须锁完整identity,seed,dimension,rules,profile版本及三datum,producerVersion,epoch,absolute coord；只能匹配对应测试profile，不得把不同规则/同seed或同坐标的数值相等当许可。I1证明已有H3/E1同H0直接绑定，但I2不重复热/水/材料运算；H3的MODEL_ASSUMED供给及E1的provisional库存、改后高度均禁止当真实方块。

特别注意：SurfaceContract.discretize 是**几何算术而非来源认证器**。调用方能构造同revision WaterCandidate(DRY)使算术输出0，即使真实H0 owner明明UNKNOWN。只有从同实际 AirReferenceScope.Sample 的 bed/water直接调用，不能添加一个外部可注入的 water/bed DTO 接口并认为revision相等证明真实来源。这是目前真正Q6需要守住的数据权威契约。

## 2. 路线与实际预登记

A 选：现有真实源、原 WholeBlocks 转换加只读测试oracle。固定Java21/真实B2b overlay，实际每seed的2×2相邻完整chunk，原reference和显式B2b候选共16实际chunk（4096列）；逐列完整源身份及hex高度输出。一次区域batch与四个独立cold chunk、同一owner warm正反序、独立owner有限并发比同坐标实际结果；负例保证跨线程owner不能使用。相邻chunk边界相差1个绝对坐标，不应要求邻边等高，不改地形、不平滑接缝。水/材料仍UNKNOWN，MCHeightmap=UNVERIFIED，placement=HOLD。

B 拒：新增MC通用Facade、直接填实心列/人工水/地表材质或把H0投影写出“实际高度图”。缺实际mapped API、运行时profile、区块生成阶段、真实水与材料、存档语义，且与Q5范围重叠。采用最小oracle给Q6验证，任何API/代码接入需原项目授权。

固定Gold6542668978087074185围绕既有正锚(8192,-11264)，cx511/512与cz−705/−704；42围绕既有正锚(−23040,−10752)，cx−1441/−1440与cz−673/−672。每规则1024实际列/seed，4096总。原H0固定负Y42(−9168,−6244)已存在，不再搜索新窗，作为真实纵向负例和minY=0不可表示对照；min/upper/整数±ULP父旧验证负责（不再生成控制网格）。窗口跨两个轴真实16×16边界，坐标重建absoluteX=16L*chunkX+localX、absoluteZ同理，local都0..15；每列使用原H0/宏观模式，无half-block offset。

作者用原候选运行时的实际新gate结果（本设计编写时已读正向stdout，仅作为当前可核参考而不代独审）：两seed各1024/1024实际连续H0、1024/1024离散首自由固体边界变化，Gold变化≈−5含浮点舍入，42差−5逐位可表示；该小窗整体下移不能证明美观/自然或可玩。

## 3. 本设计的真实最小取证

实际旧B2b已锁单runtime，用BoundaryReadWitness.java直接调用真AirReferenceScope、原discretize（不新算H0）。existing Java21 source launcher exit0，stderr空。

|真实点|规则|绝对chunk/local|H0 hex|首自由固体/最高固体候选|
|---|---|---|---|---|
|Gold8192,-11264|reference|512,-704 / 0,0|0x1.14f3643935a8bp7|139/138|
|同点|B2b|同上|0x1.0af3643935a8bp7|134/133|
|42 -23040,-10752|reference|-1440,-672 /0,0|0x1.a4353d71e3a07p6|106/105|
|同点|B2b|同上|0x1.90353d71e3a07p6|101/100|
|42 -9168,-6244|两规则|-573,-391 /0,12|-0x1.a1fe30c90bb62p5|-52/-53|

负Y真实点两规则下minY=0新profile均UNREPRESENTABLE_DATUM，保留原macro且没有WholeBlocks，无水分类/数值补齐。真实水一直UNKNOWN。见native.stdout SHA256 3e9051ec5978ea43c3f75511f42fb493281ec1653d5d06627a2c2b80bfc0c2f9，探针源SHA256 b4be45e5ff1b356891dbec4985b731292ed882f1c1d51bf27dfdf006b81222b3。

`TW009/toolchain/jdk21/bin/java --source 21 -cp tw-style001/b2b/experiment/runtime phase03-chunk-contract-study/design/BoundaryReadWitness.java`。

## 4. 机器可读oracle规格与给电脑的解释

ORACLE-SPEC.json 定义完整header、canonical row顺序、源身份、两个固定窗、负Y对照、坐标范围、NA及语义。SHA256 b6cfdd7042f4156915ba8e8720f3bdbed0b61770162e0811bda54c556a2e118d。UTF-8 TSV逐列固定32字段；长seed以十进制字符串读（不要转JS Number丢精度），continuous Y为Java hex float；所有空值NA不是0; 整数边界/坐标为有符号十进制。主key完整WorldKey+datum/version/epoch+absoluteX/Z，不以chunk-local单独join。作者正向表实际4096唯一行、16完全chunk，每256列；本设计实际用 Python 核header/order/key/coord/hex→ceil/NA/enum一致，schema-check.exit=0、stdout SHA256 dee5b4b2cfa67376ddf6802fcd0af6848cd5fdbf6d13df0e5737a1f0f099e41f，作者正向表SHA256 a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208。此schema复核只检输入语义/结构，不替代独立H0重跑和游戏验收。真实运行的正反序/并发由作者及独审核。

预计电脑Q6真实接入须核对：相同固定源码/规则/seed/运行时dimension及profile匹配才用oracle；若真实runtime的minY、height、sea等不同，不能只改oracle字段，必须由同实际世界身份生成新锁。输出真实实际 block ID、chunk stage、不同高度图类型与原始/解码值分别比对：先在批准的无水/无洞/无特征纯固体控制列证明各相应predicate的runtime结果，再判断实际生成阶段的目标地形是否相符。以真实Q6运行核哪项 API 返回first-free、哪项返回highest或minY相对量；不将oracle的first自由固体index硬塞 WORLD_SURFACE/OCEAN_FLOOR/MOTION_BLOCKING（不同谓词、阶段、流体、植被、结构均可能不同）。不从oracle写实际水，不以未查询实际高度图为0/空。

## 5. 可合法验证实情与限制

本地只发现既有JDK21与纯Java TW源/类；针对标准 Gradle/cache、本任务工作区、TW009/TW010、可访问的目标资产目录的检查未发现固定Minecraft1.21.1/NeoForge21.1.268映射源码、mapped jar或mappings文件。不能把过去MDK成功当本环境当前合法SDK存在。没有下载/安装或运行Minecraft，实际ChunkPos、LevelHeightAccessor、Heightmap API签名/实现/内部存储/谓词仍UNVERIFIED。官方Minecraft1.21.1 release https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-1 确认版本及服务端版本存在，不提供映射语义；当前官方NeoForge文档 https://docs.neoforged.net/docs/worldgen/chunkgeneration/ 提醒不同阶段和不同高度图需区分，但不是锁定1.21.1的API证据；对应versioned chunkgeneration地址未能读取。禁止用新版本说明当此版本已验证。电脑端若有其已合法配置的实际依赖，须在原固定NeoForge映射版本内用实际源码/运行复核。

不把人工研究的first-free solid做真实MC结果；真正FULL区块、实际方块/高度图谓词、NBT/重启、运行时维度、性能均仍UNVERIFIED，整体HOLD。I2只完成连接前置可核验几何合同，不继续新增仿真层，不干扰Q5或重复其实际游戏测试。

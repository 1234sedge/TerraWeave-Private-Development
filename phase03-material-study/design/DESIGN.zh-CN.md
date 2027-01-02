# M1｜真实地理到地表材料：最小来源核验与 Q6 保留边界

固定原地理核心6618dd4fe242617b7a76853925d4ec779fb42d2c、B2b 52dcf316bbe0a254189f32a568cdd952ad2a45ce、I1已验，I2固定归档5be865a153ef724e06a98d506b1e24d9dd133af9。PC Q5b真实游戏任务独立；本轮只读、无运行Minecraft、无共享/生产/基线/主线修改，不复制旧全回归。**PASS_SOURCE_AUDIT / HOLD_MATERIAL_AUTHORITY**：实际地理数可取，但不能由现有proxy生成真实岩性分类、材质层或自然水。停止新增分类/库存/物理算法，优先Q6可用的保留原版材料计划。当前无固定Minecraft mapped SDK可实际验证，I2已记录该缺口。

## 1. 明确已有source权威，名称不等于物质

- core/tw/geo/TectonicContext.java：公开plate与continental geometry/motion、prepair、pairCrust、lateCrust、macroHeight等领域。源注释MACRO/MICRO为权重站点族，不是岩石或地壳岩性；坐标点和owner受完整WorldKey及有限范围约束，不提供材料类别/土壤/岩性/矿物/岩层。
- CrustBackground.java: DRIFTED_CRUST_PREPAIR，crustProxy、shiftedCoreProxy、mixedVelocity、weighted contribution；注释明确非物理地壳组成/厚度、最终海陆。PairCrust.java: SOFT_PAIR_CRUST、correctedCrustProxy、rawCorrectionProxy。PairCrust L532 针对可选 nominal column ledger 明确 no inferred rock volume。LateCrust.java: LATE_CRUST_BACKGROUND，oceanLIP/raw及passive microcontinent shelf/spine；注释直接否定实际 land/sea/elevation/thickness/lithology。不能把赢者plate ID、crust>0.5、land proxy阈值映射为真实岩性、海或群系。
- IsostaticBase.java: nominalBaseThicknessKmProxy、nominalDensityProxy、nominalBuoyancyKmProxy、preSedimentBaseY。在模型中 nominal density/thickness帮助计算地形浮力，只是名义连续值，不是可采矿岩层的垂向几何/岩性/物料密度。无颗粒类别、层界、深度序列。ElevationSources将同次pair、late、sediment、thermal support接入原宏观源，不是第二套材料authority。
- SedimentBase.java 源注释 sediment shape proxy not material inventory。LandSag的marineSed及sed用于 Y-=sed*max(0,Y−64.8)，NonVolcanicMacro采sedSag=max(0,preSedimentBaseY−afterSagY)减高。不是沉积颗粒或砂砾储量；不能把削减高程直接当搬运到另处的物料。E1 LandResidual的 MODEL_ASSUMED 只是人为移动体积/人工底面，未有真实材料供给或粒级，EpochSettlement明确拒发布。
- HotspotSource.java：原有限站点/链和制作地貌的支撑范围，注释明确无实际地质日期/厚度/速度。VolcanicSources.java：Descriptor x/z/radius/peak/age index/ocean flag/kind/calderaType，形态几何；calderaKind还由无量纲latitudePrecip代理+概率决定，CAL_CRATER_LAKE之类仅形态名称不是存在水湖，CAL_MEADOW不是群系。VolcanicRelief/Core实际贡献是高度形态和原非显火山基底的校正，不是火山岩生成层、玄武岩或灰烬/土壤、矿物的实际物质；ocean flag也来自crust proxy门非实际海水。任何代理数值合法且已验证只能证明该代理本身正确。
- 宏观：TectonicContext.rawMacro -> MacroHeight（真实exact diagnostic，包含原始地质链和显火山/核心校正） vs TectonicContext.macroHeight -> MacroGrid4.sample（网格4 model = 2 world；aligned/fractional/volcano exact或linear/bilinear，public Sample仅height/mode与来源）。H0的唯一正式输入是实际public MacroPrior（要求MacroGrid4.STAGE/VERSION/完整point/world/profile），**非rawMacro**，不能把raw同点的地质树当public格网插值的全部材料物证。InitialSurfaceH0生成场面唯一连续固体顶，actualWater UNKNOWN；WholeBlocks几何，不含层序、不提供真实方块。
- 原完整36 core/105 Java无categorical岩性、土壤层、材料/生物群系 ID、植被或垂向方块权威。Zonal仅背景代理，thermal等试点条件模型；H3条件供给与E1人工库存不能使实际水材料变KNOWN。B2b只原NonVolcanicMacro hillRelief*.75与WorldKey规则绑定，未新增岩性或材料系统。I1的只读source并列诊断不创造真实耦合控制。I2实际 oracle 只提供H0与已存在的WholeBlocks，材料UNKNOWN。

## 2. 最小决策和验收范围

A（选）只读实际source证据+缺项门，不新增地球物理/材料分类器或生产接口。固定真实 H0 scope，单独在同WorldKey/point的原rawMacro session获取原几何诊断，验证source lineage、Grid4 mode及exact/interpolated差异；输出真实代理值及缺失材料类别/垂向层、物料库存、土壤/矿物/biome/颜色和水的明确UNKNOWN/NA/HOLD。真实正确几何可用，但无权威不发任何材料选择。拒绝跨rule/revision/coord以及拿raw值/同revision caller fabricated数据充当可信authority；现有无材料发布入口，**不要为测试拒绝而新增伪造材料对象生产API**。原H0床面仅生成几何，材料需要独立来源。H3/E1不再运行本研究。

B（拒）快速依据 crustProxy→花岗岩/玄武岩、沉积降高→土/砂、山高/海plane→海底/沙滩、火山类型→灰和湖、纬度/湿度proxy→群系，或新色阶图形映射。它们均不是已授权分类机制，容易生成错误生存资源和不自然地貌；同revision伪造“材料已知”不能由数值合法或I2的几何通过升为实际材料。

固定直接真实源样本：Gold(8192,-11264)及(8193,-11264)，42(-23040,-10752)及(-23039,-10752)，42历史真实负Y(-9168,-6244)，真实活动火山形态42(7680,-7424)（B2b独审固定证据）；两个WorldKey规则reference/B2b共12列；不采新窗。两正锚来自I2原oracle；x+1为既有I2实际非网格相邻，真实火山/负Y均已明确旧证据。检查exact模式raw==Grid4；linear则真实raw与public/H0不同，不能用raw作为H0。每个真实 source tree核完整WorldKey/Point且stage来源不混。不得把海陆proxy、降高、火山标志、模型高度影响当作分类率或颜色美观。若缺源/错误identity，实际材料仍UNKNOWN；不为了绿色测试任意填默认ID。旧source不改变，无历史源写入。

## 3. 本设计实际12点最小证据

调用原冻结B2b runtime Java21，AirReferenceScope真实H0与原 TectonicContext.Session.rawMacro，逐位核原public与实回读session.macroHeight。NativeMaterialProvenanceWitness.java/source 与真实输出保存；exit0、stderr空。12/12合法真实源，4个非aligned原raw与Grid4不同、8 aligned逐位同，真实2条（火山点old/new）具有非零volcanic relief/core。所有12列未得到材料权威，也没有生成任何材料ID。

|代表旧/新实际点|真实测量|解释边界|
|---|---|---|
|Gold8192,-11264及42−23040,-10752|两seed旧hill20→新15，原正锚H0各−5；两seed corrected crust1、nominal thickness33.58、density2.8、landProxy1、sedimentSag1.67332997保持同值|真实高程不同，但材料库存没提供；名义物性相同不证明岩性相同|
|Gold8193,-11264|old raw138.729232140，publicGrid/H0 138.727866337；new亦相差约.001366格|LINEAR_X实际插值；raw独立诊断不是H0输入|
|42−23039,-10752|old raw105.187961302，public/H0 105.188048577；new同样有差|相同coord/world并不等于同stage、同长短尺度|
|42−9168,-6244|H0−52.249116488（两规则同），corrected crust .146333027、nominal thickness10.068676183、density2.925974895、landProxy0|仍真实水UNKNOWN，不能认海、玄武岩层、砂底|
|42 7680,-7424|hotspotRelief42.910320225（两规则同），core correction −1.152555788→−1.123540830，H0 71.806831980→70.564139454，hill3.636611543→2.727458658；landProxy1, crust.727173615|真实非零火山形态与响应，非火山土/岩性/实际湖|

上述数值只是显示原proxy和source identity，不宣称地球物性。原已证明B2b响应重复证实，无须继续扩sample或模拟以证明不存在的物料权威。

## 4. 下一步 Q6：保留原版材质与矿石的唯一明确边界

**不要说“真实分区岩性完成了”。** 最小第一版先让PC在现有固定Minecraft1.21.1/NeoForge21.1.268原已授权mapped工程验证原版地表材质/surface rule、default block、矿物/ore/feature注册与原数据来源如何进入当前Q5b生成计划。M1不能在未确认SDK时猜API或编写fake registry/材料名称。只读几何oracle继续来自I2，H0/water/material未知契约保持。对于Q6涉及修改主线的部分，需独立批准。

- 若继续保留原版生成而仅诊断真实H0，则不修改原版材料参数或方块，保留实际原版行为（不是宣称本轮从地理引擎生成岩性）。若随后实际H0开始控制区块，必须先在真实生成阶段锁定已有默认固体、原版 surface/ore/feature/biome配置与种子/registry，不任意新增/替换这些配置。**保留的是原算法/配置/依赖的作用路径，不保证改变地形后的资源分布/方块数量逐位相同。** 真实表面条件、深度、可替换性与群系依赖可能随改地形变，须实际比较而非承诺无回归。
- 不以H0直接填整实心列作为正式矿石/岩层世界；不能为保留“原版材料”复制旧的另一个不协调高程。实际 Q6 应证明一个最终固体几何owner，原版材料规则如何以批准的变量消费该owner，且不在错误阶段回落到旧高度；若能做到的只是隔离对照固体块，则严格标诊断，非可玩版本。水/实际地貌表层/矿石可达也须真实验收。原版规则选择、层序以及原世界行为没有经过当前手机验证，故真实接入HOLD。
- 最小验收交PC：固定两个seed配套原I2几何与绝对chunk；源代码证据证明所用实际mapped API与生成阶段/配置；实际批次分别记录原版块、材质层、矿石/生物群系数据（真实预期配方、资源路径，不传旧存档敏感数据），核与独立几何/原版适配计划一致；核角色/线程/区块和跨界生成、双seed顺序/缓存/实际FULL、存档/再打开、必要性能、矿物/地表可达及明显材质/纹理退化。失败HOLD，不用材料视觉掩盖几何错误。没有来源批准前，保持材料UNKNOWN/no placement，不从proxy或试验量生成实际材料。

真实岩性/土壤后续需要一个授权、版本化、绝对3D材料和层序数据来源，考虑岩性形成、地层关系、风化-物料、水文与生态，明确物料/几何权威、尺度、邻接、材料/纹理/色阶与原版ID及生存需求；本轮不设计该复杂系统，不再叠人工物理以拖延可玩目标。现在的阻断在真实材料owner/实际游戏连接而非缺一套样式映射。

## 5. 原始实测及停止

`TW009/toolchain/jdk21/bin/java --source 21 -cp tw-style001/b2b/experiment/runtime phase03-material-study/design/NativeMaterialProvenanceWitness.java`。既有合法Java，不使用远端SDK、无新增依赖，native.exit=0、stderr空。探针源SHA256 0cd24706e2ee9d550caaf5c3d508a772977cb1450bb6faa0f36e50a5120f3453，native.stdout SHA256 7a58ebc5765b7e1420dc8423c64c109a1d4c9766fdf9e1de9cb321efdd1fb378。它是设计直接见证；作者的机器可读材料来源门与独立复测另验，不能据本probe代替。现有核心已知缺少材料权威，不需要继续探索性气候/微物理或再做几何大窗。全部设计停写，无旧/生产源或遥远改动。

补充（冻结）：作者/独审先登记的非网格邻点为双轴+1 Gold(8193,-11263)、42(-23039,-10751)，BILINEAR。本设计直跑的单轴+1两点为LINEAR_X。两组均来自已固定I2实际窗口，无新区域搜索、无补凑正样；作者/设计分别12行且总16唯一old/new witness列，报告不混同两种插值的实测数值。保留原设计输出不改。

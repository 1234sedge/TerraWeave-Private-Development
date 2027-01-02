# TW-STYLE-001｜A′真实参数、调用链与风格接入边界（Stage A 独立审查）

状态：**设计候选、只读审查、HOLD。** 用户决定真实地貌风格采用 mixed（一个主风格＋可融合地域特色）与 inspired（借鉴真实地区的地理特征，不复刻真实地图），首个 Western Europe Natural。尚未授权源码实现，不修改冻结源码、游戏/存档、协议、远端，不把方案写成已支持预设。当前优先项目是 TerraWeave A′，不拿旧R12的参数/API代替 A′。

## 1. 固定证据

A′固定公开仓库 1234sedge/TerraWeave-Private-Development，研究分支提交 6618dd4fe242617b7a76853925d4ec779fb42d2c、tree 011b08c59139882894d206becf020322fa287c11。使用本次先前已真实从公开GitHub只读克隆的精确裸仓库对象（固定SHA，不依赖移动分支）。本轮再次 git ls-tree -r -z 按完整路径读 Git blob；本地实际冻结源码计算 Git blob 哈希比对远端固定文件对象：105 Java＋9个OB1–4 Java（OB4含对OB2 overlay）＋1源锁 =115/115一致。源锁 SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。36核心、11研究、58验证，当前105不等于105个生产类/模块。源文件调用链和固定研究入口均实际阅读。已知原Q1独立历史 NeoForge 诊断编译仅使用36个旧核心；本轮未执行新构建、门禁、真实区块或视觉验证。源码扫描在核心/研究查找 preset、worldstyle、styleprofile、biome、ecology、vegetation、tree density、surface material 等；除注释中的不存在声明及 SurfaceContract 排除装饰植物的语义，没有生产风格目录/生态/材料/群系实现证据。

## 2. 现有数值的四类（切忌把常量一律开放成配置）

分类：
- **A：已有显式配置输入**，不等同于已可玩用户配置；按现有校验。
- **B：地理形态/经验参数，代码硬编码**，将来可能成为受证据约束的风格域参数，当前未开放。
- **C：尺度、边界、物理/数值/所有权约束**，不是视觉风格旋钮，任何改变须专门研究/批准。
- **D：有限研究情景/假设输入**，不能伪装全局实际地理。

以下路径相对于 pilot-root/payload/src。行号以固定冻结源为准。

| 源码（实际行） | 实际参数/机制 | 分类与风格权限 |
| --- | --- | --- |
| core/tw/core/WorldKey.java 3–8 | identity/seed/dimension/rules，非空检查，全值身份 | A/C：现有输入与数据隔离；rules 只是字符串身份，不解析/加载风格参数；seed不是风格强度。不能把修改 rules 字符串说成引擎已换风格 |
| core/tw/surface/SurfaceContract.java 23–42 | VerticalProfile(world,version,minBlockY,maxBlockYExclusive,seaSurfaceY)，evidenceStatus=TEST_PROFILE_UNVERIFIED_RUNTIME | A/C：测试垂直 datum；不得把 seaSurfaceY 海平面参考当真实海水，不用实际MC高度范围猜测美学 |
| core/tw/geo/TectonicContext.java 19–39、195–255、258–278 | 横向0.5 world block/model unit，模型坐标=世界坐标×2、±30000000边界、MAX_BATCH16384、MAX_CONTACT_BATCH2048；owner线程Session | C：既有坐标/预算/线程契约，不能为“世界大/小”改比例；K大小是模型几何并非物理米 |
| core/tw/geo/PlateGeometry.java 15–34、88–105 | FINE_GRID4000、PLATE_GRID8500、MICRO_GRID6000、MICRO_PROB.10；PANGAEA_GRID11500/JITTER.70/EXIST.92，形状/半径/半岛/内海/warp 振幅波长；FINE_SEARCH5、FINE_COUNT121、MAX_PLATES24、MAX_E1推导、MEMO_LIMIT1024 | B/C：前者影响全球海陆/板块统计，但都硬编码且耦合采样覆盖，后者是搜索与证明预算；不是现有风格。首阶段绝不让风格直接重置大陆比例、板块噪声或几何规模 |
| core/tw/geo/PlateMotion.java 11–18 | SPEED_MIN .35/MAX1.0、陆板速度.42、POLE_DIST1.2–4、OCEAN_SPEED_FAR .35等速度代理 | B/C：是经验动力代理，不是真实m/s或气候时间。不能为风格重新定义板块运动物理 |
| core/tw/geo/CrustBackground.java 14–18、PairCrust.java 121–157、LateCrust.java 12–16 | 前地壳漂移 DRIFT1500/TAU300/JITTER420/WL1700；分层板块相互作用、造山/盆前/前陆/褶皱、晚期洋壳 | B/C：全球底层因果链。目前无预设接口，不直接以“mountain strength”覆盖构造、板块或岩性 |
| core/tw/geo/IsostaticBase.java 62–67、ElevationSources.java 14–30 | 原始海 datum63，密度代理 mantle3.30/ocean2.95/cont2.80/micro2.82；GAMMA_LAND1000/22、GAMMA_SEA24.2；Airy/isostatic和热隆升 | C：经验物理/尺度基础；不因用户喜好改重力、密度、压力、km-to-block转换或海参考 |
| core/tw/geo/SedimentBase.java 35–67 | 前基底、旧沉积沉降 sag，地质/陆地门控，Y−=sed*max(0,Y−64.8)；不是河流侵蚀或真实泥沙收支 | B/C：经验机制。仅未来有明确地理证据时协调地质成因，不把改沉积比例冒充真实搬运 |
| core/tw/geo/NonVolcanicMacro.java 63–127、132–147 | 褶皱幅rel.fold×76，盆山结构×65；hillProv×100×.20，地形分布与mtn/crust/沉积门控；低频regional=26*reg，海岸 detail×22、1024模型尺度；legacy raw cap[-56,444]、372以上渐进压顶/−36以下压深 | B/C：真实地貌成分源，未来受控域参数可研究；静态数字非已配置。raw cap是整个macro权威契约，禁止再增加全局高度/坡度平滑或任意海陆后裁剪 |
| core/tw/geo/MacroHeight.java 25–50、MacroGrid4.java 45–83、107–138 | 同一 nonvolc/volcano/cap 完整高度；4模型网格（2世界格），正常路径双线性、火山/分数位置精确路径；climate support 256/1024模型节点及owner guard | C：采样权威、插值和火山例外。不是独立可分区的风格引擎、可选LOD算法；改变计算必须统一真实/气候支持/内部火山路径，禁止只改单个可见分支 |
| core/tw/surface/InitialSurfaceH0.java 20–23、29–64、82–113、123–145 | 原始海63、宏观域[-56,444]；Mapping(profile,epoch,identityThroughMacroY,transitionWidthY,upperCandidateY)；原典型160,64,304；保低海陆、C1非放大型高部压缩 | **A/D：唯一明确已有地貌映射参数入口**；标准风格可先在隔离研究候选复用经批准映射，不重写地质。不是最终山顶上限/相对高差/真实MC高度。water始终UNKNOWN。参数改变须新revision |
| core/tw/hydro/SurfaceDrainage.java 7–14、Grid/Boundary/Result/analyze（16–115）、routes/ranks/escape | 有限D8几何，显式网格pitch，未知/闭合/声明出流边界；实际接收邻点及假设逃逸阈值，MAX_COLUMNS16384；pitch不是自然河宽 | A/C/D：明确的研究输入，但不产生水、河流宽度、河流真实出流或流域。如果H0改变必须重取同revision床面并重新判路，不可从旧风格复制水网或混合两套河网 |
| core/tw/hydro/BasinStorage.java 8–16、observe/assume（80–108）、IntegratedVolumes/solveAssumed | p=1，观测组件仅条件容量；假设试验的面积/显式testLevel、spill/初始/入水/损失及步标 | A/D：假设水量计算，没有实际水头、供给或雨量。不可用人为挑选testLevel使西欧有更多湖或给湿地凭空水源；只有真实后续供水机制才可统一调节环境驱动分布 |
| core/tw/geo/MarinePotential.java 10–22、54–61 | 虚拟条件定水头无限水库模型，unit图证明；固定 ROOT_STRIDE512、WIDE/PATCH尺度 | C/D：海连通潜力非真实水分配，不能用风格令海岸直接变宽/直接填海 |
| core/tw/core/ZonalForcing.java 13–31、36–81、98–112、296–297 | 16000模型单位折返纬度、23.44°obliquity、24本地季节槽；纬降水指数(无量纲，不是当地降雨)，TOA短波；单一暖相饱和压核 | C/D：现有太阳辐射、气候参考代理及热力核。世界风格不改物理常数/槽意义，不能把“温带西欧”直接指定全部Z为温带或纬度复制地球地图 |
| research/tw/geo/ClimateTerrainSupport.java 6–13、BudgetA2Consumer.java 14–39、ChunkSupportBudget.java 51–118，research/tw/climate/RossbyBackground.java、SeasonalWind.java | 宏观地理支撑节点固定256/1024模型步长、3格参考海岸半宽为 land fraction proxy；风向/季节条件支撑 | C/D：已有有限owner-bound实际地形支撑不是产地表气候层。调整H0/未来最终地形后，它们若进入同一世界权威需明确阶段与高程语义和重算；不能暗设风格温度或降雨表 |
| research/tw/climate/ConditionalDryReferenceAtmosphere.java 17–25、LocalThermalPilot.java 30–56、171–201；OB1–4 | 参考T288.15/P101325、g9.80665、干气气体常数、lapse0.0065、有效高度界11000m；真实冻结Gold条件试点1m/22m，16步、固定热容/水密度/潜热、人工水槽、显式冲量 | C/D：不提供一整世界的真实天气。尤其 LocalThermalPilot.bind 要求严格 REV（固定WorldKey、profile以及160/64/304 epoch0），initialize 限两处试点。新增风格任何 revision 修改都会被拒绝；绝不能绕过验证把旧OB4自称新风格气候 |
| core/tw/land/LandResidual.java 9–34、363–403、EpochSettlement.java 56 + CheckpointCodec 18–68 | 有界闭域活跃层搬运，world-block^3物料；alpha无量纲研究强度，referenceLength显式输入；明确world/源/迭代/拓扑事务 | A/C/D：可以未来在同一域权威下研究生态风化/坡面强度，但 alpha不是自然物理时间，也不是已存在地形“平滑度”滑块；不得用它任意平滑覆盖坡面缺陷；尚未与实际水文侵蚀、Hn或生态联成生产所有权 |
| 当前源树无生态/材质/群系/LOD终端 | 无可供“更多森林”“更多草地”“西欧风格纹理”的现有参数 | 未实现/PENDING：未来先有互相一致的气候、水文、土壤、岩性、地形权威，再让统一生态材质机制消费风格中的审美偏好；不能假定已有森林、草地比例或方块颜色实现 |

## 3. 完整调用链与真实耦合风险

TectonicContext(world) 使用 world.seed 初始化线程局部 Scratch；转换绝对 X/Z 到 legacy model → PlateGeometry/ContinentalField、PlateMotion → CrustBackground → PairCrust（含sag/structure/relief支持） → LateCrust → IsostaticBase → SedimentBase/HotspotThermal（ElevationSources把这些作为一份共享输入） → NonVolcanicMacro.calculate/compose → MacroHeight.complete 叠加由同源VolcanicRelief/VolcanicCore给出的火山修正 → 既有cap/fixed-grid MacroGrid4 → SurfaceContract.samplePriors（L79–92保留真native samples） → InitialSurfaceH0.generate（L140–145 检查同WorldKey、profile/revision、绝对列）。H0仍是初始连续固体表面，不是最终侵蚀/生态/方块列。

气候部分不是一个从最终Hn完全接管全世界的现行引擎：MacroGrid4.climateNode/planetaryNode 在既有同一 macro 源读取，气候路径独立使用 native macro Y（不是H0高度）；ZonalForcing.latitudePrecipAt 还被 VolcanicSources.java L26 调用，改变纬度或降水指数不仅改风/热，也可能改火山相关项。若以风格在非火山宏观内部改造某分量，必须同时核查 NonVolcanicMacro.climateNodeGeometry 与 guardedCenterModel（L45–61）、MacroHeight.climateNodeY（L28–33）的真实源一致，否则气候/火山—中心与可见地表矛盾。纯“后处理山高”可能令已计算的河网和环境不再符合最终形态。

水文目前只共享 bed/revision 语义；SurfaceDrainage/BasinStorage/MarinePotential 不生产雨量，LandResidual 不计算既有水头（见各类头注释），OB1–4只出具固定局部条件回执。不能声称水文、侵蚀、气候、生态现在已经跑成闭合实际生成链。现行H0无最终Hn的权威水或材质，因此今日的风格真正可用最多是地形初始候选采样研究。

## 4. 可安全复用的起点与未来边界

### 候选路线 A（优先，低风险，需另批实际实现）
保持全部旧冻结行为、科学试点和默认映射 byte-perfect。定义一份最小版本化风格“计划/有效参数”冻结于世界创建或独立评测任务之前；首个 Western Europe Natural 只在独立研究 profile 中复用现成 H0.Mapping。它已有 exact identity/transition/upper 的校验和 revision 标识，而不是新造风格高度函数。原测试 datum[-64,320),sea63 与 identity160、width64、upper304 对应 t0=97、half=32、terminalSlope=(241−97−32)/(381−97−32)=112/252≈0.4444。该公式保证低部原样、高部单调、C1、不会放大斜率，全部在同一海参考。只要海 datum相同，h≤identity 时按位保持原宏观海陆值；因此此映射不会自动增加低地原有面积、减少低坡起伏、让山脚几何更自然，也不能保证山顶-山脚150格/40°。新参数必须经过对照/真实样区后选择，**本轮不规定新的具体高度值，不把150格相对高差套成绝对上限**。

如果 user 选择的西欧风格仅需求“高部较柔和”且实际测试支持，这个已有参数入口足够作为最初研究；若需求需要改变丘陵/山系占比、局部水平延伸、河流宽度或岩性，应先找到其真实形成域并确立可验证指标，不允许误用 H0 映射当全能风格旋钮。新世界风格身份隔离，默认 legacy 参考仍原值、原 rules、原固定实验能通过。新增片段先作为 metadata/研究参数，不默认替换所有世界。

### 候选路线 B（长期逐项研究，当前不采用）
在已验证自然生成因果链的具体域中提取真正合适的经验参数，例如 NonVolcanicMacro 的褶皱/丘陵幅值等，仍受地质成因门控，气候相关支持与火山中心基准同时核验。只有明确需要和真实跨域测试证明收益时才提炼最小的有效参数，避免把百余常量搬到巨大配置“风格万能表”。任何改变 PlateGeometry 全球板块/尺度或物理参数必须单独科学/架构审批，不是用户挑选风格时顺手发生。拒绝平行世界生成器、从若干地区整高度图插值、坐标分区硬切、每chunk新随机种子、多套水文选择器。

### Mixed + Inspired 建议实现边界
一世界有确定主风格、可选其他真实地区**局部特征偏好**及融合强度（无实际地图拷贝/经纬度硬绑定），来源为现有地理、气候、岩性、地貌形成条件；仅在有同一机制真实有效 style endpoint 与适用域后才启用融合。初期只真实实现 Western Europe Natural 的最小研究配置，其他地域仅目录和目标说明；融合强度、二级风格字段可有提案，不能对当前缺失域 silently 生效。即使未来连续融合，也不应在风格之间切换全球物理或插值两个不同 H0 后再混各自水网。最终应在同一地理机制合法参数域、连续且有界地构造有效参数；缺少支持/来源则保持未激活/HOLD，不默认一套虚构地貌。

### WorldKey/rules 与版本保证
现有 WorldKey.rules 是身份字段，直接 .rules() 调用只发现 CheckpointCodec.java L24 的持久化；从文件无法读取到 preset lookup。宏观 owner在 PlateGeometry L97–102比较全部 WorldKey，但多数数值只使用 seed；rules改名不会自动改变地理形态。若后续实现风格，应将稳定预设ID、schema/version、有效参数及固定生成规则指纹在世界创建时统一绑定进 WorldKey.rules（兼容新旧 identity 规则、禁止旧id变语义）；不要让下游按字符串猜参数。已有 CandidateRevision 包含 profile+producerVersion+epoch；已包含 Mapping精确hex值，扩展只能新增实际必要权威，不加多套重复风格缓存。旧 checkpoint codec当前串行化WorldKey及来源版本并严格解码（L23–25、L40–68），并不等同于 MC 存档可自动变风格。旧世界只能使用旧有效参数；新规则/未知版本拒绝或显式备份迁移审批；任何 cache key/revision 不匹配停止，不能因选择预设而跨世界复用数值权威。

## 5. Stage B 实现前的验收建议（不在本轮执行）

- 先固定设计输入、允许文件范围、单一源码写入权和回滚点。不要因用户想风格就扩大到整个引擎。最小新风格开关必须不触发历史/正式生成行为；缺失/旧配置的默认语义保持原 legacy 位值，旧规则版本原哈希不重写。
- 已有真实门禁：research_entry.py L223–249固定 H0 22915实际点/348670检查/24拒绝，SurfaceContract/SurfaceDrainage/BasinStorage/MarinePotential gate、MountainFootMeasurementGate、ValleySourceMeasurementGate、MacroGrid/FullMacroRaw/MacroOwner gate、气候support及LocalThermalPilot/OB1–4专项；L284–286明确H0全输出原SHA匹配；L347–375、L421注明实际水/气候尚未知；L495印明全研究门并非MC实测。变的是旧映射参数的**新候选**，不能改旧 gate期望或替换黄金基线。若只元数据，数值对照必须全部原样；若新增新profile，新增其独立 oracle、同一source/id/revision检查、非法范围与旧配置拒绝，不让修改侵入旧测试。
- 新profile实测首选双种子（Gold 6542668978087074185＋独立42，最多3）真实样区的多尺度高程、坡度分布、山体相对 Relief/山顶至山脚夹角；对比真实连续地形与一致渲染，不用一张最佳截图。验收包括零强度/纯主风格、相同世界配置合理重复和相邻地貌连续性、abs坐标、cache/顺序/跨world/规则版本隔离、同源水文路由合法重算。未实现植被、真实河宽、材质色彩、可玩生存与FULL/NBT时逐项待测，不从算法评分推测美观。
- 如果发现风格影响了真实macro/cap、climate支撑、火山或地形/水文权威契约，提升为跨模块L3授权；不可降低真实世界确定性等独立发布门槛。OB1–4原始科学基线固定，未来新profile热水研究另选实际样点/条件，禁止伪造来源或自动继承结果。

## 裁决

**当前已有研究参数化接口：PASS（H0映射与WorldKey/revision），实际完整预设系统：UNVERIFIED/未实现。** 用户的 mixed/inspired 产品方向合理，然而真实已有配置的安全落点只到 H0 初始候选，不能包装成生产世界已具备多个风格。推荐先冻结一份轻量可执行的规范和西欧候选目标，批准后按单项小步研发实际验证，不把预设变成影响全局物理的复杂框架。本轮没有任何实际代码修改、功能上线、分数变化或远程写入。

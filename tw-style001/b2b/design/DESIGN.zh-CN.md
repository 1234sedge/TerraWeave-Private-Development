# STYLE-001 B2b｜统一真实宏观输出的最小独立实验（冻结设计）

状态：隔离研究、非生产写入、未正式发布。B1固定归档3e3a3334a8787d96d66f83b152ed526c5adbe6b1；B2a已有同源丘陵条件中心研究PASS（79fc7c02c977c5eb64ae49f2e2a21c7b1115f2ba），而真实MacroHeight、climate support及H0尚未消费该参数。用户推进可玩V2.0，电脑独立负责H1及Q5 MC接入，这里只完成最小真实宏观路径衔接并保留旧基线，避免继续单图条件模拟或过度物理。0.75作为上游机制试验，不能称西欧最终配方。

## 1. 实际技术接缝、方案比较

冻结源码 pilot-root/payload/src/core/tw/geo/NonVolcanicMacro.java L41–62：
- 普通sample → fromSource → calculate(w.seed,src) → compose；
- climateNodeGeometry 同样 fromSource（其内部ElevationSources.model 可无真实public Point，但src.sediment().world()仍是真实完整WorldKey），不是不同地形算法；
- guardedCenterModel 也用**同一calculate**后compose(0,0)，通过 VolcanicMemo.guarded/guardedWork 被真正 VolcanicCore 动态读取。
- MacroHeight.complete L25–50：真实生成完整火山、coast、cap；MacroGrid4 L85–138 支持正常网格及真正超绝对边界 climateNodeY 的授权路径；research/tw/geo/ClimateTerrainSupport.java L15–17 直接消费同一节点，ChunkSupportBudget L157–210拥有实际scope；SurfaceContract.samplePriors L79–92 和 InitialSurfaceH0.generate L140–145 使用真实 MacroGrid4 同一WorldKey。因而最小正确改动是**在 calculate 的 hillRelief 成分生成处**只给合法新规则原值乘0.75，不是在几个输出层分别比较/修正高度。

选择 A：闭合研究规则登记，实际Source的full WorldKey携带已经解析的有效规则身份，唯一lookup从精确规则token得0.75。WorldKey构造检查新保留命名空间严格已知，其他opaque legacy值保持旧行为。只有 candidateWorld(reference) 明确从reference规则构造独立新owner。单独2个overlay源码（WorldKey ctor唯一新增校验、NonVolcanicMacro.calculate丘陵项处理）＋1个小型不可变tw.core.HillResearchRule定义即可，不增加公共原有构造参数、不重写任何核心算法。其他层自然用同一数值源，重新取真实完整宏观结果。原默认分支直接使用原乘法结果，不乘1以保证原算术路径。保持现有全局 sourceStage/version 常量与旧锁，新的完整WorldKey.rules及CandidateRevision显式区分这个试验，不能因为旧sourceVersion同名就共享缓存或水文。

备选 B（拒绝）：在TectonicContext、PlateGeometry.Scratch、VolcanicMemo、ClimateTerrainSupport、ChunkSupportBudget、SurfaceContract逐项建立新可变profile参数/构造链。查到诸多真实Scratch(seed)创建点及VolcanicMemo L27–28 nested scratch，若任一遗漏就回落legacy且隐含缓存矛盾；改动量和回归成本不必要。也拒绝把B2a研究中心输出加到最终宏观结果、或重用旧VolcanicCore修正：必须由既有 MacroHeight.complete 重新计算全部相关项。

实际缓存所有权依据：PlateGeometry.Scratch L96–102 macroGridOwner保存/比较全WorldKey；VolcanicMemo L21–25切换完整WorldKey重建memo（内部early/guarded Scratch只seed，但每次真正调用都收world）；ChunkSupportBudget.ScopeStamp L93、Receipt.check L132比全world、PlanetaryScope L157–210独立owner；不需要额外风格缓存或共享mutable state。任何生产共享API改变仍须专门批准；本轮只在独立候选classpath编译，不改既有源锁、对应历史类、远端或旧存档。

## 2. 冻结规则与语义

canonical UTF8（LF及最后LF）：

    stage=TW-STYLE-001-B2b
    schema=1
    mode=RESEARCH_ONLY
    hillReliefScale=0x1.8p-1
    source=fluxdetail-macro-nonvolcanic-v1

SHA256 15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c，reserved exact rules=tw-style-b2b:15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c。检测其它精确 lowercase reserved prefix 不匹配时WorldKey构造阶段拒绝；历史任意其它opaque规则原样，包括未保留命名空间值，不能默认为B2b。已解析规则常量唯一0.75，legacy唯一1.0；不支持任意系数解析/热配置/地区硬拼。candidateWorld(legacy) 需明确legacy.rules=reference；保留原seed、identity及dimension，独立新完整WorldKey；不是迁移、真实存档授权或地区预设。

原 hillProvince、所有其余Geometry内容保持不变；只调整有效hillRelief（原0仍为0），同一完整world在普通/气候/守卫路径均取得一致参数；VolcanicCore.correction会重新读取其本地守卫值，因此最终macro差异未必等于-.25*hill，coast/detail/cap也需原机制重算。H0样本两边均用原Mapping 160/64/304，VerticalProfile[-64,320),sea63、epoch0；不堆叠B1的280。新旧world分别实际取MacroPrior，不能重标/重用旧来源；H0 CandidateRevision因完整profile world不相同而分离。WaterState一直UNKNOWN/head无值。不同世界没有实际水文owner，允许明确报告原始海参考分类变化、不能填水或改地质计算。

## 3. 固定实际样点及跨尺度质量门

为节省时间，不重复造第三套p1样点：保留B2a作者冻结322真实两seed采样（原320加独立海岸反例2点），含真实强/partial/高山零控制及原火山/海岸。追加如下真实节点（只两seed，重合按seed/x/z去重）：
- 两个9×9、p128区域：Gold 6542668978087074185中心(−18368,21568)，独立42中心(−15296,−18368)，每轴±512、81/区，共162。所有中心绝对世界坐标满足128k+64，原MacroGrid4 aligned exact 与真实 ClimateTerrainSupport.cell256 的节点对应；每个样点记录 rawMacro、grid4、旧/新各自H0及原身份、宏观/局部变化、海侧与未知状态。区域基线/候选 min/max/range、分位数、非零delta计数及相邻边坡度（p128用真实距离，不混同p1），低地/丘陵变化仅作固定窗口统计，不能伪装全域比例。
- 1024模型支撑固定每区域4个合法节点（原中心零项，不追加新搜寻）：Gold x{−18688,−18176}×z{21248,21760}；42 x{−15616,−15104}×z{−18688,−18176}；世界坐标512k+256。通过真实cell1024及现有land/elevation/depth规则与raw/public grid对照；只在正hill存在时断言实际模式敏感性，否则标核函数输入覆盖、正效应UNVERIFIED。
- 真超边界halo路径：从冻结 planetary-native.tsv 的NODE行取原坐标max(|modelX|,|modelZ|)>60000000的两seed共128个唯一点（64+64，first occurrence完整 parent/corner/stencil），用真实MacroGrid4.planetaryNode 授权构造访问，不能伪造公开Point。实际旧fixture保持完全一致；新规则用独立scope/同合法stencil重算，核对重复调用及未知传播。只有真正发生正项响应时，才宣称该climateNodeGeometry路径验证了系数变化；若无实际正样本，路径身份复测仍有效但敏感性待验证，不无止境扩大样本。
- Guarded路径首先用真实 VolcanicMemo.guarded 正hill证据（Gold8192,-11264 中心、42−23040,−10752各有hill20），直接比对应NonVolcanicMacro.guardedCenterModel和normal.centerBase，旧/新各自冷热命中/计数。实际完整火山调用选择B2a及原冻结火山fixture有真实guardedMisses的点，确保不是只见hotspot/arc即误称guard执行。原VolcanicCore.Accumulator L17–23仅对真实符合age、land/ocean、kind、peak、radius约束的贡献读取memo；若未实际见新旧正hill差影响活火山守卫，报告哪些 guard 已真实执行及哪项未证实。独审已另固定634真样点，不拿作者数据替代独审。

### 已完成4点原始入口预研（不是B2b候选验收）

本目录 NativeSupportProbe.java 以Java21对已冻结 classes 编译、无生产改动，实际运行exit0、stderr空。用真实context和climate支撑对比raw/grid/climate值均逐bit一致；H0 water=UNKNOWN。两区域256中心Gold hill=0x1.1c8808dbbfd53p3，42 hill=0x1.78d548ecaf0fbp-1，均正；nearest1024中心Gold(-18176,21760)和42(-15104,-18176)hill=0，故检测上述各区域全部4个合法节点，拒绝事后盲目寻找漂亮响应。原始命令/输出/exit保留。没有候选实现测试结论。

## 4. 真实通过条件及停止

1. 旧原件锁不变、两overlay和新核心规则可审查，不复制或污染旧基线；独立候选构建JDK21。旧默认所有已见raw/sample/guard/grid/owner/气候fixture输出逐bit，对原旧H0及必要门禁重跑；未执行逐项标UNVERIFIED。任何旧路径变化立即回滚/REVISE。新规则严格身份/摘要，未知reserved拒绝；旧规则不自动启用。
2. 每个 actual source 用同seed真实新旧WorldKey分别独立owner调用；底层已证明除hill外应保留纯地质Geometry，hillScale=0.75唯一改变；旧hill0时Geometry不变，但最终宏观可因其他火山center的hill变化而间接响应，必须用真实守卫重算解释，不能强行宣称所有局部zero都最终不变。记录非线性海岸、火山/cap副作用与实际归因，不能强制新高程下降或截取海水。
3. 真同源 raw/grid/climate节点按位，支持完整world/绝对坐标和源数据证据；H0原mapping消费自己的正确prior，新/旧交叉拒绝。保持海侧和未知语义；如实际海侧有改变报告并标后续H1重算风险，不填水。原climate/guarded路径二进制旧校验；同一Scratch跨MacroGridOwner拒绝、原已有VolcanicMemo显式切owner重建，old→new→old各验证真实值/命中；真正独立Session warm/cold/reverse和双线程重合抽样；不能靠全局变量切换。
4. 局部/区域变化只报告真实数值，有可能常量位移无坡度改善；即使全部通过也只是单丘陵机制统一宏观输出的功能性实现，不增加美观/底层综合评分、不保证可玩西欧预设。若positive/halo/guarded作用不足，记录未覆盖，停止扩大范围。性能一轮一seed的合理定界测量，不能当Minecraft实际TPS。
5. 本轮结束不继续堆叠精细气候。实际终端、开放水文、侵蚀、生态、玩法最终接到电脑Q5/H1分别验收；真实游戏、确定性、存档和性能门槛保持HOLD。

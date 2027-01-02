# B4 | Hn最终固体床面来源资格审查

正式电脑派单8303585417，负责人最新授权：原坡脚过渡研究停止（只读发现旧S1b2a有足够实际剖面，不再运行/写该项）。本轮只研究最终演化床Hn真实来源，纯原生只读；不改生产、主线、游戏、Q8b、旧存档、远端。不实现新侵蚀、材料或水文，不把H0换名或给已有数值声称额外权威。当前判定 Hn=HOLD/UNKNOWN。

## 1 固定实际源码调查

固定6618dd4fe242617b7a76853925d4ec779fb42d2c的pilot-root/payload，实际Java源计数105（core36、research11、verification58）。全core/research源搜索final bed/Hn/FINAL_SURFACE及new BedCandidate、LandResidual.Cell/step、EpochSettlement.prepare、discretize调用。此冻结集合唯一实际生成候选床的构造点是InitialSurfaceH0.Sample私有构造，其他核心命中SurfaceDrainage bed数组、MarinePotential消费discretize等并非Hn生产者；LandResidual形成不可变材料账投影，但没有同源H0→自然库存→最终床的生产接缝。验证源码含受控合成床/账，不是自然生成生产者。

|实际类、函数|权威与阶段|不足/不允许冒用|
|---|---|---|
|core/tw/geo/MacroGrid4、TectonicContext.macroHeightAll、NonVolcanicMacro、MacroHeight|真实统一宏观先验，public固定Grid4、原raw机制、B2b已验研究hillRelief*.75只是明确新规则的真实对应先验|宏观先验并非实体solid；丘陵/火山/沉积形态proxy不提供岩石类别、风化库存/自然活动层；多规则不得混|
|core/tw/surface/InitialSurfaceH0.generate(Source Mapping,expected revision,column,MacroPrior)，私有Sample构造|STAGE=RESEARCH_INITIAL_SURFACE_H0、VERSION=s1b1-c1-sea-anchored-h0-v1，使用真实公共macro prior及C1映射的初始连续固体候选；同profile/fixed datum/actual source，保留独立WaterCandidate.UNKNOWN|原注释明确not final terrain/actual sea/water/erosion；不包含经确认的岩性、后期侵蚀/堆积或自然水位，不能称Hn|
|core/tw/surface/SurfaceContract.CandidateRevision、BedCandidate、WaterCandidate、discretize|公开record校验非空、有限、datum和metadata一致，离散将top向上取整为FirstFreeSolidBoundary（可为空/上界sentinel，I2已实证）|公共candidate构造允许合法数值和自由producerVersion，discretize只做合法候选转换，不是认证真实来源、公有record非所有权证明。已有SurfaceContractGate大量测试受控输入是正确设计用途|
|research/tw/geo/AirReferenceScope.sample、sampleAt|私有immutable snapshot，从真实公共prior和H0 mapping构造每个真实Sample，并保证revision/world/profile/coord/水UNKNOWN；owner-bound证明模式|只有H0，不提供演化最终床或活动层库存|
|core/tw/geo/SedimentBase / IsostaticBase / PairCrust / LateCrust / CrustBackground / VolcanicRelief|实际已存在宏观地貌形成proxy；M1实际证据说明nominal density/Km thickness、crustProxy、sedimentSag、mountainEnvelope、火山core等的来源|形态沉降不等于真实沉积质量/体积；名义物性不是分类岩性/成分/土层；不能从land proxy或Y63自动认证实际陆地；没有自然风化开账|
|core/tw/land/LandResidual.Cell（公开opening ctor）、Snapshot、step|真正有限闭域LAND活动层transfer算法及精确账：world-block²面积，world-block³精确B/V，旧字段worldZ是垂直世界Y投影，H为厚度，非后续整合输入；alpha为无量纲试验强度，referenceLength为world-block；输入初始B=worldZ·A−H·A、V=H·A而非实地测得基岩|Stock注释明确KNOWN是caller-supplied numeric而非verified physical soil，KNOWN_ZERO也须实际来源确认。DOMAIN.LAND、SEA等caller状态不能从字段名称或高度直接推出自然真值。UNKNOWN/PROVISIONAL_UNSETTLED无数值H；MODEL_ASSUMED或provisional状态不能提升为自然库存|
|LandResidual.solve/Result|MODEL_ASSUMED标provisional；结果可有数学诊断next、Output、Transfer、BoundaryReceipt；后者已发给双方不是新借贷；完整闭域和数值合法时可为VALIDATED_CLOSED|VALIDATED_CLOSED只证明已给定研究库存和机制的数值条件闭合，不能证明初始stock真实性、实际岩土或自然演化时间；公开Result和状态标签均非final-bed来源认证|
|core/tw/land/FaceTopology、EpochSettlement.prepare|矩形正长度共享面唯一、缺段/重叠/错误owner阻断；prepare验证manifest/packets及同epoch，内部LandResidual.step仅VALIDATED_CLOSED才通过研究结算|不存在自然初始物料权威；不能把sourceStage字符串、世界、owner或合法epoch误作来源证书。没有真正Hn的SurfaceContract适配生产路径|
|core/tw/land/CheckpointStore.initialize/read/commit、CheckpointCodec|initialize接受caller Snapshot；read/Codec解码精确B/V与投影核对；commit内部prepare且VALIDATED_CLOSED才原子replace，防重放/过期、恢复账权威|持久化合格仅对该账/时序起作用；初始假定库存不会因写入checkpoint、hash有效或成功重启变成真实自然物料。无需创建任何checkpoint|
|E1AssumedSlopeTransport.bind/Scope.run（已验R1）|从authentic H0构造1格假定LAND活动层，若缺厚度使用UNKNOWN/NaN；明确MODEL_ASSUMED厚度、mobility、alpha、外界，沿原LandResidual/epoch检查只研究；原实证PROVISIONAL_NO_PUBLISH，publicationCheck.next空|不接受旧诊断next反馈为真实H0；不能将ASSUMED改KNOWN或把诊断的worldZ换名Hn。本轮不重复运行E1|
|H1/H2人工槽、OB研究、H3 finite runoff、H4a|前者为显式人工热力/凝结槽的条件量及一次研究escrow；H3为外部显式假定量1/256world³的有限路由；H4a真实ERA5数据访问/世界尺度映射未获证据，自然供给HOLD|都不是自然降水、实际河流、真实地下水、土地泥沙来源或物理时间；不能互相重复记账，更不能用H3水量支持实际侵蚀|
|H5/H6/H7与B3/I2|原实际H0有限几何阈值、同域跨tile拼接、D8局部两步连续/离散几何、低缓建设诊断、离散候选高度测试；均明确真实水未知|没有材料或最终床生产，不能证明自然地貌演化；H7的整数平步也不能认证连续地理通路|
|Q1旧诊断工程、M1/Q6边界|手机本轮仅能复核旧冻结Java source和既有源码证据：M1明确无实际材料权威；Q1旧构建当时诊断/未接管地表，PC独立实机继续；原版材料保留路线应核已有真实surface/ore/feature/default block等合法资源/调用入口后使用|没有真实mapped SDK及当前PC运行证据时不推断具体API/阶段，不保证改变地形后资源分布逐位相同；不修改游戏，不把原版材料/体素或H0误称完整自然演化Hn。PC后续正式接口须独立批准|

关键冻结源码SHA256：
- InitialSurfaceH0.java 0de8a9eab60a4dd04b029f8d0336df41b7ed72ca985972f1b6f1275b644497eb
- SurfaceContract.java 1aa8a81d4c12b44f3a9f09d6d6a0750c55225907f433d2369d1b5426fdc7fcb3
- LandResidual.java c23f2f9d41f0a1d9a5c60c853b0dec400a15adc92997254a5b85b0ce8bf7f0f5
- EpochSettlement.java 06cdca28163b8ced4abb608f011c01d1129fbce679ad10ecbd1a52d2f839f5af
- CheckpointStore.java 220dbe34053a6bf72839764a8b7e29501a2cc72e47c08a421ff6ec74b39834d1
- CheckpointCodec.java 689ff9845add69896b384515652eb79101fb3c73267df2ac4798b994ecb56002
- 已验E1 source 5d897b755967eb0557d26085f20519997aa5df22ada90cb425487c928c4a9da7

## 2 最小实证：同revision合法伪造不能认证Hn

方案A（采用）只读authentic AirReferenceScope，用原H0 Sample/Bed/Water/WholeBlocks，核身份及冻结B3数值。每行独立记录：
- full WorldKey identity/seed/dimension/rules，profile version/datum/sea reference，producerVersion、epoch、actual H0 stage/source stage及mode、绝对x,z，continuous H0和原整数首空固体边界；H0状态可真实RESOLVED。
- 实际岩性、自然活动层厚度/stock、真实床基datum、自然侵蚀搬运沉积收支/外界与最终Hn生产者权威：UNKNOWN / no candidate。自然时间、物理世界尺度和真实水也UNKNOWN。明确H0是合法初始床而非Hn；不得以Hn=H0或Hn=H0+试验残差做默认兜底。
- 只在独立诊断内说明来源资格：原SurfaceContract.BedCandidate同revision metadata但非genuine Sample.bed引用，可以合法构造不同有限高度；discretize以同一expected revision及真实unknown water接受合法candidate（恰承诺其数值转换），且输出可与实际H0整数不同。另一变量只改producerVersion/epoch，若同构造匹配的WaterCandidate和expected，旧generic conversion也能合法映射；把同样高度/相同坐标重标Hn不获得来源资格。反例是测试用假候选，不为实际E1/陆地/自然物料构造库存。若故意expected仍原revision则跨revision应拒；不得将拒绝与合法同revision反例混为一谈。新隔离诊断不接受caller candidate作为真实最终床，也不创建虚假Hn对象。只验证genuine H0身份及缺证，不新增生产类型/认证库/API，不改原generic conversion。
- 原LandResidual Stock.KNOWN callers/epoch数字闭合的源级核验即可；用E1真实旧证据证明ASSUMED阻断，不需重跑E1/旧全套、无新假库存模型/检查点。不可把单一算术收支或数值等于0当证明物料不存在。

方案B（拒）：创建新的伪自然土层、用海陆proxy给定真实LAND、将H0/SedimentBase或E1残差改名字/epoch成Hn、自动接受合法BedCandidate或已序列化库存；各做法都打破来源资格，导致看似完整但未被证明的最终地表。真实水/岩性尚缺时优先已有实际MC接入及明确H0用途，不应为追求名词“最终”延长一串纯条件研究。

## 3 固定两真实2×2执行样点

延续B3两seed及reference规则，WorldKey("09-public-macro-map",seed,"overworld","reference")、VerticalProfile("S1a-test-overworld-v1",-64,320,63)、Mapping(epoch0,160,64,304)。Gold (20480,9216) 与42 (-9264,-6176) 为两个B3实际窗口中心2×2 p1，8真列，不再采大窗、不新增seed。真实原Java采样与discretize后比对冻结B3 phase03-b3-buildable-study/experiment/final/actual/actual-H0.tsv SHA256 bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c。设计已只读旧证据得到：

|seed|坐标|H0Hex|原 mode|firstFree|
|---|---|---|---|---:|
|Gold|20480,9216|0x1.0c36cee347c03p6|ALIGNED_EXACT|68|
|Gold|20481,9216|0x1.0c48162ea580bp6|LINEAR_X|68|
|Gold|20480,9217|0x1.0c4080e7dea3ep6|LINEAR_Z|68|
|Gold|20481,9217|0x1.0c51dc620c6d2p6|BILINEAR|68|
|42|−9264,−6176|0x1.89bea0631d9p5|ALIGNED_EXACT|50|
|42|−9263,−6176|0x1.84233bbd00498p5|VOLCANO_EXACT|49|
|42|−9264,−6175|0x1.96b87972d7ce1p5|VOLCANO_EXACT|51|
|42|−9263,−6175|0x1.9144029b3f7adp5|VOLCANO_EXACT|51|

八条均真实B3解析到H0，actualWater/actualMaterial UNKNOWN；Gold全数高于Y63、42全数低于，**不能按此推断实际LAND/SEA、岩性/活动层或真实水**。这八个原始实际值涵盖aligned/linear/bilinear/volcanic公共源，后续门只需证明genuine H0保持及Hn资格拒绝，不新增地理计算。作者与独审各自主证据，不把设计只读表当本轮Java运行。

## 4 下一阶段最小真实producer接缝（仅提案，不编码）

未来若用户授权真正的最终床生产，先有唯一真实/经授权建模的物料源，不能把“真实”理解成必须逐米复制地球实验。一个可信地理引擎可用有依据、同WorldKey、尺度明确并已验收的程序化地质物料模型作为正式owner；但目前的proxy/人工试验未获此权威。应最小定义：

1. 完整WorldKey、绝对Column/CellKey、pitch/area、纵向datum、原H0完整 source stage/version/epoch 与真实父样本来源指纹；新的演化 producer stage/version、计算时期/明确是无量纲过程还是实际时间，不以字符串自我签发。小范围不可变、唯一owner-issued结果，保留输入接收权而非让consumer重构。
2. 独立实际domain/材料状态（LAND/其他/UNKNOWN的真实建模理由）；活动层厚度/库存、固定床基与单位 world-block、world-block²、world-block³；若应用m尺度或kg须明确获批的转换、密度来源。未知保持空，零必须有证据，ASSUMED仍不可正式生效。岩性类别/料层必须来自获批模型或保留相应UNKNOWN，而非为所有材料缺位捏造结果。
3. 一次演化step/epoch及合法边界：已验收的来源/自然或模型供给、风化/侵蚀/沉积、搬运与库存账，避免重复计入；LandResidual的精确B/V与跨区共享面可复用真正有效子集，开放/未知范围保留未结算。若只有已证无水依赖的坡面过程，明示该阶段边界/未含过程，不能默认完成真实水蚀或全域演化；自然水源需独立H4a等后续授权。EpochSettlement关联真实owner与validated arithmetic，禁止从状态标签取天然权威。
4. 结果仅在上游资格、域覆盖、真实库存账、已验收过程及世界尺度满足时，由上述唯一实际producer提供演化床Hn；明确引用旧H0和已结算物料源，不从投影double重新建账，不接caller裸height/BedCandidate；精确状态与派生连续Y及原discretize转换可核，重复/错误owner/阶段/revision拒绝。所有消费者只读这一个真实权威，不在水文/材质/游戏生成各自重算冲突床。缺任一必要权威则该后续阶段仍UNKNOWN/HOLD，不能伪造高程用于正式发布。
5. 最小可玩路径可以在作者另获批准后明确使用“H0初始候选地表”配合合法已核原版材料/矿物/洞穴配置与实际MC生成阶段，验证实际接入、差异、存档/生成顺序与性能；此业务决定不等于已有Hn或真实生态、侵蚀、水文完成。未来正式新床的接口与存档/身份必须独立审批，当前不预造复杂抽象。

## 5 通过与停止

8实际原H0来源/数值/原离散全一致；明确Hn输出无候选、原因稳定（缺真实material/domain/active stock/evolution settlement/final producer），不出现假0、假Hn、临时库写入或原源码修改。受控同revision合法不同数值、相同数值伪证和自命名stage/revision证明generic candidate不是来源授予，真正wrong revision/coord拒绝；记录原API允许的合法候选转换不是原核bug。作者/独立复测者实跑，说明静态源结论与实际控制证据区别。既有E1与M1真实缺证复用，不新增人工库存/侵蚀计算；当前没有真实Hn producer，结论为研究门已验证但实际Hn HOLD。完成即停止，不重复H1-H7或探索无关气候/地表参数。

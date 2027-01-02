# H2｜一次条件液水库存借贷与候选接收（最小事务设计，研究 HOLD）

授权：电脑 H1 已停写，固定公开归档5e7e7a52ed9a09befdc9917aced881506e857e1c，原父6618dd4fe242617b7a76853925d4ec779fb42d2c（冻结源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3）。手机 B2b 研究不激活；不与电脑 Q5 世界接入同改生产。用户强调尽快可玩，此处只把可证已接受的机械液水增量转换为一次有限账本，不增加天气/气候方程、自然降雨、流量或虚构水头。真实地表水库存尚不存在，H2结果只能为条件待决信用，非世界实际水权威、非持久存储。本轮不写生产、存档、协议或远端。

## 1. 实际来源、根因和竞争方案

本次匿名HTTPS Git读取 H1 分支，实际确认固定 HEAD 5e7e7a52...，阅读 computer-h1-archive/src/tw/experiment/H1DepositView.java（SHA256 86ff8247eccd369a6b46495966a4d214919139fabe8aa765ff73e3264ea56b04）、START-HERE、IMPLEMENTATION、独审及测试。父已将完整45文件固定归档保留核对。旧H1证明：EA/DA×正逆序作者各13428检查/20拒绝，独审各1387/44，黄金两柱正热力，独立seed真实几何但拒绝热力。本轮不冒充重跑其全部门禁。

H1.evaluate 在同一AirReferenceScope调用OB4，返回 public Batch/Candidate/Quantity 的纯派生统计；Quantity只复述原OB3机械ledger的r、容积和当时空气侧参考焓，没有可信当前tank消费动作。它可重复调用，不授予新水、不能累计到人工tank或实际世界。H1.bind 已从同一真实H0、所有边OPEN_UNKNOWN和p1网建SurfaceDrainage；Scope.describePath只描述真实几何接收者至末端，不证明输运。H2复用这部分，不调用H1.evaluate再次进行同样热力。

原机制 SurfaceDrainage 的D8是几何（对角不是实际MC共享面），OPEN_BOUNDARY/OPEN_NEIGHBOR表示开放/外部未知；BasinStorage.observe是几何容量，solveAssumed仅明确假设储量/边界，不能产生实际水头；EpochSettlement.prepare的Manifest/current/RegionPacket是LandResidual固体活动层事务，输出同一物料的借贷views，不是水库存持久化。借鉴完整owner、一次借贷和失败不发布原则，不重用固体type、不造另一个通用状态机。

A（选）：一个真实父条件槽的私有、有限、一次性分账。复用H1几何与真实OB4受控scope，不重复热力，不接受派生Quantity。显式源列、scenario及给定出口量，仅真实机械入槽监管额度的一部分可借记，贷记同一份待决holding。单一owner成功一个正额事务后不可再次，失败/零量无贷记。

B（拒绝）：直接将H1.Quantity作为新水沿D8流到末端，或当作BasinStorage.incoming再次结算，或将人工LOW约999kg槽全部视作降雨。会重复库存、误用条件槽、假定几何图是水文时间过程；没有实际外部承载权威，禁止虚构闭域/壁、洼地或出口。当前不存在真实自然水量和许可，Q5最小可运行替代路径为现有真BedCandidate（H0）及同revision D8邻向/开放/未知端的只读形态诊断，给可玩地形调试与后续水文准备；H2不能擅自替换游戏现有水生成逻辑，未知水不直接填空、置干或创建水头。真实产品水源须另获批合法供水库存和边界后整合。

## 2. 最小接口与唯一owner

候选 Scope/Trial.bind/open(AirReferenceScope h0,CandidateRevision expected,Grid p1,Column source,H1DepositView.Scenario scenario,[bounded trial identifier])：

1. 单一Scope固定一个源列、一个scenario、一个revision、一个真实geometry；内部调用原H1.bind(h0,expected,grid)建所有OPEN_UNKNOWN边，复用describePath(source)及对应原H0 bed。源真实已知固体BED、完整World/epoch/source确认、WaterState.UNKNOWN/head空；非法或外部输入拒绝。

2. 内部自己的WarmReequilibriumExperiment.bind→prepare→equilibrate只做一次真正OB4来源求值（包括已完成OB3）；原profile1m、area1m²、subdivisions16、两GOLD允许site及revision/真实source token，核实OB4和OB3 accepted、原机械ledger及canonical父。错误seed/22m非授权profile/错误WorldKey、未注册源、缺scenario、OB3/OB4失败按原规则拒绝或UNKNOWN。不接受任意外部State/Quantity/Ledger、不把旧热力scope回执重新准备成新scope内权威。

3. 准备产生唯一私有不可变初始账本与路径；Scope没有再次prepare、多源汇总或回填接口。commit([immutable owner prepared/expected token],OptionalDouble e,Destination)只允许同一私有token一次正额成功。建议同步锁只保护本地单trial commit（不全局锁、不跨区线程表），成功写入不可变新账本与唯一receipt的同一原子步骤并标spent；旧token、foreign owner、spent都拒绝。并发调用实际只能一个正额成功。失败不发布新库存、信用或部分借贷；初始/快照只读。若选严格线程owner实现需同时验证非拥有线程拒绝及合法owner的一次成功。

4. e=0返回NO_TRANSFER，无receipt、信用、修改或消费正额资格，重复零量不可积累。正额成功后任何再请求（incl0）拒绝REPLAY/ALREADY_SPENT。缺失/非法量、超额、无权目的地、错误owner等失败不消费正额资格；合法trial可更正错误请求后进行其唯一正额。accepted receipt不可作为再次输入。

5. 独立新scope是独立反事实，跨scope不能汇总，并不提供全局持久去重、重启恢复或真实存档证明。scenario/trial id仅标识研究，不是世界自然水源授权；不要为假设未来建立数据库、静态ID注册或通用ledger。未来实际世界单一authority/持久化须单独批准。

目的地两种，**一次只贷记一桶**：
- SOURCE_SURFACE_ESCROW：账本关联源列已知H0 bed，仍候选、非真实方块水/水头。
- OPEN_BOUNDARY_PENDING：调用者明确选择，且真实H1 PathEnd=OPEN_GEOMETRY、最后节点route=OPEN_BOUNDARY（不准用OPEN_NEIGHBOR、AMBIGUOUS、LOCAL_MINIMUM、UNKNOWN或伪造的开放面对外）；有真实H1路径。holding仍未出流，只附真实终止列标签供后续检查，不声称水已沿D8移动、未赋真实外部face接收者/流量、不得流出计算域。条件不符拒绝open credit；SOURCE_SURFACE_ESCROW可作为不移动的另一独立hold选择。

H1 geometry、H0 water/head与地表高度保持不变；不调用BasinStorage.solveAssumed，不生成WaterCandidate、不做MC方块更新、真实水头、渗流、重力输运或时间推进。

## 3. 质量与参考焓精确借贷，而非新高精度物理

S0=真实canonical tank.waterKgM2，S=accepted OB4.state.receivingLiquidKgM2，r=原OB3机械ledger.transferredLiquidKgM2。确认OB3与OB4 receiving state raw bits完全相同（OB4只relax air），已接受机械r源可信。各真binary64有限值用BigDecimal精确表示，与H1/LandResidual账本哲学一致；不重新求温度，不把精确小数再近似成double灌回OB4。

    available=min(exact(r),exact(S)-exact(S0))
    0<exact(e)<=available 且 e<=S，拒绝before<S0、r<0、负/非有限/正次正规的请求
    S'=exact(S)-exact(e)
    credit M=exact(e)*exact(profile.areaM2)
    V_m3=M/exact(profile.waterDensity)
    V_world3=V_m3/exact(profile.metresPerBlock)^3

严格取实际入槽变化与原机械许可的较小者，不能挪用S0人工既有水。混合槽中分子归属不可追踪，这是增量支出上限，不假装物理取出原凝结滴身份。profile严格原1m/block、1m²、rho1000，精确除法；未知未来profile不猜。e>0正常binary64在本精确小数账本中能表示，不从巨大槽双精度背景中做差、不设坐标阈值。即便只超过realized上限1 ULP亦拒绝。 

原OB3机械入槽显热随当时airT，液体已混入槽/底材。H2退出液水以原OB4真实槽温Ts（保持）计算**混合参考显热**，以原stored Hg为起始库存；不得重复扣原空气焓、原机械焓或潜热，不能重构热容去覆盖stored H：

    ΔH_areal=exact(e)*exact(profile.liquidCp)*(exact(Ts)-exact(273.15))
    H'=exact(Hg)-ΔH_areal
    credit J=ΔH_areal*exact(profile.areaM2)

温度非法、信用H负/超过stored Hg或源不一致则拒绝。原air所有字段按位保留，skinT按位保留。原stored Hg含上轮数值误差，保持同一权威基准；同温取出液水使既有槽参考热量关系保持，而非新的温度模拟。核验精确S0保护、before−after=credit/A、H before−after=creditH/A、一次唯一信用，任何失败无部分发布。参考焓账本不包含重力势能、外部功或真实热交换，不能宣称自然系统全能量守恒。

## 4. 真实正源与冻结测试

实际 H1StockWitness.java 从固定H1原源重新编译，冻结OB4/旧core实际入口 H1.bind及OB4自产状态；h1-stock.stdout/.stderr/.exit保留。实际exit0、stderr空。此为真实父来源、路径和显式小数投影，尚非H2真实commit。

Gold seed6542668978087074185、原profile/epoch0，两柱5×5 p1中心±2；canonical Q=10e6 J/m²、原机械r=.125 kg/m²、出口e=.0625 kg/m²：

|site|实际S0→S|实际Ts K|原H1实际终端|精确投影近似|
|---|---|---|---|---|
|HIGH(20864,-9600)|0→.125|296.88806393018|(20866,-9602) OPEN_BOUNDARY,3步|available=.125，剩.0625，V=.0000625m³，mixed H≈6201.56920176J|
|LOW(21888,-9600)|999.136000000000422…→999.261000000000422…|290.65463082018|(21886,-9602) OPEN_BOUNDARY,3步|available=.125，剩999.198500000000422…，V=.0000625m³，mixed H≈4573.08480177J|

原机械H仅469.26632878J和1121.43733089J，明显与混合退出能量不同，是必须测试的真反例；由于混合槽和底材已储有热，退出液显热可大于原入液显热，但stored tank H必须准确减少对应数值。水仍UNKNOWN。精确小数全数据见stdout。

实际门禁：
- 两真site，各以两个不同独立trial分别 SOURCE_SURFACE_ESCROW、OPEN_BOUNDARY_PENDING，正额e=.0625；若含合法OB1路线也实际核对（不增加新气象条件）。r=.125全额只减可支出增量不动S0；nextUp(.125)及超额含旧LOW人工存量严格拒绝。零额no-op后合法正额可成功一次；r=0的正请求拒绝。
- 缺Q、缺r、OB3过额、OB4失败、缺e、负/NaN/∞/正次正规、seed42（实际H1几何可得但热力拒绝）、错revision/epoch/world/非pilot、缺实BED/offgrid/nonp1、错误token均不得发出信用。保留原H1已有真实5×5及独立种子几何负例。若不能实际见local minimum/ambiguous/OPEN_NEIGHBOR，只受控真实拒绝条件/静态审核并标“自然实际未覆盖”，不伪造terrain验证通过。
- 同一owner并发两正请求只能一个成功（或明确线程owner机制及实际跨线程拒绝+合法owner唯一成功），复用receipt/旧token无消费。错误请求之后合法唯一正额可成功，新scope同scenario独立但不合并。精确质量、V、参考焓、完整来源/状态，原Parent和H1 immutable；正反顺序、EA/DA等原纪律。既有H1作者/独审聚焦相关回归、父锁、必要真实OB3/OB4及地理门禁，未重跑旧47全量和MC门槛如实标未测。
- 独审从真实encoded字段独立算精确借贷和单位，实测过支/重复提交/零或非法/foreign成功后不额外消费。没有天然水源、持久存档、实际跨区流或可玩地表水的结论，不能以本账本通过宣称这些通过。

## 5. 结束标准

任一原子借贷、源权威、物料重复、fake出口/head、水或scope跨复用失败，HOLD、不进入整合。通过后仅能交付“真已接受条件机械增量的一次有限候选转账”。电脑Q5可继续使用真实H0 bed和几何诊断，不受此试验阻塞；实际自然水源、真正库存及持久/区域权威另经负责人批准。不要继续发明天气或昂贵高精度迭代来吸收一笔有限试点增量，后续优先面向可玩V2.0需要的合法水源和终端模型。

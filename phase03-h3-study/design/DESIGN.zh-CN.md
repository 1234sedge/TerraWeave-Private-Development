# S1-H3｜真实 H0 上有限显式供水与几何汇流（最小可用切片；研究 HOLD）

固定地理父6618dd4fe242617b7a76853925d4ec779fb42d2c，源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。H2研究候选归档dacec153e07b322f6b20db6ee51db6da9ad440e5，B2b仍不激活。电脑Q5独立准备真实Minecraft，本任务不触碰Q5、正式源码、世界存档、协议或远端。用户要求早期可玩，停止过度人工热力水槽/云微物理。本轮只有一个真正可衔接到地形调试的低成本输入→现有流向图→有限汇流量/终点候选的独立切片；不宣称已生成河流、实际水头或自然降雨。

## 1. 权威审计与选择

实际源码相对 pilot-root/payload/src：
- core/tw/core/ZonalForcing.java L36–38 的 latitudePrecipAt 是[0,1]无量纲纬向背景指数，注释明确不是局地降雨；backgroundAtModelZ L41–66 的折返模型纬度、参考温度、legacy radiation/wind proxy，不代表现实地球位置或天气。L69–93 的24 local seasonal slots与TOA日均短波W/m²是条件辐射，不是实地净辐射、季雨或时间累积。VolcanicSources L26还消费纬向指数：不要改它来制造一套新年降雨或破坏火山源。
- research/tw/geo/ClimateTerrainSupport、BudgetA2Consumer、ChunkSupportBudget真实宏观节点/海陆支撑，是既有同源地理数据，不是 ground moisture/实际土壤/水头；research/tw/climate/SeasonalWind与RossbyBackground只输出条件风向及代理（owner-bound receipts），无校准水汽通量/蓄水/区域P和ET的物理单位。LocalThermalPilot及OB1–4只固定Gold两site、人工槽、假设热水质量和时间，H2一笔待决借贷亦不具有自然供水资格。
- research/tw/geo/AirReferenceScope.sample实际采样同一Mapping与MacroPrior的H0固体表面，保留WaterState.UNKNOWN/无waterHead；core/tw/hydro/SurfaceDrainage已有p1有限图、严格DOWNHILL/PLATEAU_RANK接收者、OPEN_UNKNOWN边界和terminal分类；BasinStorage.observe只能观测指定水平线下的条件容量，BasinStorage.solveAssumed明确不接受OBSERVED_RESEARCH_COMPONENT作为真实湖库存。H1曾绑定实际H0几何，但包含人工热力诊断；H3不应依赖其thermal pipeline，直接复用同一底层SurfaceDrainage，不复制流向算法，也不构造第二个引擎。

路径A（未来真实/可控气候抽象）：现实水量模型可把明确周期降水、实际蒸发/入渗、初始存储和跨界量转为每列净供水，采用既有实际纬度/地形/湿度驱动数据及经真实样本校准的有限尺度方法。现实依据成立但当前没有用户批准或现有权威的可用区域mm/time、物理米尺度、ET/储量及边界通量输入；不能把纬降水index、温度proxy、群系、噪声或人工槽乘个常数叫自然雨量，不把年/季标签冒充实际时间轴。当前**不实施**该方向；保留一个明确外部供水输入契约，使以后无需另写routing即可接入经批准的物理或玩法抽象。

路径B（本轮选择）：给定有限明确**模型体积**供水及本格处方扣除（不是实测蒸发），在真实H0几何图上精确累计净量。仅一个receiver DAG消费者/账本，不修改地形、不填洼地、不接实际WaterCandidate。将可见的流路与贡献量/端点分布提供给未来Q5真实地形诊断、识别哪些地貌可能形成河谷/湖盆及哪些缺边界权威；不生成自然水位、河宽、流速、河流或真实时间尺度。对用户目标比继续人工热力更有价值，运行量随有限网格线性增长。

## 2. 预登记输入、单位与结果权威

单位 **1/256 world-block³ =1个整数quanta**，不是kg、m³或mm/day，无实际世界物理倍率。p1每格水平面积1 world-block²；当前只是某个有限模型区间的给定体积；未指定自然年/季长度、基线量、水深或天气。不将H2的实际人工槽kg换算挪作本例供水。选择整数而非Decimal/大量高精度迭代，是明确且极小的试验分辨率，输入由调用者显式声明而非内部四舍五入。未来物理量转换需独立批准权威与尺度；可用已有精确Decimal模式但此轮不新增。

每个绝对列恰一项绑定trusted CandidateRevision 的供给记录，例如 (Column,OptionalLong suppliedQuanta,OptionalLong prescribedLocalLossQuanta)。supplied≥0、localLoss≥0且≤本格supplied；扣除是在流路计算前的**本格输入边界账**，不能为蒸发需求偷偷借尚未到达的上游量。例：P=4 quanta/列，L=1 quanta/列，净R=3 quanta/列；这只是明确试验源，不赋自然降雨。另零供给案例、单源及不均匀外部指定案例验证传播和合流，不引入随机分类权重、真实P/ET推断。缺记录/重复/多余/外格或foreign revision为非法结构，任意合法记录的数值optional缺失则整个请求 UNKNOWN_INPUT、无部分数值ledger（不能当0）。有非法正负量/超loss即拒绝，即使其他格unknown。使用 Math.addExact/subtractExact，所有gross供给、gross扣除、净量、incoming、terminal各自overflow即拒绝/HOLD无partial publication，不能只看net能否表示。固定MAX_COLUMNS沿原SurfaceDrainage16384，O(V+E)有界空间，不新增缓存或区域回写。

Scope 绑定真实AirReferenceScope/expectedRevision/p1Grid，按原每列注册BedCandidate（必要时允许真实unknown bed，不伪造数据），完整显式OPEN_UNKNOWN exterior face；原SurfaceDrainage.analyze唯一发行Result。不得接收任意调用者伪造SurfaceDrainage.Node/Result/高度图给予真实权威。 Scope只记录geometry+完整source identity。每个试验是纯相同输入的反事实计算，重复结果不累计实际库存；H2一次真实人工条件转账不与此新来源混账。

## 3. 单次有限累积和守恒

保留原receiver唯一图；每格仅DOWNHILL/PLATEAU_RANK有合法目标。对真实同一图做防御检查：目标在有限网内、对应真实known solid bed；严格DOWNHILL目标低，PLATEAU_RANK同高且rank降1；终点不得有receiver，非法或出现cycle拒绝而非兜底假造出口。该图按原规则无环，使用Kahn一次topological pass（数组索引及入度，固定canonical格次序）；不另算流向或priority-fill。每格收到上游量后：

    localNet = supply - explicitLocalLoss
    throughput = localNet + sum(incoming real receiver edges)
    if 有真实receiver: send=throughput; hold=0；只给该receiver累计一次
    else: send=0; hold=throughput；终点分类保留原原始Route
    全域 sum(supply)=sum(localLoss)+sum(all terminal hold)

额外要求 processed==grid.size 且每条receiver恰结算一次，不能顺序遍历漏后来的上游量。Throughput是**经过各节点的诊断量**，同一份水沿多节点可出现，不能全格求和冒充库存。每格公开明确local/incoming/throughput/sent/held/receiver/route及累计贡献统计，最终所有终点holds才是唯一终态预算。各terminal kind单独列，不合并成所谓外流：
- OPEN_BOUNDARY：未知出口待决库存，**未离开有限网**，不宣称真实河口、外部接收对方或流量。
- OPEN_NEIGHBOR：未知几何/内部缺口待决，同样不传给不存在的邻点。
- LOCAL_NO_DESCENT：已知局部最低终点holding，**不是湖/积水深度或容量**。可另用BasinStorage.observe在指定试验ceiling诊断连通组件与条件容量，但不结算实际存储、不虚构sill/outlet或认定全部上游归同一容积。条件容量不能反向限制本轮终点hold后删除物料。
- AMBIGUOUS_DESCENT/UNRESOLVED_FLAT/UNKNOWN_BED/NO_SOLID_BED：给定有限输入保持unassigned pending，无法确定实际路向；不得默认填0或“向最近河流”。
- 此scope全OPEN_UNKNOWN，DECLARED_OUTLET_AVAILABLE应不出现，若出现fail closed；绝不通过添加闭壁或宣告出口让全部水排完。

D8对角只表示几何接收关系，真实Minecraft方块可通流面/存档水尚未验；例如Gold本试验49条有效边全是对角。此步只给定量的**潜在汇流强度/路径端点**，不能冒充已经过真实face出水、水流动力、挖河侵蚀、湖头或自然降雨。所有supply/loss/vol标MODEL_ASSUMED或等价条件试验；原WaterState.UNKNOWN始终保持。

## 4. 两seed固定实际样点及已完成原核几何oracle

Gold6542668978087074185：HIGH(20864,-9600)周围9×9 p1，Grid(20860,-9604,9,9,1)，81列。
独立seed42：实际H1观测盆地 Grid(-9308,-6128,25,25,1)，625列，观察anchor(-9296,-6116)，指定非物理ceiling133.10839161263326可得条件容量，嵌套136.01862699915364拒绝。全部外边未知，不设人造wall或出口。
两窗共706列。预登记之后不再扩种子/样区去寻找更漂亮或绿测试。实际原source witness：
 
    TW009/toolchain/jdk21/bin/java --source 21 -cp pilot-root/clean/classes phase03-h3-study/design/NativeRouteWitness.java

真实exit0、stderr空，stdout见本目录。独立从每个源沿真实SurfaceDrainage receiver走到终点（仅设计oracle，候选不应复制此O(N×path)算法），每列显式净3 quanta，结果如下：

|样窗|实际route类型|终端精确holding|几何诊断|
|---|---|---|---|
|Gold81|49 DOWNHILL、32 OPEN_BOUNDARY|全部243 quanta=0.94921875 world³开放待决|49对角、0正交、最长8节点、32终点、36开放face|
|42盆625|528 DOWNHILL、96 OPEN_BOUNDARY、1 LOCAL_NO_DESCENT|开放1278 quanta=4.9921875world³；局部最低597=2.33203125world³；合计1875=7.32421875world³|275对角、253正交、最长14节点、97终点、100开放face|

每窗供应324/2500quanta、指定loss81/625quanta，全域终端恰好243/1875quanta，各世界分别守恒不能相加为自然供水。真实局部最低(-9297,-6114)，床130.6054207019047；观察anchor(-9296,-6116)，试验ceiling133.10839161263326，组件16格有条件capacity20.433717076475431895...world³、ring min133.11194739703788、openFacesAtOrBelow=0、不触sampleEdge。BasinStorage在136.01862699915364返回SECOND_SINK_OR_NESTED与空capacity。597quanta是当次假设图路由到该最低处的holding，不能因2.332<20.433就直接判为真实积水湖头；组件16格和这次收集上游199源列本身是不同概念。两窗没有自然plateau/ambiguity/known missing节点见证，既有受控geometry测试保持，不宣称已见这些真实路径。

上述是真实原核几何/有限假设量的逐源计数，不是H3新候选实际执行或真实自然汇流验收。

## 5. 验收、止损与游戏收益

- 正例：两seed所有原真实source/rev/bed和H0水UNKNOWN一致，候选Kahn逐节点量与独立逐源真receiver oracle一致（含合流、对角、最远路径、开放和局地最低），给定P/L=4/1全域精确守恒。单源、全0、明确不同供给及本格loss测试不隐式求雨量；全0不得虚构河道或head。
- 错例：缺记录/重复/extra/foreign world-revision/错grid、缺可选P或L、负数、loss>P、未知bed（原真实若未遇标UNVERIFIED，受控测试不得冒充真实）、非法终点receiver/循环/错plateau rank（原Result无法公造，防御/旧受控拓扑检查明确证据级别）、gross supply/loss溢出即使net0也不得返回预算；各terminal不得向未来未知目标传输或标实际outflow。不要新造伪真实geometry为过测试。旧SurfaceDrainage/BasinStorage受控回归保留且重跑相关实际门，未重跑全47或真实游戏标UNVERIFIED。
- 同source和输入不同顺序、EA/DA、两独立线程scope重复结果保持，不能共享可变运行水账；不把H3 reply再作为输入累计，也不能跨世界/切块无证合并。开放边缘当前固定最后节点只hold，若以后对接相邻区域必须同真实revision、显式供/扣、相同共享边所有权且无未知路径才能设计跨区域结算，本轮不做。
- 计算成本线性，≤现有有限MAX_COLUMNS、一次DAG，无新缓存/重复热力/物理迭代；性能只在Gold一轮有限诊断，明确不是游戏TPS。若失去总账、虚构水头、route冲突或新增复杂层、无法通过实际原图scope，停止HOLD，不扩大天气模拟/调随机参数。
- 可给Q5的**实际有价值可观察结果**：在真实H0地形预览/诊断中标记确定D8邻向、相同明确供给下积聚较大的潜在汇流节点、局部低洼持有和未知开放端。它为下一步选合法实际水源、河谷/渠道原型、盆地和边界调查提供真实地理依据；不改变现有世界水/方块、不把holding变成湿地或湖。只有实际校准的P/ET、实际初始水、跨界与存档/face authority经项目负责人批准，才可能转为真正可玩水文。当前完成只能称条件有限水源汇流切片PASS（若候选测试独审通过），生产/HOLD不变。

## 6. 科学依据

- O'Callaghan & Mark (1984), [The extraction of drainage networks from digital elevation data](https://doi.org/10.1016/S0734-189X(84)80011-0)，地形DEM上提取排水网络的研究基础。此处保留TW已有D8/土坡几何规则，不照搬论文的人工坑处理或推称真实方块流动。
- Healy et al. (2007), USGS [Water Budgets: Foundations for Effective Water-Resources and Environmental Management](https://www.usgs.gov/publications/water-budgets-foundations-effective-water-resources-and-environmental-management)，流域入/出/储量平衡以及单位可以按固定区间体积或流率表示。这里仅借鉴体积账本，不冒充已获得真实降雨/蒸散、物理尺度或观测校准。明确缺失真实气候权威优先保留显式试验源，不以已有纬降水指数填补实际物理输入。

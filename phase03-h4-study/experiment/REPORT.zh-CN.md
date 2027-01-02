# H4｜固定H3水源分配可行性与游戏接入边界：止损

**HOLD_DO_NOT_IMPLEMENT。此轮只有读源、实际测量和模型可行性反证；未新增供水规则、未改变H3、未写生产/存档/远端。**

## 实际检查

H3冻结实际706列TSV SHA f6d3eca6705ccad69ca936abe2fc1d505d3523c897f2182ced206bc7e0050392，GOLD 9×9及seed42真实盆形25×25，每列原MODEL_ASSUMED供4、局地损1 quanta，1 quantum=1/256 world-block³。仅调用原ZonalForcing.backgroundAtModelZ(seed,TectonicContext.modelCoordinate(z))与原latitudePrecipAt核对真实索引，不新增气候计算。Java21实际编译exit0，-ea正序/-da反序各706列/3532检查，输出逐位相同（先前一次JVM perfdata共享临时文件警告混入stdout，保留初始日志；使用-XX:-UsePerfData后实际相同，候选程序源未变）。
- 原ZonalForcing公开注释明确[0,1] dimensionless precipitationIndex、折叠游戏纬度、背景upwind，均非局地实际降雨量；TOA也不是地表净热/ET。
- 同H0修订的真实地形感知风验证：固定GoldMarineWindFunnelProbe已有321真实支持列及固定走廊方向试验，历史3069检查明确NO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED；其Plan/Scope私有于verification，不能当通用公开水源。42 H3盆未获同修订真实H0风收据。SeasonalWind/RossbyBackground公开接口消费有限角色代理，仅方向；没有真实风速、湿度、输送水量、周期或降雨损耗权威。StageCombo115是旧pre-H0宏观支持而不是该真实H0后的气候状态，不能拼接代替。
- 两H3微小格网各仅落一个既有terrain-aware风父格（512 model=256 world），Gold(81,−38)、42(−37,−24)。用一个父格方向强行产生p1地貌迎坡/背风雨无法证明尺度合理；无需为形式新增大气/地形坡度模型。

## 净收益反证

仅在已有各自gross预算和1/256世界³整数分辨率下，以真实纬向索引作相对权重、Fraction精确最大余数算术诊断；不提升预算、不改变单位、不跨seed/owner合并、不把数学试验变成H4产品源。按绝对z/x排序处理余数，反序重演核等价。

|实际窗|纬向指数范围|相对跨度|原假设gross quanta|连续目标配额范围|整数变动列|
|---|---|---:|---:|---|---:|
|Gold81|0.50148958..0.50504174|0.70583%|324|3.985912..4.014145|0/81|
|42盆625|0.76511384..0.77043442|0.69297%|2500|3.986050..4.013769|0/625|

所有706列分配仍精确4，原局地loss仍1。模型既有输入和原实际路图完全不变，所以同H3条件终端持有量不变，无必要额外运行同一个H3。无实际风水汽信息支撑引入第二权重。这个结论仅限当前真实小窗和当前假设预算/尺度，不否定未来已批准的宏观气候不同区域相对供给机制；绝不人为调高假设水量以制造演示效果。作者与设计独立实际结果一致，止损不写新候选核心。

## Q5：已验证父源可支持什么、目前还缺什么

电脑侧Q5只知固定父6618dd4fe242617b7a76853925d4ec779fb42d2c、独立NeoForge 1.21.1/21.1.268诊断获批准；**当前未取得其候选源码/真实FULL结果，不猜其代码或宣布验收**。以下来自固定地理父实际源和真实H1/H2/H3回执，为Q5的最小接入边界建议。

| 实际源 | 已提供 | 不能当作 |
|---|---|---|
| InitialSurfaceH0.java:116–145 | 真宏观prior、原床面、完整revision，所有water明确UNKNOWN | 实际海、湖或干地 |
| SurfaceContract.java:106–196 | BedCandidate/WaterCandidate分离、连续水头状态、一次整格量化、同完整world/revision/column核对 | 水量来源物理证明，仅public record本身不授予水权 |
| MarinePotential.java:1–17,226–228 | 固定模型海头、有限面连通潜势与OPEN_UNKNOWN | 已实际充水海洋、真实域外连接/无限供给授权 |
| SurfaceDrainage.java:141–190 | 原实际连续床面D8方向，平局/未知/开放显式终止 | 实际出流、物理方块斜边通道 |
| BasinStorage.java:observe / solveAssumed | 原有限几何条件容量、独立明确假设试验 | 观察到的盆一定有水/真实head或真实spill |
| H1固定5e7e7a52 / H2 | 两真实GOLD源人工混合tank持有与有限条件托管 | 真实地表水库/可重复雨量 |
| H3冻结f6d3eca6… | MODEL_ASSUMED 1/256世界³源和既有D8终端精确收支 | 真实降雨、实流率、湖/域外流，或把边累计量当库存 |

**最小阻断与下一步，不另造水所有者：**
1. 先复用原唯一BedCandidate、完整CandidateRevision+绝对Column，真实Q5只做明确批准的床面接入时，水UNKNOWN应继续为缺失numeric head/depth/block count；不得自动将海基准63、水位或H3累计量填入实际方块，不将UNKNOWN当DRY。若Q5要保留旧vanilla水逻辑作为用户认可的过渡兼容策略，必须独立标清其权威和行为，不能宣称新地理水源正确，且不能无授权改已有区块/存档。当前候选缺失，具体实际行为待查。
2. 在原单一地球因果链上厘清真实/明确获批模型供给、损耗、初库存、单位/时间、有限/开放外部边界和一致owner；已有H3条件量及H2人工量禁止冒充此真实来源。需要明确外部湿区/海连接/流域未知边界如何授权，只有真实可用输入才能通过现有守恒+有限域/跨面结算，再由唯一水权威产生同床面revision的WET/DRY或仍UNKNOWN。不要新增平行河/湖水头系统。
3. 水权威未来提交的真实/获批候选必须保留不可伪造的来源/同scope身份，而非接受任意public WaterCandidate record。复用SurfaceContract一次量化：WET才有head>bed；DRY明确0；UNKNOWN block count/depth缺失；亚方块连续水深可能量化零时按原规则报告，不造一格水。实际D8斜边到方块世界需独立面连通/边界验证，不能逐格硬填创建泄漏。后续Q5/游戏任务才可以验证真实FULL/NBT、固定种子地质量化差分、旧水保留/未知和跨owner拒绝、生成顺序/缓存/跨区块/存档，不能凭H3通过跳过这些。

存在直观真实旧对照：固定GOLD LOW(21888,−9600)实际H0 bed≈−32.146<63且公开H1仍OPEN_GEOMETRY、水源UNKNOWN；原H0生成无条件返回UNKNOWN。海拔低并不等同水权威。以上是接口阻断与研发顺序，不要求当前为形式建立复杂JSON、第二水库、热力或季节模拟。

## 证据与冻结

新Java诊断源码 c486e23b533ea3ecb64ad5dbadf411dd92bec287882a517b6cef15dc91a2845f，实际706索引TSV 986dff83c66a0d70a62b14060822dda551ff663f5b7ee8d208427bb7dd12ec59，两模式stdout 4718f0b00af49123374e3cf33ebdfe5f06529cba1edda533e43da4a5ccd74e19。精确算术诊断 assess.py 3273b33d4f3b30307bc4332698849cf5254aaeed893622c3a6b125ca91da43c5；feasibility.json 393222df163d3f70079f0459f4b40aeb70c8c6cd7a07a0e29b1707f6972ecacc、allocation-diagnostic.tsv 9ede3ecf40b2daa2bdbe2eae41860f98f22d4c236fec83b17284095004f155d7，所有exit0。旧105核心源/43fixture/456class及OB1–4锁实际核对0，原H3 470运行类锁0，原H3两源码SHA不变。没有H4算法、运行规则、改动或新生产候选。Q5源码/FULL和自然水仍UNVERIFIED，不重新给整项目评分。

建议：立即停止当前无收益H4分配试错，优先支持Q5实际接入和下一项可真实验收的水权威/地貌工程接口；获得真实供给源后再立项。作者停写，等待独立核验。

# H7 | 原 D8 对角接收者的两步四邻几何候选资格

固定地理核心 6618dd4fe242617b7a76853925d4ec779fb42d2c，H6 已实际验收的有限拼域归档 456d001b4f632aecee892ae91e88e4e0596ebb84，I2 的现有离散契约。独立只读隔离研究，不接游戏、不修改 PC Q8a、不解新的 D4 全局流域、不更改任何 D8 路由/高程/物料/水量，实际水仍 UNKNOWN。目标：识别将 D8 的对角关系直接交给 Minecraft 四个水平面接入时，会遗漏的局部几何风险。不是识别真实河流水可达性。

## 1 源码、已有能力与优先路线

- 原 SurfaceDrainage.java Work.edge 允许 D8 对角，在目标床和两个正交中间格均已知有solid时即可，**不会检查中间格是否不高于源或不低于目标**。Work.routes 仍按直接坡度选择既有receiver（DOWNHILL 严格下降；PLATEAU_RANK 精确同高+rank递减；外圈OPEN不产生receiver）。不要重算它。本项只问某个原对角接收关系能否拆成两条连续/整数非上升cardinal候选腿。
- BasinStorage.observe 已用严格D4低于固定试验ceiling组件、高环、D8和等高合并等，以判断特定条件几何容量；H5实际证据也有阈值flood差异。但固定天花板的组件/minimax并非逐条自然下降的局部路径问题，不能替代本项。
- MarinePotential 的共享cardinal面连接建立在明示的条件水头、根域及规则上，本轮没有实际水头，不应套用它；不能因为两个相邻柱存在可用边界就声称当前有水连接。
- SurfaceContract.discretize(expected,column,bed,water) 是原I2唯一有权将连续 top 边界向上取整的入口，检查 revision/column/datum 后得到 WholeBlocks：firstAirAboveSolidY 是第一个不属于候选固体的索引，并非实际空气；highestSolidBlockY可空；min处为无solid，maxExclusive处无合法可用自由索引；actualWater UNKNOWN 时没有实际水深/水块数。不得复制取整公式到新权威或向下舍入。不能自行将公开构造的 BedCandidate 或 WaterCandidate 当真实 H0，须来自真实 H6 子scope sample。
- H6TileJoin.Scope.bind/issue/join 原研究能力足以从同Mapping独立真实四块采样、保证完整拼域与原D8。H6.Tile.sampleAt 可读取 genuine child Sample，原 joined Node.bed 仍是相同引用；既有两布局和直接全域逐位等价证据足够。本轮不得导入外部 caller supplied detached Result 或伪造同revision对象，使用同一受控owner发行的输入，复用它的一次join结果；本轮无需再实现owner/采样/拼接系统。

选A：同一真实H6 owner的只读有限diagnostic，枚举其原来有receiver的并且 x/z都变1 的真实对角，常数两次中间格比较；每格一次原discretize，O(n)，无需新求解器、存储状态或全局缓存。原H6冻结输出独立复算提供审计oracle，作者仅对真实运行的原H0及原discretize核对，不重复大域/旧全套。若已验 H6 TSV 足以做独立检查，不额外创建生产类或公共接口；研究实现只需可运行诊断。B（拒绝）：遇到原D8不合格即切换到某一cardinal接收者，或全域重做D4/填洼，或依据量化齐平便实际铺水；这些改变河网、源权威和接入，未获本项授权；只有实机需求/数据owner后另立工程任务。

## 2 几何分类（冻结）

对向量 S=(x,z)，T=(x+dx,z+dz)，dx,dz 均为±1；候选中间 Mx=(Tx,Sz)、Mz=(Sx,Tz)。保证四个点属于该有限域、真实同CandidateRevision和WorldKey、原Node.bed对象身份与H6 Tile.sampleAt相同。两步分别是水平正长度共享cardinal面、不是一条对角面；两个选项均记录，不选择/发布新receiver。

每一方案对连续 C（H0 solidTopY）和离散 N（原 SurfaceContract.discretize 的 firstAirAboveSolidY）独立分类：

|状态|已知且合法边界的精确条件|
|---|---|
|STRICT_BOTH|S>M>T|
|NONINCREASING_WITH_FLAT|S≥M≥T，至少一腿相等|
|INTERMEDIATE_ABOVE_SOURCE|M>S，第一腿上升，不符合所问局部几何|
|INTERMEDIATE_BELOW_RECEIVER|M<T，第二腿上升，不符合所问局部几何|
|UNKNOWN_MISSING_BED|缺真实床值或缺中间证据、不是零高度/干地|
|UNKNOWN_NO_SOLID|top=min，无候选实体solid；不充当可通行地面|
|UNKNOWN_NO_FREE_INDEX（离散专用）|存在 firstfree=maxBlockYExclusive sentinel，已知固体边界但没有合法可用自由索引；不判整数几何可通行|

连续source≥target是原DOWNHILL/PLATEAU_RANK边语义，预检原receiver identity、route、坐标、精确高程/rank，不接一个违反原语义的伪输入。连续top=max允许有几何边界，但若firstfree达到exclusive上界，整数资格未知。即使两个顶边界相等，不能声明物理连通；int比较是对已有候选固体顶边界的局部筛查，**不像实际方块或流体网格**。不要求控制最大落差或物理空气净空，因为没有完整方块占据证据、自由水头、压力、真实流速、材料、表层凹凸。下坡落差过大也不自动宣称实际水能到达。

同一合法source≥target，连续单调经 ceil 必仍整数非上升（相等可由量化形成）；反向不成立，必须保留两者独立。若原连续路径上升而量化后非上升，标为 INTEGER_MASKS_CONTINUOUS_ASCENT，不把它升级成通过。连续两腿严格而整数有平步也保留，不能自动视为地理错误。两腿平步判据只描述非上升，非flow；至少一腿严格也不代表原D8流量或最终真实开槽。对原始PLATEAU_RANK 对角，仍记录精确同高候选，两个cardinal rank无须人为求新权威或直接承继；本轮实测若无 plateau 明确标未覆盖。两候选可有0/1/2个弱资格、0/1/2个严格资格，分别给连续和离散，不确定时保留该方案status。

## 3 真实范围、证据和验收门

只取 H6 已验窗口（不搜索新种子/坐标）：Gold 6542668978087074185 x0=20848,z0=-9616，42 x0=-9312,z0=-6128，每个32×32 p1，共2048唯一列，原reference、S1a-test-overworld-v1 min=-64/maxExclusive=320/seaReference=63、epoch0、Mapping(160,64,304)。只调用原四tile发行和一次join/seed，原H6另两布局等价不必重跑；直接用冻结原H6输出核真实逐行 source/receiver 等身份。若实际输出与冻结H6不一致，先止损查根因，不编造证据。

校验真实全部2048列 H0 bits/identity、原候选水仍 UNKNOWN/empty、原 route/receiver 未改；每个真实diagonal receiver精确列举两中间、四点raw H0 hex与原 firstFree 整数/缺失、两腿结果、是否跨原tile缝（只是几何标识）以及状态。所有 cardinal 原receiver无需再求路、无receiver不制造接收者。统计对角总数、每路分类、每edge候选数与至少一个/无严格或非上升路径的原始数，不能把两个候选独立当两条真实河。冻结数据独审采用 Decimal/Fraction 或原值明确数学比较而不借作者诊断，确认原始每行含义。不需性能一轮或全世界回归。

单因素纯比较反例（与真实 H0 分开，不能用测试值变成真实地形）：S>M>T、M=S、M=T、S=M=T、M>S、M<T、整数ceil隐藏正/负上升、一腿因ceil消失、H0最小ULP/整点、缺 datum、min为空列、maxExclusive sentinel、原rank同高、非对角/跨两格或错坐标/revision/owner/样本拒绝。实际不可表示路径若冻结真实窗没有见证只能标控制测试/UNVERIFIED，不为了凑类别捏造真实样点。保持决定性，不引入epsilon。若真实完全没有双continuous/双integer阻碍也报告0，不为达阳性扩大样本。

## 4 预登记实证（设计方读取已冻结 H6，未重复运行地理）

已读 phase03-h6-join-study/experiment/final/ea-forward.tsv，SHA256 1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4。4096行（两seed各1024×两布局），只取 FOUR_CHUNKS 每seed各1024，读取 joinedReceiver 与 H0Hex，使用 Python binary64 还原精确原值比较，整数独立数学 ceil 只作为I2定义oracle，不是新生产离散。作者将实际调用原 Java API；独审另用 Fraction 精确实现。

|实际冻结seed|原D8 diagonal|continuous 两腿strict / 含平 / 中间过高 / 过低（两条方案总计）|integer 两腿strict / 含平 / 中间过高 / 过低|至少一个integer严格|
|---|---:|---|---|---:|
|Gold|900|1800/0/0/0|813/987/0/0|409|
|42|454|882/0/26/0|293/609/6/0|158|
|总计|1354|2682/0/26/0|1106/1596/6/0|567|

- 787/1354的真实对角，两个候选均无整数两腿严格（包括非上升含平），不是787条实际水路失败。
- Gold每条皆有两个连续严格候选；42有430条双连续严格、22条单连续严格、2条无连续非上升候选（两方案皆HIGH）。整数弱资格方面两seed所有对角至少有一个候选；真实冻结窗中没有双整数阻碍/LOW/PLATEAU_RANK对角/缺证，不得宣称这些实地情形已覆盖。
- 真反例：42 S=(-9290,-6113) 原接 T=(-9291,-6114)，连续 S=145.16276034442447, Mx=145.66628947680707, Mz=145.55640238295803, T=143.7386407852006。两条中间均高于源，原D8直接下降却没有任一单调两步cardinal；离散各为146,146,146,144，两路都变成含平非上升。这个数值证明**仅整数平步检查不足以保证地理逻辑**，但不能宣称该处实际水无法通过（未知水头可以高过中间障碍，也可能其他较长路径）。
- Gold S=(20849,-9615) 原接 T=(20850,-9616)，S139.6847077161607，Mx139.05899147496234，Mz138.93189981926946，T138.2480284231834。两路径连续严格，离散140,140,139,139，两路均含平；说明量化不保留严格性也不能自动损害整体接入。
- 这些是真实已验旧地理数据的独立筛查，不替代新作者 Java API 或独审的执行。不得将采样内地理统计外推到全球河网/所有Minecraft种子。

停止条件：两seed逐位来源一致、冻结原接收者完全保留、两个正交中间的连续/离散资格实测和独审核对完成即可冻结。不进行全局重路由、不生成实际雨水/方块、不试图通过改变地形消除反例。未来PC实际方块四面水路径须另获真实水源、实际方块与高度、外部连通以及阶段/合法数据owner；H7研究结果不能自己推进正式发布。

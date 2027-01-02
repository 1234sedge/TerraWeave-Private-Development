# S1-H4 最小气候供给分配可行性核验 — HOLD，不新增算法

固定上游：H3 archive 80e196cabffcd4d3798c15fdbe3d91f542e4344f；A′地理父 6618dd4fe242617b7a76853925d4ec779fb42d2c，冻结源码 pilot-root/payload，旧 Java21 clean classes。H3源 H3AssumedRunoff.java SHA256 a77630c297220e7c49263b5af60abac51b9bfac8a6b50a90c131ada825f22338。本轮不改父源、生产/主线/存档、Q5，不写远程。决定 HOLD_DO_NOT_IMPLEMENT；没有新供水模型、风适配器、生产权威、玩法水面。H3研究PASS仍有效：有限明确供给的真实床面条件汇流。

## 两条路线与止损门

A. 复用纬向无量纲 index，给同一显式总预算做相对分配，再进 H3 Supply。优势极轻、可复现。风险：既有局域窗内几乎没有可辨体积分配差异；归一化分母取决于场景域，不能按各区块独立归一。不能把 index 变成 mm/day 或水量。本次仅诊断对照，不新增算法。

B. 加入已有真实地形支撑+风向的条件性迎风差异。合适条件下方向与地形可描述强迫上升的几何潜势，但不能反推降水。应在原风父格以及气候支撑尺度进行，不能 p1 局坡乘风向就当空气抬升/雨。缺可信同修订普适 wind owner、湿度、风速、入口总水和适用尺度/滞后及边界等；任意迎风系数只会多出配方，无可证明的真实游戏水价值。不引入新季节或微物理模型。

门：可信输入源身份与尺度、显式预算严格闭合、未知不偷偷归一、与分配域/执行顺序语义一致；两seed固定必要分析域具非零可解释且有用途的空间差异；不复制 H3 数据权威或路由；有可观察游戏接入收益。任一缺失即保持HOLD，优先Q5，不扩窗、提高体积精度或调整权重凑过。目标是可玩、可维护而非继续条件数学示范。

## 源码影响地图与根因

- core/tw/core/ZonalForcing.java 37–39、41–68：latitudePrecipAt 明确 [0,1] 无量纲，不含地形；backgroundAtModelZ 为折叠游戏纬度及 model z。既有 TOA W/m² 非地表净通量；index 同时供火山，不因本研究改全球原函数。
- research/tw/climate/SeasonalWind.java 12、21–65：Role LAND/ROSSBY source receipts 返回六个单位方向分量，无风速输出；内部低阈值甚至有固定方向 fallback，不等于真实空气通量。父格512 model =256 world；season ±1。
- research/tw/geo/ClimateTerrainSupport.java cell256、cell1024、landFrac512、smooth1024、smoothedHeight：旧 MacroGrid4 几何支撑，分别128、512、256 world等量级，smoothedHeight 几何邻样平均非真实抬升/湿度/凝结。
- research/tw/geo/StageCombo115.java Owner.wind：旧真实 pre-H0 PlanetaryScope -> RossbyBackground -> SeasonalWind；每次9 role receipts（4 land/5 Rossby），只发布方向。研究类还依赖 verification 的 BudgetExperiment114；禁止成为生产依赖。
- verification/tw/geo/GoldMarineWindFunnelProbe.java 108、269–320：私有固定 Gold H0 bridge，真实同修订 H0 支撑；replayOwned package-private，要求完整固定计划列，不能提升为新通用生产 wind owner。H0ClimateSupportProbe 固定第三种子；seed42 H3盆未有已证同H0风owner。下述两seed旧pre-H0重跑只诊断。
- research/tw/geo/AirReferenceScope.java sample：真实 InitialSurfaceH0 及完整 revision/coord；actualWater=UNKNOWN/head空。没有自然雨/湖的决定。H3 Scope.bind、route 只接收明确整数1/256 world-block³、抽象时段、逐格 supplied/loss；严格守恒，OPEN pending不是实际外部流出。OB1–4/H2人工热力库存不可替换为自然水。Q5工作独立。

## 实际两seed最小反证

原固定H3窗、真实 AirReferenceScope.sample 和旧类，无映射/尺度/source 改动。P=4 quanta/column 与原 H3 L=1/column；为评估辨识度，纯纬带相对权重 w_i=原index，配额 q_i=P*w_i/sum(w)，floor及最大余数补齐（此处 double 数值诊断，非冻结生产分配器）。实际原预算与完整窗。

|真实种子与窗，pitch=1|Gold6542668978087074185 (20860,-9604,9×9)|42 (-9308,-6128,25×25)|
|---|---:|---:|
|真实H0列|81|625|
|原index min…max|.5014895841018848… .505041736090164|.7651138444254332… .7704344216794006|
|窗内相对跨度(max−min)/mean|0.705826%|0.692972%|
|gross budget|324|2500|
|归一配额min…max|3.9859123…4.0141453|3.9860497…4.0137686|
|单格整数分配变化|0/81|0/625|
|H0高度min…max|134.3944…144.2991|130.6054…145.6663|
|256-world风父格|(81,-38),仅1|(-37,-24),仅1|
|128-world原local格|4（跨格交界）|1|
|实际旧pre-H0 wind raw1024 support/planet|183/116|156/28|

原H3 supplied/loss 接口两种子全部输入相同；故现有确定性 H3 ledger 与终点均无新增作用，非H4新kernel/game实测。原Gold net243 open pending；42 net1875（1278 open，597 local minimum pending），这是既有H3验收，不是实际自然水。

旧pre-H0 wind runtime真实两季：Gold夏季surface upwind(0.8083420,0.5887131)、冬(0.7707252,0.6371676)，42夏(0.6383618,-0.7697365)、冬(0.6352454,-0.7723103)，各一实际父格，单位方向。旧Gold同H0已有实际固定(81,-38)夏季hex 0x1.9ddf02191ee54p-1,0x1.2d6bce7c2fb39p-1，与pre-H0并不逐位相同，不能混用两套权威。完整Gold原corridor321列、3069检查，日志明确 NO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED；42同H0新风源UNVERIFIED。两窗p1高差9.90/15.06格不能证明空气增湿、凝结或分配率。旧pre-H0两季单父格诊断约1.22秒/.255秒，非游戏性能基准；不为缺收益配方引入逐列昂贵实时风计算。

## 一手科学边界

Smith & Barstad (2004), A Linear Theory of Orographic Precipitation, Journal of the Atmospheric Sciences 61,1377–1391. https://journals.ametsoc.org/view/journals/atsc/61/12/1520-0469_2004_061_1377_altoop_2.0.co_2.xml 。原始论文显示近饱和、风速与湿层是地形强迫上升模型适用的重要条件；凝结物平流/转化及落下延迟、山体尺度会改变降水空间分布，简化迎坡模型可能违反水汽收支。支持不把纯方向+细尺度坡度直接当降水，不要求游戏实现其完整物理模型。未将地球数值参数/尺度当 TW 已校准数据。

## 后续真正可玩入口

优先完成Q5真正Minecraft固体高程/区块接入；随后由主工程批准最小水源契约：全 WorldKey/CandidateRevision、完整明确供给域和坐标尺度、命名设计场景时段/总供给/局损、边界权威与经批准分配方案，H3只接收一次，不产生第二套路由。游戏若选静态模型供水，明确设计量（world³/抽象时段等，不冒充真实降雨），固定分配域，不能按随机区块独立归一导致接缝，跨界库存去向可追踪，无源 UNKNOWN。水源语义须与下游真实河湖出块、冲刷、生存和性能目标对应。

未来获批实现分配，至少要求：精确总供给/损失守恒；0预算→0；输入顺序无关；等权tie规范；缺真实必要角色/未知供给不偷偷重新归一；错误WorldKey/revision/坐标/时间/单位/负数/溢出安全拒绝；明确域而非随机生成区块作分母；不同尺度/风向诊断与地质因果一致；两seed真实空间分配改善及实际下游可验证量；旧H3和生产回归原样。当前不制造测试来伪装未实施机制，未来测试均未执行。

## 实测记录及复现

只新增本 design 小型探针及记录。使用原Java21：

    jdk=TW009/toolchain/jdk21/bin
    d=$(mktemp -d /tmp/tw-h4.XXXXXX)
    "$jdk/javac" --release 21 -cp pilot-root/clean/classes -d "$d" phase03-h4-study/design/SupplyResolutionWitness.java
    "$jdk/java" -cp "$d:pilot-root/clean/classes" tw.geo.SupplyResolutionWitness

compile.exit=0、native.exit=0；compile stdout/stderr、native stderr 均空。native.stdout SHA256 6b8c054f4d6d9e06b51914162ea85ed698b7ea01d6200a56ad9e4141d28f722a；探针源SHA256 2224ca21692cf3b03ad06f14d4831e9c43f5520264489ee72a8a2cb43bd2b3b8；Gold旧H0 wind日志SHA256 fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08。运行时耗字段非确定性，不要求日志哈希跨环境原样。本次不写原源、不生成候选、不重跑游戏。

工具链与旧源真实可执行诊断PASS；局域纬带供给分配可见差异FAIL；同修订普适风水源、自然雨、真实生成水、跨区持久水权威及玩法收益UNVERIFIED；退出HOLD_DO_NOT_IMPLEMENT。独审复核后停写，优先真实Q5及水源契约，不连续增加人工条件模型。

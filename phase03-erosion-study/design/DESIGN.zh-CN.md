# S1-E1｜真实 H0 坡面与既有有限物料账最小接入

**研究候选、非生产发布。** 固定父 A′ 6618dd4fe242617b7a76853925d4ec779fb42d2c、H3归档80e196cabffcd4d3798c15fdbe3d91f542e4344f，H4止损不新增气候配方。目的不是替换原侵蚀算法，而是检验既有保守型坡面材料机制能否以真实 H0 几何作为输入，减少继续纯人工高程试验，明确后续真实 Q5 地貌可用入口。无真实材料水/陆判定，不声称自然侵蚀图或实际Minecraft。

## 1 源码权威与问题

- SurfaceContract.java 的 VerticalProfile 仅测试基准，连续顶面 min≤y≤maxExclusive（max为合法上边界；置块索引不包含max）；BedCandidate 是绝对自然固体顶面，空optional为未知，等于min为空固体柱。海平面参考63不是陆地/水判定，不能以y>63决定实际LAND。InitialSurfaceH0 + AirReferenceScope.sample 真实同修订几何，water=UNKNOWN/head空。
- core/tw/geo/SedimentBase.java 注释与实际 fromBaseAndSag：旧sediment是 shape proxy，不是材料库存，landSag/marineSed/sed等是高程形状量。不能据以填土地活动层或泥沙厚度。
- core/tw/land/LandResidual.java: Snapshot/Cell/Face/TopologyInput/step，固定底面体积+移动体积是唯一精确authority，worldZ是旧命名的竖直显示投影；Cell opening以原continuous H0 solidTopY与显式厚度一次建立，固定底面只是此实验的几何假设，非真实岩性。面积 world-block²，库存 world-block³；alpha无量纲非时间。FaceTopology.audit 审核绝对共享面/所有外界/重复缺失，LandResidual实际处理每真实面一次，受供体stock和CFL≤.5约束，输出正负收支及跨owner报告；不能从显示高度二次开库。
- LandResidual.step 原 `MODEL_ASSUMED` 与 unsettled stock 必为PROVISIONAL_NO_PUBLISH（优先于开放域状态），返回有研究诊断的 next/outputs/transfers/BoundaryReceipt，不得用作发布权威；未知stock无数值体积； OPEN/UNKNOWN/missing域影响闭合判定，原内部诊断仍可守恒，并不结算外出量。
- EpochSettlement.prepare 唯一原区域屏障：核对全部精确旧authority、所有权、双侧共享面和边界，再仅调用一次 LandResidual.step；仅 VALIDATED_CLOSED 返回可发布，MODEL_ASSUMED或不完整必须 next=null、regions/transfers/证据空，不能绕过。CheckpointStore不应建立本轮人工库存的持久权威。不改原方法。
- 现有 verification/tw/land/Slice03Gate、LandCouplingRisk 等原验证主要为人工合成高程，真实H0→land输入桥未发现。LandCouplingRisk 的实际旧 donorHalo 已证裁掉邻接供体的另一去向改变分配，不能将裁窗/区块独立试验作为真实全球算法。

## 2 路线比较与冻结

A（选）新隔离薄输入桥：真实 H0 几何 → 显式一次假定 LAND、库存、face mobility/有限实验边界 → 原 LandResidual 单步 → 非发布诊断与 EpochSettlement 实际拒发布。没有新侵蚀求解器、无D8用作材料共享面、无多步迭代。价值：测试真实几何接入原精确物料账、跨owner收支、边界风险、形态敏感性。保留未知和同源约束；成本有限，可完全回滚。

B（拒）新 FastScape/物理水蚀或真实风化模型；缺真实水通量、材料/岩性权威、陆水和边界库存、时间与尺度，重叠已有原算法且可能产生伪水蚀和重复权威。若以后批准该类设计，需先取得真实水和沉积输入及可观察游戏验收；H3条件供给与OB1–4人工库存均不能冒充真实自然水。亦拒绝未经批准用全局平滑/改stock为KNOWN获取绿色发布。

冻结 API 意图（作者实现细节取最小）：Scope.bind(AirReferenceScope,完整CandidateRevision,Grid p1)，实际 H0 sample 逐格来源必须同owner/coord/revision且权威水仍UNKNOWN；场景 id、revision/grid、明确假设厚度 optional、mobility/alpha/ref、外界策略。完全没有bed/空固体则无数值试算；未知厚度/域以 UNKNOWN_DOMAIN/UNKNOWN_STOCK/NaN 保留，不能取有限0。原H0和所有parent源只读，绝不允许调用方注入伪造Cell、原Result或旧next当本次权威。

正例：复用H3固定真实位置，Gold (20860,-9604)9×9 与42 (-9308,-6128)25×25，p1。每CellKey[x,x+1)×[z,z+1)，原实际绝对连续高度，不改变采样点。显式假定全部LAND，假定活动层H=1 world-block（零厚度及未知负/对照），面积1，底面H0−H，绝对owner=floorDiv(x,16),floorDiv(z,16)。内共享面四邻唯一接触，mobility=1为研究系数，verified只表示几何界面完整而非真实材料验证。alpha=.125，referenceLength=1，四个同面积邻接对每面的线性请求系数.125，总CFL最大.5；原核对确切控制及限制供体。全部外界 SEALED_NO_FLUX 仅**人为封闭实验域**，并重跑全OPEN/全UNKNOWN；不认为自然闭合。真实 profile边界内才准入，完整身份必须进入 source stage/version或不可绕过的scope保护。

单次纯反事实，无保存、提交或累积；重复调用同输入是独立相同备选，不得叠加。实际跨owner共享面只能原 LandResidual 一次借贷；BoundaryReceipt为已有Transfer报告，不能二次应用。真实原EpochSettlement.prepare 双侧完整packet必须拒发布，保持原门禁。用户未来若授权真实持久演进，仍须正式材料库存与区域所有权，不能从本研究next直接续生产。

## 3 真实旧核见证与预登记量

运行 NativeLandWitness.java，直接调冻结 AirReferenceScope与LandResidual.step，未实现候选桥/新算法。两seed706列、真实H0水始终未知；所有材料数量为明确假设。下表为原核基准，作者应独立实现薄桥而不是调整参数凑形态；独审在原范围复核。

|量|Gold 81列|seed42 625列|
|---|---:|---:|
|四邻面/外界总长度|144/36|1200/100|
|正例状态|PROVISIONAL_NO_PUBLISH|PROVISIONAL_NO_PUBLISH|
|原核实际非零transfer/跨owner receipt|144/18|1200/50|
|初末精确移动库存/净残差 world³|81/81/0|625/625/0|
|总移动量（仅面运动报告） world³|10.7568394576|123.675746439|
|maxCFL|.5|.5|
|连续投影变化列/数学floor变化列|65/3|625/88|
|max绝对高程差 world-block|.253837873261|.956664299479|
|距边至少2格内域列/maxΔ|25/.0329618585386|441/.956664299479|
|轴向坡角P95|43.169978701→41.889018246°|68.995509645→65.957267195°|
|轴向>40°边|20→14|375→337|
|轴向坡角反而增大边|60|269|
|原核variance|397.431268162→383.557661792|6321.13568449→5942.00126003|

OPEN/UNKNOWN对照两seed均PROVISIONAL_NO_PUBLISH，next.declaredClosed=false；分别记录open或unknown长度36、100。这是内部材料条件试算，非外界真实通量。Gold结果多数最大变化来自边界，42局域虽有大量变化但很多坡反增；不能把P95下降当总体自然美观/通行改善。floor不是已有实际Minecraft放置方块判定，只用于观察量级。首次试算证明接入口能给现有机制真实高度；**未证明长期自然地形、物理侵蚀、视觉优良或存档可玩**。不扩窗调参凑评分；任何候选视觉报告固定共同色板/尺度、展示全部两窗和边界风险，场景不得挑最好截图。

## 4 最小验收与止损

A 实际两窗：原H0 bit保持，输入datum/geometry与精确界面数吻合；供体不透支、床底精确不变、完整闭界场景的模型总库存守恒且净0、每实际transfer只发生一遍，区域receipt正负配对核对。连续/数学floor前后差、边界与内域、坡度变坏一并报告。复算/反序/新owner不应改物理变化；跨owner只是所有权，非另建运算。旧算法保持冻结。

B 真实输入负例：错误WorldKey/revision/场景/grid/缺actual样本或空固体、未知厚度、H=0、负/超层/非有限数、超过原CFL预算、缺失或重复/不匹配的材料面与region claimant；原 OPEN/UNKNOWN 外界不能发布（注意provisional状态优先，不能只检查状态字符串）；原epoch拒绝发布，即使所有packet完整。相同输入不同顺序与缓存冷热; 原严格测试证据保留。不绕开作者/独审。真实未知bed及异常若无法在固定原样点触发，应区分受控反例/UNVERIFIED，不随便扫描。

C 游戏价值和下一步：本轮足以验证“真实H0 → 既有单步材料模型”的接缝，若候选不能忠实复制原核/保证材料不被伪认为真，即HOLD，不重造模型。若通过仍只能研究。真实游戏接入要求Q5正式几何/区块、批准真实材料活动层与陆水权威、跨区边界策略及生成顺序、单一最终高度/地表材料 owner；然后才考虑自然坡面与水文协同。大窗口/多步/水蚀/风化、持久材料演进、正式生成规则与存档需独立授权。无继续人工库存研究的必要，不拖延Q5。

## 5 一手依据

W. E. H. Culling (1960), Analytical Theory of Erosion, J. Geology 68, DOI https://doi.org/10.1086/626663 。将坡面物料迁移近似为扩散形式的历史原始数学路线。Roering, Kirchner & Dietrich (1999), Evidence for nonlinear, diffusive sediment transport on hillslopes and implications for landscape morphology, Water Resources Research 35, https://doi.org/10.1029/1998WR900090 。原始研究支持低梯度近线性近似，高坡靠近临界梯度时非线性强，不能把原线性模型当完整陡坡自然定律；本轮实际42坡P95很大，尤其须明确只作数学验证。两论文不是TW参数校准，不拿其真实物理时间、系数和梯度硬套Minecraft。守恒、供体约束及CFL来自原已有有限体积实现，不复制第二套。

## 6 复现与证据

Java21工具既有，无新依赖；编译/运行均exit0，stderr空。仅本 design 写真实原核probe与日志：

    jdk=TW009/toolchain/jdk21/bin
    d=$(mktemp -d /tmp/tw-e1.XXXXXX)
    "$jdk/javac" --release 21 -cp pilot-root/clean/classes -d "$d" phase03-erosion-study/design/NativeLandWitness.java
    "$jdk/java" -cp "$d:pilot-root/clean/classes" NativeLandWitness

原LandResidual SHA256 c23f2f9d41f0a1d9a5c60c853b0dec400a15adc92997254a5b85b0ce8bf7f0f5；EpochSettlement 06cdca28163b8ced4abb608f011c01d1129fbce679ad10ecbd1a52d2f839f5af；FaceTopology 68f7aeb61835008a1963e4087f2193203b176430d63d47e607d3eacb21de2935。NativeLandWitness.java 9541c87e4cfe325bfc8890788695e95a58312fc9e1248a2936aa2d212fe405af，native.stdout SHA256 15d60503078a0f98d532743e9d445a393b18f4bbb165052ef18bcfccb92652aa。原核真实诊断PASS；候选桥/独立审查未由此见证替代，待作者与复测；实际自然物料/Minecraft性能/视觉/发布仍UNVERIFIED/HOLD。本设计停写，无生产旧源、主线、协议、远程改动。

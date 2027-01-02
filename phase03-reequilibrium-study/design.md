# OB4｜既有凝结水移除后的暖相再平衡（设计冻结／HOLD）

范围：研究性隔离候选，不改冻结母本、生产地理、Minecraft 或远端；无自然降雨、时间推进、风场、垂直运动、真实地表水文。授权只覆盖 OB3-R1 合法有限移除后的热力状态再平衡。不得另设水源或人工补偿项。

## 1. 实际数据来源与根因（G2–G3）

源文件：
- pilot-root/payload/src 中 LocalThermalPilot（原 profile 1m、16步、86400秒的条件试点）、WarmSaturationCapacity、ZonalForcing （唯一暖液态饱和压公式）。
- phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationExperiment.java：OB2 原 Anchor、State、Ledger、Scope 私有输入、热容和焓、equilibrium()、cool()。原 solve() 将外部冷却冲量作用于初始全汽相状态，保持干气/总水和实际质量支持的压力；原单调夹逼最多64次。
- phase03-deposition-study/experiment/src/tw/experiment/CondensateDepositionExperiment.java：OB3-R1 只转移悬浮液，空气温度/水汽冻结，支持质量下降导致 ps、pm 下降；接收槽是 canonical pilot 人工有限 skin tank，不是 H0 实际地表水。Status 为 CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT；AirPhase=NEEDS_REEQUILIBRATION 专指正移除后仍有液态且实际水汽量明确低于新容量。零转移/全转移则分别可能已 SATURATED_LIQUID/UNSATURATED。
- 现有实际来源保护：固定 canonical column/world/revision/profile、16步模型解；canonical H0 水仍 UNKNOWN；合法 OB1/OB2/OB3 私有 scope 签发 receipt。不可将失败状态、任意构造 State、其他 scope、22m敏感性或32/64步细化替代权威试点。

**根因已验证**：固定温度下减小支持压力会提高已有饱和容量，OB3 有意留下欠饱和水汽 + 液滴的非平衡状态。该状态不能直接宣称凝结已平衡，或在进入后续水量过程时把剩余液态当作无需调整的来源。此处是试点边界遗漏，不是 OB3 旧算法错误。OB3-R1 修复小移除信号被总账背景吞没的问题；OB4 必须继承此经验，即使 OB3 输入合法也不保证其再平衡信号能以 double 可靠表示。

## 2. 两条路线与选择（G4）

A（采用）：冻结 OB2 原始文件；隔离候选 overlay 仅对 WarmCondensationExperiment 做最小提取，把既有 Trial 和单一 equilibrium / solveEquilibrium 内核变为包级可见，接收原 profile、显式 D/W/ps/oldT/target 和实际已平衡 upper trial。原 OB2 准备、授权、冷却冲量、旧端点检查和 ledger 继续由原类拥有，调用内核时保留原算术顺序、分支、误差规则和迭代次数。新 OB4 只增加权威 OB3 receipt 绑定与自身相平衡入口、数值审计，不添加第二套相变算法或公开通用任意物理输入接口。

B（拒绝）：为 OB4 复制 OB2 二分代码或通过假想全汽态伪造一个 OB2 cooling receipt。前者造成两份容量/相变规则，后者绕开原 OB2 支持压力和已饱和状态先决条件，也会混淆 H 参考值和外部冷却。引入全面压缩空气状态方程、冰/混相、空气运动或跨区域结算同样超出本轮权限。先保持小步单个可回滚候选，后续若确有实际动态气象需求需重新批准。

## 3. 明确物理契约

从合法 OB3-R1 accepted 结果取 D（低层干气质量）、v0（低层水汽）、l0（悬浮液）、T0、ps、pm、H0（低层参考焓），全部为此真实 receipt 的已编码值。令 W=v0+l0。单位分别 kg/m²、K、Pa、J/m²。p_topLow 为原 canonical 上层支持压力；不重新锚定，不从 H0 地形推导实际气压。剩余低层 D+W 的总支持质量不变，ps 与 pm 的两个存储值逐位保持，核验其质量身份：

    ps = p_topLow + g*(D+W)
    pm = p_topLow + 0.5*g*(D+W)

冻结 profile：Tref=273.15K；cpd=1005、cpv=1850、cpl=4180 J/(kg·K)；Lv_ref=2500000 J/kg；仍通过真实 profile 取得热容/潜热，不创建第二常量源。原 WarmSaturationCapacity 定义的暖液态容量为 C_sat(T,ps,D)（ps 是同一柱的条件总压力参考，非柱内处处的实际饱和压）。定义

    v_eq(T)=min(W,C_sat(T,ps,D))
    l_eq(T)=W-v_eq(T)
    H_eq(T)=[D*cpd+v_eq(T)*cpv+l_eq(T)*cpl]*(T-Tref)+Lv_ref*v_eq(T)

求唯一暖相解 H_eq(T)=H0。这里没有外热、额外水量、重复潜热、热交换或降雨。总焓只在现有定义意义下闭合；潜热项属于同一状态函数，不额外从槽底扣款。实际动力学中的压力功、重力势能、动能、体积与时间过程均未表示，因此不可宣称真实大气能量完整守恒。

对严格正温域 0<θ≤35，C_sat 随温度严格增加；饱和支中

    dH_eq/dT = C_mix + (Lv_ref+(cpv-cpl)*θ)*dv_eq/dT > 0

因为 Lv_ref+(1850−4180)*35=2418450>0；非饱和支导数为正热容，支间连续。因此用现有有限单调求根即可。T0处已有 OB3 欠容量水汽且 l0>0，理想平衡的 v_eq(T0)>v0，H_eq(T0)>H0；真实解冷却且蒸发。若正信号低于表示能力导致 T0 处的数值上界不成立，返回 UNKNOWN，不改变压力、不修正液量。

先用 shared solver 的全汽相候选 T_all=Tref+(H0−W*Lv_ref)/(D*cpd+W*cpv)。实际 warm 且总水量作为水汽被 WarmSaturationCapacity 判定明显 BELOW 时，选择 v=W/l=0。若容量诊断处于数值边缘、未知或无表示能力，拒绝。若 T_all<Tref，不直接认定结冰：实际可能保留液态且暖相根更高，使用 H_eq(Tref) 至 H_eq(T0) 的真实上下界。湿分支上界必须严格高于 H0，且 H0 高于下界至少原 OB2 的8 ULP 余量。单调守卫、64次上限、Math.nextUp邻点/精确达标及最小绝对残差选择均继承 OB2，不变更原运算顺序。最终 T>Tref，不求冰相或混合相。饱和结果要求总水假设为水汽的诊断明确 ABOVE，实际水汽 AT_OR_NUMERIC_BOUNDARY，剩余液正常正数；气态结果要求全汽态实际 BELOW。禁止仅凭近似 RH=1 声称凝结。

## 4. 接口及权限边界

候选 overlay 同包复用既有 kernel；建议签名为 package-private equilibrium(Profile,D,W,ps,T)→Trial 与 solveEquilibrium(Profile,D,W,ps,oldT,target,upperTrial)→PhaseSolution。冻结 OB2 本体原件、产物、日志不改；候选编译中仅 overlay 取代同名 OB2。不得复制整个 OB2/OB3 改名形成生产候选，也不得将新 helper 公开成可接任意外部温压的权威状态制造器。

OB4 Scope.bind(h0,expectedRevision) 绑定自己的 OB3 scope；prepare(Column,[合法OB1 Request],OptionalDouble prescribedCooling,OptionalDouble prescribedLiquidRemoval) 通过自身 OB3 prepare / transfer 获取真实 accepted receipt，并校验 canonical/source/revision/parent身份。亦可采用等价私有输入 token 分阶段方法，只要不会接收外部 State/未获准 Result、不会重新发起不同转移，结果不可再作为新的累计输入。所有失败/缺少冲量值按现有 UNKNOWN_SOURCE/UNKNOWN_INPUT/UNKNOWN_MODEL_LIMIT 语义传播，非法 null / NaN / 负量沿原约定抛参数错误；内部失败不提供假 state 或 ledger。Scope.relax(Input) 为一次纯函数，重复输入仅返回相同独立结果，无自动累积、无新现实写入。

- 零转移或全转移后的已平衡态：实际容量与现有 phase 必须相符，逐位复制全部状态（包括 H、D、v/l、ps/pm、接收槽），账本零、迭代0。不能按正非平衡路径硬造新相变。零转移的全汽态或原本饱和液态均可。
- 仅当真实 NEEDS_REEQUILIBRATION 且 v0 明确低于容量才求解。要求 l0正常正数、输入 H0由原公式重现，pressure支持身份满足 OB3 误差界。输出必须 T1<T0、v1>v0、l1<l0，且 v1≥正常正值，l1=0或正常正值。若全耗尽，l1准确为0。接收端 s/skinK/skinH 全部原样复制；不重新混水或补水。

账本建议记录 evaporationMass（v1−v0）、liquidLoss（l0−l1）、water residual、enthalpy residual、pressure residual、sensibleLoss、latentReferenceGain、相对误差与迭代数、平衡容量、接收槽位级不变的验证。总水/总空气焓使用 OB2/3 的原绝对门禁：water ≤max(1e−9,64 ULP W)，H residual ≤max(1e−6,1e−10*(|H0|+|H1|))，且 ps/pm 压力式残差 ≤max(1e−8,8ULP p)；同时必须验证下述相变信号门禁，不得仅凭大背景总量闭合声称成功。

## 5. 非零数值信号保护

OB3-R1相同数值哲学：真实信号要求有限正常正，分别检查每条 debit/credit 的 1% 相对数值界。这是数值资格（非物理精度），不修改原模型容量误差区间或历史门禁。

- m_v=v1−v0，m_l=l0−l1，e_ref=m_v*Lv_ref。两条实际质量腿均正常正，比较 m_v 和 m_l 的误差及保守 ULP margin ≤1% 信号；W 的总量舍入误差不能吞没任一正腿，也不允许把 tiny l0 因加到大 W 无变化而当作零。
- S0=C_mix0*(T0−Tref)，S1=C_mix1*(T1−Tref)， sensibleLoss=S0−S1； L0=Lv_ref*v0,L1=Lv_ref*v1，latentGain=L1−L0。两条能量腿必须正常正，分别独立与 e_ref 对照，在包含保守端点算术不确定性（例如每个 S/L 端点至少8 ULP，以及差/乘积分自身的8 ULP项）后，相对误差均≤1%。用向外浮点取整构造上界。
- H1=共同状态函数实际重建，|H1−H0| 除原绝对门禁外必须在 e_ref 的1%信号界内，并将合理端点 ULP 误差计入该界。故 residual小于1e−6并不足保证一项极小相变已解决。不要将 T 强制下移1ULP、强制 minVapour、修正温度或四舍五入以骗过。
- 实际接受的最小信号依赖输入尺度；不规定坐标特例或单一固定最小液量。应报告最小已接受以及被诊断 UNKNOWN 的相邻样本。

## 6. 真实冻结 OB3 输入的独立设计投影

实读 phase03-deposition-study/experiment/forward.stdout 中 Q=10000000 J/m² 的两个真实 H0 柱、canonical 与 OB1 来源的 half、near-full、small 记录，按原二进制十六进制编码解码；用75位 Decimal 和240次二分计算独立理论 projection（同一公式，独立数值实现，不调用/替代候选求解器；此为设计投影不是 OB4 实际运行验收）。

| 来源 | ps(Pa) | T0(K) | T1(K) | 蒸发量(kg/m²) | Lv_ref能量(J/m²) |
|---|---:|---:|---:|---:|---:|
|20864,-9600 canonical half|83319.252951411|274.048117375664|274.047910087584|0.000040604708957|101.511772392|
|21888,-9600 canonical half|85025.296764432|275.296291542365|275.295807754396|0.000097156396659|242.890991648|
|20864,-9600 OB1 half|83514.756488989|276.451174043308|276.450892700694|0.000057572033697|143.930084243|
|21888,-9600 OB1 half|85220.984213850|277.512307280315|277.511742880705|0.000118265061087|295.662652718|

上述四例均应实际保留正液相（canonical两个预测分别0.271724890626、0.622200946399 kg/m²）。这只表示原试点的有限条件热平衡，不代表自然降雨、实际天气或比例刻度在 Minecraft 的真实意义。
- 真实 near-full OB3 仍保留1.11e−16/2.22e−16 kg/m²：部分理想全汽根 T 降低约1–2e−15K，latent signal仅2.8e−10/5.6e−10 J/m²；另一个 canonical 20864 upper residual本身约−3.37e−10 J/m²，表明合法 OB3 附近双精度不足以声称根处于严格区间。全应明确 UNKNOWN，不得按 no-op 或强制清零。
- 真实 OB3 小移除1e−6 kg/m²，canonical20864 预测蒸发1.4957e−10 kg/m²、能量0.0003739246 J/m²、降温7.62e−10 K；21888 预测1.5651e−10、0.0003912663 J/m²。可能根据实际 ULP 资格通过，也可能拒绝；实际判定不能预写为PASS。独审需核对每一条 signal leg，不能只算大总焓。
- 另需寻找接近全耗尽且尚可表达的真实合法输入（应允许非零全汽相，成因是有限剩余液耗尽）；大范围网格只用于找到实际反例，不改现有种子。冻结下界附近的暖根/冰边界及露点数值模糊，如果此双柱合法链无法到达，就单独用包级内核的明确合成数值验证（不得标为真实 H0 已覆盖，也不许合成 token→权威入口）。

## 7. G5–G8 验收与回滚

1. 保留全部既有源锁、fixture、class、历史失败和日志。overlay 改动仅为这一 kernel 提取及 OB4 独立入口/gate，记录 diff。无生产文件修改。真实重新编译候选及基础锁源；除 overlay 的 OB2 类与候选新增类外，旧 class byte/源文件须按期望不变。
2. 旧 OB2/OB3 原 gate 在普通/逆序与启用/禁用 assertions 模式逐个运行并比较数值/状态/账本/迭代的全部原输出原始位（仅版本路径等非数值日志另列）。OB3 的全部旧负例仍拒绝并保留旧精度失败见证。Kernel extraction 不是行为变更，若差异则 HOLD/回滚。
3. 两个真实 H0 柱，canonical及合法 OB1 路线分别测试零/半/全移除、正全汽转换、小合法 phase transfer、near-full 极小余量、旧 OB3拒绝、缺失、非法、错误 scope/revision/source、重复调用及反向顺序。实际输出的水量/焓/pressure/ground闭合、来源不变和阶段语义全部检测。
4. 独立 Decimal oracle 使用实际 encoded 输入，核对最终 T、v/l、capacity、焓及所有 signal legs；合成内核的 near-ice、near-dew、低/高温压力边界、夹逼根、单调性及迭代界明确标注，不替代实源验证。寻找足够广的液量扫掠（小到 near-full），记录请求/接受/拒绝、最小合法量和最大误差，保留失败 witness。测试严格重复性（正反顺序、assertions模式）；不用修改饱和容差使反例通过。
5. 当前没有新候选运行结果，本设计投影不算通过。验收后仍是 CONDITIONAL_WARM_PHASE research HOLD；禁止叫做真实降水、真实天气、地表水源或可玩版本。下一项开放边界/自然降雨/动力学或实际世界集成由项目负责人分开批准。

## 8. 科学依据与适用性

- S. Malardel, ECMWF workshop, 2011, [Physics/Dynamics Coupling](https://www.ecmwf.int/sites/default/files/elibrary/2011/10947-physicsdynamics-coupling.pdf#page=9)。该文描述可逆饱和调整中相组成和温度的隐式反馈、总焓约束和不产生降水的独立步骤；并讨论真实可压系统的压力/体积耦合。这里仅借鉴有限平衡方程，不借其模型分辨率或参数，也不声称解决动力学。
- ECMWF [IFS CY47R3 Part IV Physical Processes](https://www.ecmwf.int/sites/default/files/elibrary/2021/81271-ifs-documentation-cy47r3-part-iv-physical-processes_1.pdf#page=213)，第12章说明在常热容/潜热等近似下的焓守恒以及参考焓区别；支持明确参考能量而非重复潜热项。TW 既有可证代码使用同一常值 profile，不引入新气候校准。
- ECMWF [IFS CY47R1 Part IV](https://www.ecmwf.int/sites/default/files/elibrary/2020/81189-ifs-documentation-cy47r1-part-iv-physical-processes_1.pdf#page=208)，解释相调整可由焓约束求解。完整真实模式需要水物种、动力过程和压力功等更多变量；故本有限条件机制只对来源锁定状态成立。

长期计划上，这一步是 OB3 瞬态到暖相条件平衡的封闭修补，为后续严格研究水、气质量及能量循环提供一致接口；不直接建设真实水文。

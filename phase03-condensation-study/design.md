# TerraWeave A′ Phase03 / OB2：暖相凝结与潜热闭合研究设计（HOLD）

**仅隔离研究。** 本轮以真实 canonical H0/LocalThermalPilot 的16步终态为热力来源，或在同一授权 owner 可验证条件下仅承接 **OB1 私有签发、已有合法输出的接受态**。显式移出一次下层空气参考焓冲量，求解暖相水汽/悬浮液水的条件平衡。保持旧源码、旧 OB1、H0、水文权威不变，不改主线、正式尺度、不接入真实生成、不给出真实天气/降水、云视觉或地表水。允许最小原型与严格独立反例，不重新实现 OB1 或第二套气候 owner。

## G2 实际源图、身份和已知限制
- 冻结父源锁：`b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3`，105 Java/43 fixture/456 class。源路径 `pilot-root/payload/src/research/tw/climate/LocalThermalPilot.java`，SHA256 `813049882fb22fe20448d4f55678942737db99c6d9873686fa6e480b51136625`。上轮回放证据同父4个运行模式和1752检查、13拒绝；不冒称本轮重跑。
- `AirReferenceScope.sample → SurfaceContract.samplePriors → TectonicContext/MacroGrid4 → InitialSurfaceH0.generate`，现有唯一 H0 来源。它的真实地表水仍 UNKNOWN，地理点不代表实际湖海、湿度或云；上轮两真实高低坐标仅独立1m²研究控制柱。
- `LocalThermalPilot.bind/Scope.initialize/Scope.step` 的16步 canonical `Result` 仅由私有构造签发。旧 `State` 是公开诊断 record，不能作为权威新输入。继承 canonical profile、源样本引用、完整 revision/WorldKey/Column、固定16步1m²，检查状态/ledger存在、T 和压力合法。22m敏感性与32/64数值细化不是同一权威，拒绝当正式父。
- `LocalThermalPilot.state`：低层参考焓 H=(D c_pd + V c_pv)(T−T_ref)+L_ref V；悬浮液水原为0。上层库存固定，质量承载压力：p_s=p_top+g(D+V+D_upper+V_upper)，p_m=p_top+g(D_upper+V_upper+(D+V)/2)；初始化等温高度仅用一次。表皮热/地表水不参与此次空气冷却。
- `src/research/tw/core/WarmSaturationCapacity.java#assess` 仅0–35°C/50–110kPa暖液参考；唯一饱和压来自 `ZonalForcing.waterSaturationPressureHpa` 的 Bolton 表达式，不另抄入实现。容量函数接受真实 D、明示温度与压力，且 `capacityOnly`（tag/total 空）可得到饱和水汽质量。旧 `valid` 以及 OB1 采用地表最大压力作保守判据，严格 BELOW 才接受；这个条件参考 p_s 不是实际低层垂向湿度。容量不直接产液或降雨。
- OB1 真源 `phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java` SHA256 `024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45`。其 `Scope.prepare` 用同 owner 生成真 canonical，`Scope.exchange` 验证私有 Input 并按湿团的干气、水汽、焓入出各自结算；只签发 CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT 或无数值 UNKNOWN。其 BoundaryState 同样是公开诊断 record；不得作为模型权威单独输入，更不得使用 UNKNOWN 的拒绝态来“解”相变。接受 OB1 如本轮有必要，须读其原签发 Result、合法 status/ledger/state、真实 parent 和同一源样本引用；由原 `Scope.exchange` 计算，不能重写混合逻辑或复制其状态。否则本轮只用 canonical，OB1联动明确未验证。
- 真实自然水文/辐射/气流及云滴形成未求解；不改变旧 `WarmSaturationCapacity` 对 ABOVE/AT 拒绝边界，不宣称其本身已实现相变。没有生产调用者、缓存及额外线程。新相变控制变量必须仅出现在隔离 OB2 结果/账本。

## G3 根因与路线比较
**已证实限制：** 旧只在未饱和域做热力/开边界预算；过饱和→UNKNOWN，不是计算错误。真正凝结需质量/潜热反馈，因为移出汽相质量同时降低潜热储量、升高相同冷却目标下的平衡温度、改变饱和容量。
- A：直接在 all-vapor T 用超饱和差 W−cap(T,p) 当真实凝结量，再附加潜热升温。拒绝。后续的暖化增大容量，使原凝结量过大；如果 all-vapor T 低于0°C直接停止也可能漏掉暖液相平衡；无法同时满足饱和、质量、焓。
- B：**推荐**：单个真实父低层 + 显式外源冷却焓 Q，每次事件求解一维暖相平衡，同时满足水/干气/支持质量压力/参考焓，悬浮液水不离开控制体。可有界求根、做负例和独立高精度 oracle；计算规模极小、没有新动力学/时间。
- C：直接建立云微物理、辐射动力相互作用、降水落地/再蒸发或冰混合相。当前缺合法外部源汇、真实物理尺度、滴径/凝结核/相对湿度及机械能和压力功，暂不做。若未来用户批准，以单独研究定义，不给当前未知量填任意常数。

## G4 最小科学闭合（受控等压参考焓，无真实天气）
1. 每水平面积单位：D=旧低层干气 kg/m²>0；W=旧低层水汽质量 V （初始悬浮液水0，此轮不重复消耗任意上轮试验结果），T_0=旧温度 K；H_0=原旧低层参考焓 J/m²。Q 为显式有限≥0的冷却焓积分冲量 J/m²，**正值表示外流热**；缺值→UNKNOWN_INPUT，负值/NaN/Inf→非法，有限但无可表示/可解模型则UNKNOWN_MODEL_LIMIT。H_target=H_0−Q。零冲量直接保持旧库存/温度/压力/焓，不制造悬浮水或第二次热力时间推进。非零Q若被舍入吞尽拒绝，不用零账掩盖。
2. 同一 profile：T_ref=273.15K，c_pd=1005、c_pv=1850、c_l=4180 J/(kg·K)，L_ref=2,500,000 J/kg，绝不从天气经验另取热容常数；θ=T−T_ref。凝结水仍以悬浮液态完全由低层空气支撑、滴体积假设可忽略。D 不变；v+l=W；l≥0。上层 D_u,V_u 和地表水/温度/焓/床及 H0 UNKNOWN 不变。
3. 固定总支持质量 M=D+W+D_u+V_u；p_s=p_top+gM，p_m=p_top+g(D_u+V_u+(D+W)/2)。继承真实父压作为 capacity reference，并独立核与原总质量/压力公式一致（允许已有小舍入）。保持 p_s,p_m 不变；不能扣掉液态物料后将 p 降低或重新按低层等温几何锚定。无压力真实动力学。低层悬浮相受到支撑的压力参考模型仅是假设，不模拟非静力浮力。
4. 暖液饱和容量 S(T,p_s,D) = 唯一 WarmSaturationCapacity.assess 的 capacity().saturationVaporKg()。调用时 tag/total 空（仅查询容量）；最终再给真实 total=v 检查实际模型相对关系。θ∈[0,35]，p_s∈[50,110]kPa；如果当前气柱的质量或容量参数不合法直接不可解。不得将旧饱和判据的“数值区间”当凝结质量精度或真实气象准确度。
5. 在这一定压模型，v(T)=min(W,S(T))，l(T)=W−v(T)；H_eq(T)=[D c_pd+v(T)c_pv+l(T)c_l] θ+L_ref v(T)。这里 min 是物理相平衡（未饱和全部为汽，饱和多余水为液），不是任意数值修补，也不删总水。共同约束：v≤S、l≥0、l(S−v)=0；所有库存在同一状态。
6. **单调性证明：** 在单相区 H'_eq=D c_pd+W c_pv>0；在两相区 S'(T)>0（暖区 Bolton、p固定且 p>e_s），H'_eq=C(T)+S'(T)[L_ref+(c_pv−c_l)θ]，后括号≥2,500,000−2330×35=2,418,450 J/kg>0，C(T)>0。H_eq 连续且严格递增（相转折处可导性变化，不影响单调）。暖域 H_eq 上下界内至多唯一根。
7. **数值实现建议：** 先核 H_target 与 H_eq(T_ref),H_eq(T_ref+35) 的夹逼。超出即 UNKNOWN，不钳制到端点；0°C界附近或相态不确定时明确 UNKNOWN。可解析候选 T_v=T_ref+(H_target−L_ref W)/(D c_pd+W c_pv)：合法暖区且 WarmSaturationCapacity 返回 BELOW 才输出单相（l=0）；AT_OR_NUMERIC_BOUNDARY 不能随意猜作零液或有液，保留数值相界 UNKNOWN。T_v<273.15 不足以拒绝，因为潜热反馈可能得到暖相解。两相严格夹逼时二分 ≤64 个有限迭代，直到夹逼端点相邻/中点不再前进；选最小真实焓残差样本，核最终温度、相状态、水/焓/压力账，失败 UNKNOWN。勿仅因宽松残差门早停而产生高于高精度目标的温度误差。
8. 相变结果判据：若凝结液 l>0，最终独立以 v 作为显式汽总量调用同 WarmSaturationCapacity，期望 AT_OR_NUMERIC_BOUNDARY（不是旧 pilot 的 BELOW 门）；有液却远离容量，或液量≤数值区间，则 UNKNOWN，不发布可疑相标签。保守做法检查已证明的相变量下界大于零，如 W−S(T_hi) 在工业数值容差以外。温度或压力接近域边、不能证明纯液/暖相则 UNKNOWN。报告 actual H residual、夹逼宽度、迭代数。
9. R_d=D'−D=0；R_w=(v+l)−W，R_H=H_final−H_0+Q，R_ps=p_s'−p_s，R_pm=p_m'−p_m；所有有限。液/汽变化各一条账、只能在同一库存间迁移；Q 单一外热项，**不能**又加一笔 L_ref*l 当额外热源。L_ref 与显热热容之差已在 H_eq 公式中包含。独立地表仓和上层物料不动。此次没有降水、云水落地、气流、液滴速度和暖化路径；不宣称完整机械能或地理实况。
10. 输出必须私有签发、明确 CONDITIONAL_WARM_SATURATION_ADJUSTMENT 及父身份。纯函数事件，不可重复执行实际仓量转移或自动向自然气候 owner 写入。额外独立诊断值不能伪造权威。

## G6 预注册实际试验与对抗（两既有点，受控冲量并非日尺度）
以下数值由我独立用 Python Decimal90、直接读取上轮 canonical FINAL 十六进制二进制64对照值，按既有 Bolton 液水公式的高精度 oracle 计算；不从 TSV 给原型取运行态。生产试验**实际重新得到同真实 H0→canonical 16步 Result**；表仅对照 oracle，尚非 OB2 新运行。旧高点 T=291.71529369129379K、W=2.90577826766437kg/m²；低点 T=289.06488366510845K、W=3.82909943320203kg/m²；p_s、p_m 必保持原值。
| Q J/m² | 高点 T K | 高点液 kg/m² | 低点 T K | 低点液 kg/m² | 判据 |
|---:|---:|---:|---:|---:|---|
| 0 | 291.71529369129379 | 0 | 289.06488366510845 | 0 | 零事件保持原值 |
|4,000,000|283.53823155313801|0|281.07699432910800|0|两点未饱和 |
|6,500,000|278.42756771679064|0|278.72645363837203|0.53194376494494|同冷却量出现不同相态；反对按地点硬编码 |
|8,000,000|276.15667850785826|0.15609411568548|277.30129177582249|0.84699161343165|两点凝结；低全汽解273.08910499310755K<273.15但暖相最终有效 |
|10,000,000|274.04811737566353|0.54353099067018|275.29629154236484|1.24459620559057|高/低全汽解271.27263834590433/269.09516032510733K<273.15，两暖相仍有有效根 |
|15,000,000|UNKNOWN|—|UNKNOWN|—|均低于暖域最低焓；不夹到0°C |

补充露点门：高点 T_dew≈276.931608698956K、Q_dew≈7,231,783.123357J/m²；低 T_dew≈280.876658651712K、Q_dew≈4,100,319.705980 J/m²。分别验证 Q_dew ± 1 J/m² 可区分相邻不饱和/正凝结，精确临界在浮点不确定区必须明确 UNKNOWN。暖域下界可承受最大 Q 高≈10,814,506.055246、低≈12,012,043.162320J/m²；略过端点即拒绝，恰好/极近0°C不得假定无冰。原型不得用这些 oracle 常数当算法阈值或查表求解。
- 独立正/负例：不同源和不同 owner，非canonical、空或拒绝的 OB1、伪造公开状态、NaN/Inf/负Q、缺输入、小于ULP的正冲量、远超暖界、相界/端点数值不确定、单相/两相判定及压力固定。若接受 OB1 再复测有效湿空气入出态且账本明确，测试其拒绝态的空值不能转换为液。
- 相变不变量与属性：Q增大时T非增、液非减、汽非增、总水/干气不变；对已正相变，最终 T 大于同Q全汽解 T_v（显潜焓反馈）；l>0则容量饱和，若l=0则严格BELOW；无地表入水；真实水证依旧UNKNOWN。不做固定容量超量的一次剪裁。
- 数值判据建议：质量闭合≤1e−9 kg/m²（实际正常幅度更严格核若干ULP），参考焓残差≤max(1e−6,1e−10×相关绝对值和) J/m²，压力独立≤8ULP/相对1e−12，原父压位级尽量不变；与独立 Decimal80+ oracle 正常域温度≤1e−10 K、水 kg/m²≤1e−10、H残差正常1e−6 J/m²，模型边界拒绝而不拿宽松阈值假称通过。
- 确定性：正反访问、ea/da 四模式、并发在相同已锁 canonical 上计算一致。原父/OB1源码锁与之前日志不变；本轮只编译新隔离原型并重跑相关父入口/OB1实际验收（是否执行须如实记录；无全旧47+28、双种子生成、Minecraft FULL 则保持HOLD）。
- 预算：两个既有坐标，小量明确 Q 条件，一次固定≤64容量调用，无新地图样本/动力积分。独立 reviewer 使用同父的实际十六进制输入和独立高精度闭合，不共享原型求解器；不得用上轮旧报告代替本轮真实复测。

## 一手依据与模型界限
1. ECMWF S. Malardel, *Physics/Dynamics Coupling* (2011), §4.3 p.9：可逆凝结/蒸发调整中多相焓与总水相守恒，不含降水，平衡温度与凝结率互相依赖。https://www.ecmwf.int/sites/default/files/elibrary/2011/10947-physicsdynamics-coupling.pdf#page=9 。
2. DWD ICON Model Tutorial 2025, §3.8.4：经典饱和调整使相态温度相互反馈；不同模式分别采用等压焓或等容内能，ICON 本身等容。其相变公式明确 L(T) 随 c_pv−c_l 的温度变化。https://www.dwd.de/DE/leistungen/nwv_icon_tutorial/pdf_einzelbaende/icon_tutorial2025.pdf?__blob=publicationFile&v=3#page=110 。此试验明确等压参考焓假设，不假称实现 ICON。
3. ECMWF IFS Documentation CY47R3, Part IV, Chapter12，Basic physical constants and thermodynamic functions：https://www.ecmwf.int/en/elibrary/81271-ifs-documentation-cy47r3-part-iv-physical-processes 。借鉴焓与相平衡原理；实际 TW profile/唯一 warm kernel 仍为现有，不换 IFS 经验常量或方程尺度。
4. ECMWF *A major moist physics upgrade for the IFS* 说明次网格云相、混相、阈值与动力耦合是真实天气必要的更复杂假设：https://www.ecmwf.int/en/newsletter/164/meteorology/major-moist-physics-upgrade-ifs 。目前只有均匀暖液参考平衡，暖液悬浮质量不等同真实云量、雨速或观测天气。

**结论：** 推荐 B，小范围、可独立证伪。当前授权限暖相物理隔离研究；后续若要自然气候、全域物理尺度/时间、真实气流和凝结物沉降，须另外明确批准并建立真实边界/机械能/相变物料所有权和实际测试。该试验既不能直接改变地表水库存，也不能重评分项目美学/工程或发布正式版本。

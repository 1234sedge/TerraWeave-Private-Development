# TerraWeave A′ PilotProfile-v1｜有限物理模型参数预注册（HOLD）
**范围**：用户批准 S2b3d.1b 之后的 RFC-v2 有限气候物理试验，不批准全局世界坐标/气候尺度、存档、生产机制或正式发布。以下常数冻结为本 pilot 统一模型条件；除明确标注真实H0/TOA的值之外，均是公开声明的模型参数或物理近似，非现实测量，也非现有Minecraft地表状态。只有全部权威身份、初值、边界和数值门满足才签发 MODEL_SOLVED_PILOT；敏感性、缺值或不适用另标。数据来源：103 Java/43 fixtures/443 class父源码锁 b3b1dc2ccacbdb899cfbcc938a79e95b3f1756493966899c7a70589e0457be8b；设计以 STAGE03-RFC-v2 为准。

## 1. 几何、时空、初始库存（固定AB仅两个独立单位格）
| 字段 | 默认值与单位 | 意义 |
|---|---|---|
| 世界身份 | 09-public-macro-map / seed 6542668978087074185 / overworld / reference / S1a-test-overworld-v1 | 必须整组绑定原AirReferenceScope及CandidateRevision，不读TSV冒充生产；用同一Mapping(old profile min−64,max320,seaDatum63,epoch0,identity160,width64,upper304) |
| DRY_CTL | (20864,−9600)，原真实H0 0x1.1a0e0af652549p7 =141.02742738490113 block边界Y | 初始地表无自由积水，不宣称土壤/大气无水 |
| WET_CTL | (21888,−9600)，原真实H0 −0x1.012bbd0130307p5 =−32.146356591494673 block边界Y | 有限外部储水初始化，不由低地/MarinePotential推断海水 |
| 水平控制面 | 每个中心仅1×1世界格，xz各1m/block，面积A=1m² | 不是256×256父格平均值；无坡面面积系数、无横向相邻交换 |
| 竖向 | 1m/block；基准63 block，z_b=(H0−63)·s_y | 原游戏坐标转换2×仅模型坐标，不是米 |
| 敏感性副本 | xz/y均22m/block，A=484m² | 独立敏感性非默认profile，不改变世界；热量和水质量每平方米不变、总体数量A倍，不将22m格当1m液深 |
| 液体密度 ρ_l | 1000 kg/m³（常密度近似） | 湿面1000kg/m²初始库存→1m物理水深；headY=H0+1/s_y；干0，自由液体库空。蒸发后水位几何随库存一致更新 |
| 水水平边界 | 两孤立有限格，各边密闭；不外流、无降雨或外部水质通量 | 人为试验边界，永远不宣称自然湖/实际海；不改变H0 |
| 日/季相 | 86400s，localSlot=0；16步×5400s、独立半步32×2700s | 固定暖至日均外强迫，slot不是天数/公历；epoch非时钟。其他相位不在此profile批准范围 |

## 2. 双层气柱初始压强和质量，物理近似
| 参数 | 数值/单位 | 来源状态 |
|---|---:|---|
| T_air0 | 290 K（初始均匀上下层） | 模型初值，不是1976大气回放 |
| q0（总湿空气质量分数） | .006 kg水汽/kg湿空气（初始上下层相同） | 人为非零库存；干控制仍有大气水汽 |
| R_d / R_v | 287.05 / 461.5 J/(kg K) | 舍入地球理想气常数，固定试验物性 |
| g | 9.80665 m/s² | 标准重力近似 |
| z_top,0 | 10000 m（相对于Y63的物理几何高度，**仅初始化**） | 两柱、两尺度同一初始几何顶，不是Minecraft建造上限 |
| p_top | 26000 Pa（正值且后续固定） | 人为压力坐标边界，数值保证22m敏感性仍处既有暖容量合法域；不宣称实际地球海平面压力 |
| lower layer initial thickness | 500m | 代表性低层空气储热层，绝非2m采样层 |

地表有效物理初始高度 (z_s=(H0-63)s_y+m_l/ρ_l)，
(R_{mix}=(1-q_0)R_d+q_0R_v)，则
(p(z)=p_{top}exp[g(z_{top,0}-z)/(R_{mix}T_{air,0})])。
(m_{low}=[p(z_s)-p(z_s+500)]/g)，
(m_{upper}=[p(z_s+500)-p_{top}]/g)。二者各按(1−q0,q0)拆分成干气/水汽kg/m²。气柱压力自上往下仅由面质量决定，后续不每步复制初始p(z)。
更新时固定 (p_{top}) 和上层气柱干/汽质量，不允许干气补偿抵消入空气的水汽质量。(p_s=p_{top}+g(m_{d,low}+m_{v,low}+m_{d,upper}+m_{v,upper}))，p_lowtop=p_top+g(m_d_upper+m_v_upper)。可诊断代表性低层中质量压力 ((p_s+p_{lowtop})/2)，暖容量守门采用更保守的低层最大压力p_s，绝不称2m压力。初始化共同z_top与p_top并非同时后续几何约束；热/质量变化后压力坐标层厚可变化，不强制固定体积或共同几何顶。若需要，按新Ts/Ta、湿气质量、边界压力另算层厚；本试点不宣称垂直实位温度/整柱运动。

## 3. 面储热、外通量和蒸发
| 参数 | 数值/单位 | 来源解释 |
|---|---:|---|
| T_ref | 273.15K | 本模型焓参考；不是冰点附近实际相变求解 |
| dry/wet Ts0 | 290/288K | 人工有效表层储热温度初值，不是实际skin/2m |
| C_base | 2.0×10^6 J/(m²K) | 1m等效表层×2MJ/(m³K) 的简化固定模型储热；不是H0推出的真岩性/土壤 |
| c_liquid | 4180 J/(kg K) | 近常温液态水常比热简化 |
| c_pd / c_pv | 1005 /1850 J/(kg K) | 近常温干气/水汽常比热舍入 |
| L_ref | 2.5×10^6 J/kg | T_ref附近蒸发潜焓差近似 |
| K_sa | 5 W/(m²K) | 有效显热交换系数场景值；无风速现证，因此不是由归一风推导或经TW标定 |
| evap rate | wet 1e−5 kg/(m²s); dry 0 | 受控预先声明有限水库液→汽质量通量。dry明确无自由液库存而非未建模型直接默认全局蒸发0；两柱q0都非零。湿柱一天.864kg/m²，不声称自然蒸发公式。超库存或超过合法未饱和域则拒绝整个步，不截断伪造解 |
| TOA Q | 实际唯一入口 ZonalForcing.dailyMeanToaWm2AtModelZ(seed,TectonicContext.modelCoordinate(z),0) | 二点同纬原见证0x1.da414a274c475p8 =474.2550377427317585 W/m²，真正模型外强迫；运行不得硬编码见证 |
| SW有效分割 | .10Q大气反射 + .05Q低层吸收 + .15Q上层吸收 + .70Q入表 | 人为固定日均辐射闭合；α_dry=.20、α_wet=.08；.70Qα反射逃逸为场景假设，其余入表，不由海陆代理决定 |
| LW | surface ↑380, ↓300; lowtop ↑360, ↓260; OLR240 W/m² | 外部强迫辐射浴场，不预测辐射或真实云/温室效应；四内部面通量必须同量异号；分别地表净−80、低层净−20、上层净−140 |
| 地下热通量 | 固定10 W/m²地表→深基底 | 明确开放外部储热库，不作为内部消失 |
| 低层→上层显热边界 | 固定10 W/m²低层→上层 | 上层是参数化外界热浴；质量边界无交换；非3D大气动力 |
| 其他边界 | 横向显热/实际降水/凝结/冻结/土壤渗漏等为显式封闭或不支持 | 任何超支持过程拒绝，禁止把未知当0推广到真实湿土生态 |

日均短波净表层吸收 (S_s=.70(1-α)Q)，低层 (S_a=.05Q)，上层 (S_u=.15Q)，反射 ((.10+.70α)Q)，总和Q。
有效表层外源 (F_s=S_s-80-10)，低层外源 (F_a=S_a-20-10)。
上层热浴账 (F_u=.15Q-140+10)；深基底接收+10 W/m²。于是 (F_s+F_a+F_u+10=Q-(.10+.70α)Q-240) 闭合。上层/基底保持外部指定状态，必须记录浴与有限求解系统的净交换，不冒充求解上层的能量库存。没有额外湿过程；实际表面蒸发一份潜显焓随质量从液体转入汽库。

## 4. 唯一能量/水量离散方案（隐式末态 vapor enthalpy）
(	heta=T-T_{ref})，
(C_s=C_{base}+c_lm_l, C_a=c_{pd}m_{d,low}+c_{pv}m_{v,low})；
(E_s=C_s	heta_s, E_a=C_a	heta_a+L_{ref}m_{v,low})，单位J/m²。后者是有效湿空气热焓库存，不是有重力势、动能、压缩功的完整流体总能量。固定压力坐标外边界与定cp是明确近似；若未来求真实动力/机械功或几何顶刚性，需单独扩展并重议。

子步 (δ=m_{evap}Δt)：液体 (m_l'=m_l−δ)，低层汽 (m_v'=m_v+δ)，干气、上层汽均固定，更新Cs',Ca'。蒸发携带末态焓 (V=δ[L_{ref}+c_{pv}	heta_s'])。显热面 (H=K_{sa}(	heta_s'-	heta_a')Δt)。二者同一数值各算一次，在两边等量异号。解严格2×2：
[
(C_s'+ΔtK+δc_{pv})	heta_s'−ΔtK	heta_a'=C_s	heta_s+ΔtF_s−δL_{ref}
]
[
−(ΔtK+δc_{pv})	heta_s'+(C_a'+ΔtK)	heta_a'=C_a	heta_a+ΔtF_a.
]
不额外扣δ latent或显热：(E_s'−E_s=F_sΔt−H−V)，(E_a'−E_a=F_aΔt+H+V)。总储热变化=(Fs+Fa)Δt；水量液+低层汽+上层汽严格闭合；干气固定；ps湿柱增gδ，干柱不变。总J和kg由A乘面账派生；22m敏感性A=484m²，液水深度仍1000/1000=1m而非22m。
每步后低层气温必须在暖模型0–35°C（液态参考）、p_s在50–110kPa，调用现有 WarmSaturationCapacity/唯一ZonalForcing saturation scalar核，按实际低层干汽质量及保守最大p_s判未饱和；不能把容量当实际水汽或依据RH生成雨。未饱和判断之外，不外推上下层水汽动力。超域、非有限、负库存、超预算或所有者/世界/修订不一致均无确认态。

## 5. 预注册验收（不把设计估计当Java结果）
- 独立两节点K=0及封闭热交换解析验证，显热和汽焓同一金额等量异号；乾柱明确0自由液但真实初始汽不为0。
- 每步能量残差≤max(1e−6 J/m², 1e−10×绝对账项和, 可解释的存储/温度ULP误差)；液/汽质量余额≤max(1e−9 kg/m²,64 ULP库存表示限)，单独核蒸发.864kg/m²和干气固定，不能用大库存容差掩盖蒸发；压力初始独立hypsometric相对≤1e−10、质量静力≤max(8 ULP,1e−12相对)，湿柱一天压差8.4729456 Pa（允许1e−8 Pa数值误差）
- 16/32半步差每种温度≤.1K，为离散误差而非真实气候误差。正逆查询、重复以及并发固定源，证据数值一致；同世界身份、H0严格owner、阶段、坐标和尺度/试验槽/步长政策；异世界、旧revision、伪造外部状态、错误role、非许可敏感性不能签发默认模型。
- 用真正地理入口新取H0以及TOA、双柱均真正有限库存与边界。设计独立55位Decimal预检：1m dry Ts296.894030866217 Ta291.715293691294 ps83321.9180605062；1m wet Ts290.655930079817 Ta289.064883665108 ps85031.3994241213；22m dry Ts296.913040916638 Ta291.984854266493 ps68743.3420761610；22m wet Ts290.663916456507 Ta289.181918248058 ps107504.035177788；湿库存最终999.136 kg/m²、低层汽+0.864，半步温度变化最大约.03962K，保守RH最高.697。用于设计可行性预检，不是Java候选或真实天气观测。
- 原103源/443类和全域47/28历史门应核验，候选仅研究新增；不可改变核心世界生成。未运行Minecraft/FULL/真实生态/实际天气表现，整体HOLD，评分不涨。

## 6. 文献证据与参数来源界限
1. ECMWF IFS CY49R1 Part IV §3.6：实际数值天气系统表面层能量平衡/低层交换，强调表面与空气物理区分。https://www.ecmwf.int/sites/default/files/elibrary/112024/81626-ifs-documentation-cy49r1-part-iv-physical-processes.pdf#page=59
2. ECMWF IFS CY41R1 附录物理常数：气体比热及三相点潜热，支持舍入量级及定物性简化。https://www.ecmwf.int/sites/default/files/elibrary/2015/74328-ifs-documentation-cy41r1-part-iv-physical-processes_1.pdf#page=190
3. NIST 液态水相关物性参考式，298.15K比热约4181 J/(kg K)；固定4180/1000为此试点简化，非完整T/p依赖。https://srd.nist.gov/jpcrdreprint/1.3043575.pdf#page=10
4. ECMWF ERA5 mass-consistent atmospheric energy/moisture budget 指南，温度依赖Lv及总热量含势能、动能等。本试验只解有效热焓账，不冒充完整总能量。https://confluence.ecmwf.int/spaces/CKB/pages/260571271/Mass-consistent%2Batmospheric%2Benergy%2Band%2Bmoisture%2Bbudget%2Bdata%2Bfrom%2B1979%2Bto%2Bpresent%2Bderived%2Bfrom%2BERA5%2Breanalysis%2BProduct%2BUser%2BGuide
5. Bolton 1980，原饱和蒸汽压论文。继续复用现有温域/压力域核，不复制第二气候算法。https://journals.ametsoc.org/view/journals/mwre/108/7/1520-0493_1980_108_1046_tcoept_2_0_co_2.xml
6. North & Coakley 1979，季节EBM与陆海不同热惯量。https://journals.ametsoc.org/view/journals/atsc/36/7/1520-0469_1979_036_1189_dbsama_2_0_co_2.xml
7. ECMWF Malardel et al. 2019, TM849，干气和总质量需要区分的科学依据。https://www.ecmwf.int/sites/default/files/elibrary/2019/19114-dry-mass-versus-total-mass-conservation-ifs.pdf
以上来源支持量纲/机制/常数近似，**不**支持直接为TW认领具体Ksa、反照率、辐射浴、初始厚度、初始水位、q、初始气压等实际环境值；这些均是负责人许可的受控有限模型参数。未来真实气候需由实际水/地物状态、辐射、物料和空气通量owner产生参数并重新验证。

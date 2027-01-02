# Phase03 开边界水汽—焓收支最小研究设计（S2b3d.2a → 隔离原型，HOLD）
**范围：** G2–G4 研究设计。只读核对当前冻结源与已存在真实运行证据；允许在隔离研究目录验证最小边界变换。**不是**新的地形/世界气候/雨量发布。未修改任何已存在源码，不改主线、物理尺度、H0水证据及测试门禁。不得把开放受控试验伪称自然输运。

## 1. 源码影响地图（仅相关链）
- 父源锁 `b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3`，检查实际 SHA256 与文件一致。共有105源、43 fixture、456 class；`pilot-root/verify.stdout` 记录 PAYLOAD_OK。旧4模式实测日志 `pilot-stage/replay.stdout` 记录1752检查、13拒绝并同 SHA `7d403b9880b43856f3a775f3adb1c4a978b9ee93eaaf7bc5ec023eded46d819b`；这是上轮证据，不当本轮新跑。
- `src/research/tw/geo/AirReferenceScope.java#sample` → `SurfaceContract.samplePriors` → 实际 TectonicContext/MacroGrid4 → `InitialSurfaceH0.generate` → 唯一 H0 bed。H0明确 `RESOLVED_H0` 也不代表有水：`Sample.water().state()==UNKNOWN`、无水头。AirReferenceScope只发布条件海洋位置，真实空气面、采样高度仍为空。
- `src/research/tw/climate/LocalThermalPilot.java`，实际 SHA256 `813049882fb22fe20448d4f55678942737db99c6d9873686fa6e480b51136625`：`bind` 校验完整 CandidateRevision、注册 Profile；`Scope.initialize` 验证原 owner/column/H0，1m/格、1m² 两个实际点独立控制容器（高20864,-9600，低21888,-9600；相距1024格，**不相邻**）。地表人工存水高0/低1000kg/m²，明确不代表真实湖海；上层质量固定、顶部压力26000Pa、初始等温层厚500m仅用于初始化。既有 `ZonalForcing.dailyMeanToaWm2AtModelZ` 权威日均TOA（相同当地槽0）。`Scope.step` 一天16子步是唯一 canonical MODEL_SOLVED_PILOT，32/64细化及22m敏感性均条件。其 `integrate` 只计算局地地表与下层的换热、预设蒸发，低层干气固定，蒸发水量/焓同一账逐步结算；不做开放空气输运、凝结、降水。
- `State` 是可公开构造的诊断数据，不足以授权模型输出。承接必须接收私有构造的、完整状态存在的 canonical `Result`，核验其真实 `source`、固定 profile 对象、完整 revision、两登记坐标、subdivisions=16、已有 `elapsedSeconds=86400`、未修改的原 H0 UNKNOWN。旧结果不得冒充新候选。若声明专属 owner scope，还必须与该 scope 的真实样本引用/父 token 绑定；若仅纯函数派生于任意真实合法 Result，则不宣共享 owner 写权限。
- 唯一温度-液水容量核 `src/research/tw/core/WarmSaturationCapacity.java#assess`：0–35°C、50–110 kPa；用**最大低层压力（地表压力）**作为保守容量判据，已有 `valid` 要求 BELOW_MODEL_CAPACITY。容量模型只报告条件关系，不算凝结量、真实湿度/降雨。不得重复饱和公式、不制造凝结。
- 下游 `src/core/tw/hydro/SurfaceDrainage.java` 的 D8/外表面仅有限几何，OPEN_UNKNOWN/DECLARED_OUTLET不是真实水头；`BasinStorage.java` 的 OBSERVED_RESEARCH_COMPONENT 是条件容积，不真实降水/渗漏/外供；`MarinePotential` 同样不能升格为真实海水。从上述链条尚无法取得真实外部空气/地表水进出量。此次不得伪造其消费者契约或将结果写回核心。
- 现有类无全局可变缓存，静态 P 为不可变 profile，旧 Initial/Result 自身 immutable、无实际世界状态写入。新研究应保持纯计算、常量有限批；无需新增 WorldKey 缓存、线程管理器或第二地理 owner。

## 2. 根因与备选路线
**已证实事实：** 旧 pilot 的下层干气质量不变，只增预设蒸发水汽；无来自真实邻区的流量。H0水仍 UNKNOWN。已有纬带风和陆性代理不能唯一推出 kg/s、对流混合尺度/气柱面、实际边界气温/含水量。未批准真实流速、日期、全局水平尺度。
A. 直接从诊断风/地点差推空气通量，或把原两个不邻接点当共享面，**拒绝**：质量/焓、几何尺度、供体与外部状态不可确定；且会错误把人工水容器当自然水源。
B. **推荐最小试验**——由同一旧 canonical Result 得到条件开放边界混合变换。指定外部进/出湿空气质量和进口组成/温度，出取旧供体；只更新下层质量/焓/温度与由库存导出的压力，其他字段完全不变。既有热力 v1 完整保留，无新热力集成器、无新地形，也不调用私有内核写生产。以实际旧16子步终态锚住，结果命名 CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT；不能续作权威第二天。该最小路线能单独检验边界收支，后续经批准再与唯一 `integrate/solveNodes` 可复用核做时步耦合。若更细研究整日16步开边界，可用相同正性和收支原则，但不得直接另写平行生产 owner。
C. 完整动力学、真实开放边界输运和相变联合求解，当前暂缓：需实际可辨识的边界/流向、合法空间尺度、足够可测的湿度与土水，以及热/位能/压力功；成本远高，不应早期超过当前范围。

## 3. 有界输入及公式
- 既有单位：所有仓量每水平平方米（kg/m²）、焓 J/m²、压力 Pa、温度 K，继承 canonical profile，面积=1m²；所有量显式标单位。入口量 I、出口量 O 均为非负、有限的**一次边界事件积分量**，不把自然风速/降雨率/时间步等同。可定义固定测试场景步长但本步不含新辐射、蒸发或热力积分，因此不是新的气候日历；不擅自公布实际 elapsed/time。
- 推荐整团湿空气：进口组成 q_i ∈ [0,1)，进口温度 T_i 明示且处于 warm profile 范围；旧低层质量 D,V，合计 M=D+V，旧湿比 q=V/M，旧温度 T。I=0 时确保明确零事件，不用缺值冒充零。O 必须 < M（禁止全量出尽），且真实代表性出量按旧供体组分，不允许当步新进空气直接被出脚重复使用。
- d_i=I(1−q_i), v_i=Iq_i；d_o=O(1−q), v_o=Oq。D'=D+d_i−d_o；V'=V+v_i−v_o。D'>0、V'≥0，全部有限；若正数下溢、未能表示非零更新或旧库存不足，明确拒绝/UNKNOWN，不夹零。旧上层 D_u,V_u、液水 S、床、皮肤温度与焓不改。
- 参考焓同旧 pilot：T_r=273.15 K，c_d=1005、c_v=1850 J/(kg·K)，L=2,500,000 J/kg；h_d(T)=c_d(T−T_r)，h_v(T)=L+c_v(T−T_r)。
- 入焓 H_in=d_i h_d(T_i)+v_i h_v(T_i)；出焓 H_out=d_o h_d(T)+v_o h_v(T)；**H'=H+H_in−H_out**，不可只以固定热容温差更新，也不可额外再加一次潜热。T'=T_r+[H'−L V']/(D'c_d+V'c_v)。稳定实现可用显热部分直接结算、然后重构 H'，仍需对照原焓账；零事件应尽量保持原位级结果。
- p_s'=p_top+g(D'+V'+D_u+V_u)，p_m'=p_top+g(D_u+V_u+(D'+V')/2)；不是每步重新套初始化等温气柱。应验证 Δp_s=g(I−O)，Δp_m=0.5g(I−O)，同 pe/旧压力限值。
- 按现有 WarmSaturationCapacity 对新 T−T_r、p_s'、D'、V' 检查严格 BELOW_MODEL_CAPACITY。达到、超过或数值不确定的边界拒绝，暴露相变这条真实待研线；不得把超出容量直接写成凝结/雨。入流温度/湿度是显式模型边界条件，不代表外部天气，不能用常量直接填实际空气数据。
- 逐项残差：R_d=(D'−D)−(d_i−d_o)；R_v=(V'−V)−(v_i−v_o)；R_water=[(S'+V'+V_u')−(S+V+V_u)]−(v_i−v_o)；R_H=(H'−H)−(H_in−H_out)。上层、皮肤与水库存必保持一致。参考焓是当前有限节点热力账，**非包括动能、位能、压缩功的全大气总能量守恒**。边界入/出账必须分别存，不能相互抵消隐瞒来源。无状态纯分支每次以同一合法父输入返回同一结果；不是持久化交易提交。未来有状态/多区必须采用已存在 epoch/唯一共享面/事务与防重放约束，不在此试验重复建设。

## 4. 可证伪最小实验及预注册
用原始两个实际 H0 的16步终态，只消耗两个地点，独立预备反例：
1. 零入零出，原状态保持（最好 bitwise），边界零账；纯出（O=0.5），q/T 保持数值精度内，压力下降 gO；同温同组成入或等量进出，T/q应稳定，等量 p 不变；低温干入和较湿温入使 q/T 方向符合质量/显热而非假定地表类别。
2. 真实双地点正例 I=1,O=0.5 kg/m²，T_i=292K，q_i=.008。压力增量 Δps=4.903325Pa、Δpm=2.4516625Pa，H_in=39071.676J/m²。基于已保存 canonical FINAL HEX TSV 的独立 Decimal80 计算（尚未执行新的 prototype）：高点 D'481.885599676398,V'2.91077826766437,T'291.71588194173085K,p_s'83326.82138550615Pa,H_out16876.12309938255；低点 D'491.714006841934,V'3.83323202507148,T'289.07080795444599K,p_s'85036.30274912128Pa,H_out17717.75856925247。
3. 负例：空/非 canonical Result、32/64或22m profile 冒充正式父、错误 source/身份（如指定了 owner）、额外坐标、NaN/Inf、负质量/非法q、吞吐表示不足/旧库存不足、纯汽替代湿空气、温压范围超限、接近过饱和/超饱和、错误单位（全局kg或别的面积不可冒充kg/m²）。失败不能签发部分通过。
4. 独立高精度 oracle 与原代码不共用实现；门限建议继承现有：质量残差≤1e−9 kg/m²，H残差≤max(1e−6,1e−10×相关绝对值和) J/m²，压力独立≤8ULP/必要时相对1e−12，温度≤1e−10 K（正常幅度）。原 v1 0、1m/22m结果 byte invariant，反复、正反顺序及线程只读同输入一致；未跑则 UNVERIFIED。若原型纯隔离，先执行隔离测试与父版最相关回放；进入真实源码候选须完整既有47+28与冻结地理、双种子和独审，不在本轮声称已经跑全回归或 Minecraft FULL。
5. 输出须绑定父源 SHA、真实 source/revision、唯一条件案例和物理输入；记录导入/出干气、水汽、显潜焓、压力及失败原因。不得直接将原 H0 UNKNOWN 改为已知自然水；不得用测试 TSV 在生产/研究 owner 中作为运行态数据源。TSV 只是独立数值对照，真实代码入口 sample/initialize/step 重新得到父 Result。

## 5. 未来正式升级需要明确批准的边界
本轮只做受控输入条件开放边界研究。后续自然输运要求：确定唯一物理 XZ 面积/几何/相邻面拓扑、合法时空映射、边界热力/蒸汽库存，以及边界外供应/输出；共享面输运按总kg/J一次两方异号、转各自面积，禁止按查询窗口重复结算。相变要求选择明确压强/温度/悬浮凝结物质量/能量及潜热闭合：释放潜热改变温度，改变容量，不能把初始超容量差直接当雨量。需要受控求根/有界判据、明确冰/液相域及降雨移除/地表库存的独一所有权和质量、焓去向；当前0–35°C容量诊断不能外推冰/雪。地形、水文、生态材料、全世界天气和存档不得因隔离试验改变。大范围时空/物理规则及正式整合须单独用户批准；保留HOLD。

## 6. 科学一手依据（只采用原理，不复制地球参数）
- ECMWF Technical Memorandum 849, Malardel 等，*Dry mass versus total mass conservation in the IFS* (2019)，明确考虑总水的源汇和干气质量守恒区别：https://www.ecmwf.int/en/elibrary/81081-dry-mass-versus-total-mass-conservation-ifs 。
- ECMWF Bechtold, *Atmospheric thermodynamics*，湿空气焓及湿度变量、饱和/相变：https://www.ecmwf.int/en/elibrary/79886-atmospheric-thermodynamics ；原文 https://www.ecmwf.int/sites/default/files/elibrary/2015/16954-atmospheric-thermodynamics.pdf 。当前受控固定参考焓模型与真实完整大气能量有区别。
- NSF/NCAR CAM6 Scientific Guide, §4 Dynamics、§5 Model Physics，携带湿/干质量对应 tracer、守恒输运、压力与质量关系：https://acomstaff.acom.ucar.edu/tilmes/CAM_docs/doc/build/html/cam6_scientific_guide/chapter3.html 和 https://acomstaff.acom.ucar.edu/tilmes/CAM_docs/doc/build/html/cam6_scientific_guide/chapter4.html 。借鉴通量一次结算原则，不引入GCM、地球纬度/季节假设，不把全能量守恒宣称扩大到本低层焓模型。

**决定：** 建议B。最先验证有边界的、可证伪的受控湿空气输运账；已有蒸发/暖容量原理复用。真实自然气候未达到；不存在本轮可据此重打全项目分数或宣布正式发布。

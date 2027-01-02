# TerraWeave A′ Phase03 / OB3：有限悬浮液移出及人工地表接收账（设计冻结，研究 HOLD）

**授权边界：** 仅研究显式一次有限悬浮液转移、同柱人工接收仓的液水及参考焓收支。不修改父源码、OB1、OB2、正式主线、协议、世界或存档。不发布真实降雨/雨率、实际云、实际地表水、空气流动、世界时间或完整机械能。以下是 G2–G4 合同，原型与独立审查者实际复测，不把设计本身称通过。

## G2 真实源链与权威
- 实核 S2b3d.2a 冻结 source-lock.json SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3（105 Java、43 fixture、456 class）。历史完整门禁、正式版本保持。
- AirReferenceScope.sample → SurfaceContract.samplePriors → TectonicContext/MacroGrid4 → InitialSurfaceH0.generate。真实 H0 bed 与 WaterCandidate UNKNOWN 分离。两个 canonical 地点 (20864,-9600)/(21888,-9600) 相距1024格，各自独立1m²研究柱，不能假称相接/自然水源。
- pilot-root/payload/src/research/tw/climate/LocalThermalPilot.java SHA256 813049882fb22fe20448d4f55678942737db99c6d9873686fa6e480b51136625。Scope.step 私有签发16步canonical Result；State含人工地表自由水S、皮肤T_g/参考焓H_g、水深、上层库存及空气状态。capacitySkin(P,S)=C_sub+Sc_l，其中 C_sub=2,000,000 J/(m²K)，H_g=(C_sub+Sc_l)(T_g−273.15)。该库存是**有限人工容器条件收据**，不是 H0 自然水权威；公开State不足以授权输出。
- OB1 OpenBoundaryExperiment.java SHA256 024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45，只改变低层空气质量/参考焓/支持压力，不改变 ground/upper。其拒绝态无值，不得用拒绝态或复制混合机制。
- OB2 WarmCondensationExperiment.java 实核 SHA256 4f1c988603dd50e99a1c0badb1888d169e476f39f202ea07b47243d1c37a1d24，路径 phase03-condensation-study/experiment/src/tw/experiment/。Scope.prepare(Column[, OB1.Request]) 内部持有真实OB1及canonical私有parent；cool(Input,Q) 同owner签发合法Result（公开State仅诊断），给出低层 D、汽 v、悬浮液 l、T_a、p_s、p_m、H_a、Phase=UNSATURATED/SATURATED_LIQUID。OB2固定总水与压力，只做参考焓冷却；原上层与地表不动。Ha=(D c_pd+v c_pv+l c_l)(T_a−T_ref)+L_ref v。
- 唯一 WarmSaturationCapacity.assess 调用旧 ZonalForcing 饱和容量核；暖区0–35°C、50–110kPa，模型相对容量不是气象观测。完全悬浮液假设其重量都由空气支持，移出后从剩余库存重算支持压力而非重设等温高度。
- SurfaceDrainage/BasinStorage/MarinePotential 未有真实降水、水文流向与储量证据；绝不能将人工新库存写回 H0、WaterCandidate、旧几何/水面或自然边界。OB3无新生产调用者/缓存/线程状态。

## G3 根因与路线比较
关键缺口：OB2的暖液只是空气内质量库存，不是真实雨。把全部凝液直接送 H0 会伪造降落路径、速率、再蒸发及地表 sink。只扣液不扣其焓，或仍保留完全悬浮时的压力，又会破坏基础收支。
- **采用 A：显式有限机械移出 + 条件人工仓接收，必要时标待再平衡。** r是明示条件量，不来自自然降雨机制。保留气温/汽库存，移液携带自身液态参考焓，支持压力下降；如果依旧有悬浮液但新汽低于容量，明确记录非平衡机械中间态。接收仓只用同柱 canonical tank 的原液水与皮肤焓，明示绝热完全混合（二库间之外无额外热、功），得到条件新皮肤温度诊断。可独立证伪、不修改OB2或生产，不给实际水权威。
- B：移出后再次求暖相平衡，更接近平衡假设，但旧OB2仅接原无悬浮液、定压冷却输入，不合法接受已液化且变压的状态。此处重复平衡器会引入第二套求解机制，潜热易双算。未来获批准后渐进提取共享求解核、支持变压及初始有液，再从目前记录的机械中间态进入独立相变步骤；不在本次偷偷扩张。
- 拒绝 C：将全部液称雨，直接更新真实地表、高程或海湖。真实降水需要滴径/速度、流场、下落沿途再蒸发、压力功与位能、合法时间尺度等当前缺失资料。

## G4 冻结输入与数学合同
均以同一 canonical profile 1m²水平面积；库存/r kg/m²，H J/m²，温度K，压力Pa。T_ref=273.15K、c_pd=1005、c_pv=1850、c_l=4180 J/(kg·K)，L_ref=2,500,000J/kg、g=9.80665m/s²、p_top=26000Pa。热容等取原profile，T_ref保持同一 frozen reference，不改物理尺度。

**最小API语义**：隔离 Scope.bind(AirReferenceScope, CandidateRevision) 自己持有 OB2 Scope；prepare(Column,Q[,OB1.Request]) 调原 prepare+cool，只在合法OB2接受态签发私有 Input，保留原私有Result、真实canonical parent、实际H0源引用；UNKNOWN不得回退为canonical默认值。Scope.transfer(Input,OptionalDouble r) 校验同Scope、真实源样本、Column/revision/登记profile及16步来源。私有签发Result含Optional状态及账本，异常/域外不得产数值。公开State或OB3结果不作为 donor。作者API命名可调整但不改变约束。

### 1. 物料与表示边界
- r缺值→UNKNOWN_INPUT；负值、NaN/Inf、缺对象、foreign token按旧契约非法拒绝；r>l→UNKNOWN_MODEL_LIMIT。原无液 r>0 必拒。r=0 合法，原OB2/ground的数值、相态逐位保留，不制造数值变化；正r只允许真实已签发 SATURATED_LIQUID 且 l>0。
- r>0 时 l'=l−r 真实减少且≥0；输入全量 r==l 必产生exact0，未全量但剩余正量不可表示则拒绝；S'必须真实大于S。不能以容差放大允许库存。E>0 finite normal，必须真实降低空气H、增加ground H。两个压力都必须可表示地严格降低，不能吞掉小量；p_s'∈[50,110]kPa、p_s'>p_m'>p_top+g(D_u+V_u)。所有出入账逐侧可表示。
- 原人工容器允许此受控小r（已由真实有限l约束），不假定实际土壤或河湖可接收任意水，不能算真实淹没。混合前后皆在合法暖域，实际H0水状态始终UNKNOWN。

### 2. 机械移出 + 参考焓传输
设 D、v、l、T_a、H_a 为合法OB2 donor；S、T_g、H_g 为同一OB2 canonical parent 人工地表；D_u,V_u为不变上层干/汽质量。
- 气相与机械中间态：D'=D、v'=v、T_a'=T_a（**不重新求平衡**），l'=l−r。液态参考焓 h_l=c_l(T_a−T_ref)，E_transfer=r h_l。H_a'=(D c_pd+v c_pv+l'c_l)(T_a−T_ref)+L_ref v。独立核 H_a'≈H_a−E_transfer。凝结潜热已经在OB2中结清，**不另加 L_ref*r**，也不得误按汽焓或 receiver 温度。
- 支持压力：p_low_top=p_top+g(D_u+V_u)；p_s'=p_low_top+g(D+(v+l'))；p_m'=p_low_top+0.5g(D+(v+l'))。核 p_s'−p_s≈−gr、p_m'−p_m≈−gr/2。接收地表水不再计为气柱质量；不重锚等温高度，不虚称动力压缩功。r=0复制原p。
- 人工地表接收：S'=S+r，H_g'=H_g+E_transfer，C_g'=C_sub+c_l*S'，T_g'=T_ref+H_g'/C_g'。先核原 H_g≈(C_sub+Sc_l)(T_g−T_ref)，新温度重算焓应与Ha/Hg传输账闭合。T_g'位于原T_g和到达液T_a的闭区间；同温时可不变。此为同柱人工容器在**条件完全绝热混合**假设下的诊断；不是自然陆面温度、不是土壤/水面动力。H0原始WaterCandidate UNKNOWN不动，不签发新增实际水头。
- 逐项余额：R_d=D'−D；R_v=v'−v；R_l=(l'−l)+r；R_S=(S'−S)−r；R_water=R_v+R_l+R_S，或用总(v'+l'+S')−旧独立核；R_a=(H_a'−H_a)+E；R_g=(H_g'−H_g)−E；R_joint=(H_a'−H_a)+(H_g'−H_g)；R_ps=(p_s'−p_s)+gr、R_pm=(p_m'−p_m)+gr/2。不能只看联合余额，两个分别账防止共同吞没转移；上层与父值不变。无真实外部热/水额外量，无 gΔz/落滴动能、压力功及路径传热。
- Phase：用同一 WarmSaturationCapacity.assess(T_a−T_ref,p_s',D,totalVapor=v) 实际判断。T/D固定，支持压力下降则sat容量增加，旧v通常严格 BELOW；若 l'=0且BELOW签发 VAPOUR_ONLY_UNDERSATURATED（或语义等价）；若 l'>0且BELOW签发 RELAXATION_REQUIRED（明确未平衡机械中间态）而不是 SATURATED_LIQUID。AT/ABOVE/模型不可用则UNKNOWN，不擅自夹逼、蒸发或降雨。零事件保留原相位。该研究从不伪造自然平衡天气。
- 同一token重复操作是纯函数分支，同r同值、不同r均从原parent出发，绝无持久化库存或隐式accumulator，绝不将OB3输出再次喂入扣仓。真实事务提交与防重放需未来另行设计，此处不建缓存/管理器。状态含父签发证据、冻结r与各余额，标条件机械移出而非自然降水。

## G6 预注册独立数值对照（尚非新代码运行）
从原 OB2 独立实测 phase03-condensation-study/review/evidence/ea-forward.stdout 读取 canonical Q=10,000,000 J/m² 的 PARENT/STATE 精确十六进制浮点，用 Decimal90 计算下面独立对照；原型须重新通过真实 H0→canonical→OB2 私有接受态入口，不能读取TSV作为运行态。两点Q为人工能量冲量，非日尺度。

| 地点/量 | 余液 kg/m² | p_s' Pa | p_m' Pa | E J/m² | H_a' J/m² | S' kg/m² | H_g' J/m² | T_g' K | 新cap−v kg/m² |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 高，r=.25 | .293530990670171 | 83319.466398006150 | 80946.029691873581 | 938.532657568396 | 6345152.0488806441 | .250000000000 | 47489000.2650921988 | 296.882100110238 | .000070057153610 |
| 低，r=.25 | .994596205590567 | 85028.947761621280 | 82602.796090353721 | 2242.874661771244 | 7540012.0425795711 | 999.386000000000 | 108125667.7513290473 | 290.653331780325 | .000075150046576 |
| 高，全部r=.543530990670171 | 0 | 83316.587842316494 | 80944.590414028753 | 2040.486340577836 | 6344050.0951976346 | .543530990670 | 47490102.2187752082 | 296.868107818711 | .000152318240298 |
| 低，全部r=1.244596205590567 | 0 | 85019.194104741725 | 82597.919261913944 | 11165.893174622866 | 7531089.0240667195 | 1000.380596205591 | 108134590.7698418989 | 290.643003444687 | .000374169135249 |

部分移出两点必为非平衡，完整移出准确零液且未饱和。高原人工仓干、低约999.136kg/m²；到达液 T_a 近274.048/275.296K，均低于皮肤，所以条件混合地表降温；不是自然天气。不因高人工容器从0获得液或低超过1000就推断实际地表水、生态、海湖或溢流。

**必要实际测试（尚未执行）**：
- 真实 canonical 两锚、可选已合法签发OB1的接受锚（必须由OB2自有Scope产生）。Q=0/4e6的无液态r=0保留所有值、正r拒绝；Q=10e6两锚r=0保留暖饱和、.25/半量/全量转移。全量使用父精确l浮点（不是示例截断小数），余液exact0。nextUp(l)超库存拒绝，near-full不钳零或必须因真实表示不足拒绝。
- 空/负/NaN/Inf/缺对象/错误owner/source、伪造公开State、OB2拒绝态(15MJ)、非法冷却或缺值均不能产生受控收据；极小r导致液减、接收增、焓两侧传递或支撑压力两侧减之一不表示则拒绝。容量不确定/域外不能假称平衡。
- 独立 oracle 必须识别潜热双算、把汽相一起扣、重复加入液、仍用原支撑压力、用 receiver 温度算 donor 焓、地表未增加焓、输出平衡有液等反例。
- 属性：r增大则余液下降、人工水增、E增、支持压力降；T_a/D/v逐值保持；混合温度在源/接收温度范围；新 H0水证仍未知。反序、正逆及 ea/da 四模式和并发同输入一致，无累积、原 OB2/OB1/canonical均不变。
- 数值门：正常域质量残差≤max(1e−9 kg/m²,64 ULP相关库存)，参考焓各侧及总 ≤max(1e−6,1e−10×相关绝对值和) J/m²；压力独立≤8ULP（差额核至少1e−8Pa）。容差不可豁免实际可表示要求；独立Decimal80+比较正常 T_g'≤1e−10K，库存≤1e−10kg/m²、压≤8ULP、焓≤1e−6J/m²。实际保留父及OB1/OB2锁，定向复跑必要父源入口；全47/28、双种子真实生成、Minecraft FULL/NBT/性能未测则如实标记，仍HOLD。

## 科学一手依据及界限
- ECMWF Forecast User Guide *Stratiform cloud processes and precipitation*：独立云液与降水类别、下落过程可能生长/再蒸发、风速及落速共同决定落向：https://confluence.ecmwf.int/spaces/FUG/pages/673550508/Section%2B2A.1.5.3%2BStratiform%2Bcloud%2Bprocesses%2Band%2Bprecipitation 。当前不求自然落速与雨。
- DWD ICON Model Tutorial 2024 §3.8 *Cloud microphysics*，区分cloud water/rain water、等压焓/等容内能及相平衡：https://www.dwd.de/DE/leistungen/nwv_icon_tutorial/pdf_einzelbaende/icon_tutorial2024.pdf?__blob=publicationFile&v=3#page=109 。DWD Seifert 2018 ICON Microphysics §Saturation Adjustment 强调输运后可能不平衡，再由专门调整保证热力平衡：https://downloado.dwd.de/pub/DWD/Forschung_und_Entwicklung/ICON_Training_2018/Talks/ICONTraining2018_Microphysics_Seifert.pdf#page=4 。借鉴分步账，不套用其地球微物理系数。
- UCAR *Regional energy and water budget of a precipitating atmosphere over ocean*（原研究摘要）水相、空气质量与水边界焓运输均影响能量预算：https://impacts.ucar.edu/en/publications/regional-energy-and-water-budget-of-a-precipitating-atmosphere-ov/ 。ECMWF IFS CY47R1 Part IV §12 p.209 区分水/地表通量、湿静能和机械动能：https://www.ecmwf.int/sites/default/files/elibrary/2020/81189-ifs-documentation-cy47r1-part-iv-physical-processes_1.pdf#page=209 。本试验仅参考焓/质量账，无自然路径、机械功、位能与完整大气能量。

**设计冻结：** 选A，有限机械中间态与原人工接收仓条件混合；真实H0水仍未知。未来获准后以唯一共享暖相求解核承接新压力及残余液，不能在本轮重写第二平衡器。自然气候、水文、全局尺度及Minecraft接入需另行实测和授权。本轮既不发布正式版本，也不宣称形态美观或全项目评分变化。


# TerraWeave A′ Phase03 RFC：有限、守恒的热力边界
状态：待负责人批准重大物理模型设计。只读研究，未写候选源码。
父：S2b3d.1b 源锁 b3b1dc2ccacbdb899cfbcc938a79e95b3f1756493966899c7a70589e0457be8b。
## 已有事实与缺口
- ZonalForcing 新的唯一日均TOA W/m²查询；24个局地季相槽不等同全球日期或游戏tick。
- H0真实几何、694有限支撑点、37新位置、3旧WIDE复用。BudgetA2Consumer 的几何陆性代理不是液态水证据。
- InitialSurfaceH0一律 WaterState.UNKNOWN。SurfaceContract.WaterCandidate的公开候选类型并不是实际水量生产者。MarinePotential为条件无限水头声明；BasinStorage.solveAssumed仅ASSUMED_TEST。AirReferenceScope.Reference实际空面/空气位置均空；ConditionalDryReferenceAtmosphere仅标准参考，WarmSaturationCapacity.AssumedParcel仅显式试验汽包容量。
- 同TOA并不决定净吸收：假设TOA300、透射0.7、反照率0.15或0.60，表面吸收178.5或84 W/m²。热容量、深层热交换与潜热未知时气温更无法确定。相同T而气柱质量8500/10300 kg/m²，在g9.81 m/s²和同上边界p时压差17,658 Pa。不能把纬带EBM、几何H0、归一风或干参考当实际物理气候。
## 三条路线比较
A 按旧经验气候代理直接赋实际T/p：便宜但不可辨识、无法守恒，拒绝。B 有限双储热、单气柱质量、边界库存、明确水状态：复杂度与真实机制平衡，推荐。C 完整三维GCM、全域动力与细水土生态：当前缺边界且成本不适合，暂不采。
## 推荐B的拆分与物理依赖
1. 世界气候配置声明唯一时空单位：水平、垂直有效米/格分离（不改变现有游戏几何X/Z、绝对Y）；日/年/季槽映射，气候版本、面积m²、步长秒、重力与顶界压强。模型选择显式版本和用户批准，不隐式把游戏tick当物理秒。数值范围先做带单位敏感性研究。
2. 实际表面owner：唯一权威Bed+有限水库存/排水/外界入出量，发放真实模型WET/DRY而非地貌标签；不能把现有MarinePotential直接升格。水、雪/冰、裸岩/土等表层性质来源分开；缺证保持UNKNOWN。有限试验可先明确边界/初值，有水库存只在合法范围发布，不外推。
3. 太阳TOA唯一源→表面/空气/上层吸收与反射账，长波同源。双储热：Cs dTs/dt=Rs-H-G-L；Ca dTa/dt=Ra+H+Ftransport。H=Ksa(Ts-Ta)共享面只算一次、两侧异号。Cs为物性/厚度产生J/(m² K)，Ca由同气柱里的最低有效层质量和cp求得。整柱不等于2m层；皮肤温度不是2m气温。实际湿面不允许把潜热默认为0。
4. 质量坐标：p_s=p_top+g Σ(Mdry+Mv+悬浮凝结物)/A。仅在静力、悬浮载荷确有有效支撑、单位一致的模型假设下用此式；雨水离柱时只结算一次，不能同时计在地面/大气。独立干气和水库存，干气通量守恒，气水变化改变p；不靠补偿干气硬固定总压。实际低层温度、压力和q数据齐备前，发布UNKNOWN。
5. 以冻结时步状态解决循环：先明确初始水状态/外部储库及库存与边界，步骤n的表面+空气→辐射与热→压力/水汽与水通量→守恒结算→n+1。任何矛盾或缺数据停止。不把模型初始条件冒充外部观测；合法配置和完整有限账内模型结果可以是MODEL_SOLVED。
## 验收
- 条件研究：显式干边界零潜热，隐式双节点解析交叉；对称换热等量异号、能量/质量收支、非负库存、同内外部通量不重复；静力等温/已知层结解析、质量映射与闸门。测试极小步长、过大步长、异常/NaN、缺值、跨WorldKey、源版本、绝对坐标、时步和面积/单位；有界周期收敛和半步长差，超预算返回UNKNOWN。
- 实际有限域：同H0、不同批准配置可明确产生不同模型输出但不冒充实测。先证明实际初始表面/水库存owner与压力质量账的来源，随后耦合温压与水汽；缺一不得宣真实。
- 只用两目标做早期辨识，保留独立种子及原103源码/443类/47旧门/28回归；未来地理规则变更经负责人批准并建立单独新基线。先研究、独审、HOLD，再接Minecraft。
## 一手依据（物理原理，不复制地球气象）
- ECMWF IFS CY49R1 Part IV §3.6 地表能量及低层表面界面：https://www.ecmwf.int/sites/default/files/elibrary/112024/81626-ifs-documentation-cy49r1-part-iv-physical-processes.pdf
- ECMWF Malardel等(2019) TM849 dry/total mass conservation，https://www.ecmwf.int/sites/default/files/elibrary/2019/19114-dry-mass-versus-total-mass-conservation-ifs.pdf
- ECMWF Bechtold(2015) Atmospheric Thermodynamics：https://www.ecmwf.int/sites/default/files/elibrary/2015/16954-atmospheric-thermodynamics.pdf
- NCAR CAM6 scientific guide Dynamics，质量坐标与热力闭合：https://acomstaff.acom.ucar.edu/tilmes/CAM_docs/doc/build/html/cam6_scientific_guide/chapter3.html
- North(1975) 能量平衡模型及扩散热运输原论文：https://www.meteo.mcgill.ca/~tremblay/Courses/ATOC530/North.JAtmSci.1975.pdf
重要原则：不新增平行地理owner，不把仅理论公式当实际天气，不以条件测试代替真实模型，不重复历史干参考变体。所有有效新代码须具备明确下一步可接入真实权威的路径。

## 细化数值与不变量（独立审查补充）
- p_top对应有限几何高度时必须正且由配置唯一给定；真空0只在无限顶/质量坐标明确极限适用。共同边界层位在实际物理坐标，不从Minecraft maxY硬取。初始分层hypsometric按已批准Tv剖面或解析等温得到质量差Δp A/g，再从q拆分干/水，后续不每次重套锚。2m处压力依赖采样点上方质量/垂向Tv，而不是地面p直接复制。
- 相邻柱水平投影面积 A=(pitch_blocks×m_per_block_XZ)^2；不以坡面实际面积代替柱底。相互交换先算总J/kg，双方异号，各除本柱面积；共享面只算一次，不随查询窗口或线程变化。
- 闭合两储热节点，D=T_s−T_a，解析 D(t)=D(0)exp[−K(1/Cs+1/Ca)t]，后向欧拉 D'/D=1/[1+KΔt(1/Cs+1/Ca)]；总 CsTs+CaTa 守恒。正容量和非负交换系数，隐式有限小系统；测试过大步长拒绝或稳定而有明确误差，不钳制假解。
- 正常域压力独立高精度oracle建议≤8 ULP或相对1e−12，hypsometric解析相对≤1e−10，极薄层/表示极限明确UNKNOWN不夹零。热收支残差≤max(1e−6 J/m²,1e−10×账项绝对值之和,可解释ULP误差)；温度步长减半差目标≤0.1K仅为离散误差门，而非实际气候误差。
- 同一假设水汽量改变RH而固定T/p，证明容量不是水汽库存；凝结/蒸发/降水必须对应干气、水和能量账，液/冰相模型不能用现有0–35°C暖容量函数冒充。
- DRY仅无地面积水，并不意味着土壤或空气绝对干燥。第一条可验证真模型路径：固定有限空间、明确初始地表水和物料库存、外部水/能量/气柱边界（由批准模型参数声明），产生真实有限域时步结算；而非不断制造条件干参考变体。
- 参考：Lauritzen et al. 2018 JAMES DOI 10.1029/2017MS001257 https://www2.cesm.ucar.edu/publications/papers/Lauritzen_et_al-2018-Journal_of_Advances_in_Modeling_Earth_Systems.pdf；North & Coakley 1979 DOI 10.1175/1520-0469(1979)036<1189:DBSAMA>2.0.CO;2，陆海季节热惯量；Manabe & Wetherald 1967 DOI 10.1175/1520-0469(1967)024<0241:TEOTAW>2.0.CO;2 湿度辐射边界；仅作为科学原理。

## 独立终审纠正与实施范围（必须继承）
- 双节点方程只在固定物料质量、热容量不变时直接使用。质量变化时不得以 Cs dTs 或 Ca dTa 当完整能量守恒：采用E_s/E_a储热或基准焓状态，明确进入/离开质量的显热及潜热（d(CT)/dt包括T·dC/dt）；每种相变/输移只记一次且两侧对账。湿面若蒸发则从表面扣能、水库存扣质量并向空气加水/焓；不允许重复记账。
- 优先批准一个明确有限域的 PilotProfile-v1：SI面积/高度/秒、当地日长度、重力、顶压、初始干空气/水汽库存、基底物性、显式外界热/质量边界、合法有限地表水初始化。用于受控实际H0地点，干控制初始地表积水0（并不自动意味着湿度=0）；湿试点给床以上有限初始水量，不能由WIDE/MarinePotential推断。边界是人工定义封闭研究或明确外通量，并非现实观测。
- 首个目标是同一真实有限owner签发合法t0状态，经一个有界时步能量/质量守恒产生 MODEL_SOLVED_PILOT；非全世界、非2m、非真实天气观测。需要暖湿参数和实际库存或显式物理转移强迫；不得无模型地默认蒸发为0。无权威的调用参数仍只可ASSUMED_TEST。先形成这一条真正能算、能证伪、能回归的线路，而不是再生产一堆孤立的干参考模型。
- 未获全局物理尺度、输运、最终Hn等重大方案批准前，不改变原版世界几何/存档/主工程；不得将研究pilot移植到全服。
- 现有GoldMarineWindFunnelProbe及H0ClimateSupportProbe位于src/verification，不允许由生产或research导入测试类。若未来必须使用其共同数学，最小提取真正权威函数并保留旧CLI逐位回归，避免读取测试TSV作为运行数据。

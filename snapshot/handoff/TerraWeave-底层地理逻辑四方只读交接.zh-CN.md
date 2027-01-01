# TerraWeave A′底层地理逻辑｜四方只读工程交接

## 1. 范围和真实版本

本文用于共同研发、独立审查及跨AI接手。只总结已经锁定的源码职责、数据依赖、固定阶段契约、验证事实和未完成项；不包含源码正文、真实源码压缩包、私人路径、凭据或远程写入授权。以下均为冻结研究包的相对项目路径；需要源码或复现输入时由主工程授权持有者提供，不自动上传/下载私有源或修改共同工程。

目标环境：Minecraft 1.21.1、NeoForge、Java21。目前A′是独立Java21研究核心，不是完成了Minecraft区块、材质和客户端适配的可安装模组。不得把原完整R11/R12旧模组与A′研究核心混作已集成系统。

|版本|身份及状态|
|---|---|
|A′47-Q1共同Git基线|02d90ae61cdd623514692485db580074fa76ade3；精确bundle SHA256 a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd；旧锁94源、417类、43fixture。统一Checkpoint协议，Unix默认及可选Windows步骤相分离。保持回滚。|
|S2b3a标签输移/P3|独立验证overlay，同一有限真实H0/有条件海根/旧方向，标签守恒及来源owner生命周期；不替代共同Git。|
|S2b3b.1暖容量P2|主包SHA5b3f87db8bcd4e9cbaaccd006b4fa3cd455a40cf62d3c983bebdcdab78fffe14；97源(36core/8research/53verification)、427类、43fixture。实际核ZIP 358成员CRC及本地97源byte一致。Codex暖数值专项95/100债5，独立地理90/100债10，非整个TW。P2已闭合，不再为分数改核。|
|S2b3c.1最新冻结候选|SHAea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6；99源(36core/9research/54verification)、433类、43fixture。实际读取CRC 382成员，原97源码逐byte同，唯一新增2源。作者全入口真实111.399s，待独立复评，仍HOLD；未生成实际空气温度、压力或游戏地形。|

本交接实核冻结源码角色和路径、包身份、已有证据记录。没有重新执行Java、NeoForge或游戏，不将最新作者执行冒称成独立复跑。

## 2. 统一地理因果链（不要求僵化线性执行）

完整WorldKey/种子、配置/坐标/尺度
→ 构造几何、板块运动及静态/漂移大陆背景
→ 软板块对、晚期壳性、热点及海洋构造代理
→ 均衡基底、名义沉积形变、宏观地貌/火山
→ 唯一公共宏高度先验→ H0初始连续自然实体面
→ 同H0的气候几何支撑、纬带/罗斯贝/双季风向代理
→ 同H0的有限排水拓扑、条件盆地容量、候选海根连通
→ 条件空气参考位置、显式标签水汽和暖容量研究（真实温压、湿源仍未知）
→ 未来真实空气状态、真实水量/水文
→ 未来岩石风化、活动土层、坡面输移、河流输沙、统一物料收支与Hn
→ 下一epoch对Hn重新结算必要气候/水文
→ 未来真实土壤与根区、潜在生态/植被计划
→ 方块材质、Minecraft服务端区块适配、真实BlockState、近远景一致输出。

现有独立LandResidual守恒核心可复用到未来S3，尚未接入真实H0岩性/活动层和水文。它目前不是H0变化来源。地质用纯纬带降水背景代理参与特定火山类型；不得让局地气候、降雨、水汽或生态在同轮反馈地质，不得同时各自修改相同高度。未来允许有界的明确下一epoch反馈，变动上游后重新计算下游，保旧snapshot不可变。

## 3. 统一身份、坐标、尺度、状态

- WorldKey完整字段：identity、seed、dimension、rules，不能只用seed进行缓存、结果或收据身份。Macro样本有source stage/version、完整WorldKey、绝对Point；H0 CandidateRevision另含VerticalProfile、producerVersion、epoch。世界、配置、datum、坐标、epoch或生成源不同一律拒绝混用。
- VerticalProfile是真正的坐标配置契约。当前研究[-64,320)，sea参考63，maxBlockYExclusive上界不能当内部采样。传统地质内部sea=63只是限定旧模型datum。WaterCandidate状态独立于BedCandidate，海平面不是实际水。
- UNKNOWN是缺来源/边界/状态，不可默认0、DRY、普通草地、无海。已知零需有显式证据；NOT_APPLICABLE与未知区分。MODEL_ASSUMED、PROVISIONAL、CONDITIONAL仅为研究条件值，不转实际状态。UNRESOLVED用于消费缺必要来源的结果，不能补0伪造可运行值。公开可构造record不等于已验证权威，生产者及其真实作用域来源证明才是事实。
- X/Z为绝对世界格，现宏构造水平model坐标=2×世界格（0.5世界格/model unit），既有near-quarter映射由TectonicContext统一。负坐标采用正确floor/half-open，不截断除法。公开绝对世界范围±30,000,000、model ±60,000,000；有限研究batch 16384、contact 2048，不代表NeoForge区块配置。专用内部halo不可转公开查询权限。
- 宏高网格4 model=2世界格；局地/父/planetary支撑256/512/1024 model=128/256/512世界格。根海Patch unit pitch真实单位格、不同分辨率不可冒充物理面。
- Y是绝对世界格连续顶面，不能乘水平model变换。原macro cap、H0、终端Hn、床、水头、顶部方块索引、空气位置是不同量。床顶等于profile最低边界表示无实体，不是水或空气采样面。
- 面积/体积在LandResidual/BasinStorage为world格²/world格³。标签kg、有效物理m²通过显式比例转换；将来几何体积转m³须s³一次，物理质量须说明密度。构造速度/年龄/壳性/名义km厚度浮力是旧研究代理，不是现实cm/年或真实岩石库存。
- 现s=1/12/16/22有效米每世界格只是显式候选，不是最终比例，不宣称现实一MC格=16m。1水平model unit=s/2有效m，Y直接s。必须统一有效空间度量；纬带16000 model=8000世界格，s16相当128km只说明模型压缩，并非真实地球纬度距离。时间也未统一物理演化参数：板块漂移代理非已知年代；LandResidual Alpha无量纲，iteration非秒/年；气候±1是背景季相位；标签600/6000秒及8m/s为假设场景，不自动换成游戏tick或季节时长。

## 4. 真实地质、宏观地貌源地图

冻结真实core地质路径前缀：payload/src/core/tw/geo/。以下为实际源码实核职责，不复制实现。

|真实文件|当前角色|
|---|---|
|TectonicContext.java|公共唯一坐标映射和WorldKey对象；sample、motion、contact、continental、prepair、pairCrust、lateCrust、rawMacro、macroHeight等真实入口；调用/批量或自有单线程Session。软近邻距离非真实断层、无近邻候选非没有现实地质接触。|
|PlateGeometry.java|确定性的空间变形、细/宏/微板候选、硬winner与软影响框架，MACRO/MICRO为站点家庭，不是大陆/海洋岩石。|
|PlateMotion.java、PairTracking.java|根据硬板身份取得旧旋转轴/速度代理，相邻板对相对运动投影/局部跟踪；近阈值缺证不是无构造；只有满足模型局部认证的接触才有相应开合剪切结果，不推真实俯冲类型。|
|ContinentalField.java|确定性静态大陆lobe/core/母格来源与候选窗口。raw主场与legacyGap、secondary辅助严格分开，后二者可能在裁剪边界跳变，不是实际第二大陆或物理距离，不得插值/求导后用作高程/岩性驱动。|
|CrustBackground.java|同源板运动与有效候选贡献合成漂移prepair背景。未知活跃源不填零。|
|PairCrust.java、RidgeAge.java、LegacySuture.java|prepair+板对真实支持合成碰撞/弧/洋区构造代理；单板不作用和缺证区分。RidgeAge同槽及已有ridge支持给旧年龄proxy，LegacySuture给缝合代理。|
|LateCrust.java、HotspotSource.java、OceanLip.java|晚期壳性、大火成岩省/LIP及被动微陆块代理。热点来源窗唯一Scratch所有权，OceanLip消费规则不自建第二cache；不同可见火山/海岛/LIP半径不可机械强合。|
|HotspotThermal.java、VolcanicSources.java、VolcanicMemo.java、VolcanoBounds.java、VolcanicRelief.java、VolcanicCore.java|热点热隆升/可见火山、弧/岛体描述、候选AABB、可见点精确支持、内部guarded中心与底部修正。guarded中心排除指定可见火山贡献，仅有特定旧用途；不能拿来当完整公共宏高或气候高程。memo是有界加速，不决定权威。|
|IsostaticBase.java|同一pair+late+年龄代理导出均衡基底、名义密度、厚度、浮力、洋区热、海架及pre-sed基底。此处旧geology模型密度和标度并非已校准真实岩石参数或库存。|
|SedimentBase.java|基底、构造形变及名义旧沉积下沉/区域proxy，返回afterSagY。不是实际河流粒径或物料守恒；不能把sed代理当实际S3可搬运物质。|
|ElevationSources.java|一次取得同一真实pair、late、基底、沉积、火山热等前置支持，供NonVolcanicMacro；不是第二高度生成器。|
|NonVolcanicMacro.java|同源宏观基底、山脉/褶皱/丘陵/盆岭/海沟等几何成分。保留热背景，明确排除指定可见火山；内部guarded未cap中心限定使用。|
|MacroHeight.java|统一消费NonVolcanic几何、可见火山和弧、guarded中心修正，产true raw macro及旧cap。旧[-56,444]仅原先验域，不是最终世界相对山高。|
|MacroGrid4.java|公共唯一宏高节点/interpolation选择；ALIGNED_EXACT/FRACTIONAL_EXACT/VOLCANO_EXACT，或LINEAR/BILINEAR及UNRESOLVED_BOUNDS。|

正确性及效率：PlateGeometry.Scratch为单调用/批/thread Session所有，窗口与临时数组从不跨线程/世界/关闭作用域。MacroGrid4有界1024 node、16 tile决策，只记合法已知结果；不把未知记为0。内部planetary由合法512-model父、corner及21节点派生，1024支持可达±60,002,816 model，仅私有support，不泛化公开域。B1/B2及更远边界/全球覆盖仍需独立验证；不能把火山特殊halo变成普通无界support。不要再建一个全局geodata manager或另算同一变化。
 
**真实岩性缺口：** 现A′顶层地质壳性、密度、名义厚度、旧构造沉积代理已建立因果，但没有已实现的三维石灰岩/花岗岩/页岩/冰碛层实体分类、矿物、真实抗蚀性或母材粒径权威，也没有新材质方块注册。S3不能从plateFamily、粗壳性、名义厚度、噪声或群系直接推岩性/真实库存。须先明确岩性母材生产者与数据契约。

## 5. H0 初始连续自然地表

实际payload/src/core/tw/surface/SurfaceContract.java、InitialSurfaceH0.java。SurfaceContract只接既有TectonicContext/MacroGrid4真实MacroPrior、完整profile/坐标；唯一Mapping以C1海平面锚定保低地、受控压缩高值，产真实H0 Sample。实际WaterCandidate固定UNKNOWN。H0不是最终方块或侵蚀完成面。真实低地保留、连续坐标保持与datum转换；不能表达或转后丢失海侧关系保UNREPRESENTABLE，不用末端削山补丁。BedCandidate连续自然实体顶排除树、草、建筑和装饰雪（结构性冰区别）；明确床/水头边界转换，上取整后firstAirAboveSolid可能含水或到达界外，不是已知空气层。薄连续水整格消失也不造水块。

真实历史S1：22915 H0点、3 seeds/7窗；GOLD原宏高124.377..399.582→H0 124.377..284.259，11299低地≤160保原；GOLD山峰约284.264。后续真实山系证据东谷候选104.69..126.97，多向峰脚仍OPEN。不能任取窗口最大最小冒称实际峰脚；真实山脚、主脊、坡面、地质连续须各自判据。用户V1.8 p52/54/74规定低地舒展和100–150格相对高山等级、普通峰脚约40度参考允许有成因的陡崖、雪要相对高差80+真实气候。尚未整体地貌验收。真实高度图同色标/坐标并注明纵横夸张；CPU数据图不能冒充GPU/游戏。
 
## 6. 气候方向与热力：已实现有限支撑，实际空气状态未成
 
真实文件：
- payload/src/core/tw/core/ZonalForcing.java：种子与折叠纬带、EBM温度背景、纬度降水指数及风/气压梯度代理的纯核。纬度是模型位置，背景指数不是实际P；压力梯度proxy不是绝对Pa。
- payload/src/research/tw/geo/BudgetA2Consumer.java、PlanetaryBlend.java、ClimateTerrainSupport.java、ChunkSupportBudget.java、StageCombo115.java：同源有限宏高/H0 LAND、ELEV、DEPTH几何代理、真实邻域/planetary混合与严格角色/来源/owner；StageCombo为验证与诊断，不是正式气象入口。
- payload/src/research/tw/climate/RossbyBackground.java、SeasonalWind.java：有限已知邻域ROSSBY，双季地表上/下风及上层方向；研究方向非m/s，也非已确定700hPa层实际空气状态或全球平流。
- payload/src/verification/tw/geo/H0ClimateSupportProbe.java、GoldMarineWindFunnelProbe.java、payload/src/verification/tw/core/LocalThermalTermsProbe.java：有限H0几何支持/局地热参考实际验证；P3 overlay另严格绑定真实run-local，不能伪造旧pre-H0消费receipt冒充H0权威。
 
S2b2e GOLD同源33风父格、321真H0、381 PLANET、59 ROSSBY、实际66双季方向，锁真实数据SHA fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08。尚无实际风速、T、总压、总湿、背景湿源、雨量；粗LAND/ELEV/DEPTH只是几何，不是实际海水或空气位置。旧S2b2b另一种子−6139345139156314073，真20局地叶、目标H0 107.1334、四点平均103.7779、纬带热参考−13.7338°C、季幅参考19.9666°C，实际海气热/foehn/温压/湿度为空，不跨seed借值。
 
当前GOLD 33父中心有同源PLANET/ROSSBY, 唯一H0>100父(81,-38)绝对(20864,-9600) H0 141.027427。若以后真实局地几何大陆性/季幅，需要目标+4邻父各4个128世界格(256 model)真H0，共20；不是PLANET.land。该高父plateau四点(20800,-9664),(20928,-9664),(20800,-9536),(20928,-9536)原321叶无；四点只足高原局部support，缺20真叶/实际海岸热仍未决。先一目标明确有限支撑；不要另算一套或填0。
 
历史旧D1真37个hydro中心hRaw≠heightMacro，最大63.9617023格，不能以旧宏高替代空气高度，222显式高度+37原生中心旧函数数值测试非新H0实际气候。旧MacroClimate完整foehn/湿量循环不得再与新标签相变重复；仅在将来从确定同源入力重新使用唯一已有纯公式。实际温压需明确空气参考面、有效尺度、时间及真实热/气压来源，不能用旧另一seed温度或条件T+p当真实状态。

## 7. 水文候选与未知
 
**SurfaceDrainage.java**（payload/src/core/tw/hydro/）：同revision连续床，绝对regular网格和每段明确exterior cardinal face。最大严格D8局地坡降、真等高平台rank，确切并列AMBIGUOUS，未知外部/无床/空床各区分。hypothetical/declared minimax escape是有限图边界假设路径阈，不是水头/真实出口。未知边不能默认封闭/出口。真实18690节点有限源几何独审，不创建河水、流量或全球排水。
 
**BasinStorage.java**（同目录）：同SurfaceDrainage p=1格网，显式条件水头，验证目标连通低分量、D4/D8、分离低地、未知/开边和第二汇点。观察容量不放水；合成假设单盆、明确area和spill后可结算积分初始/入/损失/溢出/库存世界格³；精确体积账不同近似head。真实seed42 25²=625的两个低头分量16/28，条件容量20.433717/53.044541；更高两个47/70涉及其他汇，不自动造湖。真实雨量、外部路径、实际渗漏均未证。
 
**MarinePotential.java**（payload/src/core/tw/geo/）：固定512世界格根格点、真地质5锚、宽49 H0、细289 H0；同真实WorldKey/revision及完整坐标。连续与整格正共享面双门；薄水不得判真海或固壁。ModelRoot为固定head无限研究条件，SEA_CONNECTED_POTENTIAL表示有限几何潜在连通，模型非实际水分配、海量或全海范围。GOLD根(42,-19)绝对(21760,-9472)，17²=289细格/544正面/68外部OPEN；49宽与细共337，5真地质。锁根数据a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3。实际seed42低床/无root不证明海/陆。原有限两切线各17共享面、预算1/128/289联合重算与整域一致，证据a32ef284ad07a1a4f9e0ae6d2e046cbacb6253a65c07976cb104000e4d43b43f；持久跨域权威/全球根覆盖未证。不能给实际WET、海洋蒸发或河口流量。扩大时走真实共享面证据，禁止任意补根。

## 8. 标签水汽、暖容量、空气位置

### 8.1 真实已有有限标签试验
overlay/tw/geo/GoldVaporTagProbe.java及overlay/tw/geo/GoldMarineWindFunnelProbe.java为P3锁定研究验证路，不是生产气象入口。原根337+方向321−1重合=657真实H0，5真地质、289有限根状态、66方向、固定72单位源。39×72=2808包、288原整水平路径、精确Fraction位置/共享面/累计参数和两kg账独立核。72格来源x21760..21768,z−9480..−9473在真root有限条件区但父(85,-38)的中心(21888,-9600)在patch外，不能把小格海面转为整个父格权威。
 
情景s=1/12/16/22、8m/s、600/6000s、标签1kg/有效m²、干气100kg/有效m²均显式假设。每tile单位世界格²乘s²。显式retained/exported/pending与两质量账守恒，外部未知不等于0或物质消失。标签不是实际总汽；假设干量不是真实大气气柱质量；不得凭代数量推RH/真实蒸发/真实风速/气体垂直高度、不能重复签发或消费相同标签。

### 8.2 S2b3b.1真实暖液态条件容量
payload/src/research/tw/core/WarmSaturationCapacity.java。仅显式液水参考、T 0..35°C、总绝对p 50000..110000 Pa、已知正干量kg及可选显式总汽kg。复用同一ZonalForcing旧Bolton液水饱和压核，不复制任何地理气象公式。r_s为kg/kg干气，q_s为kg/kg湿气，容量C为干质量×r_s。只有给显式总量且包含已知标签才可算模型实际分压/RH诊断；标签非总汽。容量/RH/舍入差额不是实际凝结、潜热、雨或水文补给。
 
P2原固定4ULP误判和次正规相对误差缺陷以可证明的保守向外区间修复；严格区间外才确定侧别，端点内区保持未决，正而数值不可表征输出UNREPRESENTABLE空，真正零总湿合法。原Geo19656组86/17旧误判→0，Eng4096组14/3→0，Codex21411组93/18→0（公开十进制与程序精确binary64两个公式口径；不可相加当独特样地）；原1872极小19正规1853拒，新1384边界行99组严格内外与双端。另独审27,664真Java输入、19415接受/8249合理拒，两Decimal100包含区间、0反向，同OpenJDK -Xint与混合模式逐byte同。旧原19,656等正常容量位、旧649接口位、47门、真实地理20+8、暖42/6/4、联合117/27/132/44均保旧。不同JVM/服务端性能尚未证。此专项闭合后不可为分数反复扩大数值核。

### 8.3 最新冻结S2b3c.1（待独审）
新增真实路径payload/src/research/tw/geo/AirReferenceScope.java、payload/src/verification/tw/geo/AirReferenceActualGate.java。新scope从真实MacroPrior及H0生成仅一次来源图，内部复用原MarinePotential资格与完整图，只有本scope私构MarineEvidence、同世界/revision/归属、真实17×17全289注册格且有限root连通才能给CONDITIONAL_MARINE_HEAD。裸公开Cell/BedCandidate/他scope Result不能发证或伪造actual。实际水状态UNKNOWN及实际空气位置未知；候选位置只在条件海面head上加显式offsetMeters/metersPerWorldBlock。不把海床、粗父、水平×2当空气Y，不改旧源；2m偏移和1/12/16/22场景非统一尺度最终选定。
 
作者已冻结真实373点：289细+48粗+33风父中心=370 GOLD，另seed42三margin；373×4=1492场景，1156条件、336未决，actual water/air/T/p/q/RH全空。33父中心与337根范围交集0，11路径父中心全低于datum且仍未决。真实根床−45.81若错以s22作空气等效低2393.8m，旧假设等温压力误算到134735Pa，不能通过clamp0掩盖来源问题。有限预算128/无proof对注册289保持未决；−104 datum实验head−41保持2m条件偏移。实际冻结坐标没有真H0等于最底边界的NO_SOLID发证；实际窄profile不可表示床与纯合成NO_SOLID仍测试，不能冒称已获真实NO_SOLID。作者新正逆SHA f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e；待独审。
 
未来实际空气界面须实际水文DRY/WET等权威生产者同revision发证，非公开WaterCandidate声明。实际低于datum干陆可以合法负海拔，以上地面可能是湖底，不能只钳海面。2m实际气温和同位置气压须一致位置/有效物理尺度/时间，海平面折算压不等同样本p。旧等温pressureScenario只是明确假设，真正一致的温压剖面须同源物理契约；实际背景湿汽/局地热/能量依然UNKNOWN，不能直接进行相变。因此新阶段不实现或宣称实际空气状态、湿源、降雨或河湖。

## 9. S3 已存在独立守恒核心与手机004-B研究建议
 
真实payload/src/core/tw/land/：
- LandResidual.java：封闭域有限体积LAND活动层，绝对half-open cell、面积world格²、精确固定bedrock datum与BigDecimal活动体积world格³为权威，double连续高程/厚度只读投影。旧字段worldZ实为**垂直高程投影**，非水平Z。固定bedrockVolume是数学高程基准项，并非实际可侵蚀岩石矿物库存，不可直接当kg。数字库存限LAND，KNOWN为调用者给值非已证土壤，KNOWN_ZERO为明确0，MODEL_ASSUMED只研究，UNKNOWN/PROVISIONAL无数值。CHANNEL/LAKE/SEA等非LAND目前不做真实固体搬运。Alpha无量纲，不是Δt。不会演化真实基岩、气候、水头；open/incomplete不能发布完备权威。
- FaceTopology.java：从绝对几何验证共享面分段完整与不重叠，归一物理面，粗细面一次结算，遗漏不是封闭；内部障碍明确零迁移。
- EpochSettlement.java：同world/stage/version/iteration完整Snapshot、owner分配、每边相应packet共同结算；同一epoch禁止双writer覆盖。Receipt是报告，既已计入双方，不能第二次作为通量注入。
- CheckpointCodec.java、CheckpointStore.java：独立研究存储版本/exact state恢复、容量与事务锁/原子发布政策；Q1原writer缺陷治理，非Minecraft保存/存档兼容证明。避免从float view重新构建库存，分区新owner时保持exact state。
 
这就是已有S3守恒地貌核心，优先复用，禁止开第二库存/地形修正。真实H0至活动层来源、地质岩石库存、粒径与侵蚀水量未接入。手机004-B研究建议Heimsath产土、Roering非线性坡输、SPACE/FastScape、Sklar供沙岩性。顺序：真实岩性与活动库存→保守线性共享面→有稳定步长证据再非线性/风化→真实水文Q后河流输沙→统一沉积收支→Hn，下一epoch重算必要水文/气候。手机手算四格初始rock10/9/7/6、soil2/1/1/3，total39，两格weather1/1、外入A1，面流2/1/1，D出3，终rock9/8/7/6、soil2/3/1/1，37=39+1−3。账面成立，只是模型例，不是真实TW物料，也不证明多步稳定、粗细分区一致。若q为体积通量m²/s，质量账需密度rhoBulk、面长度m、法向与Δt秒，按同一物理尺度转换且供体所有外出≤既有库存；若q已kg/(m·s)不能重复乘密度。产土不同密度/孔隙转换不能默认等体积=等质量。
 
S3首个实际门：待真实地质母材与活动层/可用岩石、风化及尺度/时间来源确定，选同一真实小地貌域，先一次共享面闭域质量余额、未知和供体非负；再多步/粗细面/顺逆分区和性能。保最终Hn权威及新revision，不反向覆盖冻结H0或伪造河流Q。无实源保持UNRESOLVED，不用临时平滑或噪声掩盖。

## 10. S4/S5生态、材质、实际区块与远景（手机003/004 A/C候选建议，未实现）
 
1. 同一最终GeoSnapshot上消费真实已知终端地形/母岩与沉积、水位和时序、局地热/湿、根区土层水分。airT K、p Pa、q kg/kg湿空气、VPD Pa为同点派生需求proxy非ET，降水rate与累计期要区分，hydroperiod占时/频率/水位绝对Y分别定义，土壤field capacity/wilting point是估计性质非已有库存。两季代理不证明真实积温、冷极端、雪持续。根区/盐/pH单位和版本明确；缺必要数据UNRESOLVED，禁止距河直接判湿地/高度直接判林线/标签即总湿。
2. 潜在PFT与实际覆盖/自然扰动及玩家开敞空间策略分离；冠、灌、草各层可以重叠，层内实际投影union，共同物理面积分母，地表互斥类别合计含未知面积，不对未知重归一。树根真实土层/水与岩露，保持连续通行自然开敞、资源可达；禁止随机撒色或花草每格堵路。PFT不是生成率或已生成植物。6.7°C林线是特定季节平均根区地温实测统计，非TW高度/2m气温硬阈；欧洲鹿放牧为半自然草甸/石南局部研究，不能推全球自然森林/放牧率。8–64格斑块仅可检验场景，非全地貌统一空间尺度。
3. 地表材质从岩性、母质、风化、搬运沉积、水、生态等共同决定，PFT只发候选substrateMaterialIntent，不覆盖真实上游湿度/岩性。植被影响土壤需明确下一epoch反馈。V1.8 p58每基础色系至多4档浓淡，50候选方块不必全注册；保原版纹理，不用滤镜、迷彩或随机点掩盖结构。有实际生态、材质与生存视角才评分。53自然主世界群系的真实条件需未来验证，不能用一套水平PFT代替洞穴三维/水域深度/冰川喀斯特特例。
4. 候选适配链：GeoSnapshot→EcologyPlan→唯一绝对anchor→合法装饰→实际BlockState→LOD。NeoForge1.21.1的biome modifier在加载世界时按群系修改，不是逐坐标地理源；实际data/world registry及datapack覆盖要核，保持只一条特征放置适配路径，既有JSON与modifier重复/不同特征顺序可触发feature cycle。跨区整树/地物用确定最大extent/halo、全绝对anchor一致候选集、稳定冲突优先级与目标chunk线程/阶段所有权，不从未知邻居即时猜block或未经验证裁切整树。
5. 手机004-A NeoForge官方与mcmeta 1.21.1第三方镜像参考：plains/trees_plains、forest/trees_birch_and_oak、river/trees_water(水深0)/seagrass_river、swamp/trees_swamp(水深≤2)/patch_waterlily、grove/trees_grove、snowy_slopes/frozen_peaks无树、freeze_top_layer。只是源码键候选，真实装模、动态registry、第三方冲突、FULL和实际树未验。不能把参考键当已运行事实或将这组水深普遍当生态硬阈。
6. 手机004-C用户旧远景冰川绿色诊断合理顺序：真实NBT材质/BlockState与近景→tint/null和材料映射→LOD来源/同支持面积聚合→冷热缓存/区界及更新→shader。**当前根因未确证**。真实NBT错误查生成链；真实冰正确但远景绿查客户端LOD，不大改地质/冰量骗颜色。SurfaceMaterial→真实块→客户端tint→LOD同源版本；各层/水冰透明性、稳定tie-break、未知面积保留，不能parent群系green覆盖实际冰。纯冰窗口错误类别0，CIEDE2000分位、IoU辅助，非只均色。真实DH/Sodium/Iris版本/API及实际故障需独立客户端验证。

S4最小未来门：真实最终床/水文时序/局地气候/根土层同源后，选择一条真实林草或低湿过渡线和缺值、域边界对照，先验证候选PFT+分层覆盖；再验证真正方块/地物，非先注册铺草。当前S2信息不齐只能设计/UNRESOLVED，不能给真实覆盖率或美学分。单seed单轮性能仅smoke，正式应多seed、边界、缓存冷热、顺逆、FULL/LOD、服务端性能、资源供给及生存通行。

## 11. 复现、独立验证和已知失败

源码持有者使用冻结源码锁、确切bundle和新空隔离目录；本说明不附源ZIP下载链接。统一入口payload/research_entry.py、payload/source-lock.json、payload/fixtures（43）及各冻结包REPRODUCE-P2.sh/REPRODUCE-AIR.sh。参数均为已验证的精确02d90ae bundle及新隔离目录；不以旧class作为新编译输入、不改测试标准/黄金、不执行正式用户世界。
 
- 原47组完整研究门、portable静态11，20真实地理表+8旧关键正逆stdout byte相同，4资源表独立真实测量，不是整服性能。旧P3严格2/17 overlay锁、8负控、10同JVM实际4串行6并发通过。旧649位级legacy接口、原暖42/6/4、117 retained/27 unknown、132气压参考/44路径气压未知、39×72原kg账锁证。保留所有真实失败样例。
- P2的REPRODUCE-P2.sh及独立红绿原始探针由冻结96→97源、426→427class。原两Decimal公式及三组误判、极小拒绝和新边界/独立27664数值已证；不再放宽阈值制造高分。
- 最新Air REPRODUCE-AIR.sh作者完整入口111.399s、99源/433 class，旧427类原byte作者验证；新source lock SHA1c3278aafc27bd2b9aebbb18b3587668767111c1f6820b5e5d89d52cb6849d43，class见证SHA6746c69b390a392b30121b2e7760fdee73b57af9735ea31334c200b23b6b2bc2；旧P2实际重跑22份原始stdout/stderr同字节、旧20+8数据及门保。待独立复评此最新版后方可关闭位置绑定专项。
- 早期失败历史（旧报告/证据，未在本次重跑）：Slice02漏共享面/拆分不一致与长期小库存浮漂；Slice03同JVM+多JVM混合writer同epoch覆盖，后续治理FaceTopology、精确移动账与事务所有权；旧R11s FULL生成顺序实际大量方块差异，不能简单归因单一水文/生态；旧R12a守恒候选地形/美学有退化未过；09.10候选跳过性能回退及09.12有混合/长尾未通过，不能凭局部优化宣布整服加速。勿重复以前失败，不为形式增加框架。
 
固定工程八维：架构20、维护15、耦合15、数据15、规范10、测试10、性能资源10、技术债5，总分=100，技术债=100−健康度。每次按真源码/真测试独立复核，不因版本/拆类/测试数量自动加分或重复根因加分。视觉美观65%+地理真实35%及图册相似度独立，未实现不得评分；正确性/并发/存档/FULL、实际性能、可玩和兼容为独立发布门。当前全体研究HOLD，无安装JAR。
 
接手时：先确认主线真实冻结版本、权限及源选择。最近独审P2保持，最新版Air待独审。Q4诊断工具与地理不同依赖，不因自动流程自改源。S2真实空气/水源未齐前不做真实雨量；S3/S4手机研究只作为候选设计依据，授权未覆盖生产源码上传、并行无协调修改或实际游戏运行。主Agent协调唯一写者和隔离审查；每项改造保回滚、证据、真实测试、已知限制。工程目的不是增加算法或分数，而是统一数据与地理因果、稳定、简洁可维护的世界生成。

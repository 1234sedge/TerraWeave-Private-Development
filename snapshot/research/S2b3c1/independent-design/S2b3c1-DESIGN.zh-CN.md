# TerraWeave A′ S2b3c.1 ｜ 空气参考面与高度权威：只读预设计
**状态：设计与既有真实数据离线复算完成；尚未编程、编译或实际执行新候选。** 不扩大至水汽源、蒸发、相变、降雨或正式气象。先明确在哪里取空气数据，而不是从海床算一个貌似合理的压力。

## 1. 根因与业主目标
S2b3b.1暖液态容量P2数值合同已关闭，需要显式同位置温度、总绝对压、干气及可选总湿量；目前这些实际气象状态仍未建立。H0是初始连续实体地表/床底候选，不是实际水面、最终地貌或空气高度。将海底直接作为空气参考会从源头污染温压、湿度判向及水文/生态。
 
V1.8图册p52自然地表与床底/水面分别测量，p54统一海平面、垂直坐标、下游随地形重新结算，p55水位独立于床面，p87湿源与风先于雨影，p90真实闭流及收支。不能以假设的海面填补实际未知。

## 2. 真实源码边界
|实际源码|已拥有|禁止误用|
|---|---|---|
|SurfaceContract.java:23–42,45–70,95–128,130–193|完整WorldKey、VerticalProfile、CandidateRevision、实体床面、独立WaterCandidate、连续/整格转换|海平面只是参考；firstAirAboveSolid可能仍有水；公开WaterCandidate记录不等于实际水文权威|
|InitialSurfaceH0.java:8–20,61–64,116–145|地质→宏高→同一H0真实候选、实际水状态固定UNKNOWN|不能将旧宏高/raw重算为实际空气；UNKNOWN不等于DRY|
|MarinePotential.java:11–15,40–64,89–103,169–204,226–255,261–340|同真实地质+H0发出的ModelRoot、由同一有限Result证明的逐列正面连通|ModelRoot固定head无限条件，不是实际海水；SEA_CONNECTED_POTENTIAL非水分配；外界OPEN未知；公开Cell不能独立构造来充当权威|
|GoldMarineWindFunnelProbe.java:19–30,49–98,103–203,265–289|33个风父中心、321真H0、381 PLANET、59 ROSSBY、66双季方向；私有一次scope持有来源及缓存|粗PLANET.land非实际海陆/大陆性；方向非速度；一格海根不可代表256格父格|
|GoldVaporTagProbe.java:146–185,189–226,247–305,355–398|真根72单位来源、实际方向、假设输移和两个守恒kg账；同revision原根/Result/样本场景|假设剂量非实际蒸发/气柱质量；低于datum压力参考为空，不能把海底填值|
|ZonalForcing.java:33–49,53–83,203–208,254–260|确定纬带、EBM温度背景、压力梯度代理；纯统一公式|非局地T/p；旧22m/格、63/hPa/g/kg水汽代理不代替新Pa/kg容量核；不得反喂地质|
|H0ClimateSupportProbe.java:293–369、LocalThermalTermsProbe.java:8–13,14–30,33–52|另一seed真实局地支撑/几何大陆性/纬带热参考，实际T/海岸热/foehn/湿度为空|不跨seed借温度；粗land非大陆性；旧比例及基准非最终物理尺度|

完整WorldKey(identity,seed,dimension,rules)，非单独seed。CandidateRevision含完整VerticalProfile、producerVersion及epoch。当前GOLD 09-public-macro-map/6542668978087074185/overworld/reference；profile S1a-test-overworld-v1 [-64,320),sea63,epoch0，revision s1b1-c1-sea-anchored-h0-v1|fluxdetail-macro-grid4-v1|identity=0x1.4p7|width=0x1.0p6|upper=0x1.3p8。仅消费同一次真实snapshot内的H0与Root/Result，禁止从TSV或孤立公开Cell制造权威。

## 3. 已有真实点的预注册最小范围
从冻结P2主包及D1小包独立实算原证据：289细格+49粗点−1中心重复=337真实根相关H0；33风父中心与337无交集，370唯一GOLD；加3独立seed42边缘，**373**。
- 根(42,-19)实际中心(21760,-9472)：细格x21752..21768,z−9480..−9464；床−47.3250939318..−44.2889008137，544正深共享面，68外界保持OPEN。冻结POTENTIAL的NO_WATER表示未分配水，实际H0水仍UNKNOWN。
- 72原标签来源x21760..21768,z−9480..−9473，在289内，均父(85,-38)。父中心(21888,-9600)在patch外。**不能把72格/根的条件海面扩大到该父格**。
- 33风父中心按(256px+128,256pz+128)得精确绝对位置，8高于datum，25低于。11实际输移经过父中心H0均低于datum（−45.346377..−23.330594），不证明海水。高于datum也不证明没有湖。33均无实际空气界面权威。
- 48粗外围点非有限正面证据，不取得条件海面。另seed42(-9280,-6175/-6174/-6173)真实床61.138022805717/62.997136450687286/64.96278519295045，分别整格正深、薄层整格0、datum以上；无根权威、实际水均未知。
- 373已知H0中289可给独立条件海面引用，84（48粗+33父+3边缘）未决。373实际水、空气界面、T/p/总湿/RH全部未知。计划TSV就是这些已有坐标，不是新空气结果。实施可在原H0/Marine真实生成链一次快照内复用，独立重生成相同已有点验收，不新增地理坐标。

历史真实D1反例：NativeD1InputsProbe.java:22–40,52–73实际读取原MacroClimate coast[0]、大陆性coast[3]、Rossby[8]、原季节湿量/foehn、噪声、必要plateau。37旧hydro中心从旧Native MacroTerrain.height取得hRaw，全部与heightMacro不同。最大GOLD索引7 raw208.66144162360104、macro272.62314397390816，差63.96170235030712格；若假设s22差1407m，参考6.5 K/km约差9.15°C。222显式高度+37真中心2594旧检查只证明旧纯数值逻辑，不证明新H0空气高度。历史R12 MacroClimate.java:329–338将coastDt、温降、plateau、foehn、噪声合成；不能导入旧整个湿量/foehn循环覆盖新地理数据。

## 4. 最小接口语义（设计，不实际新增类）
现有research/verification私有一次快照的消费层做一次解析。不改SurfaceContract、MarinePotential、气象核心；不新建全局AirManager、缓存、另算海岸/地形。
1. 输入：完整WorldKey+CandidateRevision+绝对整数Column及同一真实H0 Sample；同一次生成快照的真ModelRoot+完整289格MarinePotential.Result（仅当条件海源）。显式场景版本、有效米/世界格、空气偏移米可选。静态几何不需新季节计算；未来空气状态绑同一season与快照时间，不能逆向改地形。
2. CONDITIONAL_MARINE_HEAD仅在完整注册289名录内成立：真ModelRoot、同revision、RootKey/Result根/格坐标匹配，17×17 pitch1、visited289，来自同一次样本快照且该Column为SEA_CONNECTED_POTENTIAL。OPEN_UNKNOWN保持。严禁独立Cell、仅RootKey、低地/粗wide、相邻父格或旧scope作为证明。本次完整注册289门禁对不足128预算的Result记未决，不否认其访问到的个别几何路径证据。
3. 实际参考面仅有已证且来源明确的水文生产者DRY/WET后才能选择：DRY取连续床、WET取独立水头且头>床，二者同revision/绝对点。有H0但水UNKNOWN则实际空气界面留空。条件海头字段和真实空气字段必须分离，不造WaterCandidate.WET/不改水状态。未来公开WaterCandidate作为合成契约输入可以测试，但不能自称生产权威。合法干燥且低于datum的未来陆地可有负海拔空气，不能一律钳0；薄水整格丢失不等于连续干燥；无solid/缺水头/越界保未知或拒。气象连续界面与未来Minecraft整格空气位置独立。
4. 建议显式研究偏移2有效物理米（借鉴2m参考空气温定义，不是真实观测）。保既有s=1/12/16/22 m/world格四个候选，不锁最终统一尺度。X/Z model坐标=2×世界坐标，故1 model unit=s/2有效米；Y已经是世界格，不能再乘2。条件Y_air=63+2/s，等效海拔2m。验证偏移/尺度正有限、可表示且候选位置处于协议范围；未定义超出模型空间的空气位置不得自动钳值。本轮不计算温压。

|s有效米/世界格|条件sampleY|错把根床−45.810218当空气海拔的有效米|错误压力示范(p0=101325,H=8400)|
|---:|---:|---:|---:|
|1|65.000000|−108.810|102646Pa|
|12|63.166667|−1305.723|118365Pa|
|16|63.125000|−1740.963|124660Pa|
|22|63.090909|−2393.825|134735Pa|

示范只展示错误床高传播，不是实际空气压力。若采用旧等温研究情景，条件海头上2m四场景都约101300.878Pa；仍不输出任何实际T/p。把低床一律钳0即便数值接近海面压力仍未取得真实权威，并破坏实际低于海平面的陆地/高海拔湖泊。将2世界格直接当2米在s22时成44m，单位错误。

## 5. 最小验收（下一轮执行，尚未新实测）
|组|预注册可验收要求|
|---|---|
|冻结位置|原337根专项、33父中心、3独立42真实点，373唯一；完整WorldKey/source/revision，与实际H0快照一起重新核验，不从TSV造生产权威|
|289条件|真实同根完整Result、同列和正面证据；289均条件Y63而实际水/空气/温压为空；72旧源不变；48wide+33父（含8高/11路径）+3边缘84 unresolved|
|量纲|四显式场景偏移2有效米；可输出1156个条件位置(289×4)，若一并列空值则336个未决槽(84×4)；datum改位保持相对高度；0/负/NaN/Inf、越界/不可表示条件拒绝|
|来源|同seed错identity/rules/dim、错epoch/profile/version/coord、孤立root、脱离Result公开Cell、旧scope、128不足预算、错grid、缺/重复列、旧结果与新source snapshot混合均失败。普通无root数据保持UNKNOWN，不误作错误输入|
|未决|真实seed42三边缘正/薄/高、无solid或未知床不能默认空气/海；未来DRY/WET合成只作契约测试，不mint实际|
|兼容|旧47门及实际地理20+8全部逐byte同；旧649位级/暖容量P2/39×72 kg账不改；正逆顺序同，旧P3 owner/隔离保持；不新增缓存/温压/相变|

停止条件：上表真实通过、独立复审实际vs条件无混淆，实际水/p/T均为空后，仅关闭S2b3c.1位置绑定门；整体HOLD。未实现功能不加工程/地理/视觉分。

## 6. 后续风险与复用，不在本轮实现
- 33父格已有同源PLANET/ROSSBY及双季方向；g折叠纬度0.00246157..0.23807664，约0.22..21.43模型度，不是真实地球纬度。纯纬带+Rossby参考可未来同源计算；实际coastDt、foehn、海气热交换、季节真实T仍缺。不能借另一seed −6139345139156314073 的−13.7338°C参考。
- 现有几何大陆性cont由目标+4邻父各4个局地256模型格（128世界格）H0与PlanetaryBlend共同计算，非粗PLANET.land；5×4=20真叶。唯一>100高父(81,-38)四个真正smoothedHeight需要(20800,-9664),(20928,-9664),(20800,-9536),(20928,-9536)，原321叶全部未含，四点只够plateau，不够大陆性/季幅。计划脚本列全20未来坐标。若迁移旧LocalThermalTermsProbe，按D1 OptionalDouble只在h>100取源，保旧门，不填zero；缺20真叶及完整海岸热仍保持实际T未知。不直接扩33父或重造大陆性公式。
- 旧p0 exp(-z/H)仅等温明确情景，非与任意热剖面完全一致。未来同源局地T/p可按静力dp/dz=−ρg、p≈ρRdTv，并显式干参考T=T0−Γz时用解析p=p0(T/T0)^(g/(RdΓ))、Γ=0等温极限；实际p0/T0/Γ/湿量状态尚未知。环境垂直温降不同于气块干绝热9.8K/km。这里只比较原理，不新增第二压力算法。有效尺度需结合多地点气候、雪线、资源及可玩性决定；纬带周期16000 model units=8000世界格，s16等效128km仅压缩地理气候模型，不是真实地球距离。
- 双季±1是背景相位，600/6000秒是标签假设持续时间，不能换算成季节或游戏tick。未来同climateEpoch+season+seconds+scenario。点状态与kg包不是同一实体；实际层厚/体积/密度/湿源热量未知。假设100kg dry/m²不是真实气柱质量，不由p/g替换、不由1kg tag/m²推实际RH。水汽源和相变以后单独验收，不在本设计。

## 7. 科学原始来源及复现
- [ECMWF GRIB 167](https://codes.ecmwf.int/grib/param-db/?id=167)：2m气温相对陆面、海面或内陆水面。
- [ECMWF GRIB 134](https://codes.ecmwf.int/grib/param-db/134)：表面气压与折算海平面气压不同；T与p若属于同一2m空气，应一致位置，不混搭默认表面p。
- [ECMWF model levels](https://confluence.ecmwf.int/pages/viewpage.action?pageId=226496762)：气压、温湿及垂直高度参考；这里只引用定义及原理，不使用真实ERA5世界天气当seed。
- [U.S. Standard Atmosphere 1976 官方](https://www.ngdc.noaa.gov/stp/space-weather/online-publications/miscellaneous/us-standard-atmosphere-1976/us-standard-atmosphere_st76-1562_noaa.pdf)：静力、理想气体和温高剖面假设，非真实天气。
- [NOAA/NWS dry adiabatic lapse rate](https://forecast.weather.gov/glossary.php?word=dry+adiabatic+lapse+rate)：气块绝热温降，非任意环境温高函数。

复现：python -B -OO verify_scope.py <S2b3b-P2主ZIP> <Slice10A3-D1 ACTUAL ZIP> <new planned.tsv>。主包Library [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256]，SHA5b3f87db8bcd4e9cbaaccd006b4fa3cd455a40cf62d3c983bebdcdab78fffe14；D1 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA42618de901cc972fa7bffb62f39328cafa712486665e72d898e4e87b6ad5c6cf；历史R12只读源码 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA a5f4ff689633fe6b0088f088017d674675afc7fb501af38c3e31035f776054ac。计划TSV SHA17a355e6c78d142162bac1a2d0bbfdfabae522ee90d6be34deb4ae1fb50ab55f，真实源证据SHA均记在scope-actual-evidence.log。无实际Java运行、候选或生产修改。

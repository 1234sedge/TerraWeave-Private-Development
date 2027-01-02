# H4a｜外部参考地表径流量纲与来源资格（DATA_HOLD）

目的：在不拖延真实可玩版的前提下，明确未来地表径流合法供给入口、时间尺度和有限分账，避免再次创造没有自然输入的气候配方。此轮研究**数据资格与一次纯算术**，不是新增气候模型、自然土地覆盖、全球水源、地下水、河湖水位或水量库存。电脑真实Q7接入独立，手机不更改生产或共享源码、不写远程、不注册账户、不接受尚未授权数据服务条款、不把测试数字当气候统计。数据资格HOLD；转换控制例可独立验证，禁止使其获得实际水权限。

## 1. 固定来源/authority矩阵与已有机制

固定地理父6618dd4fe242617b7a76853925d4ec779fb42d2c。以本地固定已验归档真实源码和报告调查：H1 5e7e7a52ed9a09befdc9917aced881506e857e1c、H2 dacec153e07b322f6b20db6ee51db6da9ad440e5、H3 80e196cabffcd4d3798c15fdbe3d91f542e4344f、I1 0e7acbb530d4102c65185b630bf831b83cbb445f、I2 5be865a153ef724e06a98d506b1e24d9dd133af9、H5固定1958d642…已归档。本次不重新远程检出重复父源；H5 SHA仅以收到固定前缀标识，不自补未知后缀。真实来源调查如下：

|数据/模块|实际来源与单位/权限|不得升级为|
|---|---|---|
|core/tw/core/ZonalForcing.java latitudePrecipAt|[0,1]无量纲纬向原地貌背景，folded game coordinate而非地球经纬；也用于上游火山；原TOA W/m²不代表真实地表气候|降雨mm/day、径流系数或当地湿度|
|core/tw/geo/MarinePotential.java ModelRoot|明确 `FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER` 研究边界，真实H0及地质路径证据|真实海水、局域水量、外部供水、湖水来源|
|H1DepositView、H2SurfaceEscrow|H1已入账人工OB3热力槽沉积的只读kg/参考焓视图；H2一试验内精确借贷人工增量、source escrow，OPEN标签为几何|自然降水/径流、真实水库存、跨scope持久累计；不得挪用原人工999kg或双计H1/H2|
|H3AssumedRunoff|原真实H0、SurfaceDrainage D8一次有限积算；显式外部假设逐格整数1/256 world-block³ supply/loss、抽象interval；terminal pending非实际边界出流|真实自然水/流量/湖水位、自动年月长度/米尺度|
|I1/I2|真实H0/WholeBlocks/绝对区块合同，条件H3/E1并列且source不变，实际水及材料UNKNOWN|实际自然水头、材质或slot已确定；同revision外部伪造WaterCandidate不能变实际权威|
|H5|原核真实裁窗D8/E4与BasinStorage严格条件容量；42实际E8随9/17/25窗132.0410755→138.1896164→140.2533161，D4最终140.7136549；容量是几何上限条件|真实天然湖溢流阈值、实际蓄水量、真实水源|
|ERA5-Land原外部资料|地球陆面模型重分析格网、可合法获取的有量纲地表径流数据及明确产品语义|地球某地数据等于TW生成世界的某格、TW气候已经校准、实测河流或固定水深|

实际源SHA256: H1DepositView.java 86ff8247eccd369a6b46495966a4d214919139fabe8aa765ff73e3264ea56b04；H2SurfaceEscrow.java 1f1f97c4eb599527cfe558dab8251ff4f4e0bf308f54a60a592d75bba47b4b11；H3AssumedRunoff.java a77630c297220e7c49263b5af60abac51b9bfac8a6b50a90c131ada825f22338；ZonalForcing.java 34d67899700ddaf22a04463aaad5d587af83e2e76f4f44089f86f2bbf6ba67a9；MarinePotential.java c0a31f2d1fbb8411d0cdc4ba89340a5efebf8aef9078c1328de15fee21f931ff。父报告/source路径均已实际读取，不改原件。

## 2. 官方ERA5-Land月度数据口径、许可及实际获取结果

权威来源：
1. ECMWF Copernicus Knowledge Base《ERA5-Land: data documentation》 https://confluence.ecmwf.int/spaces/CKB/pages/140385202/ERA5-Land%2Bdata%2Bdocumentation ，Monthly means、Accumulations、Table3、H-TESSEL说明：CDS `monthly averaged`=stream=moda，为整月日平均；累计类字段以24小时 forecast step24作daily accumulation后求月均，水文学字段有效单位=m water-equivalent/day。CDS概览的m是原字段单位表，不能忽略stream的有效平均周期。时间戳00 UTC 表示之前24小时累积，不当当天从零开始另计一次。`monthly averaged by hour of day`(mnth)是特定forecast step小时平均，禁止误认moda；hourly/daily/monthly总量也不能无说明混用。
2. Copernicus CDS ERA5-Land monthly averaged data DOI https://doi.org/10.24381/cds.68d2bb30 及 https://cds.climate.copernicus.eu/datasets/reanalysis-era5-land-monthly-means?tab=overview 。实际名义9km native Gaussian，CDS重格网0.1°经纬；地理纬度导致地表面积不等，0.1°不等于单位米格。1950起全球陆面重分析，非全球河流真实观测，也非未来某个月真值。
3. 官方原始方法论文 Muñoz-Sabater et al. (2021), ERA5-Land: a state-of-the-art global reanalysis dataset for land applications, ESSD 13, 4349–4383, https://essd.copernicus.org/articles/13/4349/2021/ DOI https://doi.org/10.5194/essd-13-4349-2021 。其水/能量是陆面模型重分析而不是对TW校准；论文可作物理及精度限制背景，未拿图中色阶估读精确sro。
4. 官方CDS download page https://cds.climate.copernicus.eu/datasets/reanalysis-era5-land-monthly-means?tab=download 实际显示[CC-BY licence]、DOI、Login/Register。使用或再发布真实样本须按数据取得时具体许可/归属说明，保存原文件、元数据及来源信用；此轮只引用说明未取得数据，不擅自注册或接受独立授权条款。若用第三方镜像需另外核其访问条款和数据是否等同。

变量选择：surface_runoff `sro` paramId8，仅直接地表出流；sub_surface_runoff `ssro` paramId9，为下层出流；总runoff `ro` paramId205 = sro+ssro（实际文件解析后需允许源精度/打包误差，不强行修改值）；total_precipitation `tp` 228、total_evaporation `e` 182为独立上下游水量通量。ECMWF垂直通量原定义下蒸发e通常为负、凝结为正，禁止abs(e)或二次扣蒸发；潜在蒸发不是实际损失。sro已是陆面经降水、雪融、土壤和蒸散等后的径流输出；不能再乘“径流系数”、加ssro或从P再扣ET。储量变化、积雪融化、土壤释放等存在，因此当月P−ET不是sro，径流可大于当月降水，不强行限P。水当量深为体积深度，不是实际河水深/河流断面。首个游戏供水资格只研究sro，不添加地下水、蒸发或物理率求解器。

**实际匿名数据可用性：DATA_HOLD。** 本轮有界搜索到以下途径，均不证明已合法取得精确MODA-sro数据：
- 官方CDS下载需服务账户/许可提交；同页 Dataset sample viewer 实际打开后重定向到ECMWF JupyterHub `/hub/login`，说明需帐户权限，没有进入或注册，未获得区域数据。
- ECMWF官方ARCO服务公告 https://forum.ecmwf.int/t/access-to-our-arco-era5-data-lake-zarr-store/15123 明确tokenized access；https://cds.climate.copernicus.eu/datasets/reanalysis-era5-land?tab=analysis_ready_data 为小时数据子集，并未在已核范围列该moda sro。即使有其他小时字段也非本任务精确日平均月度产品。
- Earth Data Hub的确有月Zarr镜像 https://earthdatahub.destine.eu/collections/era5/datasets/era5-land-monthly ，其下载指引明确API key；公开STAC/HTTP目录不是无需账户读取真实sro数组的证明。https://earthdatahub.destine.eu/docs/data-access.html 。不尝试绕过认证。
- Google Earth Engine ECMWF/ERA5_LAND/MONTHLY_AGGR https://developers.google.com/earth-engine/datasets/catalog/ECMWF_ERA5_LAND_MONTHLY_AGGR 是月内累计流量`_sum`（而非CDS MODA m/day），需该平台实际认证执行，不能直接拿月值乘日数；还提示部分流量打包异常。没有取数据。
- ETH IAC公开数据池 https://data.iac.ethz.ch/atmos/ 展示机构内部目录索引及许可要求，并非已确认可下载的开放HTTP真实格点。Google公共ARCO ERA5 bucket指ERA5非ERA5-Land；GRUN/河流流量也非moda sro。匿名NetCDF/THREDDS/Zarr/公共统计的有界精确搜索没有发现可核实该变量/stream且可直接抽取三类区域原始值的途径，不转为其他数据集填空。停止搜索，不拖延研发。

三类真实数据资格表（冻结未来取样方案，不编造统计）：湿润低地、干旱内陆、高地三类各1个明示地球陆地格点/12月（如完整2020史料），将公开参考坐标、陆地掩膜/实际经纬cell、格点海拔或地表类型依据、产品MODA、月日期及天数、sro原值与原单位、source SHA及许可一起保存。真实值取得后才可报告月平均日深的min/max、按日数月总和/年总及有效月/缺失率；不能凭湿润/干旱/高地名义设定数字。本轮上述3类实际有效数=0，全部统计UNVERIFIED，不是0径流。地球格点类别用于未来参考对照，不能自动映射TW folded latitude或H0高程标签。

## 3. 纯算术冻结合同与最小下一步

仅明确MODA surface_runoff m水当量/day，一次指定Gregorian YearMonth（28/29/30/31实际日数，整月UTC），有效数r≥0且完整来源；未知/坏单位/错误stream/变量/negative或非有限值不默认0。合计到当月物理水深 D=r×d m。明确正比例s=m/world-block、p=1 H0 horizontal pitch，则 A=p²s² m²（若提供声明面积必须与该精确数一致），V_m³=D×A；V_world³=V_m³/s³=D×p²/s。体积如果另转换质量需明确参考水密度1000kg/m³，当前不需该额外物理参数。不能把地球0.1°格点面积直接当TW格面积；s=1、22仅为原研究试验两种显式长度参考，不能默认TW采集/世界真实尺度，时段也不是Minecraft 20min day。

保留原H3单位1/256 world³但**不调用H3、不入库存**。qPhysical=s³/256 m³是精确有限十进制（256为2幂），Q候选=floor(V_m³/qPhysical) 保持非负长整数上限；R_余=V_m³−Q×qPhysical精确物理m³，0≤R<qPhysical。完整账的代数表示 V_world³=Q/256+R/s³，用BigDecimal精确量加有理分母s³，不要求非终止十进制变近似数。例s22时除22可能不能精确十进制，不做`double`累加或隐式round。每格余量只报告为尚未量化诊断，不跨格重新分配、不跨月carry、不称真实储存；一场景无持久提交，重播同输出是同一反事实，不是重复真实供水。未来若真实水源授权且要延迟累积分账，应另核完整地域与时间owner，不以本轮view当持久信用。

控制scope：两seed极小真实2×2 p1（Gold旧HIGH20864,-9600，42旧H5低点−9297,-6114），完整真实AirReferenceScope/WorldKey/CandidateRevision和显式场景id/月/尺度/坐标匹配。实际geometry水仍UNKNOWN；SOURCE_NOT_MAPPED/no external data→UNKNOWN不生成ledger，拒绝假冒EXTERNAL_REVIEWED。只有明示控制算术的数字CONTROLLED_ARITHMETIC可得到候选量纲量（试验非实际水）。输入行完整，所有格式/重叠/重复/非法source unit time/source identity检查先于UNKNOWN判断，不能隐藏错误；全部字段合法但缺真实输入仍整体HOLD。错误面积、错误期、重复格/非法坐标、错误规则profile、负量与大数乘法/long合计溢出受控拒绝。不新增全球水缓存、物理量跨period状态或其他生产算法。

H4b前置只有数据和来源实际取得且产品语义、格点/land掩膜、时间期、许可证、实际尺度及映射假设经明确批准才可推进。先用三类真实样本建立参考范围，不从三个点硬拟合全世界；在少量原真实H0区域上保留物理假设和明确water authority，再决定唯一供给转换至原H3接口。H3的loss字段不能重复扣陆面sro已经处理的蒸发/土壤；如果只用于条件净sro诊断，明确额外loss=0是试验不重复扣减而非自然无损。OPEN/H5仍只几何pending，实际自然出口/水头待真实游戏和独立边界校核。当前数据不足，停止引入模型参数、跨月carry和H3实际路由，不阻塞PC真实可玩接入。

本轮设计确定性数学可执行，由作者/独审以实际控制例验证（闰年、非终止比例、量子余量、0/微量、错误单位/面积及超范围），非外部观测数据。不新增自然径流算法、没有地球地区统计或TW水源权威。全部设计停写。

### 补充冻结：未来最小真实数据提取请求（本轮不下载、不要求用户现在操作）

独立 `ERA5-LAND-REQUEST.json` 给出3个预选0.1°中心：湿润温带西欧候选法国布列塔尼内陆(48.0°N,3.0°W)，干旱候选埃及撒哈拉内陆(24.0°N,27.0°E)，高地候选瑞士中部阿尔卑斯(46.5°N,8.0°E)。明确是地理预选，不是已经由ERA陆地掩膜、降水/高程/雪数据确认的三类；实际取回后核中心格、land mask、角色证据，不挑结果替换地点。CDS每点小包围框N/W/S/E为中心±0.1°，请求后只取实际中心坐标；不另插值或偷偷用邻格。统一2020年12个月（完整已归档的历史示例，闰年366天，不宣称有统计代表性）；如果未来要做常模，独立审批1991–2020完整30年逐月统计，不用单一年假装常模。CDS `monthly_averaged_reanalysis` moda、time=00:00，sro/ssro/ro/tp/e五变量；需要精确原返回metadata及SHA并核真正有效m/day；保留源精度，实际source缺失如实UNKNOWN。月P+signed E不等于sro+ssro不应自动判错误，高地融雪及土壤/其他储量变化明确。不要把仅年降水当sro。本轮三点未取得数据、不填统计。本清单只用于之后合法取得样本时的明确请求，不创建账户、下载或变更任何系统。

# B3 | 西欧自然绿色低缓建设几何诊断

预登记/HOLD。电脑派单8303363347同本项，固定原地理6618dd4fe242617b7a76853925d4ec779fb42d2c、B2b候选52dcf316bbe0a254189f32a568cdd952ad2a45ce、B2c止损、I2固定4096列。游戏Q8b电脑单独推进，不动原核/生产/配置/世界。不新增西欧算法、平滑、削峰或全局降高。不评价真实生存、全球平原分布或西欧美观总体分数；目标为低缓建设留白和连续丘起的地理参考。

## 1 原源码与最小路线

- B1验证配置身份与H0单参数作用，未实现产品西欧风格。InitialSurfaceH0.Mapping是连续海基准锚定C1转换；同一世界绝对列的真实公共MacroGrid4 prior进入H0。保留旧reference/Mapping。SurfaceContract.discretize是I2唯一候选固体向上取整入口；firstAirAboveSolidY是首个非候选固体边界，不是实际空气、实际可建地面。actualWater/material仍UNKNOWN。
- B2b原hillRelief*.75使某些H0降5格；降低平均高度与近景平缓不等价。B2c已实证C1映射及地貌mask可导致局部坡反增，regionalDetail再调整无可靠改善，HOLD。禁止重复调参。
- 原NonVolcanicMacro.Geometry的mountainEnvelope/mountainDelta、hillProvince/hillRelief、folds/basinRange、sedimentSag、isoFull、regionalDetail，MacroHeight的hotspotRelief/arcRelief/coreBaseDelta是已有构造形貌诊断；SedimentBase、CrustBackground/LateCrust/PairCrust与IsostaticBase为形态、名义密度/厚度proxy。M1已核无真实分类岩性/料层/植被/水owner，不能凭海陆proxy或Y63判实际陆地，更不能以高低海拔硬判低地类型。固定同世界同点raw geometry可解释原形貌代理，不替代public Grid4 H0。
- Stage A冻结真实Gold低地32窗66.74762412238599..67.48207726909564，Gold山顶64窗268.69456..278.05668，42海基准跨越64窗−14.00758..129.98863。高地64为同seed已有历史反对照，不额外采样。B3正式要求128尺度，扩两个预登记旧锚，而非以32推断128。
- A（选）：固定真实完整单位网格，使用原H0与原I2离散结果离线计算局部候选几何、连续覆盖、实际失败和同尺度剖面；只取少量既有raw上游证据，无法确认天然山脚、实际岩性与形态分类标UNKNOWN。B（拒）：修改风格因子/平滑削峰或搜索更多地区；无依据制造低地类别，或以单纯降低绝对H0误判建设性进步。

## 2 负责人最终确认固定Gold+42

同reference WorldKey("09-public-macro-map",seed,"overworld","reference")，VerticalProfile("S1a-test-overworld-v1",-64,320,63)，Mapping(epoch0,160,64,304)。每窗128×128 p1、16绝对对齐，16384唯一列恰原MAX_BATCH，单窗一次真实batch。内部原Grid4线性/双线性等mode均保留，不用粗样点人为插值伪造单位列。

|seed|128起点 x0,z0|完整范围（含端点）|已有真实来源/目的|
|---|---|---|---|
|6542668978087074185|20416,9152|X20416..20543,Z9152..9279|原低地32窗(20464,9200)完整纳入1024列正对照，不认证实际陆地|
|42|-9328,-6240|X−9328..−9201,Z−6240..−6113|原crossing64窗(−9298,−6200)完整纳入4096列，海基准跨越/强起伏反对照；H5低点(-9297,-6114)仅锚在域内；B2b独审预登记另一真实native-visible core correction(-9216,-6144)在域内，实际raw证实后再报告，不混同M1(7680,-7424)|

旧重叠列须 H0 bits、profile/rules/coordinate、原source stage、actualWater UNKNOWN/no head一致。连续H0和原离散边界分别保留。missing/no solid/无合法firstfree index不得补值或作完整建设候选；列明不确定窗口，不从分母删掉。两窗预期有实际不同起伏，若无可证特定丘陵/高地/低地分类，标UNVERIFIED，不挑新坐标或扩大范围。

真实上游最小证据：每seed四角、中心，以及42固定core与H5低点真实rawMacro session，核完整WorldKey/point/stage、public macro mode和H0；记录既有山地包络、丘陵项、folds/盆地/沉积代理、isostatic与火山量。raw与public/H0可不同，不能替代。真实岩性、类别、真实地貌下游因果仍UNKNOWN；同域出现候选低点/高点不自动认证天然山脚。固定Gold既有山顶64仅引用、42旧海基准跨越不能作真实海洋/海岸。

## 3 精确量化（建设低地的局部筛查，不是全球硬约束）

沿用B3授权软阈16²≤1、32²≤2、64²≤4、128²≤7格，不能因此裁剪高地。全轴对齐滑窗，完整n×n从0..128−n，包含全部真实p1列，不抽取最好看片段。

|尺度|阈值 world-block Y|每seed全部合法位置数|
|---:|---:|---:|
|16|1|113²=12769|
|32|2|97²=9409|
|64|4|65²=4225|
|128|7|1|

每窗口连续max(H0)−min(H0)≤阈，独立整数max(firstFree)−min(firstFree)≤相同阈。真实候选床缺失/no solid/min、maxExclusive无合法free index时标不确定，不填0。原精确值比较，不加epsilon、不先显示舍入/删除离群；binary64差若刚好等阈，以精确BigDecimal/Fraction在边界核实。量化可能改变合格结果，报告连续/整数的交叉pass/fail，不以整数遮蔽连续起伏。

每尺度/连续或整数报全体锚数、有效及unknown锚数、合格锚数/全体可能锚率、实际range最小/最大（可附分布P50/P95注明方法）。重叠方窗不能重复算面积。对所有合格footprint求覆盖格并集（唯一列数/16384），以四邻邻接统计patch数量及最大patch唯一面积、触及观察边界与否。局部合格窗可逐步连接，整个并集累积高差也许超阈；并集、最大patch不是整体统一平整，不是实际可建/可走、全球连续区域，外域触边未证。位置率也不是全世界平原比例。尺度不同阈不同不要求比例机械单调。

同尺寸、每格1 world-block、统一绝对Y色标及坐标方向，另同单位relief/合格/失败mask用于识别低地小起伏；固定绝对 x=x0+64、z=z0+64中心剖面，两窗同一高程比例；若局部放大另标，不能靠自动拉伸像素角判断坡。保留完整失败窗与高低起伏，不画假水、树林、建筑或Minecraft材质。可给真实轴向相邻高度差/坡度P50/P95辅助自然过渡；未有峰脚/真实地貌成因权威不新增山脚分类。

## 4 已有B2b辅助实证（不重复生成候选128）

设计方仅读实际I2冻结phase03-chunk-contract-study/experiment/final/ea-forward.tsv 4096行，SHA256 a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208。两seed各reference/B2b完整32²。采用同16/32滑窗，reference及B2b连续、整数均0合格。区间实际读数：

|旧I2窗口|16² 289锚range最小..最大，旧新不变|32² range，旧新不变|
|---|---:|---:|
|Gold(8176,-11280)|10.592611391224267..12.906084737994533|24.313923133204966|
|42(-23056,-10768)|2.7094520495932954..2.937220959220454|5.843025224082751|

I2候选每列-5格，近景range不变。这是严格同域的真实反例，不说明所有丘陵因子都无效，也不是B3新128的A/B或低地检验。I2的64/128未知。本轮新增128只有reference；未来真正风格效果须同域真实授权验证，不把本轮报告当已实现西欧。原冻结H0证据表pilot-root/clean/s1b1-evidence/actual-h0-research.tsv SHA256 ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650。

## 5 验收与止损

真实32768列、原P1公开来源mode、合法轴坐标/完整身份、原discretize；与冻结Gold1024、42 4096逐位一致。两seed每尺度上述锚数、合格/unknown、连续及整数覆盖与D4最大patch均可独立复算。控制反例：缺值/重复/错coord/revision、等阈ULP、量化遮蔽连续超阈、窗口重叠唯一覆盖、仅对角patch不可合并、128全域恰1锚与边界缺格。作者实际Java输出，独审不同滑窗/阈值/集合实现完整核对。实际失败或旧重叠不符，保留证据HOLD，不重新调阈/换seed；若没有有效区分，不继续制造参数/新视觉模型。

真实材料、实际水、侵蚀、最终地貌陆地分类、生态、玩家安全、矿石/实际建筑仍未知，不能认证可玩或全球平原比例/西欧美观评分。实证、同尺度图和剖面及独审完成后停止，不增加重复研发；优先实际Minecraft接入与以后真实水/岩性权威。

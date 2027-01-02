# B3 西欧自然低地候选建设几何诊断（HOLD）
没有新世界风格配方、坡度平滑或生成算法，不写生产/Q8b/远端/存档。只把固定真实H0床面在局部有限尺度下的连续高差和候选整格边界分别量化。此结果不能代表实际生存、陆地比例、出生点、建设/通行可达性或最终视觉分数。M1已证明固定核心无真实岩性/土壤/水/生态材料权威，本任务保留UNKNOWN。B2c此前止损不改任何参数，今回不为满足数字强迫高地/火山都变平。

## 冻结输入
原reference H0 Mapping(epoch0,160,64,304)，datum[-64,320)、sea参考63。只两个真实128×128 p1完整窗口，各16384列一次原AirReferenceScope实际batch：
- Gold seed6542668978087074185 x20416..20543,z9152..9279（固定既有低位32窗(20464,9200)扩展）。
- 42 x−9328..−9201,z−6240..−6113（固定既有海参考跨越64窗及H5实际低点、旧活跃火山，不能因难看排除）。
原Gold32 1024、42旧64 4096源macro数值与mode原fixture逐位全匹配。每列真实调用已存在公开MacroGrid4源，其source mode保留（ALIGN/LINEAR/BILINEAR/VOLCANO等）；**不是将未采点用图画插值填上**。同实际H0每个Column权威，不以rawMacro替代公开prior。全部32768真实连续H0、候选整格firstFree都合法，实际水与材质UNKNOWN；绝对H0与sea参考关系只量化高度侧，不是实际陆海分类。

## 指标定义
每个128域穷举所有完整轴对齐滑窗尺寸16/32/64/128，阈值分别连续max-min≤1/2/4/7格，候选整格firstFreeSolidBoundary（原I2 WholeBlocks，纯固体几何候选）用同整数relief阈值。对已知连续binary64端点使用精确BigDecimal差，不用epsilon或浮点恰好舍入掩盖超阈；受控one-ULP与0.1→1.2量化额外通过例均验证。缺bed/空solid/etc不得当0；max sentinel不是实际可自由放置格，整格资格UNKNOWN；在本实际窗未出现这些缺测。所有潜在合法锚数16² 12769、32² 9409、64² 4225、128² 1，共26404/seed、52808两seed。外域未知，不用裁窗外插值补。分别记录所有合格footprint并集面积、四邻组件数量及largest D4覆盖面积；**并集不是整个共同水平地块**，其不同合格窗可逐步抬升。不是物理行走、矿物资源或真实出生可达性。
另报告全窗口相邻轴向p1两列高差的atan坡角nearest-rank，连续/整格分别，经原源数据点逐列计算，不能冒作整座山坡峰脚角或真实Minecraft攀爬。原I2 pair32同rule对照及Gold old high64仅从已有冻结输出读取，辅助反例，不新采。

## 真正完成的一次新样本运行
Java21真实单次执行exit0（11.810s是命令耗时，不是性能轮，不作性能比较），32768实际columns、52808 placement anchors，两seed全已知，494242检查（大量逐列、并集结构、所有滑窗边界断言，不是新增物理测试），5非法拒绝。原两seed页面所有路径都保留，包括不合格42。 
|样本|H0 min..max|实际relief|16/32/64/128 连续与候选整数合格数量|
|---|---|---:|---|
|Gold 128|66.18154792855533..68.55278339331193|2.3712354647565945|12769/9409/4225/1（两依据相同、均全部pass）|
|42 128|−51.14557157157061..145.66628947680707|196.81186104737768|0/0/0/0（两依据相同、均全部fail）|
Gold各尺度合格窗并集16384格、largest D4=16384，组件1（仍只是有限候选覆盖）。42各尺度合格窗并集和largest D4=0，**因为所有已知完整窗都未过阈值，不是源数据缺失或整个世界不可建设**。Gold高于sea reference16384；42 above6112/below10272，真实水UNKNOWN，两者不能直接当真实陆海比例。Gold局部整体坡面渐升，2.37格真实差值；42在海参考跨越到活跃火山地形的固定域保留强烈起伏，不能用低地要求强迫削平。
原轴向32512边/seed，连续坡P50/P95/max Gold0.6280°/1.1261°/2.0127°；42 40.2939°/65.5756°/80.8110°；候选整数Gold P50/P95=0°、max45°（明确量化导致一级阶梯），42 P50=45°、P95=63.4349°、max81.8699°。不是实际斜坡通行/竖直物理水路。
固定真实raw geology四角/中心/旧anchor及42 H5 sink与旧活跃core只作为形态代理：Gold中心(20480,9216) landProxy1 /sed shape1 /hillRelief0 /mountainEnvelope .868629，volcanic arc/core均0，是真实低位平缓候选证据，但并非岩性或真实陆地。42旧anchor(-9266,-6168) H0=63.03489865、landProxy0、sed无值、mountainEnvelope17.06676、arc28.71791/core17.92171；H5 sink(-9297,-6114) arc61.68594、H0 130.60542、core−2.59527；旧活跃core(-9216,-6144) H0=52.45069673、core .32966222。真实上游代理显示不同地貌成因上下文，但没有实际材料/岩性，因此不宣这是权威地貌类别或生态带；其它全局丘陵/高地比例/山脚生存仍UNVERIFIED。

## 已有实际反对照（无新增采样）
原H0实际Gold high64 (20448,-8224) frozen file SHA ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650，完整64²候选高程relief9.36211395，连续16/32/64均无合格，**整数16² 44/2401额外通过（并集1094格），连续0**，证明量化能掩盖连续起伏而不能代替连续建设几何。同I2原Gold/42两rule真实32²文件 SHA a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208：既有B2b hills整体降高5格，Gold range24.3139231332、42 range5.8430252241均不变；16/32两阈全部0，两规则一致，无证据证明该丘陵幅度参数提升平整性。整个B2b128未新采，不宣全局无效；不重新调参。旧高/丘样地仅此固定实际数据反证，不能当128全域高地统计或真实岩性。
auxiliary-source-extract.tsv保存所需原真实行精确字段及原file SHA；auxiliary-evidence.py真实从原文件提取、计算exit0。原高地/I2大文件不重复归档，提取及来源固定证据可查。

## 可复核数值可视化
heightmaps.png 两实际128窗相同绝对Y色标−64..160，Gold另用0..3局部相对detail（单独标尺），42的16-square全部失败实际网格relief图与不能完整容纳footprint的边界空白。profiles.png 两窗固定index64中心X/Z实际剖面用相同Y范围，对Gold另zoom和42阈值失败剖面；sea参考线明确不是实际水面。qualification.png 全部合格锚比例可扫，分母给出，不冒作世界百分比。图色仅数值，不渲染水、森林、地表材质或真实玩法。三图本人逐图检查已显示全部失败数据与明确标尺。render.py实际exit0（fontconfig提示缓存目录不可写，保留stderr；英文标签实际正常可读，图未缺失）。
对同一次真实采样表，replay-table.py（既有NumPy和Fraction测试工具，无安装、非地理源）在normal/-O × forward/reverse四个实际运行exit0，对每52,808锚的各min/max及状态、每尺度并集/最大D4/组件数/差值准确重算，四stdout同。不是四次真实地形采样、不是性能轮。独立Agent另作复审；作者不宣实际游戏通过。

## 真实命令/源码复现与归档
实际原I2/H6/H7链最后H7父500类逐字节保持，新gate4类（actual-full-classpath.sha256 504条），新源javac -release21初次只因checked exception宣告错误失败保留 failed-compile-initial 源/log；最小throws修正及受控断言补齐后，javac --release 21 -cp phase03-h7-face-path-study/experiment/runtime -d <new-classes> B3BuildableActualGate.java exit0。原核心类及生产源码没改。实际只一次：
timeout --signal=TERM 240s java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp <H7 exact_runtime>:<new-classes> tw.experiment.B3BuildableActualGate pilot-root/payload/fixtures <new-output>
exit0。author实际正向一次；表复算四模式另外记录。原105源/43fixture/456class及OB1–4锁verify-parent.py exit0。
B3 gate只引用原105源中的核心/research，不需要整个H7证据链。actual-full-classpath.sha256 对实际500父+4新；minimal-runtime.sha256 对原456逐字节从真实H7中的子集+同4新＝460。REPLAY-B3.sh从完整 pilot-root/payload 原源、43fixtures、原source lock与本B3源编译最小460，默认仅验证已冻表不重采样；--resample只有未来另经授权才重复两原128窗（本轮不运行该脚本；bash-n通过）。辅助提取、可视化使用现有Python库；原Java主验收不依赖NumPy/Matplotlib。
B3源 SHA6cd8bce3328464212330be1f21b8fe9f8d514f715eca3fc86a02957d176101c7；actual-full-classpath.sha256 8a6376df866668292a845df60424b5053486de17ffd71d19cd14a95a98bff8bb；minimal-runtime.sha256 42b4f66a03e3ca5295ba7d64c00e791d10f6b319e755d19818edef6e04e913a9；REPLAY-B3.sh 513bb2b56e38876ee13f6a6734f745dcb6b80e9b607fdc168cf41963c4bcbf12；final/artifact-sha256.tsv 5ea9201f0a73674007d9a396a5cf7f7610502cb3a970cc1f88040d09ce5f9ef1。该清单包含单canonical actual数据/anchor/metrics/aux extract/profiles/geology、图和实际logs。源及报告、复现/辅助/渲染脚本、两runtime清单、final/（单canonical表）及初次compile错误短证据归档，不带classes/table-replay/mplconfig或整套旧H7重复包；旧历史源证明引用固定既有H7。Zlib压缩估算两个大表约1.58MB、辅助提取99KB，图约484KB；保留原105/43可构建源而非历史重复压缩包。仍HOLD/NOT-INSTALL。没有B2b参数改造、真正生产改动或实际MC验证。作者停止全部写入。

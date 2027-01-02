# M1 地表材料接入前置：实际源权威审计／HOLD
不是材料研发成功、不是岩性分类器；实际源缺材料权威，停止新增错误机制。以已验证I2隔离研究runtime为固定父（489 class SHA256清单 b2d0a98606274cdd4581a4a28c22b642812dbc886200a7367147b4cec8f0865b）。仅新增 M1MaterialAuthorityActualGate.java 私有诊断读取入口，无生产API、模型算法、材料选型、真实方块或存档。

## 源码证据与最小阻断
锁定 pilot-root/payload/src 的实际源码与真实B2b overlay、H3/E1候选。以下是原始代码语义边界（不是通过关键字猜测）：
|路径（core前缀）|直接证据|实际不能推出|
|---|---|---|
|tw/geo/TectonicContext.java L8/L43|几何/代理；MACRO/MICRO为站点族而非岩性|大陆/海洋岩石类别、土壤|
|tw/geo/CrustBackground.java L9–11/L50–56|成分和厚度不建模；crustProxy和plate Frame|实际岩石成分|
|tw/geo/LateCrust.java L9/L16–18|没有actual lithology，模型proxy|真实岩/土名|
|tw/geo/IsostaticBase.java L7–9/L13–23|名义密度/厚度/浮力代理、非实际地球材料|密度标定、地下分层或材料厚度|
|tw/geo/SedimentBase.java L8–9/L13–17|LandSag shape proxy，非物质库存|地表沉积类别、现有厚度与可搬库存|
|tw/geo/PairCrust.java L532|nominal column ledger无推断rock volume|岩性层体积|
|tw/geo/MacroHeight.java L8–14|火山/宏观几何addend|玄武岩等材料类别及喷发年龄|
|tw/surface/InitialSurfaceH0.java L10/L127|床面研究高程，水UNKNOWN|实际水深、最终地表材质|
|tw/land/LandResidual.java L52/L166|调用者提供KNOWN或MODEL_ASSUMED库存，mobility非材料强度|真实土壤/活动层库存|
|research/tw/geo/ClimateTerrainSupport.java L7|无真实soil/world read|真实生态/群系|

当前固定源的直接消费者路径是 H0→原WholeBlocks；M1并列读取实际rawMacro→源geometry/sediment/isostatic/pair/late/background。完整同WorldKey及绝对Point，但 raw exact 不是非对齐 public Grid4 的H0 prior。即使数值或owner相同也不能被升级为岩性/材质。源内没有已授权的岩性分类、真实地表/垂向材料、模型校准的土壤层、库存、矿石/群系/颜色权威；现有H3/E1/风化诊断不能作为它们的替代。此结论仅适用固定研究源码，不推断未获得的Q5/Q6实际MC源。游戏适配必须独立查证真正材料及矿石来源；若保留原版流程，需要在电脑端实际固定NeoForge生成代码和权威registry/生成阶段测试后才可宣通过。不能自定默认方块ID，不能用代理值选岩性或颜色，不能当实际水。

## 预登记实际小样本
只2种seed、6坐标×2不同rule，共12实际owner-columns。两种rule都真实采样，非复用旧prior：
- Gold (8192,-11264)、(8193,-11263)
- 42 (−23040,−10752)、(−23039,−10751)
- 固定真实负Y 42(−9168,−6244)
- 既有B2b独审真实火山core 42(7680,−7424)
前4坐标的8行和I2 canonical TSV的实际完整身份、macro mode/hex、H0 hex逐位相同。I2文件SHA先实校验；全4096行仅作schema/固定行识别，不重新采样4K。

实际8 aligned raw/public数值匹配；4个双轴+1 BILINEAR全部raw与public不同（Gold旧 raw139.2777992665 vs public139.2747735615；42旧 raw105.2368537166 vs public105.2371937205），因此保留独立诊断raw值而不伪装成H0 prior。两个强hill anchor 原20→15，H0−5；既有真实负Y −52.24911648814192，sed LandSag缺失按NA，不是零库存/海洋材质；既有真火山core −1.152555788088908→−1.1235408300313074/H0 71.8068319804848→70.56413945408006，绝不凭正火山relief映射材料。八项实际材料字段（rock/soil/strata/active stock/ore/material/biome/color）、实际水全部UNKNOWN，head NA，publication=HOLD_NO_MATERIAL_AUTHORITY；没有新增理论材料权威、没有实际游戏收益保证。输出仅可复核源上下文，阻止误接入。

## 实际命令/结果
在已核I2 runtime，javac --release 21 -cp <I2-runtime> -d <new-M1-classes> phase03-material-study/experiment/src/tw/experiment/M1MaterialAuthorityActualGate.java exit0；489父字节逐一相同，新增2 gate class，唯一runtime491。
java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp <unique-runtime> tw.experiment.M1MaterialAuthorityActualGate forward/reverse phase03-chunk-contract-study/experiment/final/ea-forward.tsv <out.tsv>；4模式实际exit0，4份stdout/tsv逐位cmp exit0。
4389 checks中4096是I2原TSV行schema检查，293为其他真实身份、含义、有限代理/fixture与计数断言；30拒绝跨owner/coord/H0/water身份。真实12列，8aligned/4nonaligned/4raw不同。无重跑I2大窗/旧全门，parent verify-parent.py exit0，旧105源43fixture456class及OB1–4锁仍相同。
候选源 SHA b9f506f1a56ba4a8b876a520a2a0d0b5a507f820302ea3e08d311e44a1c5b6c5；runtime.sha256 491行 SHA3b6bbab3915cb6a275c310e561a422dead1c68206a5592d0ea9c35ca79a15022。stdout SHA300e98d41140cc2fbdf98573885a392af596927e0ee70e6e645e81cd0c7b1c64；canonical TSV SHA cc918bcbb5571dc8ddf87e2a9483773c3e45e07108869244763e10214c637673（只需一份归档）。保留final/compile.*, runtime-check.stdout, four stdout/stderr/exit, parent-verify.*。
回滚：不用M1隔离诊断即恢复I2原样，未改生产或远端。材料接入阻断未解决，HOLD/NOT-INSTALL，待真实权威及独立审查，不虚报完成。
